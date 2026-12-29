package com.example.alivetasks.ui.tasks
import com.example.alivetasks.reminder.titleReminderMode

import com.example.alivetasks.ui.icons.ModernIcons

import com.example.alivetasks.ui.notes.links

import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import java.time.LocalDate

internal fun LazyListScope.TasksScreen(
    state: LibraryCollectionState,
    tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>,
    notes: List<NoteWithRelatedNames>,
    plan: DayPlan,
    today: LocalDate,
    complete: (TaskWithRelatedNames) -> Unit,
    saveSchedule: SaveTaskSchedule,
    setPriority: (String, String, (Boolean) -> Unit) -> Unit,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit,
    focusedMinutes: (String) -> Int?
) {
    val filters = state.filters
    val selection = state.selection
    val visit = state.visit
    val collapseTaskGroupsByDefault = state.collapseTaskGroupsByDefault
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
    val matches = source.filter { entry ->
        matchesTask(entry, filters, today.toString()) &&
            (noteFilter == null || (entry.task.id in linkedIds) == (noteFilter != "without"))
    }.sortedWith(sort)
    val todayEssentialId = if (filters.selection == "Today") tasks.firstOrNull { entry ->
        entry.task.isScheduledOn(today.toString()) &&
            TaskPriority.from(entry.task.priority) == TaskPriority.Essential
    }?.task?.id else null

    val filterLabels = buildList {
        if (filters.taskSort != QueueSort.Oldest) add(filters.taskSort.label)
        if (filters.taskGroup != TaskGroup.None) add("By ${filters.taskGroup.label.lowercase()}")
        filters.taskProject?.let { id ->
            add(if (id.isEmpty()) "Personal" else
                source.firstOrNull { it.task.projectId == id }?.projectName ?: "Selected project")
        }
        filters.taskPriority?.let { add(it) }
        filters.taskNote?.let { id ->
            add(when (id) {
                "with" -> "With notes"
                "without" -> "Without notes"
                else -> notes.firstOrNull { it.note.id == id }?.note?.title?.ifBlank { "Untitled note" } ?: "Linked note"
            })
        }
        if (filters.selection !in setOf("Today", "Inbox")) filters.dateLabel()?.let(::add)
    }
    collectionPageControls(state, matches.size, filterLabels,
        heading = {
            TasksSummary(tasks, today)
        },
        available = { matches.mapTo(mutableSetOf()) { it.task.id } },
        eligible = { selected ->
            val entries = matches.map { it.task }.filter { it.id in selected }
            mapOf(
                CompleteTasks to entries.filter { it.deletedAt == null && it.status != "Done" }.mapTo(mutableSetOf()) { it.id },
                ReopenTasks to entries.filter { it.deletedAt == null && it.status == "Done" }.mapTo(mutableSetOf()) { it.id },
                ArchiveTasks to entries.filter { it.deletedAt == null }.mapTo(mutableSetOf()) { it.id },
                RestoreTasks to entries.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
            )
        }
    )

    val groups = if (filters.taskGroup == TaskGroup.None) {
        if (filters.selection == "Today") listOf(CollectionSection("today", null, matches)) else {
            val (done, open) = matches.partition { it.task.status == "Done" }
            listOf(
                CollectionSection("open", null, open),
                CollectionSection("done", "Completed".takeIf { filters.selection == "All" }, done)
            )
        }
    } else taskCollectionSections(matches, filters.taskGroup, today)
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
                    today = today, plan = plan, saveSchedule = saveSchedule, setPriority = setPriority, selection = selection,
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
            (filters.date.isNotEmpty() && filters.selection !in setOf("Inbox", "Today"))
        val message = if (hasFilters) "No tasks match these filters." else when (filters.selection) {
            "Today" -> "Nothing scheduled for today."
            "Due" -> "You’re caught up."
            "Inbox" -> "No unscheduled tasks."
            "Open" -> "No open tasks."
            "Done" -> "No completed tasks."
            "Archived" -> "No archived tasks."
            else -> "No tasks yet."
        }
        val showAll = !hasFilters && filters.selection in setOf("Due", "Done", "Archived")
        val detail = when {
            hasFilters -> "Clear the filters to see more tasks."
            filters.selection == "Done" -> "Tasks appear here after you complete them."
            filters.selection == "Archived" -> "Tasks you archive will appear here."
            filters.selection == "Due" -> "Overdue tasks will appear here."
            filters.selection == "Inbox" -> "Tasks without a date appear in your Inbox."
            else -> null
        }
        CollectionEmptyState(message, when {
            hasFilters -> "Clear filters"
            showAll -> "View all tasks"
            else -> "Add task"
        }, actionIcon = if (hasFilters) ModernIcons.CircledClose else ModernIcons.RoundedTasks, detail = detail) {
            when {
                hasFilters -> filters.applyView(CollectionFilter(filters.selection))
                showAll -> filters.selection = "All"
                filters.selection == "Today" -> visit("Create dated task/$today")
                else -> visit("Create task")
            }
        }
    }
}

@Composable
private fun TasksSummary(tasks: List<TaskWithRelatedNames>, today: LocalDate) {
    val open = tasks.filter { it.task.status != "Done" }
    val date = today.toString()
    CollectionOverview("Tasks", tasks.size, listOf(
        "OPEN" to open.size,
        "DUE" to open.count { it.task.isOverdueOn(date) },
        "INBOX" to open.count { it.task.dueStartDate.isNullOrBlank() }
    ))
}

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
    return filters.matchesDate(task.dueStartDate, task.dueEndDate)
}

@Composable
private fun LibraryTaskRow(item: TaskWithRelatedNames, isDone: Boolean, open: () -> Unit, focus: () -> Unit, complete: () -> Unit,
    today: LocalDate, plan: DayPlan, saveSchedule: SaveTaskSchedule, setPriority: (String, String, (Boolean) -> Unit) -> Unit, selection: CollectionSelection,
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
            open = open,
            toggle = complete,
            priority = {
                if (isDone || selectionName in setOf("Done", "Archived")) {
                    PriorityText(task.priority, todayEssential = todayEssential)
                } else {
                    HomePriorityDropdown(task.priority, todayEssential = todayEssential) { priority ->
                        setPriority(task.id, priority) { saved ->
                            if (!saved) feedback("Couldn’t update priority. Try again.")
                        }
                    }
                }
            },
            schedule = {
                if (archived) {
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
                    TaskRowScheduleEditor(task, today, saveSchedule) { edit -> TrailScheduleLink(schedule, edit) }
                } else if (!archived && !isDone && schedule == null && selectionName in setOf("All", "Inbox", "Open")) {
                    TaskRowScheduleEditor(task, today, saveSchedule) { edit ->
                        TrailScheduleLink("Choose a date", edit, icon = ModernIcons.RoundedCalendar)
                    }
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
                        Icon(ModernIcons.ChevronRight, "Open archived task", tint = Ink, modifier = Modifier.size(18.dp))
                    }
                } else if (selectionName == "Done") TaskCheckboxMark(true)
                else TaskCompletionCheckbox(task, onToggle = complete)
            },
            rowBottomPadding = if (selectionName in setOf("Due", "Inbox")) {
                0.dp
            } else null,
            actions = {
                if (!archived && !isDone && overdue) {
                    TaskRowScheduleEditor(task, today, saveSchedule) { edit ->
                        PastTaskMoveActions(task, today, plan, saveSchedule, feedback, edit,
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
                    archived -> "Archived ${collectionTimestamp(task.deletedAt)}"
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
                    ReminderTitle(task.taskName, task.titleReminderMode(),
                        color = Ink, fontFamily = ManropeFamily,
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
                            TaskRowScheduleEditor(task, today, saveSchedule, scheduleChip)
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
                        Icon(ModernIcons.ChevronRight, "Open archived task", tint = Ink, modifier = Modifier.size(18.dp))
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
private fun taskFocusLabelCrowdsActions(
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
