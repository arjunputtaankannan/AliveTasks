package com.example.alivetasks

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
// import androidx.compose.ui.text.font.FontWeight // Not directly used in this file now
import androidx.compose.ui.unit.dp
// import androidx.compose.ui.unit.sp // Not directly used in this file now
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName // Added import
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.ui.theme.ThemePreference // Added import
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()

            AliveTasksTheme(
                themePreferenceString = themePreference // CORRECTED PARAMETER NAME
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
    val selectedEntityType by mainViewModel.selectedEntityType.collectAsStateWithLifecycle()
    val tasks by mainViewModel.tasks.collectAsStateWithLifecycle()
    val goals by mainViewModel.goals.collectAsStateWithLifecycle()
    val plans by mainViewModel.plans.collectAsStateWithLifecycle() // Make sure this is used or remove
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()

    val navigationItems = listOf(
        NavigationDrawerItem("Home", Icons.Filled.Home, NotionRepository.ENTITY_HOME),
        NavigationDrawerItem("Goals", Icons.Filled.Star, NotionRepository.ENTITY_GOALS),
        NavigationDrawerItem("Plans", Icons.AutoMirrored.Filled.List, NotionRepository.ENTITY_PLANS),
        NavigationDrawerItem("Tasks", Icons.Filled.CheckCircle, NotionRepository.ENTITY_TASKS),
        NavigationDrawerItem("Settings", Icons.Filled.Settings, "settings_screen")
    )

    val currentScreenTitle = navigationItems.find { it.entityType == selectedEntityType }?.title ?: "Alive Tasks"
    // val isContentScreen = selectedEntityType != "settings_screen" // Not used

    val topAppBarActionIcon = when(selectedEntityType) {
        NotionRepository.ENTITY_HOME -> Icons.Filled.Sync
        "settings_screen" -> null
        else -> Icons.Filled.Refresh
    }
    val topAppBarActionDescription = when(selectedEntityType) {
        NotionRepository.ENTITY_HOME -> "Full Sync" // Corrected description
        "settings_screen" -> null // No description if no icon
        else -> "Refresh"
    }

    val topAppBarAction: () -> Unit = {
        when (selectedEntityType) {
            NotionRepository.ENTITY_HOME -> {
                Log.d("MainScreen", "Full Sync icon clicked from Home/Todo")
                mainViewModel.triggerFullSync()
            }
            NotionRepository.ENTITY_GOALS -> mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_GOALS)
            NotionRepository.ENTITY_PLANS -> mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS)
            NotionRepository.ENTITY_TASKS -> mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_TASKS)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxWidth(0.75f),
                drawerContainerColor = MaterialTheme.colorScheme.surface, // Explicitly set container color
                drawerTonalElevation = 0.dp // Remove any tonal elevation
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                navigationItems.forEach { item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                        selected = item.entityType == selectedEntityType,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            mainViewModel.selectEntityType(item.entityType)
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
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
                content = { paddingValues -> // Added paddingValues
                    Box(modifier = Modifier.padding(paddingValues)) { // Apply paddingValues
                        when (selectedEntityType) {
                            NotionRepository.ENTITY_HOME -> HomeScreenContent(tasks)
                            NotionRepository.ENTITY_GOALS -> GoalsScreenContent(mainViewModel, goals)
                            NotionRepository.ENTITY_PLANS -> PlansScreenContent(mainViewModel, plans) // Ensure 'plans' is used
                            NotionRepository.ENTITY_TASKS -> TasksScreenContent(mainViewModel, tasks)
                            "settings_screen" -> SettingsScreen(mainViewModel)
                            else -> HomeScreenContent(tasks)
                        }
                    }
                }
            )
        }
    )
}

data class NavigationDrawerItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val entityType: String
)

@Composable
fun HomeScreenContent(tasks: List<TaskWithRelatedNames>) {
    val today = LocalDate.now()
    val todayTasks = remember(tasks, today) {
        tasks.filter {
            val startDate = parseDate(it.task.dueStartDate)
            val endDate = parseDate(it.task.dueEndDate)
            isTaskForToday(today, startDate, endDate)
        }
    }
    if (todayTasks.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No tasks for today!", style = MaterialTheme. typography.headlineSmall)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(todayTasks) { taskWithNames -> TaskItem(taskWithNames.task) }
        }
    }
}

fun parseDate(dateString: String?): LocalDate? {
    if (dateString.isNullOrBlank()) return null
    return try {
        LocalDate.parse(dateString.substring(0, 10))
    } catch (e: DateTimeParseException) {
        Log.e("DateParsing", "Error parsing date: $dateString", e)
        null
    }
}

fun isTaskForToday(today: LocalDate, startDate: LocalDate?, endDate: LocalDate?): Boolean {
    return startDate?.let {
        val actualEndDate = endDate ?: it
        !today.isBefore(it) && !today.isAfter(actualEndDate)
    } ?: false
}

@Composable
fun TaskItem(task: Task) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { /* TODO: Task click */ },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(task.taskName ?: "Untitled Task", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                task.dueStartDate?.let {
                    val dateText = if (task.dueEndDate != null && task.dueEndDate != task.dueStartDate) {
                        "${formatDate(it)} - ${formatDate(task.dueEndDate)}"
                    } else {
                        formatDate(it)
                    }
                    Text(dateText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

fun formatDate(dateString: String?): String {
    return try {
        LocalDate.parse(dateString?.substring(0, 10)).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
    } catch (e: Exception) {
        dateString ?: ""
    }
}

@Composable
fun GoalsScreenContent(mainViewModel: MainViewModel, goals: List<com.example.alivetasks.data.model.Goal>) {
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
            items(goals) { goal -> GoalItem(goal) }
        }
    }
}

@Composable
fun GoalItem(goal: com.example.alivetasks.data.model.Goal) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(goal.goalName ?: "Unnamed Goal", style = MaterialTheme.typography.titleMedium)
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
            items(plans) { planWithGoalName -> PlanItem(planWithGoalName) }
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
            Text(planWithGoalName.plan.planName ?: "Unnamed Plan", style = MaterialTheme.typography.titleMedium)
            planWithGoalName.goalName?.let {
                Text("Goal: $it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TasksScreenContent(mainViewModel: MainViewModel, tasks: List<TaskWithRelatedNames>) {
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
            items(tasks) { taskWithNames -> TaskItem(taskWithNames.task) }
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
                Text(theme.value, style = MaterialTheme.typography.bodyLarge) // Display the string value
            }
        }
    }
}

