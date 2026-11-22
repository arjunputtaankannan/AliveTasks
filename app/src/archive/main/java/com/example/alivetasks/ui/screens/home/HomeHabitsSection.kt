package com.example.alivetasks.ui.screens.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun HomeHabitsSection(
    habits: List<Habit>,
    todayDateStr: String,
    onAddHabitClick: () -> Unit,
    onToggleCompletion: (habitId: String, isDone: Boolean) -> Unit,
    onDeleteHabit: (Habit) -> Unit
) {
    val colors = AppTheme.colors
    val coroutineScope = rememberCoroutineScope()
    var selectedHabit by remember { mutableStateOf<Habit?>(null) }

    val habitsDoneToday = remember(habits, todayDateStr) {
        habits.count { it.lastCompletionDate == todayDateStr }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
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
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (allDone) Color(0xFF10B981) else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Add Habit Capsule Button (Signature Action Pill)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.actionPillBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAddHabitClick() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                onClick = onAddHabitClick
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

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val compactCardWidth = ((maxWidth - 10.dp).coerceAtLeast(0.dp) / 2).coerceAtLeast(120.dp)
                LazyHorizontalGrid(
                    state = habitGridState,
                    rows = GridCells.Fixed(gridRows),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridHeight),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp)
                ) {
                    items(sortedHabits, key = { it.id }) { habit ->
                        val isDone = habit.lastCompletionDate == todayDateStr
                        HabitCompactCard(
                            habit = habit,
                            isDone = isDone,
                            todayStr = todayDateStr,
                            cardWidth = compactCardWidth,
                            onCheck = { onToggleCompletion(habit.id, !isDone) },
                            onDetail = { selectedHabit = habit }
                        )
                    }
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
            habit = selectedHabit!!,
            todayStr = todayDateStr,
            onDismiss = { selectedHabit = null },
            onToggle = { h, done ->
                onToggleCompletion(h.id, done)
                selectedHabit = habits.find { it.id == h.id }
            },
            onDelete = { h ->
                onDeleteHabit(h)
                selectedHabit = null
            }
        )
    }
}

// ══════════════════════════════════════════════════════════════════
// HABIT COMPACT CARD (Ergonomic thumb-accessible redesign)
// ══════════════════════════════════════════════════════════════════
@Composable
fun HabitCompactCard(
    habit: Habit,
    isDone: Boolean,
    todayStr: String,
    cardWidth: androidx.compose.ui.unit.Dp = 176.dp,
    onCheck: () -> Unit,
    onDetail: () -> Unit
) {
    val colors = AppTheme.colors

    val today = remember { LocalDate.parse(todayStr) }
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

    val checkBg = if (isDone) Color(0xFF10B981) else colors.cardSurfaceSubtle
    val checkIcon = if (isDone) Color.White else colors.textMuted.copy(alpha = 0.5f)
    val nameFade = if (isDone) colors.textSecondary else colors.textPrimary

    Surface(
        modifier = Modifier
            .width(cardWidth)
            .height(118.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onDetail() },
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = if (isDone)
            BorderStroke(1.2.dp, Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.55f else 0.45f))
        else colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Habit Name + Streak Pill (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = nameFade,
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // 7-day strip
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    dotDays.forEachIndexed { idx, (isToday, done) ->
                        val barH = if (isToday) 9.dp else if (done) 7.dp else 4.dp
                        val barC = when {
                            done && isToday -> Color(0xFF10B981)
                            done -> Color(0xFF10B981).copy(alpha = 0.50f)
                            isToday -> if (colors.isDark) Color.White.copy(0.20f) else Color.Black.copy(0.14f)
                            else -> if (colors.isDark) Color.White.copy(0.08f) else Color.Black.copy(0.06f)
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
fun HabitDetailSheet(
    habit: Habit,
    todayStr: String,
    onDismiss: () -> Unit,
    onToggle: (Habit, Boolean) -> Unit,
    onDelete: (Habit) -> Unit
) {
    val colors = AppTheme.colors
    val accentColor = habitAccentColor(habit.streak)
    val isDone = habit.lastCompletionDate == todayStr
    val today = remember { LocalDate.parse(todayStr) }

    val completionMap = remember(habit.lastCompletionDate, habit.streak) {
        val lastDate = habit.lastCompletionDate?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val map = mutableMapOf<String, Boolean>()
        for (i in 0..29) {
            val d = today.minusDays(i.toLong())
            val done = if (lastDate != null) {
                val diff = ChronoUnit.DAYS.between(d, lastDate)
                diff in 0 until habit.streak || d == lastDate
            } else false
            map[d.toString()] = done
        }
        map
    }

    val completedLast30 = completionMap.values.count { it }
    val completionRate = if (completedLast30 > 0) (completedLast30 * 100 / 30) else 0

    val gridDays = remember(today) {
        (29 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            Triple(d.toString(), d.dayOfWeek.name.take(1), i == 0)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        habit.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        color = colors.textPrimary,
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
                            tint = if (isDone) Color.White else colors.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Stat chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailStatChip(
                    modifier = Modifier.weight(1f),
                    label = "Current streak",
                    value = "${habit.streak}d",
                    icon = ModernIcons.RoundedFlame,
                    accentColor = accentColor
                )
                DetailStatChip(
                    modifier = Modifier.weight(1f),
                    label = "Best streak",
                    value = "${habit.maximumStreak}d",
                    icon = ModernIcons.Asterisk,
                    accentColor = Color(0xFF10B981)
                )
                DetailStatChip(
                    modifier = Modifier.weight(1f),
                    label = "Last 30 days",
                    value = "$completedLast30 done",
                    icon = ModernIcons.RoundedTasks,
                    accentColor = Color(0xFF60A5FA)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                        modifier = Modifier.fillMaxWidth(),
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
                                val dayNum = cellDate?.dayOfMonth?.toString() ?: ""

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                done && isToday -> accentColor
                                                done -> accentColor.copy(
                                                    alpha = if (colors.isDark) 0.60f else 0.55f
                                                )
                                                isToday -> colors.cardSurfaceSubtle
                                                else -> colors.cardSurfaceSubtle.copy(alpha = 0.45f)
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
                                                fontSize = 10.sp
                                            ),
                                            color = when {
                                                done -> Color.White
                                                isToday -> colors.textPrimary
                                                else -> colors.textMuted.copy(alpha = 0.7f)
                                            }
                                        )
                                        Text(
                                            dayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = when {
                                                done -> Color.White.copy(alpha = 0.7f)
                                                isToday -> colors.textSecondary
                                                else -> colors.textMuted.copy(alpha = 0.45f)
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = accentColor, label = "Completed")
                LegendDot(color = colors.cardSurfaceSubtle, label = "Missed")
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.dividerColor)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Last completed", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(
                        habit.lastCompletionDate?.let { dateStr ->
                            runCatching {
                                LocalDate.parse(dateStr).format(
                                    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        ModernIcons.Trash,
                        null,
                        tint = Color(0xFFEF4444),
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
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (habitName: String) -> Unit
) {
    val colors = AppTheme.colors
    var habitName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "New Daily Habit",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = habitName,
                onValueChange = { habitName = it },
                label = { Text("Habit name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.actionPillBackground,
                    unfocusedBorderColor = colors.textMuted.copy(alpha = 0.25f),
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.actionPillBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (habitName.isNotBlank()) {
                            onConfirm(habitName.trim())
                        }
                    }
            ) {
                Text(
                    "Start Habit",
                    fontWeight = FontWeight.Bold,
                    color = colors.actionPillContent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
private fun DetailStatChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
        border = colors.cardBorder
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
        verticalAlignment = Alignment.CenterVertically,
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

fun habitAccentColor(streak: Int): Color = when {
    streak >= 21 -> Color(0xFF10B981)
    streak >= 14 -> Color(0xFF34D399)
    streak >= 7 -> Color(0xFFF59E0B)
    streak >= 3 -> Color(0xFFFBBF24)
    streak >= 1 -> Color(0xFF60A5FA)
    else -> Color(0xFF6B7280)
}
