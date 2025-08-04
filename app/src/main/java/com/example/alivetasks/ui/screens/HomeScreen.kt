package com.example.alivetasks.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.alivetasks.DateUtils
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.ui.TaskItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@Composable
fun HomeScreen(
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
    val isSyncingTasks by mainViewModel.isSyncingTasks
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingTasks)
    val tasksDuePresent = tasksDue.isNotEmpty()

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

    Box(modifier = Modifier.fillMaxSize()) {
        SwipeRefresh(state = swipeRefreshState, onRefresh = { mainViewModel.triggerIncrementalSyncTasks() }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 72.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
            ) {
                if (tasksDuePresent) {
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
                            TaskItem(
                                task = taskWithNames.task,
                                planName = taskWithNames.planName,
                                onTaskStatusChange = onTaskStatusChange, 
                                onEditRequest = { onEditTask(taskWithNames) }
                            )
                        }
                    }
                }

                item {
                    if (tasksDuePresent) {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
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
                    if (todayTasks.isEmpty() && !showInlineTodayTaskEntry) {
                        item {
                            Text(
                                "No tasks scheduled for today!",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    } else if (todayTasks.isNotEmpty()){
                        items(todayTasks, key = { "today-${it.task.id}" }) { taskWithNames ->
                            TaskItem(
                                task = taskWithNames.task,
                                planName = taskWithNames.planName,
                                onTaskStatusChange = onTaskStatusChange, 
                                onEditRequest = { onEditTask(taskWithNames) }
                            )
                        }
                    }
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
        }
        FloatingActionButton(
            onClick = { onShowAddTaskDialogChange(true) },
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
