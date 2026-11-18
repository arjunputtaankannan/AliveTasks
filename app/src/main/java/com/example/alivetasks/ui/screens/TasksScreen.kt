package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.screens.tasks.EisenhowerMatrixView
import com.example.alivetasks.ui.screens.tasks.TasksFilterBar
import com.example.alivetasks.ui.screens.tasks.TasksProjectFilterButton
import com.example.alivetasks.ui.screens.tasks.TasksSearchField
import com.example.alivetasks.ui.screens.tasks.TasksTabCard
import com.example.alivetasks.ui.screens.tasks.TasksViewMenu
import java.time.LocalDate

// Preserve existing references from other screens while the enums live with task UI.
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
    onAutoFocusHandled: () -> Unit = {}
) {
    val storedLayoutMode by mainViewModel.todosLayoutMode.collectAsStateWithLifecycle()
    val layoutMode = remember(storedLayoutMode) {
        runCatching { TasksLayoutMode.valueOf(storedLayoutMode) }.getOrDefault(TasksLayoutMode.LIST)
    }
    val quickFilterValue by mainViewModel.todosQuickFilter.collectAsStateWithLifecycle()
    val quickFilter = remember(quickFilterValue) {
        runCatching { TaskQuickFilter.valueOf(quickFilterValue) }.getOrDefault(TaskQuickFilter.ALL)
    }
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val todayTasks by mainViewModel.todayTasks.collectAsStateWithLifecycle()
    val upcomingTasks by mainViewModel.upcomingTasks.collectAsStateWithLifecycle()
    val inboxTasks by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val overdueTasks by mainViewModel.overdueTasks.collectAsStateWithLifecycle()

    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val matchingTasks = remember(allTasks, searchQuery, selectedProjectId) {
        allTasks.filter { matchesTaskFilters(it, selectedProjectId, searchQuery) }
    }
    val activeTasks = remember(matchingTasks) { matchingTasks.filterNot { it.task.status.equals(UiConstants.TaskStatus.DONE, true) } }
    val completedTasks = remember(matchingTasks) { matchingTasks.filter { it.task.status.equals(UiConstants.TaskStatus.DONE, true) } }
    val filteredTodayTasks = remember(todayTasks, selectedProjectId, searchQuery) {
        todayTasks.filter { !it.task.status.equals(UiConstants.TaskStatus.DONE, true) && matchesTaskFilters(it, selectedProjectId, searchQuery) }
    }
    val filteredUpcomingTasks = remember(upcomingTasks, selectedProjectId, searchQuery) {
        upcomingTasks.filter { !it.task.status.equals(UiConstants.TaskStatus.DONE, true) && matchesTaskFilters(it, selectedProjectId, searchQuery) }
    }
    val filteredInboxTasks = remember(inboxTasks, selectedProjectId, searchQuery) {
        inboxTasks.filter { !it.task.status.equals(UiConstants.TaskStatus.DONE, true) && matchesTaskFilters(it, selectedProjectId, searchQuery) }
    }
    val currentTasks = remember(quickFilter, activeTasks, completedTasks, filteredTodayTasks, filteredUpcomingTasks, filteredInboxTasks) {
        val base = when (quickFilter) {
            TaskQuickFilter.ALL -> activeTasks
            TaskQuickFilter.TODAY -> filteredTodayTasks
            TaskQuickFilter.UPCOMING -> filteredUpcomingTasks
            TaskQuickFilter.NO_DATE -> filteredInboxTasks
            TaskQuickFilter.COMPLETED -> completedTasks
        }
        base
    }
    val filteredOverdueTasks = remember(overdueTasks, selectedProjectId, searchQuery) {
        overdueTasks.filter { matchesTaskFilters(it, selectedProjectId, searchQuery) }
    }

    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) {
            onAutoFocusHandled()
            onAddTaskClicked()
        }
    }

    if (layoutMode == TasksLayoutMode.CALENDAR) {
        CalendarScreen(
            mainViewModel = mainViewModel,
            onAddNewTaskForDate = { date, time -> onAddNewTaskForDate?.invoke(date, time) ?: onAddTaskClicked() },
            onEditTask = onEditTask,
            onSwitchToTasksList = { mainViewModel.updateTodosLayoutMode(TasksLayoutMode.LIST.name) },
            onSwitchToTasksMatrix = { mainViewModel.updateTodosLayoutMode(TasksLayoutMode.EISENHOWER.name) }
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().background(NotesTokens.Background)
            .padding(horizontal = NotesTokens.Space20)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = NotesTokens.Space10, bottom = NotesTokens.Space10),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                Text(
                    if (layoutMode == TasksLayoutMode.EISENHOWER) "Task matrix" else "Tasks",
                    color = NotesTokens.TextPrimary,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp
                )
                Text(
                    "${activeTasks.size} active · ${completedTasks.size} done",
                    color = NotesTokens.TextTertiary,
                    fontSize = NotesTokens.Type12
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8), verticalAlignment = Alignment.CenterVertically) {
                TasksProjectFilterButton(projects, selectedProjectId) { selectedProjectId = it }
                TasksViewMenu(
                    currentMode = layoutMode,
                    onSelectMode = { mainViewModel.updateTodosLayoutMode(it.name) }
                )
            }
        }

        TasksSearchField(searchQuery, { searchQuery = it })
        Spacer(Modifier.height(NotesTokens.Space10))

        if (layoutMode == TasksLayoutMode.LIST) {
            TasksFilterBar(
                quickFilter = quickFilter,
                onSelectQuickFilter = { mainViewModel.updateTodosQuickFilter(it.name) },
                activeTasksCount = activeTasks.size,
                todayTasksCount = filteredTodayTasks.size,
                upcomingTasksCount = filteredUpcomingTasks.size,
                inboxTasksCount = filteredInboxTasks.size,
                doneTasksCount = completedTasks.size
            )
            Spacer(Modifier.height(NotesTokens.Space9))
        }

        if (layoutMode == TasksLayoutMode.LIST && quickFilter != TaskQuickFilter.COMPLETED && filteredOverdueTasks.isNotEmpty()) {
            OverdueTasksBanner(filteredOverdueTasks.size) { mainViewModel.rescheduleOverdueTasksToToday() }
            Spacer(Modifier.height(NotesTokens.Space8))
        }

        when (layoutMode) {
            TasksLayoutMode.LIST -> {
                if (currentTasks.isEmpty()) {
                    TasksEmptyState(quickFilter)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = NotesTokens.Space2, bottom = NotesTokens.Space110),
                        verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
                    ) {
                        items(currentTasks, key = { it.task.id }) { task ->
                            TasksTabCard(
                                item = task,
                                onStatusToggle = onTaskStatusChange,
                                onOpen = { onEditTask(task) },
                                onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                                onToggleSubtask = { taskId, subtaskId -> mainViewModel.toggleSubtaskCompletion(taskId, subtaskId) },
                                onDelete = { mainViewModel.deleteTask(it) }
                            )
                        }
                    }
                }
            }
            TasksLayoutMode.EISENHOWER -> {
                EisenhowerMatrixView(
                    allTasks = matchingTasks,
                    onStatusToggle = onTaskStatusChange,
                    onEditTask = onEditTask,
                    onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                    onToggleSubtask = { taskId, subtaskId -> mainViewModel.toggleSubtaskCompletion(taskId, subtaskId) },
                    onDeleteTask = { mainViewModel.deleteTask(it) },
                    onAddNewTaskForPriority = { priority, isToday ->
                        mainViewModel.createTask(
                            name = "New Task",
                            description = null,
                            startDate = if (isToday) LocalDate.now().toString() else null,
                            endDate = null,
                            projectId = selectedProjectId,
                            priority = priority
                        )
                    }
                )
            }
            TasksLayoutMode.CALENDAR -> Unit
        }
    }
}

@Composable
private fun OverdueTasksBanner(count: Int, onReschedule: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = NotesTokens.HealthBehind.copy(alpha = .12f),
        shape = RoundedCornerShape(NotesTokens.Space13),
        border = BorderStroke(NotesTokens.Space1, NotesTokens.HealthBehind.copy(alpha = .3f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space9),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
        ) {
            Icon(ModernIcons.Zap, null, tint = NotesTokens.HealthBehind, modifier = Modifier.size(NotesTokens.Space17))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space1)) {
                Text("$count overdue", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold)
                Text("Move overdue tasks to today", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
            }
            Surface(
                modifier = Modifier.background(NotesTokens.HealthBehind, RoundedCornerShape(NotesTokens.Space9)),
                color = NotesTokens.HealthBehind,
                shape = RoundedCornerShape(NotesTokens.Space9),
                onClick = onReschedule
            ) {
                Text("Reschedule", color = NotesTokens.Background, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space7))
            }
        }
    }
}

@Composable
private fun TasksEmptyState(filter: TaskQuickFilter) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            Surface(Modifier.size(NotesTokens.Space56), shape = CircleShape, color = NotesTokens.Surface) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(ModernIcons.RoundedTasks, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space24))
                }
            }
            Text(
                when (filter) {
                    TaskQuickFilter.COMPLETED -> "No completed tasks yet"
                    TaskQuickFilter.TODAY -> "Nothing due today"
                    TaskQuickFilter.UPCOMING -> "No upcoming tasks"
                    TaskQuickFilter.NO_DATE -> "Inbox is clear"
                    TaskQuickFilter.ALL -> "All tasks caught up"
                },
                color = NotesTokens.TextPrimary,
                fontSize = NotesTokens.Type15,
                fontWeight = FontWeight.SemiBold
            )
            Text("Use + below to add a task", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11)
        }
    }
}

private fun matchesTaskFilters(item: TaskWithRelatedNames, projectId: String?, queryValue: String): Boolean {
    if (projectId != null && item.task.projectId != projectId) return false
    val query = queryValue.trim()
    return query.isBlank() || item.task.taskName.contains(query, ignoreCase = true) ||
        item.task.taskDescription?.contains(query, ignoreCase = true) == true ||
        item.projectName?.contains(query, ignoreCase = true) == true
}
