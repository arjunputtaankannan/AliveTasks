package com.example.alivetasks

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent // Added
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column // Added
import androidx.compose.foundation.layout.PaddingValues // Added
import androidx.compose.foundation.layout.Spacer // Added
import androidx.compose.foundation.layout.fillMaxSize // Added
import androidx.compose.foundation.layout.fillMaxWidth // Added for DataItemCard
import androidx.compose.foundation.layout.height // Added
import androidx.compose.foundation.layout.padding // Added
import androidx.compose.foundation.lazy.LazyColumn // Added
import androidx.compose.foundation.lazy.items // Added
import androidx.compose.material3.Card // Added
import androidx.compose.material3.CardDefaults // Added
import androidx.compose.material3.ExperimentalMaterial3Api // Added
import androidx.compose.material3.MaterialTheme // Added
import androidx.compose.material3.Scaffold // Added
import androidx.compose.material3.Text // Added
import androidx.compose.material3.TopAppBar // Added
import androidx.compose.material3.TopAppBarDefaults // Added
import androidx.compose.runtime.Composable // Added
import androidx.compose.runtime.collectAsState // Added
import androidx.compose.runtime.getValue // Added
import androidx.compose.ui.Modifier // Added
import androidx.compose.ui.unit.dp // Added
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
// Import for PlanWithGoalName and TaskWithRelatedNames will come from ViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class) // For TopAppBar and Scaffold
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.tasks.collect { tasksList ->
                        Log.d("MainActivity", "Tasks collected: ${tasksList.size}")
                        // Optionally log content of tasks to see new structure
                        // tasksList.forEach { taskItem ->
                        //     Log.d("MainActivity", "Task: ${taskItem.task.taskName}, Plan: ${taskItem.planName}, Goal: ${taskItem.goalName}")
                        // }
                    }
                }
                launch {
                    viewModel.goals.collect { goalsList ->
                        Log.d("MainActivity", "Goals collected: ${goalsList.size}")
                    }
                }
                launch {
                    viewModel.plans.collect { plansList ->
                        Log.d("MainActivity", "Plans collected: ${plansList.size}")
                        // Optionally log content of plans to see new structure
                        // plansList.forEach { planItem ->
                        //    Log.d("MainActivity", "Plan: ${planItem.plan.planName}, Goal: ${planItem.goalName}")
                        // }
                    }
                }
            }
        }

        setContent {
            // It's good practice to wrap your UI in your app's theme.
            // If you have one, like AliveTasksTheme, uncomment the line below.
            // AliveTasksTheme {
            MainScreen(viewModel = viewModel)
            // }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val goals by viewModel.goals.collectAsState()
    val plans by viewModel.plans.collectAsState() // This is now List<PlanWithGoalName>
    val tasks by viewModel.tasks.collectAsState() // This is now List<TaskWithRelatedNames>

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alive Tasks - Notion Data") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues) // Apply padding from Scaffold
                .padding(16.dp), // Add some overall padding
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item { SectionTitle("Goals (${goals.size})") }
            if (goals.isEmpty()) {
                item { EmptyState("No goals found or loaded yet.") }
            } else {
                items(goals, key = { it.id }) { goal -> // Goal structure remains the same
                    DataItemCard(title = goal.goalName, details = "Status: ${goal.status}")
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SectionTitle("Plans (${plans.size})") }
            if (plans.isEmpty()) {
                item { EmptyState("No plans found or loaded yet.") }
            } else {
                items(plans, key = { it.plan.id }) { planItem -> // planItem is PlanWithGoalName
                    DataItemCard(
                        title = planItem.plan.planName,
                        details = "Status: ${planItem.plan.status}\nGoal: ${planItem.goalName ?: "N/A"}"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SectionTitle("Tasks (${tasks.size})") }
            if (tasks.isEmpty()) {
                item { EmptyState("No tasks found or loaded yet.") }
            } else {
                items(tasks, key = { it.task.id }) { taskItem -> // taskItem is TaskWithRelatedNames
                    val dueDateString = when {
                        taskItem.task.dueStartDate != null && taskItem.task.dueEndDate != null ->
                            "Start: ${taskItem.task.dueStartDate} - End: ${taskItem.task.dueEndDate}"
                        taskItem.task.dueStartDate != null ->
                            "Due: ${taskItem.task.dueStartDate}"
                        else -> "N/A"
                    }
                    DataItemCard(
                        title = taskItem.task.taskName,
                        details = "Status: ${taskItem.task.status}\n$dueDateString\nPlan: ${taskItem.planName ?: "N/A"}\nGoal for Plan: ${taskItem.goalName ?: "N/A"}"
                    )
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun DataItemCard(title: String, details: String) {
    Card(
        modifier = Modifier
//            .fillMaxSize()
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
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp)
    )
}