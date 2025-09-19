package com.example.alivetasks

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme // Added import
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
// import androidx.compose.material3.surfaceColorAtElevation // No longer needed for this specific change here
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.Repository
import com.example.alivetasks.data.Task
import com.example.alivetasks.data.Plan // Added import
import com.example.alivetasks.data.Goal // Added import
import com.example.alivetasks.ui.GoalsScreen
import com.example.alivetasks.ui.HomeScreen
import com.example.alivetasks.ui.PlanSheetContent // Added import
import com.example.alivetasks.ui.GoalSheetContent // Added import
import com.example.alivetasks.ui.PlansScreen
import com.example.alivetasks.ui.SettingsScreen
import com.example.alivetasks.ui.TaskSheetContent
import com.example.alivetasks.ui.TasksScreen
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.ui.theme.Charcoal // Added import
import com.example.alivetasks.ui.theme.OffWhite // Added import
import com.example.alivetasks.widget.TaskWidgetProvider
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
    private var initialActionState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { false }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()

            AliveTasksTheme(
                themePreferenceString = themePreference
            ) {
                MainScreen(
                    mainViewModel = mainViewModel,
                    initialAction = initialActionState,
                    clearInitialAction = { initialActionState = null })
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
            if (it.action == TaskWidgetProvider.ACTION_ADD_TASK) {
                this.initialActionState = TaskWidgetProvider.ACTION_ADD_TASK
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
        BottomNavigationItem("Home", Icons.Filled.Home, Icons.Outlined.Home, Repository.ENTITY_HOME),
        BottomNavigationItem("Tasks", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircleOutline, Repository.ENTITY_TASKS),
        BottomNavigationItem("Plans", Icons.AutoMirrored.Filled.StickyNote2, Icons.AutoMirrored.Outlined.StickyNote2, Repository.ENTITY_PLANS),
        BottomNavigationItem("Goals", Icons.Filled.MyLocation, Icons.Outlined.TrackChanges, Repository.ENTITY_GOALS),
        BottomNavigationItem("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "settings_screen")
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
                        tint = if (selectedEntityType == item.screenRoute) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(30.dp)
                            .offset(y = (-11).dp)
                    )
                }
            }
        }
    }
}

object SheetType {
    const val TASK = "TASK"
    const val PLAN = "PLAN"
    const val GOAL = "GOAL"
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    initialAction: String?,
    clearInitialAction: () -> Unit
) {
    LaunchedEffect(Unit) {
        mainViewModel.loadInitialData()
    }

    val selectedEntityType by mainViewModel.selectedEntityType.collectAsStateWithLifecycle()
    val tasksDue = mainViewModel.tasksDue.collectAsStateWithLifecycle().value ?: emptyList()
    val todayTasks = mainViewModel.todayTasks.collectAsStateWithLifecycle().value ?: emptyList()
    val upcomingTasks = mainViewModel.upcomingTasks.collectAsStateWithLifecycle().value ?: emptyList()
    val tasksNoDueDate = mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle().value ?: emptyList()

    val groupedAndFilteredTasks by mainViewModel.groupedAndFilteredTasks.collectAsStateWithLifecycle()
    val goals = mainViewModel.goals.collectAsStateWithLifecycle().value ?: emptyList()
    val plans = mainViewModel.plans.collectAsStateWithLifecycle().value ?: emptyList()
    val allGoalsForPlanSheet = mainViewModel.goals.collectAsStateWithLifecycle().value ?: emptyList() // For PlanSheet's goal dropdown
    val habits by mainViewModel.habits.collectAsStateWithLifecycle()

    var taskToEdit by remember { mutableStateOf<Task?>(null) }
    var planToEdit by remember { mutableStateOf<Plan?>(null) }
    var goalToEdit by remember { mutableStateOf<Goal?>(null) }

    var activeSheetType by remember { mutableStateOf<String?>(null) }
    var isAddTaskFromWidget by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(initialAction) {
        if (initialAction == TaskWidgetProvider.ACTION_ADD_TASK) {
            mainViewModel.selectEntityType(Repository.ENTITY_HOME)
            taskToEdit = null
            planToEdit = null
            goalToEdit = null
            isAddTaskFromWidget = true
            activeSheetType = SheetType.TASK
            clearInitialAction()
        }
    }

    LaunchedEffect(activeSheetType, sheetState) {
        if (activeSheetType != null) {
            try {
                sheetState.show()
            } catch (e: Exception) {
                Log.e("MainScreen", "Error calling sheetState.show() for $activeSheetType", e)
            }
        } else {
            if (sheetState.isVisible) {
                 try {
                    sheetState.hide()
                 } catch (e: Exception) {
                    Log.e("MainScreen", "Error calling sheetState.hide()", e)
                 }
            }
        }
    }

    val dismissSheetCallback = {
        activeSheetType = null
    }

    val bottomNavScreenItems = listOf(
        BottomNavigationItem("Home", Icons.Filled.Home, Icons.Outlined.Home, Repository.ENTITY_HOME),
        BottomNavigationItem("Tasks", Icons.Filled.CheckBox, Icons.Outlined.CheckBoxOutlineBlank, Repository.ENTITY_TASKS),
        BottomNavigationItem("Plans", Icons.AutoMirrored.Filled.StickyNote2, Icons.AutoMirrored.Outlined.StickyNote2, Repository.ENTITY_PLANS),
        BottomNavigationItem("Goals", Icons.Filled.MyLocation, Icons.Outlined.TrackChanges, Repository.ENTITY_GOALS),
        BottomNavigationItem("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "settings_screen")
    )

    val currentScreenTitle = bottomNavScreenItems.find { it.screenRoute == selectedEntityType }?.title ?: "Alive Tasks"

    val onTaskStatusChangeLambda = { taskId: String, isDone: Boolean ->
        mainViewModel.updateTaskStatus(taskId, isDone)
    }

    val onEditTaskLambda = { task: Task ->
        isAddTaskFromWidget = false
        taskToEdit = task
        planToEdit = null
        goalToEdit = null
        activeSheetType = SheetType.TASK
    }

    val onAddTaskLambda = {
        isAddTaskFromWidget = false
        taskToEdit = null
        planToEdit = null
        goalToEdit = null
        activeSheetType = SheetType.TASK
    }

    val onEditPlanLambda = { plan: Plan ->
        planToEdit = plan
        taskToEdit = null
        goalToEdit = null
        activeSheetType = SheetType.PLAN
    }

    val onAddPlanLambda = {
        planToEdit = null
        taskToEdit = null
        goalToEdit = null
        activeSheetType = SheetType.PLAN
    }

    val onEditGoalLambda = { goal: Goal ->
        goalToEdit = goal
        taskToEdit = null
        planToEdit = null
        activeSheetType = SheetType.GOAL
    }

    val onAddGoalLambda = {
        goalToEdit = null
        taskToEdit = null
        planToEdit = null
        activeSheetType = SheetType.GOAL
    }


    Scaffold(
        topBar = {
            if (selectedEntityType == Repository.ENTITY_HOME || selectedEntityType == "settings_screen") { 
                 TopAppBar(
                    title = { Text(currentScreenTitle) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        bottomBar = {
            AppBottomNavigationBar(
                selectedEntityType = selectedEntityType,
                onEntityTypeSelected = {
                    mainViewModel.selectEntityType(it)
                }
            )
        },
        content = { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                when (selectedEntityType) {
                    Repository.ENTITY_HOME -> HomeScreen(
                        mainViewModel = mainViewModel,
                        habits = habits,
                        tasksDue = tasksDue,
                        todayTasks = todayTasks,
                        upcomingTasks = upcomingTasks,
                        tasksNoDueDate = tasksNoDueDate,
                        onTaskStatusChange = onTaskStatusChangeLambda,
                        onEditTask = onEditTaskLambda,
                        onShowTaskBottomSheetChange = { shouldShow -> if (shouldShow) onAddTaskLambda() },
                        onMarkHabitStatusChange = mainViewModel::updateHabitCompletionStatus
                        // Add onAddPlan, onEditPlan, onAddGoal, onEditGoal when FABs are added to HomeScreen
                    )
                    Repository.ENTITY_GOALS -> GoalsScreen(
                        mainViewModel = mainViewModel,
                        goals = goals,
                        onAddGoalClicked = onAddGoalLambda,
                        onEditGoalClicked = onEditGoalLambda
                    )
                    Repository.ENTITY_PLANS -> PlansScreen(
                        mainViewModel = mainViewModel,
                        plans = plans,
                        onAddPlanClicked = onAddPlanLambda,
                        onEditPlanClicked = onEditPlanLambda
                    )
                    Repository.ENTITY_TASKS -> TasksScreen(
                        mainViewModel = mainViewModel,
                        groupedTasks = groupedAndFilteredTasks,
                        plans = plans, // This is allPlansRaw from ViewModel, used for filter
                        onTaskStatusChange = onTaskStatusChangeLambda,
                        onEditTask = onEditTaskLambda,
                        onAddTaskClicked = onAddTaskLambda
                    )
                    "settings_screen" -> SettingsScreen(mainViewModel)
                    else -> HomeScreen( // Default to Home
                        mainViewModel = mainViewModel,
                        habits = habits,
                        tasksDue = tasksDue,
                        todayTasks = todayTasks,
                        upcomingTasks = upcomingTasks,
                        tasksNoDueDate = tasksNoDueDate,
                        onTaskStatusChange = onTaskStatusChangeLambda,
                        onEditTask = onEditTaskLambda,
                        onShowTaskBottomSheetChange = { shouldShow -> if (shouldShow) onAddTaskLambda() },
                        onMarkHabitStatusChange = mainViewModel::updateHabitCompletionStatus
                    )
                }
            }
        }
    )

    if (activeSheetType != null) {
        ModalBottomSheet(
            onDismissRequest = { dismissSheetCallback() },
            sheetState = sheetState,
            containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite, // Updated
            dragHandle = null
        ) {
            when (activeSheetType) {
                SheetType.TASK -> TaskSheetContent(
                    taskToEdit = taskToEdit,
                    onDismissRequest = { dismissSheetCallback() },
                    onSave = { originalTask, name, description, startDateString, endDateString, planId, priority ->
                        val startDateMillis = DateUtils.parseUTCStringToMillis(startDateString)
                        val endDateMillis = DateUtils.parseUTCStringToMillis(endDateString)
                        if (originalTask == null) {
                            mainViewModel.createTask(name, description, startDateMillis, endDateMillis, planId, priority)
                        } else {
                            mainViewModel.updateTask(originalTask, name, description, startDateMillis, endDateMillis, planId, priority)
                        }
                        activeSheetType = null
                    },
                    onDelete = { taskId ->
                        mainViewModel.deleteTask(taskId)
                        activeSheetType = null
                    },
                    plans = mainViewModel.allPlansRaw.collectAsStateWithLifecycle().value ?: emptyList(), // Use raw plans for dropdown
                    isAddTaskFromWidget = isAddTaskFromWidget
                )
                SheetType.PLAN -> PlanSheetContent(
                    planToEdit = planToEdit,
                    onDismissRequest = { dismissSheetCallback() },
                    onSave = { originalPlan, name, description, startDateString, endDateString, priority, goalId ->
                        val startDateMillis = DateUtils.parseUTCStringToMillis(startDateString)
                        val endDateMillis = DateUtils.parseUTCStringToMillis(endDateString)
                        if (originalPlan == null) {
                            mainViewModel.createPlan(name, description, startDateMillis, endDateMillis, priority, goalId)
                        } else {
                            mainViewModel.updatePlan(originalPlan, name, description, startDateMillis, endDateMillis, priority, goalId)
                        }
                        activeSheetType = null
                    },
                    onDelete = { planId ->
                        mainViewModel.deletePlan(planId)
                        activeSheetType = null
                    },
                    goals = allGoalsForPlanSheet
                )
                SheetType.GOAL -> GoalSheetContent(
                    goalToEdit = goalToEdit,
                    onDismissRequest = { dismissSheetCallback() },
                    onSave = { originalGoal, name, description, startDateString, endDateString, priority ->
                        val startDateMillis = DateUtils.parseUTCStringToMillis(startDateString)
                        val endDateMillis = DateUtils.parseUTCStringToMillis(endDateString)
                        if (originalGoal == null) {
                            mainViewModel.createGoal(name, description, startDateMillis, endDateMillis, priority)
                        } else {
                            mainViewModel.updateGoal(originalGoal, name, description, startDateMillis, endDateMillis, priority)
                        }
                        activeSheetType = null
                    },
                    onDelete = { goalId ->
                        mainViewModel.deleteGoal(goalId)
                        activeSheetType = null
                    }
                )
            }
        }
    }
}
