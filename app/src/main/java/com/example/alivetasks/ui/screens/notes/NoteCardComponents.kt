package com.example.alivetasks.ui.screens.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.ui.LongPressActionMenu
import com.example.alivetasks.ui.LongPressMenuAction
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimelineNoteRow(
    noteWithRelated: NoteWithRelatedNames,
    onTogglePin: (String, Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null
) {
    val note = noteWithRelated.note
    val colors = AppTheme.colors
    var showContextMenu by remember { mutableStateOf(false) }

    val timeLabel = remember(note.lastEditedTime) {
        val now = System.currentTimeMillis()
        val diff = now - note.lastEditedTime
        when {
            diff < 60_000L -> "Just now"
            diff < 3600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L && android.text.format.DateUtils.isToday(note.lastEditedTime) -> {
                val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
                "Today, ${sdf.format(Date(note.lastEditedTime))}"
            }
            else -> {
                val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                sdf.format(Date(note.lastEditedTime))
            }
        }
    }

    val cardBg = remember(note.colorHex, colors) { colors.tintedCardBackground(note.colorHex) }
    val cardBorderStroke = remember(note.colorHex, colors) { colors.tintedCardBorder(note.colorHex) }

    Box(modifier = modifier.fillMaxWidth()) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(onClick = onClick, onLongClick = { showContextMenu = true }),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = cardBorderStroke,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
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
                Surface(
                    shape = CircleShape,
                    color = when {
                        note.isEncrypted -> Color(0xFF3B82F6).copy(alpha = 0.14f)
                        noteWithRelated.taskName != null -> Color(0xFF10B981).copy(alpha = 0.14f)
                        note.reminderTimeMillis != null -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                        else -> colors.cardSurfaceSubtle
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                note.isEncrypted -> ModernIcons.Lock
                                noteWithRelated.taskName != null -> ModernIcons.Check
                                note.reminderTimeMillis != null -> ModernIcons.Bell
                                else -> ModernIcons.RoundedNote
                            },
                            contentDescription = null,
                            tint = when {
                                note.isEncrypted -> Color(0xFF60A5FA)
                                noteWithRelated.taskName != null -> Color(0xFF34D399)
                                note.reminderTimeMillis != null -> Color(0xFFFBBF24)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (note.title.isBlank()) "Untitled Note" else note.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleText = when {
                        note.isEncrypted -> "Encrypted secure note"
                        noteWithRelated.projectName != null && note.content.isNotBlank() ->
                            "${noteWithRelated.projectName} · ${note.content.replace('\n', ' ')}"
                        noteWithRelated.projectName != null -> noteWithRelated.projectName
                        note.content.isNotBlank() -> note.content.replace('\n', ' ')
                        else -> "Empty note"
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onTogglePin(note.id, !note.isPinned) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (note.isPinned) ModernIcons.Pin else ModernIcons.Pin,
                        contentDescription = if (note.isPinned) "Unpin Note" else "Pin Note",
                        tint = if (note.isPinned) Color(0xFFF59E0B) else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (note.isPinned) {
                        val pinColor = if (colors.isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (colors.isDark) Color(0xFF452E1B) else Color(0xFFFEF3C7)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Pin,
                                    contentDescription = null,
                                    tint = pinColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pinned",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = pinColor
                                )
                            }
                        }
                    }

                    if (note.isEncrypted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Vault",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (note.reminderTimeMillis != null) {
                        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(note.reminderTimeMillis!!))
                        val clockColor = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Clock,
                                    contentDescription = null,
                                    tint = clockColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = clockColor
                                )
                            }
                        }
                    }

                    if (noteWithRelated.projectName != null) {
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
                                    text = noteWithRelated.projectName!!,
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp
                        ),
                        color = colors.textMuted
                    )

                    noteWithRelated.projectName?.let { projName ->
                        val initials = projName.take(2).uppercase()
                        Surface(
                            shape = CircleShape,
                            color = colors.cardSurfaceSubtle,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = colors.textSecondary
                                )
                            }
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
            add(LongPressMenuAction(if (note.isPinned) "Unpin" else "Pin") {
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
