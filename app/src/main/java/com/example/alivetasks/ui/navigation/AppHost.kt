package com.example.alivetasks.ui.navigation

import com.example.alivetasks.ui.icons.ModernIcons

import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.quotes.*
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.popups.*
import com.example.alivetasks.ui.home.animations.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.profile.ProfileScreen
import com.example.alivetasks.ui.profile.WelcomeScreen
import com.example.alivetasks.ui.profile.WelcomeGlassFinish
import com.example.alivetasks.ui.profile.WelcomeGlassOpacity
import com.example.alivetasks.ui.profile.WelcomeOverlayFinish
import com.example.alivetasks.ui.profile.WelcomeOverlayOpacity
import com.example.alivetasks.ui.profile.welcomeGlassWallpaperUri
import com.example.alivetasks.ui.theme.ThemePreference
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.projects.EssentialProjectCard
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import com.example.alivetasks.data.model.CollectionBatchAction
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.focus.FocusSurfaces
import com.example.alivetasks.DayThreadIncomingShare
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.profile.LocalProfileStore
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// TODO: Replace the placeholder with the public AliveTasks Buy Me a Coffee page once it is live.
private const val BUY_ME_A_COFFEE_URL = "https://example.com/"

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun AppHost(
    mainViewModel: MainViewModel,
    timer: ThreadTimer,
    collapseFocus: (() -> Unit)? = null,
    externalAction: String? = null,
    onExternalActionHandled: () -> Unit = {},
    incomingShare: DayThreadIncomingShare? = null,
    onIncomingShareHandled: () -> Unit = {},
    onStartupReady: () -> Unit = {}
) {
    val context = LocalContext.current
    val ordinaryTutorialLaunch = rememberSaveable { externalAction == null && incomingShare == null }
    val profileStore = remember(context) { LocalProfileStore(context) }
    var profile by remember(profileStore) { mutableStateOf(profileStore.read()) }
    val profilePhoto by produceState<android.graphics.Bitmap?>(null, profile.photoFile) {
        value = profileStore.readPhoto(profile)
    }
    var editProfile by rememberSaveable { mutableStateOf(false) }
    var welcomeStarted by rememberSaveable { mutableStateOf(false) }
    var startupNotified by rememberSaveable { mutableStateOf(false) }
    val showProfileIntro = !profile.setupComplete && ordinaryTutorialLaunch && externalAction == null && incomingShare == null
    LaunchedEffect(showProfileIntro) {
        if (!showProfileIntro && !startupNotified) {
            startupNotified = true
            onStartupReady()
        }
    }
    var replayTutorial by rememberSaveable { mutableStateOf(false) }
    val performHaptic = rememberAppHapticFeedback()
    val prefs = remember { context.getSharedPreferences("day_thread", Context.MODE_PRIVATE) }
    val quotes = remember(prefs) { DayQuotes(prefs) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDayText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var selectedDayEndText by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedDay = remember(selectedDayText) { LocalDate.parse(selectedDayText) }
    val selectedDayEnd = remember(selectedDayEndText) { selectedDayEndText.parseLocalDateOrNull() }
    fun selectHomeDates(start: LocalDate, end: LocalDate? = null) {
        selectedDayText = start.toString()
        selectedDayEndText = end?.takeUnless { it == start }?.toString()
    }
    val isPast = selectedDay < today
    val focusSurfaces = remember(context) { FocusSurfaces.get(context) }
    var launchScrollHandled by rememberSaveable { mutableStateOf(false) }
    val noteAccess = remember { NoteAccess() }
    val vaultForegroundSession = remember { VaultForegroundSession() }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, timer) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                vaultForegroundSession.key = null
                timer.markForPickup()
            }
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) noteAccess.clear()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vaultForegroundSession.key = null
        }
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
    val tasks = (taskFeed as? TaskFeedState.Ready)?.tasks.orEmpty()
    val backlog by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val compactHome by mainViewModel.compactHome.collectAsStateWithLifecycle()
    val autoScrollOpenTask by mainViewModel.autoScrollOpenTask.collectAsStateWithLifecycle()
    val dailyRitualsEnabled by mainViewModel.dailyRitualsEnabled.collectAsStateWithLifecycle()
    val dailyRitualLayout by mainViewModel.dailyRitualLayout.collectAsStateWithLifecycle()
    val habitRows by mainViewModel.habits.collectAsStateWithLifecycle()
    val allHabits = habitRows.orEmpty()
    val habits = remember(allHabits) { allHabits.filter { it.archivedAt == null } }
    val deletedTasks by mainViewModel.deletedTasks.collectAsStateWithLifecycle()
    val deletedNotes by mainViewModel.deletedNotes.collectAsStateWithLifecycle()
    val projectRows by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val projects = projectRows.orEmpty()
    val homeHeaderReady = projectRows != null && (!dailyRitualsEnabled || habitRows != null)
    val essentialProject = projects.firstOrNull { it.project.isEssential }
    val archived by mainViewModel.archivedProjectsWithStats.collectAsStateWithLifecycle()
    val notes by mainViewModel.notesFeed.collectAsStateWithLifecycle()
    val dayContent = rememberHomeDayContent(tasks, backlog, selectedDay, today, plan)
    val dayRows = dayContent.rows
    val pending = dayContent.pending
    val completed = dayContent.completed
    val selectedEssential = dayContent.essentialId
    var timelineMode by rememberSaveable { mutableStateOf(prefs.getBoolean("timelineMode", false)) }
    var timelineExpanded by rememberSaveable { mutableStateOf(true) }
    val launchTab by mainViewModel.defaultLaunchTab.collectAsStateWithLifecycle()
    val launchPage = LaunchPage.fromPreference(launchTab)
    val launchDestination = when {
        externalAction == com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT ->
            ThreadDestination.SECRET_VAULT
        externalAction != null || incomingShare != null -> ThreadDestination.HOME
        launchPage == LaunchPage.HABITS && !dailyRitualsEnabled -> ThreadDestination.HOME
        else -> launchPage.destination
    }
    val launchStack = remember(launchDestination) {
        if (launchDestination == ThreadDestination.HOME) ThreadRouteStack.home()
        else ThreadRouteStack.of(ThreadRoute.of(ThreadDestination.HOME), ThreadRoute.of(launchDestination))
    }
    val launchStackKey = remember { "${launchPage.name}:${launchDestination.routeName}" }
    val launchStackSaver = remember(launchStackKey, launchStack) {
        listSaver<ThreadRouteStack, String>(
            save = { stack -> listOf(launchStackKey) + stack.entries.map { it.encoded } },
            restore = { saved ->
                if (saved.firstOrNull() != launchStackKey) launchStack
                else saved.drop(1).map(ThreadRoute::parse).takeIf { it.isNotEmpty() }
                    ?.let { ThreadRouteStack.of(*it.toTypedArray()) } ?: launchStack
            }
        )
    }
    var routes by rememberSaveable(stateSaver = launchStackSaver) {
        mutableStateOf(launchStack)
    }
    var libraryPanelOpen by remember { mutableStateOf(false) }
    val route = routes.current
    val screen = routes.encoded
    var navigationExpanded by rememberSaveable { mutableStateOf(false) }
    var quickSearchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val quickSearchScroll = rememberLazyListState()
    var searchReturnStack by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var searchReturnQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var fullSearchQuery by rememberSaveable { mutableStateOf("") }
    val vaultHomeSearchEnabled = rememberVaultDisplayPreference(ShowSecretsInHomeSearch)
    val showVaultInLibrary = rememberVaultDisplayPreference(ShowVaultInLibrary)
    val vaultPairCount = if (showVaultInLibrary) rememberVaultPairCount() else null
    var unlockingHomeSearch by remember { mutableStateOf(false) }
    val wallpaper by mainViewModel.homeWallpaper.collectAsStateWithLifecycle()
    val glassBackground by mainViewModel.glassBackground.collectAsStateWithLifecycle()
    val systemDarkAppearance = com.example.alivetasks.ui.theme.LocalDarkAppearance.current
    val destination = route.destination
    val kind = route.routeName
    val collectionSearchScope = when (destination) {
        ThreadDestination.TASKS -> ThreadSearchScope.TASKS
        ThreadDestination.PROJECTS -> ThreadSearchScope.PROJECTS
        ThreadDestination.NOTES -> ThreadSearchScope.NOTES
        ThreadDestination.HABITS -> ThreadSearchScope.HABITS
        else -> ThreadSearchScope.ALL
    }
    val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val glassTheme = themePreference == com.example.alivetasks.ui.theme.ThemePreference.GLASS.value
    val glassFinish by mainViewModel.glassFinish.collectAsStateWithLifecycle()
    val overlayGlassFinish by mainViewModel.overlayGlassFinish.collectAsStateWithLifecycle()
    val overlayWallpaperOpacity by mainViewModel.overlayWallpaperOpacity.collectAsStateWithLifecycle()
    val opacity by mainViewModel.wallpaperOpacity.collectAsStateWithLifecycle()
    val image = rememberWallpaper(wallpaper)
    val glassUsesDarkAppearance = glassTheme && useDarkGlass(image, opacity, fallbackDark = wallpaper != null || glassBackground.dark)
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
    val id = route.argument.orEmpty()
    LaunchedEffect(kind, id) {
        if (destination != ThreadDestination.NOTE || noteAccess.unlockedId != id) noteAccess.clear()
    }
    var taskTray by rememberSaveable { mutableStateOf<String?>(null) }
    val quickCapture = taskTray != null
    var creationTray by rememberSaveable { mutableStateOf<String?>(null) }
    var quoteCreationAction by rememberSaveable { mutableStateOf<String?>(null) }
    var assignProjectTaskId by rememberSaveable(screen) { mutableStateOf<String?>(null) }
    var notePickerTaskId by rememberSaveable(screen) { mutableStateOf<String?>(null) }
    var noteToReplace by remember(screen) { mutableStateOf<Pair<String, String>?>(null) }
    val collapseTaskGroupsByDefault by mainViewModel.collapseTaskGroupsByDefault.collectAsStateWithLifecycle()
    val homeFilters = rememberSaveable(saver = CollectionFilter.saver) {
        CollectionFilter.savedView(context, LibraryCollectionKind.Home)
    }
    val taskFilters = rememberSaveable(saver = CollectionFilter.saver) {
        CollectionFilter.savedView(context, LibraryCollectionKind.Tasks)
    }
    val projectFilters = rememberSaveable(saver = CollectionFilter.saver) {
        CollectionFilter.savedView(context, LibraryCollectionKind.Projects)
    }
    val noteFilters = rememberSaveable(saver = CollectionFilter.saver) {
        CollectionFilter.savedView(context, LibraryCollectionKind.Notes)
    }
    var notesGrid by remember(prefs) { mutableStateOf(prefs.getBoolean("notesGrid", false)) }
    val isCollection = destination in setOf(ThreadDestination.TASKS, ThreadDestination.PROJECTS, ThreadDestination.NOTES)
    val collectionSelection = remember(screen) { CollectionSelection() }
    val visit: (String) -> Unit = { destination ->
        val target = ThreadRoute.parse(destination)
        navigationExpanded = false
        quickSearchQuery = null
        if (target.destination == ThreadDestination.SEARCH && route.destination != ThreadDestination.SEARCH) fullSearchQuery = ""
        libraryPanelOpen = false
        when (target.destination) {
            ThreadDestination.TASKS -> if (target.argument == "Inbox" || target.argument == "Due") {
                taskFilters.selection = target.argument
                routes = ThreadRouteStack.of(ThreadRoute.of(ThreadDestination.HOME), ThreadRoute.of(ThreadDestination.TASKS))
            } else if (target != route) routes = routes.push(target)
            ThreadDestination.EDIT_TASK, ThreadDestination.CREATE_DATED_TASK,
            ThreadDestination.CREATE_PROJECT_TASK, ThreadDestination.CREATE_TASK -> taskTray = destination
            ThreadDestination.TASK_NOTES -> notePickerTaskId = target.argument
            ThreadDestination.ASSIGN_PROJECT -> assignProjectTaskId = target.argument
            ThreadDestination.TIMELINE -> {
                target.argument.parseLocalDateOrNull()?.let { selectHomeDates(it) }
                routes = ThreadRouteStack.home()
            }
            ThreadDestination.CREATE_PROJECT, ThreadDestination.CREATE_NOTE,
            ThreadDestination.CREATE_PROJECT_NOTE, ThreadDestination.CREATE_TASK_NOTE,
            ThreadDestination.CREATE_TASK_PROJECT -> creationTray = destination
            ThreadDestination.FOCUS ->
                routes = routes.push(ThreadRoute.of(ThreadDestination.ENERGY, target.argument))
            null -> Unit
            else -> if (target != route) routes = routes.push(target)
        }
    }
    val toggleLibrary: () -> Unit = {
        navigationExpanded = false
        quickSearchQuery = null
        libraryPanelOpen = !libraryPanelOpen
    }
    val back: () -> Unit = {
        if (collectionSelection.active) collectionSelection.close()
        else if (routes.size > 1) {
            val returningToSearch = routes.entries.map { it.encoded } == searchReturnStack
            routes = routes.pop()
            if (returningToSearch) {
                quickSearchQuery = searchReturnQuery
                navigationExpanded = true
                searchReturnQuery = null
                searchReturnStack = null
            }
        }
    }
    var addingHabit by rememberSaveable { mutableStateOf(false) }
    var shortcutQuickAdd by rememberSaveable { mutableStateOf(false) }
    var habitAwaitingHistoryConfirmation by remember { mutableStateOf<Habit?>(null) }
    LaunchedEffect(dailyRitualsEnabled) {
        if (!dailyRitualsEnabled) {
            addingHabit = false
            habitAwaitingHistoryConfirmation = null
            routes = routes.removeHabits()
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
                creationTray = null
                addingHabit = false
                taskTray = null
                shortcutQuickAdd = false
                routes = ThreadRouteStack.of(ThreadRoute.of(ThreadDestination.HOME), ThreadRoute.of(ThreadDestination.SECRET_VAULT))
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
    val quickAdd: (Capture) -> Unit = { action ->
        when (action) {
            Capture.TASK -> taskTray = "Create task"
            Capture.NOTE -> visit("Create note")
            Capture.PROJECT -> visit("Create project")
            Capture.HABIT -> addingHabit = dailyRitualsEnabled
        }
    }
    BackHandler((routes.size > 1 || collectionSelection.active), back)
    val dayState = rememberLazyListState()
    val toggle: (Habit) -> Unit = { habit ->
        if (selectedDay <= today) {
            if (selectedDay < today) habitAwaitingHistoryConfirmation = habit
            else mainViewModel.updateHabit(plan.reviseHistory(habit, selectedDay))
        }
    }
    val feedbackHost = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()
    var completedTasksHiddenForReorder by remember { mutableStateOf(false) }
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
        if (celebrate || destination == ThreadDestination.HOME || destination == ThreadDestination.TASKS ||
            destination == ThreadDestination.TASK || destination == ThreadDestination.PROJECT) {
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
                val noun = when (destination) {
                    ThreadDestination.PROJECTS -> "project"
                    ThreadDestination.NOTES -> "note"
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
    val projectEmojis = remember(projects, archived) {
        (projects + archived).associate { it.project.id to it.project.emoji }
    }
    val taskNotes = remember(notes.notes) {
        notes.notes.flatMap { item -> item.note.links().map { taskId -> taskId to item } }
            .groupBy({ it.first }, { it.second })
    }
    fun openCoffeePage() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BUY_ME_A_COFFEE_URL))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showFeedback("No browser is available to open Buy Me a Coffee.")
        }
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
    CompositionLocalProvider(
        LocalHiddenVaultEntry provides (if (!showVaultInLibrary && destination != ThreadDestination.SECRET_VAULT) {
            { visit("Secret vault") }
        } else null),
        LocalCompactHome provides (compactHome && destination == ThreadDestination.HOME)
    ) {
    GlassAppearance(
        enabled = glassTheme, background = glassBackground,
        wallpaper = image, wallpaperSelected = wallpaper != null,
        finish = glassFinish, opacity = opacity,
        overlayFinish = overlayGlassFinish, overlayOpacity = overlayWallpaperOpacity
    ) {
    ThreadTheme(feedback = showFeedback) {
        if (showProfileIntro && !welcomeStarted) {
            state.SaveableStateProvider("welcome") {
                WelcomeScreen(getStarted = { selectedTheme ->
                    if (selectedTheme == ThemePreference.GLASS) {
                        mainViewModel.updateHomeWallpaper(welcomeGlassWallpaperUri(context))
                        mainViewModel.updateWallpaperOpacity(WelcomeGlassOpacity)
                        mainViewModel.saveWallpaperOpacity()
                        mainViewModel.updateGlassFinish(WelcomeGlassFinish)
                        mainViewModel.saveGlassFinish()
                        mainViewModel.updateOverlayWallpaperOpacity(WelcomeOverlayOpacity)
                        mainViewModel.saveOverlayWallpaperOpacity()
                        mainViewModel.updateOverlayGlassFinish(WelcomeOverlayFinish)
                        mainViewModel.saveOverlayGlassFinish()
                    }
                    selectedTheme?.let { mainViewModel.updateThemePreference(it.value) }
                    welcomeStarted = true
                })
            }
            return@ThreadTheme
        }
        if (showProfileIntro || editProfile) {
            ProfileScreen(profileStore, profile, profilePhoto, intro = showProfileIntro,
                onSave = { saved, close -> profile = saved; if (close) editProfile = false },
                onBack = { if (showProfileIntro) welcomeStarted = false else editProfile = false })
            return@ThreadTheme
        }
        ThemedDatePickerHost {
        val drag = remember(selectedDay, timelineMode, timelineExpanded) { DayTaskDrag() }
        val hasNavigationMenu = isFloatingNavRoute(kind)
        // Keep the dock and quick-add controls in the captured page while it slides.
        // The drawer intercepts taps and hides the page from accessibility while open.
        val showNavigationMenu = hasNavigationMenu && !collectionSelection.active &&
            drag.active == null && !quickCapture && creationTray == null && !addingHabit && !shortcutQuickAdd
        LaunchedEffect(showNavigationMenu) {
            if (!showNavigationMenu) navigationExpanded = false
        }
        val feedback = feedbackHost.currentSnackbarData
        val undoShowing = feedback?.visuals?.actionLabel == "Undo"
        val feedbackAboveControls = feedback != null && !undoShowing
        // Replay just the backdrop under the pinned controls, with the same crop and opacity.
        val backdrop = if ((destination == ThreadDestination.HOME || isCollection) && (glassTheme || image != null)) rememberGraphicsLayer() else null
        var backdropCoordinates by remember(backdrop) { mutableStateOf<LayoutCoordinates?>(null) }
        @Composable
        fun FullSearch(vaultSearch: VaultHomeSearch? = null) {
            val scope = ThreadSearchScope.entries.firstOrNull { it.name == id } ?: ThreadSearchScope.ALL
            ThreadSearch(
                fullSearchQuery, { fullSearchQuery = it }, tasks, projects + archived, notes,
                allHabits, dailyRitualsEnabled, quotes, scope,
                visit = {
                    unlockingHomeSearch = false
                    visit(it)
                },
                showVaultSearch = vaultHomeSearchEnabled && id == ThreadSearchScope.ALL.name,
                vaultSearch = vaultSearch,
                unlockVaultSearch = { unlockingHomeSearch = true }
            )
        }
        AppTutorialHost(
            routes = routes,
            changeRoutes = { target ->
                libraryPanelOpen = false
                navigationExpanded = false
                quickSearchQuery = null
                routes = target
            },
            habitsEnabled = dailyRitualsEnabled,
            showSecretsInLibrary = showVaultInLibrary,
            ordinaryLaunch = ordinaryTutorialLaunch,
            replayRequested = replayTutorial,
            consumeReplay = { replayTutorial = false },
            canStart = externalAction == null && incomingShare == null && !libraryPanelOpen &&
                !navigationExpanded && !collectionSelection.active && creationTray == null && quoteCreationAction == null &&
                !quickCapture && !addingHabit && !shortcutQuickAdd && route.argument == null
        ) {
        DailyBackupReminder(
            eligible = destination == ThreadDestination.HOME && ordinaryTutorialLaunch &&
                externalAction == null && incomingShare == null && !tutorialInProgress &&
                showNavigationMenu && !libraryPanelOpen && !navigationExpanded && quoteCreationAction == null &&
                habitAwaitingHistoryConfirmation == null && drag.active == null,
            openBackupSettings = {
                val settings = ThreadDestination.SETTINGS
                visit(settings.routeName)
                visit(ThreadRoute.of(settings, BackupSettingsArgument).encoded)
            }
        )
        if (destination == ThreadDestination.LIBRARY) {
            state.SaveableStateProvider(screen) {
                LibraryScreen(
                    profile = profile,
                    profilePhoto = profilePhoto,
                    editProfile = { editProfile = true },
                    taskCount = tasks.size,
                    habitCount = habits.size.takeIf { dailyRitualsEnabled },
                    projectCount = projects.size + archived.size,
                    noteCount = notes.notes.size,
                    quoteCount = quotes.totalCount,
                    vaultPairCount = vaultPairCount,
                    showVault = showVaultInLibrary,
                    back = back,
                    buyCoffee = ::openCoffeePage,
                    open = visit
                ) {
                    Box(Modifier.fillMaxSize().dayHomeBackground(wallpaperSelected = wallpaper != null)) {
                        HomeWallpaper(image, glassTheme)
                    }
                }
            }
        } else LibraryDrawerLayout(
            screen = screen,
            open = libraryPanelOpen && (isFloatingNavRoute(kind) ||
                destination == ThreadDestination.SECRET_VAULT || destination == ThreadDestination.SETTINGS ||
                destination == ThreadDestination.QUOTES || destination == ThreadDestination.BOOKS),
            dismiss = { libraryPanelOpen = false },
            onCardTap = toggleLibrary,
            drawer = { close ->
                LibraryDrawerContent(
                    profile = profile,
                    profilePhoto = profilePhoto,
                    editProfile = { close(); editProfile = true },
                    saveQrSelection = { fields ->
                        profile = profileStore.saveQrSelection(fields)
                        runCatching { com.example.alivetasks.widget.ProfileQrWidget.refresh(context) }
                    },
                    taskCount = tasks.size,
                    habitCount = habits.size.takeIf { dailyRitualsEnabled },
                    projectCount = projects.size + archived.size,
                    noteCount = notes.notes.size,
                    quoteCount = quotes.totalCount,
                    vaultPairCount = vaultPairCount,
                    showVault = showVaultInLibrary,
                    interactive = libraryPanelOpen,
                    buyCoffee = { close(); openCoffeePage() },
                    open = { destination ->
                        if (isFloatingNavRoute(destination)) {
                            close()
                            searchReturnStack = null
                            searchReturnQuery = null
                            routes = if (destination == "Day thread") ThreadRouteStack.home()
                                else ThreadRouteStack.of(ThreadRoute.of(ThreadDestination.HOME), ThreadRoute.parse(destination))
                        } else visit(destination)
                    }
                )
            }
        ) {
        if (destination == ThreadDestination.QUOTES || destination == ThreadDestination.BOOKS) {
            state.SaveableStateProvider("quotes-library") {
                val background: @Composable () -> Unit = {
                    Box(Modifier.fillMaxSize().dayHomeBackground(wallpaperSelected = wallpaper != null)) {
                        HomeWallpaper(image, glassTheme)
                    }
                }
                val switchPage: (ThreadDestination) -> Unit = { target ->
                    val returningToSearch = routes.entries.map { it.encoded } == searchReturnStack
                    routes = routes.pop().push(ThreadRoute.of(target))
                    if (returningToSearch) searchReturnStack = routes.entries.map { it.encoded }
                }
                QuotesScreen(
                    quotes, destination, route.argument, openLibrary = toggleLibrary,
                    background = background, switchPage = switchPage
                )
            }
            return@LibraryDrawerLayout
        }
        val recordBackdrop = if (backdrop == null) Modifier else Modifier.drawWithContent {
            backdrop.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop)
        }
        Box(
            Modifier.matchParentSize().onGloballyPositioned { backdropCoordinates = it }
                .then(recordBackdrop).dayHomeBackground(wallpaperSelected = wallpaper != null)
        ) {
            HomeWallpaper(image, glassTheme)
        }
        state.SaveableStateProvider(screen) {
            val openHomeDatePicker = LocalDateRangePicker.current
            val filters = when (destination) {
                ThreadDestination.PROJECTS -> projectFilters
                ThreadDestination.NOTES -> noteFilters
                else -> taskFilters
            }
            var archivedHabits by rememberSaveable {
                mutableStateOf(allHabits.any { it.id == id && it.archivedAt != null })
            }
            var habitWeekOffset by rememberSaveable { mutableLongStateOf(0L) }
            val selectedView = if (isCollection) filters.selection else if (archivedHabits) "archived" else "active"
            val scroll = when {
                destination == ThreadDestination.HOME -> dayState
                isCollection || destination == ThreadDestination.HABITS ->
                    key(selectedView) { rememberLazyListState() }
                else -> rememberLazyListState()
            }
            val pageBottomPadding = when {
                collectionSelection.active -> if (feedbackAboveControls) 80.dp else 16.dp
                hasNavigationMenu && feedbackAboveControls -> 160.dp
                hasNavigationMenu -> 96.dp
                feedbackAboveControls -> 80.dp
                else -> 14.dp
            }
            val pinnedEssential = selectedEssential.takeIf { selectedDay == today }
            val focusedTaskId = timer.taskId.takeIf { selectedDay == today }
            var manualOrderActive by remember { mutableStateOf(false) }
            LaunchedEffect(focusedTaskId) { manualOrderActive = false }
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
                id in previouslyFocusedIds -> 1
                else -> 2
            }
            val orderedPending = remember(pending, pinnedEssential, focusedTaskId, previouslyFocusedIds, manualOrderActive) {
                val ordered = if (manualOrderActive) pending else pending.sortedBy { openTaskRank(it.task.id) }
                ordered.pinHomeEssential(pinnedEssential)
            }
            val pendingIds = remember(orderedPending) { orderedPending.map { it.task.id } }
            val pendingById = remember(pending) { pending.associateBy { it.task.id } }
            val displayedPending = drag.previewOrder?.mapNotNull(pendingById::get) ?: orderedPending
            val completedEssential = remember(completed, pinnedEssential) {
                completed.filter { it.task.id == pinnedEssential }
            }
            val hideCompleted = (drag.active != null || completedTasksHiddenForReorder) && !timelineMode
            val threadEntries = remember(completed, displayedPending, pinnedEssential, hideCompleted) {
                if (hideCompleted) completedEssential + displayedPending
                else (completed + displayedPending).pinHomeEssential(pinnedEssential)
            }
            val filteredHome = if (destination == ThreadDestination.HOME) {
                val view by remember(tasks, completed, orderedPending, homeFilters, selectedDay, selectedDayEnd, today, plan, selectedEssential) {
                    derivedStateOf {
                        homeTaskView(tasks, completed + orderedPending, homeFilters, selectedDay, selectedDayEnd, today, plan, selectedEssential)
                    }
                }
                view
            } else null
            val density = LocalDensity.current
            LaunchedEffect(kind, selectedDay, today, timelineMode, autoScrollOpenTask, homeHeaderReady,
                taskFeed is TaskFeedState.Ready, threadEntries, filteredHome) {
                if (destination != ThreadDestination.HOME || selectedDay != today || timelineMode ||
                    taskFeed !is TaskFeedState.Ready || !homeHeaderReady || launchScrollHandled
                ) return@LaunchedEffect

                if (autoScrollOpenTask && filteredHome == null && pending.isNotEmpty()) {
                    // Room can deliver the project and rituals after the tasks. Wait for
                    // the populated list to be measured before positioning the first open row.
                    withFrameNanos { }
                    val layout = snapshotFlow { scroll.layoutInfo }.first { it.totalItemsCount > threadEntries.size }
                    val index = firstOpenHomeTaskIndex(threadEntries, layout.totalItemsCount)
                    if (index != null && !scroll.isScrollInProgress && !scroll.canScrollBackward) {
                        val toolbar = layout.visibleItemsInfo.firstOrNull { it.key == "day-toolbar" }
                        val inset = with(density) { (toolbar?.size ?: 52.dp.roundToPx()) + 4.dp.roundToPx() }
                        scroll.scrollToItem(index, scrollOffset = -inset)
                    }
                }
                launchScrollHandled = true
            }
            fun previewTaskOrder(task: Task, point: Offset) {
                if (timelineMode || task.id == pinnedEssential || drag.inbox.contains(point)) return
                val ids = drag.previewOrder ?: pendingIds
                val from = ids.indexOf(task.id)
                if (from < 0) return
                val target = drag.tasks.entries.firstOrNull { (id, bounds) ->
                    id != task.id && id != pinnedEssential && bounds.contains(point) && bounds.height > 0f
                } ?: return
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
                            y < viewport.top + edge -> scroll.scrollBy(-step)
                            y > viewport.bottom - edge -> scroll.scrollBy(step)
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
                            val visibleOpenAnchor = scroll.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == task.id }
                            val anchorId = task.id.takeIf { visibleOpenAnchor != null }
                            val anchorOffset = visibleOpenAnchor?.offset ?: 0
                            val anchorBaseIndex = anchorId?.let { id ->
                                (visibleOpenAnchor?.index ?: 0) - order.indexOf(id)
                            }
                            val completedCount = completed.size - completedEssential.size
                            manualOrderActive = true
                            plan.prioritize(order)
                            performHaptic()
                            completedTasksHiddenForReorder = true
                            feedbackScope.launch {
                                if (feedbackHost.currentSnackbarData?.visuals?.actionLabel == null) {
                                    feedbackHost.currentSnackbarData?.dismiss()
                                }
                                feedbackScope.launch {
                                    feedbackHost.showSnackbar("Task order updated", duration = SnackbarDuration.Short)
                                }
                                delay(350)
                                completedTasksHiddenForReorder = false
                                withFrameNanos { }
                                val anchorIndex = anchorId?.let { id ->
                                    (anchorBaseIndex ?: 0) + completedCount + order.indexOf(id)
                                } ?: -1
                                if (anchorIndex >= 0) {
                                    scroll.scrollToItem(anchorIndex, scrollOffset = -anchorOffset)
                                }
                            }
                        }
                    }
                }
            }
            val viewTabs = remember(kind) {
                if (isCollection) LibraryCollectionKind.fromRoute(kind).viewTabs() else emptyList()
            }
            val selectView: (String) -> Unit = { filters.selection = it }
            val viewSwipeHandle = remember { SwipePageHandle() }
            val canSwitchView = viewTabs.isNotEmpty() && showNavigationMenu && !navigationExpanded
            val swipePage = when (destination) {
                ThreadDestination.HOME -> selectedDay.toEpochDay()
                ThreadDestination.HABITS -> habitWeekOffset
                else -> viewTabs.indexOfFirst { it.id == selectedView }.toLong()
            }
            val neighborPage: (Int) -> Long? = { step ->
                val next = swipePage + step
                when (destination) {
                    ThreadDestination.HOME -> next.takeIf {
                        LocalDate.ofEpochDay(it).year in 1..9999 &&
                            (selectedDayEnd?.plusDays(step.toLong())?.year ?: 1) in 1..9999
                    }
                    ThreadDestination.HABITS -> next.takeIf {
                        today.habitWeekStart().plusWeeks(it).get(java.time.temporal.WeekFields.ISO.weekBasedYear()) in 1..9999
                    }
                    else -> next.takeIf { swipePage >= 0 && it in 0L until viewTabs.size.toLong() }
                }
            }
            val settlePage: (Long) -> Unit = { page ->
                when (destination) {
                    ThreadDestination.HOME -> {
                        scroll.requestScrollToItem(0)
                        selectHomeDates(LocalDate.ofEpochDay(page), selectedDayEnd?.plusDays(page - swipePage))
                    }
                    ThreadDestination.HABITS -> {
                        scroll.requestScrollToItem(0)
                        habitWeekOffset = page
                    }
                    else -> viewTabs.getOrNull(page.toInt())?.let { selectView(it.id) }
                }
            }
            if (destination == ThreadDestination.SETTINGS && id == BackupSettingsArgument) {
                BackupSettingsPage(mainViewModel, onBack = back)
            } else if (destination == ThreadDestination.SETTINGS) {
                AppSettingsScreen(
                    mainViewModel, toggleLibrary,
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
                    profile = profile,
                    profilePhoto = profilePhoto,
                    editProfile = { editProfile = true },
                    replayTutorial = { replayTutorial = true }
                )
            } else if (destination == ThreadDestination.TASK) {
                TaskDetailPage(
                    item ?: deletedTasks.find { it.task.id == id }, notes, selectedDay, plan,
                    timer, mainViewModel, visit, back, complete, scroll, feedbackHost,
                    projectEmoji = (projects + archived).firstOrNull { it.project.id == item?.task?.projectId }?.project?.emoji,
                    endFocus = { finishFocus() },
                    changeNote = { taskId, noteId -> noteToReplace = taskId to noteId }
                )
            } else if (destination == ThreadDestination.PROJECT || destination == ThreadDestination.NOTE) {
                LibraryDetailPage(kind, id, tasks, projects + archived, notes.notes, deletedNotes, plan,
                    mainViewModel, visit, back, noteAccess, scroll, feedbackHost, railCompletions, complete)
            } else if (destination == ThreadDestination.SECRET_VAULT) {
                SecretVaultScreen(
                    back, initialCreation = VaultCreationAction.fromRoute(route.argument),
                    openLibrary = toggleLibrary,
                    foregroundSession = vaultForegroundSession
                )
            } else Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().clipToBounds()) {
                            val homeDatePicker: @Composable (Modifier) -> Unit = { modifier ->
                                    val headerRadius = HomeControlRadius
                                    val headerChipShape = RoundedCornerShape(headerRadius)
                                    val showDatePicker: () -> Unit = {
                                        val markedDays = tasks.mapNotNullTo(mutableSetOf()) { entry ->
                                            val task = entry.task
                                            if (task.status != "Done") return@mapNotNullTo null
                                            (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let {
                                                java.time.Instant.ofEpochMilli(it)
                                                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                            } ?: task.dueStartDate.parseLocalDateOrNull()
                                        }
                                        if (completed.isNotEmpty()) markedDays.add(selectedDay)
                                        openHomeDatePicker(selectedDay, selectedDayEnd, markedDays) { start, end ->
                                            selectHomeDates(start, end)
                                        }
                                    }
                                    Box(
                                        modifier.tutorialAnchor(TutorialControl.Date, showDatePicker)
                                            .sizeIn(minWidth = StandardTouchTarget, minHeight = StandardTouchTarget).clip(headerChipShape)
                                            .appHapticClickable(onClick = showDatePicker),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            Modifier.clip(headerChipShape).dayHomeGlass(headerRadius, Tile, balanceReflection = true)
                                                .heightIn(min = ControlPillHeight)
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
                                            val label = selectedDayEnd?.let {
                                                "${shortDate(selectedDay.toString())} – ${shortDate(it.toString())}"
                                            } ?: "$dayLabel, $dateLabel"
                                            Text(label.uppercase(), Modifier.weight(1f, fill = false),
                                                color = Ink, fontFamily = SecondaryFontFamily, fontSize = 11.sp, maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                            Icon(ModernIcons.ChevronDown, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                            }
                            val dateAndLibrary: @Composable () -> Unit = {
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = PageControlsHeight),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LibraryTrigger(onClick = toggleLibrary)
                                    Row(
                                        Modifier.weight(1f).padding(start = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        homeDatePicker(Modifier.weight(1f, fill = false))
                                        CollectionViewMenu(
                                            LibraryCollectionKind.Home, homeFilters, emptyList(), emptyList(),
                                            emptyList(), emptyList(), collapseTaskGroupsByDefault, compact = true,
                                            clearRange = { selectedDayEndText = null }
                                        )
                                    }
                                }
                            }
                    if (destination == ThreadDestination.HOME) {
                        Column(Modifier.fillMaxWidth().homeBackdrop(backdrop, backdropCoordinates).pointerInput(Unit) {}
                            .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding)) { dateAndLibrary() }
                    }
                    if (isCollection && !collectionSelection.active) {
                        Column(Modifier.fillMaxWidth().homeBackdrop(backdrop, backdropCoordinates).pointerInput(Unit) {}
                            .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding)) {
                            CollectionTopControls(LibraryCollectionKind.fromRoute(kind), filters, tasks, deletedTasks, projects + archived,
                                notes.notes, LocalDate.now(), collapseTaskGroupsByDefault,
                                openLibrary = toggleLibrary, notesGrid = notesGrid,
                                toggleNotesGrid = {
                                    notesGrid = !notesGrid
                                    prefs.edit().putBoolean("notesGrid", notesGrid).apply()
                                })
                        }
                    }
                    if (destination == ThreadDestination.HABITS) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding)
                                .heightIn(min = PageControlsHeight),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LibraryTrigger(onClick = toggleLibrary)
                            Row(
                                Modifier.weight(1f).padding(start = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (allHabits.any { (it.archivedAt != null) == archivedHabits }) {
                                    HabitWeekFilter(today, habitWeekOffset, allHabits, archivedHabits, plan,
                                        modifier = Modifier.weight(1f, fill = false)) { habitWeekOffset = it }
                                }
                                CollectionSortButton(
                                    label = if (archivedHabits) "Show active rituals" else "Show archived rituals",
                                    icon = if (archivedHabits) ModernIcons.ArchiveFilled else ModernIcons.Archive,
                                    compact = true
                                ) { archivedHabits = !archivedHabits }
                            }
                        }
                    }
                @Composable
                fun SwipeLibraryList(pageArchived: Boolean, activeView: Boolean) {
                    if (destination == ThreadDestination.HABITS &&
                        allHabits.none { (it.archivedAt != null) == pageArchived }) {
                        Column(Modifier.fillMaxSize().padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageTitleTopPadding)) {
                            DayThreadHeading(if (pageArchived) "Archived rituals" else "Rituals")
                            CollectionEmptyContent(
                                message = if (pageArchived) "No archived rituals." else "No rituals yet.",
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                actionLabel = if (pageArchived) null else "Add ritual",
                                actionIcon = ModernIcons.Ritual,
                                detail = if (pageArchived) "Rituals you archive will appear here."
                                else "Add a ritual to start tracking your daily routine."
                            ) { quickAdd(Capture.HABIT) }
                        }
                        return
                    }
                    val initialRitualId = id.takeIf { destination == ThreadDestination.HABITS && it.isNotEmpty() }
                    var selectedRitualId by rememberSaveable(initialRitualId) { mutableStateOf(initialRitualId) }
                    SwipePages(
                        swipePage, neighborPage, settlePage, Modifier.fillMaxSize(),
                        handle = viewSwipeHandle.takeIf { isCollection },
                        enabled = activeView && !navigationExpanded && !collectionSelection.active &&
                            (destination == ThreadDestination.HOME || destination == ThreadDestination.HABITS || canSwitchView)
                    ) { page, activePage ->
                        val active = activePage && activeView
                        val pageScroll = if (active) scroll else rememberLazyListState()
                        val pageDay = if (destination == ThreadDestination.HOME) LocalDate.ofEpochDay(page) else selectedDay
                        val pageEnd = selectedDayEnd?.plusDays(pageDay.toEpochDay() - selectedDay.toEpochDay())
                        val pagePlan = if (pageDay == selectedDay) plan else remember(pageDay) { DayPlan(prefs, pageDay) }
                        val pageContent = if (pageDay == selectedDay) dayContent
                            else rememberHomeDayContent(tasks, backlog, pageDay, today, pagePlan)
                        val pageEntries = if (active) threadEntries
                            else (pageContent.completed + pageContent.pending).pinHomeEssential(pageContent.essentialId.takeIf { pageDay == today })
                        val pageFilteredHome = if (active || destination != ThreadDestination.HOME) filteredHome
                            else homeTaskView(tasks, pageEntries, homeFilters, pageDay, pageEnd, today, pagePlan, pageContent.essentialId)
                        val pageFilters = if (active || !isCollection) filters else {
                            val encoded = filters.encodeView()
                            remember(encoded, page) {
                                checkNotNull(CollectionFilter.decodeView(encoded)).apply {
                                    selection = viewTabs[page.toInt()].id
                                }
                            }
                        }
                        val pageDrag = if (active) drag else remember { DayTaskDrag() }
                        val noteColumns = if (destination == ThreadDestination.NOTES && notesGrid) {
                            val available = LocalConfiguration.current.screenWidthDp.dp - PageHorizontalInset * 2
                            (available / 176.dp).toInt().coerceAtLeast(2)
                        } else 1
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().clipToBounds()
                                    .then(if (active) Modifier.onGloballyPositioned { drag.viewport = it.boundsInRoot() } else Modifier)
                                    .then(if (kind.startsWith("Create")) Modifier.imePadding() else Modifier),
                                state = pageScroll,
                                userScrollEnabled = destination != ThreadDestination.FOCUS && destination != ThreadDestination.ENERGY,
                                contentPadding = PaddingValues(
                                    start = PageHorizontalInset,
                                    end = PageHorizontalInset,
                                    top = when {
                                        destination == ThreadDestination.HOME || isCollection || destination == ThreadDestination.HABITS -> PageTitleTopPadding
                                        else -> 14.dp
                                    },
                                    bottom = pageBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(when (destination) {
                                    ThreadDestination.HOME -> 0.dp
                                    ThreadDestination.PROJECTS, ThreadDestination.NOTES ->
                                        if (noteColumns > 1 || LocalHomeGlass.current) 8.dp else 2.dp
                                    ThreadDestination.TASKS, ThreadDestination.HABITS -> 8.dp
                                    else -> 10.dp
                                })) {
                                if (kind !in setOf("Day thread", "Library", "Settings", "Quotes", "All tasks", "Habits", "Projects", "Notes", "Project", "Task", "Note", "Focus", "Energy", "Create note", "Create project note")) {
                                    item {
                                        ThemedBackButton(
                                            "←  ${routes.entries.getOrNull(routes.size - 2)?.routeName}",
                                            back
                                        )
                                    }
                                }
                                when (destination) {
                                    ThreadDestination.HOME -> HomeScreen(
                                        retryTasks = mainViewModel::retryTaskRead,
                                        updateHabit = mainViewModel::updateHabit,
                                        saveTaskSchedule = mainViewModel::setDayThreadSchedule,
                                        createScheduledTask = { name, range, emoji, priority, onSaved ->
                                            mainViewModel.createTask(
                                                name = name, description = null, startDate = pageDay.toString(),
                                                endDate = null, projectId = null, priority = priority,
                                                startTime = formatCalendarMinute(range.first, true),
                                                endTime = formatCalendarMinute(range.last, true),
                                                emoji = emoji, onSaved = onSaved
                                            )
                                        },
                                        taskFeed = taskFeed,
                                        tasks = tasks,
                                        dayContent = pageContent,
                                        threadEntries = pageEntries,
                                        filteredView = pageFilteredHome,
                                        filters = homeFilters,
                                        clearView = {
                                            homeFilters.applyView(CollectionFilter.defaultView(LibraryCollectionKind.Home))
                                            selectedDayEndText = null
                                        },
                                        collapseTaskGroupsByDefault = collapseTaskGroupsByDefault,
                                        timer = timer,
                                        now = now,
                                        today = today,
                                        selectedDay = pageDay,
                                        plan = pagePlan,
                                        compactHome = compactHome,
                                        selectedDayEnd = pageEnd,
                                        timelineMode = timelineMode,
                                        timelineExpanded = timelineExpanded,
                                        dayViewMotion = dayViewMotion,
                                        quotes = quotes,
                                        dailyRitualsEnabled = dailyRitualsEnabled,
                                        essentialProjectContent = {
                                            essentialProject?.let { entry ->
                                                EssentialProjectCard(entry) {
                                                    visit("Project/${entry.project.id}")
                                                }
                                            }
                                        },
                                        dailyRitualLayout = dailyRitualLayout,
                                        habits = habits,
                                        addRitual = { quickAdd(Capture.HABIT) },
                                        openHabits = {
                                            // These values belong to the saved Rituals screen, not Home.
                                            state.removeState(ThreadDestination.HABITS.routeName)
                                            visit(ThreadDestination.HABITS.routeName)
                                        },
                                        drag = pageDrag,
                                        railCompletions = railCompletions,
                                        linkedNotes = { taskNotes[it].orEmpty() },
                                        projectEmoji = { it?.let(projectEmojis::get) },
                                        visit = visit,
                                        toggle = toggle,
                                        complete = complete,
                                        changePriority = ::changePriority,
                                        openTaskNotes = ::openTaskNotes,
                                        openTaskProject = ::openTaskProject,
                                        showFeedback = showFeedback,
                                        runningRailProgress = ::runningRailProgress,
                                        recordedRailProgress = ::recordedRailProgress,
                                        dropTask = ::dropTask,
                                        previewTaskOrder = ::previewTaskOrder,
                                        schedule = ::schedule,
                                        moveToToday = { selectHomeDates(today) },
                                        toggleTimelineExpansion = { timelineExpanded = !timelineExpanded },
                                        toggleTimeline = {
                                            feedbackScope.launch {
                                                dayViewFade.snapTo(0.35f)
                                                timelineMode = !timelineMode
                                                prefs.edit().putBoolean("timelineMode", timelineMode).apply()
                                                dayViewFade.animateTo(1f, tween(220, easing = LinearOutSlowInEasing))
                                            }
                                        },
                                        pinnedBackground = { Modifier.homeBackdrop(backdrop, backdropCoordinates) },
                                        dayStartHour = prefs.getInt(CalendarStartHourKey, 0),
                                        dayEndHour = prefs.getInt(CalendarEndHourKey, 24)
                                    )
                                    ThreadDestination.TIME_BUDGET -> item {
                                        PlanningPage(
                                            dayRows, plan, readOnly = isPast,
                                            focusedMinutes = { timer.focusedMinutes(it, now) ?: 0 },
                                            move = { entry, date ->
                                                val task = entry.task
                                                val start = task.dueStartDate.parseLocalDateOrNull()
                                                val end = task.dueEndDate.parseLocalDateOrNull()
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
                                    ThreadDestination.SEARCH -> item(key = "full-search") {
                                        if (!unlockingHomeSearch) FullSearch()
                                    }
                                    ThreadDestination.FOCUS, ThreadDestination.ENERGY -> item {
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
                                    ThreadDestination.HABITS -> habitHistoryItems(
                                        allHabits, today, plan, mainViewModel::updateHabit, pageArchived, page
                                    ) { habit ->
                                        if (active) {
                                            selectedRitualId = habit.id
                                        }
                                    }
                                    else -> threadLibrary(destination, if (active) id else "", pageFilters, today, tasks, deletedTasks, projects + archived, notes, deletedNotes, plan, visit,
                                        complete,
                                        dailyRitualsEnabled, collapseTaskGroupsByDefault, mainViewModel, back,
                                        noteColumns = noteColumns,
                                        openLibrary = toggleLibrary,
                                        collectionSelection = collectionSelection, applySelection = applySelection,
                                        pinnedBackground = { Modifier.homeBackdrop(backdrop, backdropCoordinates) },
                                        focusedMinutes = { timer.focusedMinutes(it, now) })
                                }
                            }
                    }
                    if (destination == ThreadDestination.HABITS) {
                        allHabits.firstOrNull { it.id == selectedRitualId }?.let { habit ->
                            RitualDetailPage(habit, today, plan, mainViewModel::updateHabit,
                                toggle = { mainViewModel.updateHabit(plan.reviseHistory(it, today)) },
                                onArchiveToggle = {
                                    mainViewModel.updateHabit(habit.copy(
                                        archivedAt = if (habit.archivedAt == null) System.currentTimeMillis() else null
                                    ))
                                    selectedRitualId = null
                                },
                                dismiss = { selectedRitualId = null })
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    SwipeLibraryList(archivedHabits, true)
                }
                }
                if (canSwitchView) {
                    FloatingViewDock(viewTabs, selectedView, scrollState = scroll,
                        swipeHandle = viewSwipeHandle, choose = selectView)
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
        if (kind !in setOf("Task", "Project", "Note", "Secret vault")) {
            ThreadFeedbackHost(
                state = feedbackHost,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = when {
                        undoShowing -> 20.dp
                        showNavigationMenu -> 86.dp
                        else -> 24.dp
                    })
            )
        }
        @Composable
        fun QuickMenu(vaultSearch: VaultHomeSearch? = null) {
            FloatingQuickAdd(
                expanded = navigationExpanded,
                onExpandedChange = {
                    navigationExpanded = it
                    if (!it) unlockingHomeSearch = false
                },
                onQuickAdd = quickAdd,
                showHabits = dailyRitualsEnabled,
                captureOnly = when (destination) {
                    ThreadDestination.TASKS -> Capture.TASK
                    ThreadDestination.PROJECTS -> Capture.PROJECT
                    ThreadDestination.NOTES -> Capture.NOTE
                    ThreadDestination.HABITS -> Capture.HABIT
                    else -> null
                },
                searchMatches = { query ->
                    val secrets = if (destination == ThreadDestination.HOME && vaultHomeSearchEnabled) {
                        homeVaultMatches(query, vaultSearch)
                    } else emptyList()
                    secrets + rememberThreadSearchMatches(query, tasks, projects + archived, notes, allHabits,
                        dailyRitualsEnabled, quotes, collectionSearchScope)
                },
                query = quickSearchQuery,
                onQueryChange = { quickSearchQuery = it },
                resultsScroll = quickSearchScroll,
                notesLoaded = collectionSearchScope !in setOf(ThreadSearchScope.ALL, ThreadSearchScope.NOTES) || notes.loaded,
                onSearchResult = result@{ destination ->
                    if (destination == UnlockSecretsSearchResult) {
                        unlockingHomeSearch = true
                        return@result
                    }
                    unlockingHomeSearch = false
                    val previousStack = routes
                    val query = quickSearchQuery
                    visit(destination)
                    if (previousStack != routes) {
                        searchReturnStack = routes.entries.map { it.encoded }
                        searchReturnQuery = query
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onCopySearchResult = vaultSearch?.copy,
                reverseActions = destination == ThreadDestination.HOME,
                extraActions = if (destination == ThreadDestination.HOME) {
                    buildList {
                        add(AddQuoteAction)
                        add(AddBookAction)
                        if (showVaultInLibrary) addAll(VaultCreationAction.entries.map { it.quickAction })
                    }
                } else emptyList(),
                onQuickAction = { action ->
                    when (action) {
                        AddQuoteAction.id, AddBookAction.id -> quoteCreationAction = action
                        else -> visit("${ThreadDestination.SECRET_VAULT.routeName}/$action")
                    }
                }
            )
        }

        val homeQuickSearch = showNavigationMenu && destination == ThreadDestination.HOME && navigationExpanded
        val fullHomeSearch = destination == ThreadDestination.SEARCH && id == ThreadSearchScope.ALL.name
        if (vaultHomeSearchEnabled && unlockingHomeSearch && (homeQuickSearch || fullHomeSearch)) {
            SecretVaultScreen(
                back = { unlockingHomeSearch = false },
                searchContent = { vaultSearch ->
                    if (homeQuickSearch) QuickMenu(vaultSearch)
                    else ThreadFullscreenOverlay {
                        LazyColumn(
                            Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
                            contentPadding = PaddingValues(24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                ThemedBackButton("← HOME SEARCH", { unlockingHomeSearch = false })
                                FullSearch(vaultSearch)
                            }
                        }
                    }
                }
            )
        } else if (showNavigationMenu) {
            QuickMenu()
        }
        LaunchedEffect(homeQuickSearch, fullHomeSearch, vaultHomeSearchEnabled) {
            if ((!homeQuickSearch && !fullHomeSearch) || !vaultHomeSearchEnabled) unlockingHomeSearch = false
        }
        if (essentialCelebration > 0) key(essentialCelebration) {
            EssentialCelebration(Modifier.matchParentSize()) { essentialCelebration = 0 }
        }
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
                addAction = if (task.projectId != null) null else "Create a project" to {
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
        noteToReplace?.let { (taskId, noteId) ->
            CaptureLinkPicker(
                CaptureLink.NOTE, captureNoteChoices(notes.notes), setOf(noteId),
                dismiss = { noteToReplace = null }, title = "Change note", emptyMessage = "No notes available.",
                singleSelection = true
            ) { ids ->
                noteToReplace = null
                ids.singleOrNull()?.takeIf { it != noteId }?.let { replacement ->
                    mainViewModel.changeTaskNote(taskId, noteId, replacement) { saved ->
                        showFeedback(if (saved) "Note changed" else "Couldn’t change the note")
                    }
                }
            }
        }
        notePickerTaskId?.let { taskId ->
            val linkedNotes = taskNotes[taskId].orEmpty()
            val singleNote = linkedNotes.singleOrNull()
            if (singleNote != null) {
                LaunchedEffect(taskId, singleNote.note.id) {
                    notePickerTaskId = null
                    visit("Note/${singleNote.note.id}")
                }
                return@let
            }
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
        quoteCreationAction?.let { action ->
            val request = remember(action, quotes) {
                if (action == AddBookAction.id) quotes.newBookRequest() else quotes.newQuoteRequest()
            }
            key(action) { QuoteEditorSheet(request) { quoteCreationAction = null } }
        }
        creationTray?.let { destination ->
            val targetId = destination.substringAfter("/", "").ifBlank { null }
            when (destination.substringBefore("/")) {
                "Create project", "Create task project" ->
                    ProjectCaptureSheet(mainViewModel, tasks, dismiss = { creationTray = null }, initialTaskId = targetId)
                else -> {
                    val taskId = targetId.takeIf { destination.startsWith("Create task note/") }
                    if (taskId != null && taskFeed is TaskFeedState.Loading) return@let
                    val initialTask = taskId?.let { id -> tasks.find { it.task.id == id }?.task }
                    if (taskId != null && initialTask == null) {
                        LaunchedEffect(taskId) {
                            creationTray = null
                            showFeedback(if (taskFeed is TaskFeedState.Failed) "Couldn’t load tasks" else "This task is no longer available.")
                        }
                        return@let
                    }
                    val initialProjectId = if (destination.startsWith("Create project note/")) targetId else initialTask?.projectId
                    NoteDraftScreen(null, "", initialProjectId, projects, tasks, mainViewModel,
                        back = { creationTray = null }, initialTaskId = taskId)
                }
            }
        }
        if (shortcutQuickAdd) {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            CreationTray(state, dismiss = { shortcutQuickAdd = false }) {
                Heading("Quick Add")
                Spacer(Modifier.height(8.dp))
                Capture.entries.filter {
                    dailyRitualsEnabled || it != Capture.HABIT
                }.forEach { capture ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).appHapticClickable {
                            shortcutQuickAdd = false
                            quickAdd(capture)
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
        HomeTaskCaptureOverlay(
            route = taskTray,
            taskFeedReady = taskFeed is TaskFeedState.Ready,
            tasks = tasks,
            selectedDay = if (destination == ThreadDestination.HOME) selectedDay else today,
            selectedDayEnd = selectedDayEnd.takeIf { destination == ThreadDestination.HOME },
            projects = projects + archived,
            notes = notes.notes,
            viewModel = mainViewModel,
            onDismiss = { taskTray = null },
            onUnavailable = { showFeedback("This task is no longer available.") },
            onSaved = { scheduled ->
                val wasEditing = taskTray?.startsWith("Edit task") == true
                taskTray = null
                showFeedback(when {
                    wasEditing -> "Task updated"
                    scheduled -> "Scheduled task saved"
                    else -> "Task saved to Inbox"
                })
            }
        )
        val essentialReplacement by mainViewModel.essentialReplacement.collectAsStateWithLifecycle()
        val projectReplacement by mainViewModel.projectReplacement.collectAsStateWithLifecycle()
        projectReplacement?.let { request ->
            ThreadAlertDialog(
                onDismissRequest = { request.decision.complete(false) },
                title = { Text("Replace Essential project?") },
                text = {
                    Text("“${request.previousName}” will move to Should Do. The new Essential project will appear on Home.")
                },
                confirmButton = {
                    HapticTextButton(primary = true, onClick = { request.decision.complete(true) }) { Text("Replace") }
                },
                dismissButton = {
                    HapticTextButton(onClick = { request.decision.complete(false) }) { Text("Cancel") }
                }
            )
        }
        focusReview?.let { review ->
            FocusTimeReviewDialog(review, dismiss = { focusReview = null }) { actual ->
                focusReview = null
                review.after(actual)
            }
        }
        if (essentialReplacement != null) {
            ThreadAlertDialog(
                onDismissRequest = { mainViewModel.resolveEssentialReplacement(false) },
                title = { Text("Replace Essential?") },
                text = { Text("An Essential task is already assigned for this date. Replacing it moves the previous task to Should Do.") },
                confirmButton = {
                    HapticTextButton(primary = true, onClick = { mainViewModel.resolveEssentialReplacement(true) }) { Text("Replace") }
                },
                dismissButton = {
                    HapticTextButton(onClick = { mainViewModel.resolveEssentialReplacement(false) }) { Text("Cancel") }
                }
            )
        }
        habitAwaitingHistoryConfirmation?.takeUnless { !dailyRitualsEnabled || destination == ThreadDestination.SECRET_VAULT }?.let { habit ->
            val checked = selectedDay.toString() in plan.history(habit)
            ThreadAlertDialog(
                onDismissRequest = { habitAwaitingHistoryConfirmation = null },
                title = { Text("Edit past check-in?") },
                text = { Text("Change ${habit.name} for ${selectedDay.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}?") },
                confirmButton = {
                    HapticTextButton(primary = true, onClick = {
                        val revised = plan.reviseHistory(habit, selectedDay)
                        mainViewModel.updateHabit(revised)
                        habitAwaitingHistoryConfirmation = null
                    }) { Text(if (checked) "Undo check-in" else "Mark complete") }
                },
                dismissButton = { HapticTextButton(onClick = { habitAwaitingHistoryConfirmation = null }) { Text("Cancel") } }
            )
        }
        shareAwaitingConfirmation?.takeUnless { destination == ThreadDestination.SECRET_VAULT }?.let { share ->
            ThreadAlertDialog(
                onDismissRequest = { shareAwaitingConfirmation = null },
                title = { Text(share.title.orEmpty().ifBlank { "Save shared text?" }) },
                text = { Text(share.text) },
                confirmButton = {
                    HapticTextButton(primary = true, onClick = {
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
}
