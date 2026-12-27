package com.example.alivetasks.ui.projects
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.MainViewModel
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.library.*

internal fun LazyListScope.ProjectsScreen(
    state: LibraryCollectionState,
    projects: List<ProjectWithStats>,
    tasks: List<TaskWithRelatedNames>,
    vm: MainViewModel
) {
    val filters = state.filters
    val selection = state.selection
    val visit = state.visit
    val collapseTaskGroupsByDefault = state.collapseTaskGroupsByDefault
    val selectedPriority = filters.taskPriority?.let(::taskPriorityText)
    val matches = projects.filter { entry ->
        (filters.selection == "All" || entry.collectionStatus() == filters.selection) &&
            filters.matchesDate(entry.project.startDate ?: entry.project.endDate, entry.project.endDate) &&
            (selectedPriority == null || taskPriorityText(entry.project.priority.orEmpty()) == selectedPriority)
    }

    val filterLabels = buildList {
        filters.collectionSort?.label?.let(::add)
        if (filters.collectionSort == null && filters.targetSort) add(CollectionSort.Date.label)
        if (filters.taskGroup != TaskGroup.None) add("By ${filters.taskGroup.label.lowercase()}")
        filters.taskPriority?.let { add(it) }
        filters.dateLabel()?.let(::add)
    }
    collectionPageControls(state, matches.size, filterLabels,
        heading = {
            CollectionOverview("Projects", projects.count { it.project.archivedAt == null }, listOf(
                "ACTIVE" to projects.count { it.collectionStatus() == "Active" },
                "DONE" to projects.count { it.collectionStatus() == "Done" },
                "ARCHIVED" to projects.count { it.collectionStatus() == "Archived" }
            ))
        },
        available = { matches.mapTo(mutableSetOf()) { it.project.id } },
        eligible = { selected ->
            val entries = matches.map { it.project }.filter { it.id in selected }
            mapOf(
                ArchiveProjects to entries.filter { it.archivedAt == null }.mapTo(mutableSetOf()) { it.id },
                RestoreProjects to entries.filter { it.archivedAt != null }.mapTo(mutableSetOf()) { it.id }
            )
        }
    )

    val byName = compareBy<ProjectWithStats, String>(String.CASE_INSENSITIVE_ORDER) { it.project.name }
    val sorted = when (filters.collectionSort) {
        CollectionSort.Date -> matches.sortedWith(compareBy<ProjectWithStats> { it.project.endDate ?: "9999" }.then(byName))
        CollectionSort.Recent -> matches.sortedByDescending { it.project.lastEditedTime }
        CollectionSort.Priority -> matches.sortedWith(compareBy<ProjectWithStats> {
            priorityGroupRank(it.project.priority.orEmpty())
        }.then(byName))
        else -> if (filters.targetSort && filters.collectionSort == null)
            matches.sortedWith(compareBy<ProjectWithStats> { it.project.endDate ?: "9999" }.then(byName))
        else matches.sortedWith(byName)
    }
    val groups = when (filters.taskGroup) {
        TaskGroup.Date -> sorted.groupBy { it.project.endDate.orEmpty() }.toSortedMap(compareBy<String> { it.isBlank() }.thenBy { it })
            .map { (date, entries) -> CollectionSection(date, date.takeIf(String::isNotBlank)?.let(::shortDate) ?: "No target date", entries) }
        TaskGroup.Priority -> sorted.groupBy { taskPriorityText(it.project.priority.orEmpty()) }.entries.sortedBy { priorityGroupRank(it.key) }
            .map { (priority, entries) -> CollectionSection(priority, priority.replaceFirstChar { it.titlecase() }.ifEmpty { "No priority" }, entries) }
        TaskGroup.Status -> sorted.groupBy { it.collectionStatus() }.toSortedMap()
            .map { (status, entries) -> CollectionSection(status, status, entries) }
        else -> listOf(CollectionSection("all", null, sorted))
    }
    groups.forEach { section ->
        if (collectionSectionExpanded("project", section, filters, collapseTaskGroupsByDefault)) {
            items(section.entries, key = { "library-project-${it.project.id}" }, contentType = { "library-project" }) { entry ->
                ProjectCollectionRow(entry, selection, tasks, vm, visit)
            }
        }
    }
    if (matches.isEmpty()) item {
        CollectionEmptyState("No projects match this view.", if (filterLabels.isEmpty()) "Add project" else "Clear view") {
            if (filterLabels.isEmpty()) visit("Create project")
            else filters.applyView(CollectionFilter.defaultView(state.kind))
        }
    }
}

private fun ProjectWithStats.collectionStatus() = when {
    project.archivedAt != null -> "Archived"
    project.status.equals("DONE", true) || (totalTasks > 0 && completedTasks == totalTasks) -> "Done"
    else -> "Active"
}

@Composable
private fun ProjectCollectionRow(entry: ProjectWithStats, selection: CollectionSelection,
    tasks: List<TaskWithRelatedNames>, vm: MainViewModel, visit: (String) -> Unit) {
    val project = entry.project
    val archived = project.archivedAt != null
    var editing by remember(project.id) { mutableStateOf(false) }
    val allMilestones by vm.projectMilestones.collectAsStateWithLifecycle()
    val milestones = remember(allMilestones, project.id) { allMilestones.filter { it.projectId == project.id }.sortedBy { it.position } }
    val tint = project.colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Accent
    val context = listOfNotNull(
        entry.collectionStatus(),
        project.priority?.trim()?.takeIf(String::isNotEmpty)?.let(::taskPriorityText)
    ).joinToString(" · ")
    val dates = listOfNotNull(project.startDate, project.endDate).distinct().joinToString(" – ", transform = ::shortDate)
    CollectionEntryRow(project.id, selection, context, project.name, project.emoji, "Open project",
        { visit("Project/${project.id}") }, dateLabel = dates.ifBlank { null }, fallbackIcon = ModernIcons.RoundedFolder,
        trailing = {
            DetailOptionsMenu("Project options", compact = true) { dismiss ->
                if (!archived) {
                    TaskViewMenuOption("Edit project", icon = ModernIcons.PenNib) { dismiss(); editing = true }
                    TaskViewMenuOption("Add task", icon = ModernIcons.RoundedTasks) { dismiss(); visit("Create project task/${project.id}") }
                    TaskViewMenuOption("Add note", icon = ModernIcons.RoundedNote) { dismiss(); visit("Create project note/${project.id}") }
                }
                TaskViewMenuOption(if (archived) "Restore project" else "Archive project",
                    icon = if (archived) ModernIcons.Restore else ModernIcons.Archive) {
                    dismiss()
                    vm.updateProject(project.copy(archivedAt = if (archived) null else System.currentTimeMillis()))
                }
            }
        }) {
        val progressLabel = if (entry.totalTasks > 0) "${entry.completedTasks}/${entry.totalTasks} tasks" else "No tasks"
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BodyCaption(progressLabel)
            if (project.reminderTimeMillis != null && !archived) ReminderIndicator()
        }
        if (milestones.isNotEmpty()) {
            val completed = milestones.count { it.completedAt != null }
            val next = milestones.firstOrNull { it.completedAt == null }?.title
            BodyCaption(listOfNotNull("$completed/${milestones.size} milestones", next).joinToString(" · "))
        }
        if (entry.totalTasks > 0) {
            LinearProgressIndicator(
                progress = { (entry.completedTasks.toFloat() / entry.totalTasks).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = tint, trackColor = compactListDividerColor()
            )
        }
    }
    if (editing) ProjectCaptureSheet(vm, tasks, dismiss = { editing = false }, original = project)
}
