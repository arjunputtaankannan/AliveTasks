package com.example.alivetasks.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    mainViewModel: MainViewModel,
    onNavigateToTab: (String) -> Unit,
    onAddNewTask: () -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    val colors = AppTheme.colors

    val habits            by mainViewModel.habits.collectAsStateWithLifecycle()
    val todayTasks        by mainViewModel.todayTasks.collectAsStateWithLifecycle()
    val allTasks          by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val overdueTasks      by mainViewModel.overdueTasks.collectAsStateWithLifecycle()
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val notes             by mainViewModel.notes.collectAsStateWithLifecycle()

    var showAddHabitDialog by remember { mutableStateOf(false) }

    val userName       by mainViewModel.userName.collectAsStateWithLifecycle()
    val todayDate      = remember { java.time.LocalDate.now() }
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

    val activeTodayTasks by derivedStateOf {
        val active = allScheduledTodayTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }
        if (active.isNotEmpty()) active
        else allTasks.filter { it.task.status != UiConstants.TaskStatus.DONE }.take(5)
    }

    val habitsDoneToday = remember(habits, todayDateStr) {
        habits.count { it.lastCompletionDate == todayDateStr }
    }
    val bestHabitStreak = remember(habits) { habits.maxOfOrNull { it.streak } ?: 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // ── HEADER ───────────────────────────────────────────────
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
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
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text  = displayDateStr,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            // Settings — circle button matching the rest of the app
            Surface(
                shape    = CircleShape,
                color    = colors.circleButtonBackground,
                border   = colors.circleButtonBorder,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { onNavigateToTab(MainViewModel.ENTITY_SETTINGS) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ModernIcons.RoundedSettings,
                        contentDescription = "Settings",
                        tint     = colors.circleButtonTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // ── HERO PROGRESS CARD ────────────────────────────────────
        DailySummaryCard(
            todayCompletedTasks = todayCompletedTasks,
            todayTotalTasks     = todayTotalTasks,
            habitsDoneToday     = habitsDoneToday,
            totalHabits         = habits.size,
            overdueCount        = overdueTasks.size,
            bestStreak          = bestHabitStreak,
            onNavigateToTasks   = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
        )

        // ── OVERDUE BANNER ────────────────────────────────────────
        if (overdueTasks.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(18.dp),
                color    = if (colors.isDark) Color(0xFF3A1F22) else Color(0xFFFEF2F2),
                border   = BorderStroke(
                    1.dp,
                    if (colors.isDark) Color(0xFFF87171).copy(alpha = 0.28f) else Color(0xFFFCA5A5)
                )
            ) {
                Row(
                    modifier  = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier         = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444).copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(ModernIcons.Zap, null, tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                        }
                        Column {
                            Text(
                                "${overdueTasks.size} overdue task${if (overdueTasks.size != 1) "s" else ""}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                            )
                            Text(
                                "Tap to reschedule to today",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    Surface(
                        shape    = RoundedCornerShape(12.dp),
                        color    = colors.actionPillBackground,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { mainViewModel.rescheduleOverdueTasksToToday() }
                    ) {
                        Text(
                            "Reschedule",
                            fontSize   = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color      = colors.actionPillContent,
                            modifier   = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // ── DAILY HABITS ──────────────────────────────────────────
        // ── DAILY HABITS ──────────────────────────────────────────
        // ── DAILY HABITS ──────────────────────────────────────────
        var selectedHabit by remember { mutableStateOf<Habit?>(null) }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Section header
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
                            fontWeight = FontWeight.Bold, fontSize = 17.sp
                        ),
                        color = colors.textPrimary
                    )
                    if (habits.isNotEmpty()) {
                        val allDone = habitsDoneToday == habits.size
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (allDone)
                                Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.2f else 0.1f)
                            else colors.cardSurfaceSubtle
                        ) {
                            Text(
                                "$habitsDoneToday/${habits.size}",
                                style    = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color    = if (allDone) Color(0xFF10B981) else colors.textMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape    = RoundedCornerShape(14.dp),
                    color    = colors.actionPillBackground,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { showAddHabitDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                EmptySection(
                    icon     = ModernIcons.RoundedFlame,
                    title    = "No habits yet",
                    subtitle = "Tap Add to start building streaks"
                )
            } else {
                // Sort: pending first (not done today), completed last
                val sortedHabits = remember(habits, todayDateStr) {
                    habits.sortedBy { if (it.lastCompletionDate == todayDateStr) 1 else 0 }
                }

                // Horizontal scrolling row of square habit cards
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding        = PaddingValues(horizontal = 0.dp)
                ) {
                    items(sortedHabits, key = { it.id }) { habit ->
                        val isDone = habit.lastCompletionDate == todayDateStr
                        HabitSquareCard(
                            habit    = habit,
                            isDone   = isDone,
                            todayStr = todayDateStr,
                            onCheck  = { mainViewModel.updateHabitCompletionStatus(habit.id, !isDone) },
                            onDetail = { selectedHabit = habit }
                        )
                    }
                }
            }
        }

        // Habit detail bottom sheet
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

        // ── TODAY'S FOCUS ─────────────────────────────────────────
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title    = "Today's Focus",
                actionLabel = "View all",
                onAction = { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
            )

            if (activeTodayTasks.isEmpty()) {
                EmptySection(
                    icon     = ModernIcons.Check,
                    iconTint = Color(0xFF10B981),
                    title    = "All caught up!",
                    subtitle = "Nothing pending for today"
                )
            } else {
                // Priority-grouped compact focus list
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(20.dp),
                    color    = colors.cardBackground,
                    border   = colors.cardBorder,
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        activeTodayTasks.take(5).forEachIndexed { idx, t ->
                            FocusTaskRow(
                                task    = t,
                                onCheck = { mainViewModel.updateTaskStatus(t.task.id, true) },
                                onClick = { onEditTask(t) },
                                onFocus = { mainViewModel.setActiveFocusTask(t) }
                            )
                            if (idx < minOf(activeTodayTasks.size, 5) - 1) {
                                HorizontalDivider(
                                    modifier  = Modifier.padding(start = 58.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color     = colors.dividerColor
                                )
                            }
                        }
                        if (activeTodayTasks.size > 5) {
                            HorizontalDivider(
                                modifier  = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color     = colors.dividerColor
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                                    .clickable { onNavigateToTab(MainViewModel.ENTITY_TODOS) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "+${activeTodayTasks.size - 5} more tasks",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── ACTIVE PROJECTS ───────────────────────────────────────
        if (projectsWithStats.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title    = "Active Projects",
                    actionLabel = "See all",
                    onAction = { onNavigateToTab(MainViewModel.ENTITY_PROJECTS) }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projectsWithStats, key = { it.project.id }) { item ->
                        ProjectMiniCard(item = item) {
                            onNavigateToTab(MainViewModel.ENTITY_PROJECTS)
                        }
                    }
                }
            }
        }

        // ── RECENT NOTES ──────────────────────────────────────────
        if (notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title    = "Recent Notes",
                    actionLabel = "All notes",
                    onAction = { onNavigateToTab(MainViewModel.ENTITY_NOTES) }
                )
                // 2-column staggered mini preview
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
                                onClick         = { onNavigateToTab(MainViewModel.ENTITY_NOTES) }
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rightNotes.forEach { n ->
                            NoteCardItem(
                                noteWithRelated = n,
                                onTogglePin     = { id, p -> mainViewModel.toggleNotePinned(id, p) },
                                onClick         = { onNavigateToTab(MainViewModel.ENTITY_NOTES) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    // ── ADD HABIT DIALOG ──────────────────────────────────────────
    if (showAddHabitDialog) {
        var habitName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            title = {
                Text(
                    "New Daily Habit",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = AppTheme.colors.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = habitName, onValueChange = { habitName = it },
                    label      = { Text("Habit name") },
                    singleLine = true,
                    shape      = RoundedCornerShape(14.dp),
                    colors     = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = AppTheme.colors.actionPillBackground,
                        unfocusedBorderColor = AppTheme.colors.textMuted.copy(alpha = 0.3f),
                        focusedTextColor     = AppTheme.colors.textPrimary,
                        unfocusedTextColor   = AppTheme.colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Surface(
                    shape    = RoundedCornerShape(14.dp),
                    color    = AppTheme.colors.actionPillBackground,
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
                        color      = AppTheme.colors.actionPillContent,
                        modifier   = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = AppTheme.colors.textSecondary)
                }
            },
            containerColor = AppTheme.colors.cardBackground,
            shape          = RoundedCornerShape(22.dp)
        )
    }
}

// ══════════════════════════════════════════════════════════════════
// HERO DAILY SUMMARY CARD
// Uses cardBackground + a very subtle indigo tint overlay so it
// stays 100% within the app's design language in both light/dark.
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
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label         = "heroProgress"
    )
    val pct = (animProg * 100).toInt()

    // Accent color for the arc — uses actionPillBackground which is the app's signature high-contrast color
    val arcFg    = colors.actionPillBackground
    val arcTrack = colors.cardSurfaceSubtle

    // Subtle indigo tint layered on cardBackground — stays on-theme
    val cardTintBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.radialGradient(
                colors  = listOf(Color(0xFF3730A3).copy(alpha = 0.18f), Color.Transparent),
                radius  = 600f
            )
        } else {
            Brush.radialGradient(
                colors  = listOf(Color(0xFF4338CA).copy(alpha = 0.07f), Color.Transparent),
                radius  = 600f
            )
        }
    }

    val (motiveTitle, motiveBody) = when {
        totalItems == 0  -> "Nothing scheduled" to "Enjoy your day"
        pct == 100       -> "Perfect score!" to "Every task done today"
        pct >= 70        -> "Almost there!" to "Keep going, finish strong"
        pct >= 40        -> "In good flow" to "You're making progress"
        else             -> "Let's get going" to "Your day is waiting"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(22.dp),
        color    = colors.cardBackground,
        border   = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle tint overlay — purely decorative, won't break theme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(cardTintBrush)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Row: Arc ring (left) + Motivational text + stat chips (right)
                Row(
                    modifier          = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // ── Arc ring ──────────────────────────────────
                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sw    = 10.dp.toPx()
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
                                    fontSize      = 24.sp,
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

                    // ── Right: motivation + task pill ─────────────
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            motiveTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight    = FontWeight.ExtraBold,
                                fontSize      = 18.sp,
                                letterSpacing = (-0.2).sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            motiveBody,
                            style = MaterialTheme.typography.bodySmall,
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
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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

                // ── Bottom stat chips row ─────────────────────────
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChip(
                        modifier  = Modifier.weight(1f),
                        label     = "Habits",
                        value     = "$habitsDoneToday/$totalHabits",
                        iconTint  = Color(0xFFF59E0B),
                        bgColor   = if (colors.isDark) Color(0xFF3D2810) else Color(0xFFFEF9EE),
                        icon      = ModernIcons.RoundedFlame
                    )
                    StatChip(
                        modifier  = Modifier.weight(1f),
                        label     = "Best streak",
                        value     = "${bestStreak}d",
                        iconTint  = Color(0xFF10B981),
                        bgColor   = if (colors.isDark) Color(0xFF0D3327) else Color(0xFFF0FDF4),
                        icon      = ModernIcons.Asterisk
                    )
                    StatChip(
                        modifier   = Modifier.weight(1f),
                        label      = "Overdue",
                        value      = if (overdueCount > 0) "$overdueCount" else "None",
                        iconTint   = if (overdueCount > 0) Color(0xFFEF4444) else colors.textMuted,
                        bgColor    = if (overdueCount > 0)
                            (if (colors.isDark) Color(0xFF3A1F22) else Color(0xFFFEF2F2))
                        else colors.cardSurfaceSubtle,
                        icon       = ModernIcons.Zap
                    )
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// COMPACT FOCUS TASK ROW — priority stripe + task name + focus btn
// ══════════════════════════════════════════════════════════════════
@Composable
private fun FocusTaskRow(
    task   : TaskWithRelatedNames,
    onCheck: () -> Unit,
    onClick: () -> Unit,
    onFocus: () -> Unit
) {
    val colors = AppTheme.colors
    val t      = task.task

    // Priority left stripe color
    val stripeColor = when (t.priority) {
        "High", "Must Do"     -> Color(0xFFEF4444)
        "Medium", "Should Do" -> Color(0xFFF59E0B)
        "Low", "Nice to Do"   -> Color(0xFF10B981)
        else                  -> colors.dividerColor
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Priority stripe pill
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(stripeColor)
        )

        // Check circle
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.cardSurfaceSubtle)
                .clickable { onCheck() },
            contentAlignment = Alignment.Center
        ) {
            Icon(ModernIcons.RoundedTasks, null, tint = colors.textMuted, modifier = Modifier.size(13.dp))
        }

        // Text
        Column(modifier = Modifier.weight(1f)) {
            Text(
                t.taskName,
                style    = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color    = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!t.taskDescription.isNullOrBlank()) {
                Text(
                    t.taskDescription,
                    style    = MaterialTheme.typography.labelSmall,
                    color    = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (task.projectName != null) {
                Text(
                    task.projectName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }

        // Focus sparkle — same icon as the navbar FAB
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(colors.cardSurfaceSubtle)
                .clickable { onFocus() },
            contentAlignment = Alignment.Center
        ) {
            Icon(ModernIcons.Sparkle, "Focus", tint = colors.textSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// PROJECT MINI CARD — accent ring + progress bar
// ══════════════════════════════════════════════════════════════════
@Composable
private fun ProjectMiniCard(
    item   : ProjectWithStats,
    onClick: () -> Unit
) {
    val colors      = AppTheme.colors
    val proj        = item.project
    val accentColor = remember(proj.colorHex) {
        if (proj.colorHex != null)
            try { Color(android.graphics.Color.parseColor(proj.colorHex)) } catch (_: Exception) { Color(0xFF6366F1) }
        else Color(0xFF6366F1)
    }
    val progress    = if (item.totalTasks > 0) item.completedTasks.toFloat() / item.totalTasks else 0f
    val animProg    by animateFloatAsState(progress, tween(800, easing = FastOutSlowInEasing), label = "projProg")

    Surface(
        modifier = Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape    = RoundedCornerShape(20.dp),
        color    = colors.cardBackground,
        border   = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Mini arc ring top-right
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            proj.name,
                            style    = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color    = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        "${item.completedTasks}/${item.totalTasks} done",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Mini arc
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 3.5.dp.toPx(); val inset = sw / 2f
                        val sz = Size(size.width - sw, size.height - sw)
                        drawArc(colors.cardSurfaceSubtle, -90f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                        if (animProg > 0f) drawArc(accentColor, -90f, 360f * animProg, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                    Text(
                        "${(animProg * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                        color = colors.textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress       = { progress },
                modifier       = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                color          = accentColor,
                trackColor     = colors.cardSurfaceSubtle,
                drawStopIndicator = {}
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// HABIT SQUARE CARD — compact square for horizontal scroll row
// Check button top-left, streak badge bottom-right, name in middle
// ══════════════════════════════════════════════════════════════════
@Composable
private fun HabitSquareCard(
    habit   : Habit,
    isDone  : Boolean,
    todayStr: String,
    onCheck : () -> Unit,
    onDetail: () -> Unit
) {
    val colors      = AppTheme.colors
    val accentColor = habitAccentColor(habit.streak)

    // Last 7 days mini dots — derive from streak + lastCompletionDate
    val today   = remember { LocalDate.parse(todayStr) }
    val dotDays = remember(habit.lastCompletionDate, habit.streak) {
        val lastDate = habit.lastCompletionDate?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        (6 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            val done = if (lastDate != null) {
                val diff = ChronoUnit.DAYS.between(d, lastDate)
                diff in 0 until habit.streak || d == lastDate
            } else false
            Pair(i == 0, done) // (isToday, isDone)
        }
    }

    val checkBg   = if (isDone) Color(0xFF10B981) else colors.cardSurfaceSubtle
    val checkIcon = if (isDone) Color.White       else colors.textMuted
    val nameFade  = if (isDone) colors.textMuted  else colors.textPrimary

    Surface(
        modifier = Modifier
            .width(150.dp)
            .height(162.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDetail() },
        shape    = RoundedCornerShape(20.dp),
        color    = colors.cardBackground,
        border   = if (isDone)
            BorderStroke(1.5.dp, Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.5f else 0.4f))
        else colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier            = Modifier.fillMaxSize().padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Row 1: check circle + streak ─────────────────────
            Row(
                Modifier.fillMaxWidth(),
                Arrangement.SpaceBetween,
                Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .clickable { onCheck() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(ModernIcons.Check, null, tint = checkIcon, modifier = Modifier.size(16.dp))
                }
                if (habit.streak > 0) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (colors.isDark) Color(0xFF3D2810) else Color(0xFFFEF3C7))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        Arrangement.spacedBy(3.dp),
                        Alignment.CenterVertically
                    ) {
                        Icon(ModernIcons.RoundedFlame, null, Color(0xFFF59E0B), Modifier.size(12.dp))
                        Text(
                            "${habit.streak}d",
                            style = MaterialTheme.typography.labelSmall.copy(FontWeight.ExtraBold, fontSize = 10.sp),
                            color = if (colors.isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                        )
                    }
                }
            }

            // ── Row 2: Habit name + done label ───────────────────
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    habit.name,
                    style    = MaterialTheme.typography.bodySmall.copy(FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp),
                    color    = nameFade,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (isDone) {
                    Text(
                        "Done today",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF10B981)
                    )
                }
            }

            // ── Row 3: 7-day bar strip ────────────────────────────
            Row(
                Modifier.fillMaxWidth(),
                Arrangement.spacedBy(3.dp),
                Alignment.Bottom
            ) {
                dotDays.forEachIndexed { idx, (isToday, done) ->
                    val barH = if (isToday) 10.dp else if (done) 8.dp else 5.dp
                    val barC = when {
                        done && isToday -> Color(0xFF10B981)
                        done            -> Color(0xFF10B981).copy(alpha = 0.45f)
                        isToday         -> if (colors.isDark) Color.White.copy(0.18f) else Color.Black.copy(0.12f)
                        else            -> if (colors.isDark) Color.White.copy(0.07f) else Color.Black.copy(0.06f)
                    }
                    Column(
                        Modifier.weight(1f),
                        Arrangement.spacedBy(3.dp),
                        Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.fillMaxWidth().height(barH).clip(RoundedCornerShape(3.dp)).background(barC))
                        val d = today.minusDays((6 - idx).toLong())
                        Text(
                            if (isToday) "T" else d.dayOfWeek.name.take(1),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                            color = if (isToday) colors.textSecondary else colors.textMuted
                        )
                    }
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// HABIT DETAIL BOTTOM SHEET
// Full stats + 30-day GitHub-style activity grid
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

    // Build 30-day completion map from streak + lastCompletionDate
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

    // Count completed days in last 30
    val completedLast30 = completionMap.values.count { it }
    val completionRate  = if (completedLast30 > 0) (completedLast30 * 100 / 30) else 0

    // Group last 30 days into 5 rows × 6 cols (oldest→newest, left→right, top→bottom)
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
            // ── Header: name + done toggle ─────────────────────────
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
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDone) accentColor
                            else colors.cardSurfaceSubtle
                        )
                        .clickable { onToggle(habit, !isDone) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        ModernIcons.Check,
                        null,
                        tint     = if (isDone) Color.White else colors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Stat chips row ─────────────────────────────────────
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

            // ── 30-day activity grid title ─────────────────────────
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

            // ── GitHub-style activity grid — 5 rows × 6 cols ──────
            // Each cell = one day; color intensity = done/missed
            val rows = 5
            val cols = 6
            // gridDays is 30 items, oldest first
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
                                        .clip(RoundedCornerShape(7.dp))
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
                                                done    -> if (colors.isDark) Color.White else Color.White
                                                isToday -> colors.textSecondary
                                                else    -> colors.textMuted.copy(alpha = 0.7f)
                                            }
                                        )
                                        Text(
                                            dayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.sp
                                            ),
                                            color = when {
                                                done    -> Color.White.copy(alpha = 0.7f)
                                                isToday -> colors.textMuted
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

            // ── Legend ─────────────────────────────────────────────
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

            // ── Last completed date info ────────────────────────────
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

            // ── Delete button ──────────────────────────────────────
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
        color    = accentColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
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

/** Streak-length-based accent color progression (cold → warm → green) */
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
private fun SectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
            color = colors.textPrimary
        )
        Surface(
            shape    = RoundedCornerShape(14.dp),
            color    = colors.secondaryPillBackground,
            border   = colors.secondaryPillBorder,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onAction() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Icon(ModernIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(11.dp))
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
    iconTint  : Color,
    bgColor   : Color
) {
    val colors = AppTheme.colors
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = bgColor) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(13.dp))
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.textMuted)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun EmptySection(
    icon    : androidx.compose.ui.graphics.vector.ImageVector,
    title   : String,
    subtitle: String,
    iconTint: Color = AppTheme.colors.textMuted
) {
    val colors = AppTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(20.dp),
        color    = colors.cardBackground,
        border   = colors.cardBorder
    ) {
        Column(
            modifier  = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment   = Alignment.CenterHorizontally,
            verticalArrangement   = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(26.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textSecondary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
    }
}
