package com.example.alivetasks

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ChecklistRtl
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.isSelected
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
fun AppBottomNavigationBar(
    selectedEntityType: String,
    onEntityTypeSelected: (String) -> Unit
) {
    val items = listOf(
        BottomNavigationItem("Home", Icons.Filled.Home, Icons.Outlined.Home, NotionRepository.ENTITY_HOME),
        BottomNavigationItem("Tasks", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircleOutline, NotionRepository.ENTITY_TASKS),
        BottomNavigationItem("Plans", Icons.Filled.Checklist, Icons.Outlined.ChecklistRtl, NotionRepository.ENTITY_PLANS),
        BottomNavigationItem("Goals", Icons.Filled.Star, Icons.Outlined.StarRate, NotionRepository.ENTITY_GOALS),
        BottomNavigationItem("Settings", Icons.Default.AccountCircle, Icons.Outlined.AccountCircle, "settings_screen")
    )
    Column {
        HorizontalDivider(
            thickness = 0.2.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(70.dp)
                .background(MaterialTheme.colorScheme.surface),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onEntityTypeSelected(item.screenRoute) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selectedEntityType == item.screenRoute)
                            item.selectedIcon
                        else item.unselectedIcon,
                        contentDescription = null,
                        tint = if (selectedEntityType == item.screenRoute)
                            Color.White
                        else Color.Gray,
                        modifier = Modifier
                            .size(30.dp)
                            .offset(y = (-11).dp)
                    )
                }
            }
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

    val bottomNavScreenItems = listOf(
        BottomNavigationItem("Home", Icons.Filled.Home, Icons.Outlined.Home, NotionRepository.ENTITY_HOME),
        BottomNavigationItem("Tasks", Icons.Filled.CheckBox, Icons.Outlined.CheckBoxOutlineBlank, NotionRepository.ENTITY_TASKS),
        BottomNavigationItem("Plans", Icons.Filled.Checklist, Icons.Outlined.ChecklistRtl, NotionRepository.ENTITY_PLANS),
        BottomNavigationItem("Goals", Icons.Filled.Star, Icons.Outlined.StarBorder, NotionRepository.ENTITY_GOALS),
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
                                    modifier = Modifier.size(24.dp),
                                    imageVector = icon,
                                    contentDescription = topAppBarActionDescription
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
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
                        onEditTask = onEditTaskLambda,
                        onAddTaskClicked = {
                            taskToEdit = null
                            showTaskDialog = true
                        }
                    )
                    "settings_screen" -> SettingsScreen(mainViewModel)
                    else -> HomeScreen( 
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
