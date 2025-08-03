package com.example.alivetasks.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.TaskItem

@Composable
fun TasksScreen(
    mainViewModel: MainViewModel,
    tasks: List<TaskWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    if (tasks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp), // Only horizontal padding
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "No tasks found.",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_TASKS)
                    }
                ) {
                    Text("Refresh All Tasks")
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp), // No vertical padding here
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp) // Controlled spacing top/bottom
        ) {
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
