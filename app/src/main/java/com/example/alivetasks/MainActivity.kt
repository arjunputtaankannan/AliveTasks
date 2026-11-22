package com.example.alivetasks

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.filled.GridView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.CalendarScreen
import com.example.alivetasks.ui.screens.FocusModeDialog
import com.example.alivetasks.ui.screens.HomeScreen
import com.example.alivetasks.ui.daythread.DayThreadScreen
import com.example.alivetasks.ui.daythread.ThreadEditors
import com.example.alivetasks.ui.screens.IncomingShareDialog
import com.example.alivetasks.ui.screens.SharedIncomingContent
import com.example.alivetasks.ui.screens.NotesScreen
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.screens.ProjectsScreen
import com.example.alivetasks.ui.screens.SettingsScreen
import com.example.alivetasks.ui.screens.TrashScreen
import com.example.alivetasks.ui.screens.TaskSheetContent
import com.example.alivetasks.ui.screens.TasksScreen
import com.example.alivetasks.ui.common.GlobalSearchRequest
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.widget.QuickActionWidgetProvider
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private var initialActionState by mutableStateOf<String?>(null)
    private var incomingSharedContentState by mutableStateOf<SharedIncomingContent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { false }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        // Run notification channels & widget sync off the critical launch path
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                com.example.alivetasks.reminder.TaskReminderReceiver.ensureChannels(applicationContext)
                refreshAllWidgets()
            } catch (_: Exception) {}
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        setContent {
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
            AliveTasksTheme(
                themePreferenceString = themePreference
            ) {
                MainScreen(
                    mainViewModel = mainViewModel,
                    initialAction = initialActionState,
                    clearInitialAction = { initialActionState = null },
                    incomingSharedContent = incomingSharedContentState,
                    clearSharedContent = { incomingSharedContentState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent?.let {
            if (it.action == Intent.ACTION_SEND) {
                val sharedText = it.getStringExtra(Intent.EXTRA_TEXT)
                val sharedSubject = it.getStringExtra(Intent.EXTRA_SUBJECT)
                if (!sharedText.isNullOrBlank()) {
                    this.incomingSharedContentState = SharedIncomingContent(
                        title = sharedSubject?.trim(),
                        text = sharedText.trim()
                    )
                }
            } else {
                when (it.action) {
                    TaskWidgetProvider.ACTION_ADD_TASK, QuickActionWidgetProvider.ACTION_ADD_TASK, "com.example.alivetasks.ACTION_ADD_TASK" -> {
                        this.initialActionState = TaskWidgetProvider.ACTION_ADD_TASK
                    }
                    QuickActionWidgetProvider.ACTION_ADD_NOTE, "com.example.alivetasks.ACTION_ADD_NOTE" -> {
                        this.initialActionState = QuickActionWidgetProvider.ACTION_ADD_NOTE
                    }
                    QuickActionWidgetProvider.ACTION_START_FOCUS, "com.example.alivetasks.ACTION_START_FOCUS" -> {
                        this.initialActionState = QuickActionWidgetProvider.ACTION_START_FOCUS
                    }
                }
            }
        }
    }

    private fun refreshAllWidgets() {
        try {
            val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(this)

            // QuickTaskWidgetProvider
            val taskComponent = android.content.ComponentName(this, com.example.alivetasks.widget.QuickTaskWidgetProvider::class.java)
            val taskIds = appWidgetManager.getAppWidgetIds(taskComponent)
            if (taskIds.isNotEmpty()) {
                for (id in taskIds) {
                    appWidgetManager.updateAppWidget(id, com.example.alivetasks.widget.QuickTaskWidgetProvider.buildRemoteViews(this))
                }
            }

            // QuickNoteWidgetProvider
            val noteComponent = android.content.ComponentName(this, com.example.alivetasks.widget.QuickNoteWidgetProvider::class.java)
            val noteIds = appWidgetManager.getAppWidgetIds(noteComponent)
            if (noteIds.isNotEmpty()) {
                for (id in noteIds) {
                    appWidgetManager.updateAppWidget(id, com.example.alivetasks.widget.QuickNoteWidgetProvider.buildRemoteViews(this))
                }
            }

            // QuickActionWidgetProvider
            val actionComponent = android.content.ComponentName(this, com.example.alivetasks.widget.QuickActionWidgetProvider::class.java)
            val actionIds = appWidgetManager.getAppWidgetIds(actionComponent)
            if (actionIds.isNotEmpty()) {
                for (id in actionIds) {
                    com.example.alivetasks.widget.QuickActionWidgetProvider.updateAppWidget(this, appWidgetManager, id)
                }
            }
        } catch (_: Exception) {}
    }
}

data class BottomNavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: String
)

@Composable
fun AppBottomBar(
    selectedRoute: String,
    onRouteSelected: (String) -> Unit,
    onSwipeNext: () -> Unit = {},
    onSwipePrev: () -> Unit = {},
    isQuickInputActive: Boolean = false,
    animationsEnabled: Boolean = true,
    onAddClick: () -> Unit
) {
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val navItems = listOf(
        BottomNavTab("Home", ModernIcons.RoundedHome, ModernIcons.RoundedHome, MainViewModel.ENTITY_HOME),
        BottomNavTab("Tasks", ModernIcons.RoundedTasks, ModernIcons.RoundedTasks, MainViewModel.ENTITY_TODOS),
        BottomNavTab("Projects", ModernIcons.RoundedFolder, ModernIcons.RoundedFolder, MainViewModel.ENTITY_PROJECTS),
        BottomNavTab("Notes", ModernIcons.RoundedChat, ModernIcons.RoundedChat, MainViewModel.ENTITY_NOTES)
    )

    // Physics weight / seesaw tilt effect: active item weighs down its side of the bar
    val targetTilt = if (animationsEnabled) {
        when (selectedRoute) {
            MainViewModel.ENTITY_HOME -> -3.4f     // Heavy left tilt
            MainViewModel.ENTITY_TODOS -> -1.1f    // Subtle left tilt
            MainViewModel.ENTITY_PROJECTS -> 1.1f  // Subtle right tilt
            MainViewModel.ENTITY_NOTES -> 3.4f     // Heavy right tilt
            else -> 0f
        }
    } else 0f

    val animatedTilt by if (animationsEnabled) {
        animateFloatAsState(
            targetValue = targetTilt,
            animationSpec = spring(
                dampingRatio = 0.48f, // Bouncy spring that physically oscillates like a seesaw when weight changes!
                stiffness = 260f
            ),
            label = "dockTilt"
        )
    } else {
        rememberUpdatedState(0f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "fabPulse")
    val fabPulseScale by if (animationsEnabled && isQuickInputActive) {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )
    } else {
        rememberUpdatedState(1.0f)
    }

    val dockBgColor = if (isDarkTheme) com.example.alivetasks.ui.screens.notes.NotesTokens.Surface else Color.White

    val dockBorderColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val density = LocalDensity.current
    var dockDragDistance by remember { mutableFloatStateOf(0f) }
    val isAddButtonVisible = true

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Floating 4-icon Pill Dock with physical seesaw weight tilt & swipe gestures
        Surface(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 306.dp)
                .height(64.dp)
                .graphicsLayer {
                    rotationZ = 0f
                    cameraDistance = 12f * density.density
                }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        dockDragDistance += delta
                    },
                    onDragStarted = {
                        dockDragDistance = 0f
                    },
                    onDragStopped = { velocity ->
                        val threshold = with(density) { 35.dp.toPx() }
                        if (dockDragDistance < -threshold || velocity < -400f) {
                            onSwipeNext()
                        } else if (dockDragDistance > threshold || velocity > 400f) {
                            onSwipePrev()
                        }
                        dockDragDistance = 0f
                    }
                ),
            shape = RoundedCornerShape(22.dp),
            color = dockBgColor,
            // Keep the dock's explicit Notes surface color. Material tonal elevation
            // applies an overlay when this matches colorScheme.surface.
            tonalElevation = 0.dp,
            shadowElevation = 16.dp,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = dockBorderColor
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    NotesNavTabItem(item, selectedRoute == item.route, isDarkTheme, Modifier.weight(1f), onRouteSelected)
                }
            }
        }

        // Floating Action Button outside right next to the bar (visible only on actionable tabs: Tasks, Projects, Notes)
        AnimatedVisibility(
            visible = isAddButtonVisible,
            enter = if (animationsEnabled) {
                scaleIn(spring(dampingRatio = 0.55f, stiffness = 320f)) + fadeIn(tween(180)) + expandHorizontally()
            } else EnterTransition.None,
            exit = if (animationsEnabled) {
                scaleOut(tween(150)) + fadeOut(tween(150)) + shrinkHorizontally()
            } else ExitTransition.None
        ) {
            Surface(
                modifier = Modifier
                    .size(64.dp)
                    .scale(fabPulseScale),
                shape = RoundedCornerShape(22.dp),
                color = if (isQuickInputActive) MaterialTheme.colorScheme.primary else if (isDarkTheme) com.example.alivetasks.ui.screens.notes.NotesTokens.SurfaceRaised else MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAddClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dock_sparkles),
                        contentDescription = if (isQuickInputActive) "Create Quick Item" else "Quick Action",
                        tint = if (isQuickInputActive) MaterialTheme.colorScheme.onPrimary else Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesNavTabItem(item: BottomNavTab, isSelected: Boolean, isDarkTheme: Boolean, modifier: Modifier, onRouteSelected: (String) -> Unit) {
    val tokens = com.example.alivetasks.ui.screens.notes.NotesTokens
    val activeSurface = if (isDarkTheme) Color.White else Color(0xFF19191C)
    val activeContent = if (isDarkTheme) tokens.Background else Color.White
    val inactiveContent = if (isDarkTheme) tokens.TextTertiary else Color(0xFF63636B)
    Column(
        modifier = modifier.fillMaxHeight().padding(NotesNavPadding.Vertical).clip(RoundedCornerShape(17.dp))
            .background(if (isSelected) activeSurface else Color.Transparent)
            .clickable { onRouteSelected(item.route) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(item.selectedIcon, item.title, tint = if (isSelected) activeContent else inactiveContent, modifier = Modifier.size(18.dp))
        Text(item.title, color = if (isSelected) activeContent else inactiveContent, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

private object NotesNavPadding { val Vertical = 2.dp }

@Composable
private fun BottomNavTabItem(
    item: BottomNavTab,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    dockTiltAngle: Float,
    animationsEnabled: Boolean = true,
    onRouteSelected: (String) -> Unit
) {
    // Physical weight drop squish effect: compresses vertically, expands horizontally on impact!
    val squishAnim = remember { Animatable(1f) }
    LaunchedEffect(isSelected, animationsEnabled) {
        if (isSelected && animationsEnabled) {
            squishAnim.snapTo(0.82f)
            squishAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.42f,
                    stiffness = 280f
                )
            )
        } else {
            squishAnim.snapTo(1f)
        }
    }

    val activePillColor = if (isDarkTheme) {
        Color.White
    } else {
        Color(0xFF19191C)
    }

    val animatedPillColor by animateColorAsState(
        targetValue = if (isSelected) activePillColor else Color.Transparent,
        animationSpec = if (animationsEnabled) tween(durationMillis = 200) else snap(),
        label = "tabPillBg"
    )

    val activeIconTint = if (isDarkTheme) {
        Color(0xFF141416)
    } else {
        Color.White
    }

    val inactiveIconTint = if (isDarkTheme) {
        Color(0xFF9E9EA7)
    } else {
        Color(0xFF63636B)
    }

    val animatedIconColor by animateColorAsState(
        targetValue = if (isSelected) activeIconTint else inactiveIconTint,
        animationSpec = if (animationsEnabled) tween(durationMillis = 200) else snap(),
        label = "tabIconTint"
    )

    // Dynamic morphing pill: expands into a weighted pebble capsule when selected
    val pillWidth by animateDpAsState(
        targetValue = if (isSelected) 48.dp else 42.dp,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.55f, stiffness = 320f) else snap(),
        label = "pillWidth"
    )
    val pillHeight by animateDpAsState(
        targetValue = if (isSelected) 40.dp else 42.dp,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.55f, stiffness = 320f) else snap(),
        label = "pillHeight"
    )

    // Dynamic weighted droplet shape: pools toward the downward tilt direction
    val pillShape = remember(isSelected, dockTiltAngle, animationsEnabled) {
        if (!isSelected || !animationsEnabled) {
            RoundedCornerShape(20.dp)
        } else if (dockTiltAngle < -0.5f) {
            // Weighted left: droplet pools into lower-left corner
            RoundedCornerShape(topStart = 16.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 26.dp)
        } else if (dockTiltAngle > 0.5f) {
            // Weighted right: droplet pools into lower-right corner
            RoundedCornerShape(topStart = 22.dp, topEnd = 16.dp, bottomEnd = 26.dp, bottomStart = 22.dp)
        } else {
            RoundedCornerShape(20.dp)
        }
    }

    // Counter-gravity pendulum angle: icon stays upright against the tilted bar
    val iconCounterTilt = if (animationsEnabled && isSelected) (-dockTiltAngle * 0.70f) else 0f

    Box(
        modifier = Modifier
            .size(width = pillWidth, height = pillHeight)
            .graphicsLayer {
                // Physical weight squish and downward impact dip
                scaleX = if (animationsEnabled && isSelected) (1f + (1f - squishAnim.value) * 1.35f) else 1f
                scaleY = if (animationsEnabled && isSelected) squishAnim.value else 1f
                translationY = if (animationsEnabled && isSelected) ((1f - squishAnim.value) * 6.dp.toPx()) else 0f
            }
            .clip(pillShape)
            .background(animatedPillColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onRouteSelected(item.route) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = item.selectedIcon,
            contentDescription = item.title,
            tint = animatedIconColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    // Suspended plumb-bob counter-rotation
                    rotationZ = iconCounterTilt
                }
        )
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    initialAction: String?,
    clearInitialAction: () -> Unit,
    incomingSharedContent: SharedIncomingContent? = null,
    clearSharedContent: () -> Unit = {}
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        mainViewModel.loadInitialData()
    }

    val selectedRoute by mainViewModel.selectedEntityType.collectAsStateWithLifecycle()
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val hasPromptedName by mainViewModel.hasPromptedName.collectAsStateWithLifecycle()
    val isTabFullscreenOpen by mainViewModel.isTabFullscreenOpen.collectAsStateWithLifecycle()
    val projectAmbientColorArgb by mainViewModel.projectAmbientColorArgb.collectAsStateWithLifecycle()
    val uiAnimationsEnabled by mainViewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()
    var showNameDialog by remember { mutableStateOf(false) }

    LaunchedEffect(hasPromptedName) {
        if (!hasPromptedName) {
            showNameDialog = true
        }
    }

    var taskToEdit by remember { mutableStateOf<TaskWithRelatedNames?>(null) }
    var presetProjectIdForNewTask by remember { mutableStateOf<String?>(null) }
    var presetDateForNewTask by remember { mutableStateOf<String?>(null) }
    var presetStartTimeForNewTask by remember { mutableStateOf<String?>(null) }
    var presetEndTimeForNewTask by remember { mutableStateOf<String?>(null) }
    var presetTaskNameForNewTask by remember { mutableStateOf<String?>(null) }
    var presetDescriptionForNewTask by remember { mutableStateOf<String?>(null) }
    var isAddTaskFromWidget by remember { mutableStateOf(false) }
    var showTaskBottomSheet by remember { mutableStateOf(false) }
    var initialAddNoteForNotesScreen by remember { mutableStateOf(false) }
    var initialAddNoteProjectId by remember { mutableStateOf<String?>(null) }
    var initialNoteToOpenInNotes by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var noteReturnRoute by remember { mutableStateOf<String?>(null) }
    var globalSearchRequest by remember { mutableStateOf<GlobalSearchRequest?>(null) }
    var globalSearchRequestId by remember { mutableLongStateOf(0L) }
    var initialAddProjectForProjectsScreen by remember { mutableStateOf(false) }
    var autoFocusQuickTask by remember { mutableStateOf(false) }
    var autoFocusQuickNote by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(initialAction) {
        when (initialAction) {
            TaskWidgetProvider.ACTION_ADD_TASK, "com.example.alivetasks.widget.ACTION_ADD_TASK" -> {
                mainViewModel.selectEntityType(MainViewModel.ENTITY_TODOS)
                autoFocusQuickTask = true
                clearInitialAction()
            }
            QuickActionWidgetProvider.ACTION_ADD_NOTE, "com.example.alivetasks.widget.ACTION_ADD_NOTE" -> {
                mainViewModel.selectEntityType(MainViewModel.ENTITY_NOTES)
                autoFocusQuickNote = true
                clearInitialAction()
            }
            QuickActionWidgetProvider.ACTION_START_FOCUS, "com.example.alivetasks.widget.ACTION_START_FOCUS" -> {
                mainViewModel.selectEntityType(MainViewModel.ENTITY_TODOS)
                clearInitialAction()
            }
        }
    }

    var isQuickInputActive by remember { mutableStateOf(false) }
    var quickAddSubmitAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(selectedRoute) {
        isQuickInputActive = false
        quickAddSubmitAction = null
    }

    val onTaskStatusChangeLambda = { taskId: String, isDone: Boolean ->
        mainViewModel.updateTaskStatus(taskId, isDone)
    }

    val onEditTaskLambda = { task: TaskWithRelatedNames ->
        isAddTaskFromWidget = false
        taskToEdit = task
        presetProjectIdForNewTask = task.task.projectId
        presetDateForNewTask = task.task.dueStartDate
        presetStartTimeForNewTask = task.task.startTime
        presetEndTimeForNewTask = task.task.endTime
        presetTaskNameForNewTask = null
        presetDescriptionForNewTask = null
        showTaskBottomSheet = true
    }

    val onAddTaskLambda = {
        isAddTaskFromWidget = false
        taskToEdit = null
        presetProjectIdForNewTask = null
        presetDateForNewTask = null
        presetStartTimeForNewTask = null
        presetEndTimeForNewTask = null
        presetTaskNameForNewTask = null
        presetDescriptionForNewTask = null
        showTaskBottomSheet = true
    }

    val bottomNavRoutes = remember {
        listOf(
            MainViewModel.ENTITY_HOME,
            MainViewModel.ENTITY_TODOS,
            MainViewModel.ENTITY_PROJECTS,
            MainViewModel.ENTITY_NOTES
        )
    }

    val currentRouteIndex = remember(selectedRoute) {
        val idx = bottomNavRoutes.indexOf(selectedRoute)
        if (idx >= 0) idx else 0
    }

    val pagerState = rememberPagerState(
        initialPage = currentRouteIndex,
        pageCount = { bottomNavRoutes.size }
    )

    val selectMainTab: (String) -> Unit = { route ->
        val targetIndex = bottomNavRoutes.indexOf(route)
        if (targetIndex >= 0) pagerState.requestScrollToPage(targetIndex)
        mainViewModel.selectEntityType(route)
    }
    val openGlobalSearch: (String) -> Unit = { originRoute ->
        globalSearchRequestId += 1
        globalSearchRequest = GlobalSearchRequest(
            id = globalSearchRequestId,
            originRoute = originRoute,
            preferredRoute = if (originRoute == MainViewModel.ENTITY_CALENDAR) MainViewModel.ENTITY_TODOS else originRoute
        )
        mainViewModel.setGlobalSearchQuery("")
        mainViewModel.selectEntityType(MainViewModel.ENTITY_NOTES)
    }
    val closeGlobalSearch: () -> Unit = {
        val originRoute = globalSearchRequest?.originRoute ?: MainViewModel.ENTITY_HOME
        globalSearchRequest = null
        mainViewModel.setGlobalSearchQuery("")
        mainViewModel.selectEntityType(originRoute)
    }
    fun openNoteInNotesTab(note: NoteWithRelatedNames, returnRoute: String) {
        noteReturnRoute = returnRoute
        initialNoteToOpenInNotes = note
        selectMainTab(MainViewModel.ENTITY_NOTES)
    }
    val openNoteFromHome: (NoteWithRelatedNames) -> Unit = { note ->
        openNoteInNotesTab(note, MainViewModel.ENTITY_HOME)
    }
    val openNoteFromProjects: (NoteWithRelatedNames) -> Unit = { note ->
        openNoteInNotesTab(note, MainViewModel.ENTITY_PROJECTS)
    }

    // A tab selection is a destination change, not a swipe through every intervening tab.
    // Keep gestures on HorizontalPager animated, but jump directly for route changes.
    LaunchedEffect(selectedRoute) {
        val targetIdx = bottomNavRoutes.indexOf(selectedRoute)
        if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
            pagerState.requestScrollToPage(targetIdx)
        }
    }

    // Only user swipes should drive tab selection from the pager. Programmatic jumps
    // (opening a linked note and returning to its source tab) already update the route;
    // reflecting a stale settled page back into the ViewModel can send Back to Tasks.
    LaunchedEffect(pagerState) {
        var userSwipeInProgress = false
        snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .collect { (isScrolling, settledPage) ->
                if (isScrolling) {
                    userSwipeInProgress = true
                } else if (userSwipeInProgress) {
                    userSwipeInProgress = false
                    bottomNavRoutes.getOrNull(settledPage)?.let(mainViewModel::selectEntityType)
                }
            }
    }

    val onSwipeNext = {
        val currentIdx = bottomNavRoutes.indexOf(selectedRoute)
        if (currentIdx in 0 until bottomNavRoutes.lastIndex) {
            val nextRoute = bottomNavRoutes[currentIdx + 1]
            selectMainTab(nextRoute)
        }
    }

    val onSwipePrev = {
        val currentIdx = bottomNavRoutes.indexOf(selectedRoute)
        if (currentIdx > 0) {
            val prevRoute = bottomNavRoutes[currentIdx - 1]
            selectMainTab(prevRoute)
        }
    }

    if (selectedRoute == MainViewModel.ENTITY_CALENDAR || selectedRoute == MainViewModel.ENTITY_SETTINGS) {
        BackHandler {
            mainViewModel.selectEntityType(MainViewModel.ENTITY_HOME)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(NotesTokens.Background)
                projectAmbientColorArgb?.let { argb ->
                    val accent = Color(argb)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = .20f), accent.copy(alpha = .07f), Color.Transparent),
                            center = Offset(size.width * .28f, -size.height * .04f),
                            radius = size.width * 1.2f
                        )
                    )
                }
            },
        containerColor = Color.Transparent,
        content = { paddingValues ->
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
            ) {
                when (selectedRoute) {
                    MainViewModel.ENTITY_CALENDAR -> CalendarScreen(
                        mainViewModel = mainViewModel,
                        onAddNewTaskForDate = { date, hourStr ->
                            taskToEdit = null
                            presetDateForNewTask = date.toString()
                            presetProjectIdForNewTask = null
                            presetStartTimeForNewTask = hourStr
                            presetEndTimeForNewTask = hourStr?.let {
                                val h = it.split(":")[0].toIntOrNull() ?: 9
                                "%02d:00".format((h + 1).coerceAtMost(23))
                            }
                            showTaskBottomSheet = true
                        },
                        onEditTask = onEditTaskLambda,
                        onOpenGlobalSearch = { openGlobalSearch(MainViewModel.ENTITY_CALENDAR) }
                    )
                    MainViewModel.ENTITY_SETTINGS -> SettingsScreen(mainViewModel, onOpenSearch = { openGlobalSearch(MainViewModel.ENTITY_SETTINGS) })
                    MainViewModel.ENTITY_TRASH -> TrashScreen(
                        mainViewModel = mainViewModel,
                        onBack = { mainViewModel.selectEntityType(MainViewModel.ENTITY_SETTINGS) }
                    )
                    else -> {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !isTabFullscreenOpen,
                            // Compose only the visible page and the active swipe destination.
                            // Precomposing both adjacent pages was loading Notes before entry.
                            beyondViewportPageCount = 0,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                                0 -> DayThreadScreen(
                                    mainViewModel = mainViewModel,
                                    editors = ThreadEditors(
                                        onNavigateToTab = selectMainTab,
                                        onOpenSearch = { openGlobalSearch(MainViewModel.ENTITY_HOME) },
                                        onOpenNote = openNoteFromHome,
                                        onAddNewTask = onAddTaskLambda,
                                        onAddNewTaskForProject = { projectId ->
                                            taskToEdit = null
                                            presetProjectIdForNewTask = projectId
                                            presetDateForNewTask = null
                                            showTaskBottomSheet = true
                                        },
                                        onAddDatedTask = { date, startTime ->
                                            taskToEdit = null
                                            presetProjectIdForNewTask = null
                                            presetDateForNewTask = date.toString()
                                            presetStartTimeForNewTask = startTime
                                            presetEndTimeForNewTask = startTime?.let {
                                                val hour = it.substringBefore(":").toIntOrNull() ?: 9
                                                "%02d:00".format((hour + 1).coerceAtMost(23))
                                            }
                                            showTaskBottomSheet = true
                                        },
                                        onNewProject = { selectMainTab(MainViewModel.ENTITY_PROJECTS) },
                                        onNewNote = { projectId ->
                                            initialAddNoteProjectId = projectId
                                            initialAddNoteForNotesScreen = true
                                            selectMainTab(MainViewModel.ENTITY_NOTES)
                                        },
                                        onEditTask = onEditTaskLambda
                                    )
                                )
                                1 -> TasksScreen(
                                    mainViewModel = mainViewModel,
                                    projects = projects,
                                    onTaskStatusChange = onTaskStatusChangeLambda,
                                    onEditTask = onEditTaskLambda,
                                    onAddTaskClicked = onAddTaskLambda,
                                    onOpenSearch = { openGlobalSearch(MainViewModel.ENTITY_TODOS) },
                                    onAddNewTaskForDate = { date, hourStr ->
                                        taskToEdit = null
                                        presetDateForNewTask = date.toString()
                                        presetProjectIdForNewTask = null
                                        presetStartTimeForNewTask = hourStr
                                        presetEndTimeForNewTask = hourStr?.let {
                                            val h = it.split(":")[0].toIntOrNull() ?: 9
                                            "%02d:00".format((h + 1).coerceAtMost(23))
                                        }
                                        showTaskBottomSheet = true
                                    },
                                    autoFocusQuickAdd = autoFocusQuickTask,
                                    onAutoFocusHandled = { autoFocusQuickTask = false }
                                )
                                2 -> {
                                    val projectNotes by mainViewModel.notes.collectAsStateWithLifecycle()
                                    ProjectsScreen(
                                        mainViewModel = mainViewModel,
                                        projectsWithStats = projectsWithStats,
                                        allTasks = allTasks,
                                        allNotes = projectNotes,
                                        onTaskStatusChange = onTaskStatusChangeLambda,
                                        onEditTask = onEditTaskLambda,
                                        onOpenNote = openNoteFromProjects,
                                        onAddNewTaskForProject = { projId ->
                                            taskToEdit = null
                                            presetProjectIdForNewTask = projId
                                            presetDateForNewTask = null
                                            showTaskBottomSheet = true
                                        },
                                        onAddNewNoteForProject = { projId ->
                                            initialAddNoteProjectId = projId
                                            initialAddNoteForNotesScreen = true
                                            selectMainTab(MainViewModel.ENTITY_NOTES)
                                        },
                                        onOpenGlobalSearch = { openGlobalSearch(MainViewModel.ENTITY_PROJECTS) },
                                        initialAddProject = initialAddProjectForProjectsScreen,
                                        onAddProjectHandled = { initialAddProjectForProjectsScreen = false }
                                    )
                                }
                                3 -> NotesScreen(
                                    mainViewModel = mainViewModel,
                                    projects = projects,
                                    allTasks = allTasks,
                                    initialAddNote = initialAddNoteForNotesScreen,
                                    initialProjectId = initialAddNoteProjectId,
                                    onClearInitialAddNote = {
                                        initialAddNoteForNotesScreen = false
                                        initialAddNoteProjectId = null
                                    },
                                    autoFocusQuickAdd = autoFocusQuickNote,
                                    onAutoFocusHandled = { autoFocusQuickNote = false },
                                    onQuickAddStateChanged = { hasText, submitAction ->
                                        isQuickInputActive = hasText
                                        quickAddSubmitAction = submitAction
                                    },
                                    initialNoteToOpen = initialNoteToOpenInNotes,
                                    externalSearchRequest = globalSearchRequest,
                                    onExternalSearchBack = closeGlobalSearch,
                                    onExternalNoteBack = {
                                        val returnRoute = noteReturnRoute
                                        noteReturnRoute = null
                                        initialNoteToOpenInNotes = null
                                        if (returnRoute != null) selectMainTab(returnRoute)
                                    }
                                )
                            }
                        }
                    }
                }

                // Modern Floating Dock Overlay (Pure compact pill floating above content)
                // Automatically hides when a full-screen note, project, or trash view is open.
                AnimatedVisibility(
                    visible = !isTabFullscreenOpen && selectedRoute != MainViewModel.ENTITY_TRASH && selectedRoute != MainViewModel.ENTITY_HOME,
                    enter = if (uiAnimationsEnabled) {
                        slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = 300f)
                        ) + fadeIn(animationSpec = tween(180))
                    } else EnterTransition.None,
                    exit = if (uiAnimationsEnabled) {
                        slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(durationMillis = 180)
                        ) + fadeOut(animationSpec = tween(150))
                    } else ExitTransition.None,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                ) {
                    AppBottomBar(
                        selectedRoute = selectedRoute,
                        onRouteSelected = selectMainTab,
                        onSwipeNext = onSwipeNext,
                        onSwipePrev = onSwipePrev,
                        isQuickInputActive = isQuickInputActive,
                        animationsEnabled = uiAnimationsEnabled,
                        onAddClick = {
                            if (isQuickInputActive && quickAddSubmitAction != null) {
                                quickAddSubmitAction?.invoke()
                            } else {
                                when (selectedRoute) {
                                    MainViewModel.ENTITY_NOTES -> {
                                        initialAddNoteForNotesScreen = true
                                    }
                                    MainViewModel.ENTITY_PROJECTS -> {
                                        initialAddProjectForProjectsScreen = true
                                    }
                                    else -> {
                                        onAddTaskLambda()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    )

    if (showTaskBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTaskBottomSheet = false },
            sheetState = sheetState,
            modifier = Modifier.statusBarsPadding(),
            shape = RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius),
            containerColor = NotesTokens.Surface,
            contentColor = NotesTokens.TextPrimary,
            scrimColor = NotesTokens.Scrim,
            dragHandle = {
                Box(
                    Modifier.padding(top = NotesTokens.Space8, bottom = NotesTokens.Space8)
                        .size(width = NotesTokens.Space36, height = NotesTokens.Space4)
                        .clip(RoundedCornerShape(NotesTokens.Space4))
                        .background(NotesTokens.TextFaint)
                )
            }
        ) {
            TaskSheetContent(
                taskToEdit = taskToEdit,
                onDismissRequest = {
                    showTaskBottomSheet = false
                    presetTaskNameForNewTask = null
                    presetDescriptionForNewTask = null
                },
                onSave = { originalTask, name, description, startDate, endDate, projectId, priority, subtasksJson, reminderTimeMillis, reminderMode, startTime, endTime, recurrenceRule ->
                    val finalProjectId = projectId ?: presetProjectIdForNewTask
                    val finalStartDate = startDate
                    if (originalTask == null) {
                        mainViewModel.createTask(
                            name = name,
                            description = description,
                            startDate = finalStartDate,
                            endDate = endDate,
                            projectId = finalProjectId,
                            priority = priority,
                            subtasksJson = subtasksJson,
                            reminderTimeMillis = reminderTimeMillis,
                            reminderMode = reminderMode,
                            startTime = startTime,
                            endTime = endTime,
                            recurrenceRule = recurrenceRule
                        )
                    } else {
                        mainViewModel.updateTask(
                            taskToUpdate = originalTask,
                            newName = name,
                            newDescription = description,
                            newStartDate = finalStartDate,
                            newEndDate = endDate,
                            newProjectId = finalProjectId,
                            newPriority = priority,
                            newSubtasksJson = subtasksJson,
                            reminderTimeMillis = reminderTimeMillis,
                            reminderMode = reminderMode,
                            startTime = startTime,
                            endTime = endTime,
                            newRecurrenceRule = recurrenceRule
                        )
                    }
                    showTaskBottomSheet = false
                    presetTaskNameForNewTask = null
                    presetDescriptionForNewTask = null
                },
                onDelete = { taskId ->
                    mainViewModel.deleteTask(taskId)
                    showTaskBottomSheet = false
                    presetTaskNameForNewTask = null
                    presetDescriptionForNewTask = null
                },
                projects = projects,
                isAddTaskFromWidget = isAddTaskFromWidget,
                presetDateString = presetDateForNewTask,
                presetProjectId = presetProjectIdForNewTask,
                presetStartTime = presetStartTimeForNewTask,
                presetEndTime = presetEndTimeForNewTask,
                presetTaskName = presetTaskNameForNewTask,
                presetDescription = presetDescriptionForNewTask
            )
        }
    }

    if (incomingSharedContent != null) {
        IncomingShareDialog(
            content = incomingSharedContent,
            onDismiss = clearSharedContent,
            onCreateTask = { title, text ->
                val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val taskName = when {
                    !title.isNullOrBlank() -> title
                    lines.isNotEmpty() -> lines[0].take(60)
                    else -> "Shared task"
                }
                val taskDesc = if (!title.isNullOrBlank() || text.length > 60 || lines.size > 1) text else null

                taskToEdit = null
                presetProjectIdForNewTask = null
                presetDateForNewTask = null
                presetStartTimeForNewTask = null
                presetEndTimeForNewTask = null
                presetTaskNameForNewTask = taskName
                presetDescriptionForNewTask = taskDesc
                showTaskBottomSheet = true
                clearSharedContent()
            },
            onCreateNote = { title, text ->
                val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val noteTitle = when {
                    !title.isNullOrBlank() -> title
                    lines.isNotEmpty() && lines[0].length <= 50 -> lines[0]
                    text.startsWith("http://") || text.startsWith("https://") -> "Web Link"
                    else -> "Shared Note"
                }
                mainViewModel.createNote(
                    title = noteTitle,
                    content = text
                )
                mainViewModel.selectEntityType(MainViewModel.ENTITY_NOTES)
                clearSharedContent()
                Toast.makeText(context, "Note created from share", Toast.LENGTH_SHORT).show()
            }
        )
    }

    val activeFocusTask by mainViewModel.activeFocusTask.collectAsStateWithLifecycle()
    if (activeFocusTask != null) {
        FocusModeDialog(
            taskWithProject = activeFocusTask!!,
            onDismiss = { mainViewModel.setActiveFocusTask(null) },
            onCompleteTask = { taskId -> mainViewModel.updateTaskStatus(taskId, true) },
            onToggleSubtask = { taskId, subtaskId -> mainViewModel.toggleSubtaskCompletion(taskId, subtaskId) }
        )
    }

    if (showNameDialog) {
        var inputName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                mainViewModel.setHasPromptedName(true)
                showNameDialog = false
            },
            title = {
                Text(
                    text = "Welcome to AliveTasks!",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "What should we call you? (Optional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        placeholder = { Text("Your name (e.g. Arjun)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputName.isNotBlank()) {
                            mainViewModel.updateUserName(inputName)
                        }
                        mainViewModel.setHasPromptedName(true)
                        showNameDialog = false
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Get Started")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mainViewModel.setHasPromptedName(true)
                        showNameDialog = false
                    }
                ) {
                    Text("Skip")
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

}
