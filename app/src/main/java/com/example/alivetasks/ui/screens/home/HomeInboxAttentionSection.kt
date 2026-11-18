package com.example.alivetasks.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import java.util.concurrent.TimeUnit

@Composable
fun HomeInboxAttentionSection(
    inboxTasks: List<TaskWithRelatedNames>,
    onScheduleToday: (taskId: String) -> Unit,
    onStatusToggle: (taskId: String, isDone: Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null
) {
    if (inboxTasks.isEmpty()) return

    val colors = com.example.alivetasks.ui.screens.tasks.TaskUiPalette.colors
    var isExpanded by remember { mutableStateOf(false) }
    val displayTasks = if (isExpanded || inboxTasks.size <= 3) inboxTasks else inboxTasks.take(3)
    val remainingCount = inboxTasks.size - displayTasks.size

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Section Header with Needs Attention Badge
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
                    "Inbox • Needs Attention",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    color = colors.textPrimary
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${inboxTasks.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF59E0B),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.cardSurfaceSubtle,
                border = colors.cardBorder
            ) {
                Text(
                    text = "Configure",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // List of Inbox Attention Cards
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            displayTasks.forEach { item ->
                InboxAttentionCard(
                    item = item,
                    onScheduleToday = { onScheduleToday(item.task.id) },
                    onStatusToggle = { onStatusToggle(item.task.id, it) },
                    onEdit = { onEditTask(item) },
                    onStartFocus = { onStartFocus?.invoke(item) }
                )
            }
        }

        // Expand / Collapse "+X more" Pill
        if (remainingCount > 0 || isExpanded && inboxTasks.size > 3) {
            Surface(
                shape = CircleShape,
                color = colors.cardSurfaceSubtle,
                border = colors.cardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable { isExpanded = !isExpanded }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExpanded) "Show Less" else "+$remainingCount more unsorted inbox tasks",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun InboxAttentionCard(
    item: TaskWithRelatedNames,
    onScheduleToday: () -> Unit,
    onStatusToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onStartFocus: () -> Unit
) {
    val colors = com.example.alivetasks.ui.screens.tasks.TaskUiPalette.colors
    val task = item.task
    val isDone = task.status.equals("Done", ignoreCase = true)
    val now = System.currentTimeMillis()
    val daysOld = TimeUnit.MILLISECONDS.toDays(now - task.createdTime).coerceAtLeast(0)

    val priorityColor = when {
        task.priority.equals("High", ignoreCase = true) || task.priority.equals("Must Do", ignoreCase = true) -> NotesTokens.PriorityHigh
        task.priority.equals("Medium", ignoreCase = true) || task.priority.equals("Should Do", ignoreCase = true) -> NotesTokens.PriorityMedium
        task.priority.equals("Low", ignoreCase = true) || task.priority.equals("Nice to Do", ignoreCase = true) -> NotesTokens.PriorityLow
        else -> colors.textMuted
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NotesTokens.CardRadius))
            .clickable { onEdit() },
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Check Completion
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(NotesTokens.Space9))
                        .clickable(onClickLabel = if (isDone) "Mark incomplete" else "Mark complete") {
                            onStatusToggle(!isDone)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(NotesTokens.Space22),
                        shape = RoundedCornerShape(NotesTokens.Space7),
                        color = if (isDone) NotesTokens.OkGreen else Color.Transparent,
                        border = if (isDone) null else BorderStroke(1.dp, NotesTokens.TextFaint)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDone) {
                                Icon(
                                    ModernIcons.Check,
                                    contentDescription = null,
                                    tint = NotesTokens.Background,
                                    modifier = Modifier.size(NotesTokens.Space14)
                                )
                            }
                        }
                    }
                }

                Box(
                    Modifier.width(NotesTokens.Space3).height(30.dp)
                        .clip(RoundedCornerShape(NotesTokens.Space3)).background(priorityColor)
                )

                // Title & Hint
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.taskName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (!task.taskDescription.isNullOrBlank()) task.taskDescription else "Needs project or schedule date",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Focus Action
                Surface(
                    shape = RoundedCornerShape(NotesTokens.Space9),
                    color = colors.circleButtonBackground,
                    border = colors.circleButtonBorder,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(NotesTokens.Space9))
                        .clickable { onStartFocus() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.FocusTarget,
                            contentDescription = "Start Focus",
                            tint = colors.circleButtonTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

            }

            Spacer(modifier = Modifier.height(8.dp))

            // Configuration status pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Unassigned / Inbox Pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.cardBorder
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                            text = item.projectName ?: "Unassigned (Inbox)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }
                }

                // Age Pill (if created > 1 day ago)
                if (daysOld >= 1) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = if (daysOld == 1L) "Added 1d ago" else "Added ${daysOld}d ago",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF59E0B),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Quick "Schedule Today" action chip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.actionPillBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onScheduleToday() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedCalendar,
                            contentDescription = null,
                            tint = colors.actionPillContent,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Today",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent
                        )
                    }
                }
            }
        }
    }
}
