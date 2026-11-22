package com.example.alivetasks.ui.daythread

import android.app.DatePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.DayThreadIncomingShare
import com.example.alivetasks.data.model.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal fun pickDate(context: Context, day: LocalDate, picked: (LocalDate) -> Unit) {
    DatePickerDialog(context, { _, y, m, d -> picked(LocalDate.of(y, m + 1, d)) },
        day.year, day.monthValue - 1, day.dayOfMonth).show()
}

@Composable
internal fun DayThreadScreen(
    mainViewModel: MainViewModel,
    externalAction: String? = null,
    onExternalActionHandled: () -> Unit = {},
    incomingShare: DayThreadIncomingShare? = null,
    onIncomingShareHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("day_thread", Context.MODE_PRIVATE) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDayText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDay = remember(selectedDayText) { LocalDate.parse(selectedDayText) }
    val timer = remember { ThreadTimer(prefs) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer.deadline) {
        while (true) {
            now = System.currentTimeMillis()
            today = LocalDate.now()
            if (timer.deadline > 0 && timer.left(now) == 0L) timer.end()
            delay(if (timer.deadline > 0) 500L else 30000L)
        }
    }
    LaunchedEffect(today) { mainViewModel.loadInitialData() }
    val plan = remember(selectedDay) { DayPlan(prefs, selectedDay) }
    val tasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val backlog by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val overdueCandidates by mainViewModel.overdueTasks.collectAsStateWithLifecycle()
    val allHabits by mainViewModel.habits.collectAsStateWithLifecycle()
    val habits = allHabits.filter { it.archivedAt == null }
    val deletedTasks by mainViewModel.deletedTasks.collectAsStateWithLifecycle()
    val deletedNotes by mainViewModel.deletedNotes.collectAsStateWithLifecycle()
    val projects by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val archived by mainViewModel.archivedProjectsWithStats.collectAsStateWithLifecycle()
    val notes by mainViewModel.notesFeed.collectAsStateWithLifecycle()
    val dayRows = remember(tasks, selectedDay, plan.order) {
        val dayText = selectedDay.toString()
        val ranks = plan.order.withIndex().associate { it.value to it.index }
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate ?: start
            !start.isNullOrBlank() && start <= dayText && !end.isNullOrBlank() && dayText <= end
        }.sortedWith(compareBy({ ranks[it.task.id] ?: Int.MAX_VALUE }, { it.task.startTime ?: "24:00" }))
    }
    val pending = dayRows.filter { it.task.status != "Done" }
    val overdue = overdueCandidates.filter { (it.task.dueEndDate ?: it.task.dueStartDate.orEmpty()) < today.toString() }
    val waiting = backlog.filter { it.task.status != "Done" }
    val completed = remember(tasks, dayRows, selectedDay) {
        val scheduled = dayRows.mapTo(mutableSetOf()) { it.task.id }
        tasks.filter { item ->
            if (item.task.status != "Done") false
            else item.task.completedAt?.let { completedAt ->
                java.time.Instant.ofEpochMilli(completedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == selectedDay
            } ?: (item.task.id in scheduled || plan.completedToday(item.task.id))
        }.sortedBy { it.task.completedAt ?: plan.completedAt(it.task.id) }
    }
    var timelineMode by rememberSaveable { mutableStateOf(false) }
    var stack by rememberSaveable { mutableStateOf(arrayListOf("Day thread")) }
    val screen = stack.last()
    val kind = screen.substringBefore("/")
    val id = screen.substringAfter("/", "")
    val visit: (String) -> Unit = { destination ->
        when {
            destination.startsWith("Timeline/") -> {
                selectedDayText = destination.substringAfter("Timeline/")
                timelineMode = true
                stack = arrayListOf("Day thread")
            }
            destination.startsWith("Focus/") -> stack = ArrayList(stack + "Energy/${destination.substringAfter("Focus/")}")
            destination != screen -> stack = ArrayList(stack + destination)
        }
    }
    val back: () -> Unit = { if (stack.size > 1) stack = ArrayList(stack.dropLast(1)) }
    var sheet by rememberSaveable { mutableStateOf("") }
    var quickCapture by rememberSaveable { mutableStateOf(false) }
    var quickTitle by rememberSaveable { mutableStateOf("") }
    var habitAwaitingHistoryConfirmation by remember { mutableStateOf<Habit?>(null) }
    var shareAwaitingConfirmation by remember { mutableStateOf<DayThreadIncomingShare?>(null) }
    LaunchedEffect(externalAction, tasks) {
        when (externalAction) {
            com.example.alivetasks.widget.TaskWidgetProvider.ACTION_ADD_TASK,
            com.example.alivetasks.widget.QuickActionWidgetProvider.ACTION_ADD_TASK,
            "com.example.alivetasks.ACTION_ADD_TASK" -> quickCapture = true
            com.example.alivetasks.widget.QuickActionWidgetProvider.ACTION_ADD_NOTE,
            "com.example.alivetasks.ACTION_ADD_NOTE" -> visit("Create note")
            com.example.alivetasks.widget.QuickActionWidgetProvider.ACTION_START_FOCUS ->
                tasks.firstOrNull { it.task.status != "Done" }?.let { visit("Focus/${it.task.id}") }
        }
        if (externalAction != null) onExternalActionHandled()
    }
    LaunchedEffect(incomingShare) {
        if (incomingShare != null) {
            shareAwaitingConfirmation = incomingShare
            onIncomingShareHandled()
        }
    }
    BackHandler(stack.size > 1 && sheet.isEmpty(), back)
    val dayState = rememberLazyListState()
    val toggle: (Habit) -> Unit = { habit ->
        if (selectedDay <= today) {
            val checked = selectedDay.toString() in plan.history(habit)
            if (selectedDay < today) habitAwaitingHistoryConfirmation = habit
            else {
                plan.record(habit, !checked)
                mainViewModel.updateHabitCompletionStatus(habit.id, !checked)
            }
        }
    }
    val complete: (TaskWithRelatedNames) -> Unit = {
        if (timer.taskId == it.task.id) timer.end()
        plan.recordCompletion(it.task.id, it.task.status != "Done")
        mainViewModel.updateTaskStatus(it.task.id, it.task.status != "Done")
    }
    val taskNotes = remember(notes.notes) {
        notes.notes.flatMap { item -> item.note.links().map { taskId -> taskId to item } }
            .groupBy({ it.first }, { it.second })
    }
    val movePriority: (TaskWithRelatedNames) -> Unit = { selected ->
        val ids = pending.map { it.task.id }
        val index = ids.indexOf(selected.task.id)
        if (index >= 0 && ids.size > 1) {
            val target = if (index == 0) 1 else index - 1
            plan.prioritize(ids.toMutableList().apply { add(target, removeAt(index)) })
        }
    }
    val row: @Composable (TaskWithRelatedNames) -> Unit = { item ->
        val linked = taskNotes[item.task.id].orEmpty()
        val position = pending.indexOfFirst { it.task.id == item.task.id }
        ThreadRow(item, plan.estimateOrNull(item.task.id), linked.size,
            { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${item.task.id}") },
            { visit("Task/${item.task.id}") }, { visit("Project/${item.task.projectId}") },
            { visit("Energy/${item.task.id}") }, { complete(item) },
            reorderLabel = if (position >= 0) if (position == 0) "↓" else "↑" else null,
            reorder = { movePriority(item) })
    }
    val item = tasks.find { it.task.id == id }
    val state = rememberSaveableStateHolder()
    ThreadTheme {
        state.SaveableStateProvider(screen) {
            val filters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
            val scroll = if (kind == "Day thread") dayState else rememberLazyListState()
            LazyColumn(modifier = Modifier.fillMaxSize().background(Paper).statusBarsPadding().navigationBarsPadding(),
                state = scroll, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (kind != "Day thread") item { TextButton(onClick = back) { Text("←  ${stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/")}", color = Muted) } }
                when (kind) {
                    "Day thread" -> {
                        val done = dayRows.size - pending.size
                        val trailCount = completed.size
                        val active = tasks.find { it.task.id == timer.taskId && it.task.status != "Done" }
                        val heading = when {
                            dayRows.isNotEmpty() && pending.isEmpty() -> "You did enough."
                            active != null -> "Pick up where you left off."
                            dayRows.isNotEmpty() && pending.isNotEmpty() && done.toFloat() / dayRows.size >= .75f -> "Finish the day."
                            selectedDay.dayOfWeek.value >= 6 -> "Recovery day"
                            else -> "Day thread"
                        }
                        item {
                            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                                Caption(
                                    selectedDay.format(DateTimeFormatter.ofPattern("EEE  dd MMM")).uppercase() + "  ⌄",
                                    Modifier.clickable { pickDate(context, selectedDay) { selectedDayText = it.toString() } }
                                        .padding(vertical = 8.dp)
                                )
                                Spacer(Modifier.weight(1f))
                                Row(
                                    Modifier.clickable { visit("Library") }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Library", color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                                    Icon(Icons.Outlined.Layers, contentDescription = "Open Library", tint = Ink, modifier = Modifier.size(19.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { Heading(heading) }
                                Column(horizontalAlignment = Alignment.End) {
                                    Heading("$done/${dayRows.size}")
                                    Caption("DONE")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            DayProgress(done, dayRows.size)
                            Spacer(Modifier.height(7.dp))
                            BodyCaption(if (selectedDay.dayOfWeek.value >= 6) "Rest is part of making progress." else "A little progress, every day.")
                            RitualCards(habits, selectedDay, plan, { visit("Habits") }, toggle)
                        }
                        item {
                            val planned = pending.sumOf { plan.estimateOrNull(it.task.id) ?: 0 }
                            Column(Modifier.fillMaxWidth().clickable { sheet = "Budget" }.padding(vertical = 12.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Caption("${planned}m estimated / ${plan.capacity}m", Modifier.weight(1f))
                                    TextButton(onClick = { sheet = "Budget" }) {
                                        Text("${kotlin.math.abs(plan.capacity - planned)}m ${if (planned > plan.capacity) "over" else "left"} ↗", color = Accent)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                CapacityStrip(planned, plan.capacity, pending.mapNotNull { row ->
                                    plan.estimateOrNull(row.task.id)?.let { minutes ->
                                        val color = runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(row.projectColor)) }
                                            .getOrDefault(Accent)
                                        BudgetAllocation(minutes, color,
                                            (timer.focusedMillis(row.task.id, now) / 60_000L).toInt().coerceAtMost(minutes))
                                    }
                                })
                            }
                        }
                        if (active != null) item {
                            Record(active.task.taskName, if (timer.deadline > 0) "FOCUS IN PROGRESS · Resume session ↗" else "FOCUS PAUSED · Resume session ↗") {
                                visit("Energy/${active.task.id}")
                            }
                        }
                        item {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Overdue ${overdue.size} ↗",
                                        Modifier.padding(vertical = 8.dp).clickable { visit("Overdue") },
                                        color = if (overdue.isEmpty()) Muted else androidx.compose.ui.graphics.Color(0xffa64d3f),
                                        fontFamily = PlexMonoFamily,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        "Waiting room ${waiting.size} ↗",
                                        Modifier.padding(vertical = 8.dp).clickable { visit("Waiting room") },
                                        color = Muted,
                                        fontFamily = PlexMonoFamily,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        "+ Quick capture",
                                        Modifier.padding(vertical = 8.dp).clickable { quickCapture = true },
                                        color = Ink,
                                        fontFamily = PlexMonoFamily,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ThreadIconCompact("Search", Icons.Outlined.Search) { visit("Search") }
                                    ThreadIconCompact(
                                        if (timelineMode) "Switch to list" else "Switch to calendar timeline",
                                        if (timelineMode) Icons.Outlined.ViewList else Icons.Outlined.CalendarMonth
                                    ) { timelineMode = !timelineMode }
                                }
                            }
                        }
                        if (pending.isNotEmpty()) item { Caption("☆ ESSENTIAL · ${pending.first().task.taskName}") }
                        if (timelineMode) item {
                            HourlyTimeline(pending, plan) { entry, timeLabel, drawRail ->
                                val linked = taskNotes[entry.task.id].orEmpty()
                                val position = pending.indexOfFirst { it.task.id == entry.task.id }
                                ThreadRow(entry, plan.estimateOrNull(entry.task.id), linked.size,
                                    { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${entry.task.id}") },
                                    { visit("Task/${entry.task.id}") }, { entry.task.projectId?.let { visit("Project/$it") } },
                                    { visit("Energy/${entry.task.id}") }, { complete(entry) },
                                    reorderLabel = if (position >= 0) if (position == 0) "↓" else "↑" else null,
                                    reorder = { movePriority(entry) }, timeLabel = timeLabel, drawRail = drawRail)
                            }
                        }
                        else if (pending.isNotEmpty()) item { Column { pending.forEach { row(it) } } }
                        if (pending.isEmpty()) item {
                            Heading(if (done > 0) "Your day’s work is done." else "Room for something new.")
                            Command(if (done > 0) "Look at tomorrow →" else "Plan from the waiting room") {
                                visit(if (done > 0) "Timeline/${selectedDay.plusDays(1)}" else "Waiting room")
                            }
                        }
                        if (trailCount > 0) item { Record("✓  $trailCount completed tasks", "Open Done Trail ↗") { visit("Done Trail") } }
                    }
                    "Focus", "Energy" -> item { if (item != null) FocusDeck(item, timer, now, plan.estimateOrNull(id)) { visit("Task/$id") } else Caption("Task unavailable") }
                    "Waiting room", "Overdue", "Done Trail" -> {
                        val rows = when (kind) {
                            "Waiting room" -> waiting
                            "Overdue" -> overdue
                            else -> completed
                        }
                        item { Heading(kind)
                            if (kind == "Waiting room") Caption("Captured work waiting for a date.")
                            if (rows.isEmpty()) Caption("No tasks here.")
                        }
                        itemsIndexed(rows, key = { _, it -> it.task.id }) { index, it ->
                            if (kind == "Done Trail") {
                                val at = it.task.completedAt?.let { millis ->
                                    java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
                                } ?: "COMPLETED"
                                Caption("$at · COMPLETED")
                                Record(it.task.taskName,
                                    "${it.projectName ?: "Personal"} · ${plan.estimateOrNull(it.task.id)?.let { minutes -> "${minutes}m" } ?: "Estimate needed"} · ${taskNotes[it.task.id]?.size ?: 0} notes ↗") {
                                    visit("Task/${it.task.id}")
                                }
                                Command("Undo completion ↶") { complete(it) }
                            } else row(it)
                            if (kind == "Waiting room" || kind == "Overdue") CommandStrip {
                                if (kind == "Waiting room") Command("Today") { mainViewModel.rescheduleTask(it.task.id, today.toString()) }
                                Command("Schedule or assign") { visit("Schedule/${it.task.id}") }
                            }
                        }
                    }
                    else -> threadLibrary(kind, id, filters, selectedDay, tasks, deletedTasks, projects + archived, notes, deletedNotes, allHabits, plan, visit,
                        row, toggle, complete, mainViewModel, back)
                }
            }
        }
        if (sheet.isNotEmpty()) PlanningSheet(sheet, pending, plan, { visit("Schedule/${it.task.id}") }) { sheet = "" }
        if (quickCapture) {
            AlertDialog(
                onDismissRequest = { quickCapture = false; quickTitle = "" },
                title = { Text("Capture a task") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("It will wait here until you choose a date.")
                        OutlinedTextField(
                            value = quickTitle,
                            onValueChange = { quickTitle = it },
                            label = { Text("Task") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(enabled = quickTitle.isNotBlank(), onClick = {
                        mainViewModel.createTask(quickTitle.trim(), null, null, null, null, "Medium")
                        quickTitle = ""
                        quickCapture = false
                    }) { Text("Save to Waiting Room") }
                },
                dismissButton = {
                    TextButton(onClick = { quickCapture = false; quickTitle = "" }) { Text("Cancel") }
                }
            )
        }
        habitAwaitingHistoryConfirmation?.let { habit ->
            val checked = selectedDay.toString() in plan.history(habit)
            AlertDialog(
                onDismissRequest = { habitAwaitingHistoryConfirmation = null },
                title = { Text("Edit past check-in?") },
                text = { Text("Change ${habit.name} for ${selectedDay.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}?") },
                confirmButton = {
                    TextButton(onClick = {
                        val revised = plan.reviseHistory(habit, selectedDay)
                        mainViewModel.updateHabit(revised)
                        habitAwaitingHistoryConfirmation = null
                    }) { Text(if (checked) "Undo check-in" else "Mark complete") }
                },
                dismissButton = { TextButton(onClick = { habitAwaitingHistoryConfirmation = null }) { Text("Cancel") } }
            )
        }
        shareAwaitingConfirmation?.let { share ->
            AlertDialog(
                onDismissRequest = { shareAwaitingConfirmation = null },
                title = { Text(share.title.orEmpty().ifBlank { "Save shared text?" }) },
                text = { Text(share.text) },
                confirmButton = {
                    TextButton(onClick = {
                        mainViewModel.createNote(share.title.orEmpty().ifBlank { "Shared note" }, share.text)
                        shareAwaitingConfirmation = null
                    }) { Text("Save as note") }
                },
                dismissButton = { TextButton(onClick = { shareAwaitingConfirmation = null }) { Text("Cancel") } }
            )
        }
    }
}


