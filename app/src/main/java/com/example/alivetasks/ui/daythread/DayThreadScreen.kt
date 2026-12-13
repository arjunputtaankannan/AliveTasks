package com.example.alivetasks.ui.daythread

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.DayThreadIncomingShare
import com.example.alivetasks.data.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun Modifier.calendarSwipes(navigate: (vertical: Boolean, step: Long) -> Boolean): Modifier {
    val currentNavigate by rememberUpdatedState(navigate)
    val feedback = rememberAppHapticFeedback()
    return pointerInput(feedback) {
        val threshold = 48.dp.toPx()
        var drag = androidx.compose.ui.geometry.Offset.Zero
        detectDragGestures(
            onDragStart = { drag = androidx.compose.ui.geometry.Offset.Zero },
            onDrag = { change, delta -> change.consume(); drag += delta },
            onDragEnd = {
                val vertical = kotlin.math.abs(drag.y) >= kotlin.math.abs(drag.x)
                val distance = if (vertical) drag.y else drag.x
                if (kotlin.math.abs(distance) >= threshold && currentNavigate(vertical, if (distance < 0) 1 else -1)) feedback()
            }
        )
    }
}

@Composable
private fun Modifier.dayThreadSwipes(onStep: (Long) -> Unit): Modifier {
    val step by rememberUpdatedState(onStep)
    val feedback by rememberUpdatedState(rememberAppHapticFeedback())
    return pointerInput(Unit) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onHorizontalDrag = { _, delta -> distance += delta },
            onDragEnd = {
                if (kotlin.math.abs(distance) >= 48.dp.toPx()) {
                    step(if (distance < 0) 1L else -1L)
                    feedback()
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun DayThreadScreen(
    mainViewModel: MainViewModel,
    externalAction: String? = null,
    onExternalActionHandled: () -> Unit = {},
    incomingShare: DayThreadIncomingShare? = null,
    onIncomingShareHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val performHaptic = rememberAppHapticFeedback()
    val prefs = remember { context.getSharedPreferences("day_thread", Context.MODE_PRIVATE) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDayText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDay = remember(selectedDayText) { LocalDate.parse(selectedDayText) }
    val timer = remember { ThreadTimer(prefs) }
    val noteAccess = remember { NoteAccess() }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, timer) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) timer.markForPickup()
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) noteAccess.clear()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer.deadline) {
        while (true) {
            now = System.currentTimeMillis()
            today = LocalDate.now()
            delay(if (timer.deadline > 0) 500L else 30000L)
        }
    }
    LaunchedEffect(today) { mainViewModel.loadInitialData() }
    val plan = remember(selectedDay) { DayPlan(prefs, selectedDay) }
    val taskFeed by mainViewModel.dayTaskFeed.collectAsStateWithLifecycle()
    val tasks = (taskFeed as? MainViewModel.DayTaskFeed.Ready)?.tasks.orEmpty()
    val backlog by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val dailyRitualsEnabled by mainViewModel.dailyRitualsEnabled.collectAsStateWithLifecycle()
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
    val overdue = remember(tasks, today) { tasks.filter { it.task.isOverdueOn(today.toString()) } }
    val waiting = backlog.filter { it.task.status != "Done" }
    val completed = remember(tasks, dayRows, selectedDay) {
        val scheduled = dayRows.mapTo(mutableSetOf()) { it.task.id }
        tasks.filter { item ->
            if (item.task.status != "Done") false
            else (item.task.completedAt ?: plan.completedAt(item.task.id).takeIf { it > 0 })?.let { completedAt ->
                java.time.Instant.ofEpochMilli(completedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == selectedDay
            } ?: (item.task.id in scheduled)
        }.sortedBy { it.task.completedAt ?: plan.completedAt(it.task.id) }
    }
    var timelineMode by rememberSaveable { mutableStateOf(prefs.getBoolean("timelineMode", false)) }
    var timelineExpanded by rememberSaveable { mutableStateOf(true) }
    var stack by rememberSaveable {
        mutableStateOf(
            if (externalAction == com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT) {
                arrayListOf("Day thread", "Secret vault")
            } else arrayListOf("Day thread")
        )
    }
    var libraryPanelOpen by rememberSaveable { mutableStateOf(false) }
    var libraryTapCount by remember { mutableIntStateOf(0) }
    var lastLibraryTap by remember { mutableLongStateOf(0L) }
    var libraryTriggerTopPx by remember { mutableFloatStateOf(0f) }
    val screen = stack.last()
    val wallpaper by mainViewModel.homeWallpaper.collectAsStateWithLifecycle()
    val glassBackground by mainViewModel.glassBackground.collectAsStateWithLifecycle()
    val systemDarkAppearance = com.example.alivetasks.ui.theme.LocalDarkAppearance.current
    val kind = screen.substringBefore("/")
    val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val glassTheme = themePreference == com.example.alivetasks.ui.theme.ThemePreference.GLASS.value
    val glassFinish by mainViewModel.glassFinish.collectAsStateWithLifecycle()
    val overlayGlassFinish by mainViewModel.overlayGlassFinish.collectAsStateWithLifecycle()
    val overlayWallpaperOpacity by mainViewModel.overlayWallpaperOpacity.collectAsStateWithLifecycle()
    val opacity by mainViewModel.wallpaperOpacity.collectAsStateWithLifecycle()
    val image = rememberWallpaper(wallpaper)
    val glassUsesDarkAppearance = glassTheme && useDarkGlass(image, opacity, fallbackDark = wallpaper != null || glassBackground.dark)
    val pageDarkAppearance = if (glassTheme) glassUsesDarkAppearance else systemDarkAppearance
    if (glassTheme) {
        val view = androidx.compose.ui.platform.LocalView.current
        val window = (context as android.app.Activity).window
        DisposableEffect(window, view, systemDarkAppearance) {
            val bars = androidx.core.view.WindowCompat.getInsetsController(window, view)
            onDispose { bars.isAppearanceLightStatusBars = !systemDarkAppearance }
        }
        LaunchedEffect(window, view, glassUsesDarkAppearance) {
            androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !glassUsesDarkAppearance
        }
    }
    val id = screen.substringAfter("/", "")
    LaunchedEffect(kind, id) {
        if (kind !in setOf("Note", "Edit note") || noteAccess.unlockedId != id) noteAccess.clear()
    }
    var creationTray by rememberSaveable { mutableStateOf<String?>(null) }
    var assignProjectTaskId by rememberSaveable(screen) { mutableStateOf<String?>(null) }
    var focusLinkPicker by rememberSaveable(id) { mutableStateOf<CaptureLink?>(null) }
    val collapseTaskGroupsByDefault by mainViewModel.collapseTaskGroupsByDefault.collectAsStateWithLifecycle()
    val taskFilters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter(selection = "Today") }
    val projectFilters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
    val noteFilters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
    val isCollection = kind in setOf("All tasks", "Projects", "Notes")
    val visit: (String) -> Unit = { destination ->
        libraryPanelOpen = false
        libraryTapCount = 0
        when {
            destination == "All tasks/Inbox" || destination == "All tasks/Due" -> {
                taskFilters.selection = destination.substringAfter("/")
                stack = arrayListOf("Day thread", "All tasks")
            }
            destination.startsWith("Assign project/") -> assignProjectTaskId = destination.substringAfter("/")
            destination.startsWith("Timeline/") -> {
                selectedDayText = destination.substringAfter("Timeline/")
                stack = arrayListOf("Day thread")
            }
            destination == "Create project" || destination == "Create note" ||
                destination.substringBefore("/") in setOf("Create project note", "Create task note", "Create task project") -> creationTray = destination
            destination.startsWith("Focus/") -> stack = ArrayList(stack + "Energy/${destination.substringAfter("Focus/")}")
            destination != screen -> stack = ArrayList(stack + destination)
        }
    }
    val toggleLibrary: () -> Unit = {
        val tappedAt = android.os.SystemClock.elapsedRealtime()
        libraryTapCount = if (tappedAt - lastLibraryTap <= 420L) libraryTapCount + 1 else 1
        lastLibraryTap = tappedAt
        if (libraryTapCount >= 3) visit("Secret vault")
        else libraryPanelOpen = !libraryPanelOpen
    }
    val back: () -> Unit = { if (stack.size > 1) stack = ArrayList(stack.dropLast(1)) }
    var sheet by rememberSaveable { mutableStateOf("") }
    var addingHabit by rememberSaveable { mutableStateOf(false) }
    var quickCapture by rememberSaveable { mutableStateOf(false) }
    var shortcutQuickAdd by rememberSaveable { mutableStateOf(false) }
    var habitAwaitingHistoryConfirmation by remember { mutableStateOf<Habit?>(null) }
    LaunchedEffect(dailyRitualsEnabled) {
        if (!dailyRitualsEnabled) {
            addingHabit = false
            habitAwaitingHistoryConfirmation = null
            stack = ArrayList(stack.filterNot { it.substringBefore("/") == "Habits" })
        }
    }
    var shareAwaitingConfirmation by remember { mutableStateOf<DayThreadIncomingShare?>(null) }
    LaunchedEffect(externalAction, tasks) {
        when (externalAction) {
            com.example.alivetasks.widget.TaskWidgetProvider.ACTION_ADD_TASK,
            "com.example.alivetasks.ACTION_ADD_TASK" -> quickCapture = true
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_NOTE,
            "com.example.alivetasks.ACTION_ADD_NOTE" -> visit("Create note")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_PROJECT -> visit("Create project")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_HABIT -> addingHabit = dailyRitualsEnabled
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_NOTE -> visit("Notes")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT -> {
                libraryPanelOpen = false
                libraryTapCount = 0
                creationTray = null
                sheet = ""
                addingHabit = false
                quickCapture = false
                shortcutQuickAdd = false
                stack = arrayListOf("Day thread", "Secret vault")
            }
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_QUICK_ADD -> {
                libraryPanelOpen = false
                shortcutQuickAdd = true
            }
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_START_FOCUS ->
                tasks.firstOrNull { it.task.status != "Done" }?.let { visit("Focus/${it.task.id}") }
            else -> {
                val notePrefix = "${com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_NOTE}/"
                val itemPrefix = "${com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_ITEM}/"
                when {
                    externalAction?.startsWith(notePrefix) == true -> visit("Note/${externalAction.removePrefix(notePrefix)}")
                    externalAction?.startsWith(itemPrefix) == true -> {
                        val target = externalAction.removePrefix(itemPrefix)
                        val id = target.substringAfter('/')
                        val route = when (target.substringBefore('/')) {
                            "TASK" -> "Task"
                            "PROJECT" -> "Project"
                            "HABIT" -> "Habits"
                            else -> "Note"
                        }
                        if (route != "Habits" || dailyRitualsEnabled) visit("$route/$id")
                    }
                }
            }
        }
        if (externalAction != null) onExternalActionHandled()
    }
    LaunchedEffect(incomingShare) {
        if (incomingShare != null) {
            shareAwaitingConfirmation = incomingShare
            onIncomingShareHandled()
        }
    }
    val openQuickCapture: () -> Unit = {
        quickCapture = true
    }
    val chooseHomeAdd: (HomeAddChoice) -> Unit = { choice ->
        when (choice) {
            HomeAddChoice.HABIT -> addingHabit = dailyRitualsEnabled
            HomeAddChoice.PROJECT -> visit("Create project")
            HomeAddChoice.NOTE -> visit("Create note")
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
    val feedbackHost = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()
    val showFeedback: (String) -> Unit = { message ->
        feedbackScope.launch {
            // Leave an actionable Undo visible while an informational message waits its turn.
            if (feedbackHost.currentSnackbarData?.visuals?.actionLabel == null) {
                feedbackHost.currentSnackbarData?.dismiss()
            }
            feedbackHost.showSnackbar(message)
        }
    }
    val undoContext = remember(kind, selectedDay) { Any() }
    val activeUndoContext by rememberUpdatedState(undoContext)
    DisposableEffect(undoContext) {
        onDispose {
            feedbackHost.currentSnackbarData?.let { if (it.visuals.actionLabel != null) it.dismiss() }
        }
    }
    val complete: (TaskWithRelatedNames) -> Unit = { entry ->
        val task = entry.task
        val markingDone = task.status != "Done"
        if (timer.taskId == task.id) timer.end()
        if (kind == "Day thread" || kind == "All tasks" || kind == "Task") {
            mainViewModel.changeTaskStatusWithUndo(task.id, markingDone) { receipt ->
                plan.recordCompletion(task.id, markingDone)
                if (activeUndoContext === undoContext) feedbackScope.launch {
                    feedbackHost.currentSnackbarData?.dismiss()
                    val result = feedbackHost.showSnackbar(
                        message = if (markingDone) "Task completed" else "Task reopened",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        mainViewModel.undoTaskCompletion(receipt) { restored ->
                            if (restored) plan.recordCompletion(task.id, !markingDone)
                            else if (activeUndoContext === undoContext) showFeedback("Task changed. Couldn’t undo.")
                        }
                    }
                }
            }
        } else {
            plan.recordCompletion(task.id, markingDone)
            mainViewModel.updateTaskStatus(task.id, markingDone)
        }
    }
    val taskNotes = remember(notes.notes) {
        notes.notes.flatMap { item -> item.note.links().map { taskId -> taskId to item } }
            .groupBy({ it.first }, { it.second })
    }
    val row: @Composable (TaskWithRelatedNames) -> Unit = { item ->
        val linked = taskNotes[item.task.id].orEmpty()
        val focused = timer.taskId == item.task.id
        val elapsed = timer.elapsed(now)
        ThreadRow(item, plan.estimateOrNull(item.task.id), linked.size,
            { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${item.task.id}") },
            { visit("Task/${item.task.id}") }, { visit("Project/${item.task.projectId}") },
            { visit("Energy/${item.task.id}") }, { complete(item) },
            railStartsAtDot = pending.firstOrNull()?.task?.id == item.task.id,
            focusElapsed = if (focused) "%02d:%02d elapsed".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L) else null,
            focusControl = if (focused) ({ visit("Energy/${item.task.id}") }) else null,
            focusPaused = focused && timer.deadline == 0L)
    }
    val item = tasks.find { it.task.id == id }
    val state = rememberSaveableStateHolder()
    val wallpaperPlacement = remember(image) { mutableStateOf<WallpaperPlacement?>(null) }
    CompositionLocalProvider(
        LocalHomeGlass provides glassTheme,
        LocalGlassWallpaper provides image,
        LocalWallpaperPlacement provides wallpaperPlacement,
        LocalWallpaperOpacity provides opacity,
        LocalGlassBackground provides glassBackground,
        LocalGlassFinish provides glassFinish,
        LocalOverlayGlassFinish provides overlayGlassFinish,
        LocalOverlayWallpaperOpacity provides overlayWallpaperOpacity,
        LocalOverlayFrostedWallpaper provides rememberFrostedWallpaper(
            image.takeIf { glassTheme && overlayWallpaperOpacity > 0f }, overlayGlassFinish
        ),
        LocalFrostedWallpaper provides rememberFrostedWallpaper(if (glassTheme) image else null, glassFinish),
        com.example.alivetasks.ui.theme.LocalDarkAppearance provides pageDarkAppearance
    ) {
    ThreadTheme(feedback = showFeedback) {
        ThemedDatePickerHost {
        val drag = remember(selectedDay, timelineMode, timelineExpanded) { DayTaskDrag() }
        val floatingNavEnabled by mainViewModel.floatingNavEnabled.collectAsStateWithLifecycle()
        val hasDock = floatingNavEnabled && isFloatingNavRoute(kind)
        val showDock = hasDock && !libraryPanelOpen && drag.active == null && !quickCapture && sheet.isEmpty()
        val bottomAction = when (kind) {
            "All tasks" -> "Add task"
            "Projects" -> "Add project"
            "Notes" -> "Add note"
            "Habits" -> "Add habit"
            else -> null
        }
        val showCaptureButton = kind == "Day thread" && !selectedDay.isBefore(today)
        Box(Modifier.fillMaxSize().dayHomeBackground(wallpaperSelected = wallpaper != null)) {
        HomeWallpaper(image, glassTheme)
        state.SaveableStateProvider(screen) {
            val openDatePicker = LocalThemedDatePicker.current
            val openDoneTrailDatePicker = LocalDoneTrailDatePicker.current
            val filters = when (kind) {
                "Projects" -> projectFilters
                "Notes" -> noteFilters
                else -> taskFilters
            }
            val scroll = if (kind == "Day thread") dayState else rememberLazyListState()
            val noteEditor = kind in setOf("Edit note", "Create note", "Create project note")
            val pendingIds = remember(pending) { pending.map { it.task.id } }
            val pendingById = remember(pending) { pending.associateBy { it.task.id } }
            val displayedPending = drag.previewOrder?.mapNotNull(pendingById::get) ?: pending
            fun previewTaskOrder(task: Task, point: Offset) {
                if (timelineMode || drag.inbox.contains(point)) return
                val ids = drag.previewOrder ?: pendingIds
                val from = ids.indexOf(task.id)
                if (from < 0) return
                val target = drag.tasks.entries.firstOrNull { (id, bounds) ->
                    id != task.id && bounds.contains(point) && bounds.height > 0f
                } ?: return
                val to = ids.indexOf(target.key)
                if (to < 0 || (to > from && point.y < target.value.center.y) ||
                    (to < from && point.y > target.value.center.y)) return
                val previousSwap = drag.lastSwapY
                if (previousSwap != null && kotlin.math.abs(point.y - previousSwap) < 12f) return
                drag.lastSwapY = point.y
                drag.previewOrder = ids.toMutableList().apply { add(to, removeAt(from)) }
            }
            val density = LocalDensity.current
            LaunchedEffect(drag.active?.id) {
                while (drag.active != null) {
                    val y = drag.point.y
                    val viewport = drag.viewport
                    if (!drag.inbox.contains(drag.point) && viewport.height > 0f) {
                        val edge = with(density) { 64.dp.toPx() }
                        val step = with(density) { 11.dp.toPx() }
                        when {
                            y < viewport.top + edge -> scroll.scrollBy(-step)
                            y > viewport.bottom - edge -> scroll.scrollBy(step)
                        }
                    }
                    delay(16)
                }
            }
            fun schedule(task: Task, minute: Int, duration: Int) {
                val minutes = duration.coerceIn(MinTaskDuration, 1439)
                val startMinute = minute.coerceIn(0, 1439 - minutes)
                val start = LocalTime.ofSecondOfDay(startMinute * 60L)
                val end = LocalTime.ofSecondOfDay((startMinute + minutes) * 60L)
                mainViewModel.setDayThreadSchedule(task.id, selectedDay.toString(), start.toString(), end.toString()) { saved ->
                    if (saved) {
                        plan.allocate(task.id, minutes)
                        showFeedback("Scheduled ${start}–${end}")
                    } else showFeedback("Couldn’t update the task time")
                }
            }
            fun dropTask(task: Task, point: Offset) {
                when {
                    drag.inbox.contains(point) -> {
                        mainViewModel.setDayThreadSchedule(task.id, null, null, null) { saved ->
                            showFeedback(if (saved) "Moved to Inbox" else "Couldn’t move task to Inbox")
                        }
                    }
                    timelineMode -> {
                        val duration = taskDuration(task, plan.estimate(task.id)).coerceAtLeast(MinTaskDuration)
                        val minute = drag.timelineMinute(point, duration)
                        if (minute != null) {
                            schedule(task, minute, duration)
                        } else if (drag.tasks.entries.any { it.key in drag.anytime && it.value.contains(point) }) {
                            mainViewModel.setDayThreadSchedule(task.id, selectedDay.toString(), null, null) { saved ->
                                showFeedback(if (saved) "Moved to Anytime" else "Couldn’t move task")
                            }
                        }
                    }
                    else -> {
                        val order = drag.previewOrder
                        if (order != null && order.toSet() == pendingIds.toSet() && order != pendingIds) {
                            plan.prioritize(order)
                            performHaptic()
                        }
                    }
                }
            }
            val dateSwipe = if (kind == "Day thread") Modifier.dayThreadSwipes { step ->
                selectedDayText = selectedDay.plusDays(step).toString()
            } else Modifier
            if (kind == "Secret vault") SecretVaultScreen(back) else Box(Modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .onGloballyPositioned { drag.viewport = it.boundsInRoot() }
                    .then(dateSwipe)
                    .then(if (noteEditor || kind.startsWith("Create") || kind == "Edit task" || kind == "Edit project") Modifier.imePadding() else Modifier),
                    state = scroll,
                    userScrollEnabled = kind != "Focus" && kind != "Energy",
                    contentPadding = PaddingValues(
                        start = if (isCollection) 24.dp else 26.dp,
                        end = if (isCollection) 24.dp else 26.dp,
                        top = if (isCollection) 8.dp else 14.dp,
                        bottom = when {
                            hasDock && feedbackHost.currentSnackbarData != null -> 160.dp
                            !hasDock && bottomAction != null && isFloatingNavRoute(kind) -> 144.dp
                            hasDock || bottomAction != null -> 96.dp
                            showCaptureButton && feedbackHost.currentSnackbarData != null -> 172.dp
                            showCaptureButton -> 100.dp
                            feedbackHost.currentSnackbarData != null -> 80.dp
                            else -> 14.dp
                        }),
                    verticalArrangement = Arrangement.spacedBy(when (kind) {
                        "Day thread" -> 0.dp
                        "All tasks", "Projects", "Notes" -> 8.dp
                        else -> 10.dp
                    })) {
                    if (kind !in setOf("Day thread", "Done Trail", "Library", "Settings", "All tasks", "Habits", "Projects", "Notes", "Project", "Task", "Note", "Focus", "Energy", "Edit note", "Create note", "Create project note")) {
                        item {
                            ThemedBackButton(
                                "←  ${stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/")}",
                                back
                            )
                        }
                    }
                    when (kind) {
                        "Day thread" -> {
                            when (taskFeed) {
                                MainViewModel.DayTaskFeed.Loading -> {
                                    item {
                                        DayThreadHeading("Day thread")
                                        Spacer(Modifier.height(16.dp))
                                        LinearProgressIndicator(Modifier.fillMaxWidth())
                                        BodyCaption("Loading your tasks…", Modifier.padding(top = 8.dp))
                                    }
                                    return@LazyColumn
                                }
                                MainViewModel.DayTaskFeed.Failed -> {
                                    item {
                                        DayThreadHeading("Couldn’t load tasks")
                                        BodyCaption("Try reading your saved tasks again.", Modifier.padding(vertical = 8.dp))
                                        Command("Try again", primary = true, action = mainViewModel::retryTaskRead)
                                    }
                                    return@LazyColumn
                                }
                                is MainViewModel.DayTaskFeed.Ready -> Unit
                            }
                            val isPast = selectedDay < today
                            val historicalIds = if (isPast) completed.mapTo(hashSetOf()) { it.task.id } else emptySet()
                            val historicalRows = if (isPast) {
                                val end = selectedDay.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                                val scheduled = dayRows.filter {
                                    it.task.status != "Done" || it.task.id in historicalIds ||
                                        (it.task.completedAt ?: plan.completedAt(it.task.id)) >= end
                                }
                                (scheduled + completed).distinctBy { it.task.id }
                            } else emptyList()
                            val done = if (isPast) historicalIds.size else dayRows.size - pending.size
                            val total = if (isPast) historicalRows.size else dayRows.size
                            val trailCount = completed.size
                            val allComplete = !isPast && dayRows.isNotEmpty() && pending.isEmpty()
                            val active = tasks.find { it.task.id == timer.taskId && it.task.status != "Done" }
                            val heading = when {
                                allComplete -> "You did enough."
                                isPast -> if (selectedDay.dayOfWeek.value >= 6) "Recovery day" else "Day thread"
                                active != null && timer.needsPickup -> "Pick up where you left off."
                                dayRows.isNotEmpty() && pending.isNotEmpty() && done.toFloat() / dayRows.size >= .75f -> "Finish the day."
                                active != null -> "In your flow."
                                selectedDay.dayOfWeek.value >= 6 -> "Recovery day"
                                else -> "Day thread"
                            }
                            item {
                                Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val headerRadius = 12.dp
                                    val headerChipShape = RoundedCornerShape(headerRadius)
                                    Row(
                                        Modifier.clip(headerChipShape).dayHomeGlass(headerRadius, Tile, balanceReflection = true)
                                            .appHapticClickable { openDatePicker(selectedDay) { selectedDayText = it.toString() } }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val dayLabel = when (selectedDay) {
                                            today -> "Today"
                                            today.minusDays(1) -> "Yesterday"
                                            today.plusDays(1) -> "Tomorrow"
                                            else -> selectedDay.format(DateTimeFormatter.ofPattern("EEEE"))
                                        }
                                        val dateLabel = selectedDay.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                                        Text("$dayLabel, $dateLabel".uppercase(),
                                            color = Ink, fontFamily = PlexMonoFamily, fontSize = 11.sp, maxLines = 1)
                                        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    LibraryTrigger(
                                        onClick = null,
                                        modifier = Modifier.onGloballyPositioned {
                                            libraryTriggerTopPx = it.positionInRoot().y
                                        }
                                    )
                                }
                                if (selectedDay != today) {
                                    ThemedBackButton("Back to today", onClick = {
                                        selectedDayText = today.toString()
                                    })
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) { DayThreadHeading(heading) }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Heading("$done/$total")
                                        Caption("DONE")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                DayProgress(done, total)
                                if (allComplete) {
                                    Spacer(Modifier.height(16.dp))
                                    Caption("ALL PLANNED TASKS COMPLETE")
                                    Spacer(Modifier.height(16.dp))
                                    Text("Your day’s work is done.\nMake a little room for yourself.",
                                        color = Ink, fontFamily = ManropeFamily, fontSize = 22.sp, lineHeight = 29.sp)
                                    Spacer(Modifier.height(8.dp))
                                    BodyCaption("No need to fill the space with another task.")
                                    Spacer(Modifier.height(16.dp))
                                    Text("Look at tomorrow →", Modifier.appHapticClickable { visit("Timeline/${selectedDay.plusDays(1)}") },
                                        color = Accent, fontFamily = ManropeFamily, fontSize = 14.sp)
                                    Spacer(Modifier.height(16.dp))
                                    Text("View $trailCount completed ${if (trailCount == 1) "task" else "tasks"} ↗",
                                        Modifier.appHapticClickable { visit("Done Trail") }, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                                } else {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        if (selectedDay.dayOfWeek.value >= 6) "Rest is part of making progress." else "A little progress, every day.",
                                        color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp
                                    )
                                    if (dailyRitualsEnabled) {
                                        Spacer(Modifier.height(16.dp))
                                        if (isPast) PastRitualRows(habits, plan, { visit("Habits") }, toggle)
                                        else RitualCards(habits, selectedDay, plan, { visit("Habits") }, mainViewModel::updateHabit, toggle)
                                    }
                                }
                            }
                            val toolbar: @Composable () -> Unit = {
                                Column(Modifier.fillMaxWidth()) {
                                    val showPlan = !isPast && !allComplete
                                    val toolbarPadding = if (showPlan) 14.dp else 6.dp
                                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = toolbarPadding)) {
                                        val buttonSize = if (maxWidth < 320.dp) 34.dp else 42.dp
                                        val toolbarHeight = 38.dp
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            if (showPlan) {
                                                Box(
                                                    Modifier.height(toolbarHeight).clip(RoundedCornerShape(12.dp))
                                                        .dayHomeGlass(12.dp, Tile, balanceReflection = true).appHapticClickable { sheet = "Budget" }
                                                        .padding(horizontal = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text("Plan day ↗", color = Ink, fontFamily = ManropeFamily,
                                                            fontSize = 11.sp, maxLines = 1)
                                                        val estimated = dayRows.mapNotNull { plan.estimateFor(it.task) }
                                                        if (estimated.isNotEmpty()) {
                                                            Text("${estimated.sum()}/${plan.capacity} estimated", color = Muted,
                                                                fontSize = 8.sp, maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Row(
                                                Modifier.height(toolbarHeight).clip(RoundedCornerShape(12.dp))
                                                    .dayHomeGlass(12.dp, Tile, balanceReflection = true).padding(horizontal = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (showPlan) {
                                                    DayToolbarAction("Overdue", Icons.Outlined.Schedule, buttonSize,
                                                        count = overdue.size, countColor = RailRed, pulse = overdue.isNotEmpty()) { visit("All tasks/Due") }
                                                    DayToolbarAction("Inbox", Icons.Outlined.Inbox, buttonSize,
                                                        count = waiting.size) { visit("All tasks/Inbox") }
                                                }
                                                DayToolbarAction("Search", Icons.Outlined.Search, buttonSize) { visit("Search") }
                                                if (timelineMode) DayToolbarAction(
                                                    if (timelineExpanded) "Collapse timeline" else "Expand timeline",
                                                    if (timelineExpanded) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
                                                    buttonSize
                                                ) { timelineExpanded = !timelineExpanded }
                                                DayToolbarAction(
                                                    if (timelineMode) "Switch to list" else "Switch to calendar timeline",
                                                    if (timelineMode) Icons.AutoMirrored.Outlined.FormatListBulleted else Icons.Outlined.CalendarMonth,
                                                    buttonSize
                                                ) {
                                                    timelineMode = !timelineMode
                                                    prefs.edit().putBoolean("timelineMode", timelineMode).apply()
                                                }
                                            }
                                        }
                                    }
                                    if (showPlan) {
                                        val overBy = dayRows.sumOf { plan.estimateFor(it.task) ?: 0 } - plan.capacity
                                        if (overBy > 0) {
                                            Text("${overBy}m over budget",
                                                Modifier.appHapticClickable { sheet = "Budget" }.padding(top = 4.dp),
                                                color = RailRed, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                            stickyHeader(key = "day-toolbar") { toolbar() }
                            if (!isPast && !allComplete && done > 0 && pending.size == 1) item { Caption("ONE TASK LEFT") }
                            val taskRow: @Composable (TaskWithRelatedNames, String, Boolean, Boolean) -> Unit = { entry, timeLabel, drawRail, first ->
                                val linked = taskNotes[entry.task.id].orEmpty()
                                val focused = !isPast && timer.taskId == entry.task.id
                                val elapsed = timer.elapsed(now)
                                ThreadRow(entry, plan.estimateOrNull(entry.task.id), linked.size,
                                    { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${entry.task.id}") },
                                    { visit("Task/${entry.task.id}") }, { entry.task.projectId?.let { visit("Project/$it") } },
                                    { visit("Energy/${entry.task.id}") }, { complete(entry) },
                                    timeLabel = timeLabel, drawRail = drawRail,
                                    focusElapsed = if (focused) "%02d:%02d elapsed".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L) else null,
                                    focusControl = if (focused) ({ visit("Energy/${entry.task.id}") }) else null,
                                    focusPaused = focused && timer.deadline == 0L,
                                    railStartsAtDot = first,
                                    pastDone = if (isPast) entry.task.id in historicalIds else null,
                                    titleAction = if (!isPast && entry.task.status != "Done") {
                                        {
                                            val task = entry.task
                                            val estimate = plan.estimateFor(task)
                                            if (timelineMode) {
                                                TaskDurationHandle(task, estimate, showSchedule = false) { _, duration ->
                                                    plan.allocate(task.id, duration)
                                                }
                                            } else {
                                                ListScheduleButton(task, selectedDay, estimate) { date, endDate, start, end, repeat ->
                                                    mainViewModel.setDayThreadSchedule(task.id, date.toString(),
                                                        start?.toString(), end?.toString(), endDate.toString(), repeat) { saved ->
                                                        if (saved) {
                                                            if (start != null && end != null && date == endDate) {
                                                                val targetPlan = if (date == selectedDay) plan else DayPlan(prefs, date)
                                                                targetPlan.allocate(task.id, java.time.Duration.between(start, end).toMinutes().toInt())
                                                            } else if (estimate != null && date != selectedDay) {
                                                                DayPlan(prefs, date).allocate(task.id, estimate)
                                                            }
                                                            showFeedback("Schedule updated")
                                                        } else showFeedback("Couldn’t update the task time")
                                                    }
                                                }
                                            }
                                        }
                                    } else null,
                                    listLayout = !timelineMode)
                            }
                            if (isPast && historicalRows.isEmpty()) item {
                                BodyCaption(
                                    "No tasks were scheduled or completed on this date.",
                                    Modifier.padding(vertical = 8.dp)
                                )
                            }
                            if (timelineMode) item {
                                FixedDayTimeline(
                                    tasks = if (isPast) historicalRows else dayRows,
                                    expanded = timelineExpanded,
                                    day = selectedDay,
                                    dayStartHour = prefs.getInt(CalendarStartHourKey, 0),
                                    dayEndHour = prefs.getInt(CalendarEndHourKey, 24),
                                    editable = !isPast,
                                    drag = drag,
                                    estimate = { plan.estimate(it) },
                                    onOpen = { visit("Task/${it.id}") },
                                    onFocus = { visit("Energy/${it.id}") },
                                    onComplete = complete,
                                    onDrop = ::dropTask,
                                    onCreate = { name, range, emoji, result ->
                                        mainViewModel.createTask(
                                            name = name, description = null, startDate = selectedDay.toString(),
                                            endDate = null, projectId = null, priority = null,
                                            startTime = formatCalendarMinute(range.first, true), endTime = formatCalendarMinute(range.last, true),
                                            emoji = emoji
                                        ) { saved ->
                                            if (saved) showFeedback("Scheduled task added")
                                            result(saved)
                                        }
                                    }
                                ) { entry, first ->
                                    val task = entry.task
                                    if (isPast || task.status == "Done") taskRow(entry, "", true, first)
                                    else key(task.id) {
                                        DraggableDayTask(task, drag, anytime = true, drop = ::dropTask) {
                                            taskRow(entry, "", true, first)
                                        }
                                    }
                                }
                            } else if (isPast) {
                                itemsIndexed(historicalRows, key = { _, entry -> entry.task.id }, contentType = { _, _ -> "historical-task" }) { index, entry ->
                                    taskRow(entry, parseThreadTime(entry.task.startTime)?.formatThreadTime(LocalUse24HourTime.current) ?: "ANYTIME", true, index == 0)
                                }
                            } else if (pending.isNotEmpty()) {
                                itemsIndexed(displayedPending, key = { _, entry -> entry.task.id }, contentType = { _, _ -> "day-task" }) { _, entry ->
                                    Box(Modifier.animateItem()) {
                                        DraggableDayTask(entry.task, drag, anytime = false, drop = ::dropTask,
                                            move = ::previewTaskOrder) {
                                            taskRow(entry, parseThreadTime(entry.task.startTime)?.formatThreadTime(LocalUse24HourTime.current) ?: "ANYTIME", true,
                                                displayedPending.firstOrNull()?.task?.id == entry.task.id)
                                        }
                                    }
                                }
                            }
                            if (selectedDay >= today && pending.isEmpty() && !allComplete) item {
                                Heading(if (selectedDay == today) "No tasks planned today" else "No tasks planned for this date")
                                BodyCaption("Capture a task now or schedule one from the Inbox.", Modifier.padding(vertical = 8.dp))
                                CommandStrip {
                                    if (selectedDay != today) Command("Plan a task", primary = true) { visit("Create dated task/$selectedDay") }
                                    Command("Inbox") { visit("All tasks/Inbox") }
                                }
                            }
                            if (!isPast && trailCount > 0 && !allComplete) item {
                                Record(
                                    "✓  $trailCount completed ${if (trailCount == 1) "task" else "tasks"}",
                                    "Open Done Trail ↗"
                                ) { visit("Done Trail") }
                            }
                        }
                        "Focus", "Energy" -> item {
                            if (item != null) {
                                val task = item.task
                                val linked = taskNotes[task.id].orEmpty()
                                val noteLabel = when (linked.size) {
                                    0 -> "Add a note"
                                    1 -> linked.single().note.let { if (it.isEncrypted) "Locked note" else it.title.ifBlank { "Untitled note" } }
                                    else -> "${linked.size} linked notes"
                                }
                                FocusDeck(
                                    item, timer, now, plan.estimateOrNull(id), mainViewModel.focusLayoutPreference.collectAsStateWithLifecycle().value,
                                    noteLabel, item.projectName ?: "Add a project", Modifier.fillParentMaxHeight(),
                                    details = { visit("Task/$id") },
                                    openNotes = {
                                        when (linked.size) {
                                            0 -> focusLinkPicker = CaptureLink.NOTE
                                            1 -> visit("Note/${linked.single().note.id}")
                                            else -> focusLinkPicker = CaptureLink.NOTE
                                        }
                                    },
                                    openProject = {
                                        val projectId = task.projectId
                                        if (projectId != null && item.projectName != null) visit("Project/$projectId")
                                        else focusLinkPicker = CaptureLink.PROJECT
                                    },
                                    back = back
                                )
                            } else {
                                ThemedBackButton("← BACK", back)
                                Caption("Task unavailable")
                            }
                        }
                        "Done Trail" -> {
                            val markedDays = tasks.mapNotNullTo(mutableSetOf()) { entry ->
                                val task = entry.task
                                if (task.status != "Done") return@mapNotNullTo null
                                (task.completedAt ?: plan.completedAt(task.id))?.let {
                                    java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                } ?: task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            }
                            if (completed.isNotEmpty()) markedDays.add(selectedDay)
                            val rows = completed
                            item {
                                Column(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ThemedBackButton("← FINISH THE DAY", back)
                                        val dateLabel = selectedDay.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
                                        Row(
                                            Modifier.clip(RoundedCornerShape(12.dp)).background(Tile)
                                                .appHapticClickable {
                                                    openDoneTrailDatePicker(selectedDay, markedDays) { selectedDayText = it.toString() }
                                                }.padding(horizontal = 8.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(dateLabel, color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp)
                                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null,
                                                modifier = Modifier.size(14.dp), tint = Ink)
                                        }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    DayThreadHeading("Done Trail")
                                    Spacer(Modifier.height(4.dp))
                                    val countLabel = when (rows.size) {
                                        0 -> "No tasks completed on this date."
                                        1 -> "1 task completed."
                                        else -> "${rows.size} tasks completed."
                                    }
                                    Text(countLabel, color = Ink, fontFamily = ManropeFamily, fontSize = 18.sp, lineHeight = 24.sp)
                                    if (rows.isNotEmpty()) {
                                        Text("Small steps, now behind you.", color = Muted,
                                            fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 20.sp)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                            if (rows.isNotEmpty()) item {
                                HorizontalDivider(color = Muted.copy(alpha = 0.28f))
                                Spacer(Modifier.height(8.dp))
                                val use24HourTime = LocalUse24HourTime.current
                                Column {
                                    rows.forEach { completedTask ->
                                        val at = completedTask.task.completedAt?.let { millis ->
                                            java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
                                                .toLocalTime().formatThreadTime(use24HourTime)
                                        } ?: "COMPLETED"
                                        val noteCount = taskNotes[completedTask.task.id]?.size ?: 0
                                        val details = buildString {
                                            append(completedTask.projectName ?: "Personal")
                                            plan.estimateOrNull(completedTask.task.id)?.let { append(" · ${it}m") }
                                            if (noteCount > 0) append(" · $noteCount note${if (noteCount == 1) "" else "s"} ↗")
                                        }
                                        DoneTrailEntry(
                                            at, completedTask.task.taskName, details,
                                            { visit("Task/${completedTask.task.id}") },
                                            { complete(completedTask) }
                                        )
                                    }
                                }
                            }
                        }
                        else -> threadLibrary(kind, id, filters, selectedDay, tasks, deletedTasks, projects + archived, notes, deletedNotes, allHabits, plan, timer, visit,
                            row, toggle, complete,
                            if (stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/") == "Library") "← LIBRARY" else "← DAY THREAD",
                            dailyRitualsEnabled, collapseTaskGroupsByDefault, mainViewModel, back, noteAccess, hasFloatingNav = hasDock)
                    }
                }
                if (!hasDock && isFloatingNavRoute(kind) && bottomAction != null && !quickCapture && sheet.isEmpty()) {
                    ThreadGlassPanel(
                        16.dp,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 21.dp, bottom = if (feedbackHost.currentSnackbarData != null) 150.dp else 80.dp),
                        horizontalEdgeHighlights = true
                    ) {
                        ThreadIconCompact("Search everything", Icons.Outlined.Search) { visit("Search") }
                    }
                }
                if (!hasDock && bottomAction != null) {
                    SolidPlusButton(bottomAction,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 18.dp, bottom = if (feedbackHost.currentSnackbarData != null) 88.dp else 18.dp)) {
                        when (kind) {
                            "All tasks" -> quickCapture = true
                            "Projects" -> visit("Create project")
                            "Notes" -> visit("Create note")
                            "Habits" -> addingHabit = dailyRitualsEnabled
                        }
                    }
                }
                if (!hasDock && showCaptureButton && !libraryPanelOpen && drag.active == null) {
                    HomeRadialAdd("Quick capture", chooseHomeAdd, showHabits = dailyRitualsEnabled,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 18.dp, bottom = if (feedbackHost.currentSnackbarData != null) 88.dp else 18.dp),
                        onClick = openQuickCapture)
                }
                if (kind == "Day thread") {
                    LibraryPanelOverlay(
                        isOpen = libraryPanelOpen,
                        showTrigger = { scroll.firstVisibleItemIndex == 0 },
                        taskCount = tasks.size,
                        habitCount = habits.size.takeIf { dailyRitualsEnabled },
                        projectCount = projects.size + archived.size,
                        noteCount = notes.notes.size,
                        triggerTopPx = { libraryTriggerTopPx },
                        dismiss = { libraryPanelOpen = false; libraryTapCount = 0 },
                        toggle = toggleLibrary,
                        navigate = visit
                    )
                }
                TaskDragOverlay(drag, Modifier.matchParentSize(), showCard = !timelineMode)
                ThreadFeedbackHost(
                    state = feedbackHost,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = if (showDock) 86.dp else 12.dp)
                )
            }
        }
        if (showDock) {
            FloatingDayNav(
                route = kind,
                onSearch = { visit("Search") },
                onSelect = { destination ->
                    libraryPanelOpen = false
                    stack = if (destination == "Day thread") arrayListOf("Day thread")
                        else arrayListOf("Day thread", destination)
                },
                addLabel = when (kind) {
                    "Projects" -> "New project"
                    "Notes" -> "New note"
                    "All tasks" -> "New task"
                    else -> "Quick capture"
                },
                showHabits = dailyRitualsEnabled,
                onHomeChoice = chooseHomeAdd.takeIf { kind == "Day thread" },
                onAdd = {
                    when (kind) {
                        "Projects" -> visit("Create project")
                        "Notes" -> visit("Create note")
                        else -> openQuickCapture()
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
            )
        }
        }
        }
        tasks.firstOrNull { it.task.id == assignProjectTaskId && it.task.deletedAt == null }?.task?.let { task ->
            CaptureLinkPicker(
                CaptureLink.PROJECT,
                captureProjectChoices(projects, task.projectId),
                setOfNotNull(task.projectId),
                dismiss = { assignProjectTaskId = null },
                clearLabel = "Personal",
                hint = task.taskName,
                title = "Assign project",
                emptyMessage = "No projects yet."
            ) { ids ->
                assignProjectTaskId = null
                val projectId = ids.singleOrNull()
                if (projectId != task.projectId) {
                    mainViewModel.setTaskProject(task.id, projectId) { saved ->
                        showFeedback(if (!saved) "Couldn’t update the project" else if (projectId == null) "Moved to Personal" else "Project assigned")
                    }
                }
            }
        }
        val focusTask = if (kind == "Focus" || kind == "Energy") tasks.find { it.task.id == id }?.task else null
        if (focusTask != null) {
            when (focusLinkPicker) {
                CaptureLink.PROJECT -> CaptureLinkPicker(
                    CaptureLink.PROJECT, captureProjectChoices(projects, null), emptySet(),
                    dismiss = { focusLinkPicker = null },
                    title = "Add a project",
                    emptyMessage = "No projects yet.",
                    addAction = "Create a project" to {
                        focusLinkPicker = null
                        visit("Create task project/$id")
                    },
                    singleSelection = true
                ) { ids ->
                    ids.singleOrNull()?.let { mainViewModel.setTaskProject(id, it) }
                    focusLinkPicker = null
                }
                CaptureLink.NOTE -> {
                    val linkedNotes = taskNotes[id].orEmpty()
                    val addingNote = linkedNotes.isEmpty()
                    CaptureLinkPicker(
                        CaptureLink.NOTE,
                        captureNoteChoices(if (addingNote) notes.notes else linkedNotes),
                        emptySet(),
                        dismiss = { focusLinkPicker = null },
                        title = if (addingNote) "Add a note" else "Linked notes",
                        emptyMessage = "No notes yet.",
                        addAction = "Create a note" to {
                            focusLinkPicker = null
                            visit("Create task note/$id")
                        },
                        singleSelection = true,
                        choicesOpenScreen = !addingNote
                    ) { ids ->
                        focusLinkPicker = null
                        ids.singleOrNull()?.let { noteId ->
                            if (addingNote) {
                                mainViewModel.linkNoteToTask(noteId, id) { saved ->
                                    showFeedback(if (saved) "Note linked" else "Couldn’t link the note")
                                }
                            } else visit("Note/$noteId")
                        }
                    }
                }
                else -> Unit
            }
        }
        creationTray?.let { destination ->
            val targetId = destination.substringAfter("/", "").ifBlank { null }
            when (destination.substringBefore("/")) {
                "Create project", "Create task project" ->
                    ProjectCaptureSheet(mainViewModel, tasks, dismiss = { creationTray = null }, initialTaskId = targetId)
                else -> {
                    val initialTask = if (destination.startsWith("Create task note/")) tasks.find { it.task.id == targetId }?.task else null
                    val initialProjectId = if (destination.startsWith("Create project note/")) targetId else initialTask?.projectId
                    NoteDraftScreen(null, "", initialProjectId, projects, tasks, mainViewModel,
                        back = { creationTray = null }, captureTray = true, initialTaskId = initialTask?.id)
                }
            }
        }
        if (shortcutQuickAdd) {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            CreationTray(state, dismiss = { shortcutQuickAdd = false }) {
                Heading("Quick Add")
                Spacer(Modifier.height(8.dp))
                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.entries.filter {
                    dailyRitualsEnabled || it != com.example.alivetasks.widget.HomeScreenShortcuts.Capture.HABIT
                }.forEach { capture ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).appHapticClickable {
                            shortcutQuickAdd = false
                            when (capture) {
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.TASK -> quickCapture = true
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.NOTE -> visit("Create note")
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.PROJECT -> visit("Create project")
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.HABIT -> addingHabit = dailyRitualsEnabled
                            }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(androidx.compose.ui.res.painterResource(capture.itemIcon), null, tint = Accent)
                        Text(androidx.compose.ui.res.stringResource(capture.label), color = Ink)
                    }
                }
            }
        }
        if (dailyRitualsEnabled && addingHabit) AddHabitSheet(onDismiss = { addingHabit = false }) { name, icon ->
            mainViewModel.insertHabit(name, icon)
            addingHabit = false
        }
        if (sheet.isNotEmpty()) PlanningSheet(
            dayRows, plan,
            focusedMinutes = { (timer.focusedMillis(it, now) / 60_000L).toInt() },
            move = { visit("Schedule/${it.task.id}") },
            dismiss = { sheet = "" }
        )
        if (quickCapture) {
            TaskCaptureSheet(
                selectedDay = selectedDay,
                projects = projects,
                notes = notes.notes,
                viewModel = mainViewModel,
                onSaved = { scheduled ->
                    quickCapture = false
                    showFeedback(if (scheduled) "Scheduled task saved" else "Task saved to Inbox")
                },
                dismiss = { quickCapture = false }
            )
        }
        habitAwaitingHistoryConfirmation?.takeUnless { !dailyRitualsEnabled || kind == "Secret vault" }?.let { habit ->
            val checked = selectedDay.toString() in plan.history(habit)
            ThreadAlertDialog(
                onDismissRequest = { habitAwaitingHistoryConfirmation = null },
                title = { Text("Edit past check-in?") },
                text = { Text("Change ${habit.name} for ${selectedDay.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}?") },
                confirmButton = {
                    HapticTextButton(onClick = {
                        val revised = plan.reviseHistory(habit, selectedDay)
                        mainViewModel.updateHabit(revised)
                        habitAwaitingHistoryConfirmation = null
                    }) { Text(if (checked) "Undo check-in" else "Mark complete") }
                },
                dismissButton = { HapticTextButton(onClick = { habitAwaitingHistoryConfirmation = null }) { Text("Cancel") } }
            )
        }
        shareAwaitingConfirmation?.takeUnless { kind == "Secret vault" }?.let { share ->
            ThreadAlertDialog(
                onDismissRequest = { shareAwaitingConfirmation = null },
                title = { Text(share.title.orEmpty().ifBlank { "Save shared text?" }) },
                text = { Text(share.text) },
                confirmButton = {
                    HapticTextButton(onClick = {
                        mainViewModel.createNote(share.title.orEmpty().ifBlank { "Shared note" }, share.text)
                        shareAwaitingConfirmation = null
                    }) { Text("Save as note") }
                },
                dismissButton = { HapticTextButton(onClick = { shareAwaitingConfirmation = null }) { Text("Cancel") } }
            )
        }
    }
    }
}

@Composable
private fun LibraryPanelOverlay(
    isOpen: Boolean,
    showTrigger: () -> Boolean,
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    triggerTopPx: () -> Float,
    dismiss: () -> Unit,
    toggle: () -> Unit,
    navigate: (String) -> Unit
) {
    val showAnchor = showTrigger()
    val triggerTop = if (showAnchor || isOpen) with(LocalDensity.current) { triggerTopPx().toDp() } else 0.dp
    val visible = isOpen && triggerTop > 0.dp
    BackHandler(visible, onBack = dismiss)
    AnimatedVisibility(visible, enter = EnterTransition.None, exit = ExitTransition.None) {
        val progress by transition.animateFloat(
            transitionSpec = {
                tween(
                    durationMillis = if (targetState == EnterExitState.Visible) 190 else 150,
                    easing = LinearOutSlowInEasing
                )
            },
            label = "Library panel"
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.matchParentSize()
                    .drawBehind { drawRect(Color.Black, alpha = 0.24f * progress) }
                    .clickable(interactionSource = null, indication = null, onClick = dismiss)
            )
            LibraryQuickPanel(
                taskCount = taskCount,
                habitCount = habitCount,
                projectCount = projectCount,
                noteCount = noteCount,
                progress = { progress },
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(top = (triggerTop - 16.dp).coerceAtLeast(0.dp), end = 8.dp),
                open = { if (visible) navigate(it) }
            )
        }
    }
    if ((showAnchor && triggerTop > 0.dp) || visible) {
        Box(Modifier.fillMaxSize()) {
            LibraryTrigger(
                onClick = toggle,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = triggerTop, end = 26.dp)
            )
        }
    }
}




@Composable
private fun DayToolbarAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    width: Dp,
    count: Int? = null,
    countColor: Color = Accent,
    pulse: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier.width(width).fillMaxHeight().clip(RoundedCornerShape(9.dp))
            .appHapticClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val pulseModifier = if (pulse) {
            val scale by rememberInfiniteTransition(label = "Overdue pulse")
                .animateFloat(1f, 1.18f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "Overdue badge and icon")
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
        } else Modifier
        Icon(icon, if (count == null) label else "$label, $count tasks",
            tint = if (count == null) Ink else countColor, modifier = Modifier.size(19.dp).then(pulseModifier))
        if (count != null && count > 0) {
            Text(
                if (count > 99) "99+" else count.toString(),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 2.dp)
                    .then(pulseModifier).background(Paper, CircleShape).padding(horizontal = 3.dp)
                    .clearAndSetSemantics {},
                color = countColor,
                fontSize = 9.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
