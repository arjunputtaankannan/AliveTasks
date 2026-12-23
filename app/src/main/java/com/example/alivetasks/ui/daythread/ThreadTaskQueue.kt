package com.example.alivetasks.ui.daythread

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
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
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
    val local = Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault())
    val datePattern = if (local.year == LocalDate.now().year) "MMM d" else "MMM d yyyy"
    return "${local.format(java.time.format.DateTimeFormatter.ofPattern(datePattern))} · ${local.toLocalTime().formatThreadTime(use24HourTime)}"
}

@Composable
internal fun TaskRowScheduleEditor(
    task: Task,
    today: LocalDate,
    vm: MainViewModel,
    trigger: @Composable (() -> Unit) -> Unit
) {
    val feedback = LocalThreadFeedback.current
    ListScheduleButton(task, today, estimate = null, trigger = trigger) { from, until, start, end, repeat ->
        vm.setDayThreadSchedule(task.id, from.toString(), start?.toString(), end?.toString(), until.toString(), repeat) { saved ->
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
            if (task.projectId == null) TaskActionLink("Assign project", dense = true, onClick = assign)
            if (showMoveToday) TaskActionLink("Move to today", primary = true, dense = true) { schedule(entry, today) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PastTaskMoveActions(
    task: Task,
    today: LocalDate,
    plan: DayPlan,
    vm: MainViewModel,
    feedback: (String) -> Unit,
    chooseDate: () -> Unit,
    showChooseDate: Boolean = true,
    leadingLabel: String? = null
) {
    val secondaryTint = if (LocalHomeGlass.current && com.example.alivetasks.ui.theme.LocalDarkAppearance.current) {
        Ink.copy(alpha = .74f)
    } else Muted
    val moveToInbox = {
            vm.setDayThreadSchedule(task.id, null, null, null) { saved ->
                feedback(if (saved) "Moved to Inbox" else "Couldn’t move task to Inbox")
            }
        }
    val moveToToday = {
            val startDate = task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val endDate = task.dueEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val span = if (startDate != null && endDate != null) {
                java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(0)
            } else 0
            vm.setDayThreadSchedule(
                task.id, today.toString(), task.startTime, task.endTime, today.plusDays(span).toString()
            ) { saved ->
                if (saved) plan.estimateFor(task)?.let { plan.forDate(today).allocate(task.id, it) }
                feedback(if (saved) "Moved to today" else "Couldn’t move task to today")
            }
        }
    if (leadingLabel != null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Caption(leadingLabel, Modifier.weight(1f))
            TaskActionLink("Move to Inbox", dense = true, onClick = moveToInbox)
            TaskActionLink("Move to today", primary = true, dense = true, onClick = moveToToday)
        }
    } else FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (showChooseDate) TaskActionLink("Choose a date", tint = secondaryTint, onClick = chooseDate)
        TaskActionLink("Move to Inbox", tint = secondaryTint, onClick = moveToInbox)
        TaskActionLink("Move to today", primary = true, onClick = moveToToday)
    }
}

@Composable
internal fun TaskQueueAction(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (primary) {
            Text(
                label, Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill)
                    .padding(horizontal = 8.dp, vertical = TasksActionVerticalPadding),
                color = ActionLabel, fontFamily = ManropeFamily, fontSize = 11.sp
            )
        } else {
            ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = TasksActionVerticalPadding),
                    verticalAlignment = Alignment.CenterVertically,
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
}
