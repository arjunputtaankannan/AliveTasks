package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.util.RecurrenceHelper
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun TasksTabCard(
    item: TaskWithRelatedNames,
    onStatusToggle: (String, Boolean) -> Unit,
    onOpen: () -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)?,
    onToggleSubtask: ((String, String) -> Unit)?,
    onDelete: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val task = item.task
    val completed = task.status.equals("Done", ignoreCase = true)
    val priorityAccent = when (task.priority.lowercase()) {
        "high", "must do" -> NotesTokens.PriorityHigh
        "low", "nice to do" -> NotesTokens.PriorityLow
        else -> NotesTokens.PriorityMedium
    }
    var expandedSubtasks by remember(task.id) { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(NotesTokens.CardRadius)

    androidx.compose.foundation.layout.Box(modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth()
                .clip(shape)
                .combinedClickable(onClick = onOpen, onLongClick = { showMenu = true }),
            shape = shape,
            color = NotesTokens.Surface,
            border = BorderStroke(NotesTokens.Space1, NotesTokens.Hairline)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space9),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space6)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)) {
                    Surface(
                        modifier = Modifier.size(NotesTokens.Space22).clip(RoundedCornerShape(NotesTokens.Space7))
                            .clickable { onStatusToggle(task.id, !completed) },
                        shape = RoundedCornerShape(NotesTokens.Space7),
                        color = if (completed) NotesTokens.OkGreen else Color.Transparent,
                        border = if (completed) null else BorderStroke(1.dp, NotesTokens.TextFaint)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            if (completed) Icon(Icons.Filled.Check, "Mark incomplete", tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space14))
                        }
                    }
                    androidx.compose.foundation.layout.Box(
                        Modifier.width(NotesTokens.Space3).height(30.dp).clip(CircleShape).background(priorityAccent)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                        Text(
                            task.taskName.ifBlank { "Untitled task" },
                            color = if (completed) NotesTokens.TextTertiary else NotesTokens.TextPrimary,
                            fontSize = NotesTokens.Type14,
                            lineHeight = NotesTokens.Type17,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val secondary = task.taskDescription?.takeIf(String::isNotBlank)
                        if (secondary != null) {
                            Text(secondary, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10_5, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            Text(task.priority.ifBlank { "Medium" }, color = priorityAccent, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                    if (!completed && onStartFocus != null) {
                        Surface(
                            modifier = Modifier.size(NotesTokens.Space30).clip(RoundedCornerShape(NotesTokens.Space9))
                                .clickable(onClickLabel = "Start focus", onClick = { onStartFocus.invoke(item) }),
                            shape = RoundedCornerShape(NotesTokens.Space9),
                            color = NotesTokens.SurfaceRaised
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(ModernIcons.FocusTarget, "Start focus", tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space16))
                            }
                        }
                    }
                }

                val hasMetadata = !task.dueStartDate.isNullOrBlank() || item.projectName != null || task.reminderTimeMillis != null ||
                    !task.recurrenceRule.isNullOrBlank() || task.totalSubtasksCount > 0
                if (hasMetadata) {
                    FlowRow(
                        modifier = Modifier.padding(start = NotesTokens.Space32),
                        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5),
                        verticalArrangement = Arrangement.spacedBy(NotesTokens.Space4)
                    ) {
                        taskDateLabel(task.dueStartDate, task.dueEndDate)?.let { TaskMetadataChip(Icons.Filled.CalendarMonth, it) }
                        item.projectName?.let { TaskMetadataChip(Icons.Filled.Folder, it) }
                        task.reminderTimeMillis?.let { millis ->
                            TaskMetadataChip(ModernIcons.Clock, SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(millis)))
                        }
                        RecurrenceHelper.getShortLabel(task.recurrenceRule)?.let { TaskMetadataChip(ModernIcons.RoundedRepeat, it) }
                        if (task.totalSubtasksCount > 0) {
                            val subtasksDone = task.completedSubtasksCount == task.totalSubtasksCount
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(NotesTokens.Space8)).clickable { expandedSubtasks = !expandedSubtasks },
                                color = if (subtasksDone) NotesTokens.OkGreen.copy(alpha = .12f) else NotesTokens.SurfaceRaised,
                                shape = RoundedCornerShape(NotesTokens.Space8)
                            ) {
                                Row(Modifier.padding(horizontal = NotesTokens.Space7, vertical = NotesTokens.Space4), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
                                    Icon(ModernIcons.Check, null, tint = if (subtasksDone) NotesTokens.OkGreen else NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space11))
                                    Text("${task.completedSubtasksCount}/${task.totalSubtasksCount}", color = if (subtasksDone) NotesTokens.OkGreen else NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (expandedSubtasks && task.subtasks.isNotEmpty()) {
                    HorizontalDivider(color = NotesTokens.Hairline)
                    Column(Modifier.padding(start = NotesTokens.Space32), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                        task.subtasks.forEach { subtask ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space7))
                                    .clickable(enabled = onToggleSubtask != null) { onToggleSubtask?.invoke(task.id, subtask.id) }
                                    .padding(vertical = NotesTokens.Space4),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
                            ) {
                                Surface(
                                    modifier = Modifier.size(NotesTokens.Space18),
                                    shape = RoundedCornerShape(NotesTokens.Space5),
                                    color = if (subtask.isDone) NotesTokens.OkGreen else Color.Transparent,
                                    border = if (subtask.isDone) null else BorderStroke(1.dp, NotesTokens.TextFaint)
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        if (subtask.isDone) Icon(Icons.Filled.Check, null, tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space12))
                                    }
                                }
                                Text(
                                    subtask.title,
                                    modifier = Modifier.weight(1f),
                                    color = if (subtask.isDone) NotesTokens.TextTertiary else NotesTokens.TextSecondary,
                                    fontSize = NotesTokens.Type11,
                                    textDecoration = if (subtask.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            shape = RoundedCornerShape(NotesTokens.Space14),
            containerColor = NotesTokens.SurfaceRaised,
            tonalElevation = 0.dp
        ) {
            DropdownMenuItem(
                text = { Text("Edit task", color = NotesTokens.TextPrimary) },
                leadingIcon = { Icon(Icons.Filled.Edit, null, tint = NotesTokens.TextSecondary) },
                onClick = { showMenu = false; onOpen() }
            )
            DropdownMenuItem(
                text = { Text(if (completed) "Mark active" else "Mark complete", color = NotesTokens.TextPrimary) },
                leadingIcon = { Icon(Icons.Filled.Check, null, tint = NotesTokens.TextSecondary) },
                onClick = { showMenu = false; onStatusToggle(task.id, !completed) }
            )
            if (onDelete != null) {
                HorizontalDivider(color = NotesTokens.Hairline)
                DropdownMenuItem(
                    text = { Text("Delete task", color = NotesTokens.Destructive) },
                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, tint = NotesTokens.Destructive) },
                    onClick = { showMenu = false; onDelete.invoke(task.id) }
                )
            }
        }
    }
}

@Composable
private fun TaskMetadataChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space8)) {
        Row(
            Modifier.padding(horizontal = NotesTokens.Space7, vertical = NotesTokens.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)
        ) {
            Icon(icon, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space11))
            Text(label, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun taskDateLabel(startDate: String?, endDate: String?): String? {
    val start = startDate?.takeIf(String::isNotBlank) ?: return null
    fun format(value: String) = runCatching {
        LocalDate.parse(value).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }.getOrDefault(value)
    val formattedStart = format(start)
    val end = endDate?.takeIf { it.isNotBlank() && it != start } ?: return formattedStart
    return "$formattedStart – ${format(end)}"
}
