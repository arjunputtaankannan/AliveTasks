package com.example.alivetasks.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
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
            onRefresh = { mainViewModel.triggerFullSyncTasks() },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = if (tasks.isNotEmpty()) PaddingValues(
                    top = 8.dp,
                    bottom = 72.dp, 
                    start = 16.dp,
                    end = 16.dp
                ) else PaddingValues(0.dp),
                verticalArrangement = if (tasks.isNotEmpty()) Arrangement.spacedBy(12.dp) else Arrangement.Center,
                horizontalAlignment = if (tasks.isEmpty()) Alignment.CenterHorizontally else Alignment.Start
            ) {
                if (tasks.isEmpty() && !isSyncingTasks) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillParentMaxSize()
                                .padding(horizontal = 32.dp, vertical = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inbox,
                                contentDescription = "No tasks",
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No tasks found.\nPull down to refresh or add a new task.",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (tasks.isNotEmpty()) {
                    items(tasks, key = { it.task.id }) { taskWithNames ->
                        TaskItem(
                            task = taskWithNames.task,
                            planName = taskWithNames.planName,
                            onTaskStatusChange = onTaskStatusChange,
                            onEditRequest = { onEditTask(taskWithNames) }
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
