package com.example.alivetasks.ui.home.tasks
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull

import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal enum class QueueSort(val label: String) {
    Oldest("Oldest first"), Newest("Newest first"), Priority("Priority"), Title("Title A–Z")
}

internal fun dayTaskOrder(order: List<String>): Comparator<TaskWithRelatedNames> {
    val ranks = order.withIndex().associate { it.value to it.index }
    return compareBy<TaskWithRelatedNames> { ranks[it.task.id] ?: Int.MAX_VALUE }
        .thenBy { it.task.startTime ?: "24:00" }
}

internal fun queueComparator(
    sort: QueueSort,
    byAge: Comparator<TaskWithRelatedNames> = compareBy { it.task.createdTime }
): Comparator<TaskWithRelatedNames> = when (sort) {
    QueueSort.Oldest -> byAge
    QueueSort.Newest -> byAge.reversed()
    QueueSort.Priority -> compareBy<TaskWithRelatedNames> { priorityGroupRank(it.task.priority) }.then(byAge)
    QueueSort.Title -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.task.taskName }
}

internal fun inboxWaitingLabel(createdTime: Long, today: LocalDate): String {
    val captured = Instant.ofEpochMilli(createdTime).atZone(ZoneId.systemDefault()).toLocalDate()
    val days = java.time.temporal.ChronoUnit.DAYS.between(captured, today).coerceAtLeast(0)
    return if (days == 0L) "Added today" else "${days}d waiting"
}

internal fun taskTimestampLabel(value: Long, use24HourTime: Boolean): String {
    return formatThreadTimestamp(value, use24HourTime, TimestampStyle.CONTEXTUAL_DATE_TIME)
}

internal typealias SaveTaskSchedule = (
    taskId: String, date: String?, start: String?, end: String?,
    endDate: String?, repeatRule: String?, onSaved: (Boolean) -> Unit
) -> Unit

@Composable
internal fun TaskRowScheduleEditor(
    task: Task,
    today: LocalDate,
    saveSchedule: SaveTaskSchedule,
    trigger: @Composable (() -> Unit) -> Unit
) {
    val feedback = LocalThreadFeedback.current
    ListScheduleButton(task, today, estimate = null, trigger = trigger) { from, until, start, end, repeat ->
        saveSchedule(task.id, from.toString(), start?.toString(), end?.toString(), until.toString(), repeat) { saved ->
            feedback(if (saved) "Schedule updated" else "Couldn’t update the task time")
        }
    }
}

@Composable
internal fun QueueScheduleActions(
    today: LocalDate,
    entry: TaskWithRelatedNames,
    visit: (String) -> Unit,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit,
    waitingLabel: String? = null,
    showMoveToday: Boolean = false
) {
    val task = entry.task
    val assign = { visit("Assign project/${task.id}") }
    if (waitingLabel != null || task.projectId == null || showMoveToday) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (waitingLabel != null) Caption(waitingLabel, Modifier.weight(1f))
            else Spacer(Modifier.weight(1f))
            if (task.projectId == null) {
                TaskActionLink("Assign project", dense = true, icon = ModernIcons.RoundedFolder, onClick = assign)
            }
            if (showMoveToday) {
                TaskActionLink("Move to today", primary = true, dense = true, icon = ModernIcons.RoundedCalendar) {
                    schedule(entry, today)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PastTaskMoveActions(
    task: Task,
    today: LocalDate,
    plan: DayPlan,
    saveSchedule: SaveTaskSchedule,
    feedback: (String) -> Unit,
    chooseDate: () -> Unit,
    showChooseDate: Boolean = true,
    leadingLabel: String? = null
) {
    val secondaryTint = if (LocalHomeGlass.current && com.example.alivetasks.ui.theme.LocalDarkAppearance.current) {
        Ink.copy(alpha = .74f)
    } else Muted
    val moveToInbox = {
            saveSchedule(task.id, null, null, null, null, null) { saved ->
                feedback(if (saved) "Moved to Inbox" else "Couldn’t move task to Inbox")
            }
        }
    val moveToToday = {
            val startDate = task.dueStartDate.parseLocalDateOrNull()
            val endDate = task.dueEndDate.parseLocalDateOrNull()
            val span = if (startDate != null && endDate != null) {
                java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(0)
            } else 0
            saveSchedule(
                task.id, today.toString(), task.startTime, task.endTime, today.plusDays(span).toString(), null
            ) { saved ->
                if (saved) plan.estimateFor(task)?.let { plan.forDate(today).allocate(task.id, it) }
                feedback(if (saved) "Moved to today" else "Couldn’t move task to today")
            }
        }
    if (leadingLabel != null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Caption(leadingLabel, Modifier.weight(1f))
            TaskActionLink("Move to Inbox", dense = true, icon = ModernIcons.Inbox, onClick = moveToInbox)
            TaskActionLink("Move to today", primary = true, dense = true, icon = ModernIcons.RoundedCalendar, onClick = moveToToday)
        }
    } else FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (showChooseDate) {
            TaskActionLink("Choose a date", tint = secondaryTint, icon = ModernIcons.RoundedCalendar, onClick = chooseDate)
        }
        TaskActionLink("Move to Inbox", tint = secondaryTint, icon = ModernIcons.Inbox, onClick = moveToInbox)
        TaskActionLink("Move to today", primary = true, icon = ModernIcons.RoundedCalendar, onClick = moveToToday)
    }
}

