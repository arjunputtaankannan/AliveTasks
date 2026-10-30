package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.util.TaskNaturalLanguageParser
import kotlinx.coroutines.delay
import java.time.LocalDate

enum class TaskQuickFilter {
    ALL, TODAY, UPCOMING, NO_DATE, COMPLETED
}

enum class TasksLayoutMode {
    LIST, EISENHOWER, KANBAN
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTaskClicked: () -> Unit,
    autoFocusQuickAdd: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    val layoutModeStr by mainViewModel.todosLayoutMode.collectAsStateWithLifecycle()
    val layoutMode = remember(layoutModeStr) {
        try {
            TasksLayoutMode.valueOf(layoutModeStr)
        } catch (e: Exception) {
            TasksLayoutMode.LIST
        }
    }

    val quickFilterStr by mainViewModel.todosQuickFilter.collectAsStateWithLifecycle()
    val quickFilter = remember(quickFilterStr) {
        try {
            TaskQuickFilter.valueOf(quickFilterStr)
        } catch (e: Exception) {
            TaskQuickFilter.ALL
        }
    }

    var selectedProjectIdFilter by remember { mutableStateOf<String?>(null) }
    val quickAddFocusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) {
            delay(150)
            try {
                quickAddFocusRequester.requestFocus()
            } catch (e: Exception) {}
            onAutoFocusHandled()
        }
    }

    val todayTasks by mainViewModel.todayTasks.collectAsStateWithLifecycle()
    val upcomingTasks by mainViewModel.upcomingTasks.collectAsStateWithLifecycle()
    val tasksNoDueDate by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val overdueTasks by mainViewModel.overdueTasks.collectAsStateWithLifecycle()

    val currentTasks = remember(quickFilter, selectedProjectIdFilter, allTasks, todayTasks, upcomingTasks, tasksNoDueDate) {
        val baseList = when (quickFilter) {
            TaskQuickFilter.ALL -> allTasks.filter { it.task.status != "Done" }
            TaskQuickFilter.TODAY -> todayTasks.filter { it.task.status != "Done" }
            TaskQuickFilter.UPCOMING -> upcomingTasks.filter { it.task.status != "Done" }
            TaskQuickFilter.NO_DATE -> tasksNoDueDate.filter { it.task.status != "Done" }
            TaskQuickFilter.COMPLETED -> allTasks.filter { it.task.status == "Done" }
        }
        if (selectedProjectIdFilter == null) {
            baseList
        } else {
            baseList.filter { it.task.projectId == selectedProjectIdFilter }
        }
    }

    val (totalCount, doneCount) = remember(allTasks) {
        Pair(allTasks.size, allTasks.count { it.task.status == "Done" })
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Header Row: Screen Title & 3-Dot Layout Switcher Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when (layoutMode) {
                            TasksLayoutMode.LIST -> "Tasks"
                            TasksLayoutMode.EISENHOWER -> "Eisenhower Matrix"
                            TasksLayoutMode.KANBAN -> "Kanban Board"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${currentTasks.size} tasks active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                TasksViewMenu(
                    currentMode = layoutMode,
                    onSelectMode = { mainViewModel.updateTodosLayoutMode(it.name) }
                )
            }

            // Overdue Tasks Warning Banner (Things 3 / Todoist style)
            if (overdueTasks.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "${overdueTasks.size} overdue tasks",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "From previous days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        Button(
                            onClick = { mainViewModel.rescheduleOverdueTasksToToday() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Reschedule to Today", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (layoutMode) {
                    TasksLayoutMode.EISENHOWER -> {
                        EisenhowerMatrixView(
                            allTasks = allTasks,
                            onStatusToggle = onTaskStatusChange,
                            onEditTask = onEditTask,
                            onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                            onAddNewTaskForPriority = { prio, isToday ->
                                mainViewModel.createTask(
                                    name = "New Task",
                                    description = null,
                                    startDate = if (isToday) LocalDate.now().toString() else null,
                                    endDate = null,
                                    projectId = null,
                                    priority = prio
                                )
                            }
                        )
                    }

                    TasksLayoutMode.KANBAN -> {
                        KanbanContentView(
                            allTasks = allTasks,
                            onStatusChange = { taskId, newStatus ->
                                mainViewModel.updateTaskStatusDirect(taskId, newStatus)
                            },
                            onEditTask = onEditTask,
                            onAddNewTaskInStatus = { status ->
                                mainViewModel.createTask(
                                    name = "New Task",
                                    description = null,
                                    startDate = LocalDate.now().toString(),
                                    endDate = null,
                                    projectId = null,
                                    priority = "Medium",
                                    status = status
                                )
                            }
                        )
                    }

                    TasksLayoutMode.LIST -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Smart Filter Chips (FlowRow wraps pills so they fit cleanly)
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = quickFilter == TaskQuickFilter.ALL,
                                    onClick = { mainViewModel.updateTodosQuickFilter(TaskQuickFilter.ALL.name) },
                                    label = { Text("Active (${allTasks.count { it.task.status != "Done" }})") }
                                )
                                FilterChip(
                                    selected = quickFilter == TaskQuickFilter.TODAY,
                                    onClick = { mainViewModel.updateTodosQuickFilter(TaskQuickFilter.TODAY.name) },
                                    label = { Text("Today (${todayTasks.count { it.task.status != "Done" }})") }
                                )
                                FilterChip(
                                    selected = quickFilter == TaskQuickFilter.UPCOMING,
                                    onClick = { mainViewModel.updateTodosQuickFilter(TaskQuickFilter.UPCOMING.name) },
                                    label = { Text("Upcoming (${upcomingTasks.count { it.task.status != "Done" }})") }
                                )
                                FilterChip(
                                    selected = quickFilter == TaskQuickFilter.NO_DATE,
                                    onClick = { mainViewModel.updateTodosQuickFilter(TaskQuickFilter.NO_DATE.name) },
                                    label = { Text("Inbox (${tasksNoDueDate.count { it.task.status != "Done" }})") }
                                )
                                FilterChip(
                                    selected = quickFilter == TaskQuickFilter.COMPLETED,
                                    onClick = { mainViewModel.updateTodosQuickFilter(TaskQuickFilter.COMPLETED.name) },
                                    label = { Text("Done ($doneCount)") }
                                )
                            }

                            // Project Filter Chips (FlowRow wraps project pills)
                            if (projects.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedProjectIdFilter == null,
                                        onClick = { selectedProjectIdFilter = null },
                                        label = { Text("All Projects") }
                                    )
                                    projects.forEach { project ->
                                        FilterChip(
                                            selected = selectedProjectIdFilter == project.id,
                                            onClick = {
                                                selectedProjectIdFilter =
                                                    if (selectedProjectIdFilter == project.id) null else project.id
                                            },
                                            label = { Text(project.name) }
                                        )
                                    }
                                }
                            }

                            // Task List with Subtasks & Focus Timer
                            if (currentTasks.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(56.dp),
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = if (quickFilter == TaskQuickFilter.COMPLETED) "No completed tasks yet" else "All tasks caught up!",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                        Text(
                                            text = "Type below or tap + to create a task",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(currentTasks, key = { it.task.id }) { taskWithProject ->
                                        TaskCardItem(
                                            taskWithProject = taskWithProject,
                                            onStatusToggle = onTaskStatusChange,
                                            onClick = { onEditTask(taskWithProject) },
                                            onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                                            onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Add Input Bar AT BOTTOM (Unified with Bottom Navbar Plus Button)
            QuickAddTaskInputBar(
                projects = projects,
                focusRequester = quickAddFocusRequester,
                onQuickAddStateChanged = onQuickAddStateChanged,
                onAddTask = { cleanTitle, dueDate, projectId, priority, reminderTimeMillis ->
                    mainViewModel.createTask(
                        name = cleanTitle,
                        description = null,
                        startDate = dueDate,
                        endDate = null,
                        projectId = projectId,
                        priority = priority,
                        reminderTimeMillis = reminderTimeMillis
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------
// 3-DOT LAYOUT SWITCHER MENU (List, Eisenhower, Kanban)
// -------------------------------------------------------------
@Composable
private fun TasksViewMenu(
    currentMode: TasksLayoutMode,
    onSelectMode: (TasksLayoutMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Switch Layout")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("List View") },
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Filled.List,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.LIST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.LIST) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.LIST)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Eisenhower Matrix") },
                leadingIcon = {
                    Icon(
                        Icons.Default.GridView,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.EISENHOWER) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.EISENHOWER) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.EISENHOWER)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Kanban Board") },
                leadingIcon = {
                    Icon(
                        Icons.Default.TableChart,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.KANBAN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.KANBAN) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.KANBAN)
                    expanded = false
                }
            )
        }
    }
}

// -------------------------------------------------------------
// NOTION-STYLE KANBAN VIEW (Not started, In progress, Completed)
// -------------------------------------------------------------
@Composable
private fun KanbanContentView(
    allTasks: List<TaskWithRelatedNames>,
    onStatusChange: (taskId: String, newStatus: String) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddNewTaskInStatus: (String) -> Unit
) {
    val notStartedTasks = remember(allTasks) {
        allTasks.filter { it.task.status == "Not started" || (it.task.status != "In progress" && it.task.status != "Done") }
    }
    val inProgressTasks = remember(allTasks) {
        allTasks.filter { it.task.status == "In progress" }
    }
    val completedTasks = remember(allTasks) {
        allTasks.filter { it.task.status == "Done" }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Column 1: Not started
        KanbanColumn(
            title = "Not started",
            badgeColor = MaterialTheme.colorScheme.surfaceVariant,
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            tasks = notStartedTasks,
            onAddTask = { onAddNewTaskInStatus("Not started") },
            onMoveTask = onStatusChange,
            onEditTask = onEditTask
        )

        // Column 2: In progress
        KanbanColumn(
            title = "In progress",
            badgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            textColor = MaterialTheme.colorScheme.primary,
            tasks = inProgressTasks,
            onAddTask = { onAddNewTaskInStatus("In progress") },
            onMoveTask = onStatusChange,
            onEditTask = onEditTask
        )

        // Column 3: Completed
        KanbanColumn(
            title = "Completed",
            badgeColor = Color(0xFF10B981).copy(alpha = 0.18f),
            textColor = Color(0xFF10B981),
            tasks = completedTasks,
            onAddTask = { onAddNewTaskInStatus("Done") },
            onMoveTask = onStatusChange,
            onEditTask = onEditTask
        )
    }
}

@Composable
private fun KanbanColumn(
    title: String,
    badgeColor: Color,
    textColor: Color,
    tasks: List<TaskWithRelatedNames>,
    onAddTask: () -> Unit,
    onMoveTask: (taskId: String, newStatus: String) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    Surface(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            // Column Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = textColor
                        )
                        Text(
                            text = "${tasks.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = textColor.copy(alpha = 0.8f)
                        )
                    }
                }

                IconButton(
                    onClick = onAddTask,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add task to $title",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Task cards list
            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(tasks, key = { it.task.id }) { taskWithProject ->
                        KanbanTaskCard(
                            taskWithProject = taskWithProject,
                            currentColumn = title,
                            onMoveTask = onMoveTask,
                            onClick = { onEditTask(taskWithProject) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanbanTaskCard(
    taskWithProject: TaskWithRelatedNames,
    currentColumn: String,
    onMoveTask: (taskId: String, newStatus: String) -> Unit,
    onClick: () -> Unit
) {
    val task = taskWithProject.task
    val isDone = currentColumn == "Completed" || task.status == "Done"
    val todayStr = remember { LocalDate.now().toString() }
    val isOverdue = !isDone && !task.dueStartDate.isNullOrBlank() && task.dueStartDate < todayStr

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Task Title
            Text(
                text = task.taskName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null
                ),
                color = if (isDone) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Chips: Priority, Due Date, Project, Subtasks
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Priority Chip
                val (prioColor, prioBg) = when (task.priority.lowercase()) {
                    "high" -> Pair(Color(0xFFEF4444), Color(0xFFEF4444).copy(alpha = 0.15f))
                    "medium" -> Pair(Color(0xFFF59E0B), Color(0xFFF59E0B).copy(alpha = 0.15f))
                    else -> Pair(Color(0xFF3B82F6), Color(0xFF3B82F6).copy(alpha = 0.15f))
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = prioBg
                ) {
                    Text(
                        text = task.priority,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = prioColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Due Date Chip
                if (!task.dueStartDate.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isOverdue) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = task.dueStartDate,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Project Chip
                if (!taskWithProject.projectName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = taskWithProject.projectName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Subtasks checklist indicator
                if (task.totalSubtasksCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = "${task.completedSubtasksCount}/${task.totalSubtasksCount} subtasks",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Quick Move Transition Buttons
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (currentColumn) {
                    "Not started" -> {
                        OutlinedButton(
                            onClick = { onMoveTask(task.id, "In progress") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Start →", fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        FilledTonalButton(
                            onClick = { onMoveTask(task.id, "Done") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("✓ Done", fontSize = 11.sp)
                        }
                    }
                    "In progress" -> {
                        OutlinedButton(
                            onClick = { onMoveTask(task.id, "Not started") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("← To Do", fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        FilledTonalButton(
                            onClick = { onMoveTask(task.id, "Done") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Done ✓", fontSize = 11.sp)
                        }
                    }
                    "Completed" -> {
                        OutlinedButton(
                            onClick = { onMoveTask(task.id, "In progress") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("← Reopen", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// EISENHOWER MATRIX 2x2 COMPONENT (Urgent vs Important)
// -------------------------------------------------------------
@Composable
private fun EisenhowerMatrixView(
    allTasks: List<TaskWithRelatedNames>,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onAddNewTaskForPriority: (priority: String, isToday: Boolean) -> Unit
) {
    val todayStr = remember { LocalDate.now().toString() }
    val activeTasks = remember(allTasks) { allTasks.filter { it.task.status != "Done" } }

    // Q1: Do First (Urgent & Important)
    val q1Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            it.task.priority.equals("High", ignoreCase = true) &&
                    (!it.task.dueStartDate.isNullOrBlank() && it.task.dueStartDate <= todayStr)
        }
    }

    // Q2: Schedule (Important, Not Urgent)
    val q2Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            (it.task.priority.equals("High", ignoreCase = true) && (it.task.dueStartDate.isNullOrBlank() || it.task.dueStartDate > todayStr)) ||
                    (it.task.priority.equals("Medium", ignoreCase = true) && (it.task.dueStartDate.isNullOrBlank() || it.task.dueStartDate > todayStr))
        }
    }

    // Q3: Delegate / Quick (Urgent, Not Important)
    val q3Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            it.task.priority.equals("Low", ignoreCase = true) &&
                    (!it.task.dueStartDate.isNullOrBlank() && it.task.dueStartDate <= todayStr)
        }
    }

    // Q4: Backlog / Don't Do (Not Urgent, Not Important)
    val q4Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            it.task.priority.equals("Low", ignoreCase = true) &&
                    (it.task.dueStartDate.isNullOrBlank() || it.task.dueStartDate > todayStr)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EisenhowerQuadrantCard(
                title = "Q1: DO FIRST",
                bracketSubtitle = "(Urgent & Important)",
                subtitle = "High priority due today or overdue",
                accentColor = Color(0xFFEF4444),
                tasks = q1Tasks,
                onStatusToggle = onStatusToggle,
                onEditTask = onEditTask,
                onStartFocus = onStartFocus,
                onAdd = { onAddNewTaskForPriority("High", true) }
            )
        }
        item {
            EisenhowerQuadrantCard(
                title = "Q2: SCHEDULE",
                bracketSubtitle = "(Important, Not Urgent)",
                subtitle = "High/Medium priority for upcoming focus",
                accentColor = MaterialTheme.colorScheme.primary,
                tasks = q2Tasks,
                onStatusToggle = onStatusToggle,
                onEditTask = onEditTask,
                onStartFocus = onStartFocus,
                onAdd = { onAddNewTaskForPriority("High", false) }
            )
        }
        item {
            EisenhowerQuadrantCard(
                title = "Q3: DELEGATE / QUICK",
                bracketSubtitle = "(Urgent, Not Important)",
                subtitle = "Low priority due today",
                accentColor = Color(0xFFF59E0B),
                tasks = q3Tasks,
                onStatusToggle = onStatusToggle,
                onEditTask = onEditTask,
                onStartFocus = onStartFocus,
                onAdd = { onAddNewTaskForPriority("Low", true) }
            )
        }
        item {
            EisenhowerQuadrantCard(
                title = "Q4: BACKLOG",
                bracketSubtitle = "(Not Urgent, Not Important)",
                subtitle = "Low priority ideas or drop items",
                accentColor = Color(0xFF64748B),
                tasks = q4Tasks,
                onStatusToggle = onStatusToggle,
                onEditTask = onEditTask,
                onStartFocus = onStartFocus,
                onAdd = { onAddNewTaskForPriority("Low", false) }
            )
        }
    }
}

@Composable
private fun EisenhowerQuadrantCard(
    title: String,
    bracketSubtitle: String,
    subtitle: String,
    accentColor: Color,
    tasks: List<TaskWithRelatedNames>,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onAdd: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    Text(
                        text = bracketSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor.copy(alpha = 0.85f)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${tasks.size} tasks",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    IconButton(onClick = onAdd, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add to quadrant",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (tasks.isEmpty()) {
                Text(
                    text = "No tasks in this quadrant",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tasks.forEach { taskItem ->
                        TaskCardItem(
                            taskWithProject = taskItem,
                            onStatusToggle = onStatusToggle,
                            onClick = { onEditTask(taskItem) },
                            onStartFocus = onStartFocus
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// QUICK ADD TASK INPUT BAR (Unified with Center Navbar Plus Button)
// -------------------------------------------------------------
@Composable
private fun QuickAddTaskInputBar(
    projects: List<Project>,
    focusRequester: FocusRequester,
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> },
    onAddTask: (cleanTitle: String, dueDate: String?, projectId: String?, priority: String, reminderTimeMillis: Long?) -> Unit
) {
    var quickAddText by remember { mutableStateOf("") }
    val nlpResult = remember(quickAddText, projects) {
        TaskNaturalLanguageParser.parse(quickAddText, projects)
    }

    val submitTask: () -> Unit = {
        if (quickAddText.isNotBlank()) {
            onAddTask(
                nlpResult.cleanTitle,
                nlpResult.dueDate,
                nlpResult.projectId,
                nlpResult.priority ?: "Medium",
                nlpResult.reminderTimeMillis
            )
            quickAddText = ""
        }
    }

    LaunchedEffect(quickAddText) {
        onQuickAddStateChanged(quickAddText.isNotBlank(), submitTask)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "quickTaskPulse")
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowFloat"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = if (quickAddText.isNotBlank()) BorderStroke(
            1.5.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        ) else null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = quickAddText,
                    onValueChange = { quickAddText = it },
                    placeholder = {
                        Text(
                            "Quick add task... (e.g. Call client tomorrow p1 #Work)",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.outline),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { submitTask() }
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            AnimatedVisibility(
                visible = quickAddText.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(y = arrowOffset.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Tap (+) below or press Enter to add task",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(y = arrowOffset.dp)
                    )
                }
            }
        }
    }
}
