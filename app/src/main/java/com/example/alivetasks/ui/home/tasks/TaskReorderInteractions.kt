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

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import java.time.LocalTime
import kotlin.math.roundToInt

internal const val MinTaskDuration = 5

internal class DayTaskDrag {
    var active by mutableStateOf<Task?>(null)
    var point by mutableStateOf(Offset.Zero)
    var inbox by mutableStateOf(Rect.Zero)
    var viewport = Rect.Zero
    var previewOrder by mutableStateOf<List<String>?>(null)
    var lastSwapY: Float? = null

    fun timelineMinute(point: Offset, duration: Int): Int? {
        if (inbox.contains(point)) return null
        val (hour, bounds) = hours.entries.firstOrNull { it.value.contains(point) && it.value.height > 0f }
            ?: return null
        val minute = hour * 60 + (point.y - bounds.top) / bounds.height * 60
        val grabMinutes = if (active?.startTime != null && cardSize.height > 0)
            (grabOffset.y / cardSize.height).coerceIn(0f, 1f) * duration else 0f
        val slot = ((minute - grabMinutes) / 15f).roundToInt() * 15
        val latestSlot = (1439 - duration) / 15 * 15
        return slot.coerceIn(0, latestSlot)
    }

    fun finish() {
        active = null
        previewOrder = null
        lastSwapY = null
        cardContent = null
    }
    var grabOffset = Offset.Zero
    var cardSize = IntSize.Zero
    var cardContent: (@Composable () -> Unit)? = null
    val tasks = mutableMapOf<String, Rect>()
    val hours = mutableStateMapOf<Int, Rect>()
    val anytime = mutableSetOf<String>()
}

@Composable
internal fun DraggableDayTask(
    task: Task,
    drag: DayTaskDrag,
    anytime: Boolean,
    drop: (Task, Offset) -> Unit,
    move: (Task, Offset) -> Unit = { _, _ -> },
    keepSourceVisible: Boolean = false,
    onHold: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val currentDrop by rememberUpdatedState(drop)
    val currentMove by rememberUpdatedState(move)
    val currentTask by rememberUpdatedState(task)
    val currentContent by rememberUpdatedState(content)
    val currentHold by rememberUpdatedState(onHold)
    val haptic = rememberAppHapticFeedback()
    var origin by remember { mutableStateOf(Offset.Zero) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    DisposableEffect(drag, task.id, anytime) {
        if (anytime) drag.anytime += task.id
        onDispose {
            drag.anytime -= task.id
            drag.tasks.remove(task.id)
            if (drag.active?.id == task.id) drag.finish()
        }
    }
    Column(
        Modifier.fillMaxWidth().alpha(if (drag.active?.id == task.id) { if (keepSourceVisible) 0.35f else 0f } else 1f)
            .onGloballyPositioned {
                origin = it.positionInRoot()
                measuredSize = it.size
                drag.tasks[task.id] = it.boundsInRoot()
            }
            .pointerInput(drag, task.id) {
                var pressPoint = Offset.Zero
                var moved = false
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        drag.grabOffset = it
                        drag.cardSize = measuredSize
                        drag.cardContent = currentContent
                        pressPoint = origin + it
                        drag.point = pressPoint
                        moved = false
                        drag.active = currentTask
                        haptic()
                    },
                    onDrag = { change, delta ->
                        change.consume()
                        drag.point += delta
                        if ((drag.point - pressPoint).getDistance() >= viewConfiguration.touchSlop) moved = true
                        currentMove(currentTask, drag.point)
                    },
                    onDragEnd = {
                        val hold = currentHold
                        if (hold != null && !moved) hold()
                        else currentDrop(currentTask, drag.point)
                        drag.finish()
                    },
                    onDragCancel = {
                        if (!moved && drag.active?.id == currentTask.id) currentHold?.invoke()
                        drag.finish()
                    }
                )
            }
    ) { content() }
}

@Composable
internal fun TaskDragOverlay(drag: DayTaskDrag, modifier: Modifier = Modifier, showCard: Boolean = true, plainCard: Boolean = false) {
    if (drag.active == null) return
    val overInbox = drag.inbox.contains(drag.point)
    val targetColor by animateColorAsState(if (overInbox) ActionFill else Tile, label = "Inbox drop target")
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(1f).navigationBarsPadding().padding(bottom = 14.dp)
                .onGloballyPositioned { drag.inbox = it.boundsInRoot() },
            shape = RoundedCornerShape(16.dp),
            color = targetColor,
            shadowElevation = 4.dp
        ) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val color = if (overInbox) ActionLabel else Ink
                Icon(Icons.Outlined.Inbox, contentDescription = null, tint = color)
                Text(if (overInbox) "Release to move to Inbox" else "Drop in Inbox", color = color)
            }
        }
        val card = drag.cardContent
        if (showCard && card != null && drag.cardSize.width > 0) {
            val cardWidth = with(density) { drag.cardSize.width.toDp() }
            val contentPadding = if (plainCard) 0.dp else 8.dp
            val preview = Modifier.offset {
                    val inset = contentPadding.toPx()
                    val point = drag.point - origin - drag.grabOffset - Offset(inset, inset)
                    IntOffset(point.x.roundToInt(), point.y.roundToInt())
                }.width(cardWidth + contentPadding * 2).alpha(if (overInbox) 0.35f else 1f)
            if (plainCard) Box(preview) { card() }
            else Surface(preview, shape = RoundedCornerShape(12.dp), color = Tile, shadowElevation = 6.dp) {
                Box(Modifier.padding(contentPadding)) { card() }
            }
        }
    }
}

internal fun scheduledTaskMinutes(task: Task, day: java.time.LocalDate? = null): Int? {
    val startDate = task.dueStartDate.parseLocalDateOrNull() ?: return null
    val endDate = task.dueEndDate.parseLocalDateOrNull() ?: startDate
    val start = parseThreadTime(task.startTime) ?: return null
    val end = parseThreadTime(task.endTime) ?: return null
    val from = startDate.atTime(start)
    val until = endDate.atTime(end)
    if (until <= from) return null
    val visibleStart = if (day == null) from else maxOf(from, day.atStartOfDay())
    val visibleEnd = if (day == null) until else minOf(until, day.plusDays(1).atStartOfDay())
    return java.time.Duration.between(visibleStart, visibleEnd).toMinutes()
        .takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
}

internal fun taskDuration(task: Task, fallback: Int): Int {
    val start = parseThreadTime(task.startTime)
    val end = parseThreadTime(task.endTime)
    val legacy = if (start != null && end != null && end > start)
        java.time.Duration.between(start, end).toMinutes().toInt() else fallback
    return (scheduledTaskMinutes(task) ?: legacy).coerceIn(1, 1439)
}

@Composable
internal fun taskScheduleLabel(task: Task, estimate: Int?): String {
    val use24HourTime = LocalUse24HourTime.current
    val start = parseThreadTime(task.startTime)
    val end = parseThreadTime(task.endTime)?.takeIf { start != null && it > start }
    val endDate = task.dueEndDate
    if (endDate != null && endDate != task.dueStartDate) {
        val from = listOfNotNull(task.dueStartDate?.let { shortDate(it) }, start?.formatThreadTime(use24HourTime)).joinToString(" ")
        val until = listOfNotNull(shortDate(endDate), parseThreadTime(task.endTime)?.formatThreadTime(use24HourTime)).joinToString(" ")
        return "$from → $until"
    }
    val duration = estimate ?: end?.let { java.time.Duration.between(start, it).toMinutes().toInt() }
    val time = when {
        start == null -> "Anytime"
        end != null -> "${start.formatThreadTime(use24HourTime)}–${end.formatThreadTime(use24HourTime)}"
        else -> start.formatThreadTime(use24HourTime)
    }
    return "$time · " + (duration?.let { "$it min" } ?: "Set duration")
}

@Composable
internal fun TaskDurationHandle(task: Task, estimate: Int?, showSchedule: Boolean, save: (LocalTime?, Int) -> Unit) {
    val start = parseThreadTime(task.startTime)
    val end = parseThreadTime(task.endTime)
    val hasDuration = estimate != null || (start != null && end != null && end > start)
    val duration = taskDuration(task, estimate ?: 20)
    val maxDuration = if (start == null) 1439 else 1439 - (start.hour * 60 + start.minute)
    if (maxDuration < MinTaskDuration && !showSchedule) return
    val latestSave by rememberUpdatedState(save)
    var preview by remember(task.id, duration) { mutableIntStateOf(duration) }
    var resizing by remember(task.id, duration) { mutableStateOf(false) }
    var editing by remember(task.id) { mutableStateOf(false) }
    var minutes by remember(task.id) { mutableStateOf("") }
    var startInput by remember(task.id) { mutableStateOf("") }
    if (editing) {
        val selectedStart = if (showSchedule) parseThreadTime(startInput) else start
        val startInvalid = showSchedule && startInput.isNotBlank() && selectedStart == null
        val limit = selectedStart?.let { 1439 - it.hour * 60 - it.minute } ?: 1439
        val valid = minutes.toIntOrNull()?.takeIf { !startInvalid && it in MinTaskDuration..limit }
        val endPreview = if (valid != null) selectedStart?.plusMinutes(valid.toLong()) else null
        ThreadAlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(if (showSchedule) "Task schedule" else "Task duration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showSchedule) {
                    OutlinedTextField(startInput, { startInput = it.take(5) },
                        label = { Text("Start (HH:mm, optional)") }, singleLine = true, isError = startInvalid)
                    if (endPreview != null) Text("$selectedStart–$endPreview", color = Muted)
                }
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { minutes = it.filter(Char::isDigit).take(4) },
                    label = { Text("Minutes") },
                    supportingText = { Text("Enter $MinTaskDuration to $limit minutes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                }
            },
            confirmButton = {
                TextButton(enabled = valid != null, onClick = {
                    valid?.let { latestSave(selectedStart, it) }
                    editing = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
            containerColor = Paper
        )
    }
    val scheduleLabel = if (showSchedule) taskScheduleLabel(task, estimate) else null
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(HomeControlRadius))
            .then(if (showSchedule) Modifier else Modifier.pointerInput(task.id, duration, maxDuration) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f; resizing = true },
                    onDragEnd = {
                        if (preview != duration || !hasDuration) latestSave(start, preview)
                        resizing = false
                        preview = duration
                    },
                    onDragCancel = { preview = duration; resizing = false }
                ) { change, delta ->
                    change.consume()
                    dy += delta
                    preview = (duration + (dy / 24.dp.toPx()).roundToInt() * 15).coerceIn(MinTaskDuration, maxDuration)
                }
            }).semantics { contentDescription = if (scheduleLabel != null) "Edit schedule, $scheduleLabel" else if (hasDuration || resizing) "Task duration, $preview minutes" else "Set task duration" }
                .appHapticClickable(role = Role.Button) {
                    startInput = start?.toString().orEmpty()
                    minutes = if (hasDuration) duration.toString() else ""
                    editing = true
                },
        contentAlignment = Alignment.Center
    ) {
        ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
            Row(
                Modifier.heightIn(min = 32.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (showSchedule) Icons.Outlined.Schedule else Icons.Outlined.UnfoldMore, null, tint = Accent, modifier = Modifier.size(13.dp))
                Text(scheduleLabel ?: if (hasDuration || resizing) "$preview min" else "Set time", color = Ink, fontSize = 11.sp)
            }
        }
    }
}
