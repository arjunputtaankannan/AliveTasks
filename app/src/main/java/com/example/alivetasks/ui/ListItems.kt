package com.example.alivetasks.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Shape
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.theme.AppTheme
import com.example.alivetasks.ui.theme.blendColors
import com.example.alivetasks.util.RecurrenceHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun getPriorityColor(priority: String?): Pair<Color, Color> {
    return when (priority) {
        "High", "Must Do" -> Pair(Color(0xFFFFEBEE), Color(0xFFC62828))
        "Medium", "Should Do" -> Pair(Color(0xFFFFF3E0), Color(0xFFE65100))
        "Low", "Nice to Do" -> Pair(Color(0xFFE8F5E9), Color(0xFF2E7D32))
        else -> Pair(Color(0xFFF5F5F5), Color(0xFF616161))
    }
}

data class LongPressMenuAction(
    val label: String,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun LongPressActionMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    actions: List<LongPressMenuAction>
) {
    val colors = AppTheme.colors
    val menuShape = RoundedCornerShape(16.dp)
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.border(colors.cardBorder, menuShape),
        shape = menuShape,
        containerColor = colors.cardBackground,
        tonalElevation = 0.dp
    ) {
        actions.forEach { action ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = action.label,
                        color = if (action.destructive) MaterialTheme.colorScheme.error else colors.textPrimary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                },
                onClick = action.onClick
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TaskCardItem(
    taskWithProject: TaskWithRelatedNames,
    onStatusToggle: (taskId: String, isDone: Boolean) -> Unit,
    onClick: () -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((taskId: String, subtaskId: String) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    val colors = AppTheme.colors
    val task = taskWithProject.task
    val isDone = task.status == "Done"
    var isSubtasksExpanded by remember { mutableStateOf(false) }
    var showContextMenu by remember { mutableStateOf(false) }
    val subtasks = task.subtasks

    val priorityDotColor = when {
        isDone -> colors.textMuted
        task.priority.equals("High", ignoreCase = true) || task.priority.equals("Must Do", ignoreCase = true) -> Color(0xFFEF4444)
        task.priority.equals("Medium", ignoreCase = true) || task.priority.equals("Should Do", ignoreCase = true) -> Color(0xFFF59E0B)
        task.priority.equals("Low", ignoreCase = true) || task.priority.equals("Nice to Do", ignoreCase = true) -> Color(0xFF10B981)
        else -> colors.textMuted
    }

    Box {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = { onClick() },
                onLongClick = { showContextMenu = true }
            ),
        shape = RoundedCornerShape(18.dp),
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
                // Priority circle icon container (matching Home screen)
                Surface(
                    shape = CircleShape,
                    color = colors.cardSurfaceSubtle,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.RoundedTasks,
                            contentDescription = null,
                            tint = priorityDotColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Task Name & Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.taskName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isDone) colors.textMuted else colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!task.taskDescription.isNullOrBlank()) {
                        Text(
                            text = task.taskDescription,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                // Focus Mode Action Button (bullseye icon)
                if (onStartFocus != null && !isDone) {
                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { onStartFocus(taskWithProject) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.FocusTarget,
                                contentDescription = "Start Focus Mode",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Completion check button
                Surface(
                    shape = CircleShape,
                    color = if (isDone) colors.actionPillBackground else colors.circleButtonBackground,
                    border = if (isDone) null else colors.circleButtonBorder,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onStatusToggle(task.id, !isDone) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.Check,
                            contentDescription = if (isDone) "Mark Undone" else "Mark Done",
                            tint = if (isDone) colors.actionPillContent else colors.circleButtonTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Bottom chips row: Date / Time chip, Project chip, Subtasks pill, Reminder pill, Recurrence pill
            val hasChips = !task.dueStartDate.isNullOrBlank() || taskWithProject.projectName != null || task.totalSubtasksCount > 0 || task.reminderTimeMillis != null || !task.recurrenceRule.isNullOrBlank()
            if (hasChips) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Due Date / Range Chip
                    if (!task.dueStartDate.isNullOrBlank()) {
                        val dateLabel = if (!task.dueEndDate.isNullOrBlank() && task.dueEndDate != task.dueStartDate) {
                            "${task.dueStartDate} - ${task.dueEndDate}"
                        } else {
                            task.dueStartDate!!
                        }
                        val timeExtra = if (!task.startTime.isNullOrBlank()) {
                            " • ${task.startTime}" + if (!task.endTime.isNullOrBlank()) "-${task.endTime}" else ""
                        } else ""
                        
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
                                    imageVector = ModernIcons.RoundedCalendar,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$dateLabel$timeExtra",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    // 2. Project Chip
                    taskWithProject.projectName?.let { projName ->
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
                                    text = projName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 3. Subtasks Pill (Clickable to toggle inline list)
                    if (task.totalSubtasksCount > 0) {
                        val allSubtasksDone = task.completedSubtasksCount == task.totalSubtasksCount
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (allSubtasksDone) colors.actionPillBackground.copy(alpha = 0.15f) else colors.cardSurfaceSubtle,
                            border = if (allSubtasksDone) BorderStroke(1.dp, colors.actionPillBackground.copy(alpha = 0.35f)) else colors.cardBorder,
                            modifier = Modifier.clickable { isSubtasksExpanded = !isSubtasksExpanded }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Check,
                                    contentDescription = null,
                                    tint = if (allSubtasksDone) colors.actionPillBackground else colors.textSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${task.completedSubtasksCount}/${task.totalSubtasksCount}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (allSubtasksDone) colors.actionPillBackground else colors.textSecondary
                                )
                            }
                        }
                    }

                    // 4. Reminder Alert Pill
                    task.reminderTimeMillis?.let { reminderTime ->
                        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(reminderTime))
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
                                    imageVector = ModernIcons.Clock,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = timeStr,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    // 5. Recurrence Pill
                    val repeatLabel = RecurrenceHelper.getShortLabel(task.recurrenceRule)
                    if (repeatLabel != null) {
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
                                    imageVector = ModernIcons.RoundedRepeat,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = repeatLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Inline Subtasks Checklist
            if (isSubtasksExpanded && subtasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = colors.dividerColor)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subtasks.forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleSubtask?.invoke(task.id, st.id) }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (st.isDone) colors.actionPillBackground else colors.circleButtonBackground,
                                border = if (st.isDone) null else colors.circleButtonBorder,
                                modifier = Modifier.size(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (st.isDone) {
                                        Icon(
                                            imageVector = ModernIcons.Check,
                                            contentDescription = null,
                                            tint = colors.actionPillContent,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = st.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = if (st.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    fontWeight = if (st.isDone) FontWeight.Normal else FontWeight.Medium
                                ),
                                color = if (st.isDone) colors.textMuted else colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
    LongPressActionMenu(
        expanded = showContextMenu,
        onDismiss = { showContextMenu = false },
        actions = buildList {
            add(LongPressMenuAction("Edit") { showContextMenu = false; onClick() })
            add(LongPressMenuAction(if (isDone) "Mark Incomplete" else "Mark Complete") {
                showContextMenu = false
                onStatusToggle(task.id, !isDone)
            })
            if (onDelete != null) add(LongPressMenuAction("Delete", destructive = true) {
                showContextMenu = false
                onDelete(task.id)
            })
        }
    )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCardItem(
    noteWithRelated: NoteWithRelatedNames,
    onTogglePin: (noteId: String, isPinned: Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val note = noteWithRelated.note
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val dateDisplay = remember(note.lastEditedTime) {
        val now = System.currentTimeMillis()
        val diff = now - note.lastEditedTime
        when {
            diff < 60_000L -> "Just now"
            diff < 3600_000L -> "${diff / 60_000L}m ago"
            diff < 86400_000L -> "${diff / 3600_000L}h ago"
            else -> {
                val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
                sdf.format(Date(note.lastEditedTime))
            }
        }
    }

    val colors = AppTheme.colors
    val cardBg = colors.cardBackground
    val cardBorder = colors.cardBorder
    var showContextMenu by remember { mutableStateOf(false) }

    Box {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = { showContextMenu = true }),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            // Header Row: Title & Pin Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (note.isEncrypted) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Lock,
                                contentDescription = "Encrypted Note",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(12.dp)
                            )
                        }
                    }

                    Text(
                        text = if (note.title.isBlank()) "Untitled Note" else note.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (note.isPinned) {
                        NotesTokens.HeartActive.copy(alpha = 0.16f)
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    IconButton(
                        onClick = { onTogglePin(note.id, !note.isPinned) },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                        imageVector = if (note.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (note.isPinned) "Remove from favorites" else "Add to favorites",
                        tint = if (note.isPinned) NotesTokens.HeartActive else NotesTokens.HeartInactive,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Body preview
            if (note.isEncrypted) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0x18FFFFFF) else Color(0x0C000000),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Encrypted Vault",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 5.dp, bottom = 10.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Footer Row: Clean status badge + Date (never overflows in grid or list)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (badgeIcon, badgeText) = when {
                    note.reminderTimeMillis != null -> {
                        val isToday = android.text.format.DateUtils.isToday(note.reminderTimeMillis!!)
                        val timeStr = if (isToday) {
                            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(note.reminderTimeMillis!!))
                        } else {
                            SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(note.reminderTimeMillis!!))
                        }
                        ModernIcons.Clock to timeStr
                    }
                    noteWithRelated.projectName != null -> ModernIcons.RoundedFolder to noteWithRelated.projectName
                    noteWithRelated.taskName != null -> ModernIcons.Check to noteWithRelated.taskName
                    else -> null to null
                }

                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (note.reminderTimeMillis != null) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (badgeIcon != null) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(11.dp),
                                    tint = if (note.reminderTimeMillis != null) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = if (note.reminderTimeMillis != null) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = dateDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.5.sp
                    ),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
        }
    }
    LongPressActionMenu(
        expanded = showContextMenu,
        onDismiss = { showContextMenu = false },
        actions = buildList {
            add(LongPressMenuAction("Edit") { showContextMenu = false; onClick() })
            add(LongPressMenuAction(if (note.isPinned) "Remove from favorites" else "Add to favorites") {
                showContextMenu = false
                onTogglePin(note.id, !note.isPinned)
            })
            if (onDelete != null) add(LongPressMenuAction("Delete", destructive = true) {
                showContextMenu = false
                onDelete()
            })
        }
    )
    }
}
