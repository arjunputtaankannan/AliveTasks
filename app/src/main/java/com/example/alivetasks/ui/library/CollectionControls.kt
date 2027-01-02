package com.example.alivetasks.ui.library

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*

@Composable
internal fun CollectionViewMenu(
    kind: LibraryCollectionKind,
    filters: CollectionFilter,
    tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>,
    collapseTaskGroupsByDefault: Boolean,
    compact: Boolean = false,
    notesGrid: Boolean = false,
    toggleNotesGrid: () -> Unit = {},
    clearRange: () -> Unit = {}
) {
    var page by remember { mutableStateOf<String?>(null) }
    var pendingView by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val savedViews = remember(context, kind) { CollectionFilter.viewSlots(context, kind) }
    val isTasks = kind == LibraryCollectionKind.Tasks
    val isHome = kind == LibraryCollectionKind.Home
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
    val projectOptions = remember(isTasks, isHome, tasks, deletedTasks, projects) {
        if (isHome) emptyList()
        else if (!isTasks) projects.map { it.project.id to it.project.name }.sortedBy { it.second.lowercase() }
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
        CollectionSortButton(compact = compact, modifier = Modifier.tutorialAnchor(TutorialControl.Filters) { page = "View" }) {
            page = "View"
        }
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
                "Sort" -> if (isTasks || isHome) {
                    if (isHome) TaskViewMenuOption("Day order", selected = filters.homeSort == null, icon = ModernIcons.Sort) {
                        filters.homeSort = null
                        page = null
                    }
                    QueueSort.entries.forEach { sort ->
                        val icon = when (sort) {
                            QueueSort.Oldest -> ModernIcons.ArrowUp
                            QueueSort.Newest -> ModernIcons.ArrowDown
                            QueueSort.Priority -> ModernIcons.Flag
                            QueueSort.Title -> ModernIcons.Alphabetical
                        }
                        val activeSort = if (isHome) filters.homeSort else filters.taskSort
                        TaskViewMenuOption(sort.label, selected = sort == activeSort, icon = icon) {
                            if (isHome) filters.homeSort = sort else filters.taskSort = sort
                            page = null
                        }
                    }
                } else sortOptions.forEach { sort ->
                    val icon = when (sort) {
                        CollectionSort.Name -> ModernIcons.Alphabetical
                        CollectionSort.Date -> ModernIcons.RoundedCalendar
                        CollectionSort.Priority -> ModernIcons.Flag
                        CollectionSort.Recent -> ModernIcons.ArrowDown
                        CollectionSort.Oldest -> ModernIcons.ArrowUp
                    }
                    TaskViewMenuOption(sort.label, selected = sort == selectedSort, icon = icon) {
                        filters.collectionSort = sort
                        page = null
                    }
                }
                "Group by" -> {
                    groupOptions.forEach { group ->
                        val icon = when (group) {
                            TaskGroup.None -> ModernIcons.Close
                            TaskGroup.Date -> ModernIcons.RoundedCalendar
                            TaskGroup.Project -> ModernIcons.Project
                            TaskGroup.Priority -> ModernIcons.Flag
                            TaskGroup.Status -> ModernIcons.DoneStatus
                        }
                        TaskViewMenuOption(group.label, selected = group == filters.taskGroup, icon = icon) {
                            if (filters.taskGroup != group) filters.taskGroupExpansionOverrides = emptySet()
                            filters.taskGroup = group
                            page = null
                        }
                    }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                    val collapsed = filters.collapseGroups ?: collapseTaskGroupsByDefault
                    CollectionCollapseOption(collapsed) {
                        filters.taskGroupExpansionOverrides = emptySet()
                        filters.collapseGroups = !collapsed
                    }
                }
                "Project" -> (listOf(null to "All projects") + (if (isTasks) listOf("" to "Personal") else emptyList()) + projectOptions).forEach { (id, name) ->
                    TaskViewMenuOption(name, selected = id == project, icon = ModernIcons.Project) {
                        if (isTasks) filters.taskProject = id else filters.project = id.orEmpty()
                        page = null
                    }
                }
                "Priority" -> (listOf(null to "All priorities") +
                    TaskPriorityOptions.map { it to it })
                    .forEach { (priority, label) ->
                        TaskViewMenuOption(label, selected = priority == filters.taskPriority, icon = ModernIcons.Flag) {
                            filters.taskPriority = priority
                            page = null
                        }
                    }
                "Notes" -> {
                    noteChoices.forEach { (id, label) ->
                        TaskViewMenuOption(label, selected = id == filters.taskNote, icon = ModernIcons.RoundedNote) {
                            filters.taskNote = id
                            page = null
                        }
                    }
                    if (noteOptions.isNotEmpty()) TasksMenuHeading("Linked notes", divider = true)
                    noteOptions.forEach { entry ->
                        TaskViewMenuOption(
                            noteTitle(entry),
                            selected = entry.note.id == filters.taskNote,
                            detail = listOfNotNull(entry.projectName, entry.taskName).joinToString(" · ").ifBlank { null },
                            icon = ModernIcons.RoundedNote
                        ) {
                            filters.taskNote = entry.note.id
                            page = null
                        }
                    }
                }
                "Status" -> listOf(
                    "All" to ModernIcons.RoundedTasks,
                    "Open" to ModernIcons.OpenStatus,
                    "Closed" to ModernIcons.DoneStatus
                ).forEach { (status, icon) ->
                    TaskViewMenuOption(status, selected = status == filters.selection, icon = icon) {
                        filters.selection = status
                        page = null
                    }
                }
                else -> {
                    if (isNotes) {
                        TasksMenuHeading("Layout")
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            LibraryTabs(
                                listOf("Grid", "List"), if (notesGrid) "Grid" else "List", grouped = true,
                                icons = mapOf("Grid" to ModernIcons.GridView, "List" to ModernIcons.ListView)
                            ) { choice ->
                                if ((choice == "Grid") != notesGrid) toggleNotesGrid()
                                page = null
                            }
                        }
                    }
                    TasksMenuHeading("Sort", divider = isNotes)
                    val sortLabel = when {
                        isHome -> filters.homeSort?.label ?: "Day order"
                        isTasks -> filters.taskSort.label
                        else -> selectedSort.label
                    }
                    TasksMenuLink(sortLabel, icon = ModernIcons.Sort) { page = "Sort" }
                    TasksMenuHeading("Group by", divider = true)
                    TasksMenuLink(filters.taskGroup.label, icon = ModernIcons.Layers) { page = "Group by" }
                    TasksMenuHeading("Filters", divider = true)
                    if (isTasks || isNotes) TasksMenuLink("Project", projectLabel, ModernIcons.Project) { page = "Project" }
                    if (!isNotes && !isHome) TasksMenuLink("Priority", filters.taskPriority ?: "All priorities", ModernIcons.Flag) { page = "Priority" }
                    if (isTasks) TasksMenuLink("Notes", noteLabel, ModernIcons.RoundedNote) { page = "Notes" }
                    if (isHome) TasksMenuLink("Status", filters.selection, ModernIcons.Filter) { page = "Status" }
                    SavedViewMenuActions(
                        slots = savedViews,
                        save = {
                            pendingView = filters.encodeView(includeDates = false)
                            page = null
                        },
                        load = { value ->
                            CollectionFilter.decodeSavedView(value, kind)?.let {
                                filters.applyView(it, includeDates = false)
                            }
                            page = null
                        },
                        clear = {
                            filters.applyView(CollectionFilter.defaultView(kind))
                            clearRange()
                            page = null
                        }
                    )
                }
            }
        }
    }
    pendingView?.let { value ->
        SavedViewNameDialog(dismiss = { pendingView = null }) { name ->
            savedViews.add(name, value)
            pendingView = null
        }
    }
}

@Composable
internal fun SavedViewMenuActions(slots: SavedViewSlots, save: () -> Unit, load: (String) -> Unit, clear: () -> Unit) {
    val canSave = slots.entries.size < SavedViewSlots.Limit
    TasksDivider(Modifier.padding(horizontal = 16.dp))
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Saved view", Modifier.weight(1f).semantics { heading() },
            color = Muted, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        HapticIconButton(onClick = save, enabled = canSave) {
            Icon(ModernIcons.SaveView, "Save view",
                tint = if (canSave) Ink else Muted.copy(alpha = .45f), modifier = Modifier.size(20.dp))
        }
        HapticIconButton(onClick = clear) {
            Icon(ModernIcons.CircledClose, "Clear view", tint = Ink, modifier = Modifier.size(20.dp))
        }
    }
    slots.entries.forEach { (number, entry) ->
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(entry.name, Modifier.weight(1f),
                color = Ink, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
            HapticIconButton(onClick = { load(entry.value) }) {
                Icon(ModernIcons.LoadView, "Load ${entry.name}", tint = Ink, modifier = Modifier.size(20.dp))
            }
            HapticIconButton(onClick = { slots.remove(number) }) {
                Icon(ModernIcons.Trash, "Delete ${entry.name}", tint = Muted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun SavedViewNameDialog(dismiss: () -> Unit, save: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    fun confirm() {
        val label = name.trim()
        if (label.isNotEmpty()) save(label)
    }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Save view", fontFamily = PrimaryFontFamily) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(SavedViewSlots.NameLimit) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text("View name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { confirm() })
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            HapticTextButton(primary = true, onClick = ::confirm, enabled = name.isNotBlank()) { Text("Save") }
        }
    )
}

@Composable
internal fun CollectionSortButton(
    label: String = "Sort & filter", icon: ImageVector = ModernIcons.Tune,
    compact: Boolean = false, modifier: Modifier = Modifier, open: () -> Unit
) {
    Box(modifier.sizeIn(minWidth = StandardTouchTarget, minHeight = StandardTouchTarget).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(role = Role.Button) { open() },
        contentAlignment = Alignment.Center) {
        if (compact && LocalHomeGlass.current) {
            GlassIconFace { Icon(icon, label, tint = Ink, modifier = Modifier.size(20.dp)) }
        } else ThreadGlassPanel(HomeControlRadius) {
            Row(Modifier.heightIn(min = ControlPillHeight).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, if (compact) label else null, tint = Ink, modifier = Modifier.size(if (compact) 20.dp else 16.dp))
                if (!compact) {
                    Text(label, Modifier.weight(1f, fill = false), color = Ink, fontFamily = PrimaryFontFamily,
                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(ModernIcons.ChevronDown, null, tint = Ink, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
internal fun CollectionMenuBack(label: String, back: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = { Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold) },
        leadingIcon = { Icon(ModernIcons.ArrowLeft, "Back to Sort & filter", tint = Ink) },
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
        Icon(ModernIcons.Collapse, null, tint = Muted, modifier = Modifier.size(18.dp))
        Text("Collapse groups by default", Modifier.weight(1f), color = Ink,
            fontFamily = PrimaryFontFamily, fontSize = 13.sp)
        TaskCheckboxMark(checked)
    }
}

@Composable
internal fun TasksMenuHeading(label: String, divider: Boolean = false) {
    if (divider) TasksDivider(Modifier.padding(horizontal = 16.dp))
    Text(
        label,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp).semantics { heading() },
        color = Muted,
        fontFamily = PrimaryFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp
    )
}

@Composable
internal fun TasksMenuLink(label: String, value: String? = null, icon: ImageVector? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        leadingIcon = if (icon != null) ({ Icon(icon, null, tint = Muted, modifier = Modifier.size(18.dp)) }) else null,
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
                if (value != null) {
                    Text(
                        value,
                        modifier = Modifier.weight(1f),
                        color = Muted,
                        fontFamily = PrimaryFontFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
        },
        trailingIcon = {
            Icon(ModernIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
        },
        onClick = rememberAppHapticAction(onClick)
    )
}

@Composable
internal fun TaskViewMenuOption(
    label: String, selected: Boolean = false, detail: String? = null, icon: ImageVector? = null,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        leadingIcon = if (icon != null) ({ Icon(icon, null, tint = Muted, modifier = Modifier.size(18.dp)) }) else null,
        text = {
            Column(Modifier.padding(vertical = if (detail == null) 0.dp else 6.dp)) {
                Text(label, color = Ink, fontFamily = PrimaryFontFamily)
                if (detail != null) Text(detail, color = Muted, fontFamily = PrimaryFontFamily,
                    fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        },
        trailingIcon = if (selected) ({ CompletionTick(Ink) }) else null,
        onClick = rememberAppHapticAction(onClick)
    )
}
