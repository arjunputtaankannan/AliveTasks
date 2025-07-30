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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                                tasksDue = tasksDue,
                                todayTasks = todayTasks,
                                upcomingTasks = upcomingTasks,
                                onTaskStatusChange = onTaskStatusChangeLambda
                            )
                            NotionRepository.ENTITY_GOALS -> GoalsScreenContent(mainViewModel, goals)
                            NotionRepository.ENTITY_PLANS -> PlansScreenContent(mainViewModel, plans)
                            NotionRepository.ENTITY_TASKS -> TasksScreenContent(
                                mainViewModel = mainViewModel,
                                tasks = tasks,
                                onTaskStatusChange = onTaskStatusChangeLambda
                            )
                            "settings_screen" -> SettingsScreen(mainViewModel)
                            else -> HomeScreenContent(
                                tasksDue = tasksDue,
                                todayTasks = todayTasks,
                                upcomingTasks = upcomingTasks,
                                onTaskStatusChange = onTaskStatusChangeLambda
                            )
                        }
                    }
                }
            )
        }
    )
}

data class NavigationDrawerItemData(
    val title: String,
    val icon: ImageVector,
    val entityType: String
)

@Composable
fun HomeScreenContent(
    tasksDue: List<TaskWithRelatedNames>,
    todayTasks: List<TaskWithRelatedNames>,
    upcomingTasks: List<TaskWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit
) {
    var dueExpanded by remember { mutableStateOf(true) }
    var todayExpanded by remember { mutableStateOf(true) }
    var upcomingExpanded by remember { mutableStateOf(true) }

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
                    TaskItem(taskWithNames.task, onTaskStatusChange = onTaskStatusChange)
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
                    TaskItem(taskWithNames.task, onTaskStatusChange = onTaskStatusChange)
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
                    TaskItem(taskWithNames.task, onTaskStatusChange = onTaskStatusChange)
                }
            }
        }
    }
}

@Composable
fun TaskItem(task: Task, onTaskStatusChange: (String, Boolean) -> Unit) {
    val isDone = task.status == "Done"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTaskStatusChange(task.id, !isDone) },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconToggleButton(
                checked = isDone,
                onCheckedChange = { onTaskStatusChange(task.id, it) }
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isDone) "Mark as not done" else "Mark as done",
                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                task.taskName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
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
    onTaskStatusChange: (String, Boolean) -> Unit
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
                TaskItem(taskWithNames.task, onTaskStatusChange = onTaskStatusChange)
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
