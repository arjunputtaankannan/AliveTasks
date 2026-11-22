package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.home.*
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    mainViewModel: MainViewModel,
    onNavigateToTab: (String) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onAddNewTask: () -> Unit,
    onAddNewTaskForProject: ((String) -> Unit)? = null,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    val colors = AppTheme.colors

    val habits by mainViewModel.habits.collectAsStateWithLifecycle()
    val todayTasks by mainViewModel.todayTasks.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val overdueTasks by mainViewModel.overdueTasks.collectAsStateWithLifecycle()
    val overcrossedTasks by mainViewModel.overcrossedTasks.collectAsStateWithLifecycle()
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val recentNotes by mainViewModel.recentNotes.collectAsStateWithLifecycle()

    var showAddHabitDialog by remember { mutableStateOf(false) }
    var showRescheduleGame by remember { mutableStateOf(false) }
    var selectedProjectForDetails by remember { mutableStateOf<ProjectWithStats?>(null) }

    val userName by mainViewModel.userName.collectAsStateWithLifecycle()
    val todayDate = remember { LocalDate.now() }
    val todayDateStr = remember(todayDate) { todayDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) }
    val displayDateStr = remember(todayDate) {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()).format(todayDate)
    }

    val greeting = remember(userName) {
        val hour = LocalTime.now().hour
        val time = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
        if (userName.isNotBlank()) "$time, $userName" else time
    }

    val allScheduledTodayTasks = remember(todayTasks, allTasks, todayDateStr) {
        (todayTasks + allTasks.filter { it.task.dueStartDate == todayDateStr }).distinctBy { it.task.id }
    }
    val todayCompletedTasks = remember(allScheduledTodayTasks) {
        allScheduledTodayTasks.count { it.task.status == UiConstants.TaskStatus.DONE }
    }
    val todayTotalTasks = allScheduledTodayTasks.size

    // Today's Focus strictly focuses on tasks scheduled for Today:
    val activeTodayTasks = remember(allScheduledTodayTasks) {
        allScheduledTodayTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }
    }

    // Inbox tasks needing attention (unassigned project, unscheduled due date, or sitting without action)
    val inboxAttentionTasks = remember(allTasks) {
        allTasks.filter {
            it.task.status != UiConstants.TaskStatus.DONE &&
            (it.task.dueStartDate.isNullOrBlank() || it.task.projectId == null)
        }.sortedWith(
            compareBy<TaskWithRelatedNames> {
                if (it.task.dueStartDate.isNullOrBlank() && it.task.projectId == null) 0
                else if (it.task.dueStartDate.isNullOrBlank()) 1
                else 2
            }.thenBy { it.task.createdTime }
        )
    }

    val habitsDoneToday = remember(habits, todayDateStr) {
        habits.count { it.lastCompletionDate == todayDateStr }
    }
    val bestHabitStreak = remember(habits) { habits.maxOfOrNull { it.streak } ?: 0 }

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "home_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = displayDateStr,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp
                        ),
                        color = colors.textSecondary
                    )
                }
                Row(modifier = Modifier.padding(start = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp), color = colors.circleButtonBackground, border = colors.circleButtonBorder,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenSearch)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Search, "Search all", tint = colors.circleButtonTint, modifier = Modifier.size(19.dp))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp), color = colors.circleButtonBackground, border = colors.circleButtonBorder,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).clickable { onNavigateToTab(MainViewModel.ENTITY_SETTINGS) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(ModernIcons.RoundedSettings, "Settings", tint = colors.circleButtonTint, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }

        item(key = "daily_summary") {
            DailySummaryCard(
                todayCompletedTasks = todayCompletedTasks,
                todayTotalTasks = todayTotalTasks,
                habitsDoneToday = habitsDoneToday,
                totalHabits = habits.size,
                overdueCount = overdueTasks.size,
                bestStreak = bestHabitStreak,
                onNavigateToTasks = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
            )
        }

        if (overdueTasks.isNotEmpty()) {
            item(key = "overdue_tasks") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NotesTokens.CardRadius),
                    color = if (colors.isDark) Color(0xFF2C1E20) else Color(0xFFFEF2F2),
                    border = BorderStroke(
                        1.dp,
                        if (colors.isDark) Color(0xFFEF4444).copy(alpha = 0.35f) else Color(0xFFFCA5A5).copy(alpha = 0.55f)
                    ),
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = ModernIcons.Zap,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${overdueTasks.size} overdue task${if (overdueTasks.size != 1) "s" else ""}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Tap to reschedule to today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showRescheduleGame = true }
                        ) {
                            Text(
                                "Reschedule",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.actionPillContent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (overcrossedTasks.isNotEmpty()) {
            item(key = "overcrossed_tasks") {
                OvercrossedTasksCard(
                    tasks = overcrossedTasks,
                    onRescheduleToday = { t -> mainViewModel.rescheduleTask(t.task.id, todayDateStr) },
                    onEdit = { t -> onEditTask(t) },
                    onDelete = { t -> mainViewModel.deleteTask(t.task.id) }
                )
            }
        }

        if (inboxAttentionTasks.isNotEmpty()) {
            item(key = "inbox_attention") {
                HomeInboxAttentionSection(
                    inboxTasks = inboxAttentionTasks,
                    onScheduleToday = { taskId -> mainViewModel.rescheduleTask(taskId, todayDateStr) },
                    onStatusToggle = { taskId, isDone -> mainViewModel.updateTaskStatus(taskId, isDone) },
                    onEditTask = { task -> onEditTask(task) },
                    onStartFocus = { task -> mainViewModel.setActiveFocusTask(task) }
                )
            }
        }

        item(key = "daily_habits") {
            HomeHabitsSection(
                habits = habits,
                todayDateStr = todayDateStr,
                onAddHabitClick = { showAddHabitDialog = true },
                onToggleCompletion = { habitId, isDone -> mainViewModel.updateHabitCompletionStatus(habitId, isDone) },
                onDeleteHabit = { habit -> mainViewModel.deleteHabit(habit) }
            )
        }

        item(key = "todays_focus") {
            HomeFocusTasksSection(
                activeTodayTasks = activeTodayTasks,
                onAddNewTask = onAddNewTask,
                onEditTask = onEditTask,
                onCheckTask = { taskId -> mainViewModel.updateTaskStatus(taskId, true) },
                onFocusTask = { task -> mainViewModel.setActiveFocusTask(task) },
                onViewAllTasks = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
            )
        }

        if (projectsWithStats.isNotEmpty()) {
            item(key = "active_projects") {
                HomeProjectsSection(
                    projectsWithStats = projectsWithStats,
                    onProjectClick = { item -> selectedProjectForDetails = item },
                    onSeeAllClick = { onNavigateToTab(MainViewModel.ENTITY_PROJECTS) }
                )
            }
        }

        if (recentNotes.isNotEmpty()) {
            item(key = "recent_notes") {
                HomeRecentNotesSection(
                    notes = recentNotes,
                    onNoteClick = onOpenNote,
                    onTogglePin = { noteId, isPinned -> mainViewModel.toggleNotePinned(noteId, isPinned) },
                    onSeeAllNotes = { onNavigateToTab(MainViewModel.ENTITY_NOTES) }
                )
            }
        }
    }

    // ── PROJECT DETAIL BOTTOM SHEET ────────────────────────────────────────
    if (selectedProjectForDetails != null) {
        val projectDetailNotes by mainViewModel.notes.collectAsStateWithLifecycle()
        ProjectDetailSheet(
            projectWithStats = selectedProjectForDetails!!,
            allTasks = allTasks,
            allNotes = projectDetailNotes,
            mainViewModel = mainViewModel,
            onDismiss = { selectedProjectForDetails = null },
            onTaskStatusChange = { taskId, isDone ->
                mainViewModel.updateTaskStatus(taskId, isDone)
            },
            onEditTask = { task ->
                selectedProjectForDetails = null
                onEditTask(task)
            },
            onAddTask = {
                val projId = selectedProjectForDetails?.project?.id
                selectedProjectForDetails = null
                if (projId != null && onAddNewTaskForProject != null) {
                    onAddNewTaskForProject(projId)
                } else {
                    onAddNewTask()
                }
            },
            onAddNote = {
                val projId = selectedProjectForDetails?.project?.id
                selectedProjectForDetails = null
                if (projId != null) {
                    mainViewModel.createNote("New Note", "", projectId = projId)
                    mainViewModel.selectEntityType(MainViewModel.ENTITY_NOTES)
                }
            },
            onOpenNote = { note ->
                selectedProjectForDetails = null
                onOpenNote(note)
            },
            onStartFocus = { task ->
                selectedProjectForDetails = null
                mainViewModel.setActiveFocusTask(task)
            },
            onToggleSubtask = { taskId, subtaskId ->
                mainViewModel.toggleSubtaskCompletion(taskId, subtaskId)
            },
            onViewInProjectsTab = {
                selectedProjectForDetails = null
                onNavigateToTab(MainViewModel.ENTITY_PROJECTS)
            }
        )
    }

    // ── RESCHEDULE GAME DIALOG ─────────────────────────────────────────────
    if (showRescheduleGame && overdueTasks.isNotEmpty()) {
        RescheduleGameDialog(
            overdueTasks = overdueTasks,
            todayDateStr = todayDateStr,
            onReschedule = { taskId, newDate ->
                mainViewModel.rescheduleTask(taskId, newDate)
            },
            onComplete = { taskId ->
                mainViewModel.updateTaskStatus(taskId, true)
            },
            onDelete = { taskId ->
                mainViewModel.deleteTask(taskId)
            },
            onDismiss = { showRescheduleGame = false }
        )
    }

    // ── ADD HABIT DIALOG ───────────────────────────────────────────────────
    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onConfirm = { habitName ->
                mainViewModel.insertHabit(habitName)
                showAddHabitDialog = false
            }
        )
    }
}
