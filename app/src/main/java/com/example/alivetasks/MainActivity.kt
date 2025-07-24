package com.example.alivetasks

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.notion.repository.NotionRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MainScreen(viewModel = viewModel)
        }
    }
}

fun isTaskForToday(today: LocalDate, startDate: LocalDate?, endDate: LocalDate?): Boolean {
    if (startDate != null && endDate != null) {
        return !startDate.isAfter(today) && !endDate.isBefore(today)
    } else if (startDate != null) {
        return today.isEqual(startDate)
    }
    return false
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val goals by viewModel.goals.collectAsState()
    val plans by viewModel.plans.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedEntityType by viewModel.selectedEntityType.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val todayTasks = remember(tasks) {
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        tasks.filter { taskWithNames ->
            try {
                val notionStartDateStr = taskWithNames.task.dueStartDate?.takeIf { it.length >= 10 }?.substring(0, 10)
                val notionEndDateStr = taskWithNames.task.dueEndDate?.takeIf { it.length >= 10 }?.substring(0, 10)

                val startDate = notionStartDateStr?.let { LocalDate.parse(it, formatter) }
                val endDate = notionEndDateStr?.let { LocalDate.parse(it, formatter) }

                isTaskForToday(today, startDate, endDate)
            } catch (e: DateTimeParseException) {
                Log.e("MainScreen.todayTasks", "Error parsing date for task ID ${taskWithNames.task.id}: ${taskWithNames.task.taskName}, Start: ${taskWithNames.task.dueStartDate}, End: ${taskWithNames.task.dueEndDate}", e)
                false
            }
        }
    }

    val drawerItems = listOf(
        DrawerItem(NotionRepository.ENTITY_HOME, "Home", Icons.Filled.Home),
        DrawerItem(NotionRepository.ENTITY_GOALS, "Goals", Icons.Filled.Star),
        DrawerItem(NotionRepository.ENTITY_PLANS, "Plans", Icons.AutoMirrored.Filled.List),
        DrawerItem(NotionRepository.ENTITY_TASKS, "Tasks", Icons.Filled.CheckCircle)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxWidth(0.6f),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Spacer(Modifier.height(12.dp))
                drawerItems.forEach { item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = item.entityType == selectedEntityType,
                        onClick = {
                            coroutineScope.launch {
                                drawerState.close()
                            }
                            viewModel.selectEntityType(item.entityType)
                            Log.d("MainScreen", "Selected ${item.label} from drawer")
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            selectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                val topAppBarTitle: String
                val topAppBarActionIcon: ImageVector
                val topAppBarActionDescription: String
                val topAppBarAction: () -> Unit

                when (selectedEntityType) {
                    NotionRepository.ENTITY_HOME -> {
                        topAppBarTitle = "Home"
                        topAppBarActionIcon = Icons.Filled.Sync
                        topAppBarActionDescription = "Trigger full sync from Notion"
                        topAppBarAction = {
                            Log.d("MainScreen", "Full Sync icon clicked from Home/Todo")
                            viewModel.triggerFullSync()
                        }
                    }
                    NotionRepository.ENTITY_GOALS -> {
                        topAppBarTitle = "Goals"
                        topAppBarActionIcon = Icons.Filled.Refresh
                        topAppBarActionDescription = "Sync Goals"
                        topAppBarAction = {
                            Log.d("MainScreen", "Sync Goals icon clicked")
                            viewModel.triggerIncrementalSync(NotionRepository.ENTITY_GOALS)
                        }
                    }
                    NotionRepository.ENTITY_PLANS -> {
                        topAppBarTitle = "Plans"
                        topAppBarActionIcon = Icons.Filled.Refresh
                        topAppBarActionDescription = "Sync Plans"
                        topAppBarAction = {
                            Log.d("MainScreen", "Sync Plans icon clicked")
                            viewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS)
                        }
                    }
                    NotionRepository.ENTITY_TASKS -> {
                        topAppBarTitle = "Tasks"
                        topAppBarActionIcon = Icons.Filled.Refresh
                        topAppBarActionDescription = "Sync Tasks"
                        topAppBarAction = {
                            Log.d("MainScreen", "Sync Tasks icon clicked")
                            viewModel.triggerIncrementalSync(NotionRepository.ENTITY_TASKS)
                        }
                    }
                    else -> {
                        topAppBarTitle = "Alive Tasks"
                        topAppBarActionIcon = Icons.Filled.Sync
                        topAppBarActionDescription = "Trigger full sync from Notion"
                        topAppBarAction = {
                            Log.d("MainScreen", "Full Sync icon clicked (default)")
                            viewModel.triggerFullSync()
                        }
                    }
                }

                TopAppBar(
                    title = { Text(topAppBarTitle) },
                    navigationIcon = {
                        IconButton(onClick = {
                            coroutineScope.launch {
                                if (drawerState.isClosed) drawerState.open() else drawerState.close()
                            }
                        }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open navigation drawer")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    actions = {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .size(24.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            IconButton(onClick = { topAppBarAction() }) {
                                Icon(
                                    imageVector = topAppBarActionIcon,
                                    contentDescription = topAppBarActionDescription
                                )
                            }
                        }
                    }
                )
            },
            containerColor = Color.White
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                when (selectedEntityType) {
                    NotionRepository.ENTITY_HOME -> {
                        item {
                            Text(
                                text = "Today's Tasks",
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        if (isLoading && todayTasks.isEmpty()) {
                            item { EmptyState("Loading today's tasks...") }
                        } else if (todayTasks.isEmpty()) {
                            item { EmptyState("No tasks due today. Great job or plan ahead!") }
                        } else {
                            items(todayTasks, key = { it.task.id }) { taskItem ->
                                val dueDateString = when {
                                    taskItem.task.dueStartDate?.takeIf { it.length >=10 }?.substring(0,10) != null && taskItem.task.dueEndDate?.takeIf { it.length >=10 }?.substring(0,10) != null ->
                                        "Start: ${taskItem.task.dueStartDate.substring(0,10)} - End: ${taskItem.task.dueEndDate.substring(0,10)}"
                                    taskItem.task.dueStartDate?.takeIf { it.length >=10 }?.substring(0,10) != null ->
                                        "Due: ${taskItem.task.dueStartDate.substring(0,10)}"
                                    else -> "N/A"
                                }
                                DataItemCard(
                                    title = taskItem.task.taskName,
                                    details = "Status: ${taskItem.task.status}\n" +
                                            "$dueDateString\n" +
                                            "Plan: ${taskItem.planName ?: "N/A"}\n" +
                                            "Goal for Plan: ${taskItem.goalName ?: "N/A"}"
                                )
                            }
                        }
                    }
                    NotionRepository.ENTITY_GOALS -> {
                        if (goals.isEmpty()) {
                            item { EmptyState(if (isLoading) "Loading goals..." else "No goals found or loaded yet.") }
                        } else {
                            items(goals, key = { it.id }) { goal ->
                                DataItemCard(title = goal.goalName, details = "Status: ${goal.status}")
                            }
                        }
                    }
                    NotionRepository.ENTITY_PLANS -> {
                        if (plans.isEmpty()) {
                            item { EmptyState(if (isLoading) "Loading plans..." else "No plans found or loaded yet.") }
                        } else {
                            items(plans, key = { it.plan.id }) { planItem ->
                                DataItemCard(
                                    title = planItem.plan.planName,
                                    details = "Status: ${planItem.plan.status}\n" +
                                            "Goal: ${planItem.goalName ?: "N/A"}"
                                )
                            }
                        }
                    }
                    NotionRepository.ENTITY_TASKS -> {
                        if (tasks.isEmpty()) {
                            item { EmptyState(if (isLoading) "Loading tasks..." else "No tasks found or loaded yet.") }
                        } else {
                            items(tasks, key = { it.task.id }) { taskItem ->
                                val dueDateString = when {
                                    taskItem.task.dueStartDate?.takeIf { it.length >=10 }?.substring(0,10) != null && taskItem.task.dueEndDate?.takeIf { it.length >=10 }?.substring(0,10) != null ->
                                        "Start: ${taskItem.task.dueStartDate.substring(0,10)} - End: ${taskItem.task.dueEndDate.substring(0,10)}"
                                    taskItem.task.dueStartDate?.takeIf { it.length >=10 }?.substring(0,10) != null ->
                                        "Due: ${taskItem.task.dueStartDate.substring(0,10)}"
                                    else -> "N/A"
                                }
                                DataItemCard(
                                    title = taskItem.task.taskName,
                                    details = "Status: ${taskItem.task.status}\n" +
                                            "$dueDateString\n" +
                                            "Plan: ${taskItem.planName ?: "N/A"}\n" +
                                            "Goal for Plan: ${taskItem.goalName ?: "N/A"}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

data class DrawerItem(val entityType: String, val label: String, val icon: ImageVector)

@Composable
fun DataItemCard(title: String, details: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = details, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
