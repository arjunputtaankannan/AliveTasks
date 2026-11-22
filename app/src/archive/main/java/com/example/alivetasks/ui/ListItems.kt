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

@Composable
fun TaskCardItem(
    taskWithProject: TaskWithRelatedNames,
    onStatusToggle: (taskId: String, isDone: Boolean) -> Unit,
    onClick: () -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((taskId: String, subtaskId: String) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    com.example.alivetasks.ui.screens.tasks.TasksTabCard(
        item = taskWithProject,
        onStatusToggle = onStatusToggle,
        onOpen = onClick,
        onStartFocus = onStartFocus,
        onToggleSubtask = onToggleSubtask,
        onDelete = onDelete
    )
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
                val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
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
                        val timeStr = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(note.reminderTimeMillis!!))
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
