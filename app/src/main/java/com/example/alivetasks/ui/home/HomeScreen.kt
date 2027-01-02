package com.example.alivetasks.ui.home

import com.example.alivetasks.ui.icons.ModernIcons

import com.example.alivetasks.ui.quotes.*
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.tasks.ListScheduleButton
import com.example.alivetasks.ui.tasks.TaskFeedState
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.library.CollectionFilter
import com.example.alivetasks.ui.library.CollectionFilterSummary
import com.example.alivetasks.ui.library.CollectionEmptyState
import com.example.alivetasks.ui.library.collectionSectionExpanded
import com.example.alivetasks.ui.navigation.TutorialControl
import com.example.alivetasks.ui.navigation.tutorialAnchor
import com.example.alivetasks.util.parseLocalDateOrNull
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.*
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.HomeScreen(
    retryTasks: () -> Unit,
    updateHabit: (Habit) -> Unit,
    saveTaskSchedule: SaveTaskSchedule,
    createScheduledTask: (String, IntRange, String?, String, (Boolean) -> Unit) -> Unit,
    taskFeed: TaskFeedState,
    tasks: List<TaskWithRelatedNames>,
    dayContent: HomeDayContent,
    threadEntries: List<TaskWithRelatedNames>,
    filteredView: HomeTaskView?,
    filters: CollectionFilter,
    clearView: () -> Unit,
    collapseTaskGroupsByDefault: Boolean,
    timer: ThreadTimer,
    now: Long,
    today: LocalDate,
    selectedDay: LocalDate,
    selectedDayEnd: LocalDate?,
    plan: DayPlan,
    compactHome: Boolean,
    timelineMode: Boolean,
    timelineExpanded: Boolean,
    dayViewMotion: Modifier,
    quotes: DayQuotes,
    dailyRitualsEnabled: Boolean,
    essentialProjectContent: @Composable () -> Unit,
    dailyRitualLayout: String,
    habits: List<Habit>,
    addRitual: () -> Unit,
    openHabits: () -> Unit,
    drag: DayTaskDrag,
    railCompletions: Map<String, Float>,
    linkedNotes: (String) -> List<NoteWithRelatedNames>,
    projectEmoji: (String?) -> String?,
    visit: (String) -> Unit,
    toggle: (Habit) -> Unit,
    complete: (TaskWithRelatedNames) -> Unit,
    changePriority: (Task, String) -> Unit,
    openTaskNotes: (String) -> Unit,
    openTaskProject: (TaskWithRelatedNames) -> Unit,
    showFeedback: (String) -> Unit,
    runningRailProgress: (Task, Long) -> Float,
    recordedRailProgress: (Task, Long) -> Float?,
    dropTask: (Task, Offset) -> Unit,
    previewTaskOrder: (Task, Offset) -> Unit,
    schedule: (Task, Int, Int, (Boolean) -> Unit) -> Unit,
    moveToToday: () -> Unit,
    toggleTimelineExpansion: () -> Unit,
    toggleTimeline: () -> Unit,
    pinnedBackground: @Composable () -> Modifier,
    dayStartHour: Int,
    dayEndHour: Int
) {
    val isPast = selectedDay < today
    val dayRows = dayContent.rows
    val pending = dayContent.pending
    val completed = dayContent.completed
    val overdue = dayContent.overdue
    val waiting = dayContent.waiting
    val selectedEssential = dayContent.essentialId
    val showTodaysEssential = today in selectedDay..(selectedDayEnd ?: selectedDay)
    val firstReorderableId = threadEntries.firstOrNull {
        it.task.canReorderOnHome(dayContent.pinnedEssentialId)
    }?.task?.id
    when (taskFeed) {
        TaskFeedState.Loading -> {
            item {
                DayThreadHeading("Day thread")
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
                BodyCaption("Loading your tasks…", Modifier.padding(top = 8.dp))
            }
            return
        }
        TaskFeedState.Failed -> {
            item {
                DayThreadHeading("Couldn’t load tasks")
                BodyCaption("Try reading your saved tasks again.", Modifier.padding(vertical = 8.dp))
                Command("Try again", primary = true, action = retryTasks)
            }
            return
        }
        is TaskFeedState.Ready -> Unit
    }
    val visibleTasks = filteredView?.sections?.flatMap { it.entries }
    val done = visibleTasks?.count { it.task.status == "Done" } ?: completed.size
    val total = visibleTasks?.size ?: (pending.size + done)
    val allComplete = total > 0 && done == total
    item {
        val activeTaskId = timer.taskId
        val hasActiveTask = activeTaskId != null &&
            tasks.any { it.task.id == activeTaskId && it.task.status != "Done" }
        val headingState = when {
            allComplete -> DayHeadingState.Complete
            isPast -> if (selectedDay.dayOfWeek.value >= 6) DayHeadingState.Recovery else DayHeadingState.Past
            hasActiveTask && timer.needsPickup -> DayHeadingState.Pickup
            dayRows.isNotEmpty() && pending.isNotEmpty() && done.toFloat() / total >= .75f -> DayHeadingState.Finishing
            hasActiveTask -> DayHeadingState.Flow
            selectedDay.dayOfWeek.value >= 6 -> DayHeadingState.Recovery
            else -> DayHeadingState.Fresh
        }
        val heading = if (selectedDayEnd != null) "Tasks in this range" else rotatingDayHeading(headingState, selectedDay)
        Row(
            verticalAlignment = if (compactHome) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(if (compactHome) 12.dp else 0.dp)
        ) {
            Box(Modifier.weight(1f)) {
                if (compactHome) Text(heading, color = Ink, fontFamily = PrimaryFontFamily,
                    fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 28.sp)
                else DayThreadHeading(heading)
            }
            if (compactHome) {
                CompletionCount(done, total, suffix = " DONE")
            } else Column(horizontalAlignment = Alignment.End) {
                CompletionCount(done, total, fontSize = 32.sp)
                Caption("DONE")
            }
        }
        Spacer(Modifier.height(if (timelineMode || compactHome) 2.dp else 8.dp))
        if (timelineMode && filteredView == null) {
            val completedMinutes = dayRows.sumOf {
                if (it.task.status == "Done") {
                    timer.focusedMinutes(it.task.id, now) ?: plan.estimateFor(it.task) ?: 0
                } else 0
            }
            val minutes = completedMinutes + pending.sumOf { plan.estimateFor(it.task) ?: 0 }
            val over = (minutes - plan.capacity).coerceAtLeast(0)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                    .appHapticClickable(role = androidx.compose.ui.semantics.Role.Button,
                        onClickLabel = "Open time budget") { visit("Time budget") }
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Caption("TIME BUDGET ↗")
                    CompletionCount(minutes, plan.capacity, fontSize = 14.sp,
                        prefix = if (over > 0) "${over}m over · " else "",
                        suffix = if (over > 0) "m" else "m used or planned")
                }
                CapacityStrip(minutes, plan.capacity, completedMinutes)
            }
        } else DayProgress(done, total)
        if (allComplete && !isPast) {
            Spacer(Modifier.height(16.dp))
            Caption("ALL PLANNED TASKS COMPLETE")
            Spacer(Modifier.height(16.dp))
            Text("Your day’s work is done.\nMake a little room for yourself.",
                color = Ink, fontFamily = PrimaryFontFamily, fontSize = 22.sp, lineHeight = 29.sp)
            Spacer(Modifier.height(8.dp))
            BodyCaption("No need to fill the space with another task.")
            Spacer(Modifier.height(16.dp))
            Text("Look at tomorrow →", Modifier.appHapticClickable { visit("Timeline/${selectedDay.plusDays(1)}") },
                color = Accent, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        } else {
            quotes.forDate(selectedDay)?.let { quote ->
                Spacer(Modifier.height(if (compactHome) 4.dp else 8.dp))
                HomeQuote(quote)
            }
        }

        essentialProjectContent()
        val visibleHabits = when (filters.selection) {
            "Open" -> habits.filter { selectedDay.toString() !in plan.history(it) }
            "Closed" -> habits.filter { selectedDay.toString() in plan.history(it) }
            else -> habits
        }
        if (dailyRitualsEnabled && habits.isEmpty() && showTodaysEssential && filters.selection != "Closed") {
            EmptyDailyRituals(history = openHabits, add = addRitual)
        } else if (dailyRitualsEnabled && visibleHabits.isNotEmpty() && (filters.selection != "All" || isPast || !allComplete)) {
            if (dailyRitualLayout == "List") {
                RitualList(visibleHabits, selectedDay, plan, openHabits, updateHabit, toggle)
            } else {
                RitualCards(visibleHabits, selectedDay, plan, openHabits, updateHabit, toggle)
            }
        }
    }
    val showQuickOptions = (selectedDayEnd ?: selectedDay) >= today
    val showViewSwitch = showQuickOptions || total > 0
    val showMoveToToday = selectedDay != today
    val toolbar: @Composable () -> Unit = {
        // Block taps on rows hidden behind gaps between the pinned controls.
        Column(Modifier.fillMaxWidth().then(pinnedBackground()).pointerInput(Unit) {}) {
            val toolbarPadding = if (selectedDay == today) 4.dp else 8.dp
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = toolbarPadding)) {
                val buttonSize = if (maxWidth < 320.dp) 34.dp else 42.dp
                val toolbarHeight = if (LocalHomeGlass.current) GlassControlHeight else 38.dp
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showMoveToToday) {
                        Box(
                            Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(HomeControlRadius))
                                .appHapticClickable(
                                    role = androidx.compose.ui.semantics.Role.Button,
                                    onClickLabel = "Move to today"
                                ) { moveToToday() },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill)
                                .heightIn(min = toolbarHeight).padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center) {
                                Text("Move to today", color = ActionLabel, fontFamily = PrimaryFontFamily, fontSize = 11.sp)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (showViewSwitch) Row(
                        Modifier.height(toolbarHeight).clip(RoundedCornerShape(12.dp))
                            .dayHomeGlass(12.dp, Tile, balanceReflection = true).padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showQuickOptions) {
                            DayToolbarAction("Overdue", ModernIcons.Clock, buttonSize,
                                count = overdue.size, countColor = RailRed, pulse = overdue.isNotEmpty()) { visit("All tasks/Due") }
                            DayToolbarAction("Inbox", ModernIcons.Inbox, buttonSize,
                                count = waiting.size) { visit("All tasks/Inbox") }
                        }
                        if (timelineMode && showQuickOptions) DayToolbarAction(
                            if (timelineExpanded) "Collapse timeline" else "Expand timeline",
                            if (timelineExpanded) ModernIcons.Collapse else Icons.Outlined.UnfoldMore,
                            buttonSize
                        ) { toggleTimelineExpansion() }
                        DayToolbarAction(
                            if (timelineMode) "Switch to list" else "Switch to calendar timeline",
                            if (timelineMode) Icons.AutoMirrored.Outlined.FormatListBulleted else ModernIcons.RoundedCalendar,
                            buttonSize
                        ) {
                            toggleTimeline()
                        }
                    }
                }
            }
        }
    }
    if (showViewSwitch || showMoveToToday) stickyHeader(key = "day-toolbar") { toolbar() }
    val taskRow: @Composable (TaskWithRelatedNames, Task?) -> Unit = { entry, nextTask ->
        val task = entry.task
        val rowDay = if (filteredView?.dateLabel != null) task.dueStartDate.parseLocalDateOrNull() ?: selectedDay
            else selectedDay
        val rowIsPast = if (filteredView?.dateLabel != null) {
            (task.dueEndDate.parseLocalDateOrNull() ?: rowDay) < today
        } else isPast
        val estimate = plan.forDate(rowDay).estimateFor(task)
        val open = { visit("Task/${task.id}") }
        val toggleTask = { complete(entry) }
        fun saveSchedule(date: LocalDate, endDate: LocalDate, start: LocalTime?, end: LocalTime?, repeat: String) {
            saveTaskSchedule(task.id, date.toString(),
                start?.toString(), end?.toString(), endDate.toString(), repeat) { saved ->
                if (saved) {
                    if (start != null && end != null && date == endDate) {
                        plan.forDate(date).allocate(task.id, java.time.Duration.between(start, end).toMinutes().toInt())
                    } else if (estimate != null && date != rowDay) {
                        plan.forDate(date).allocate(task.id, estimate)
                    }
                    showFeedback("Schedule updated")
                } else showFeedback("Couldn’t update the task time")
            }
        }
        if (rowIsPast && task.status != "Done") {
            val scheduleLabel = task.scheduleDateTimeLabel(LocalUse24HourTime.current)
                ?: shortDate(rowDay.toString())
            ListScheduleButton(
                task, rowDay, estimate,
                trigger = { editSchedule ->
                    PastOpenTaskEntry(
                        task, scheduleLabel,
                        onPriorityChange = { changePriority(task, it) },
                        open = open, toggle = toggleTask, editSchedule = editSchedule
                    ) {
                        PastTaskMoveActions(task, today, plan, saveTaskSchedule, showFeedback,
                            editSchedule, showChooseDate = false)
                    }
                },
                onSave = ::saveSchedule
            )
        } else {
            val focused = !rowIsPast && timer.taskId == task.id
            val elapsed = timer.elapsed(now)
            val savedFocus = timer.recordedMillis(task.id).takeIf { rowDay == today && it > 0L }
            val railProgress = if (focused && timer.duration > 0L) runningRailProgress(task, now)
                else savedFocus?.let { recorded ->
                    recordedRailProgress(task, now) ?: timer.lastSessionDuration(task.id)
                        .takeIf { it > 0L }?.let { (recorded.toFloat() / it).coerceIn(0f, 1f) }
                        ?: 1f
                }
            val focusSummary = if (focused || savedFocus != null) {
                val total = timer.focusedMillis(task.id, now)
                val remaining = when {
                    estimate != null && estimate > 0 -> estimate * 60_000L - total
                    focused -> timer.duration - elapsed
                    else -> timer.lastSessionDuration(task.id).takeIf { it > 0L }
                        ?.let { it - (timer.history(task.id).lastOrNull()?.elapsedMillis ?: total) }
                }
                listOfNotNull(
                    "${total / 60_000L}m focused",
                    remaining?.let { "${(it.coerceAtLeast(0L) + 59_999L) / 60_000L}m left" }
                ).joinToString(" · ")
            } else null
            val scheduleLabel = task.scheduleDateTimeLabel(LocalUse24HourTime.current)
                ?: shortDate(rowDay.toString())
            ListScheduleButton(task, rowDay, estimate, trigger = { editSchedule ->
                ThreadRow(entry, scheduleLabel, linkedNotes(task.id),
                    { changePriority(task, it) },
                    { openTaskNotes(task.id) },
                    open, { openTaskProject(entry) },
                    { visit("Energy/${task.id}") }, toggleTask,
                    focusElapsed = if (focused) "%02d:%02d".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L) else null,
                    focusSummary = focusSummary,
                    focusProgress = railProgress,
                    focusPaused = !focused || timer.deadline == 0L,
                    nextTask = nextTask.takeIf { railProgress != null },
                    essential = showTodaysEssential && task.id == selectedEssential,
                    editSchedule = editSchedule,
                    projectEmoji = projectEmoji(task.projectId)
                )
            }, onSave = ::saveSchedule)
        }
    }
    val renderThreadEntry: @Composable (TaskWithRelatedNames, Task?, Modifier) -> Unit = { entry, nextTask, itemModifier ->
        val tutorial = if (!isPast && filteredView == null && entry.task.id == firstReorderableId)
            Modifier.tutorialAnchor(TutorialControl.HomeTask) else Modifier
        val canReorder = entry.task.canReorderOnHome(dayContent.pinnedEssentialId)
        val fixedDuringDrag = !canReorder && drag.active != null
        Box(itemModifier.then(dayViewMotion).then(tutorial).alpha(if (fixedDuringDrag) .45f else 1f)) {
            if (entry.task.status == "Done") {
                val task = entry.task
                val use24HourTime = LocalUse24HourTime.current
                val at = (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })
                    ?.let { taskTimestampLabel(it, use24HourTime) }
                DoneTrailEntry(
                    entry, at, plan.estimateOrNull(task.id), linkedNotes = linkedNotes(task.id),
                    focusedMinutes = timer.focusedMinutes(task.id, now),
                    nextTask = nextTask,
                    completedProgress = 1f,
                    completionStart = railCompletions[task.id],
                    open = { visit("Task/${task.id}") },
                    project = { openTaskProject(entry) },
                    notes = { openTaskNotes(task.id) },
                    todayEssential = showTodaysEssential && task.id == selectedEssential,
                    projectEmoji = projectEmoji(task.projectId),
                    toggle = { complete(entry) }
                )
            } else {
                if (isPast || filteredView != null || !canReorder) taskRow(entry, nextTask)
                else DraggableDayTask(entry.task, drag, anytime = false, drop = dropTask,
                    move = previewTaskOrder) {
                    taskRow(entry, nextTask)
                }
            }
        }
    }
    if (filteredView == null && total == 0) item {
        val message = when {
            isPast -> "No tasks were planned."
            selectedDay == today -> "No tasks planned today."
            else -> "No tasks planned for this date."
        }
        CollectionEmptyState(message, if (isPast) "Move to today" else "Add task", viewportFraction = .4f,
            actionIcon = if (isPast) ModernIcons.RoundedCalendar else ModernIcons.RoundedTasks) {
            if (isPast) moveToToday() else visit("Create dated task/$selectedDay")
        }
    }
    if (filteredView != null) {
        val filteredCount = filteredView.sections.sumOf { it.entries.size }
        item(key = "home-view-summary") {
            CollectionFilterSummary(filteredCount, filteredView.labels, clearAtEnd = true, clear = clearView)
        }
        if (filteredCount == 0) item {
            CollectionEmptyState("No tasks match these filters.", "Clear view", viewportFraction = .4f,
                actionIcon = ModernIcons.CircledClose, detail = "Clear the view to see tasks for the selected dates.",
                action = clearView)
        }
        if (!timelineMode) filteredView.sections.filter { it.entries.isNotEmpty() }.forEach { section ->
            if (collectionSectionExpanded("home", section, filters, collapseTaskGroupsByDefault)) {
                itemsIndexed(section.entries, key = { _, entry -> entry.task.id }, contentType = { _, _ -> "day-task" }) { index, entry ->
                    renderThreadEntry(entry, section.entries.getOrNull(index + 1)?.task, Modifier.animateItem())
                }
            }
        }
    }
    fun timeline(day: LocalDate, entries: List<TaskWithRelatedNames>, canPlan: Boolean, showDate: Boolean) {
        item(key = "home-timeline-$day") {
            val dayPlan = plan.forDate(day)
            Column(dayViewMotion) {
                if (showDate) Heading(shortDate(day.toString()))
                FixedDayTimeline(
                    tasks = entries,
                    expanded = timelineExpanded,
                    day = day,
                    canPlan = canPlan,
                    focusedTaskId = timer.taskId.takeIf { day == today },
                    focusPaused = timer.deadline == 0L,
                    dayStartHour = dayStartHour,
                    dayEndHour = dayEndHour,
                    drag = drag,
                    estimate = { dayPlan.estimate(it) },
                    onOpen = { visit("Task/${it.id}") },
                    onDrop = dropTask,
                    onReschedule = { task, range, onSaved ->
                        schedule(task, range.first, range.last - range.first, onSaved)
                    },
                    onCreate = { name, range, emoji, priority, result ->
                        createScheduledTask(name, range, emoji, priority) { saved ->
                            if (saved) showFeedback("Scheduled task added")
                            result(saved)
                        }
                    }
                )
            }
        }
    }
    if (timelineMode) {
        if (selectedDayEnd != null && visibleTasks != null) {
            val byDay = visibleTasks.groupBy { entry ->
                val task = entry.task
                val start = task.dueStartDate.parseLocalDateOrNull()
                val end = task.dueEndDate.parseLocalDateOrNull() ?: start
                if (start != null && end != null && start <= selectedDayEnd && end >= selectedDay) {
                    maxOf(start, selectedDay)
                } else {
                    (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let {
                        java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    } ?: selectedDay
                }
            }
            byDay.toSortedMap().forEach { (day, entries) -> timeline(day, entries, canPlan = false, showDate = true) }
        } else if (visibleTasks?.isNotEmpty() == true || (visibleTasks == null && (!isPast || dayRows.isNotEmpty()))) {
            timeline(selectedDay, visibleTasks ?: dayRows, canPlan = !isPast, showDate = false)
        }
    } else if (filteredView == null) {
        itemsIndexed(threadEntries, key = { _, entry -> entry.task.id }, contentType = { _, _ -> "day-task" }) { index, entry ->
            renderThreadEntry(entry, threadEntries.getOrNull(index + 1)?.task, Modifier.animateItem())
        }
    }
}
