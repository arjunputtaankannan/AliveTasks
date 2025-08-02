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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
// import androidx.compose.material.icons.filled.CalendarToday // Removed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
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
        timeZone = TimeZone.getDefault() // Display in local timezone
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

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(mainViewModel: MainViewModel) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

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

    val navigationItems = listOf(
        NavigationDrawerItemData("Home", Icons.Filled.Home, NotionRepository.ENTITY_HOME),
        NavigationDrawerItemData("Goals", Icons.Filled.Star, NotionRepository.ENTITY_GOALS),
        NavigationDrawerItemData("Plans", Icons.AutoMirrored.Filled.List, NotionRepository.ENTITY_PLANS),
        NavigationDrawerItemData("Tasks", Icons.Filled.CheckCircle, NotionRepository.ENTITY_TASKS),
        NavigationDrawerItemData("Settings", Icons.Filled.Settings, "settings_screen")
    )

    val currentScreenTitle = navigationItems.find { it.entityType == selectedEntityType }?.title ?: "Alive Tasks"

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxWidth(0.70f),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerTonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 10.dp, end = 10.dp, top = 24.dp, bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 16.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "User Avatar",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Arjun P K",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "arjun.pk@email.com",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 8.dp)
                    ) {
                        items(navigationItems, key = { it.entityType }) { item ->
                            NavigationDrawerItem(
                                icon = { Icon(item.icon, contentDescription = item.title) },
                                label = { Text(item.title, style = MaterialTheme.typography.labelLarge) },
                                selected = item.entityType == selectedEntityType,
                                onClick = {
                                    coroutineScope.launch { drawerState.close() }
                                    mainViewModel.selectEntityType(item.entityType)
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unselectedContainerColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            Log.d("Drawer", "Sign out clicked")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 5.dp,top = 16.dp, bottom = 8.dp, end = 5.dp)
                    ) {
                        Text("Sign out")
                    }
                }
            }
        },
        content = {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(currentScreenTitle) },
                        navigationIcon = {
                            IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = "Menu")
                            }
                        },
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
                content = { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        when (selectedEntityType) {
                            NotionRepository.ENTITY_HOME -> HomeScreenContent(
                                mainViewModel = mainViewModel,
                                tasksDue = tasksDue,
                                todayTasks = todayTasks,
                                upcomingTasks = upcomingTasks,
                                onTaskStatusChange = onTaskStatusChangeLambda,
                                onEditTask = onEditTaskLambda,
                                onShowAddTaskDialogChange = {
                                    taskToEdit = null // Ensure it's for adding
                                    showTaskDialog = it
                                }
                            )
                            NotionRepository.ENTITY_GOALS -> GoalsScreenContent(mainViewModel, goals)
                            NotionRepository.ENTITY_PLANS -> PlansScreenContent(mainViewModel, plans)
                            NotionRepository.ENTITY_TASKS -> TasksScreenContent(
                                mainViewModel = mainViewModel,
                                tasks = tasks,
                                onTaskStatusChange = onTaskStatusChangeLambda,
                                onEditTask = onEditTaskLambda
                            )
                            "settings_screen" -> SettingsScreen(mainViewModel)
                            else -> HomeScreenContent(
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
        }
    )

    if (showTaskDialog) {
        TaskDialog(
            taskToEdit = taskToEdit,
            onDismissRequest = { showTaskDialog = false },
            onSave = { originalTask, name, description, startDate, endDate, planId, priority ->
                if (originalTask == null) { // Creating new task
                    mainViewModel.createTask(name, description, startDate, endDate, planId, priority)
                } else { // Editing existing task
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

data class NavigationDrawerItemData(
    val title: String,
    val icon: ImageVector,
    val entityType: String
)

@Composable
fun HomeScreenContent(
    mainViewModel: MainViewModel,
    tasksDue: List<TaskWithRelatedNames>,
    todayTasks: List<TaskWithRelatedNames>,
    upcomingTasks: List<TaskWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onShowAddTaskDialogChange: (Boolean) -> Unit
) {
    var dueExpanded by remember { mutableStateOf(true) }
    var todayExpanded by remember { mutableStateOf(true) }
    var upcomingExpanded by remember { mutableStateOf(true) }

    var showInlineTodayTaskEntry by remember { mutableStateOf(false) }
    var newTodayTaskName by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(showInlineTodayTaskEntry) {
        if (showInlineTodayTaskEntry) {
            focusRequester.requestFocus()
        }
    }

    val saveTodayTaskAction = {
        if (newTodayTaskName.isNotBlank()) {
            val todayDateString = DateUtils.formatMillisToUTCString(DateUtils.getTodayMillis())
            mainViewModel.createTask(
                name = newTodayTaskName.trim(),
                description = null,
                startDate = todayDateString,
                endDate = null,
                planId = null,
                priority = null
            )
            newTodayTaskName = ""
            showInlineTodayTaskEntry = false
            keyboardController?.hide()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) { // FAB needs a Box parent
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            if (tasksDue.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(99.dp)
                            )
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { dueExpanded = !dueExpanded }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Due Tasks",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Due",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (dueExpanded) {
                    items(tasksDue, key = { "due-${it.task.id}" }) { taskWithNames ->
                        TaskItem(taskWithNames, onTaskStatusChange = onTaskStatusChange, onEditClick = onEditTask)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(99.dp)
                        )
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { todayExpanded = !todayExpanded }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircleOutline,
                        contentDescription = "Today's Tasks",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Today's tasks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (todayExpanded) {
                if (todayTasks.isEmpty()) {
                    item {
                        Text(
                            "No tasks scheduled for today!",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                } else {
                    items(todayTasks, key = { "today-${it.task.id}" }) { taskWithNames ->
                        TaskItem(taskWithNames, onTaskStatusChange = onTaskStatusChange, onEditClick = onEditTask)
                    }
                }
                // Inline Add Task UI for Today's Tasks
                item {
                    if (!showInlineTodayTaskEntry) {
                        TextButton(
                            onClick = { showInlineTodayTaskEntry = true },
                            modifier = Modifier
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.AddCircleOutline,
                                    contentDescription = "Add task for today",
                                    modifier = Modifier.size(32.dp).padding(end = 8.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Add New")
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = "New task",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                            )
                            OutlinedTextField(
                                value = newTodayTaskName,
                                onValueChange = { newTodayTaskName = it },
                                placeholder = { Text("Enter task name...") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { saveTodayTaskAction() }),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    cursorColor = MaterialTheme.colorScheme.primary,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            IconButton(onClick = saveTodayTaskAction) {
                                Icon(Icons.Filled.Check, contentDescription = "Save Task")
                            }
                            IconButton(onClick = {
                                newTodayTaskName = ""
                                showInlineTodayTaskEntry = false
                                keyboardController?.hide()
                            }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Cancel")
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(99.dp)
                        )
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { upcomingExpanded = !upcomingExpanded }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = "Upcoming Tasks",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Upcoming",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (upcomingExpanded) {
                if (upcomingTasks.isEmpty()) {
                    item {
                        Text(
                            "No upcoming tasks.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                } else {
                    items(upcomingTasks, key = { "upcoming-${it.task.id}" }) { taskWithNames ->
                        TaskItem(taskWithNames, onTaskStatusChange = onTaskStatusChange, onEditClick = onEditTask)
                    }
                }
            }
            // Spacer to prevent FAB from overlapping last item
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
        FloatingActionButton(
            onClick = { onShowAddTaskDialogChange(true) }, // This will set taskToEdit = null via MainScreen
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Icon(Icons.Filled.Add, "Add new task")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDialog(
    taskToEdit: TaskWithRelatedNames?,
    onDismissRequest: () -> Unit,
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    plans: List<PlanWithGoalName>
) {
    var taskName by remember { mutableStateOf(taskToEdit?.task?.taskName ?: "") }
    var taskDescription by remember { mutableStateOf(taskToEdit?.task?.taskDescription ?: "") }
    var taskNameError by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var selectedStartDateMillis by remember { mutableStateOf(DateUtils.parseUTCStringToMillis(taskToEdit?.task?.dueStartDate)) }

    var showEndDatePicker by remember { mutableStateOf(false) }
    var selectedEndDateMillis by remember { mutableStateOf(DateUtils.parseUTCStringToMillis(taskToEdit?.task?.dueEndDate)) }

    var isPlanDropdownExpanded by remember { mutableStateOf(false) }
    var selectedPlan by remember {
        mutableStateOf(
            if (taskToEdit?.task?.planId != null) {
                plans.find { it.plan.id == taskToEdit.task.planId }
            } else {
                null
            }
        )
    }

    val priorityOptions = listOf("Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate","None")
    var selectedPriority by remember { mutableStateOf(taskToEdit?.task?.priority ?: "None") }
    var isPriorityDropdownExpanded by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val dialogTitle = if (taskToEdit == null) "Add Task" else "Edit Task"

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(0.dp),
            shape = RoundedCornerShape(25.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(dialogTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = taskName,
                        onValueChange = {
                            taskName = it
                            taskNameError = null
                        },
                        label = { Text("Task Name") },
                        singleLine = true,
                        isError = taskNameError != null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            errorBorderColor = MaterialTheme.colorScheme.error,
                            errorLabelColor = MaterialTheme.colorScheme.error,
                            errorCursorColor = MaterialTheme.colorScheme.error
                        )
                    )

                    if (taskNameError != null) {
                        Text(
                            taskNameError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = taskDescription,
                        onValueChange = { taskDescription = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp), // Allow multiple lines
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showStartDatePicker = true },
                                shape = RoundedCornerShape(8.dp),
                                tonalElevation = 1.dp,
                                color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatMillisToDisplayDate(selectedStartDateMillis),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selectedStartDateMillis != null) {
                                        IconButton(
                                            onClick = { selectedStartDateMillis = null },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear Start Date", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("End Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showEndDatePicker = true },
                                shape = RoundedCornerShape(8.dp),
                                tonalElevation = 1.dp,
                                color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatMillisToDisplayDate(selectedEndDateMillis),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selectedEndDateMillis != null) {
                                        IconButton(
                                            onClick = { selectedEndDateMillis = null },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear End Date", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showStartDatePicker) {
                        val datePickerState = rememberDatePickerState(
                            initialSelectedDateMillis = selectedStartDateMillis ?: DateUtils.getTodayMillis(),
                            selectableDates = object : SelectableDates {}
                        )
                        DatePickerDialog(
                            onDismissRequest = { showStartDatePicker = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    selectedStartDateMillis = datePickerState.selectedDateMillis
                                    showStartDatePicker = false
                                }) {
                                    Text("OK")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showStartDatePicker = false }) {
                                    Text("Cancel")
                                }
                            },
                            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            DatePicker(
                                state = datePickerState,
                                colors = DatePickerDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    dayContentColor = MaterialTheme.colorScheme.onSurface,
                                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                                    todayContentColor = MaterialTheme.colorScheme.primary,
                                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                                    dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }

                    if (showEndDatePicker) {
                        val datePickerState = rememberDatePickerState(
                            initialSelectedDateMillis = selectedEndDateMillis ?: selectedStartDateMillis ?: DateUtils.getTodayMillis(), // Sensible default for end date
                            selectableDates = object : SelectableDates {
                                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                                    return selectedStartDateMillis == null || utcTimeMillis >= selectedStartDateMillis!!
                                }
                            }
                        )
                        DatePickerDialog(
                            onDismissRequest = { showEndDatePicker = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    selectedEndDateMillis = datePickerState.selectedDateMillis
                                    showEndDatePicker = false
                                }) {
                                    Text("OK")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showEndDatePicker = false }) {
                                    Text("Cancel")
                                }
                            },
                            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            DatePicker(
                                state = datePickerState,
                                colors = DatePickerDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    dayContentColor = MaterialTheme.colorScheme.onSurface,
                                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                                    todayContentColor = MaterialTheme.colorScheme.primary,
                                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                                    dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }

                    Text("Plan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    ExposedDropdownMenuBox(
                        expanded = isPlanDropdownExpanded,
                        onExpandedChange = { isPlanDropdownExpanded = !isPlanDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedPlan?.plan?.planName ?: "None",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isPlanDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                        ExposedDropdownMenu(
                            expanded = isPlanDropdownExpanded,
                            onDismissRequest = { isPlanDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = screenHeight * 0.35f)
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("None", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = {
                                    selectedPlan = null
                                    isPlanDropdownExpanded = false
                                }
                            )

                            plans.forEach { planWithGoalName ->
                                DropdownMenuItem(
                                    text = { Text(planWithGoalName.plan.planName, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        selectedPlan = planWithGoalName
                                        isPlanDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Priority Dropdown
                    Text("Priority", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ExposedDropdownMenuBox(
                        expanded = isPriorityDropdownExpanded,
                        onExpandedChange = { isPriorityDropdownExpanded = !isPriorityDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedPriority,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isPriorityDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = isPriorityDropdownExpanded,
                            onDismissRequest = { isPriorityDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface) // Ensure dropdown background matches
                        ) {
                            priorityOptions.forEach { priority ->
                                DropdownMenuItem(
                                    text = { Text(priority, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        selectedPriority = priority
                                        isPriorityDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (taskName.isBlank()) {
                                taskNameError = "Task name cannot be empty"
                            } else {
                                taskNameError = null
                                val startDateString = DateUtils.formatMillisToUTCString(selectedStartDateMillis)
                                val endDateString = DateUtils.formatMillisToUTCString(selectedEndDateMillis)
                                val finalDescription = if (taskDescription.isBlank()) null else taskDescription.trim()
                                val finalPriority = if (selectedPriority == "None") null else selectedPriority
                                onSave(taskToEdit?.task, taskName.trim(), finalDescription, startDateString, endDateString, selectedPlan?.plan?.id, finalPriority)
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}


@Composable
fun TaskItem(
    taskWithNames: TaskWithRelatedNames,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditClick: (TaskWithRelatedNames) -> Unit
) {
    val task = taskWithNames.task
    val isDone = task.status == "Done"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick(taskWithNames) }, // Click on Card to edit
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconToggleButton(
                checked = isDone,
                onCheckedChange = { onTaskStatusChange(task.id, it) } // ToggleButton handles status change
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isDone) "Mark as not done" else "Mark as done",
                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.taskName,
                    style = MaterialTheme.typography.titleMedium
                )
                task.priority?.let { priority ->
                    if (priority != "None") {
                        Text(
                            "Priority: $priority",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                taskWithNames.planName?.let {
                     Text(
                        "Plan: $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                 task.taskDescription?.let { description ->
                    Text(
                        "Desc: ${description.take(50)}${if (description.length > 50) "..." else ""}", // Example snippet
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                 }
            }
        }
    }
}

@Composable
fun GoalsScreenContent(mainViewModel: MainViewModel, goals: List<Goal>) {
    if (goals.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No goals found.", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_GOALS) }) {
                Text("Refresh Goals")
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(goals, key = { it.id }) { goal -> GoalItem(goal) }
        }
    }
}

@Composable
fun GoalItem(goal: Goal) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(goal.goalName, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun PlansScreenContent(mainViewModel: MainViewModel, plans: List<PlanWithGoalName>) {
    if (plans.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No plans found.", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS) }) {
                Text("Refresh Plans")
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(plans, key = { it.plan.id }) { planWithGoalName -> PlanItem(planWithGoalName) }
        }
    }
}

@Composable
fun PlanItem(planWithGoalName: PlanWithGoalName) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(planWithGoalName.plan.planName, style = MaterialTheme.typography.titleMedium)
            planWithGoalName.goalName?.let {
                Text("Goal: $it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TasksScreenContent(
    mainViewModel: MainViewModel,
    tasks: List<TaskWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    if (tasks.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No tasks found.", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_TASKS) }) {
                Text("Refresh All Tasks")
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(tasks, key = { it.task.id }) { taskWithNames ->
                TaskItem(
                    taskWithNames = taskWithNames,
                    onTaskStatusChange = onTaskStatusChange,
                    onEditClick = onEditTask
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(mainViewModel: MainViewModel) {
    val currentTheme by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val themeOptions = listOf(ThemePreference.LIGHT, ThemePreference.DARK, ThemePreference.SYSTEM)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text(
            "Set App Theme",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        themeOptions.forEach { theme ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { mainViewModel.updateThemePreference(theme.value) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (currentTheme == theme.value),
                    onClick = { mainViewModel.updateThemePreference(theme.value) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(theme.value, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
