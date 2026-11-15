package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.alivetasks.ui.screens.notes.FullScreenNoteEditor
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
    var activeReadNote by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var selectedProjectForDetails by remember { mutableStateOf<ProjectWithStats?>(null) }

    val userName by mainViewModel.userName.collectAsStateWithLifecycle()
    val todayDate = remember { LocalDate.now() }
    val todayDateStr = remember(todayDate) { todayDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) }
    val displayDateStr = remember(todayDate) {
        DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()).format(todayDate)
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
    val todayCompletedTasks by derivedStateOf {
        allScheduledTodayTasks.count { it.task.status == UiConstants.TaskStatus.DONE }
    }
    val todayTotalTasks by derivedStateOf { allScheduledTodayTasks.size }

    // Today's Focus strictly focuses on tasks scheduled for Today:
    val activeTodayTasks by derivedStateOf {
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

    LaunchedEffect(activeReadNote) {
        mainViewModel.setTabFullscreenOpen(activeReadNote != null)
    }

    if (activeReadNote != null) {
        val projectsList = remember(projectsWithStats) { projectsWithStats.map { it.project } }
        FullScreenNoteEditor(
            noteToEdit = activeReadNote,
            projects = projectsList,
            allTasks = allTasks,
            mainViewModel = mainViewModel,
            onBack = {
                activeReadNote = null
                mainViewModel.setTabFullscreenOpen(false)
            },
            onSave = { title, content, projId, taskId, colorHex, isPinned, reminderTimeMillis, reminderMode, isEncrypted ->
                if (activeReadNote != null) {
                    mainViewModel.updateNote(
                        activeReadNote!!.note.copy(
                            title = title,
                            content = content,
                            projectId = projId,
                            taskId = taskId,
                            colorHex = colorHex,
                            isPinned = isPinned,
                            reminderTimeMillis = reminderTimeMillis,
                            reminderMode = reminderMode,
                            isEncrypted = isEncrypted
                        )
                    )
                }
                activeReadNote = null
                mainViewModel.setTabFullscreenOpen(false)
            },
            onDelete = { noteId ->
                mainViewModel.deleteNote(noteId)
                activeReadNote = null
                mainViewModel.setTabFullscreenOpen(false)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // ── EDITORIAL HEADER ──────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = displayDateStr,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp
                    ),
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 3.dp)
            ) {
                // Settings Circular Button
                Surface(
                    shape = CircleShape,
                    color = colors.circleButtonBackground,
                    border = colors.circleButtonBorder,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onNavigateToTab(MainViewModel.ENTITY_SETTINGS) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.RoundedSettings,
                            contentDescription = "Settings",
                            tint = colors.circleButtonTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // ── HERO PROGRESS CARD ─────────────────────────────────────────────
        DailySummaryCard(
            todayCompletedTasks = todayCompletedTasks,
            todayTotalTasks = todayTotalTasks,
            habitsDoneToday = habitsDoneToday,
            totalHabits = habits.size,
            overdueCount = overdueTasks.size,
            bestStreak = bestHabitStreak,
            onNavigateToTasks = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
        )

        // ── OVERDUE BANNER ─────────────────────────────────────────────────
        if (overdueTasks.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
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
                        Column {
                            Text(
                                "${overdueTasks.size} overdue task${if (overdueTasks.size != 1) "s" else ""}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                            )
                            Text(
                                "Tap to reschedule to today",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showRescheduleGame = true }
                    ) {
                        Text(
                            "Reschedule",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // ── OVERCROSSED TASKS (Rescheduled >3 Times) ───────────────────────
        if (overcrossedTasks.isNotEmpty()) {
            OvercrossedTasksCard(
                tasks = overcrossedTasks,
                onRescheduleToday = { t -> mainViewModel.rescheduleTask(t.task.id, todayDateStr) },
                onEdit = { t -> onEditTask(t) },
                onDelete = { t -> mainViewModel.deleteTask(t.task.id) }
            )
        }

        // ── INBOX • NEEDS ATTENTION (Config & Setup Section) ───────────────
        if (inboxAttentionTasks.isNotEmpty()) {
            HomeInboxAttentionSection(
                inboxTasks = inboxAttentionTasks,
                onScheduleToday = { taskId -> mainViewModel.rescheduleTask(taskId, todayDateStr) },
                onStatusToggle = { taskId, isDone -> mainViewModel.updateTaskStatus(taskId, isDone) },
                onEditTask = { task -> onEditTask(task) },
                onStartFocus = { task -> mainViewModel.setActiveFocusTask(task) }
            )
        }

        // ── DAILY HABITS ───────────────────────────────────────────────────
        HomeHabitsSection(
            habits = habits,
            todayDateStr = todayDateStr,
            onAddHabitClick = { showAddHabitDialog = true },
            onToggleCompletion = { habitId, isDone ->
                mainViewModel.updateHabitCompletionStatus(habitId, isDone)
            },
            onDeleteHabit = { habit ->
                mainViewModel.deleteHabit(habit)
            }
        )

        // ── TODAY'S FOCUS ──────────────────────────────────────────────────
        HomeFocusTasksSection(
            activeTodayTasks = activeTodayTasks,
            todayDate = todayDate,
            todayDateStr = todayDateStr,
            onAddNewTask = onAddNewTask,
            onEditTask = onEditTask,
            onCheckTask = { taskId -> mainViewModel.updateTaskStatus(taskId, true) },
            onFocusTask = { task -> mainViewModel.setActiveFocusTask(task) },
            onViewAllTasks = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
        )

        // ── ACTIVE PROJECTS ────────────────────────────────────────────────
        HomeProjectsSection(
            projectsWithStats = projectsWithStats,
            onProjectClick = { item -> selectedProjectForDetails = item },
            onSeeAllClick = { onNavigateToTab(MainViewModel.ENTITY_PROJECTS) }
        )

        // ── RECENT NOTES ───────────────────────────────────────────────────
        HomeRecentNotesSection(
            notes = recentNotes,
            onNoteClick = { note -> activeReadNote = note },
            onTogglePin = { noteId, isPinned -> mainViewModel.toggleNotePinned(noteId, isPinned) },
            onSeeAllNotes = { onNavigateToTab(MainViewModel.ENTITY_NOTES) }
        )

        Spacer(modifier = Modifier.height(110.dp))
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
                activeReadNote = note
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
