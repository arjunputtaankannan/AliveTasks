package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.tasks.*
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

// Re-export enums so existing callers across the codebase remain 100% compatible
typealias TaskQuickFilter = com.example.alivetasks.ui.screens.tasks.TaskQuickFilter
typealias TasksLayoutMode = com.example.alivetasks.ui.screens.tasks.TasksLayoutMode

@Composable
fun TasksScreen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTaskClicked: () -> Unit,
    onAddNewTaskForDate: ((LocalDate, String?) -> Unit)? = null,
    autoFocusQuickAdd: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    val layoutModeStr by mainViewModel.todosLayoutMode.collectAsStateWithLifecycle()
    val layoutMode = remember(layoutModeStr) {
        try {
            TasksLayoutMode.valueOf(layoutModeStr)
        } catch (_: Exception) {
            TasksLayoutMode.LIST
        }
    }

    val quickFilterStr by mainViewModel.todosQuickFilter.collectAsStateWithLifecycle()
    val quickFilter = remember(quickFilterStr) {
        try {
            TaskQuickFilter.valueOf(quickFilterStr)
        } catch (_: Exception) {
            TaskQuickFilter.ALL
        }
    }

    var selectedProjectIdFilter by remember { mutableStateOf<String?>(null) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) {
            onAutoFocusHandled()
            onAddTaskClicked()
        }
    }

    val todayTasks by mainViewModel.todayTasks.collectAsStateWithLifecycle()
    val upcomingTasks by mainViewModel.upcomingTasks.collectAsStateWithLifecycle()
    val tasksNoDueDate by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val overdueTasks by mainViewModel.overdueTasks.collectAsStateWithLifecycle()

    val currentTasks = remember(quickFilter, selectedProjectIdFilter, searchQuery, allTasks, todayTasks, upcomingTasks, tasksNoDueDate) {
        val baseList = when (quickFilter) {
            TaskQuickFilter.ALL -> allTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }
            TaskQuickFilter.TODAY -> todayTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }
            TaskQuickFilter.UPCOMING -> upcomingTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }
            TaskQuickFilter.NO_DATE -> tasksNoDueDate.filter { it.task.status != UiConstants.TaskStatus.DONE }
            TaskQuickFilter.COMPLETED -> allTasks.filter { it.task.status == UiConstants.TaskStatus.DONE }
        }
        val projectFiltered = if (selectedProjectIdFilter == null) {
            baseList
        } else {
            baseList.filter { it.task.projectId == selectedProjectIdFilter }
        }
        if (searchQuery.isBlank()) {
            projectFiltered
        } else {
            val q = searchQuery.trim()
            projectFiltered.filter { item ->
                item.task.taskName.contains(q, ignoreCase = true) ||
                        (item.task.taskDescription?.contains(q, ignoreCase = true) == true) ||
                        (item.projectName?.contains(q, ignoreCase = true) == true)
            }
        }
    }

    val filteredAllTasks = remember(allTasks, searchQuery, selectedProjectIdFilter) {
        var list = allTasks
        if (selectedProjectIdFilter != null) {
            list = list.filter { it.task.projectId == selectedProjectIdFilter }
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            list = list.filter { item ->
                item.task.taskName.contains(q, ignoreCase = true) ||
                        (item.task.taskDescription?.contains(q, ignoreCase = true) == true) ||
                        (item.projectName?.contains(q, ignoreCase = true) == true)
            }
        }
        list
    }

    val totalCount by derivedStateOf { allTasks.size }
    val doneCount by derivedStateOf { allTasks.count { it.task.status == UiConstants.TaskStatus.DONE } }

    val colors = AppTheme.colors

    if (layoutMode == TasksLayoutMode.CALENDAR) {
        CalendarScreen(
            mainViewModel = mainViewModel,
            onAddNewTaskForDate = { date, hourStr ->
                onAddNewTaskForDate?.invoke(date, hourStr) ?: onAddTaskClicked()
            },
            onEditTask = onEditTask,
            onSwitchToTasksList = {
                mainViewModel.updateTodosLayoutMode(TasksLayoutMode.LIST.name)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .padding(horizontal = 16.dp)
    ) {
        // Header Row: Screen Title, Search, View Switcher & Add Task Action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (layoutMode) {
                        TasksLayoutMode.LIST -> "Tasks"
                        TasksLayoutMode.EISENHOWER -> "Matrix"
                        TasksLayoutMode.KANBAN -> "Kanban"
                        TasksLayoutMode.CALENDAR -> "Calendar"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colors.textPrimary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Text(
                        text = "${currentTasks.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSearchActive) colors.actionPillBackground else colors.circleButtonBackground,
                    border = if (isSearchActive) null else colors.circleButtonBorder,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            isSearchActive = !isSearchActive
                            if (!isSearchActive) searchQuery = ""
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSearchActive) ModernIcons.Close else ModernIcons.Search,
                            contentDescription = if (isSearchActive) "Close Search" else "Search Tasks",
                            tint = if (isSearchActive) colors.actionPillContent else colors.circleButtonTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                TasksViewMenu(
                    currentMode = layoutMode,
                    onSelectMode = { mainViewModel.updateTodosLayoutMode(it.name) }
                )
            }
        }

        // Real-Time Search Bar
        AnimatedVisibility(
            visible = isSearchActive,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(vertical = 2.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                shadowElevation = if (colors.isDark) 0.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = ModernIcons.Search,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search tasks or notes...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Close,
                                contentDescription = "Clear search",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Overdue Tasks Warning Banner
        if (overdueTasks.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = if (colors.isDark) Color(0xFF382326) else Color(0xFFFDE8E8),
                border = BorderStroke(1.dp, if (colors.isDark) Color(0xFFF87171).copy(alpha = 0.35f) else Color(0xFFFCA5A5))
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
                            imageVector = ModernIcons.Zap,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "${overdueTasks.size} overdue tasks",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                            )
                            Text(
                                text = "From previous days",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { mainViewModel.rescheduleOverdueTasksToToday() }
                    ) {
                        Text(
                            text = "Reschedule",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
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
                TasksLayoutMode.CALENDAR -> {
                    // Handled above
                }
                TasksLayoutMode.EISENHOWER -> {
                    EisenhowerMatrixView(
                        allTasks = filteredAllTasks,
                        onStatusToggle = onTaskStatusChange,
                        onEditTask = onEditTask,
                        onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                        onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) },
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
                        allTasks = filteredAllTasks,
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
                        TasksFilterBar(
                            projects = projects,
                            selectedProjectIdFilter = selectedProjectIdFilter,
                            onSelectProjectFilter = { selectedProjectIdFilter = it },
                            quickFilter = quickFilter,
                            onSelectQuickFilter = { mainViewModel.updateTodosQuickFilter(it.name) },
                            activeTasksCount = allTasks.count { it.task.status != UiConstants.TaskStatus.DONE },
                            todayTasksCount = todayTasks.count { it.task.status != UiConstants.TaskStatus.DONE },
                            upcomingTasksCount = upcomingTasks.count { it.task.status != UiConstants.TaskStatus.DONE },
                            inboxTasksCount = tasksNoDueDate.count { it.task.status != UiConstants.TaskStatus.DONE },
                            doneTasksCount = doneCount
                        )

                        if (currentTasks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .background(colors.cardSurfaceSubtle, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.RoundedTasks,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp),
                                            tint = colors.textMuted
                                        )
                                    }
                                    Text(
                                        text = if (quickFilter == TaskQuickFilter.COMPLETED) "No completed tasks yet" else "All tasks caught up!",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Tap + below to create a task",
                                        fontSize = 12.sp,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(currentTasks, key = { it.task.id }) { taskWithProject ->
                                    TaskCardItem(
                                        taskWithProject = taskWithProject,
                                        onStatusToggle = onTaskStatusChange,
                                        onClick = { onEditTask(taskWithProject) },
                                        onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                                        onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) },
                                        onDelete = { id -> mainViewModel.deleteTask(id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
