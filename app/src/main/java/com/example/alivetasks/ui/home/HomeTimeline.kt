package com.example.alivetasks.ui.home
import com.example.alivetasks.reminder.titleReminderMode
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.roundToInt

internal const val CalendarStartHourKey = "calendar_start_hour"
internal const val CalendarEndHourKey = "calendar_end_hour"
private val CalendarBlockMinimum = 24.dp
private const val CalendarSlotMinutes = 15
private const val CalendarDraftMinutes = 30
private val CalendarTouchMinimum = 48.dp
private val CalendarHourLabelHeight = 22.dp
private val CalendarHourMarker = CalendarHourLabelHeight / 2
private val CalendarGutter = 40.dp
private val CalendarRail = 12.dp
private val CalendarBlockShape = RoundedCornerShape(HomeControlRadius)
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
    canPlan: Boolean,
    focusedTaskId: String?,
    focusPaused: Boolean,
    dayStartHour: Int,
    dayEndHour: Int,
    drag: DayTaskDrag,
    estimate: (String) -> Int,
    onOpen: (Task) -> Unit,
    onDrop: (Task, Offset) -> Unit,
    onReschedule: (Task, IntRange, (Boolean) -> Unit) -> Unit,
    onCreate: (String, IntRange, String?, String, (Boolean) -> Unit) -> Unit
) {
    var emoji by androidx.compose.runtime.saveable.rememberSaveable(day) { mutableStateOf<String?>(null) }
    val taskBlockShape = if (LocalHomeGlass.current) GlassCalendarBlockShape else CalendarBlockShape
    val gutter = if (LocalUse24HourTime.current) CalendarGutter else 52.dp
    val contentStart = gutter + CalendarRail + 4.dp
    val hourHeight = if (expanded) 108.dp else 54.dp
    val minimumVisualMinutes = kotlin.math.ceil(CalendarTouchMinimum / hourHeight * 60).toInt()
    val allDay = tasks.filter { parseThreadTime(it.task.startTime) == null }
        .sortedBy { it.task.status == "Done" }
    fun focusStatus(task: Task): String? =
        if (task.id == focusedTaskId && task.status != "Done") {
            if (focusPaused) "Focus paused" else "Focusing"
        } else null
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
    val lastDraftMinute = minOf(1440 - CalendarSlotMinutes, (lastHour + 1) * 60)
    var draft by remember(drag, day) { mutableStateOf<IntRange?>(null) }
    var resizingTask by remember(drag, day) { mutableStateOf<Task?>(null) }
    var editing by remember(drag) { mutableStateOf(false) }
    var name by remember(drag) { mutableStateOf("") }
    var priority by remember(drag) { mutableStateOf(TaskPriority.NiceToDo.label) }
    var saving by remember(drag) { mutableStateOf(false) }
    var saveFailed by remember(drag) { mutableStateOf(false) }
    BackHandler(draft != null && !editing) {
        if (!saving) {
            draft = null
            resizingTask = null
        }
    }
    if (allDay.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Caption("All day", Modifier.width(contentStart).padding(top = 10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                allDay.forEach { entry ->
                    val task = entry.task
                    key(task.id) {
                        val content: @Composable () -> Unit = {
                            AllDayCalendarTask(task, focusStatus(task), pastDate = !canPlan,
                                todayEssential = day == LocalDate.now(), open = { onOpen(task) })
                        }
                        if (canPlan && task.status != "Done") {
                            DraggableDayTask(task, drag, anytime = true, drop = onDrop,
                                keepSourceVisible = true, content = content)
                        }
                        else content()
                    }
                }
            }
        }
    }
    val tapGrid = if (!canPlan || saving) Modifier else Modifier.pointerInput(firstHour, lastHour, hourHeight, contentStart) {
        detectTapGestures { point ->
            if (point.x >= contentStart.toPx()) {
                val slotHeight = hourHeight.toPx() * CalendarSlotMinutes / 60
                val start = (firstMinute + ((point.y - CalendarHourMarker.toPx()) / slotHeight).toInt() * CalendarSlotMinutes)
                    .coerceIn(firstMinute, lastDraftMinute - CalendarSlotMinutes)
                draft = start..minOf(start + CalendarDraftMinutes, lastDraftMinute)
                resizingTask = null
                saveFailed = false
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(hourHeight * (lastHour - firstHour + 1) + CalendarTouchMinimum + CalendarHourMarker).then(tapGrid)) {
        val usableWidth = (maxWidth - contentStart).coerceAtLeast(1.dp)
        val rail = IdleRail
        val paper = Paper
        Canvas(Modifier.offset(x = gutter).width(CalendarRail).fillMaxHeight()) {
            val x = center.x
            val dotOffset = CalendarHourMarker.toPx()
            fun marker(minute: Int) = Offset(x, ((minute - firstMinute) * hourHeight.toPx() / 60 + dotOffset)
                .coerceAtMost(size.height))
            drawLine(rail, Offset(x, dotOffset),
                Offset(x, marker((lastHour + 1) * 60).y), 1.dp.toPx())
            for (hour in firstHour..lastHour) {
                val center = marker(hour * 60)
                drawCircle(rail, 3.5.dp.toPx(), center)
                drawCircle(paper, 2.dp.toPx(), center)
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
            if (resizingTask?.id == task.id) return@forEach
            val laneCount = laneCounts.getValue(task.id)
            val laneWidth = usableWidth / laneCount
            val blockHeight = maxOf(CalendarBlockMinimum, hourHeight * ((event.range.last - event.range.first) / 60f))
            key(task.id) {
                Box(Modifier.offset(x = contentStart + laneWidth * event.lane,
                    y = CalendarHourMarker + hourHeight * ((event.range.first - firstMinute) / 60f))
                    .width(laneWidth).height(maxOf(CalendarTouchMinimum, blockHeight))
                    .padding(start = 2.dp, end = 2.dp).clip(taskBlockShape)) {
                    val content: @Composable () -> Unit = {
                        CalendarTaskBlock(
                            task, event.range, blockHeight, focusStatus(task), pastDate = !canPlan,
                            todayEssential = day == LocalDate.now(),
                            open = {
                                if (drag.active?.id != task.id && resizingTask?.id != task.id) onOpen(task)
                            }
                        )
                    }
                    if (canPlan && task.status != "Done" && (task.dueEndDate == null || task.dueEndDate == task.dueStartDate)) {
                        DraggableDayTask(task, drag, anytime = false, drop = onDrop, keepSourceVisible = true,
                            onHold = {
                                if (!saving) {
                                    val start = (event.range.first / CalendarSlotMinutes * CalendarSlotMinutes)
                                        .coerceIn(firstMinute, lastDraftMinute - CalendarSlotMinutes)
                                    val end = ((event.range.last + CalendarSlotMinutes - 1) / CalendarSlotMinutes * CalendarSlotMinutes)
                                        .coerceIn(start + CalendarSlotMinutes, lastDraftMinute)
                                    resizingTask = task
                                    draft = start..end
                                }
                            }, content = content)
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
            val task = resizingTask
            CalendarSelection(range, firstMinute, hourHeight, contentStart, preview = false,
                actionLabel = if (task == null) "+ Add" else if (saving) "Saving…" else "Save time",
                onEdit = {
                    if (task == null) editing = true
                    else if (!saving) {
                        saving = true
                        onReschedule(task, range) { saved ->
                            saving = false
                            if (saved) { draft = null; resizingTask = null }
                        }
                    }
                },
                resizeStart = { delta -> if (!saving) draft?.let { draft = (it.first + delta).coerceIn(firstMinute, it.last - CalendarSlotMinutes)..it.last } },
                resizeEnd = { delta -> if (!saving) draft?.let { draft = it.first..(it.last + delta).coerceIn(it.first + CalendarSlotMinutes, lastDraftMinute) } })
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
                    HomePriorityDropdown(priority) { priority = it }
                    if (saveFailed) Text("Couldn’t save. Try again.", color = RailRed)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && !saving, onClick = {
                    saving = true
                    onCreate(name.trim(), range, emoji, priority) { saved ->
                        saving = false
                        saveFailed = !saved
                        if (saved) { editing = false; draft = null; name = ""; emoji = null; priority = TaskPriority.NiceToDo.label }
                    }
                }) { Text("Add task") }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { editing = false }) { Text("Back to selection") } }
        )
    }
}

@Composable
private fun AllDayCalendarTask(task: Task, focusStatus: String?, pastDate: Boolean, todayEssential: Boolean, open: () -> Unit) {
    val tint = taskPriorityColor(task.priority)
    Row(
        Modifier.fillMaxWidth().heightIn(min = CalendarTouchMinimum)
            .clip(CalendarBlockShape).dayHomeGlass(HomeControlRadius, tint.copy(alpha = 0.12f))
            .calendarTaskState(task, focusStatus).appHapticClickable(onClick = open)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ItemIconTitle(task.emoji, Modifier.weight(1f)) {
            CalendarTaskTitle(task, 13.sp, pastDate, maxLines = 2, todayEssential = todayEssential)
        }
        if (focusStatus != null) Text(focusStatus, color = Accent, fontSize = 10.sp)
    }
}

@Composable
private fun CalendarTaskBlock(task: Task, range: IntRange, blockHeight: Dp, focusStatus: String?, pastDate: Boolean,
    todayEssential: Boolean, open: () -> Unit) {
    val tint = taskPriorityColor(task.priority)
    val compact = blockHeight < 40.dp
    val label = rangeLabel(range)
    Box(Modifier.fillMaxSize()
        .semantics { contentDescription = label }
        .calendarTaskState(task, focusStatus)
        .appHapticClickable(onClick = open)) {
        Row(
            Modifier.fillMaxWidth().height(blockHeight)
                .dayHomeGlass(GlassCalendarBlockRadius, tint.copy(alpha = 0.12f),
                    shape = if (LocalHomeGlass.current) GlassCalendarBlockShape else CalendarBlockShape)
                .padding(horizontal = 8.dp),
            verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (compact) {
                Box(Modifier.weight(1f)) { CalendarTaskTitle(task, 12.sp, pastDate, todayEssential = todayEssential) }
                Text(focusStatus ?: rangeTime(range),
                    Modifier.weight(0.85f, fill = false), color = if (focusStatus == null) Muted else Accent,
                    fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Column(Modifier.weight(1f).padding(top = 4.dp)) {
                    CalendarTaskTitle(task, 13.sp, pastDate, todayEssential = todayEssential)
                    Text(listOfNotNull(label, focusStatus).joinToString(" · "),
                        color = if (focusStatus == null) Muted else Accent, fontSize = 10.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private fun Modifier.calendarTaskState(task: Task, focusStatus: String?): Modifier = semantics {
    if (task.status == "Done") stateDescription = "Completed"
    else if (focusStatus != null) stateDescription = focusStatus
}

@Composable
private fun CalendarTaskTitle(task: Task, fontSize: TextUnit, pastDate: Boolean, maxLines: Int = 1,
    todayEssential: Boolean = false) {
    val done = task.status == "Done"
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val strikeColor = Muted.copy(alpha = 0.45f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (TaskPriority.from(task.priority) == TaskPriority.Essential) {
            EssentialTaskStar(todayEssential = todayEssential, completed = task.status == "Done")
        }
        ReminderTitle(
            task.taskName,
            task.titleReminderMode(),
            modifier = if (done) Modifier.drawWithContent {
                drawContent()
                layout?.let { result ->
                    repeat(result.lineCount) { line ->
                        val y = result.getLineBaseline(line) - fontSize.toPx() * 0.26f
                        drawLine(strikeColor, Offset(result.getLineLeft(line), y),
                            Offset(result.getLineRight(line), y), strokeWidth = 1.dp.toPx())
                    }
                }
            } else Modifier,
            color = Ink, fontWeight = FontWeight.Medium,
            fontSize = fontSize, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (done) layout = it }
        )
    }
}

@Composable
private fun CalendarSelection(
    range: IntRange, firstMinute: Int, hourHeight: Dp, contentStart: Dp, preview: Boolean, title: String? = null,
    actionLabel: String = "+ Add",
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
            Text("$actionLabel · ${rangeLabel(range)}", Modifier.fillMaxHeight().align(Alignment.Center)
                .clip(CalendarBlockShape).appHapticClickable(onClick = onEdit)
                .padding(horizontal = 8.dp).wrapContentHeight(), color = Ink, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            CalendarResizeHandle("Drag start time", Modifier.align(Alignment.TopStart), Alignment.TopCenter, hourHeight, resizeStart)
            CalendarResizeHandle("Drag end time", Modifier.align(Alignment.BottomEnd), Alignment.BottomCenter, hourHeight, resizeEnd)
        }
    }
}

@Composable
private fun CalendarResizeHandle(label: String, modifier: Modifier, edge: Alignment, hourHeight: Dp, resize: (Int) -> Unit) {
    val latestResize by rememberUpdatedState(resize)
    Box(modifier.size(48.dp).semantics { contentDescription = label }.pointerInput(hourHeight) {
        var distance = 0f
        var steps = 0
        detectVerticalDragGestures(onDragStart = { distance = 0f; steps = 0 }) { change, delta ->
            change.consume()
            distance += delta
            val slotHeight = hourHeight.toPx() * CalendarSlotMinutes / 60
            val target = (distance / slotHeight).roundToInt()
            if (target != steps) { latestResize((target - steps) * CalendarSlotMinutes); steps = target }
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
                color = tint, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
        }
    }
}
