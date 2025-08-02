package com.example.alivetasks

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckBox // Added
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist // Added
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank // Added
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ChecklistRtl // Added
import androidx.compose.material.icons.outlined.Home // Added
import androidx.compose.material.icons.outlined.Settings // Added
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar // Added
import androidx.compose.material3.NavigationBarItem // Added
import androidx.compose.material3.NavigationBarItemDefaults // Added
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.surfaceColorAtElevation // Added
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.screens.GoalsScreen
import com.example.alivetasks.ui.screens.HomeScreen
import com.example.alivetasks.ui.screens.PlansScreen
import com.example.alivetasks.ui.screens.SettingsScreen
import com.example.alivetasks.ui.screens.TaskDialog
import com.example.alivetasks.ui.screens.TasksScreen
import com.example.alivetasks.ui.theme.AliveTasksTheme
import dagger.hilt.android.AndroidEntryPoint
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private const val UTC_TIMEZONE = "UTC"
    private val sdfOutput = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(UTC_TIMEZONE)
    }
    private val sdfDisplay = SimpleDateFormat("MMM dd, yyyy", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }

    fun getTodayMillis(): Long {
        return Calendar.getInstance().timeInMillis
    }

    fun formatMillisToUTCString(milliseconds: Long?): String? {
        return milliseconds?.let { sdfOutput.format(Date(it)) }
    }

    fun formatMillisToDisplayDate(milliseconds: Long?): String {
        return milliseconds?.let { sdfDisplay.format(Date(it)) } ?: "Not set"
    }

    fun parseUTCStringToMillis(dateString: String?): Long? {
        if (dateString == null) return null
        return try {
            sdfOutput.parse(dateString)?.time
        } catch (e: ParseException) {
            Log.e("DateUtils", "Error parsing date string: $dateString", e)
            null
        }
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { false }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()

            AliveTasksTheme(
                themePreferenceString = themePreference
            ) {
                MainScreen(mainViewModel = mainViewModel)
            }
        }
    }
}

data class BottomNavigationItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val screenRoute: String
)

@Composable
fun AppBottomNavigationBar(selectedEntityType: String, onEntityTypeSelected: (String) -> Unit) {
    val items = listOf(
        BottomNavigationItem(
            title = "Home",
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            screenRoute = NotionRepository.ENTITY_HOME
        ),
        BottomNavigationItem(
            title = "Tasks",
            selectedIcon = Icons.Filled.CheckCircle, // Or Icons.Filled.CheckCircle
            unselectedIcon = Icons.Outlined.CheckCircleOutline, // Or Icons.Outlined.CheckCircleOutline
            screenRoute = NotionRepository.ENTITY_TASKS
        ),
        BottomNavigationItem(
            title = "Plans",
            selectedIcon = Icons.Filled.Checklist, // Or Icons.AutoMirrored.Filled.List
            unselectedIcon = Icons.Outlined.ChecklistRtl, // Or Icons.AutoMirrored.Outlined.List
            screenRoute = NotionRepository.ENTITY_PLANS
        ),
        BottomNavigationItem(
            title = "Goals",
            selectedIcon = Icons.Filled.Star, // Changed to Star for differentiation
            unselectedIcon = Icons.Outlined.StarRate, // Changed to Outlined.StarRate
            screenRoute = NotionRepository.ENTITY_GOALS
        ),
        BottomNavigationItem(
            title = "Settings",
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            screenRoute = "settings_screen" // Adjusted for consistency
        )
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        items.forEach { item ->
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = if (selectedEntityType == item.screenRoute) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.title
                    )
                },
                label = { Text(item.title) },
                selected = selectedEntityType == item.screenRoute,
                onClick = { onEntityTypeSelected(item.screenRoute) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        }
    }
}


@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(mainViewModel: MainViewModel) {
    LaunchedEffect(Unit) {
        mainViewModel.loadInitialData()
    }

    val selectedEntityType by mainViewModel.selectedEntityType.collectAsStateWithLifecycle()
    val tasksDue = mainViewModel.tasksDue.collectAsStateWithLifecycle().value ?: emptyList()
    val todayTasks = mainViewModel.todayTasks.collectAsStateWithLifecycle().value ?: emptyList()
    val upcomingTasks = mainViewModel.upcomingTasks.collectAsStateWithLifecycle().value ?: emptyList()
    val tasks = mainViewModel.tasks.collectAsStateWithLifecycle().value ?: emptyList()
    val goals = mainViewModel.goals.collectAsStateWithLifecycle().value ?: emptyList()
    val plans = mainViewModel.plans.collectAsStateWithLifecycle().value ?: emptyList()
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()

    var showTaskDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<TaskWithRelatedNames?>(null) }

    // This list is used for determining the current screen title
    val bottomNavScreenItems = listOf(
        BottomNavigationItem("Home", Icons.Filled.Home, Icons.Outlined.Home, NotionRepository.ENTITY_HOME),
        BottomNavigationItem("Tasks", Icons.Filled.CheckBox, Icons.Outlined.CheckBoxOutlineBlank, NotionRepository.ENTITY_TASKS),
        BottomNavigationItem("Plans", Icons.Filled.Checklist, Icons.Outlined.ChecklistRtl, NotionRepository.ENTITY_PLANS),
        BottomNavigationItem("Goals", Icons.Filled.Star, Icons.Outlined.StarBorder, NotionRepository.ENTITY_GOALS), // Added Icons.Outlined.StarBorder
        BottomNavigationItem("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "settings_screen")
    )

    val currentScreenTitle = bottomNavScreenItems.find { it.screenRoute == selectedEntityType }?.title ?: "Alive Tasks"

    val topAppBarActionIcon = when(selectedEntityType) {
        NotionRepository.ENTITY_HOME -> Icons.Filled.Sync
        "settings_screen" -> null
        else -> Icons.Filled.Refresh
    }
    val topAppBarActionDescription = when(selectedEntityType) {
        NotionRepository.ENTITY_HOME -> "Full Sync"
        "settings_screen" -> null
        else -> "Refresh"
    }

    val topAppBarAction: () -> Unit = {
        when (selectedEntityType) {
            NotionRepository.ENTITY_HOME -> {
                Log.d("MainScreen", "Full Sync icon clicked from Home screen")
                mainViewModel.triggerFullSync()
            }
            NotionRepository.ENTITY_GOALS -> mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_GOALS)
            NotionRepository.ENTITY_PLANS -> mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS)
            NotionRepository.ENTITY_TASKS -> mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_TASKS)
        }
    }

    val onTaskStatusChangeLambda = { taskId: String, isDone: Boolean ->
        mainViewModel.updateTaskStatus(taskId, isDone)
    }

    val onEditTaskLambda = { task: TaskWithRelatedNames ->
        taskToEdit = task
        showTaskDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentScreenTitle) },
                actions = {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .size(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        topAppBarActionIcon?.let { icon ->
                            IconButton(onClick = { topAppBarAction() }) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = topAppBarActionDescription
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            AppBottomNavigationBar(
                selectedEntityType = selectedEntityType,
                onEntityTypeSelected = { route ->
                    mainViewModel.selectEntityType(route)
                }
            )
        },
        content = { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (selectedEntityType) {
                    NotionRepository.ENTITY_HOME -> HomeScreen(
                        mainViewModel = mainViewModel,
                        tasksDue = tasksDue,
                        todayTasks = todayTasks,
                        upcomingTasks = upcomingTasks,
                        onTaskStatusChange = onTaskStatusChangeLambda,
                        onEditTask = onEditTaskLambda,
                        onShowAddTaskDialogChange = {
                            taskToEdit = null
                            showTaskDialog = it
                        }
                    )
                    NotionRepository.ENTITY_GOALS -> GoalsScreen(mainViewModel, goals)
                    NotionRepository.ENTITY_PLANS -> PlansScreen(mainViewModel, plans)
                    NotionRepository.ENTITY_TASKS -> TasksScreen(
                        mainViewModel = mainViewModel,
                        tasks = tasks,
                        onTaskStatusChange = onTaskStatusChangeLambda,
                        onEditTask = onEditTaskLambda
                    )
                    "settings_screen" -> SettingsScreen(mainViewModel)
                    else -> HomeScreen( // Default screen
                        mainViewModel = mainViewModel,
                        tasksDue = tasksDue,
                        todayTasks = todayTasks,
                        upcomingTasks = upcomingTasks,
                        onTaskStatusChange = onTaskStatusChangeLambda,
                        onEditTask = onEditTaskLambda,
                        onShowAddTaskDialogChange = {
                            taskToEdit = null
                            showTaskDialog = it
                        }
                    )
                }
            }
        }
    )

    if (showTaskDialog) {
        TaskDialog(
            taskToEdit = taskToEdit,
            onDismissRequest = { showTaskDialog = false },
            onSave = { originalTask, name, description, startDate, endDate, planId, priority ->
                if (originalTask == null) {
                    mainViewModel.createTask(name, description, startDate, endDate, planId, priority)
                } else {
                    taskToEdit?.let {
                        mainViewModel.updateTask(originalTask, name, description, startDate, endDate, planId, priority)
                    }
                }
                showTaskDialog = false
            },
            plans = plans
        )
    }
}
// Removed NavigationDrawerItemData data class
