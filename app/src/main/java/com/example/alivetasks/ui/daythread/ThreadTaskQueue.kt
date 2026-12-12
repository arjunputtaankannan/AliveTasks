package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal enum class QueueSort(val label: String) {
    Oldest("Oldest first"), Newest("Newest first"), Priority("Priority"), Title("Title A–Z")
}

internal fun queueComparator(
    sort: QueueSort,
    byAge: Comparator<TaskWithRelatedNames> = compareBy { it.task.createdTime }
): Comparator<TaskWithRelatedNames> = when (sort) {
    QueueSort.Oldest -> byAge
    QueueSort.Newest -> byAge.reversed()
    QueueSort.Priority -> compareBy<TaskWithRelatedNames> {
        when (it.task.priority.lowercase()) {
            "high" -> 0
            "medium" -> 1
            "low" -> 2
            else -> 3
        }
    }.then(byAge)
    QueueSort.Title -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.task.taskName }
}

internal fun inboxWaitingLabel(createdTime: Long, today: LocalDate): String {
    val captured = Instant.ofEpochMilli(createdTime).atZone(ZoneId.systemDefault()).toLocalDate()
    val days = java.time.temporal.ChronoUnit.DAYS.between(captured, today).coerceAtLeast(0)
    return if (days == 0L) "Added today" else "${days}d waiting"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QueueScheduleActions(
    today: LocalDate,
    entry: TaskWithRelatedNames,
    visit: (String) -> Unit,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit,
    compact: Boolean = false
) {
    val pickDate = LocalThemedDatePicker.current
    val actions = listOf(
        "Today" to { schedule(entry, today) },
        "Choose date" to { pickDate(today) { schedule(entry, it) } },
        "Assign" to { visit("Schedule/${entry.task.id}") }
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 4.dp)) {
        actions.forEachIndexed { index, (label, action) ->
            if (compact) {
                Box(
                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(TasksTabRadius))
                        .appHapticClickable(role = androidx.compose.ui.semantics.Role.Button, onClick = action),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    if (index == 0) {
                        Text(label, Modifier.background(ActionFill, RoundedCornerShape(TasksTabRadius))
                            .padding(horizontal = 8.dp, vertical = TasksActionVerticalPadding),
                            color = ActionLabel, fontFamily = ManropeFamily, fontSize = 11.sp)
                    } else {
                        ThreadGlassPanel(TasksTabRadius, horizontalEdgeHighlights = true) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = TasksActionVerticalPadding),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp)
                                Icon(
                                    androidx.compose.material.icons.Icons.Outlined.ArrowOutward,
                                    contentDescription = null, tint = Ink, modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Command(if (index == 0) label else "$label ↗", primary = index == 0, action = action)
            }
        }
    }
}
