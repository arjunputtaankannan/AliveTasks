package com.example.alivetasks.ui.projects
import com.example.alivetasks.reminder.titleReminderMode
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.MainViewModel
import androidx.compose.runtime.*
import androidx.compose.foundation.background

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
    // Active and archived queries can briefly overlap during an archive or restore.
    val entries = projects.distinctBy { it.project.id }
    val matches = entries.filter { entry ->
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
            CollectionOverview("Projects", entries.count { it.project.archivedAt == null }, listOf(
                "ACTIVE" to entries.count { it.collectionStatus() == "Active" },
                "DONE" to entries.count { it.collectionStatus() == "Done" },
                "ARCHIVED" to entries.count { it.collectionStatus() == "Archived" }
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
        val filtered = selectedPriority != null || filters.date.isNotEmpty()
        val showAll = !filtered && filters.selection in setOf("Done", "Archived")
        val message = if (filtered) "No projects match these filters." else when (filters.selection) {
            "Active" -> "No active projects."
            "Done" -> "No completed projects."
            "Archived" -> "No archived projects."
            else -> "No projects yet."
        }
        val detail = when {
            filtered -> "Clear the filters to see more projects."
            filters.selection == "Done" -> "Completed projects will appear here."
            filters.selection == "Archived" -> "Projects you archive will appear here."
            else -> "Create a project to keep related tasks and notes together."
        }
        CollectionEmptyState(message, when {
            filtered -> "Clear filters"
            showAll -> "View all projects"
            else -> "Add project"
        }, actionIcon = if (filtered) ModernIcons.CircledClose else ModernIcons.Project, detail = detail) {
            when {
                filtered -> filters.applyView(CollectionFilter(filters.selection))
                showAll -> filters.selection = "All"
                else -> visit("Create project")
            }
        }
    }
}

internal fun ProjectWithStats.collectionStatus() = when {
    project.archivedAt != null -> "Archived"
    project.status.equals("DONE", true) -> "Done"
    (totalTasks > 0 || milestones.isNotEmpty()) && completedTasks == totalTasks &&
        milestones.all { it.completedAt != null } -> "Done"
    else -> "Active"
}

@Composable
private fun ProjectCollectionRow(entry: ProjectWithStats, selection: CollectionSelection,
    tasks: List<TaskWithRelatedNames>, vm: MainViewModel, visit: (String) -> Unit) {
    val project = entry.project
    val notify = LocalThreadFeedback.current
    val archived = project.archivedAt != null
    var editing by remember(project.id) { mutableStateOf(false) }
    val milestones = remember(entry.milestones) { entry.milestones.sortedWith(milestoneOrder) }
    val priority = project.priority.orEmpty()
    val canEdit = !archived && !selection.active
    val isFocusProject = !archived && LocalHomeFocusProject.current?.id == project.id
    val status = entry.collectionStatus()
    val dates = listOfNotNull(project.startDate, project.endDate).distinct().joinToString(" – ", transform = ::shortDate)
    CollectionEntryRow(project.id, selection, status, project.name, project.emoji, "Open project",
        { visit("Project/${project.id}") }, dateLabel = dates.ifBlank { null }, fallbackIcon = ModernIcons.Project,
        colorHex = project.colorHex,
        aboveTitle = if (isFocusProject) ({
            Row(
                Modifier.background(Accent.copy(alpha = .12f), RoundedCornerShape(HomeControlRadius))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(ModernIcons.FocusTarget, null, Modifier.size(13.dp), tint = Accent)
                Caption("FOCUS PROJECT", color = Accent)
            }
        }) else null,
        contextContent = {
            Caption(status.uppercase())
            if (canEdit) {
                HomePriorityDropdown(priority) { vm.setProjectPriority(project.id, it) { notify("Couldn’t update priority.") } }
            } else if (priority.isNotBlank()) PriorityText(priority)
        },
        dateContent = if (canEdit) ({
            ProjectScheduleButton(project, vm, enabled = true) { open ->
                Row(Modifier.heightIn(min = 32.dp)
                    .appHapticClickable(role = Role.Button, onClickLabel = "Edit project dates", onClick = open),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (dates.isBlank()) {
                        Icon(ModernIcons.RoundedCalendar, null, tint = Muted, modifier = Modifier.size(14.dp))
                    }
                    Caption(dates.ifBlank { "Set dates" })
                    ListLinkArrow(Muted)
                }
            }
        }) else null,
        trailing = {
            DetailOptionsMenu("Project options", compact = true) { dismiss ->
                HomeFocusProjectMenuOption(project, dismiss)
                if (!archived) {
                    TaskViewMenuOption("Edit project", icon = ModernIcons.PenNib) { dismiss(); editing = true }
                    TaskViewMenuOption("Add task", icon = ModernIcons.RoundedTasks) { dismiss(); visit("Create project task/${project.id}") }
                    TaskViewMenuOption("Add note", icon = ModernIcons.RoundedNote) { dismiss(); visit("Create project note/${project.id}") }
                }
                TaskViewMenuOption(if (archived) "Restore project" else "Archive project",
                    icon = if (archived) ModernIcons.Restore else ModernIcons.Archive) {
                    dismiss()
                    vm.setProjectArchived(project.id, !archived) { notify("Couldn’t update the project.") }
                }
            }
        }, reminderMode = project.titleReminderMode()) {
        ProjectProgress(entry.completedTasks, entry.totalTasks, milestones.count { it.completedAt != null }, milestones.size)
        milestones.firstOrNull { it.completedAt == null }?.let { next ->
            CollectionChecklistItem(next.title, checked = false, enabled = canEdit) {
                vm.toggleProjectMilestone(next.id, completed = true) { notify("Couldn’t update the milestone.") }
            }
        }
    }
    if (editing) ProjectCaptureSheet(vm, tasks, dismiss = { editing = false }, original = project, existingMilestones = milestones)
}
