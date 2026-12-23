package com.example.alivetasks.ui.library
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import java.time.LocalDate

@Composable
internal fun CollectionViewMenu(
    kind: LibraryCollectionKind,
    filters: CollectionFilter,
    tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>,
    today: LocalDate,
    collapseTaskGroupsByDefault: Boolean,
    updateCollapseTaskGroupsByDefault: (Boolean) -> Unit
) {
    var page by remember { mutableStateOf<String?>(null) }
    val openDatePicker = LocalThemedDatePicker.current
    val isTasks = kind == LibraryCollectionKind.Tasks
    val isNotes = kind == LibraryCollectionKind.Notes
    val sortOptions = if (isNotes) listOf(CollectionSort.Recent, CollectionSort.Oldest, CollectionSort.Name)
        else listOf(CollectionSort.Name, CollectionSort.Date, CollectionSort.Priority, CollectionSort.Recent)
    val selectedSort = filters.collectionSort ?: when {
        isNotes -> CollectionSort.Recent
        filters.targetSort -> CollectionSort.Date
        else -> CollectionSort.Name
    }
    val groupOptions = when (kind) {
        LibraryCollectionKind.Notes -> listOf(TaskGroup.None, TaskGroup.Date, TaskGroup.Project, TaskGroup.Status)
        LibraryCollectionKind.Projects -> listOf(TaskGroup.None, TaskGroup.Date, TaskGroup.Priority, TaskGroup.Status)
        else -> TaskGroup.entries
    }
    val projectOptions = remember(isTasks, tasks, deletedTasks, projects) {
        if (!isTasks) projects.map { it.project.id to it.project.name }.sortedBy { it.second.lowercase() }
        else (tasks + deletedTasks).filter { it.task.projectId != null }
            .associate { it.task.projectId to (it.projectName ?: "Project") }
            .toList().sortedBy { it.second.lowercase() }
    }
    val project = if (isTasks) filters.taskProject else filters.project.ifBlank { null }
    val projectLabel = when (project) {
        null -> "All projects"
        "" -> "Personal"
        else -> projectOptions.firstOrNull { it.first == project }?.second ?: "Project"
    }
    val noteTitle: (NoteWithRelatedNames) -> String = { it.note.title.ifBlank { "Untitled note" } }
    val noteOptions = remember(notes) {
        notes.filter { !it.note.isEncrypted && it.note.links().isNotEmpty() }
            .sortedBy { noteTitle(it).lowercase() }
    }
    val noteChoices = listOf(null to "Any", "with" to "With notes", "without" to "Without notes")
    val noteLabel = noteChoices.firstOrNull { it.first == filters.taskNote }?.second
        ?: noteOptions.firstOrNull { it.note.id == filters.taskNote }?.let(noteTitle)
        ?: "Linked note"
    Box {
        CollectionSortButton { page = "View" }
        ThreadDropdownMenu(
            expanded = page != null,
            onDismissRequest = { page = null },
            containerColor = Paper,
            radius = 16.dp,
            modifier = Modifier.width(244.dp)
        ) {
            if (page != null && page != "View") {
                CollectionMenuBack(page.orEmpty()) { page = "View" }
            }
            when (page) {
                "Sort" -> if (isTasks) QueueSort.entries.forEach { sort ->
                    TaskViewMenuOption(sort.label, selected = sort == filters.taskSort) {
                        filters.taskSort = sort
                        page = null
                    }
                } else sortOptions.forEach { sort ->
                    TaskViewMenuOption(sort.label, selected = sort == selectedSort) {
                        filters.collectionSort = sort
                        page = null
                    }
                }
                "Group by" -> {
                    groupOptions.forEach { group ->
                        TaskViewMenuOption(group.label, selected = group == filters.taskGroup) {
                            if (filters.taskGroup != group) filters.taskGroupExpansionOverrides = emptySet()
                            filters.taskGroup = group
                            page = null
                        }
                    }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                    CollectionCollapseOption(collapseTaskGroupsByDefault) {
                        filters.taskGroupExpansionOverrides = emptySet()
                        updateCollapseTaskGroupsByDefault(!collapseTaskGroupsByDefault)
                    }
                }
                "Project" -> (listOf(null to "All projects") + (if (isTasks) listOf("" to "Personal") else emptyList()) + projectOptions).forEach { (id, name) ->
                    TaskViewMenuOption(name, selected = id == project) {
                        if (isTasks) filters.taskProject = id else filters.project = id.orEmpty()
                        page = null
                    }
                }
                "Priority" -> (listOf(null to "All priorities") +
                    (if (isTasks) TaskPriorityOptions else listOf("High", "Medium", "Low")).map { it to it })
                    .forEach { (priority, label) ->
                        TaskViewMenuOption(label, selected = priority == filters.taskPriority) {
                            filters.taskPriority = priority
                            page = null
                        }
                    }
                "Notes" -> {
                    noteChoices.forEach { (id, label) ->
                        TaskViewMenuOption(label, selected = id == filters.taskNote) {
                            filters.taskNote = id
                            page = null
                        }
                    }
                    if (noteOptions.isNotEmpty()) TasksMenuHeading("Linked notes", divider = true)
                    noteOptions.forEach { entry ->
                        TaskViewMenuOption(
                            noteTitle(entry),
                            selected = entry.note.id == filters.taskNote,
                            detail = listOfNotNull(entry.projectName, entry.taskName).joinToString(" · ").ifBlank { null }
                        ) {
                            filters.taskNote = entry.note.id
                            page = null
                        }
                    }
                }
                else -> {
                    TasksMenuHeading("Sort")
                    TasksMenuLink(if (isTasks) filters.taskSort.label else selectedSort.label) { page = "Sort" }
                    TasksMenuHeading("Group by", divider = true)
                    TasksMenuLink(filters.taskGroup.label) { page = "Group by" }
                    TasksMenuHeading("Filters", divider = true)
                    if (isTasks || isNotes) TasksMenuLink("Project", projectLabel) { page = "Project" }
                    if (!isNotes) TasksMenuLink("Priority", filters.taskPriority ?: "All priorities") { page = "Priority" }
                    if (isTasks) TasksMenuLink("Notes", noteLabel) { page = "Notes" }
                    if (filters.selection !in setOf("Today", "Inbox")) {
                        val dateLabel = filters.date.takeIf(String::isNotBlank)?.let(::shortDate) ?: "All dates"
                        TasksMenuLink(if (isNotes) "Edited date" else if (isTasks) "Date" else "Target date", dateLabel) {
                            page = null
                            openDatePicker(filters.date.takeIf(String::isNotBlank)?.let(LocalDate::parse) ?: today) {
                                filters.date = it.toString()
                            }
                        }
                        if (filters.date.isNotEmpty()) {
                            TaskViewMenuOption("Clear date") {
                                filters.date = ""
                                page = null
                            }
                        }
                    }
                    if (project != null || filters.taskPriority != null || filters.taskNote != null || filters.date.isNotEmpty()) {
                        TaskViewMenuOption("Clear all filters") {
                            filters.taskProject = null
                            filters.project = ""
                            filters.taskPriority = null
                            filters.taskNote = null
                            filters.date = ""
                            page = null
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionSortButton(open: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(role = Role.Button) { open() },
        contentAlignment = Alignment.CenterStart) {
        ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
            Row(Modifier.heightIn(min = 32.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Tune, null, tint = Ink, modifier = Modifier.size(16.dp))
                Text("Sort & filter", color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
                Icon(Icons.Outlined.KeyboardArrowDown, null, tint = Ink, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
internal fun CollectionMenuBack(label: String, back: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = { Text(label, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold) },
        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to Sort & filter", tint = Ink) },
        onClick = rememberAppHapticAction { back() }
    )
    TasksDivider(Modifier.padding(horizontal = 16.dp))
}

@Composable
internal fun CollectionCollapseOption(checked: Boolean, toggle: () -> Unit) {
    val toggleDefault = rememberAppHapticAction(toggle)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(RoundedCornerShape(HomeControlRadius))
            .toggleable(checked, role = Role.Checkbox, onValueChange = { toggleDefault() })
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Collapse groups by default", Modifier.weight(1f), color = Ink,
            fontFamily = ManropeFamily, fontSize = 13.sp)
        TaskCheckboxMark(checked)
    }
}

@Composable
internal fun TasksDivider(modifier: Modifier = Modifier, color: Color = compactListDividerColor()) {
    HorizontalDivider(modifier, thickness = with(LocalDensity.current) { 1.toDp() }, color = color)
}

@Composable
internal fun TasksMenuHeading(label: String, divider: Boolean = false) {
    if (divider) TasksDivider(Modifier.padding(horizontal = 16.dp))
    Text(
        label,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp).semantics { heading() },
        color = Muted,
        fontFamily = ManropeFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp
    )
}

@Composable
internal fun TasksMenuLink(label: String, value: String? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                if (value != null) {
                    Text(
                        value,
                        modifier = Modifier.weight(1f),
                        color = Muted,
                        fontFamily = ManropeFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
        },
        trailingIcon = {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted, modifier = Modifier.size(16.dp))
        },
        onClick = rememberAppHapticAction(onClick)
    )
}

@Composable
internal fun TaskViewMenuOption(label: String, selected: Boolean = false, detail: String? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = {
            Column(Modifier.padding(vertical = if (detail == null) 0.dp else 6.dp)) {
                Text(label, color = Ink, fontFamily = ManropeFamily)
                if (detail != null) Text(detail, color = Muted, fontFamily = ManropeFamily,
                    fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        },
        trailingIcon = if (selected) ({ CompletionTick(Ink) }) else null,
        onClick = rememberAppHapticAction(onClick)
    )
}
