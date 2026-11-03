package com.example.alivetasks.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// -------------------------------------------------------------
// DASHED BORDER EXTENSION is reused from NotesScreen in this package
// -------------------------------------------------------------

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

    val habits            by mainViewModel.habits.collectAsStateWithLifecycle()
    val todayTasks        by mainViewModel.todayTasks.collectAsStateWithLifecycle()
    val allTasks          by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val overdueTasks      by mainViewModel.overdueTasks.collectAsStateWithLifecycle()
    val overcrossedTasks  by mainViewModel.overcrossedTasks.collectAsStateWithLifecycle()
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val notes             by mainViewModel.notes.collectAsStateWithLifecycle()

    var showAddHabitDialog        by remember { mutableStateOf(false) }
    var showRescheduleGame        by remember { mutableStateOf(false) }
    var activeReadNote            by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var selectedProjectForDetails by remember { mutableStateOf<ProjectWithStats?>(null) }
    var isFocusExpanded           by remember { mutableStateOf(false) }
    val coroutineScope            = rememberCoroutineScope()

    val userName       by mainViewModel.userName.collectAsStateWithLifecycle()
    val todayDate      = remember { LocalDate.now() }
    val todayDateStr   = remember(todayDate) { todayDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) }
    val displayDateStr = remember(todayDate) {
        DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()).format(todayDate)
    }

    val greeting = remember(userName) {
        val hour = LocalTime.now().hour
        val time = when (hour) {
            in 5..11  -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else      -> "Good night"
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
    // (Overdue tasks are handled via the Reschedule game action & banner)
    val activeTodayTasks by derivedStateOf {
        allScheduledTodayTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }
    }

    val habitsDoneToday = remember(habits, todayDateStr) {
        habits.count { it.lastCompletionDate == todayDateStr }
    }
    val bestHabitStreak = remember(habits) { habits.maxOfOrNull { it.streak } ?: 0 }

    LaunchedEffect(activeReadNote) {
        mainViewModel.setNoteEditorOpen(activeReadNote != null)
    }

    if (activeReadNote != null) {
        val projectsList = remember(projectsWithStats) { projectsWithStats.map { it.project } }
        FullScreenNoteEditor(
            noteToEdit = activeReadNote,
            projects = projectsList,
            allTasks = allTasks,
            onBack = {
                activeReadNote = null
                mainViewModel.setNoteEditorOpen(false)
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
                mainViewModel.setNoteEditorOpen(false)
            },
            onDelete = { noteId ->
                mainViewModel.deleteNote(noteId)
                activeReadNote = null
                mainViewModel.setNoteEditorOpen(false)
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

        // ── EDITORIAL HEADER (Matches Notes Tab & Reference Design) ───────────
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = greeting,
                    style    = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight    = FontWeight.Bold,
                        fontSize      = 28.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color    = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text  = displayDateStr,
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
                // Settings Circular Button (Matches Back, Pin, Overflow buttons in Notes tab)
                Surface(
                    shape    = CircleShape,
                    color    = colors.circleButtonBackground,
                    border   = colors.circleButtonBorder,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onNavigateToTab(MainViewModel.ENTITY_SETTINGS) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.RoundedSettings,
                            contentDescription = "Settings",
                            tint     = colors.circleButtonTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // ── HERO PROGRESS CARD (Clean Crisp Surface, Inverted Arc & Pill) ───────
        DailySummaryCard(
            todayCompletedTasks = todayCompletedTasks,
            todayTotalTasks     = todayTotalTasks,
            habitsDoneToday     = habitsDoneToday,
            totalHabits         = habits.size,
            overdueCount        = overdueTasks.size,
            bestStreak          = bestHabitStreak,
            onNavigateToTasks   = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
        )

        // ── OVERDUE BANNER (Alert Card matching Design Language) ───────────────
        if (overdueTasks.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(20.dp),
                color    = if (colors.isDark) Color(0xFF2C1E20) else Color(0xFFFEF2F2),
                border   = BorderStroke(
                    1.dp,
                    if (colors.isDark) Color(0xFFEF4444).copy(alpha = 0.35f) else Color(0xFFFCA5A5).copy(alpha = 0.55f)
                ),
                shadowElevation = if (colors.isDark) 0.dp else 1.dp
            ) {
                Row(
                    modifier  = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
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
                        shape    = RoundedCornerShape(14.dp),
                        color    = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showRescheduleGame = true }
                    ) {
                        Text(
                            "Reschedule",
                            fontSize   = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color      = colors.actionPillContent,
                            modifier   = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // ── OVERCROSSED TASKS (Rescheduled >3 Times) ───────────────────────────
        if (overcrossedTasks.isNotEmpty()) {
            OvercrossedTasksCard(
                tasks = overcrossedTasks,
                onRescheduleToday = { t -> mainViewModel.rescheduleTask(t.task.id, todayDateStr) },
                onEdit = { t -> onEditTask(t) },
                onDelete = { t -> mainViewModel.deleteTask(t.task.id) }
            )
        }

        // ── DAILY HABITS (Editorial Cards with Flame Badges & Open Slot) ───────
        var selectedHabit by remember { mutableStateOf<Habit?>(null) }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Section Header
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Daily Habits",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        color = colors.textPrimary
                    )
                    if (habits.isNotEmpty()) {
                        val allDone = habitsDoneToday == habits.size
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (allDone)
                                Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                            else colors.cardSurfaceSubtle
                        ) {
                            Text(
                                "$habitsDoneToday/${habits.size}",
                                style    = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color    = if (allDone) Color(0xFF10B981) else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Add Habit Capsule Button (Signature Action Pill)
                Surface(
                    shape    = RoundedCornerShape(14.dp),
                    color    = colors.actionPillBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showAddHabitDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(ModernIcons.Sparkle, null, tint = colors.actionPillContent, modifier = Modifier.size(13.dp))
                        Text(
                            "Add",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.actionPillContent
                        )
                    }
                }
            }

            if (habits.isEmpty()) {
                HomeDashedOpenSlotCard(
                    label = "Open slot, tap to build a habit",
                    onClick = { showAddHabitDialog = true }
                )
            } else {
                val sortedHabits = remember(habits, todayDateStr) {
                    habits.sortedBy { if (it.lastCompletionDate == todayDateStr) 1 else 0 }
                }

                val gridRows = if (sortedHabits.size <= 1) 1 else 2
                val gridHeight = if (sortedHabits.size <= 1) 122.dp else 252.dp
                val cardsPerPage = if (gridRows == 1) 2 else 4
                val pageCount = remember(sortedHabits.size, cardsPerPage) {
                    (sortedHabits.size + cardsPerPage - 1) / cardsPerPage
                }
                val habitGridState = rememberLazyGridState()

                val currentPage by remember {
                    derivedStateOf {
                        val visibleItems = habitGridState.layoutInfo.visibleItemsInfo
                        if (visibleItems.isEmpty()) 0
                        else {
                            val firstItem = visibleItems.first().index
                            val lastItem = visibleItems.last().index
                            val midItem = (firstItem + lastItem) / 2
                            (midItem / cardsPerPage).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                        }
                    }
                }

                LazyHorizontalGrid(
                    state                 = habitGridState,
                    rows                  = GridCells.Fixed(gridRows),
                    modifier              = Modifier.fillMaxWidth().height(gridHeight),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement   = Arrangement.spacedBy(10.dp),
                    contentPadding        = PaddingValues(horizontal = 0.dp)
                ) {
                    items(sortedHabits, key = { it.id }) { habit ->
                        val isDone = habit.lastCompletionDate == todayDateStr
                        HabitCompactCard(
                            habit    = habit,
                            isDone   = isDone,
                            todayStr = todayDateStr,
                            onCheck  = { mainViewModel.updateHabitCompletionStatus(habit.id, !isDone) },
                            onDetail = { selectedHabit = habit }
                        )
                    }
                }

                if (pageCount > 1) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (page in 0 until pageCount) {
                                val isSelected = page == currentPage
                                val dashWidth by animateDpAsState(
                                    targetValue = if (isSelected) 18.dp else 6.dp,
                                    label = "habit_dash_width"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(dashWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) colors.textPrimary else colors.dividerColor
                                        )
                                        .clickable {
                                            coroutineScope.launch {
                                                habitGridState.animateScrollToItem(page * cardsPerPage)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Habit Detail Sheet
        if (selectedHabit != null) {
            HabitDetailSheet(
                habit      = selectedHabit!!,
                todayStr   = todayDateStr,
                onDismiss  = { selectedHabit = null },
                onToggle   = { h, done ->
                    mainViewModel.updateHabitCompletionStatus(h.id, done)
                    selectedHabit = habits.find { it.id == h.id }
                },
                onDelete   = { h ->
                    mainViewModel.deleteHabit(h)
                    selectedHabit = null
                }
            )
        }

        // Project Detail Bottom Sheet (Shows project tasks and notes directly on Home)
        if (selectedProjectForDetails != null) {
            ProjectDetailSheet(
                projectWithStats    = selectedProjectForDetails!!,
                allTasks            = allTasks,
                allNotes            = notes,
                onDismiss           = { selectedProjectForDetails = null },
                onTaskStatusChange  = { taskId, isDone ->
                    mainViewModel.updateTaskStatus(taskId, isDone)
                },
                onEditTask          = { task ->
                    selectedProjectForDetails = null
                    onEditTask(task)
                },
                onAddTask           = {
                    val projId = selectedProjectForDetails?.project?.id
                    selectedProjectForDetails = null
                    if (projId != null && onAddNewTaskForProject != null) {
                        onAddNewTaskForProject(projId)
                    } else {
                        onAddNewTask()
                    }
                },
                onOpenNote          = { note ->
                    selectedProjectForDetails = null
                    activeReadNote = note
                },
                onStartFocus        = { task ->
                    selectedProjectForDetails = null
                    mainViewModel.setActiveFocusTask(task)
                },
                onToggleSubtask     = { taskId, subtaskId ->
                    mainViewModel.toggleSubtaskCompletion(taskId, subtaskId)
                },
                onViewInProjectsTab = {
                    selectedProjectForDetails = null
                    onNavigateToTab(MainViewModel.ENTITY_PROJECTS)
                }
            )
        }

        // Reschedule Game Dialog (Interactive Swipe/Action Queue for Overdue Tasks)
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

        // ── TODAY'S FOCUS (Timeline-styled Cards from Reference Mockup) ─────────
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title       = "Today's Focus",
                actionLabel = "View all",
                onAction    = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
            )

            if (activeTodayTasks.isEmpty()) {
                HomeDashedOpenSlotCard(
                    label = "Open slot, tap to add a focus task",
                    onClick = onAddNewTask
                )
            } else {
                val displayedFocusTasks = if (isFocusExpanded) activeTodayTasks else activeTodayTasks.take(5)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedFocusTasks.forEach { taskWithRelated ->
                        HomeFocusTaskCard(
                            task         = taskWithRelated,
                            todayDate    = todayDate,
                            todayDateStr = todayDateStr,
                            onCheck      = { mainViewModel.updateTaskStatus(taskWithRelated.task.id, true) },
                            onClick      = { onEditTask(taskWithRelated) },
                            onFocus      = { mainViewModel.setActiveFocusTask(taskWithRelated) }
                        )
                    }

                    if (activeTodayTasks.size > 5) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { isFocusExpanded = !isFocusExpanded },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFocusExpanded) "Show less" else "+${activeTodayTasks.size - 5} more tasks",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── ACTIVE PROJECTS (2-Row Horizontal Grid with Pagination Matching Habits) ─
        if (projectsWithStats.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title       = "Active Projects",
                    actionLabel = "See all",
                    onAction    = { onNavigateToTab(MainViewModel.ENTITY_PROJECTS) }
                )

                val projGridRows = if (projectsWithStats.size <= 1) 1 else 2
                val projGridHeight = if (projGridRows == 1) 86.dp else 182.dp
                val projCardsPerPage = if (projGridRows == 1) 2 else 4
                val projPageCount = remember(projectsWithStats.size, projCardsPerPage) {
                    (projectsWithStats.size + projCardsPerPage - 1) / projCardsPerPage
                }
                val projGridState = rememberLazyGridState()

                val currentProjPage by remember {
                    derivedStateOf {
                        val visibleItems = projGridState.layoutInfo.visibleItemsInfo
                        if (visibleItems.isEmpty()) 0
                        else {
                            val firstItem = visibleItems.first().index
                            val lastItem = visibleItems.last().index
                            val midItem = (firstItem + lastItem) / 2
                            (midItem / projCardsPerPage).coerceIn(0, (projPageCount - 1).coerceAtLeast(0))
                        }
                    }
                }

                LazyHorizontalGrid(
                    state                 = projGridState,
                    rows                  = GridCells.Fixed(projGridRows),
                    modifier              = Modifier.fillMaxWidth().height(projGridHeight),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement   = Arrangement.spacedBy(10.dp),
                    contentPadding        = PaddingValues(horizontal = 0.dp)
                ) {
                    items(projectsWithStats, key = { it.project.id }) { item ->
                        ProjectMiniCard(item = item) {
                            selectedProjectForDetails = item
                        }
                    }
                }

                if (projPageCount > 1) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (page in 0 until projPageCount) {
                                val isSelected = page == currentProjPage
                                val dashWidth by animateDpAsState(
                                    targetValue = if (isSelected) 18.dp else 6.dp,
                                    label = "project_dash_width"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(dashWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) colors.textPrimary else colors.dividerColor
                                        )
                                        .clickable {
                                            coroutineScope.launch {
                                                projGridState.animateScrollToItem(page * projCardsPerPage)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── RECENT NOTES ────────────────────────────────────────────────────────
        if (notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title       = "Recent Notes",
                    actionLabel = "All notes",
                    onAction    = { onNavigateToTab(MainViewModel.ENTITY_NOTES) }
                )
                val previewNotes = notes.take(4)
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val leftNotes  = previewNotes.filterIndexed { i, _ -> i % 2 == 0 }
                    val rightNotes = previewNotes.filterIndexed { i, _ -> i % 2 != 0 }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        leftNotes.forEach { n ->
                            NoteCardItem(
                                noteWithRelated = n,
                                onTogglePin     = { id, p -> mainViewModel.toggleNotePinned(id, p) },
                                onClick         = { activeReadNote = n }
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rightNotes.forEach { n ->
                            NoteCardItem(
                                noteWithRelated = n,
                                onTogglePin     = { id, p -> mainViewModel.toggleNotePinned(id, p) },
                                onClick         = { activeReadNote = n }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    // ── ADD HABIT DIALOG ────────────────────────────────────────────────────────
    if (showAddHabitDialog) {
        var habitName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            title = {
                Text(
                    "New Daily Habit",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = habitName, onValueChange = { habitName = it },
                    label      = { Text("Habit name") },
                    singleLine = true,
                    shape      = RoundedCornerShape(14.dp),
                    colors     = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = colors.actionPillBackground,
                        unfocusedBorderColor = colors.textMuted.copy(alpha = 0.25f),
                        focusedTextColor     = colors.textPrimary,
                        unfocusedTextColor   = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Surface(
                    shape    = RoundedCornerShape(14.dp),
                    color    = colors.actionPillBackground,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable {
                        if (habitName.isNotBlank()) {
                            mainViewModel.insertHabit(habitName.trim())
                            showAddHabitDialog = false
                        }
                    }
                ) {
                    Text(
                        "Start Habit",
                        fontWeight = FontWeight.Bold,
                        color      = colors.actionPillContent,
                        modifier   = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.cardBackground,
            shape          = RoundedCornerShape(22.dp)
        )
    }
}

// ══════════════════════════════════════════════════════════════════
// HERO DAILY SUMMARY CARD
// ══════════════════════════════════════════════════════════════════
@Composable
private fun DailySummaryCard(
    todayCompletedTasks: Int,
    todayTotalTasks: Int,
    habitsDoneToday: Int,
    totalHabits: Int,
    overdueCount: Int,
    bestStreak: Int,
    onNavigateToTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    val totalItems   = todayTotalTasks + totalHabits
    val completed    = todayCompletedTasks + habitsDoneToday
    val progress     = if (totalItems > 0) (completed.toFloat() / totalItems).coerceIn(0f, 1f) else 1f

    val animProg by animateFloatAsState(
        targetValue   = progress,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label         = "heroProgress"
    )
    val pct = (animProg * 100).toInt()

    val arcFg    = colors.actionPillBackground
    val arcTrack = colors.cardSurfaceSubtle

    val (motiveTitle, motiveBody) = when {
        totalItems == 0  -> "Nothing scheduled" to "Enjoy your free time"
        pct == 100       -> "Perfect score!" to "Every task done today"
        pct >= 70        -> "Almost there!" to "Finish strong today"
        pct >= 40        -> "In good flow" to "Making steady progress"
        else             -> "Let's get going" to "Your day is waiting"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(24.dp),
        color    = colors.cardBackground,
        border   = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Top Row: Progress Arc (Left) + Text & Action Pill (Right)
            Row(
                modifier          = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Arc Ring
                Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw    = 9.dp.toPx()
                        val inset = sw / 2f
                        val sz    = Size(size.width - sw, size.height - sw)
                        drawArc(arcTrack, -90f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                        if (animProg > 0f) drawArc(arcFg, -90f, 360f * animProg, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$pct%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight    = FontWeight.ExtraBold,
                                fontSize      = 22.sp,
                                letterSpacing = (-1).sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            "done",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = colors.textMuted
                        )
                    }
                }

                // Motivation Text + Action Capsule Button
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        motiveTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight    = FontWeight.Bold,
                            fontSize      = 17.5.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        motiveBody,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape    = RoundedCornerShape(20.dp),
                        color    = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigateToTasks() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.5.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(ModernIcons.RoundedTasks, null, tint = colors.actionPillContent, modifier = Modifier.size(13.dp))
                            Text(
                                "$todayCompletedTasks/$todayTotalTasks tasks",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.actionPillContent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.dividerColor)
            Spacer(modifier = Modifier.height(14.dp))

            // Bottom 3 Stat Chips
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    modifier = Modifier.weight(1f),
                    label    = "Habits",
                    value    = "$habitsDoneToday/$totalHabits",
                    icon     = ModernIcons.RoundedFlame,
                    iconTint = Color(0xFFF59E0B)
                )
                StatChip(
                    modifier = Modifier.weight(1f),
                    label    = "Streak",
                    value    = "${bestStreak}d",
                    icon     = ModernIcons.Asterisk,
                    iconTint = Color(0xFF10B981)
                )
                StatChip(
                    modifier = Modifier.weight(1f),
                    label    = "Overdue",
                    value    = if (overdueCount > 0) "$overdueCount" else "0",
                    icon     = ModernIcons.Zap,
                    iconTint = if (overdueCount > 0) Color(0xFFEF4444) else colors.textMuted
                )
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// HOME FOCUS TASK CARD (Timeline / Reference Card Style)
// ══════════════════════════════════════════════════════════════════
@Composable
private fun HomeFocusTaskCard(
    task        : TaskWithRelatedNames,
    todayDate   : LocalDate,
    todayDateStr: String,
    onCheck     : () -> Unit,
    onClick     : () -> Unit,
    onFocus     : () -> Unit
) {
    val colors = AppTheme.colors
    val t      = task.task

    val priorityColor = when (t.priority) {
        "High", "Must Do"     -> Color(0xFFEF4444)
        "Medium", "Should Do" -> Color(0xFFF59E0B)
        "Low", "Nice to Do"   -> Color(0xFF10B981)
        else                  -> colors.textMuted
    }

    val isOverdue = remember(t.dueStartDate, todayDateStr, t.status) {
        t.status != UiConstants.TaskStatus.DONE && !t.dueStartDate.isNullOrBlank() && t.dueStartDate < todayDateStr
    }

    val timelineText = remember(t.dueStartDate, t.dueEndDate, t.startTime, t.endTime, todayDate) {
        formatTaskTimeline(t.dueStartDate, t.dueEndDate, t.startTime, t.endTime, todayDate)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Main Row: Icon container + Title & details + Focus Target button & Check button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Circle Icon Container
                Surface(
                    shape = CircleShape,
                    color = colors.cardSurfaceSubtle,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.RoundedTasks,
                            contentDescription = null,
                            tint = priorityColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Task Name & Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t.taskName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        !t.taskDescription.isNullOrBlank() -> t.taskDescription
                        task.projectName != null           -> task.projectName
                        else                              -> "Scheduled for today"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick Focus Action (FocusTarget bullseye icon)
                Surface(
                    shape = CircleShape,
                    color = colors.circleButtonBackground,
                    border = colors.circleButtonBorder,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onFocus() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.FocusTarget,
                            contentDescription = "Start Focus Mode",
                            tint = colors.circleButtonTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Quick Check Complete Action
                Surface(
                    shape = CircleShape,
                    color = colors.circleButtonBackground,
                    border = colors.circleButtonBorder,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onCheck() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.Check,
                            contentDescription = "Complete",
                            tint = colors.circleButtonTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Badges row: Timeline Chip (1st), Project Tag (2nd) — Priority shown via circle color
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Timeline / Due Date / Date Range Chip (First)
                if (timelineText != null) {
                    val overdueBg = if (colors.isDark) Color(0xFF2C1E20) else Color(0xFFFEF2F2)
                    val overdueBorder = BorderStroke(
                        1.dp,
                        if (colors.isDark) Color(0xFFEF4444).copy(alpha = 0.30f) else Color(0xFFFECACA)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOverdue) overdueBg else colors.cardSurfaceSubtle,
                        border = if (isOverdue) overdueBorder else colors.cardBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOverdue) ModernIcons.Zap else ModernIcons.RoundedCalendar,
                                contentDescription = null,
                                tint = if (isOverdue) Color(0xFFEF4444) else colors.textSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = timelineText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = if (isOverdue) Color(0xFFEF4444) else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2. Project Tag Chip (Second)
                if (task.projectName != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.cardBorder
                    ) {
                        Text(
                            text = "📁 ${task.projectName}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TIMELINE & DATE FORMATTER HELPERS FOR HOME TASK CARDS
// -------------------------------------------------------------
private fun formatTaskTimeline(
    startDateStr: String?,
    endDateStr  : String?,
    startTimeStr: String?,
    endTimeStr  : String?,
    today       : LocalDate
): String? {
    val start = startDateStr?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end   = endDateStr?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    val datePart: String? = when {
        start != null && end != null -> {
            if (start == end) {
                formatRelativeDate(start, today)
            } else {
                val startFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(start)
                val endFmt   = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(end)
                "$startFmt – $endFmt"
            }
        }
        start != null -> formatRelativeDate(start, today)
        end != null   -> formatRelativeDate(end, today)
        else          -> null
    }

    val timePart: String? = when {
        !startTimeStr.isNullOrBlank() && !endTimeStr.isNullOrBlank() -> "$startTimeStr–$endTimeStr"
        !startTimeStr.isNullOrBlank()                               -> startTimeStr
        else                                                        -> null
    }

    return when {
        datePart != null && timePart != null -> "$datePart · $timePart"
        datePart != null                     -> datePart
        timePart != null                     -> "⏰ $timePart"
        else                                 -> null
    }
}

private fun formatRelativeDate(date: LocalDate, today: LocalDate): String {
    val diff = ChronoUnit.DAYS.between(today, date)
    return when (diff) {
        0L           -> "Today"
        1L           -> "Tomorrow"
        -1L          -> "Overdue (Yesterday)"
        in -365L..-2L -> "Overdue (${DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(date)})"
        else         -> "Due ${DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(date)}"
    }
}

// ══════════════════════════════════════════════════════════════════
// PROJECT MINI CARD
// ══════════════════════════════════════════════════════════════════
@Composable
private fun ProjectMiniCard(
    item   : ProjectWithStats,
    onClick: () -> Unit
) {
    val colors      = AppTheme.colors
    val proj        = item.project
    val progress    = if (item.totalTasks > 0) item.completedTasks.toFloat() / item.totalTasks else 0f
    val animProg    by animateFloatAsState(progress, tween(800, easing = FastOutSlowInEasing), label = "projProg")

    Surface(
        modifier = Modifier
            .width(172.dp)
            .height(86.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape    = RoundedCornerShape(20.dp),
        color    = colors.cardBackground,
        border   = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.actionPillBackground.copy(alpha = 0.75f))
                        )
                        Text(
                            proj.name,
                            style    = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                            color    = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "${item.completedTasks}/${item.totalTasks} done",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                // Mini Arc
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 3.dp.toPx()
                        val inset = sw / 2f
                        val sz = Size(size.width - sw, size.height - sw)
                        drawArc(colors.cardSurfaceSubtle, -90f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                        if (animProg > 0f) drawArc(colors.actionPillBackground, -90f, 360f * animProg, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                    Text(
                        "${(animProg * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.5.sp),
                        color = colors.textPrimary
                    )
                }
            }

            LinearProgressIndicator(
                progress       = { animProg },
                modifier       = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color          = colors.actionPillBackground,
                trackColor     = colors.cardSurfaceSubtle,
                drawStopIndicator = {}
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// HABIT COMPACT CARD (Ergonomic thumb-accessible redesign)
// ══════════════════════════════════════════════════════════════════
@Composable
private fun HabitCompactCard(
    habit   : Habit,
    isDone  : Boolean,
    todayStr: String,
    onCheck : () -> Unit,
    onDetail: () -> Unit
) {
    val colors = AppTheme.colors

    val today    = remember { LocalDate.parse(todayStr) }
    val lastDate = habit.lastCompletionDate?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    }

    // Current 7-day trend strip ending today
    val dotDays = remember(habit.lastCompletionDate, habit.streak) {
        (6 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            val done = if (lastDate != null) {
                val diff = ChronoUnit.DAYS.between(d, lastDate)
                diff in 0 until habit.streak || d == lastDate
            } else false
            Pair(i == 0, done)
        }
    }

    // Monthly consistency metric
    val completedThisMonth = remember(habit.lastCompletionDate, habit.streak) {
        if (lastDate != null) {
            (0..29).count { i ->
                val d = today.minusDays(i.toLong())
                val diff = ChronoUnit.DAYS.between(d, lastDate)
                diff in 0 until habit.streak || d == lastDate
            }
        } else 0
    }
    val monthRate = (completedThisMonth * 100 / 30)

    val checkBg   = if (isDone) Color(0xFF10B981) else colors.cardSurfaceSubtle
    val checkIcon = if (isDone) Color.White       else colors.textMuted.copy(alpha = 0.5f)
    val nameFade  = if (isDone) colors.textSecondary else colors.textPrimary

    Surface(
        modifier = Modifier
            .width(176.dp)
            .height(118.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDetail() },
        shape    = RoundedCornerShape(20.dp),
        color    = colors.cardBackground,
        border   = if (isDone)
            BorderStroke(1.2.dp, Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.55f else 0.45f))
        else colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier            = Modifier.fillMaxSize().padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Habit Name + Streak Pill (Right)
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text     = habit.name,
                    style    = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize   = 13.5.sp,
                        lineHeight = 16.sp
                    ),
                    color    = nameFade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(4.dp))

                if (habit.streak > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (colors.isDark) Color(0xFF3D2810) else Color(0xFFFEF3C7)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            Arrangement.spacedBy(2.5.dp),
                            Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedFlame,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "${habit.streak}d",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = if (colors.isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                            )
                        }
                    }
                } else if (isDone) {
                    Text(
                        "Done",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFF10B981)
                    )
                }
            }

            // Middle: Month Consistency Metric
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "30d: $completedThisMonth/30 ($monthRate%)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textMuted
                )
            }

            // Bottom Row: 7-Day Mini Bar Strip (Left) + Thumb-Reachable Check Button (Right)
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.Bottom
            ) {
                // 7-day strip
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    dotDays.forEachIndexed { idx, (isToday, done) ->
                        val barH = if (isToday) 9.dp else if (done) 7.dp else 4.dp
                        val barC = when {
                            done && isToday -> Color(0xFF10B981)
                            done            -> Color(0xFF10B981).copy(alpha = 0.50f)
                            isToday         -> if (colors.isDark) Color.White.copy(0.20f) else Color.Black.copy(0.14f)
                            else            -> if (colors.isDark) Color.White.copy(0.08f) else Color.Black.copy(0.06f)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barH)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(barC)
                            )
                            val d = today.minusDays((6 - idx).toLong())
                            Text(
                                text = if (isToday) "T" else d.dayOfWeek.name.take(1),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                                color = if (isToday) (if (done) Color(0xFF10B981) else colors.textPrimary) else colors.textMuted
                            )
                        }
                    }
                }

                // Check Button (Ergonomic, in bottom-right thumb zone with 44dp tap target)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onCheck() },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = checkBg,
                        border = if (isDone) null else BorderStroke(1.2.dp, colors.dividerColor),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.Check,
                                contentDescription = if (isDone) "Completed" else "Mark Complete",
                                tint = checkIcon,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// HABIT DETAIL BOTTOM SHEET
// ══════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitDetailSheet(
    habit    : Habit,
    todayStr : String,
    onDismiss: () -> Unit,
    onToggle : (Habit, Boolean) -> Unit,
    onDelete : (Habit) -> Unit
) {
    val colors      = AppTheme.colors
    val accentColor = habitAccentColor(habit.streak)
    val isDone      = habit.lastCompletionDate == todayStr
    val today       = remember { LocalDate.parse(todayStr) }

    val completionMap = remember(habit.lastCompletionDate, habit.streak) {
        val lastDate = habit.lastCompletionDate?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val map = mutableMapOf<String, Boolean>()
        for (i in 0..29) {
            val d    = today.minusDays(i.toLong())
            val done = if (lastDate != null) {
                val diff = ChronoUnit.DAYS.between(d, lastDate)
                diff in 0 until habit.streak || d == lastDate
            } else false
            map[d.toString()] = done
        }
        map
    }

    val completedLast30 = completionMap.values.count { it }
    val completionRate  = if (completedLast30 > 0) (completedLast30 * 100 / 30) else 0

    val gridDays = remember(today) {
        (29 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            Triple(d.toString(), d.dayOfWeek.name.take(1), i == 0)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        modifier         = Modifier.statusBarsPadding(),
        containerColor   = colors.cardBackground,
        shape            = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.dividerColor)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp)
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        habit.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight    = FontWeight.ExtraBold,
                            fontSize      = 22.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        color    = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        if (isDone) "Completed today" else "Not done today",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDone) accentColor else colors.textMuted
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = CircleShape,
                    color = if (isDone) accentColor else colors.cardSurfaceSubtle,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggle(habit, !isDone) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            ModernIcons.Check,
                            null,
                            tint     = if (isDone) Color.White else colors.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Stat chips row
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailStatChip(
                    modifier    = Modifier.weight(1f),
                    label       = "Current streak",
                    value       = "${habit.streak}d",
                    icon        = ModernIcons.RoundedFlame,
                    accentColor = accentColor
                )
                DetailStatChip(
                    modifier    = Modifier.weight(1f),
                    label       = "Best streak",
                    value       = "${habit.maximumStreak}d",
                    icon        = ModernIcons.Asterisk,
                    accentColor = Color(0xFF10B981)
                )
                DetailStatChip(
                    modifier    = Modifier.weight(1f),
                    label       = "Last 30 days",
                    value       = "$completedLast30 done",
                    icon        = ModernIcons.RoundedTasks,
                    accentColor = Color(0xFF60A5FA)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    "30-Day Activity",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    "$completionRate% completion",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val rows = 5
            val cols = 6
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (col in 0 until cols) {
                            val idx = row * cols + col
                            if (idx >= gridDays.size) {
                                Box(modifier = Modifier.weight(1f))
                            } else {
                                val (dateStr, dayLabel, isToday) = gridDays[idx]
                                val done = completionMap[dateStr] == true
                                val cellDate = runCatching { LocalDate.parse(dateStr) }.getOrNull()
                                val dayNum   = cellDate?.dayOfMonth?.toString() ?: ""

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                done && isToday -> accentColor
                                                done            -> accentColor.copy(
                                                    alpha = if (colors.isDark) 0.60f else 0.55f
                                                )
                                                isToday         -> colors.cardSurfaceSubtle
                                                else            -> colors.cardSurfaceSubtle.copy(alpha = 0.45f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            dayNum,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                                                fontSize   = 10.sp
                                            ),
                                            color = when {
                                                done    -> Color.White
                                                isToday -> colors.textPrimary
                                                else    -> colors.textMuted.copy(alpha = 0.7f)
                                            }
                                        )
                                        Text(
                                            dayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = when {
                                                done    -> Color.White.copy(alpha = 0.7f)
                                                isToday -> colors.textSecondary
                                                else    -> colors.textMuted.copy(alpha = 0.45f)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                LegendDot(color = accentColor, label = "Completed")
                LegendDot(color = colors.cardSurfaceSubtle, label = "Missed")
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.dividerColor)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Last completed", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(
                        habit.lastCompletionDate?.let { dateStr ->
                            runCatching {
                                LocalDate.parse(dateStr).format(
                                    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
                                )
                            }.getOrElse { dateStr }
                        } ?: "Never",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("All-time best", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(
                        "${habit.maximumStreak} days",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Delete button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onDelete(habit) },
                shape = RoundedCornerShape(16.dp),
                color = if (colors.isDark) Color(0xFF3A1F22) else Color(0xFFFEF2F2),
                border = BorderStroke(
                    1.dp,
                    if (colors.isDark) Color(0xFFF87171).copy(alpha = 0.25f) else Color(0xFFFCA5A5)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Icon(
                        ModernIcons.Trash,
                        null,
                        tint     = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Delete Habit",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFEF4444)
                    )
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// PROJECT DETAIL BOTTOM SHEET (Quick tasks & info on Home click)
// ══════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectDetailSheet(
    projectWithStats: ProjectWithStats,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    onDismiss: () -> Unit,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTask: () -> Unit,
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((String, String) -> Unit)? = null,
    onViewInProjectsTab: () -> Unit
) {
    val colors = AppTheme.colors
    val project = projectWithStats.project

    val projectTasks = remember(allTasks, project.id) {
        allTasks.filter { it.task.projectId == project.id }
    }
    val projectNotes = remember(allNotes, project.id) {
        allNotes.filter { it.note.projectId == project.id }
    }

    val completedTasksCount = projectTasks.count { it.task.status == UiConstants.TaskStatus.DONE }
    val totalTasksCount = projectTasks.size
    val pendingTasksCount = totalTasksCount - completedTasksCount
    val progress = if (totalTasksCount > 0) completedTasksCount.toFloat() / totalTasksCount else 0f
    val animProgress by animateFloatAsState(progress, tween(600), label = "sheetProjProg")

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        modifier         = Modifier.statusBarsPadding(),
        containerColor   = colors.cardBackground,
        shape            = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.dividerColor)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row: Color dot + Name + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.actionPillBackground.copy(alpha = 0.75f))
                    )
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = (-0.3).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!project.description.isNullOrBlank()) {
                            Text(
                                text = project.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // "Projects Tab" shortcut pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardSurfaceSubtle,
                    border = BorderStroke(1.dp, colors.dividerColor),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onViewInProjectsTab()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Projects Tab",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            color = colors.textSecondary
                        )
                        Icon(
                            imageVector = ModernIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Stats row (3 metric cards: Completed | Remaining | Notes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Completed", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "$completedTasksCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF10B981)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "$pendingTasksCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Notes", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "${projectNotes.size}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                }
            }

            // Progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    Text(
                        text = "${(animProgress * 100).toInt()}% done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { animProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = colors.actionPillBackground,
                    trackColor = colors.cardSurfaceSubtle,
                    drawStopIndicator = {}
                )
            }

            HorizontalDivider(color = colors.dividerColor, thickness = 1.dp)

            // Tasks Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TASKS ($totalTasksCount)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = colors.textPrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAddTask() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(ModernIcons.RoundedPlus, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(12.dp))
                            Text("Add Task", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                        }
                    }
                }

                if (projectTasks.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.cardSurfaceSubtle
                    ) {
                        Text(
                            text = "No tasks in this project yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    projectTasks.forEach { taskWithProject ->
                        TaskCardItem(
                            taskWithProject = taskWithProject,
                            onStatusToggle = onTaskStatusChange,
                            onClick = { onEditTask(taskWithProject) },
                            onStartFocus = onStartFocus,
                            onToggleSubtask = onToggleSubtask
                        )
                    }
                }
            }

            // Notes Section
            if (projectNotes.isNotEmpty()) {
                HorizontalDivider(color = colors.dividerColor, thickness = 1.dp)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "NOTES (${projectNotes.size})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = colors.textPrimary
                    )

                    projectNotes.forEach { noteWithRelated ->
                        NoteCardItem(
                            noteWithRelated = noteWithRelated,
                            onTogglePin = { _, _ -> },
                            onClick = { onOpenNote(noteWithRelated) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatChip(
    modifier    : Modifier = Modifier,
    label       : String,
    value       : String,
    icon        : androidx.compose.ui.graphics.vector.ImageVector,
    accentColor : Color
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape    = RoundedCornerShape(14.dp),
        color    = accentColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
        border   = colors.cardBorder
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Icon(icon, null, tint = accentColor, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                ),
                color = colors.textPrimary
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
    }
}

private fun habitAccentColor(streak: Int): Color = when {
    streak >= 21 -> Color(0xFF10B981)
    streak >= 14 -> Color(0xFF34D399)
    streak >= 7  -> Color(0xFFF59E0B)
    streak >= 3  -> Color(0xFFFBBF24)
    streak >= 1  -> Color(0xFF60A5FA)
    else         -> Color(0xFF6B7280)
}

// ══════════════════════════════════════════════════════════════════
// SHARED SMALL COMPONENTS
// ══════════════════════════════════════════════════════════════════
@Composable
fun HomeDashedOpenSlotCard(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .dashedBorder(
                width = 1.dp,
                color = colors.dashedBorderColor,
                cornerRadius = 20.dp,
                dashLength = 7.dp,
                gapLength = 5.dp
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = ModernIcons.RoundedPlus,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp
                ),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (-0.3).sp
            ),
            color = colors.textPrimary
        )
        Surface(
            shape    = RoundedCornerShape(14.dp),
            color    = colors.secondaryPillBackground,
            border   = colors.secondaryPillBorder,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onAction() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.5.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Icon(ModernIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun StatChip(
    modifier  : Modifier = Modifier,
    label     : String,
    value     : String,
    icon      : androidx.compose.ui.graphics.vector.ImageVector,
    iconTint  : Color
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape    = RoundedCornerShape(16.dp),
        color    = colors.cardSurfaceSubtle,
        border   = colors.cardBorder
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(13.dp))
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.textSecondary)
            }
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                color = colors.textPrimary
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// OVERCROSSED TASKS SECTION (Rescheduled >3 times)
// ══════════════════════════════════════════════════════════════════
@Composable
private fun OvercrossedTasksCard(
    tasks: List<TaskWithRelatedNames>,
    onRescheduleToday: (TaskWithRelatedNames) -> Unit,
    onEdit: (TaskWithRelatedNames) -> Unit,
    onDelete: (TaskWithRelatedNames) -> Unit
) {
    val colors = AppTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (colors.isDark) Color(0xFF332014) else Color(0xFFFFF7ED),
        border = BorderStroke(
            1.dp,
            if (colors.isDark) Color(0xFFF97316).copy(alpha = 0.35f) else Color(0xFFFDBA74)
        ),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header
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
                        color = Color(0xFFF97316).copy(alpha = 0.16f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.RoundedFlame,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Overcrossed Tasks (${tasks.size})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (colors.isDark) Color(0xFFFFEDD5) else Color(0xFF9A3412)
                        )
                        Text(
                            text = "Pushed >3 times without completion",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Task Items
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.take(3).forEach { taskWithRelated ->
                    val t = taskWithRelated.task
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (colors.isDark) Color(0xFF26180E) else Color(0xFFFFFFFF),
                        border = BorderStroke(
                            1.dp,
                            if (colors.isDark) Color(0xFFF97316).copy(alpha = 0.20f) else Color(0xFFFED7AA)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onEdit(taskWithRelated) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t.taskName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Rescheduled count badge
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFF97316).copy(alpha = if (colors.isDark) 0.24f else 0.14f)
                                    ) {
                                        Text(
                                            text = "🔄 Rescheduled ${t.rescheduleCount}x",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp
                                            ),
                                            color = if (colors.isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (taskWithRelated.projectName != null) {
                                        Text(
                                            text = "📁 ${taskWithRelated.projectName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Quick Action: Today Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.actionPillBackground,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onRescheduleToday(taskWithRelated) }
                            ) {
                                Text(
                                    text = "Do Today",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = colors.actionPillContent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// RESCHEDULE GAME DIALOG (Interactive Swipe & Triage Deck)
// ══════════════════════════════════════════════════════════════════
@Composable
private fun RescheduleGameDialog(
    overdueTasks: List<TaskWithRelatedNames>,
    todayDateStr: String,
    onReschedule: (String, String) -> Unit,
    onComplete: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val today = remember(todayDateStr) { LocalDate.parse(todayDateStr) }
    val tomorrow = remember(today) { today.plusDays(1).toString() }
    val nextWeek = remember(today) { today.plusDays(7).toString() }

    val activeList = remember { overdueTasks }
    var currentIndex by remember { mutableIntStateOf(0) }
    val currentItem = activeList.getOrNull(currentIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = colors.cardBackground,
            border = colors.cardBorder,
            shadowElevation = 16.dp
        ) {
            if (currentItem == null) {
                // Celebration / All Done Screen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF10B981).copy(alpha = 0.15f),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.Check,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = "All Caught Up! 🎉",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "You've triaged all overdue tasks. Your schedule is clear and ready!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.actionPillBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDismiss() }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Return to Home",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.actionPillContent
                            )
                        }
                    }
                }
            } else {
                val t = currentItem.task
                var dragX by remember(t.id) { mutableFloatStateOf(0f) }
                var dragY by remember(t.id) { mutableFloatStateOf(0f) }

                fun dispatchAction(type: String) {
                    when (type) {
                        "TODAY"     -> onReschedule(t.id, todayDateStr)
                        "TOMORROW"  -> onReschedule(t.id, tomorrow)
                        "NEXT_WEEK" -> onReschedule(t.id, nextWeek)
                        "DONE"      -> onComplete(t.id)
                        "DELETE"    -> onDelete(t.id)
                    }
                    currentIndex++
                }

                val borderHighlight = when {
                    dragY > 80f  -> BorderStroke(1.5.dp, Color(0xFF3B82F6))
                    dragX > 80f  -> BorderStroke(1.5.dp, Color(0xFFF59E0B))
                    dragX < -80f -> BorderStroke(1.5.dp, Color(0xFF8B5CF6))
                    dragY < -80f -> BorderStroke(1.5.dp, Color(0xFF10B981))
                    else         -> colors.cardBorder
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Row: Game Title + Counter Badge + Close Button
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
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFEF4444).copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.Zap,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${currentIndex + 1} of ${activeList.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = Color(0xFFEF4444)
                                    )
                                }
                            }
                            Text(
                                text = "Quick Dispatch",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }

                        // Close button
                        Surface(
                            shape = CircleShape,
                            color = colors.circleButtonBackground,
                            border = colors.circleButtonBorder,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onDismiss() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "✕",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = colors.circleButtonTint
                                )
                            }
                        }
                    }

                    // Directional Indicator at Top: Mark Done
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val isHighlight = dragY < -80f
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isHighlight) Color(0xFF10B981) else colors.cardSurfaceSubtle,
                            border = if (isHighlight) null else colors.cardBorder
                        ) {
                            Text(
                                text = "▲ Swipe Up: Mark Done",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = if (isHighlight) Color.White else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Center Interactive Card with Drag Physics
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.cardSurfaceSubtle,
                            border = borderHighlight,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                                .graphicsLayer {
                                    rotationZ = (dragX / 22f).coerceIn(-14f, 14f)
                                }
                                .pointerInput(t.id) {
                                    detectDragGestures(
                                        onDragEnd = {
                                            when {
                                                dragY > 120f  -> dispatchAction("TODAY")
                                                dragX > 120f  -> dispatchAction("TOMORROW")
                                                dragX < -120f -> dispatchAction("NEXT_WEEK")
                                                dragY < -120f -> dispatchAction("DONE")
                                                else -> {
                                                    dragX = 0f
                                                    dragY = 0f
                                                }
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragX += dragAmount.x
                                            dragY += dragAmount.y
                                        }
                                    )
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "⚡ Overdue since ${t.dueStartDate ?: "earlier"}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = Color(0xFFEF4444)
                                        )
                                        if (t.rescheduleCount > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFF97316).copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = "Pushed ${t.rescheduleCount}x",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = Color(0xFFEA580C),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = t.taskName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (!t.taskDescription.isNullOrBlank()) {
                                        Text(
                                            text = t.taskDescription,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (currentItem.projectName != null) {
                                    Text(
                                        text = "📁 ${currentItem.projectName}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp
                                        ),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Directional Indicator at Bottom: Set to Today
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val isHighlight = dragY > 80f
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isHighlight) Color(0xFF3B82F6) else colors.cardSurfaceSubtle,
                            border = if (isHighlight) null else colors.cardBorder
                        ) {
                            Text(
                                text = "▼ Swipe Down: Set to Today",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = if (isHighlight) Color.White else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Tactile 4-Action Buttons Row (One-tap dispatch alternative to swiping)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Today Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { dispatchAction("TODAY") }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.actionPillContent
                                )
                            }
                        }

                        // Tomorrow Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { dispatchAction("TOMORROW") }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tomorrow",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        // Next Week Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { dispatchAction("NEXT_WEEK") }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Next Week",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        // Done Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.25f else 0.15f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.40f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { dispatchAction("DONE") }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Done ✓",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (colors.isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
                                )
                            }
                        }
                    }

                    // Delete button option at bottom
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { dispatchAction("DELETE") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Trash,
                                    contentDescription = "Delete task",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Delete task",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
