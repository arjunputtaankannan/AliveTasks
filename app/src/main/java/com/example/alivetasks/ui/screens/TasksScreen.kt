package com.example.alivetasks.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.TaskItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@Composable
fun TasksScreen(
    mainViewModel: MainViewModel,
    tasks: List<TaskWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTaskClicked: () -> Unit
) {
    val isSyncingTasks = mainViewModel.isSyncingTasks.value
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingTasks)

    Box(modifier = Modifier.fillMaxSize()) {
        SwipeRefresh(
            state = swipeRefreshState,
            onRefresh = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_TASKS) }
        ) {
            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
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
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = 72.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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

        FloatingActionButton(
            onClick = onAddTaskClicked,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Icon(Icons.Filled.Add, "Add task")
        }
    }
}
