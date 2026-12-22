package com.example.alivetasks.ui.daythread

import android.content.Context
import androidx.activity.compose.BackHandler
import com.example.alivetasks.data.model.CollectionBatchAction
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.FocusSurfaces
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
        var drag = Offset.Zero
        detectDragGestures(
            onDragStart = { drag = Offset.Zero },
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun DayThreadScreen(
    mainViewModel: MainViewModel,
    timer: ThreadTimer,
    collapseFocus: (() -> Unit)? = null,
    externalAction: String? = null,
    onExternalActionHandled: () -> Unit = {},
    incomingShare: DayThreadIncomingShare? = null,
    onIncomingShareHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val performHaptic = rememberAppHapticFeedback()
    val prefs = remember { context.getSharedPreferences("day_thread", Context.MODE_PRIVATE) }
    val quotes = remember(prefs) { DayQuotes(prefs) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDayText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDay = remember(selectedDayText) { LocalDate.parse(selectedDayText) }
    val isPast = selectedDay < today
    val focusSurfaces = remember(context) { FocusSurfaces.get(context) }
    var launchScrollHandled by rememberSaveable { mutableStateOf(false) }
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
    val compactHome by mainViewModel.compactHome.collectAsStateWithLifecycle()
    val autoScrollOpenTask by mainViewModel.autoScrollOpenTask.collectAsStateWithLifecycle()
    val dailyRitualsEnabled by mainViewModel.dailyRitualsEnabled.collectAsStateWithLifecycle()
    val dailyRitualLayout by mainViewModel.dailyRitualLayout.collectAsStateWithLifecycle()
    val allHabits by mainViewModel.habits.collectAsStateWithLifecycle()
    val habits = allHabits.filter { it.archivedAt == null }
    val deletedTasks by mainViewModel.deletedTasks.collectAsStateWithLifecycle()
    val deletedNotes by mainViewModel.deletedNotes.collectAsStateWithLifecycle()
    val projects by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val archived by mainViewModel.archivedProjectsWithStats.collectAsStateWithLifecycle()
    val notes by mainViewModel.notesFeed.collectAsStateWithLifecycle()
    val dayRows = remember(tasks, selectedDay, plan.order) {
        val dayText = selectedDay.toString()
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate ?: start
            !start.isNullOrBlank() && start <= dayText && !end.isNullOrBlank() && dayText <= end
        }.sortedWith(dayTaskOrder(plan.order))
    }
    val pending = dayRows.filter { it.task.status != "Done" }
    val selectedEssential = remember(tasks, today) {
        val date = today.toString()
        tasks.firstOrNull {
            it.task.deletedAt == null && it.task.isScheduledOn(date) &&
                com.example.alivetasks.data.model.TaskPriority.from(it.task.priority) ==
                com.example.alivetasks.data.model.TaskPriority.Essential
        }?.task?.id
    }
    val overdue = remember(tasks, today) { tasks.filter { it.task.isOverdueOn(today.toString()) } }
    val waiting = backlog.filter { it.task.status != "Done" }
    val completed = remember(tasks, dayRows, selectedDay) {
        val scheduled = dayRows.mapTo(mutableSetOf()) { it.task.id }
        tasks.filter { item ->
            val task = item.task
            if (task.status != "Done") return@filter false
            // Keep scheduled tasks in this day's Done Trail when completed on a different day.
            task.id in scheduled ||
                (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let { completedAt ->
                    java.time.Instant.ofEpochMilli(completedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == selectedDay
                } == true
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
        if (kind != "Note" || noteAccess.unlockedId != id) noteAccess.clear()
    }
    var taskTray by rememberSaveable { mutableStateOf<String?>(null) }
    val quickCapture = taskTray != null
    var creationTray by rememberSaveable { mutableStateOf<String?>(null) }
    var assignProjectTaskId by rememberSaveable(screen) { mutableStateOf<String?>(null) }
    var notePickerTaskId by rememberSaveable(screen) { mutableStateOf<String?>(null) }
    val collapseTaskGroupsByDefault by mainViewModel.collapseTaskGroupsByDefault.collectAsStateWithLifecycle()
    val taskFilters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter(selection = "Today") }
    val projectFilters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
    val noteFilters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
    val isCollection = kind in setOf("All tasks", "Projects", "Notes")
    val collectionSelection = remember(screen) { CollectionSelection() }
    val visit: (String) -> Unit = { destination ->
        libraryPanelOpen = false
        libraryTapCount = 0
        when {
            destination == "All tasks/Inbox" || destination == "All tasks/Due" -> {
                taskFilters.selection = destination.substringAfter("/")
                stack = arrayListOf("Day thread", "All tasks")
            }
            destination.startsWith("Edit task/") || destination.startsWith("Create dated task/") ||
                destination.startsWith("Create project task/") || destination == "Create task" -> taskTray = destination
            destination.startsWith("Task notes/") -> notePickerTaskId = destination.substringAfter("/")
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
    val back: () -> Unit = {
        if (collectionSelection.active) collectionSelection.close()
        else if (stack.size > 1) stack = ArrayList(stack.dropLast(1))
    }
    var addingHabit by rememberSaveable { mutableStateOf(false) }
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
            "com.example.alivetasks.ACTION_ADD_TASK" -> taskTray = "Create task"
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_NOTE,
            "com.example.alivetasks.ACTION_ADD_NOTE" -> visit("Create note")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_PROJECT -> visit("Create project")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_HABIT -> addingHabit = dailyRitualsEnabled
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_NOTE -> visit("Notes")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT -> {
                libraryPanelOpen = false
                libraryTapCount = 0
                creationTray = null
                addingHabit = false
                taskTray = null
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
                val focusPrefix = "${FocusSurfaces.OpenFocus}/"
                val notePrefix = "${com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_NOTE}/"
                val itemPrefix = "${com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_ITEM}/"
                when {
                    externalAction?.startsWith(focusPrefix) == true -> {
                        val taskId = externalAction.removePrefix(focusPrefix)
                        if (taskId == timer.taskId) visit("Focus/$taskId")
                    }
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
        taskTray = "Create task"
    }
    val chooseHomeAdd: (HomeAddChoice) -> Unit = { choice ->
        when (choice) {
            HomeAddChoice.HABIT -> addingHabit = dailyRitualsEnabled
            HomeAddChoice.PROJECT -> visit("Create project")
            HomeAddChoice.NOTE -> visit("Create note")
        }
    }
    BackHandler((stack.size > 1 || collectionSelection.active), back)
    val dayState = rememberLazyListState()
    val dayTaskListState = rememberLazyListState()
    var innerTaskListDismissed by remember { mutableStateOf(false) }
    var innerTaskListPositioned by remember { mutableStateOf(false) }
    var innerTaskListUserInteracted by remember { mutableStateOf(false) }
    var dayListViewportBounds by remember { mutableStateOf(Rect.Zero) }
    val dayTaskListDragged by dayTaskListState.interactionSource.collectIsDraggedAsState()
    val toolbarPinned by remember(dayState) {
        derivedStateOf {
            dayState.layoutInfo.visibleItemsInfo.any { it.key == "day-toolbar" && it.offset <= 0 }
        }
    }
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
    val dayViewFade = remember { Animatable(1f) }
    val dayViewMotion = Modifier.graphicsLayer {
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = dayViewFade.value
        translationY = (1f - alpha) * 8.dp.toPx()
    }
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
    var essentialCelebration by remember { mutableIntStateOf(0) }
    var focusReview by remember { mutableStateOf<FocusTimeReview?>(null) }
    fun finishFocus(after: () -> Unit = {}) {
        val taskId = timer.taskId
        if (taskId == null) {
            after()
            return
        }
        val endTime = System.currentTimeMillis()
        val actual = timer.elapsed(endTime)
        val previous = timer.recordedMillis(taskId)
        val entry = tasks.firstOrNull { it.task.id == taskId }
        val estimate = entry?.task?.let { plan.forTask(it).estimateFor(it) }
        val planned = (estimate?.toLong()?.times(60_000L) ?: timer.duration)
        if ((planned > 0 && previous + actual > planned) || actual > timer.duration) {
            focusReview = FocusTimeReview(actual, previous, planned, after = { confirmed ->
                if (timer.taskId == taskId) {
                    timer.end(confirmed)
                    after()
                }
            })
        } else {
            timer.end(actual)
            after()
        }
    }
    val railCompletions = remember { mutableStateMapOf<String, Float>() }
    fun recordedRailProgress(task: Task, at: Long): Float? {
        val estimate = plan.forTask(task).estimateFor(task)?.takeIf { it > 0 } ?: return null
        val elapsed = timer.focusedMillis(task.id, at).takeIf { it > 0L } ?: return null
        return (elapsed / (estimate * 60_000f)).coerceIn(0f, 1f)
    }
    fun runningRailProgress(task: Task, at: Long): Float {
        return recordedRailProgress(task, at)
            ?: (timer.elapsed(at).toFloat() / timer.duration.coerceAtLeast(1L)).coerceIn(0f, 1f)
    }
    fun animateCompletion(id: String, initial: Float = 0f) {
        railCompletions[id] = initial
        feedbackScope.launch {
            delay(750)
            railCompletions.remove(id)
        }
    }
    fun completeTask(entry: TaskWithRelatedNames, initialRailProgress: Float = 0f) {
        val task = entry.task
        val markingDone = task.status != "Done"
        val celebrate = markingDone && task.id == selectedEssential
        if (celebrate || kind == "Day thread" || kind == "All tasks" || kind == "Task") {
            mainViewModel.changeTaskStatusWithUndo(task.id, markingDone) { receipt ->
                if (markingDone) animateCompletion(task.id, initialRailProgress)
                plan.recordCompletion(task.id, markingDone)
                val undo = {
                    mainViewModel.undoTaskCompletion(receipt) { restored ->
                        if (restored) plan.recordCompletion(task.id, !markingDone)
                        else if (activeUndoContext === undoContext) showFeedback("Task changed. Couldn’t undo.")
                    }
                }
                if (activeUndoContext === undoContext) feedbackScope.launch {
                    feedbackHost.currentSnackbarData?.dismiss()
                    if (celebrate) essentialCelebration++
                    val result = feedbackHost.showSnackbar(
                        message = when {
                            celebrate -> "Today’s Essential complete\n“Eat the ugliest one first.”"
                            markingDone -> "Task completed"
                            else -> "Task reopened"
                        },
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        if (celebrate) essentialCelebration = 0
                        undo()
                    }
                }
            }
        } else {
            plan.recordCompletion(task.id, markingDone)
            mainViewModel.updateTaskStatus(task.id, markingDone)
        }
    }
    val complete: (TaskWithRelatedNames) -> Unit = { entry ->
        if (entry.task.status != "Done" && timer.taskId == entry.task.id) {
            val initial = runningRailProgress(entry.task, System.currentTimeMillis())
            finishFocus { completeTask(entry, initial) }
        }
        else completeTask(entry)
    }
    val applySelection: (CollectionBatchAction, Set<String>) -> Unit = apply@{ action, ids ->
        if (collectionSelection.busy || ids.isEmpty()) return@apply
        collectionSelection.busy = true
        mainViewModel.applyCollectionBatchAction(action, ids) { result ->
            collectionSelection.busy = false
            val markingDone = action == CollectionBatchAction.CompleteTasks
            result.completionReceipts.forEach { receipt ->
                plan.recordCompletion(receipt.after.id, markingDone)
                if (markingDone) animateCompletion(receipt.after.id)
            }
            val updatesTimer = result.completionReceipts.isNotEmpty() || action == CollectionBatchAction.ArchiveTasks
            if (updatesTimer && timer.taskId in result.changedIds) timer.end()
            collectionSelection.close()
            if (activeUndoContext === undoContext) {
                val noun = when (kind) {
                    "Projects" -> "project"
                    "Notes" -> "note"
                    else -> "task"
                }
                val count = result.changedIds.size
                val message = when {
                    count == 0 && result.failedCount > 0 -> "Couldn’t update selected ${noun}s"
                    count == 0 -> "No ${noun}s needed updating"
                    result.failedCount > 0 -> "${action.resultLabel} $count. Couldn’t update ${result.failedCount}."
                    else -> "${action.resultLabel} $count $noun${if (count == 1) "" else "s"}"
                }
                if (result.completionReceipts.isEmpty()) showFeedback(message)
                else feedbackScope.launch {
                    feedbackHost.currentSnackbarData?.dismiss()
                    val undo = feedbackHost.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Short)
                    if (undo == SnackbarResult.ActionPerformed) {
                        mainViewModel.undoCollectionCompletion(result.completionReceipts) { restored ->
                            restored.forEach { receipt -> plan.recordCompletion(receipt.before.id, receipt.before.status == "Done") }
                            if (restored.size < result.completionReceipts.size && activeUndoContext === undoContext) {
                                showFeedback(if (restored.isEmpty()) "Tasks changed. Couldn’t undo." else "Some tasks had changed and couldn’t be undone.")
                            }
                        }
                    }
                }
            }
        }
    }
    val taskNotes = remember(notes.notes) {
        notes.notes.flatMap { item -> item.note.links().map { taskId -> taskId to item } }
            .groupBy({ it.first }, { it.second })
    }
    fun changePriority(task: Task, priority: String) {
        mainViewModel.setTaskPriority(task.id, priority) { saved ->
            if (!saved) showFeedback("Couldn’t update priority. Try again.")
        }
    }
    fun openTaskNotes(taskId: String) {
        val singleNote = taskNotes[taskId]?.singleOrNull()
        if (singleNote != null) visit("Note/${singleNote.note.id}")
        else notePickerTaskId = taskId
    }
    fun openTaskProject(entry: TaskWithRelatedNames) {
        val projectId = entry.task.projectId
        if (projectId != null && !entry.projectName.isNullOrBlank()) visit("Project/$projectId")
        else visit("Assign project/${entry.task.id}")
    }
    val item = tasks.find { it.task.id == id }
    val state = rememberSaveableStateHolder()
    val wallpaperPlacement = remember(image) { mutableStateOf<WallpaperPlacement?>(null) }
    CompositionLocalProvider(
        LocalCompactHome provides (compactHome && kind == "Day thread"),
        LocalHomeGlass provides glassTheme,
        LocalGlassWallpaper provides image,
        LocalGlassWallpaperSelected provides (wallpaper != null),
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
        val showDock = hasDock && !collectionSelection.active && !libraryPanelOpen && drag.active == null && !quickCapture
        val bottomAction = if (collectionSelection.active) null else when (kind) {
            "All tasks" -> "Add task"
            "Projects" -> "Add project"
            "Notes" -> "Add note"
            "Habits" -> "Add habit"
            else -> null
        }
        val showCaptureButton = kind == "Day thread"
        val feedback = feedbackHost.currentSnackbarData
        val undoShowing = feedback?.visuals?.actionLabel == "Undo"
        val feedbackAboveControls = feedback != null && !undoShowing
        // Replay just the backdrop under the pinned controls, with the same crop and opacity.
        val backdrop = if ((kind == "Day thread" || isCollection) && (glassTheme || image != null)) rememberGraphicsLayer() else null
        Box(Modifier.fillMaxSize()) {
        val recordBackdrop = if (backdrop == null) Modifier else Modifier.drawWithContent {
            backdrop.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop)
        }
        Box(Modifier.matchParentSize().then(recordBackdrop).dayHomeBackground(wallpaperSelected = wallpaper != null)) {
            HomeWallpaper(image, glassTheme)
        }
        state.SaveableStateProvider(screen) {
            val openMarkedDatePicker = LocalMarkedDatePicker.current
            val filters = when (kind) {
                "Projects" -> projectFilters
                "Notes" -> noteFilters
                else -> taskFilters
            }
            val scroll = if (kind == "Day thread") dayState else rememberLazyListState()
            val collectionControlsPinned by remember(scroll) {
                derivedStateOf {
                    scroll.layoutInfo.visibleItemsInfo.any { it.key == "collection-controls" && it.offset <= 0 }
                }
            }
            val tabsSpace = 0.dp
            val pageBottomPadding = tabsSpace + when {
                collectionSelection.active -> if (feedbackAboveControls) 80.dp else 16.dp
                hasDock && feedbackAboveControls -> 160.dp
                !hasDock && bottomAction != null && isFloatingNavRoute(kind) -> 144.dp
                hasDock || bottomAction != null -> 96.dp
                showCaptureButton && feedbackAboveControls -> 172.dp
                showCaptureButton -> 100.dp
                feedbackAboveControls -> 80.dp
                else -> 14.dp
            }
            val pinnedEssential = selectedEssential.takeIf { selectedDay == today }
            val focusedTaskId = timer.taskId.takeIf { selectedDay == today }
            val previouslyFocusedIds by remember(pending, selectedDay, today) {
                derivedStateOf<Set<String>> {
                    if (selectedDay == today) {
                        pending.mapNotNullTo(mutableSetOf<String>()) { entry ->
                            entry.task.id.takeIf { timer.recordedMillis(it) > 0L }
                        }
                    } else emptySet()
                }
            }
            fun openTaskRank(id: String): Int = when {
                id == focusedTaskId -> 0
                id == pinnedEssential -> 1
                id in previouslyFocusedIds -> 2
                else -> 3
            }
            val orderedPending = remember(pending, pinnedEssential, focusedTaskId, previouslyFocusedIds) {
                pending.sortedBy { openTaskRank(it.task.id) }
            }
            val pendingIds = remember(orderedPending) { orderedPending.map { it.task.id } }
            val pendingById = remember(pending) { pending.associateBy { it.task.id } }
            val displayedPending = drag.previewOrder?.mapNotNull(pendingById::get) ?: orderedPending
            val threadEntries = completed + displayedPending
            val innerTaskListActive = kind == "Day thread" && selectedDay == today && !timelineMode &&
                dailyRitualsEnabled && !innerTaskListDismissed
            val todayTaskBlockVisible = kind == "Day thread" && selectedDay == today && !timelineMode
            val taskListScroll = if (innerTaskListActive) dayTaskListState else scroll
            val density = LocalDensity.current
            val launchTaskScrollOffset = with(density) { -56.dp.roundToPx() }
            val innerTaskListBoundary = remember(innerTaskListActive) {
                object : NestedScrollConnection {
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        return if (innerTaskListActive) Offset(0f, available.y) else Offset.Zero
                    }

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        return if (innerTaskListActive) Velocity(0f, available.y) else Velocity.Zero
                    }
                }
            }
            LaunchedEffect(kind, selectedDay, today, timelineMode, dailyRitualsEnabled, autoScrollOpenTask,
                taskFeed is MainViewModel.DayTaskFeed.Ready) {
                if (kind != "Day thread" || selectedDay != today || timelineMode ||
                    taskFeed !is MainViewModel.DayTaskFeed.Ready || launchScrollHandled
                ) return@LaunchedEffect

                launchScrollHandled = true
                val shouldAutoScroll = autoScrollOpenTask && (dailyRitualsEnabled || completed.size >= 3)
                if (shouldAutoScroll) {
                    val currentOpenTaskId = displayedPending.firstOrNull()?.task?.id
                    val index = currentOpenTaskId?.let { id -> threadEntries.indexOfFirst { it.task.id == id } } ?: -1
                    if (index >= 0) {
                        if (dailyRitualsEnabled) dayTaskListState.scrollToItem(index)
                        else scroll.scrollToItem(index + 2, scrollOffset = launchTaskScrollOffset)
                    }
                }
                innerTaskListPositioned = dailyRitualsEnabled
            }
            LaunchedEffect(
                innerTaskListActive,
                innerTaskListPositioned,
                dayTaskListDragged,
                dayTaskListState.isScrollInProgress,
                dayTaskListState.firstVisibleItemIndex,
                dayTaskListState.firstVisibleItemScrollOffset
            ) {
                if (dayTaskListDragged) innerTaskListUserInteracted = true
                val atTop = dayTaskListState.firstVisibleItemIndex == 0 && dayTaskListState.firstVisibleItemScrollOffset == 0
                if (innerTaskListActive && innerTaskListPositioned && innerTaskListUserInteracted &&
                    !dayTaskListState.isScrollInProgress &&
                    atTop
                ) {
                    delay(120)
                    val stillAtTop = dayTaskListState.firstVisibleItemIndex == 0 && dayTaskListState.firstVisibleItemScrollOffset == 0
                    if (innerTaskListActive && !dayTaskListState.isScrollInProgress && stillAtTop) {
                        innerTaskListDismissed = true
                    }
                }
            }
            fun previewTaskOrder(task: Task, point: Offset) {
                if (timelineMode || drag.inbox.contains(point) || task.id == pinnedEssential || task.id == focusedTaskId) return
                val ids = drag.previewOrder ?: pendingIds
                val from = ids.indexOf(task.id)
                if (from < 0) return
                val target = drag.tasks.entries.firstOrNull { (id, bounds) ->
                    id != task.id && bounds.contains(point) && bounds.height > 0f
                } ?: return
                if (openTaskRank(target.key) != openTaskRank(task.id)) return
                val to = ids.indexOf(target.key)
                if (to < 0 || (to > from && point.y < target.value.center.y) ||
                    (to < from && point.y > target.value.center.y)) return
                val previousSwap = drag.lastSwapY
                if (previousSwap != null && kotlin.math.abs(point.y - previousSwap) < 12f) return
                drag.lastSwapY = point.y
                drag.previewOrder = ids.toMutableList().apply { add(to, removeAt(from)) }
            }
            LaunchedEffect(drag.active?.id) {
                while (drag.active != null) {
                    val y = drag.point.y
                    val viewport = drag.viewport
                    if (!drag.inbox.contains(drag.point) && viewport.height > 0f) {
                        val edge = with(density) { 64.dp.toPx() }
                        val step = with(density) { 11.dp.toPx() }
                        when {
                            y < viewport.top + edge -> taskListScroll.scrollBy(-step)
                            y > viewport.bottom - edge -> taskListScroll.scrollBy(step)
                        }
                    }
                    delay(16)
                }
            }
            fun schedule(task: Task, minute: Int, duration: Int, onSaved: (Boolean) -> Unit = {}) {
                val minutes = duration.coerceIn(MinTaskDuration, 1439)
                val startMinute = minute.coerceIn(0, 1439 - minutes)
                val start = LocalTime.ofSecondOfDay(startMinute * 60L)
                val end = LocalTime.ofSecondOfDay((startMinute + minutes) * 60L)
                mainViewModel.setDayThreadSchedule(task.id, selectedDay.toString(), start.toString(), end.toString()) { saved ->
                    if (saved) {
                        plan.allocate(task.id, minutes)
                        showFeedback("Scheduled ${start}–${end}")
                    } else showFeedback("Couldn’t update the task time")
                    onSaved(saved)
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
            if (kind == "Task") {
                TaskDetailPage(
                    item ?: deletedTasks.find { it.task.id == id }, selectedEssential, notes, selectedDay, plan,
                    timer, mainViewModel, visit, back, complete, scroll, feedbackHost, endFocus = { finishFocus() }
                )
            } else if (kind == "Project" || kind == "Note") {
                LibraryDetailPage(kind, id, tasks, projects + archived, notes.notes, deletedNotes, plan,
                    mainViewModel, visit, back, noteAccess, scroll, feedbackHost)
            } else if (kind == "Secret vault") SecretVaultScreen(back) else Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().clipToBounds()) {
                            val homeDatePicker: @Composable () -> Unit = {
                                    val headerRadius = HomeControlRadius
                                    val headerChipShape = RoundedCornerShape(headerRadius)
                                    Row(
                                        Modifier.clip(headerChipShape).dayHomeGlass(headerRadius, Tile, balanceReflection = true)
                                            .appHapticClickable {
                                                val markedDays = tasks.mapNotNullTo(mutableSetOf()) { entry ->
                                                    val task = entry.task
                                                    if (task.status != "Done") return@mapNotNullTo null
                                                    (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let {
                                                        java.time.Instant.ofEpochMilli(it)
                                                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                                    } ?: task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                                                }
                                                if (completed.isNotEmpty()) markedDays.add(selectedDay)
                                                openMarkedDatePicker(selectedDay, markedDays) { selectedDayText = it.toString() }
                                            }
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
                            }
                            val dateAndLibrary: @Composable () -> Unit = {
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = if (compactHome) 40.dp else 32.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    homeDatePicker()
                                    Spacer(Modifier.weight(1f))
                                    LibraryTrigger(
                                        onClick = null,
                                        modifier = Modifier.onGloballyPositioned {
                                            libraryTriggerTopPx = it.positionInRoot().y
                                        }
                                    )
                                }
                            }
                    if (kind == "Day thread") {
                        Column(Modifier.fillMaxWidth().homeBackdrop(backdrop).pointerInput(Unit) {}
                            .padding(start = 26.dp, end = 26.dp, top = if (compactHome) 6.dp else 14.dp)) { dateAndLibrary() }
                    }
                    if (isCollection && !collectionSelection.active) {
                        Column(Modifier.fillMaxWidth().homeBackdrop(backdrop).pointerInput(Unit) {}
                            .padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
                            CollectionTopControls(kind, filters, tasks, deletedTasks, projects + archived,
                                notes.notes, LocalDate.now(), collapseTaskGroupsByDefault, mainViewModel, hasDock, back)
                        }
                    }
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()
                    .onGloballyPositioned {
                        dayListViewportBounds = it.boundsInRoot()
                        if (!innerTaskListActive) drag.viewport = it.boundsInRoot()
                    }
                    .then(dateSwipe)
                    .then(if (kind.startsWith("Create")) Modifier.imePadding() else Modifier),
                    state = scroll,
                    userScrollEnabled = kind != "Focus" && kind != "Energy",
                    contentPadding = PaddingValues(
                        start = if (kind == "Day thread" && timelineMode) 16.dp else if (isCollection) 24.dp else 26.dp,
                        end = if (kind == "Day thread" && timelineMode) 16.dp else if (isCollection) 24.dp else 26.dp,
                        top = when {
                            kind == "Day thread" -> 3.dp
                            isCollection -> 8.dp
                            else -> 14.dp
                        },
                        bottom = pageBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(when (kind) {
                        "Day thread" -> 0.dp
                        "All tasks", "Projects", "Notes" -> 8.dp
                        else -> 10.dp
                    })) {
                    if (kind !in setOf("Day thread", "Library", "Settings", "Quotes", "All tasks", "Habits", "Projects", "Notes", "Project", "Task", "Note", "Focus", "Energy", "Create note", "Create project note")) {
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
                            val done = completed.size
                            val total = pending.size + done
                            val allComplete = dayRows.isNotEmpty() && pending.isEmpty()
                            val active = tasks.find { it.task.id == timer.taskId && it.task.status != "Done" }
                            val headingState = when {
                                allComplete -> DayHeadingState.Complete
                                isPast -> if (selectedDay.dayOfWeek.value >= 6) DayHeadingState.Recovery else DayHeadingState.Past
                                active != null && timer.needsPickup -> DayHeadingState.Pickup
                                dayRows.isNotEmpty() && pending.isNotEmpty() && done.toFloat() / total >= .75f -> DayHeadingState.Finishing
                                active != null -> DayHeadingState.Flow
                                selectedDay.dayOfWeek.value >= 6 -> DayHeadingState.Recovery
                                else -> DayHeadingState.Fresh
                            }
                            val heading = rotatingDayHeading(headingState, selectedDay)
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (compactHome) 12.dp else 0.dp)
                                ) {
                                    Box(Modifier.weight(1f)) {
                                        if (compactHome) Text(heading, color = Ink, fontFamily = ManropeFamily,
                                            fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 28.sp)
                                        else DayThreadHeading(heading)
                                    }
                                    if (compactHome) {
                                        Caption("$done/$total DONE")
                                    } else Column(horizontalAlignment = Alignment.End) {
                                        Heading("$done/$total")
                                        Caption("DONE")
                                    }
                                }
                                Spacer(Modifier.height(if (timelineMode || compactHome) 2.dp else 8.dp))
                                if (timelineMode) {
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
                                            Caption(if (over > 0) "${over}m over · ${minutes}/${plan.capacity}m"
                                                else "${minutes}/${plan.capacity}m used or planned")
                                        }
                                        CapacityStrip(minutes, plan.capacity, completedMinutes)
                                    }
                                } else DayProgress(done, total)
                                if (allComplete && !isPast) {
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
                                } else {
                                    quotes.forDate(selectedDay)?.let { quote ->
                                        Spacer(Modifier.height(if (compactHome) 4.dp else 8.dp))
                                        HomeQuote(quote)
                                    }
                                }

                                if (dailyRitualsEnabled && habits.isNotEmpty() && (isPast || !allComplete)) {
                                    Spacer(Modifier.height(if (compactHome) 2.dp else 4.dp))
                                    if (dailyRitualLayout == "List") {
                                        RitualList(habits, selectedDay, plan, { visit("Habits") }, mainViewModel::updateHabit, toggle)
                                    } else {
                                        RitualCards(habits, selectedDay, plan, { visit("Habits") }, mainViewModel::updateHabit, toggle)
                                    }
                                }
                            }
                            val toolbar: @Composable () -> Unit = {
                                // Block taps on rows hidden behind gaps between the pinned controls.
                                Column(Modifier.fillMaxWidth().homeBackdrop(backdrop).pointerInput(Unit) {}) {
                                    val showPlan = if (isPast) dayRows.isNotEmpty() else !allComplete
                                    val toolbarPadding = if (selectedDay == today) 4.dp else 8.dp
                                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = if (toolbarPinned) 0.dp else toolbarPadding)) {
                                        val buttonSize = if (maxWidth < 320.dp) 34.dp else 42.dp
                                        val toolbarHeight = 38.dp
                                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (selectedDay != today) {
                                                Box(
                                                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                        .clip(RoundedCornerShape(HomeControlRadius))
                                                        .appHapticClickable(
                                                            role = androidx.compose.ui.semantics.Role.Button,
                                                            onClickLabel = "Move to today"
                                                        ) { selectedDayText = today.toString() },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill)
                                                        .padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                        Text("Move to today", color = ActionLabel, fontFamily = ManropeFamily, fontSize = 11.sp)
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
                                                    feedbackScope.launch {
                                                        dayViewFade.snapTo(0.35f)
                                                        timelineMode = !timelineMode
                                                        prefs.edit().putBoolean("timelineMode", timelineMode).apply()
                                                        dayViewFade.animateTo(1f, tween(220, easing = LinearOutSlowInEasing))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (selectedDay != today) Spacer(Modifier.height(4.dp))
                                }
                            }
                            stickyHeader(key = "day-toolbar") { toolbar() }
                            val taskRow: @Composable (TaskWithRelatedNames, Boolean) -> Unit = { entry, hasNext ->
                                val task = entry.task
                                val estimate = plan.estimateFor(task)
                                val open = { visit("Task/${task.id}") }
                                val toggleTask = { complete(entry) }
                                fun saveSchedule(date: LocalDate, endDate: LocalDate, start: LocalTime?, end: LocalTime?, repeat: String) {
                                    mainViewModel.setDayThreadSchedule(task.id, date.toString(),
                                        start?.toString(), end?.toString(), endDate.toString(), repeat) { saved ->
                                        if (saved) {
                                            if (start != null && end != null && date == endDate) {
                                                plan.forDate(date).allocate(task.id, java.time.Duration.between(start, end).toMinutes().toInt())
                                            } else if (estimate != null && date != selectedDay) {
                                                plan.forDate(date).allocate(task.id, estimate)
                                            }
                                            showFeedback("Schedule updated")
                                        } else showFeedback("Couldn’t update the task time")
                                    }
                                }
                                if (isPast && task.status != "Done") {
                                    val scheduleLabel = task.scheduleDateTimeLabel(LocalUse24HourTime.current)
                                        ?: shortDate(selectedDay.toString())
                                    ListScheduleButton(
                                        task, selectedDay, estimate,
                                        trigger = { editSchedule ->
                                            PastOpenTaskEntry(
                                                task, scheduleLabel,
                                                onPriorityChange = { changePriority(task, it) },
                                                open = open, toggle = toggleTask, editSchedule = editSchedule
                                            ) {
                                                PastTaskMoveActions(task, today, plan, mainViewModel, showFeedback, editSchedule)
                                            }
                                        },
                                        onSave = ::saveSchedule
                                    )
                                } else {
                                    val focused = !isPast && timer.taskId == task.id
                                    val elapsed = timer.elapsed(now)
                                    val savedFocus = timer.recordedMillis(task.id).takeIf { selectedDay == today && it > 0L }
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
                                        ?: shortDate(selectedDay.toString())
                                    ListScheduleButton(task, selectedDay, estimate, trigger = { editSchedule ->
                                        ThreadRow(entry, scheduleLabel, !taskNotes[task.id].isNullOrEmpty(),
                                            { changePriority(task, it) },
                                            { openTaskNotes(task.id) },
                                            open, { openTaskProject(entry) },
                                            { visit("Energy/${task.id}") }, toggleTask,
                                            focusElapsed = if (focused) "%02d:%02d".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L) else null,
                                            focusSummary = focusSummary,
                                            focusProgress = railProgress,
                                            focusPaused = !focused || timer.deadline == 0L,
                                            connectsNext = railProgress != null && hasNext,
                                            essential = selectedDay == today && task.id == selectedEssential,
                                            editSchedule = editSchedule
                                        )
                                    }, onSave = ::saveSchedule)
                                }
                            }
                            val renderThreadEntry: @Composable (Int, TaskWithRelatedNames, Modifier) -> Unit = { index, entry, itemModifier ->
                                Box(itemModifier.then(dayViewMotion)) {
                                    if (entry.task.status == "Done") {
                                        val task = entry.task
                                        val use24HourTime = LocalUse24HourTime.current
                                        val at = (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let { millis ->
                                            val completion = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
                                            val time = completion.toLocalTime().formatThreadTime(use24HourTime)
                                            if (completion.toLocalDate() == selectedDay) time
                                            else "${completion.format(DateTimeFormatter.ofPattern("d MMM"))} · $time"
                                        }
                                        DoneTrailEntry(
                                            entry, at, plan.estimateOrNull(task.id), hasNote = !taskNotes[task.id].isNullOrEmpty(),
                                            focusedMinutes = timer.focusedMinutes(task.id, now),
                                            connectsNext = index < threadEntries.lastIndex,
                                            completedProgress = recordedRailProgress(task, now) ?: 1f,
                                            completionStart = railCompletions[task.id],
                                            open = { visit("Task/${task.id}") },
                                            project = { openTaskProject(entry) },
                                            notes = { openTaskNotes(task.id) },
                                            pastDate = isPast,
                                            toggle = { complete(entry) }
                                        )
                                    } else {
                                        val hasNext = index < threadEntries.lastIndex
                                        if (isPast) taskRow(entry, hasNext)
                                        else DraggableDayTask(entry.task, drag, anytime = false, drop = ::dropTask,
                                            move = ::previewTaskOrder) {
                                            taskRow(entry, hasNext)
                                        }
                                    }
                                }
                            }
                            if (dayRows.isEmpty()) item {
                                Heading(when {
                                    isPast -> "No tasks were planned"
                                    selectedDay == today -> "No tasks planned today"
                                    else -> "No tasks planned for this date"
                                })
                                if (!isPast) {
                                    BodyCaption(
                                        if (selectedDay == today) "Add a task for today or schedule one from the Inbox."
                                        else "Plan a task for this date or schedule one from the Inbox.",
                                        Modifier.padding(vertical = 8.dp)
                                    )
                                    CommandStrip {
                                        Command(if (selectedDay == today) "Add a task" else "Plan a task", primary = true) {
                                            visit("Create dated task/$selectedDay")
                                        }
                                        Command("Inbox") { visit("All tasks/Inbox") }
                                    }
                                }
                            }
                            if (timelineMode && (!isPast || dayRows.isNotEmpty())) item {
                                Column(dayViewMotion) {
                                    FixedDayTimeline(
                                        tasks = dayRows,
                                        expanded = timelineExpanded,
                                        day = selectedDay,
                                        canPlan = !isPast,
                                        focusedTaskId = timer.taskId.takeIf { selectedDay == today },
                                        focusPaused = timer.deadline == 0L,
                                        dayStartHour = prefs.getInt(CalendarStartHourKey, 0),
                                        dayEndHour = prefs.getInt(CalendarEndHourKey, 24),
                                        drag = drag,
                                        estimate = { plan.estimate(it) },
                                        onOpen = { visit("Task/${it.id}") },
                                        onDrop = ::dropTask,
                                        onReschedule = { task, range, onSaved ->
                                            schedule(task, range.first, range.last - range.first, onSaved)
                                        },
                                        onCreate = { name, range, emoji, priority, result ->
                                            mainViewModel.createTask(
                                                name = name, description = null, startDate = selectedDay.toString(),
                                                endDate = null, projectId = null, priority = priority,
                                                startTime = formatCalendarMinute(range.first, true), endTime = formatCalendarMinute(range.last, true),
                                                emoji = emoji
                                            ) { saved ->
                                                if (saved) showFeedback("Scheduled task added")
                                                result(saved)
                                            }
                                        }
                                    )
                                }
                            } else if (todayTaskBlockVisible && !dailyRitualsEnabled) {
                                itemsIndexed(
                                    threadEntries,
                                    key = { _, entry -> entry.task.id },
                                    contentType = { _, _ -> "day-task" }
                                ) { index, entry -> renderThreadEntry(index, entry, Modifier.animateItem()) }
                            } else if (todayTaskBlockVisible) {
                                item(key = "day-task-list", contentType = "day-task-list") {
                                    if (innerTaskListActive) {
                                        var taskListTopPx by remember { mutableFloatStateOf(0f) }
                                        val maxTaskListHeightPx = with(density) { 480.dp.toPx() }
                                        val availableTaskHeightPx = if (dayListViewportBounds.height > 0f && taskListTopPx > 0f) {
                                            (dayListViewportBounds.bottom - taskListTopPx).coerceAtLeast(1f)
                                        } else maxTaskListHeightPx
                                        val taskListHeight = with(density) {
                                            minOf(maxTaskListHeightPx, availableTaskHeightPx).toDp().coerceAtLeast(1.dp)
                                        }
                                        Box(
                                            Modifier.fillMaxWidth().onGloballyPositioned { taskListTopPx = it.boundsInRoot().top }
                                        ) {
                                            LazyColumn(
                                                modifier = Modifier.fillMaxWidth().height(taskListHeight).clipToBounds()
                                                    .nestedScroll(innerTaskListBoundary)
                                                    .onGloballyPositioned { drag.viewport = it.boundsInRoot() },
                                                state = dayTaskListState,
                                                contentPadding = PaddingValues(bottom = pageBottomPadding),
                                                userScrollEnabled = true
                                            ) {
                                                itemsIndexed(
                                                    threadEntries,
                                                    key = { _, entry -> entry.task.id },
                                                    contentType = { _, _ -> "day-task" }
                                                ) { index, entry -> renderThreadEntry(index, entry, Modifier.animateItem()) }
                                            }
                                        }
                                    } else {
                                        Column(Modifier.fillMaxWidth()) {
                                            threadEntries.forEachIndexed { index, entry ->
                                                renderThreadEntry(index, entry, Modifier)
                                            }
                                        }
                                    }
                                }
                            } else if (!timelineMode) {
                                itemsIndexed(threadEntries, key = { _, entry -> entry.task.id }, contentType = { _, _ -> "day-task" }) { index, entry ->
                                    renderThreadEntry(index, entry, Modifier.animateItem())
                                }
                            }
                        }
                        "Time budget" -> item {
                            PlanningPage(
                                dayRows, plan, readOnly = isPast,
                                focusedMinutes = { timer.focusedMinutes(it, now) ?: 0 },
                                move = { entry, date ->
                                    val task = entry.task
                                    val start = task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                                    val end = task.dueEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                                    val movedEnd = if (start != null && end != null)
                                        date.plusDays(java.time.temporal.ChronoUnit.DAYS.between(start, end)) else null
                                    val estimate = plan.estimateFor(task)
                                    mainViewModel.setDayThreadSchedule(task.id, date.toString(),
                                        task.startTime, task.endTime, movedEnd?.toString()) { saved ->
                                        if (saved && estimate != null) {
                                            plan.forDate(date).setEstimate(task.copy(
                                                dueStartDate = date.toString(), dueEndDate = movedEnd?.toString()
                                            ), estimate)
                                        }
                                        showFeedback(if (saved) "Moved to ${date.format(DateTimeFormatter.ofPattern("d MMM"))}"
                                            else "Couldn’t move the task")
                                    }
                                },
                                moveToInbox = { entry ->
                                    mainViewModel.setDayThreadSchedule(entry.task.id, null, null, null) { saved ->
                                        showFeedback(if (saved) "Moved to Inbox" else "Couldn’t move task to Inbox")
                                    }
                                }
                            )
                        }
                        "Quotes" -> quoteLibrary(quotes, back)
                        "Focus", "Energy" -> item {
                            if (item != null) {
                                val task = item.task
                                val estimate = plan.forTask(task).estimateFor(task)
                                SideEffect { focusSurfaces.setTaskDetails(task.id, task.taskName, estimate) }
                                val linked = taskNotes[task.id].orEmpty()
                                val noteLabel = when (linked.size) {
                                    0 -> "Add a note"
                                    1 -> linked.single().note.let { if (it.isEncrypted) "Locked note" else it.title.ifBlank { "Untitled note" } }
                                    else -> "${linked.size} linked notes"
                                }
                                FocusDeck(
                                    item, timer, now, estimate, mainViewModel.focusLayoutPreference.collectAsStateWithLifecycle().value,
                                    noteLabel, item.projectName ?: "Add a project", Modifier.fillParentMaxHeight(),
                                    details = { visit("Task/$id") },
                                    openNotes = { openTaskNotes(id) },
                                    openProject = { openTaskProject(item) },
                                    endFocus = { finishFocus() },
                                    collapseFocus = collapseFocus,
                                    back = back
                                )
                            } else {
                                ThemedBackButton("← BACK", back)
                                Caption("Task unavailable")
                            }
                        }
                        else -> threadLibrary(kind, id, filters, selectedDay, tasks, deletedTasks, projects + archived, notes, deletedNotes, allHabits, plan, visit,
                            toggle, complete,
                            stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/"),
                            dailyRitualsEnabled, collapseTaskGroupsByDefault, mainViewModel, back, hasFloatingNav = hasDock,
                            collectionSelection = collectionSelection, applySelection = applySelection,
                            onCollectionChanged = {
                                if (collectionControlsPinned) scroll.requestScrollToItem(1)
                            },
                            pinnedBackground = { Modifier.homeBackdrop(backdrop) })
                    }
                }
                }
                if (!hasDock && isFloatingNavRoute(kind) && (bottomAction != null || showCaptureButton) && !quickCapture && !libraryPanelOpen && drag.active == null) {
                    ThreadGlassPanel(
                        16.dp,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 21.dp, bottom = tabsSpace + 80.dp),
                        horizontalEdgeHighlights = true
                    ) {
                        ThreadIconCompact("Search everything", Icons.Outlined.Search) { visit("Search") }
                    }
                }
                if (!hasDock && bottomAction != null) {
                    SolidPlusButton(bottomAction,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 18.dp, bottom = tabsSpace + 18.dp)) {
                        when (kind) {
                            "All tasks" -> taskTray = "Create task"
                            "Projects" -> visit("Create project")
                            "Notes" -> visit("Create note")
                            "Habits" -> addingHabit = dailyRitualsEnabled
                        }
                    }
                }
                if (!hasDock && showCaptureButton && !libraryPanelOpen && drag.active == null) {
                    HomeRadialAdd("Quick capture", chooseHomeAdd, showHabits = dailyRitualsEnabled,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 18.dp, bottom = 18.dp),
                        onClick = openQuickCapture)
                }
                if (kind == "Day thread") {
                    LibraryPanelOverlay(
                        isOpen = libraryPanelOpen,
                        showTrigger = { true },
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
                val showAllDayDragCard = timelineMode && drag.active?.let { task ->
                    task.id in drag.anytime && drag.timelineMinute(
                        drag.point, taskDuration(task, plan.estimate(task.id)).coerceAtLeast(MinTaskDuration)
                    ) == null
                } == true
                TaskDragOverlay(drag, Modifier.matchParentSize(),
                    showCard = !timelineMode || showAllDayDragCard, plainCard = showAllDayDragCard)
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
        if (kind !in setOf("Task", "Project", "Note", "Secret vault")) {
            ThreadFeedbackHost(
                state = feedbackHost,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = when {
                        undoShowing -> 20.dp
                        showDock -> 86.dp
                        !hasDock && (bottomAction != null || showCaptureButton) -> 140.dp
                        else -> 24.dp
                    })
            )
        }
        if (essentialCelebration > 0) key(essentialCelebration) {
            EssentialCelebration(Modifier.matchParentSize()) { essentialCelebration = 0 }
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
                emptyMessage = "No projects yet.",
                addAction = "Create a project" to {
                    assignProjectTaskId = null
                    visit("Create task project/${task.id}")
                }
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
        notePickerTaskId?.let { taskId ->
            val linkedNotes = taskNotes[taskId].orEmpty()
            val addingNote = linkedNotes.isEmpty()
            CaptureLinkPicker(
                CaptureLink.NOTE,
                captureNoteChoices(if (addingNote) notes.notes else linkedNotes),
                emptySet(),
                dismiss = { notePickerTaskId = null },
                title = if (addingNote) "Add a note" else "Linked notes",
                emptyMessage = "No notes yet.",
                addAction = "Create a note" to {
                    notePickerTaskId = null
                    visit("Create task note/$taskId")
                },
                singleSelection = true,
                choicesOpenScreen = !addingNote
            ) { ids ->
                notePickerTaskId = null
                ids.singleOrNull()?.let { noteId ->
                    if (addingNote) {
                        mainViewModel.linkNoteToTask(noteId, taskId) { saved ->
                            showFeedback(if (saved) "Note linked" else "Couldn’t link the note")
                        }
                    } else visit("Note/$noteId")
                }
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
                        back = { creationTray = null }, initialTaskId = initialTask?.id)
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
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.TASK -> taskTray = "Create task"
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
        taskTray?.let { route ->
            val mode = route.substringBefore("/")
            val target = route.substringAfter("/", "")
            val editing = mode == "Edit task"
            val original = if (editing) tasks.find { it.task.id == target }?.task else null
            if (editing && original == null) {
                if (taskFeed is MainViewModel.DayTaskFeed.Ready) LaunchedEffect(route) {
                    taskTray = null
                    showFeedback("This task is no longer available.")
                }
            } else key(route) {
                TaskCaptureSheet(
                    selectedDay = selectedDay,
                    original = original,
                    initialDate = target.takeIf { mode == "Create dated task" },
                    initialProjectId = target.takeIf { mode == "Create project task" },
                    projects = projects + archived,
                    notes = notes.notes,
                    viewModel = mainViewModel,
                    onSaved = { scheduled ->
                        taskTray = null
                        showFeedback(when {
                            editing -> "Task updated"
                            scheduled -> "Scheduled task saved"
                            else -> "Task saved to Inbox"
                        })
                    },
                    dismiss = { taskTray = null }
                )
            }
        }
        val essentialReplacement by mainViewModel.essentialReplacement.collectAsStateWithLifecycle()
        focusReview?.let { review ->
            FocusTimeReviewDialog(review, dismiss = { focusReview = null }) { actual ->
                focusReview = null
                review.after(actual)
            }
        }
        if (essentialReplacement != null) {
            ThreadAlertDialog(
                onDismissRequest = { mainViewModel.resolveEssentialReplacement(false) },
                title = { Text("Replace Today’s Essential?") },
                text = { Text("An Essential task is already assigned for this date. Replacing it moves the previous task to Should Do.") },
                confirmButton = {
                    HapticTextButton(onClick = { mainViewModel.resolveEssentialReplacement(true) }) { Text("Replace") }
                },
                dismissButton = {
                    HapticTextButton(onClick = { mainViewModel.resolveEssentialReplacement(false) }) { Text("Cancel") }
                }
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
private fun Modifier.homeBackdrop(backdrop: GraphicsLayer?): Modifier {
    if (backdrop == null) return background(Paper)
    var origin by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { origin = it.positionInRoot() }.drawBehind {
        clipRect {
            translate(-origin.x, -origin.y) { drawLayer(backdrop) }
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
        Modifier.width(width).fillMaxHeight().clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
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
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
