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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.text.TextStyle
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
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import com.example.alivetasks.util.TaskNaturalLanguageParser
import kotlinx.coroutines.delay
import java.time.LocalDate

enum class TaskQuickFilter {
    ALL, TODAY, UPCOMING, NO_DATE, COMPLETED
}

enum class TasksLayoutMode {
    LIST, EISENHOWER, KANBAN, CALENDAR
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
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
                                imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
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

            // Real-Time Search Bar (Smoothly expands)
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
                            imageVector = Icons.Default.Search,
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
                                    imageVector = Icons.Default.Close,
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
                        // Handled above before Scaffold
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
                            // Unified Sleek Horizontal Filter Bar (Signature Capsule Style)
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Projects Dropdown Filter Pill
                                item {
                                    var projectMenuExpanded by remember { mutableStateOf(false) }
                                    val selectedProject = projects.find { it.id == selectedProjectIdFilter }

                                    Box {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selectedProject != null) colors.actionPillBackground else colors.secondaryPillBackground,
                                            border = if (selectedProject != null) null else colors.secondaryPillBorder,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { projectMenuExpanded = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (selectedProject != null) {
                                                    val projColor = selectedProject.colorHex?.let {
                                                        try { Color(android.graphics.Color.parseColor(it)) } catch (e: Exception) { colors.actionPillContent }
                                                    } ?: colors.actionPillContent
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .background(projColor, CircleShape)
                                                    )
                                                    Text(
                                                        text = selectedProject.name,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.actionPillContent,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Clear Project Filter",
                                                        tint = colors.actionPillContent,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clickable { selectedProjectIdFilter = null }
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = ModernIcons.RoundedFolder,
                                                        contentDescription = null,
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "All Projects",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.textSecondary
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDropDown,
                                                        contentDescription = null,
                                                        tint = colors.textMuted,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = projectMenuExpanded,
                                            onDismissRequest = { projectMenuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("All Projects", fontWeight = if (selectedProjectIdFilter == null) FontWeight.Bold else FontWeight.Normal) },
                                                leadingIcon = { Icon(ModernIcons.RoundedFolder, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                trailingIcon = if (selectedProjectIdFilter == null) {
                                                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                                                } else null,
                                                onClick = {
                                                    selectedProjectIdFilter = null
                                                    projectMenuExpanded = false
                                                }
                                            )

                                            if (projects.isNotEmpty()) {
                                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                                projects.forEach { proj ->
                                                    val projColor = proj.colorHex?.let {
                                                        try { Color(android.graphics.Color.parseColor(it)) } catch (e: Exception) { colors.textPrimary }
                                                    } ?: colors.textPrimary

                                                    DropdownMenuItem(
                                                        text = { Text(proj.name, fontWeight = if (selectedProjectIdFilter == proj.id) FontWeight.Bold else FontWeight.Normal) },
                                                        leadingIcon = {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(12.dp)
                                                                    .background(projColor, CircleShape)
                                                            )
                                                        },
                                                        trailingIcon = if (selectedProjectIdFilter == proj.id) {
                                                            { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                                                        } else null,
                                                        onClick = {
                                                            selectedProjectIdFilter = proj.id
                                                            projectMenuExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. Subtle Divider
                                item {
                                    Box(
                                        modifier = Modifier
                                            .height(20.dp)
                                            .width(1.dp)
                                            .background(colors.dividerColor)
                                    )
                                }

                                // 3. Status Filters: Active, Today, Upcoming, Inbox, Done
                                val filterPills = listOf(
                                    Triple(TaskQuickFilter.ALL, "Active", allTasks.count { it.task.status != UiConstants.TaskStatus.DONE }),
                                    Triple(TaskQuickFilter.TODAY, "Today", todayTasks.count { it.task.status != UiConstants.TaskStatus.DONE }),
                                    Triple(TaskQuickFilter.UPCOMING, "Upcoming", upcomingTasks.count { it.task.status != UiConstants.TaskStatus.DONE }),
                                    Triple(TaskQuickFilter.NO_DATE, "Inbox", tasksNoDueDate.count { it.task.status != UiConstants.TaskStatus.DONE }),
                                    Triple(TaskQuickFilter.COMPLETED, "Done", doneCount)
                                )

                                items(filterPills) { (filterType, label, count) ->
                                    val isSelected = quickFilter == filterType
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                                        border = if (isSelected) null else colors.secondaryPillBorder,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { mainViewModel.updateTodosQuickFilter(filterType.name) }
                                    ) {
                                        Text(
                                            text = "$label ($count)",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) colors.actionPillContent else colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
                                            text = "Type below or tap + to create a task",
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
                                    contentPadding = PaddingValues(bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

// -------------------------------------------------------------
// 3-DOT LAYOUT SWITCHER MENU (List, Eisenhower, Kanban)
// -------------------------------------------------------------
@Composable
private fun TasksViewMenu(
    currentMode: TasksLayoutMode,
    onSelectMode: (TasksLayoutMode) -> Unit
) {
    val colors = AppTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = CircleShape,
            color = colors.secondaryPillBackground,
            border = colors.secondaryPillBorder,
            modifier = Modifier
                .clip(CircleShape)
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = when (currentMode) {
                        TasksLayoutMode.LIST -> ModernIcons.RoundedTasks
                        TasksLayoutMode.EISENHOWER -> ModernIcons.Asterisk
                        TasksLayoutMode.KANBAN -> ModernIcons.RoundedFolder
                        TasksLayoutMode.CALENDAR -> ModernIcons.RoundedCalendar
                    },
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when (currentMode) {
                        TasksLayoutMode.LIST -> "List"
                        TasksLayoutMode.EISENHOWER -> "Matrix"
                        TasksLayoutMode.KANBAN -> "Kanban"
                        TasksLayoutMode.CALENDAR -> "Calendar"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Switch Layout",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("List View") },
                leadingIcon = {
                    Icon(
                        ModernIcons.RoundedTasks,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.LIST) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.LIST) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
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
                        ModernIcons.Asterisk,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.EISENHOWER) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.EISENHOWER) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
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
                        ModernIcons.RoundedFolder,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.KANBAN) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.KANBAN) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.KANBAN)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Calendar View") },
                leadingIcon = {
                    Icon(
                        ModernIcons.RoundedCalendar,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.CALENDAR) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.CALENDAR) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.CALENDAR)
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
        allTasks.filter { it.task.status == UiConstants.TaskStatus.NOT_STARTED || (it.task.status != UiConstants.TaskStatus.IN_PROGRESS && it.task.status != UiConstants.TaskStatus.DONE) }
    }
    val inProgressTasks = remember(allTasks) {
        allTasks.filter { it.task.status == UiConstants.TaskStatus.IN_PROGRESS }
    }
    val completedTasks = remember(allTasks) {
        allTasks.filter { it.task.status == UiConstants.TaskStatus.DONE }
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
    val colors = AppTheme.colors
    Surface(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = colors.cardBorder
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
                    shape = CircleShape,
                    color = badgeColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                        Text(
                            text = "${tasks.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.7f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(colors.cardSurfaceSubtle, CircleShape)
                        .clip(CircleShape)
                        .clickable(onClick = onAddTask),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ModernIcons.RoundedPlus,
                        contentDescription = "Add task to $title",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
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
                        fontSize = 12.sp,
                        color = colors.textMuted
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
    val colors = AppTheme.colors
    val task = taskWithProject.task
    val isDone = currentColumn == "Completed" || task.status == UiConstants.TaskStatus.DONE
    val todayStr = remember { LocalDate.now().toString() }
    val isOverdue = !isDone && !task.dueStartDate.isNullOrBlank() && task.dueStartDate < todayStr

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Task Title
            Text(
                text = task.taskName,
                fontSize = 13.sp,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                color = if (isDone) colors.textMuted else colors.textPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else null,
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
                    shape = CircleShape,
                    color = prioBg
                ) {
                    Text(
                        text = task.priority,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = prioColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                // Due Date Chip
                if (!task.dueStartDate.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = if (isOverdue) Color(0xFFEF4444).copy(alpha = 0.12f) else colors.cardSurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = if (isOverdue) Color(0xFFEF4444) else colors.textMuted,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = task.dueStartDate,
                                fontSize = 10.sp,
                                color = if (isOverdue) Color(0xFFEF4444) else colors.textSecondary
                            )
                        }
                    }
                }

                // Project Chip
                if (!taskWithProject.projectName.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedFolder,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = taskWithProject.projectName,
                                fontSize = 10.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Subtasks indicator
                if (task.totalSubtasksCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle
                    ) {
                        Text(
                            text = "${task.completedSubtasksCount}/${task.totalSubtasksCount} subtasks",
                            fontSize = 10.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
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
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, "In progress") }
                        ) {
                            Text("Start →", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, UiConstants.TaskStatus.DONE) }
                        ) {
                            Text("✓ Done", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                color = colors.actionPillContent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                    "In progress" -> {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, UiConstants.TaskStatus.NOT_STARTED) }
                        ) {
                            Text("← To Do", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, UiConstants.TaskStatus.DONE) }
                        ) {
                            Text("Done ✓", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                color = colors.actionPillContent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                    "Completed" -> {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, "In progress") }
                        ) {
                            Text("← Reopen", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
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
    onToggleSubtask: (String, String) -> Unit,
    onAddNewTaskForPriority: (priority: String, isToday: Boolean) -> Unit
) {
    val todayStr = remember { LocalDate.now().toString() }
    val activeTasks = remember(allTasks) { allTasks.filter { it.task.status != UiConstants.TaskStatus.DONE } }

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

    var selectedQuadrantFilter by remember { mutableStateOf<Int?>(null) }
    val colors = AppTheme.colors

    // Quadrant filter data
    data class QuadrantMeta(val idx: Int?, val label: String, val count: Int, val accent: Color?)
    val quadrantFilters = listOf(
        QuadrantMeta(null, "⚡ All", activeTasks.size, null),
        QuadrantMeta(1, "🔥 Do First", q1Tasks.size, Color(0xFFEF4444)),
        QuadrantMeta(2, "⭐ Schedule", q2Tasks.size, Color(0xFF6366F1)),
        QuadrantMeta(3, "⚡ Delegate", q3Tasks.size, Color(0xFFF59E0B)),
        QuadrantMeta(4, "📦 Backlog", q4Tasks.size, Color(0xFF64748B))
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Sleek horizontal quadrant switcher bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(quadrantFilters) { meta ->
                val isSelected = selectedQuadrantFilter == meta.idx
                val pillBorder = if (isSelected)
                    BorderStroke(1.dp, meta.accent?.copy(alpha = 0.5f) ?: Color.Transparent)
                else
                    colors.secondaryPillBorder
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) (meta.accent?.copy(alpha = 0.2f) ?: colors.actionPillBackground) else colors.secondaryPillBackground,
                    border = pillBorder,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectedQuadrantFilter = if (isSelected && meta.idx != null) null else meta.idx
                        }
                ) {
                    Text(
                        text = "${meta.label} (${meta.count})",
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) (meta.accent ?: colors.actionPillContent) else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 1) {
                item {
                    EisenhowerQuadrantCard(
                        emoji = "🔥",
                        title = "Do First",
                        subtitle = "Urgent & Important",
                        accentColor = Color(0xFFEF4444),
                        tasks = q1Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("High", true) }
                    )
                }
            }
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 2) {
                item {
                    EisenhowerQuadrantCard(
                        emoji = "⭐",
                        title = "Schedule",
                        subtitle = "Important, Not Urgent",
                        accentColor = MaterialTheme.colorScheme.primary,
                        tasks = q2Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("High", false) }
                    )
                }
            }
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 3) {
                item {
                    EisenhowerQuadrantCard(
                        emoji = "⚡",
                        title = "Delegate / Quick",
                        subtitle = "Urgent, Not Important",
                        accentColor = Color(0xFFF59E0B),
                        tasks = q3Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("Low", true) }
                    )
                }
            }
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 4) {
                item {
                    EisenhowerQuadrantCard(
                        emoji = "📦",
                        title = "Backlog",
                        subtitle = "Not Urgent, Not Important",
                        accentColor = Color(0xFF64748B),
                        tasks = q4Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("Low", false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EisenhowerQuadrantCard(
    emoji: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    tasks: List<TaskWithRelatedNames>,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onAdd: () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = colors.textMuted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${tasks.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(colors.cardSurfaceSubtle, CircleShape)
                            .clip(CircleShape)
                            .clickable(onClick = onAdd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedPlus,
                            contentDescription = "Add to quadrant",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (tasks.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🎉 All caught up in this quadrant!",
                            fontSize = 12.sp,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tasks.forEach { taskItem ->
                        TaskCardItem(
                            taskWithProject = taskItem,
                            onStatusToggle = onStatusToggle,
                            onClick = { onEditTask(taskItem) },
                            onStartFocus = onStartFocus,
                            onToggleSubtask = onToggleSubtask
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
    val colors = AppTheme.colors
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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = if (quickAddText.isNotBlank()) BorderStroke(1.dp, colors.actionPillBackground) else colors.cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = ModernIcons.RoundedPlus,
                    contentDescription = null,
                    tint = if (quickAddText.isNotBlank()) colors.textPrimary else colors.textMuted,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(18.dp)
                )

                TextField(
                    value = quickAddText,
                    onValueChange = { quickAddText = it },
                    placeholder = {
                        Text(
                            "Add a task... (e.g. Call client tomorrow p1 #Work)",
                            fontSize = 13.sp,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.textPrimary
                    ),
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
                        .weight(1f)
                        .focusRequester(focusRequester)
                )

                AnimatedVisibility(
                    visible = quickAddText.isNotBlank(),
                    enter = fadeIn(animationSpec = tween(100)) + scaleIn(initialScale = 0.6f, animationSpec = tween(100)),
                    exit = fadeOut(animationSpec = tween(80)) + scaleOut(targetScale = 0.6f, animationSpec = tween(80)),
                    modifier = Modifier.clip(CircleShape)
                ) {
                    FilledIconButton(
                        onClick = submitTask,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = colors.actionPillBackground,
                            contentColor = colors.actionPillContent
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Submit task",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // NLP Smart Parsed Attributes Preview
            if (quickAddText.isNotBlank() && (nlpResult.dueDate != null || nlpResult.priority != null || nlpResult.projectId != null || nlpResult.reminderTimeMillis != null)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    nlpResult.dueDate?.let { due ->
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder
                        ) {
                            Text(
                                text = "📅 $due",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    nlpResult.priority?.let { prio ->
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder
                        ) {
                            Text(
                                text = "🚩 $prio",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    nlpResult.projectId?.let { pId ->
                        val pName = projects.find { it.id == pId }?.name ?: "Project"
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder
                        ) {
                            Text(
                                text = "📁 $pName",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}


