package com.example.alivetasks.ui.daythread

import com.example.alivetasks.util.parseLocalDateOrNull
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun CollectionTopControls(
    kind: String, filters: CollectionFilter, tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, today: LocalDate, collapse: Boolean,
    vm: MainViewModel, floating: Boolean, back: () -> Unit, openLibrary: () -> Unit
) {
    val sort: @Composable () -> Unit = {
        CollectionViewMenu(kind, filters, tasks, deletedTasks, projects, notes, today,
            collapse, vm::updateCollapseTaskGroupsByDefault)
    }
    if (floating) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LibraryTrigger(onClick = openLibrary)
            Spacer(Modifier.weight(1f))
            sort()
        }
    } else LibraryBack("\u2190 DAY THREAD", back, trailing = sort)
}

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.libraryCollectionItems(
    kind: String, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>, plan: DayPlan,
    filters: CollectionFilter, visit: (String) -> Unit, back: () -> Unit,
    complete: (TaskWithRelatedNames) -> Unit,
    selection: CollectionSelection,
    applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    hasFloatingNav: Boolean,
    today: LocalDate,
    collapseTaskGroupsByDefault: Boolean,
    vm: MainViewModel,
    onChanged: () -> Unit,
    pinnedBackground: @Composable () -> Modifier,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit,
    focusedMinutes: (String) -> Int?
) {
    val taskMatches = if (kind == "All tasks") {
        val source = if (filters.selection == "Archived") deletedTasks else tasks
        val noteFilter = filters.taskNote
        val linkedIds = if (noteFilter == null) emptySet() else notes.asSequence()
            .filter { noteFilter == "with" || noteFilter == "without" || it.note.id == noteFilter }
            .flatMap { it.note.links().asSequence() }
            .toSet()
        val sort = if (filters.selection == "Due") {
            queueComparator(filters.taskSort, compareBy<TaskWithRelatedNames> { it.task.dueEndDate ?: it.task.dueStartDate }
                .thenBy { it.task.createdTime })
        } else queueComparator(filters.taskSort)
        source.filter { entry ->
            matchesTask(entry, filters, today.toString()) &&
                (noteFilter == null || (entry.task.id in linkedIds) == (noteFilter != "without"))
        }.sortedWith(sort)
    } else emptyList()
    val todayEssentialId = if (filters.selection == "Today") tasks.firstOrNull { entry ->
        entry.task.isScheduledOn(today.toString()) &&
            TaskPriority.from(entry.task.priority) == TaskPriority.Essential
    }?.task?.id else null
    val projectMatches = if (kind == "Projects") projects.filter { entry ->
        (filters.selection == "All" || entry.collectionStatus() == filters.selection) &&
            (filters.date.isEmpty() || entry.project.endDate == filters.date) &&
            (filters.taskPriority == null || entry.project.priority.equals(filters.taskPriority, ignoreCase = true))
    } else emptyList()
    val noteMatches = if (kind == "Notes") {
        val source = if (filters.selection == "Archived") deletedNotes else notes
        source.filter { (filters.selection != "Favorites" || it.note.isPinned) &&
            (filters.project.isEmpty() || it.note.projectId == filters.project) &&
            (filters.date.isEmpty() || it.note.editedDay().toString() == filters.date)
        }
    } else emptyList()
    item(key = "collection-header") {
        when (kind) {
            "All tasks" -> TasksSummary(tasks, today)
            "Projects" -> CollectionSummary("Projects", projects.count { it.project.archivedAt == null }, listOf(
                "ACTIVE" to projects.count { it.collectionStatus() == "Active" },
                "DONE" to projects.count { it.collectionStatus() == "Done" },
                "ARCHIVED" to projects.count { it.collectionStatus() == "Archived" }
            ))
            "Notes" -> CollectionSummary("Notes", notes.size, listOf(
                "FAVORITES" to notes.count { it.note.isPinned },
                "LOCKED" to notes.count { it.note.isEncrypted },
                "ARCHIVED" to deletedNotes.size
            ))
        }
    }

    val collectionFilterLabels = if (kind == "Projects" || kind == "Notes") buildList {
        if (filters.selection != "All") add(filters.selection)
        if (kind == "Projects") filters.taskPriority?.let { add(it) }
        if (kind == "Notes" && filters.project.isNotEmpty()) {
            add(projects.firstOrNull { it.project.id == filters.project }?.project?.name ?: "Selected project")
        }
        if (filters.date.isNotEmpty()) {
            add(filters.date.parseLocalDateOrNull()?.format(TaskGroupDateFormat) ?: filters.date)
        }
    } else emptyList()

    if (!selection.active) stickyHeader(key = "collection-controls") {
        Column(
            Modifier.fillMaxWidth().then(pinnedBackground()).pointerInput(Unit) {}
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CollectionTabs(kind, filters, onChanged)
            if (collectionFilterLabels.isNotEmpty()) {
                val showing = if (kind == "Projects") projectMatches.size else noteMatches.size
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
                    Text(
                        "$showing shown · ${collectionFilterLabels.joinToString(" · ")}",
                        color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp
                    )
                }
            }
        }
    }
    if (selection.active) stickyHeader(key = "collection-selection") {
        val available = when (kind) {
            "All tasks" -> taskMatches.mapTo(mutableSetOf()) { it.task.id }
            "Projects" -> projectMatches.mapTo(mutableSetOf()) { it.project.id }
            else -> noteMatches.mapTo(mutableSetOf()) { it.note.id }
        }
        val selected = selection.ids
        val eligible = when (kind) {
            "All tasks" -> {
                val entries = taskMatches.map { it.task }.filter { it.id in selected }
                mapOf(
                    CompleteTasks to entries.filter { it.deletedAt == null && it.status != "Done" }.mapTo(mutableSetOf()) { it.id },
                    ReopenTasks to entries.filter { it.deletedAt == null && it.status == "Done" }.mapTo(mutableSetOf()) { it.id },
                    ArchiveTasks to entries.filter { it.deletedAt == null }.mapTo(mutableSetOf()) { it.id },
                    RestoreTasks to entries.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
                )
            }
            "Projects" -> {
                val entries = projectMatches.map { it.project }.filter { it.id in selected }
                mapOf(
                    ArchiveProjects to entries.filter { it.archivedAt == null }.mapTo(mutableSetOf()) { it.id },
                    RestoreProjects to entries.filter { it.archivedAt != null }.mapTo(mutableSetOf()) { it.id }
                )
            }
            else -> {
                val entries = noteMatches.map { it.note }.filter { it.id in selected }
                mapOf(
                    FavoriteNotes to entries.filter { it.deletedAt == null && !it.isPinned }.mapTo(mutableSetOf()) { it.id },
                    UnfavoriteNotes to entries.filter { it.deletedAt == null && it.isPinned }.mapTo(mutableSetOf()) { it.id },
                    ArchiveNotes to entries.filter { it.deletedAt == null }.mapTo(mutableSetOf()) { it.id },
                    RestoreNotes to entries.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
                )
            }
        }
        CollectionSelectionBar(selection, available, eligible.filterValues { it.isNotEmpty() }, applySelection)
    }

    when (kind) {
        "All tasks" -> {
            val matches = taskMatches
            val groups = when (filters.taskGroup) {
                TaskGroup.Date -> matches.groupBy { it.task.dueStartDate.orEmpty() }
                    .toSortedMap(compareBy<String> { it.isBlank() }.thenBy { it })
                    .map { (date, entries) ->
                        val label = when {
                            date.isBlank() -> "Unscheduled"
                            date.substringBefore('-') == today.year.toString() -> shortDate(date)
                            else -> date.parseLocalDateOrNull()?.format(TaskGroupDateFormat) ?: date
                        }
                        TaskSection(date, label, entries)
                    }
                TaskGroup.Project -> matches.groupBy { it.task.projectId to it.projectName }
                    .entries.sortedBy { it.key.second.orEmpty().lowercase() }
                    .map { (project, entries) ->
                        TaskSection(project.first.orEmpty(), project.second ?: if (project.first == null) "Personal" else "Project", entries)
                    }
                TaskGroup.Priority -> matches.groupBy { taskPriorityText(it.task.priority) }
                    .entries.sortedBy { priorityGroupRank(it.key) }
                    .map { (priority, entries) ->
                        TaskSection(priority, priority, entries)
                    }
                TaskGroup.Status -> matches.groupBy { it.task.status }
                    .entries.sortedBy { (status, _) -> status == "Done" }
                    .map { (status, entries) -> TaskSection(status, status, entries) }
                TaskGroup.None -> {
                    if (filters.selection == "Today") listOf(TaskSection("today", null, matches)) else {
                        val (done, open) = matches.partition { it.task.status == "Done" }
                        listOf(
                            TaskSection("open", null, open),
                            TaskSection("done", "Completed".takeIf { filters.selection == "All" }, done)
                        )
                    }
                }
            }
            groups.filter { it.entries.isNotEmpty() }.forEach { section ->
                val expanded = collectionSectionExpanded("task", section, filters, collapseTaskGroupsByDefault)
                if (expanded) {
                    items(section.entries, key = { "library-task-${it.task.id}" }, contentType = { "library-task" }) { entry ->
                        val queueStatus = when (filters.selection) {
                            "Inbox" -> inboxWaitingLabel(entry.task.createdTime, today)
                            "Due" -> overdueAgeLabel(entry, today)
                            else -> null
                        }
                        val isDone = entry.task.status == "Done"
                        val showScheduleActions = !isDone && filters.selection in setOf("All", "Inbox")
                        LibraryTaskRow(entry, isDone = isDone, open = { visit("Task/${entry.task.id}") },
                            focus = { visit("Energy/${entry.task.id}") }, complete = { complete(entry) },
                            today = today, plan = plan, vm = vm, selection = selection,
                            todayEssential = entry.task.id == todayEssentialId,
                            overdue = filters.selection == "Due",
                            selectionName = filters.selection,
                            queueStatus = queueStatus,
                            focusedMinutes = focusedMinutes(entry.task.id),
                            scheduleActions = if (showScheduleActions) {
                                { QueueScheduleActions(today, entry, visit, schedule,
                                    waitingLabel = queueStatus.takeIf { filters.selection == "Inbox" },
                                    showMoveToday = filters.selection == "Inbox") }
                            } else null
                        )
                    }
                }
            }
            if (matches.isEmpty()) item {
                val hasFilters = filters.taskProject != null || filters.taskPriority != null || filters.taskNote != null ||
                    (filters.date.isNotEmpty() && filters.selection !in setOf("Today", "Inbox"))
                BodyCaption(if (hasFilters) "No tasks match these filters." else when (filters.selection) {
                    "Today" -> "Nothing scheduled for today."
                    "Due" -> "You’re caught up."
                    "Inbox" -> "No unscheduled tasks."
                    "Open" -> "No open tasks."
                    "Done" -> "No completed tasks."
                    "Archived" -> "No archived tasks."
                    else -> "No tasks yet."
                })
            }
        }
        "Projects" -> {
            val matches = projectMatches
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
                    .map { (date, entries) -> TaskSection(date, date.takeIf(String::isNotBlank)?.let(::shortDate) ?: "No target date", entries) }
                TaskGroup.Priority -> sorted.groupBy { it.project.priority.orEmpty().lowercase() }.entries.sortedBy { priorityGroupRank(it.key) }
                    .map { (priority, entries) -> TaskSection(priority, priority.replaceFirstChar { it.titlecase() }.ifEmpty { "No priority" }, entries) }
                TaskGroup.Status -> sorted.groupBy { it.collectionStatus() }.toSortedMap()
                    .map { (status, entries) -> TaskSection(status, status, entries) }
                else -> listOf(TaskSection("all", null, sorted))
            }
            groups.forEach { section ->
                if (collectionSectionExpanded("project", section, filters, collapseTaskGroupsByDefault)) {
                    items(section.entries, key = { "library-project-${it.project.id}" }, contentType = { "library-project" }) { entry ->
                        ProjectCollectionRow(entry, selection) { visit("Project/${entry.project.id}") }
                    }
                }
            }
            if (matches.isEmpty()) item { BodyCaption("No projects match this view.") }
        }
        "Notes" -> {
            val matches = noteMatches
            val sorted = when (filters.collectionSort) {
                CollectionSort.Name -> matches.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.note.collectionTitle() })
                CollectionSort.Oldest -> matches.sortedBy { it.note.lastEditedTime }
                else -> matches.sortedByDescending { it.note.lastEditedTime }
            }
            val groups = when (filters.taskGroup) {
                TaskGroup.Date -> sorted.groupBy { it.note.editedDay() }.toSortedMap(reverseOrder())
                    .map { (date, entries) -> TaskSection(date.toString(), shortDate(date.toString()), entries) }
                TaskGroup.Project -> sorted.groupBy { it.note.projectId to it.projectName }.entries
                    .sortedBy { it.key.second.orEmpty().lowercase() }
                    .map { (project, entries) -> TaskSection(project.first.orEmpty(), project.second ?: "Personal", entries) }
                TaskGroup.Status -> sorted.groupBy { it.note.isPinned }.entries.sortedByDescending { it.key }
                    .map { (favorite, entries) -> TaskSection(favorite.toString(), if (favorite) "Favorites" else "Other notes", entries) }
                else -> listOf(TaskSection("all", null, sorted))
            }
            groups.forEach { section ->
                if (collectionSectionExpanded("note", section, filters, collapseTaskGroupsByDefault)) {
                    items(section.entries, key = { "library-note-${it.note.id}" }, contentType = { "library-note" }) { entry ->
                        NoteCollectionRow(entry, filters.selection == "Archived", selection) { visit("Note/${entry.note.id}") }
                    }
                }
            }
            if (matches.isEmpty()) item { BodyCaption("No notes match this view.") }
        }
    }
}

private fun ProjectWithStats.collectionStatus() = when {
    project.archivedAt != null -> "Archived"
    project.status.equals("DONE", true) || (totalTasks > 0 && completedTasks == totalTasks) -> "Done"
    else -> "Active"
}

private fun Note.editedDay(): LocalDate =
    java.time.Instant.ofEpochMilli(lastEditedTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

private fun Note.collectionTitle() = if (isEncrypted) "Locked note" else title.ifBlank { "Untitled" }

private data class TaskSection<T>(val id: String, val title: String?, val entries: List<T>)

private fun LazyListScope.collectionSectionExpanded(
    kind: String, section: TaskSection<*>, filters: CollectionFilter, collapseByDefault: Boolean
): Boolean {
    val title = section.title ?: return true
    val key = filters.taskGroup to section.id
    val overridden = key in filters.taskGroupExpansionOverrides
    val expanded = (filters.taskGroup == TaskGroup.None || !collapseByDefault) != overridden
    item(key = "library-$kind-section-${key.first}-${key.second}", contentType = "library-section") {
        TaskGroupHeader(title, section.entries.size, expanded) {
            filters.taskGroupExpansionOverrides = if (overridden) filters.taskGroupExpansionOverrides - key
            else filters.taskGroupExpansionOverrides + key
        }
    }
    return expanded
}

@Composable
private fun TasksSummary(tasks: List<TaskWithRelatedNames>, today: LocalDate) {
    val open = tasks.filter { it.task.status != "Done" }
    val date = today.toString()
    CollectionSummary("Tasks", tasks.size, listOf(
        "OPEN" to open.size,
        "DUE" to open.count { it.task.isOverdueOn(date) },
        "INBOX" to open.count { it.task.dueStartDate.isNullOrBlank() }
    ))
}

@Composable
private fun CollectionSummary(title: String, total: Int, counts: List<Pair<String, Int>>) {
    val countTopInset = with(LocalDensity.current) { 8.sp.toDp() }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) { DayThreadHeading(title) }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Heading(total.toString())
                Caption("TOTAL "+title.uppercase())
            }
            Column(
                Modifier.width(IntrinsicSize.Max).fillMaxHeight().padding(top = countTopInset),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                counts.forEach { (label, count) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Caption(label, Modifier.weight(1f))
                        Caption(count.toString())
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionTabs(kind: String, filters: CollectionFilter, onChanged: () -> Unit) {
    val tabs = when (kind) {
        "Projects" -> listOf("All", "Active", "Done")
        "Notes" -> listOf("All", "Favorites")
        else -> listOf("Today", "All", "Due", "Inbox")
    }
    val extraTabs = if (kind == "All tasks") listOf("Open", "Done", "Archived") else listOf("Archived")
    val selected = filters.selection
    var expanded by remember { mutableStateOf(false) }
    ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                LibraryTabs(tabs, selected, grouped = true) {
                    if (filters.selection != it) {
                        filters.selection = it
                        onChanged()
                    }
                }
            }
            Box {
                val active = selected in extraTabs
                Box(
                    Modifier.width(if (active) 88.dp else 48.dp).height(48.dp)
                        .semantics { stateDescription = if (active) selected else "" }
                        .clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button) { expanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(40.dp)
                            .then(if (active) Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (active) {
                            Text(selected, color = ActionLabel, fontFamily = ManropeFamily, fontSize = 11.sp,
                                modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Outlined.MoreHoriz, if (kind == "All tasks") "More task views" else "More ${kind.lowercase()} views", tint = if (active) ActionLabel else Ink,
                            modifier = Modifier.size(16.dp))
                    }
                }
                ThreadDropdownMenu(expanded, { expanded = false }, containerColor = Paper, radius = 16.dp) {
                    extraTabs.forEach { tab ->
                        TaskViewMenuOption(tab, selected = tab == selected) {
                            if (filters.selection != tab) {
                                filters.selection = tab
                                onChanged()
                            }
                            expanded = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TaskGroupHeader(title: String, count: Int, expanded: Boolean, toggle: () -> Unit) {
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp)
            .semantics { heading(); stateDescription = if (expanded) "Expanded" else "Collapsed" }
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = toggle)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily,
            fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp)
        Caption(count.toString())
        Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
            null, tint = Muted, modifier = Modifier.size(20.dp))
    }
}

private val TaskGroupDateFormat = DateTimeFormatter.ofPattern("MMM d, uuuu")



private fun overdueAgeLabel(entry: TaskWithRelatedNames, today: LocalDate): String {
    val task = entry.task
    val due = (task.dueEndDate ?: task.dueStartDate).parseLocalDateOrNull()
    return due?.let { "${java.time.temporal.ChronoUnit.DAYS.between(it, today)}d due" } ?: "Due"
}

private fun matchesTask(item: TaskWithRelatedNames, filters: CollectionFilter, today: String): Boolean {
    val task = item.task
    if (filters.taskProject != null && task.projectId.orEmpty() != filters.taskProject) return false
    if (filters.taskPriority != null && taskPriorityText(task.priority) != taskPriorityText(filters.taskPriority.orEmpty())) return false
    when (filters.selection) {
        "Today" -> return task.isScheduledOn(today)
        "Inbox" -> return task.status != "Done" && task.dueStartDate.isNullOrBlank()
        "Due" -> if (!task.isOverdueOn(today)) return false
        "Open" -> if (task.status == "Done") return false
        "Done" -> if (task.status != "Done") return false
    }
    return filters.date.isEmpty() || task.isScheduledOn(filters.date)
}

@Composable
private fun LibraryTaskRow(item: TaskWithRelatedNames, isDone: Boolean, open: () -> Unit, focus: () -> Unit, complete: () -> Unit,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, selection: CollectionSelection,
    todayEssential: Boolean,
    overdue: Boolean,
    selectionName: String,
    queueStatus: String? = null,
    focusedMinutes: Int? = null,
    scheduleActions: (@Composable () -> Unit)? = null
) {
    val task = item.task
    val archived = task.deletedAt != null
    val schedule = task.scheduleDateTimeLabel(LocalUse24HourTime.current)
    val completedAt = task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 }
    val hasDate = !task.dueStartDate.isNullOrBlank() || !task.dueEndDate.isNullOrBlank()

    val glass = LocalHomeGlass.current
    val feedback = LocalThreadFeedback.current
    if (!selection.active) {
        TrailTaskEntry(
            task = task,
            open = { if (selectionName != "Done") open() },
            toggle = complete,
            connectsNext = false,
            priority = {
                if (isDone || selectionName in setOf("Done", "Archived")) {
                    PriorityText(task.priority, todayEssential = todayEssential)
                } else {
                    HomePriorityDropdown(task.priority, todayEssential = todayEssential) { priority ->
                        vm.setTaskPriority(task.id, priority) { saved ->
                            if (!saved) feedback("Couldn’t update priority. Try again.")
                        }
                    }
                }
            },
            schedule = {
                if (archived && task.deletedAt != null) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Caption("Archived ${collectionTimestamp(task.deletedAt)}")
                    }
                } else if (isDone && completedAt != null) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        val details = listOf(collectionTimestamp(completedAt), focusedMinutes?.let { "$it m focused" })
                            .filterNotNull().joinToString(" · ")
                        Caption(details)
                    }
                } else if (schedule != null && !archived && !isDone) {
                    TaskRowScheduleEditor(task, today, vm) { edit -> TrailScheduleLink(schedule, edit) }
                } else if (!archived && !isDone && schedule == null && selectionName in setOf("All", "Inbox", "Open")) {
                    TaskRowScheduleEditor(task, today, vm) { edit -> TrailScheduleLink("Choose a date", edit) }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            },
            focusAction = {
                if (!isDone && !archived) TaskFocusButton(iconOnly = true, focus = focus)
            },
            completionAction = {
                if (archived) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(role = Role.Button, onClick = open),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.ChevronRight, "Open archived task", tint = Ink, modifier = Modifier.size(18.dp))
                    }
                } else if (selectionName == "Done") TaskCheckboxMark(true)
                else TaskCompletionCheckbox(task, onToggle = complete)
            },
            titleEnabled = selectionName != "Done",
            rowBottomPadding = if (selectionName in setOf("Due", "Inbox")) {
                0.dp
            } else null,
            actions = {
                if (!archived && !isDone && overdue) {
                    TaskRowScheduleEditor(task, today, vm) { edit ->
                        PastTaskMoveActions(task, today, plan, vm, feedback, edit,
                            showChooseDate = false, leadingLabel = queueStatus)
                    }
                } else if (scheduleActions != null) scheduleActions()
                if (focusedMinutes != null) Caption("${focusedMinutes}m focused")
            }
        )
        return
    }
    Column(
        Modifier.fillMaxWidth().threadItemGlass()
            .then(if (selection.active) Modifier.collectionItemClick(task.id, selection, open = open) else Modifier)
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .then(if (!selection.active) Modifier.collectionItemClick(task.id, selection, open = open) else Modifier)
                .padding(vertical = 8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    PriorityText(task.priority)
                    if (TaskPriority.from(task.priority) == TaskPriority.Essential) {
                        EssentialTaskStar(todayEssential = todayEssential, completed = isDone)
                    }
                }
                val rowTimestamp = when {
                    archived && task.deletedAt != null -> "Archived ${collectionTimestamp(task.deletedAt)}"
                    isDone && completedAt != null -> listOf(collectionTimestamp(completedAt), focusedMinutes?.let { "$it m focused" })
                        .filterNotNull().joinToString(" · ")
                    else -> null
                }
                if (rowTimestamp != null) {
                    Text(rowTimestamp, color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemIconTitle(task.emoji, Modifier.weight(1f)) {
                    Text(task.taskName, color = Ink, fontFamily = ManropeFamily,
                        fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 27.sp)
                }
                if (selection.active) TaskCheckboxMark(task.id in selection.ids)
            }
            if (selectionName == "Inbox" && queueStatus != null) Caption(queueStatus)
            if (focusedMinutes != null) Caption("${focusedMinutes}m focused")
        }
        if (selection.active && schedule != null) BodyCaption(schedule, Modifier.padding(bottom = 8.dp))
        if (!selection.active) BoxWithConstraints(Modifier.fillMaxWidth()) {
            val iconOnlyFocus = !isDone && !archived && taskFocusLabelCrowdsActions(
                maxWidth, schedule, hasDate, scheduleActions != null, task.projectId == null
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (schedule != null && (hasDate || scheduleActions == null)) {
                        val scheduleChip: @Composable (() -> Unit) -> Unit = { edit ->
                            Box(
                                Modifier.weight(1f, fill = false).then(
                                    if (archived) Modifier else Modifier.heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(HomeControlRadius))
                                        .appHapticClickable(role = Role.Button, onClickLabel = "Edit schedule", onClick = edit)
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
                                    Text(
                                        schedule, Modifier.padding(8.dp), color = Muted, fontFamily = ManropeFamily,
                                        fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (archived) {
                            scheduleChip {}
                        } else {
                            TaskRowScheduleEditor(task, today, vm, scheduleChip)
                        }
                    }
                    scheduleActions?.invoke()
                }
                if (!isDone && !archived) {
                    TaskFocusButton(iconOnlyFocus, focus = focus)
                }
                if (archived) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(role = Role.Button, onClick = open),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.ChevronRight, "Open archived task", tint = Ink, modifier = Modifier.size(18.dp))
                    }
                } else {
                    TaskCompletionCheckbox(task, onToggle = complete)
                }
            }
        }
        if (!glass) TasksDivider(color = compactListDividerColor().copy(alpha = .08f))
    }
}

@Composable
internal fun taskFocusLabelCrowdsActions(
    availableWidth: androidx.compose.ui.unit.Dp,
    schedule: String?,
    hasDate: Boolean,
    hasScheduleActions: Boolean,
    unassigned: Boolean
): Boolean {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textStyle = LocalTextStyle.current.copy(fontFamily = ManropeFamily)
    fun textWidth(label: String, fontSize: Int) = with(density) {
        measurer.measure(label, style = textStyle.copy(fontSize = fontSize.sp), maxLines = 1).size.width.toDp()
    }

    val focusWidth = maxOf(48.dp, textWidth("Focus", 11) + TaskFocusIconSize + 20.dp)
    val assignWidth = if (hasScheduleActions && unassigned) maxOf(48.dp, textWidth("Assign", 11) + 35.dp) else 0.dp
    val actionsWidth = if (hasScheduleActions && !hasDate) {
        maxOf(48.dp, textWidth("Today", 11) + 16.dp) +
            maxOf(48.dp, textWidth("Choose date", 11) + 35.dp) + 8.dp +
            if (unassigned) assignWidth + 8.dp else 0.dp
    } else {
        val scheduleWidth = schedule?.let { textWidth(it, 12) + 16.dp } ?: 0.dp
        scheduleWidth + assignWidth + if (scheduleWidth > 0.dp && assignWidth > 0.dp) 8.dp else 0.dp
    }
    return actionsWidth + focusWidth + 56.dp > availableWidth
}

@Composable
internal fun TaskFocusButton(iconOnly: Boolean, label: String = "Focus", focus: () -> Unit) {
    val radius = HomeControlRadius
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(radius))
            .appHapticClickable(role = Role.Button, onClick = focus),
        contentAlignment = Alignment.Center
    ) {
        ThreadGlassPanel(radius, horizontalEdgeHighlights = true) {
            Row(
                Modifier.heightIn(min = 32.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaskFocusPlayIcon(
                    modifier = if (iconOnly) Modifier.semantics { contentDescription = label } else Modifier
                )
                if (!iconOnly) Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun TaskFocusPlayIcon(modifier: Modifier = Modifier) {
    val tint = Ink
    Canvas(modifier.size(TaskFocusIconSize)) {
        val triangle = Path().apply {
            moveTo(size.width * .3f, size.height * .3f)
            quadraticTo(size.width * .3f, size.height * .2f, size.width * .4f, size.height * .264f)
            lineTo(size.width * .69f, size.height * .449f)
            quadraticTo(size.width * .77f, size.height * .5f, size.width * .69f, size.height * .551f)
            lineTo(size.width * .4f, size.height * .736f)
            quadraticTo(size.width * .3f, size.height * .8f, size.width * .3f, size.height * .7f)
            close()
        }
        drawPath(triangle, tint, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

internal fun Task.scheduleDateTimeLabel(use24HourTime: Boolean): String? {
    val date = listOfNotNull(dueStartDate, dueEndDate).distinct()
        .joinToString(" – ", transform = ::shortDate).takeIf(String::isNotEmpty)
    val start = parseThreadTime(startTime)?.formatThreadTime(use24HourTime)
    val end = parseThreadTime(endTime)?.formatThreadTime(use24HourTime)
    val time = when {
        start != null && end != null -> "$start – $end"
        end != null -> "Ends at $end"
        else -> start
    }
    return listOfNotNull(date, time).joinToString(" · ").takeIf(String::isNotEmpty)
}

internal fun shortDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("MMM d"))
}.getOrDefault(value)

@Composable
private fun ProjectCollectionRow(entry: ProjectWithStats, selection: CollectionSelection, open: () -> Unit) {
    val project = entry.project
    val tint = project.colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Accent
    val context = listOfNotNull(
        entry.collectionStatus(),
        project.priority?.trim()?.takeIf(String::isNotEmpty)?.lowercase()
            ?.replaceFirstChar { it.titlecase() }?.let { "$it priority" }
    ).joinToString(" · ")
    CollectionEntryRow(project.id, selection, context, project.name, project.emoji, "Open project", open) {
        if (!project.description.isNullOrBlank()) {
            Text(project.description, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val due = project.endDate?.let { "Due ${shortDate(it)}" }
        val progressLabel = if (entry.totalTasks > 0) "${entry.completedTasks}/${entry.totalTasks} tasks" else "No tasks"
        BodyCaption(listOfNotNull(due, progressLabel).joinToString(" · "))
        if (entry.totalTasks > 0) {
            LinearProgressIndicator(
                progress = { (entry.completedTasks.toFloat() / entry.totalTasks).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = tint, trackColor = compactListDividerColor()
            )
        }
    }
}

@Composable
private fun NoteCollectionRow(entry: NoteWithRelatedNames, archived: Boolean, selection: CollectionSelection, open: () -> Unit) {
    val note = entry.note
    val context = listOfNotNull(
        if (archived) "Archived" else entry.projectName ?: entry.taskName ?: "Personal",
        "Favorite".takeIf { note.isPinned }
    ).joinToString(" · ")
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val timeFormat = LocalUse24HourTime.current
    CollectionEntryRow(note.id, selection, context, note.collectionTitle(), note.emoji.takeUnless { note.isEncrypted }, "Open note", open) {
        val preview = if (note.isEncrypted) "Encrypted on this device" else
            note.content.lineSequence().firstOrNull { it.isNotBlank() }?.removePrefix("> ")?.take(120).orEmpty()
        if (preview.isNotBlank()) {
            Text(preview, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        BodyCaption("Edited ${shortDate(edited.toLocalDate().toString())} · ${edited.toLocalTime().formatThreadTime(timeFormat)}")
    }
}

@Composable
private fun CollectionEntryRow(
    id: String,
    selection: CollectionSelection,
    context: String,
    title: String,
    emoji: String?,
    openLabel: String,
    open: () -> Unit,
    details: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalHomeGlass.current
    Column(Modifier.fillMaxWidth().threadItemGlass()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .collectionItemClick(id, selection, openLabel, open)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Caption(context.uppercase())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemIconTitle(emoji, Modifier.weight(1f)) {
                    Text(title, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                        fontSize = 24.sp, lineHeight = 27.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (selection.active) TaskCheckboxMark(id in selection.ids)
                else Icon(Icons.Outlined.ArrowOutward, null, tint = Ink, modifier = Modifier.size(16.dp))
            }
            details()
        }
        if (!glass) TasksDivider(color = compactListDividerColor().copy(alpha = .08f))
    }
}
