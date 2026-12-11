package com.example.alivetasks.ui.daythread

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.roundToInt

internal const val CalendarStartHourKey = "calendar_start_hour"
internal const val CalendarEndHourKey = "calendar_end_hour"
private val CalendarBlockMinimum = 24.dp
private val CalendarTouchMinimum = 48.dp
private val CalendarHourLabelHeight = 22.dp
private val CalendarHourMarker = CalendarHourLabelHeight / 2
private val CalendarGutter = 52.dp
private val CalendarRail = 20.dp
private val CalendarBlockShape = RoundedCornerShape(8.dp)
private val GlassCalendarBlockRadius = 14.dp
private val GlassCalendarBlockShape = RoundedCornerShape(GlassCalendarBlockRadius)

private data class CalendarTask(
    val entry: TaskWithRelatedNames, val range: IntRange, val lane: Int, val visualEnd: Int
)

@Composable
private fun rangeTime(range: IntRange): String {
    val use24HourTime = LocalUse24HourTime.current
    return "${formatCalendarMinute(range.first, use24HourTime)}–${formatCalendarMinute(range.last, use24HourTime)}"
}

@Composable
private fun rangeLabel(range: IntRange) = "${rangeTime(range)} · ${range.last - range.first} min"

@Composable
internal fun FixedDayTimeline(
    tasks: List<TaskWithRelatedNames>,
    expanded: Boolean,
    day: LocalDate,
    dayStartHour: Int,
    dayEndHour: Int,
    editable: Boolean,
    drag: DayTaskDrag,
    estimate: (String) -> Int,
    onOpen: (Task) -> Unit,
    onFocus: (Task) -> Unit,
    onComplete: (TaskWithRelatedNames) -> Unit,
    onDrop: (Task, Offset) -> Unit,
    onCreate: (String, IntRange, String?, (Boolean) -> Unit) -> Unit,
    anytimeRow: @Composable (TaskWithRelatedNames, Boolean) -> Unit
) {
    var emoji by androidx.compose.runtime.saveable.rememberSaveable(day) { mutableStateOf<String?>(null) }
    val taskBlockShape = if (LocalHomeGlass.current) GlassCalendarBlockShape else CalendarBlockShape
    val gutter = if (LocalUse24HourTime.current) CalendarGutter else 62.dp
    val contentStart = gutter + CalendarRail + 16.dp
    val hourHeight = if (expanded) 108.dp else 54.dp
    val minimumVisualMinutes = kotlin.math.ceil(CalendarTouchMinimum / hourHeight * 60).toInt()
    val anytime = tasks.filter { parseThreadTime(it.task.startTime) == null }
    val laneEnds = mutableListOf<Int>()
    val scheduled = tasks.mapNotNull { entry ->
        val task = entry.task
        val startTime = parseThreadTime(task.startTime) ?: return@mapNotNull null
        val startDate = task.dueStartDate.orEmpty()
        val endDate = task.dueEndDate ?: startDate
        val date = day.toString()
        val start = if (date > startDate) 0 else (startTime.hour * 60 + startTime.minute).coerceAtMost(1439)
        val endTime = parseThreadTime(task.endTime)
        val end = when {
            date < endDate -> 1440
            endTime != null && (date > startDate || endTime > startTime) -> endTime.hour * 60 + endTime.minute
            else -> (start + taskDuration(task, estimate(task.id))).coerceAtMost(1440)
        }
        if (end > start) entry to (start..end) else null
    }.sortedBy { it.second.first }.map { (entry, range) ->
        val start = range.first
        val end = range.last
        val lane = laneEnds.indexOfFirst { it <= start }.takeIf { it >= 0 } ?: laneEnds.size
        CalendarTask(entry, start..end, lane, maxOf(end, start + minimumVisualMinutes)).also {
            if (lane == laneEnds.size) laneEnds.add(it.visualEnd) else laneEnds[lane] = it.visualEnd
        }
    }
    val laneCounts = mutableMapOf<String, Int>()
    var groupStart = 0
    while (groupStart < scheduled.size) {
        var groupEnd = groupStart + 1
        var endMinute = scheduled[groupStart].visualEnd
        while (groupEnd < scheduled.size && scheduled[groupEnd].range.first < endMinute) {
            endMinute = maxOf(endMinute, scheduled[groupEnd].visualEnd)
            groupEnd++
        }
        val group = scheduled.subList(groupStart, groupEnd)
        val count = group.maxOf { it.lane } + 1
        group.forEach { laneCounts[it.entry.task.id] = count }
        groupStart = groupEnd
    }
    val firstTaskHour = scheduled.firstOrNull()?.range?.first?.div(60)
    val lastTaskHour = scheduled.maxOfOrNull { (it.range.last - 1) / 60 }
    val firstHour = if (expanded || firstTaskHour == null) minOf(dayStartHour, firstTaskHour ?: dayStartHour) else firstTaskHour
    val lastHour = if (expanded || lastTaskHour == null) maxOf(dayEndHour - 1, lastTaskHour ?: dayEndHour - 1) else lastTaskHour
    val firstMinute = firstHour * 60
    val lastMinute = minOf(1439, (lastHour + 1) * 60)
    var draft by remember(drag) { mutableStateOf<IntRange?>(null) }
    var editing by remember(drag) { mutableStateOf(false) }
    var name by remember(drag) { mutableStateOf("") }
    var saving by remember(drag) { mutableStateOf(false) }
    var saveFailed by remember(drag) { mutableStateOf(false) }
    BackHandler(draft != null && !editing) { draft = null }
    if (anytime.isNotEmpty()) Row {
        Caption("Anytime", Modifier.width(gutter))
        Column(Modifier.weight(1f)) { anytime.forEachIndexed { i, entry -> anytimeRow(entry, i == 0) } }
    }
    val tapGrid = if (!editable) Modifier else Modifier.pointerInput(firstHour, lastHour, hourHeight, contentStart) {
        detectTapGestures { point ->
            if (point.x >= contentStart.toPx()) {
                val start = (firstMinute + ((point.y - CalendarHourMarker.toPx()) / hourHeight.toPx() * 4).toInt() * 15)
                    .coerceIn(firstMinute, lastMinute - 30)
                draft = start..(start + 30)
                saveFailed = false
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(hourHeight * (lastHour - firstHour + 1) + CalendarTouchMinimum + CalendarHourMarker).then(tapGrid)) {
        val usableWidth = (maxWidth - contentStart).coerceAtLeast(1.dp)
        val rail = IdleRail
        val paper = Paper
        val colors = scheduled.map { calendarTaskColor(it.entry.task) }
        Canvas(Modifier.offset(x = gutter).width(CalendarRail).fillMaxHeight()) {
            val x = center.x
            val dotOffset = CalendarHourMarker.toPx()
            fun marker(minute: Int) = Offset(x, ((minute - firstMinute) * hourHeight.toPx() / 60 + dotOffset)
                .coerceAtMost(size.height))
            fun dot(minute: Int, color: androidx.compose.ui.graphics.Color) {
                drawCircle(color, 5.5.dp.toPx(), marker(minute))
                drawCircle(paper, 2.5.dp.toPx(), marker(minute))
            }
            drawLine(rail, Offset(x, if (anytime.isEmpty()) dotOffset else 0f),
                Offset(x, marker((lastHour + 1) * 60).y), 2.dp.toPx())
            scheduled.forEachIndexed { index, event ->
                drawLine(colors[index], marker(event.range.first), marker(event.range.last), 2.dp.toPx())
            }
            for (hour in firstHour..lastHour) {
                val minute = hour * 60
                if (scheduled.none { it.range.first == minute }) {
                    val active = scheduled.indexOfFirst { minute >= it.range.first && minute < it.range.last }
                    dot(minute, colors.getOrElse(active) { rail })
                }
            }
            scheduled.forEachIndexed { index, event ->
                dot(event.range.first, colors[index])
                if (event.entry.task.status == "Done") {
                    val point = marker(event.range.first)
                    drawLine(colors[index], point + Offset(-3.dp.toPx(), 0f), point + Offset(-1.dp.toPx(), 2.dp.toPx()), 1.5.dp.toPx())
                    drawLine(colors[index], point + Offset(-1.dp.toPx(), 2.dp.toPx()), point + Offset(4.dp.toPx(), -3.dp.toPx()), 1.5.dp.toPx())
                }
            }
        }
        val markerInset = with(androidx.compose.ui.platform.LocalDensity.current) { CalendarHourMarker.toPx() }
        for (hour in firstHour..lastHour) {
            Row(Modifier.offset(y = hourHeight * (hour - firstHour))
                .fillMaxWidth().height(hourHeight)
                .onGloballyPositioned { drag.hours[hour] = Rect(it.positionInRoot() + Offset(0f, markerInset), Size(it.size.width.toFloat(), it.size.height.toFloat())) }) {
                Spacer(Modifier.width(gutter))
                Canvas(Modifier.weight(1f).fillMaxHeight()) {
                    val y = CalendarHourMarker.toPx()
                    drawLine(rail.copy(alpha = 0.30f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
            }
        }
        scheduled.forEach { event ->
            val entry = event.entry
            val task = entry.task
            val laneCount = laneCounts.getValue(task.id)
            val laneWidth = usableWidth / laneCount
            val blockHeight = maxOf(CalendarBlockMinimum, hourHeight * ((event.range.last - event.range.first) / 60f))
            key(task.id) {
                Box(Modifier.offset(x = contentStart + laneWidth * event.lane,
                    y = CalendarHourMarker + hourHeight * ((event.range.first - firstMinute) / 60f))
                    .width(laneWidth).height(maxOf(CalendarTouchMinimum, blockHeight))
                    .padding(horizontal = 4.dp).clip(taskBlockShape)) {
                    val content: @Composable () -> Unit = {
                        CalendarTaskBlock(
                            task, event.range, blockHeight, editable,
                            open = { onOpen(task) },
                            focus = { onFocus(task) },
                            complete = { onComplete(entry) }
                        )
                    }
                    if (editable && task.status != "Done" && (task.dueEndDate == null || task.dueEndDate == task.dueStartDate)) {
                        DraggableDayTask(task, drag, anytime = false, drop = onDrop, keepSourceVisible = true, content = content)
                    } else content()
                }
            }
        }
        CalendarTimeLabels(day, firstHour..lastHour, hourHeight, gutter)
        val moving = drag.active
        if (moving != null) {
            val duration = taskDuration(moving, estimate(moving.id)).coerceAtLeast(MinTaskDuration)
            val start = drag.timelineMinute(drag.point, duration)
            if (start != null && start >= firstMinute) {
                CalendarSelection(start..minOf(1439, start + duration), firstMinute, hourHeight, contentStart, preview = true,
                    title = moving.taskName)
            }
        } else draft?.let { range ->
            CalendarSelection(range, firstMinute, hourHeight, contentStart, preview = false, onEdit = { editing = true },
                resizeStart = { delta -> draft?.let { draft = (it.first + delta).coerceIn(firstMinute, it.last - MinTaskDuration)..it.last } },
                resizeEnd = { delta -> draft?.let { draft = it.first..(it.last + delta).coerceIn(it.first + MinTaskDuration, lastMinute) } })
        }
    }
    if (editing) draft?.let { range ->
        ThreadAlertDialog(
            onDismissRequest = { if (!saving) editing = false },
            title = { Text("Schedule task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rangeLabel(range), color = Muted)
                    IconTitleRow(emoji, "Task icon", !saving, onIconChange = { emoji = it }) {
                        OutlinedTextField(name, { name = it }, label = { Text("Task name") }, singleLine = true,
                            enabled = !saving, isError = saveFailed)
                    }
                    if (saveFailed) Text("Couldn’t save. Try again.", color = RailRed)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && !saving, onClick = {
                    saving = true
                    onCreate(name.trim(), range, emoji) { saved ->
                        saving = false
                        saveFailed = !saved
                        if (saved) { editing = false; draft = null; name = ""; emoji = null }
                    }
                }) { Text("Add task") }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { editing = false }) { Text("Back to selection") } }
        )
    }
}

@Composable
private fun calendarTaskColor(task: Task) = when {
    task.priority.equals("High", true) -> RailRed
    task.priority.equals("Low", true) -> Muted
    else -> Accent
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarTaskBlock(task: Task, range: IntRange, blockHeight: androidx.compose.ui.unit.Dp, editable: Boolean, open: () -> Unit, focus: () -> Unit, complete: () -> Unit) {
    val tint = calendarTaskColor(task)
    val done = task.status == "Done"
    val compact = blockHeight < 40.dp
    val actionWidth = if (!editable) 8.dp else if (done) 32.dp else 64.dp
    val label = rangeLabel(range)
    Box(Modifier.fillMaxSize()
        .semantics { contentDescription = label }
        .appHapticClickable(onClick = open)) {
        Row(
            Modifier.fillMaxWidth().height(blockHeight)
                .dayHomeGlass(GlassCalendarBlockRadius, tint.copy(alpha = 0.12f),
                    shape = if (LocalHomeGlass.current) GlassCalendarBlockShape else CalendarBlockShape)
                .padding(start = 8.dp, end = actionWidth),
            verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top
        ) {
            if (compact) {
                Text(task.taskName, Modifier.weight(1f),
                    color = Ink, fontWeight = FontWeight.Medium, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                Text(rangeTime(range),
                    Modifier.weight(0.85f, fill = false), color = Muted, fontSize = 10.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Column(Modifier.weight(1f).padding(top = 4.dp)) {
                    Text(task.taskName, Modifier.fillMaxWidth(),
                        color = Ink, fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(label, Modifier, color = Muted, fontSize = 10.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

            }
        }
        if (editable) {
            Row(Modifier.align(Alignment.TopEnd).height(CalendarTouchMinimum)) {
                if (!done) {
                    Box(
                        Modifier.width(32.dp).fillMaxHeight().appHapticClickable(onClick = focus),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(Modifier.height(minOf(blockHeight, CalendarTouchMinimum)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.PlayArrow, "Focus on ${task.taskName}", tint = Ink,
                                modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Box(
                    Modifier.width(32.dp).fillMaxHeight()
                        .semantics { contentDescription = if (done) "Reopen ${task.taskName}" else "Complete ${task.taskName}" }
                        .appHapticClickable(onClick = complete),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(Modifier.height(minOf(blockHeight, CalendarTouchMinimum)),
                        contentAlignment = Alignment.Center) {
                        if (done) {
                            CompletionTick(tint)
                        } else {
                            Icon(Icons.Outlined.RadioButtonUnchecked, null, tint = Ink,
                                modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarSelection(
    range: IntRange, firstMinute: Int, hourHeight: Dp, contentStart: Dp, preview: Boolean, title: String? = null,
    onEdit: () -> Unit = {}, resizeStart: (Int) -> Unit = {}, resizeEnd: (Int) -> Unit = {}
) {
    val height = hourHeight * ((range.last - range.first) / 60f)
    Box(Modifier.fillMaxWidth().offset(y = CalendarHourMarker + hourHeight * ((range.first - firstMinute) / 60f))
        .padding(start = contentStart + 4.dp, end = 4.dp)
        .height(if (preview) maxOf(height, CalendarBlockMinimum) else height)) {
        Box(Modifier.fillMaxWidth().height(height)
            .background(Accent.copy(alpha = 0.22f), CalendarBlockShape)
            .border(2.dp, Accent, CalendarBlockShape))
        if (preview) {
            Surface(
                Modifier.align(Alignment.TopStart).padding(start = 4.dp),
                shape = CalendarBlockShape, color = Tile
            ) {
                Text("${rangeLabel(range)}  ${title.orEmpty()}", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = Ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Text("+ Add · ${rangeLabel(range)}", Modifier.fillMaxHeight().align(Alignment.Center)
                .appHapticClickable(onClick = onEdit).wrapContentHeight(), color = Ink, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            CalendarResizeHandle("Drag start time", Modifier.align(Alignment.TopStart), Alignment.TopCenter, hourHeight, resizeStart)
            CalendarResizeHandle("Drag end time", Modifier.align(Alignment.BottomEnd), Alignment.BottomCenter, hourHeight, resizeEnd)
        }
    }
}

@Composable
private fun CalendarResizeHandle(label: String, modifier: Modifier, edge: Alignment, hourHeight: androidx.compose.ui.unit.Dp, resize: (Int) -> Unit) {
    val latestResize by rememberUpdatedState(resize)
    Box(modifier.size(48.dp).semantics { contentDescription = label }.pointerInput(hourHeight) {
        var distance = 0f
        var steps = 0
        detectVerticalDragGestures(onDragStart = { distance = 0f; steps = 0 }) { change, delta ->
            change.consume()
            distance += delta
            val target = (distance / (hourHeight.toPx() / 4)).roundToInt()
            if (target != steps) { latestResize((target - steps) * 15); steps = target }
        }
    }, contentAlignment = edge) {
        Box(Modifier.width(18.dp).height(5.dp).background(Accent, CircleShape))
    }
}


@Composable
private fun CalendarTimeLabels(day: LocalDate, hours: IntRange, hourHeight: Dp, gutter: Dp) {
    val use24HourTime = LocalUse24HourTime.current
    val currentTime = if (day == LocalDate.now()) {
        val time by produceState(ZonedDateTime.now(), day) {
            while (true) {
                val now = ZonedDateTime.now()
                value = now
                delay(60_000L - Math.floorMod(now.toInstant().toEpochMilli(), 60_000L))
            }
        }
        time.takeIf { it.toLocalDate() == day && it.hour in hours }
    } else null
    val currentMinute = currentTime?.let { it.hour * 60 + it.minute }
    val markerY = currentMinute?.let { CalendarHourMarker + hourHeight * ((it - hours.first * 60) / 60f) }

    for (hour in hours) {
        val top = hourHeight * (hour - hours.first)
        val center = top + CalendarHourMarker
        if (markerY == null || markerY >= center + CalendarHourLabelHeight ||
            markerY <= center - CalendarHourLabelHeight) {
            Box(Modifier.offset(y = top).width(gutter).height(CalendarHourLabelHeight),
                contentAlignment = Alignment.CenterStart) {
                Caption(formatCalendarMinute(hour * 60, use24HourTime))
            }
        }
    }

    if (currentMinute != null && markerY != null) {
        val label = formatCalendarMinute(currentMinute, use24HourTime)
        val tint = RailRed
        Canvas(Modifier.fillMaxWidth().height(10.dp).offset(y = markerY - 5.dp)) {
            val x = (gutter + CalendarRail / 2).toPx()
            val y = center.y
            drawLine(tint, Offset(x, y), Offset(size.width, y), 1.dp.toPx())
            drawCircle(tint, 3.dp.toPx(), Offset(x, y))
        }
        Box(
            Modifier.offset(y = markerY - CalendarHourLabelHeight / 2)
                .width(gutter).height(CalendarHourLabelHeight),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(label, Modifier.background(Paper)
                .semantics { contentDescription = "Current time $label" },
                color = tint, fontFamily = PlexMonoFamily, fontSize = 11.sp)
        }
    }
}
