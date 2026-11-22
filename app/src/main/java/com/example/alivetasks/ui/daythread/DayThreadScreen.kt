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
        }.sortedByDescending { it.task.completedAt ?: plan.completedAt(it.task.id) }
    }
    var stack by rememberSaveable { mutableStateOf(arrayListOf("Day thread")) }
    val screen = stack.last()
    val kind = screen.substringBefore("/")
    val id = screen.substringAfter("/", "")
    val visit: (String) -> Unit = { if (it != screen) stack = ArrayList(stack + it) }
    val back: () -> Unit = { if (stack.size > 1) stack = ArrayList(stack.dropLast(1)) }
    var reorder by rememberSaveable { mutableStateOf(false) }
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
    val row: @Composable (TaskWithRelatedNames) -> Unit = { item ->
        val linked = taskNotes[item.task.id].orEmpty()
        ThreadRow(item, plan.estimateOrNull(item.task.id), plan.essential == item.task.id, linked.size,
            { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${item.task.id}") },
            { visit("Task/${item.task.id}") }, { visit("Project/${item.task.projectId}") },
            { visit("Focus/${item.task.id}") }, { complete(item) })
    }
    val item = tasks.find { it.task.id == id }
    val state = rememberSaveableStateHolder()
    ThreadTheme {
        state.SaveableStateProvider(screen) {
            val filters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
            val scroll = if (kind == "Day thread") dayState else rememberLazyListState()
            LazyColumn(modifier = Modifier.fillMaxSize().background(Paper).navigationBarsPadding(),
                state = scroll, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (kind != "Day thread") item { TextButton(onClick = back) { Text("←  ${stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/")}", color = Muted) } }
                when (kind) {
                    "Day thread" -> {
                        val done = dayRows.size - pending.size
                        val trailCount = completed.size
                        val active = tasks.find { it.task.id == timer.taskId && it.task.status != "Done" }
                        val heading = when {
                            dayRows.isNotEmpty() && pending.isEmpty() -> "You did enough."
                            active != null && timer.deadline == 0L -> "Pick up where you left off."
                            dayRows.isNotEmpty() && pending.isNotEmpty() && done.toFloat() / dayRows.size >= .75f -> "Finish the day."
                            active != null && timer.deadline > 0 -> "In your flow."
                            selectedDay.dayOfWeek.value >= 6 -> "Recovery day"
                            else -> "Day thread"
                        }
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { pickDate(context, selectedDay) { selectedDayText = it.toString() } }) {
                                    Caption(selectedDay.format(DateTimeFormatter.ofPattern("EEE  dd MMM")).uppercase() + "  ⌄")
                                }
                                TextButton(onClick = { visit("Library") }) { Text("Library  ◈", color = Ink) }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { Heading(heading) }
                                Heading("$done/${dayRows.size}")
                            }
                            Spacer(Modifier.height(10.dp))
                            DayProgress(done, dayRows.size)
                            Spacer(Modifier.height(7.dp))
                            Caption(if (selectedDay.dayOfWeek.value >= 6) "Rest is part of making progress." else "A little progress, every day.")
                            RitualCards(habits, selectedDay, plan, { visit("Habits") }, toggle)
                        }
                        item {
                            val planned = pending.sumOf { plan.estimateOrNull(it.task.id) ?: 0 }
                            val unestimated = pending.count { plan.estimateOrNull(it.task.id) == null }
                            Column(Modifier.fillMaxWidth().clickable { sheet = "Budget" }.padding(vertical = 12.dp)) {
                                Caption("${planned}m estimated / ${plan.capacity}m     ·     ${kotlin.math.abs(plan.capacity - planned)}m " +
                                    (if (planned > plan.capacity) "over" else "left") + if (unestimated > 0) " · $unestimated unestimated ↗" else " ↗")
                                Spacer(Modifier.height(8.dp))
                                CapacityStrip(planned, plan.capacity, pending.mapNotNull { row ->
                                    plan.estimateOrNull(row.task.id)?.let { minutes ->
                                        val color = runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(row.projectColor)) }
                                            .getOrDefault(Accent)
                                        minutes to color
                                    }
                                })
                            }
                            CommandStrip {
                                TextButton(onClick = { visit("Overdue") }) { Text("Overdue ${overdue.size}", color = if (overdue.isEmpty()) Muted else androidx.compose.ui.graphics.Color(0xff994934)) }
                                TextButton(onClick = { visit("Waiting room") }) { Text("Waiting room ${waiting.size}", color = Ink) }
                                TextButton(onClick = { quickCapture = true }) { Text("+ Quick capture", color = Ink) }
                            }
                        }
                        if (active != null) item { Record(active.task.taskName, if (timer.deadline > 0) "Return to session ↗" else "Resume session ↗") { visit("Focus/${active.task.id}") } }
                        item { CommandStrip {
                            Command("☆ Essential") { sheet = "Essential" }
                            Command(if (reorder) "✓ Done" else "Reorder", reorder) { reorder = !reorder }
                            ThreadIcon("Search", Icons.Outlined.Search) { visit("Search") }
                            ThreadIcon("Calendar timeline", Icons.Outlined.CalendarMonth) { visit("Timeline/$selectedDay") }
                        } }
                        if (reorder) {
                            val ids = pending.map { it.task.id }
                            itemsIndexed(pending, key = { _, task -> task.task.id }) { index, task ->
                                ReorderTask(task, index, ids, plan)
                            }
                        } else items(pending, key = { it.task.id }) { row(it) }
                        if (pending.isEmpty()) item {
                            Heading(if (done > 0) "Your day’s work is done." else "Room for something new.")
                            Command(if (done > 0) "Look at tomorrow →" else "Plan from the waiting room") {
                                visit(if (done > 0) "Timeline/${selectedDay.plusDays(1)}" else "Waiting room")
                            }
                        }
                        if (trailCount > 0) item { Record("✓  $trailCount completed tasks", "Open Done Trail ↗") { visit("Done Trail") } }
                    }
                    "Focus", "Energy" -> item { if (item != null) FocusDeck(item, timer, now, kind == "Energy") { visit("Task/$id") } else Caption("Task unavailable") }
                    "Timeline", "Waiting room", "Overdue", "Done Trail" -> {
                        val date = if (kind == "Timeline") LocalDate.parse(id) else selectedDay
                        val rows = when (kind) {
                            "Timeline" -> tasks.filter {
                                val start = it.task.dueStartDate
                                start != null && start <= id && (it.task.dueEndDate ?: start) >= id
                            }.sortedBy { it.task.startTime ?: "24:00" }
                            "Waiting room" -> waiting
                            "Overdue" -> overdue
                            else -> completed
                        }
                        item { Heading(kind)
                            if (kind == "Timeline") CommandStrip {
                                Command("←") {
                                    val newDate = date.minusDays(1)
                                    selectedDayText = newDate.toString()
                                    stack = ArrayList(stack.dropLast(1) + "Timeline/$newDate")
                                }
                                Command(date.toString()) { pickDate(context, date) {
                                    selectedDayText = it.toString()
                                    stack = ArrayList(stack.dropLast(1) + "Timeline/$it")
                                } }
                                Command("→") {
                                    val newDate = date.plusDays(1)
                                    selectedDayText = newDate.toString()
                                    stack = ArrayList(stack.dropLast(1) + "Timeline/$newDate")
                                }
                            }
                            if (kind == "Timeline") Command(if (date < today) "Add to today" else "Add to this day") {
                                visit("Create dated task/${if (date < today) today else date}")
                            }
                            if (kind == "Waiting room") Caption("Captured work waiting for a date.")
                            if (rows.isEmpty()) Caption("No tasks here.")
                        }
                        itemsIndexed(rows, key = { _, it -> it.task.id }) { index, it ->
                            if (kind == "Timeline") {
                                val previousEnd = rows.getOrNull(index - 1)?.task?.endTime
                                val start = it.task.startTime
                                if (previousEnd != null && start != null && previousEnd < start) {
                                    if (date < today) Caption("Open window   $previousEnd – $start")
                                    else Record("Open window", "$previousEnd – $start   ·   Schedule here") { visit("Create dated task/$date") }
                                }
                            }
                            row(it)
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


