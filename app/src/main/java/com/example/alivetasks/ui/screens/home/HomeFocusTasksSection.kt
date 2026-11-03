package com.example.alivetasks.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeFocusTasksSection(
    activeTodayTasks: List<TaskWithRelatedNames>,
    todayDate: LocalDate,
    todayDateStr: String,
    onAddNewTask: () -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onCheckTask: (taskId: String) -> Unit,
    onFocusTask: (TaskWithRelatedNames) -> Unit,
    onViewAllTasks: () -> Unit
) {
    val colors = AppTheme.colors
    var isFocusExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Today's Focus",
            actionLabel = "View all",
            onAction = onViewAllTasks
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
                        task = taskWithRelated,
                        todayDate = todayDate,
                        todayDateStr = todayDateStr,
                        onCheck = { onCheckTask(taskWithRelated.task.id) },
                        onClick = { onEditTask(taskWithRelated) },
                        onFocus = { onFocusTask(taskWithRelated) }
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
}

// ══════════════════════════════════════════════════════════════════
// HOME FOCUS TASK CARD (Timeline / Reference Card Style)
// ══════════════════════════════════════════════════════════════════
@Composable
fun HomeFocusTaskCard(
    task: TaskWithRelatedNames,
    todayDate: LocalDate,
    todayDateStr: String,
    onCheck: () -> Unit,
    onClick: () -> Unit,
    onFocus: () -> Unit
) {
    val colors = AppTheme.colors
    val t = task.task

    val priorityColor = when (t.priority) {
        "High", "Must Do" -> Color(0xFFEF4444)
        "Medium", "Should Do" -> Color(0xFFF59E0B)
        "Low", "Nice to Do" -> Color(0xFF10B981)
        else -> colors.textMuted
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
                        task.projectName != null -> task.projectName
                        else -> "Scheduled for today"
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
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedFolder,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = task.projectName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TIMELINE & DATE FORMATTER HELPERS FOR HOME TASK CARDS
// -------------------------------------------------------------
fun formatTaskTimeline(
    startDateStr: String?,
    endDateStr: String?,
    startTimeStr: String?,
    endTimeStr: String?,
    today: LocalDate
): String? {
    val start = startDateStr?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = endDateStr?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    val datePart: String? = when {
        start != null && end != null -> {
            if (start == end) {
                formatRelativeDate(start, today)
            } else {
                val startFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(start)
                val endFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(end)
                "$startFmt – $endFmt"
            }
        }
        start != null -> formatRelativeDate(start, today)
        end != null -> formatRelativeDate(end, today)
        else -> null
    }

    val timePart: String? = when {
        !startTimeStr.isNullOrBlank() && !endTimeStr.isNullOrBlank() -> "$startTimeStr–$endTimeStr"
        !startTimeStr.isNullOrBlank() -> startTimeStr
        else -> null
    }

    return when {
        datePart != null && timePart != null -> "$datePart · $timePart"
        datePart != null -> datePart
        timePart != null -> timePart
        else -> null
    }
}

fun formatRelativeDate(date: LocalDate, today: LocalDate): String {
    val diff = ChronoUnit.DAYS.between(today, date)
    return when (diff) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Overdue (Yesterday)"
        in -365L..-2L -> "Overdue (${DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(date)})"
        else -> "Due ${DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(date)}"
    }
}

// ══════════════════════════════════════════════════════════════════
// OVERCROSSED TASKS (Rescheduled >3 Times)
// ══════════════════════════════════════════════════════════════════
@Composable
fun OvercrossedTasksCard(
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
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.RoundedRepeat,
                                                contentDescription = null,
                                                tint = if (colors.isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = "Rescheduled ${t.rescheduleCount}x",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = if (colors.isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                                            )
                                        }
                                    }
                                    if (taskWithRelated.projectName != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.RoundedFolder,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = taskWithRelated.projectName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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
fun RescheduleGameDialog(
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
                        text = "All Caught Up!",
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
                        "TODAY" -> onReschedule(t.id, todayDateStr)
                        "TOMORROW" -> onReschedule(t.id, tomorrow)
                        "NEXT_WEEK" -> onReschedule(t.id, nextWeek)
                        "DONE" -> onComplete(t.id)
                        "DELETE" -> onDelete(t.id)
                    }
                    currentIndex++
                }

                val borderHighlight = when {
                    dragY > 80f -> BorderStroke(1.5.dp, Color(0xFF3B82F6))
                    dragX > 80f -> BorderStroke(1.5.dp, Color(0xFFF59E0B))
                    dragX < -80f -> BorderStroke(1.5.dp, Color(0xFF8B5CF6))
                    dragY < -80f -> BorderStroke(1.5.dp, Color(0xFF10B981))
                    else -> colors.cardBorder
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
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = colors.circleButtonTint,
                                    modifier = Modifier.size(14.dp)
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
                                text = "Swipe Up: Mark Done",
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
                                                dragY > 120f -> dispatchAction("TODAY")
                                                dragX > 120f -> dispatchAction("TOMORROW")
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Zap,
                                                contentDescription = null,
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Overdue since ${t.dueStartDate ?: "earlier"}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = Color(0xFFEF4444)
                                            )
                                        }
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.RoundedFolder,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = currentItem.projectName,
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
                                text = "Swipe Down: Set to Today",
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
                                    text = "Done",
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
