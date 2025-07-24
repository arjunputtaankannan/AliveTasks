package com.example.alivetasks

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size // Added for sizing the progress indicator
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator // Added for loading animation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.tasks.collect { tasksList ->
                        Log.d("MainActivity", "Tasks collected: ${tasksList.size}")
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
    val plans by viewModel.plans.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState() // Observe isLoading state
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alive Tasks - Notion Data") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp) // Adjust padding as needed
                                .size(24.dp), // Match icon size reasonably
                            color = MaterialTheme.colorScheme.onPrimaryContainer // Match icon color
                        )
                    } else {
                        IconButton(onClick = {
                            // No need to check isLoading here, ViewModel handles it
                            coroutineScope.launch {
                                Log.d("MainScreen", "Sync icon clicked, refreshing data...")
                                viewModel.refreshDataFromNotion()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = "Refresh data from Notion"
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item { SectionTitle("Goals (${goals.size})") }
            if (goals.isEmpty() && !isLoading) { // Also check isLoading for empty state
                item { EmptyState("No goals found or loaded yet.") }
            } else if (goals.isEmpty() && isLoading) {
                item { EmptyState("Loading goals...")}
            }
            else {
                items(goals, key = { it.id }) { goal ->
                    DataItemCard(title = goal.goalName, details = "Status: ${goal.status}")
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SectionTitle("Plans (${plans.size})") }
            if (plans.isEmpty() && !isLoading) {
                item { EmptyState("No plans found or loaded yet.") }
            } else if (plans.isEmpty() && isLoading) {
                item { EmptyState("Loading plans...")}
            }
            else {
                items(plans, key = { it.plan.id }) { planItem ->
                    DataItemCard(
                        title = planItem.plan.planName,
                        details = "Status: ${planItem.plan.status}\nGoal: ${planItem.goalName ?: "N/A"}"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SectionTitle("Tasks (${tasks.size})") }
            if (tasks.isEmpty() && !isLoading) {
                item { EmptyState("No tasks found or loaded yet.") }
            } else if (tasks.isEmpty() && isLoading) {
                item { EmptyState("Loading tasks...")}
            }
            else {
                items(tasks, key = { it.task.id }) { taskItem ->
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