package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.snapshotFlow
import com.example.alivetasks.data.model.*
import java.time.LocalDate
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect


@Composable
private fun RitualSectionTitle(history: () -> Unit) {
    Row(
        Modifier.appHapticClickable(onClick = history, role = Role.Button).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("DAILY RITUALS", color = Muted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = PlexMonoFamily)
        Text("↗", Modifier.padding(start = 4.dp), color = Accent, fontFamily = PlexMonoFamily, fontSize = 13.sp, lineHeight = 16.sp)
    }
}

@Composable
internal fun PastRitualRows(habits: List<Habit>, plan: DayPlan, history: () -> Unit, toggle: (Habit) -> Unit) {
    if (habits.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(true) }
    val checked = habits.filter { plan.date.toString() in plan.history(it) }
    val visible = if (expanded) habits else habits.filterNot { it in checked }
    Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
        RitualSectionTitle(history)
        Spacer(Modifier.weight(1f))
        Text("${checked.size}/${habits.size}", color = Muted, fontFamily = PlexMonoFamily, fontSize = 12.sp)
        ThreadIconCompact(if (expanded) "Collapse daily rituals" else "Expand daily rituals",
            if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown) { expanded = !expanded }
    }
    Spacer(Modifier.height(8.dp))
    if (visible.isNotEmpty()) Surface(color = Tile, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            visible.forEachIndexed { index, habit ->
                if (index > 0) HorizontalDivider(color = Paper)
                val logged = habit in checked
                Row(Modifier.fillMaxWidth().heightIn(min = 42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(habit.name, Modifier.weight(1f).padding(end = 8.dp), color = Ink,
                        fontFamily = ManropeFamily, fontSize = 14.sp, maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (logged) Text("✓ Checked in", Modifier.appHapticClickable { toggle(habit) }.padding(8.dp),
                        color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                    else ThemedBackButton("Log check-in", { toggle(habit) }, Modifier.background(Paper, RoundedCornerShape(12.dp)))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun RitualCards(habits: List<Habit>, today: LocalDate, plan: DayPlan, history: () -> Unit, update: (Habit) -> Unit, toggle: (Habit) -> Unit) {
    var selectedId by rememberSaveable(today) { mutableStateOf<String?>(null) }
    val feedback = rememberAppHapticFeedback()
    habits.find { it.id == selectedId }?.let { habit ->
        RitualDetailSheet(habit, today, plan, update, toggle) { selectedId = null }
    }
    val ritualScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var swipingBackward by remember { mutableStateOf(false) }
    LaunchedEffect(ritualScroll) {
        snapshotFlow { ritualScroll.value to ritualScroll.maxValue }.collect { (value, maxValue) ->
            if (maxValue == 0 || value == 0) swipingBackward = false
            else if (value >= maxValue) swipingBackward = true
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        RitualSectionTitle(history)
        Spacer(Modifier.weight(1f))
        Text(
            if (swipingBackward) "← SWIPE" else "SWIPE →",
            Modifier.padding(vertical = 7.dp)
                .appHapticClickable(enabled = ritualScroll.maxValue > 0) {
                    scope.launch {
                        val direction = if (swipingBackward) -1f else 1f
                        ritualScroll.animateScrollBy(direction * with(density) { 122.dp.toPx() })
                    }
                },
            color = Muted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = PlexMonoFamily
        )
    }
    Spacer(Modifier.height(8.dp))
    if (habits.isEmpty()) Command("Add your first ritual", action = history)
    else Row(Modifier.horizontalScroll(ritualScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        habits.forEach { habit ->
            val dates = plan.history(habit)
            val checked = today.toString() in dates
            val editable = today <= LocalDate.now()
            Column(Modifier.width(114.dp).heightIn(min = 98.dp).background(Tile, RoundedCornerShape(9.dp))
                .combinedClickable(onLongClickLabel = "Open ritual details", onLongClick = { selectedId = habit.id },
                    onClick = { if (editable) { feedback(); toggle(habit) } }).padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(habitIcon(habit.name, habit.emoji), contentDescription = null, tint = if (checked) Accent else Muted,
                        modifier = Modifier.padding(top = 2.dp).size(15.dp))
                    Text(habit.name, Modifier.weight(1f), color = if (editable) Ink else Muted,
                        minLines = 2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (editable) {
                        Text(if (checked) "✓" else "+", color = if (checked) Accent else Muted,
                            modifier = Modifier.semantics {
                                contentDescription = if (checked) "Checked in" else "Not checked in"
                            })
                    }
                }
                Column(Modifier.padding(top = 7.dp)) {
                    val monday = today.minusDays(today.dayOfWeek.value - 1L)
                    val week = (0L..6L).map { monday.plusDays(it).toString() in dates }
                    RitualWeekDots(week)
                    val latestCheck = if (checked) today else today.minusDays(1)
                    val streak = generateSequence(latestCheck) { it.minusDays(1) }
                        .takeWhile { it.toString() in dates }.count()
                    RitualStreak(streak)
                }
            }
        }
    }
}

internal data class HabitIconOption(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val previousEmoji: String
)

internal val habitIconOptions = listOf(
    HabitIconOption("Water", Icons.Outlined.WaterDrop, "💧"),
    HabitIconOption("Reading", Icons.Outlined.MenuBook, "📚"),
    HabitIconOption("Walking", Icons.Outlined.DirectionsWalk, "🚶"),
    HabitIconOption("Meditation", Icons.Outlined.SelfImprovement, "🧘"),
    HabitIconOption("Exercise", Icons.Outlined.FitnessCenter, "🏋️"),
    HabitIconOption("Sleep", Icons.Outlined.Bedtime, "🌙"),
    HabitIconOption("Plant", Icons.Outlined.Eco, "🌱"),
    HabitIconOption("Art", Icons.Outlined.Palette, "🎨"),
    HabitIconOption("Music", Icons.Outlined.MusicNote, "🎵"),
    HabitIconOption("Food", Icons.Outlined.Restaurant, "🥗"),
    HabitIconOption("Sun", Icons.Outlined.LightMode, "☀️"),
    HabitIconOption("Star", Icons.Outlined.Star, "⭐")
)

private fun habitIcon(name: String, selection: String?): androidx.compose.ui.graphics.vector.ImageVector {
    habitIconOptions.firstOrNull { it.label == selection || it.previousEmoji == selection }?.let { return it.icon }
    val title = name.lowercase()
    return when {
        "water" in title || "hydrat" in title -> Icons.Outlined.WaterDrop
        "read" in title || "book" in title -> Icons.Outlined.MenuBook
        "walk" in title || "step" in title -> Icons.Outlined.DirectionsWalk
        "meditat" in title || "breath" in title || "yoga" in title -> Icons.Outlined.SelfImprovement
        "sleep" in title || "bed" in title -> Icons.Outlined.Bedtime
        "workout" in title || "exercise" in title || "strength" in title -> Icons.Outlined.FitnessCenter
        else -> Icons.Outlined.Eco
    }
}

@Composable
private fun RitualStreak(days: Int) {
    val tier = when {
        days >= 21 -> "Deep"
        days > 10 -> "Steady"
        else -> "Light"
    }
    val color = if (days == 0) Muted else focusEnergyColor(tier)
    Row(
        Modifier.height(16.dp).clearAndSetSemantics {
            contentDescription = "$days day streak"
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat((days / 21).coerceIn(1, 3)) {
            Icon(Icons.Outlined.LocalFireDepartment, null, Modifier.size(13.dp), tint = color)
        }
        if (days > 0) Text(days.toString(), color = color, fontFamily = PlexMonoFamily, fontSize = 10.sp)
    }
}

@Composable
private fun RitualWeekDots(week: List<Boolean>) {
    val total = week.count { it }
    val green = focusEnergyColor("Light")
    val blue = focusEnergyColor("Steady")
    val fire = focusEnergyColor("Deep")
    var checkedSoFar = 0
    Row(
        Modifier.fillMaxWidth().height(14.dp).clearAndSetSemantics {
            contentDescription = "$total of 7 days checked in"
        },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        week.forEach { checked ->
            if (checked) checkedSoFar++
            val color = when {
                !checked -> IdleRail
                total == 7 && checkedSoFar >= 6 -> fire
                checkedSoFar <= 2 -> green
                else -> blue
            }
            Box(Modifier.size(7.dp), contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(if (checked) 6.dp else 3.dp).background(color, CircleShape))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RitualDetailSheet(habit: Habit, day: LocalDate, plan: DayPlan, update: (Habit) -> Unit,
                              toggle: (Habit) -> Unit, dismiss: () -> Unit) {
    val dates = plan.history(habit)
    val format = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
    var selected by rememberSaveable(habit.id) { mutableStateOf(day.toString()) }
    val date = LocalDate.parse(selected)
    var dateEntry by rememberSaveable(habit.id) {
        mutableStateOf(date.format(java.time.format.DateTimeFormatter.ofPattern("ddMMuuuu")))
    }
    val formattedDateEntry = remember(dateEntry) { formatDateDigits(dateEntry) }
    val parsedDateEntry = remember(formattedDateEntry) { parseDateEntry(formattedDateEntry) }
    val dateEntryInvalid = dateEntry.length == 8 && parsedDateEntry == null
    val monday = date.minusDays(date.dayOfWeek.value - 1L)
    val checked = selected in dates
    var confirming by rememberSaveable { mutableStateOf(false) }
    val checkAction = if (checked) "Undo check-in" else "Check in"
    var monthly by rememberSaveable(habit.id) { mutableStateOf(false) }
    val first = if (monthly) date.withDayOfMonth(1) else monday
    val last = if (monthly) date.withDayOfMonth(date.lengthOfMonth()) else monday.plusDays(6)
    fun selectDate(value: LocalDate) {
        selected = value.toString()
        dateEntry = value.format(java.time.format.DateTimeFormatter.ofPattern("ddMMuuuu"))
    }
    fun advance(step: Long): Boolean {
        if (step > 0 && last >= day) return false
        selectDate(minOf(day, if (monthly) date.plusMonths(step) else date.plusWeeks(step)))
        return true
    }
    val detailSwipe: (Boolean, Long) -> Boolean = { vertical, step ->
        if (vertical) {
            if (step > 0) {
                val changed = !monthly
                monthly = true
                changed
            } else if (monthly) {
                monthly = false
                true
            } else {
                dismiss()
                true
            }
        } else false
    }
    val calendarSwipe: (Boolean, Long) -> Boolean = { vertical, step ->
        if (vertical) {
            val changedDate = runCatching { date.plusYears(step) }.getOrNull()
            if (changedDate == null || changedDate == date) false else {
                selectDate(changedDate)
                true
            }
        } else advance(step)
    }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = Paper,
        // Keep the expanded month tray anchored at one height while paging through months.
        modifier = Modifier.statusBarsPadding().then(if (monthly) Modifier.fillMaxHeight() else Modifier),
        dragHandle = { Box(Modifier.fillMaxWidth().calendarSwipes(detailSwipe), contentAlignment = Alignment.Center) {
            BottomSheetDefaults.DragHandle()
        } },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().then(if (monthly) Modifier.fillMaxHeight() else Modifier)) {
        Column(Modifier.fillMaxWidth().then(if (monthly) Modifier.weight(1f) else Modifier)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            .padding(top = if (monthly) 0.dp else 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().calendarSwipes(detailSwipe),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Caption("DAILY RITUAL")
                Heading(habit.name, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("Current streak" to "${habit.streak} days", "Best streak" to "${maxOf(habit.maximumStreak, habit.streak)} days",
                        "Check-ins" to dates.size.toString()).forEach { (label, value) ->
                        Column { Text(value, color = Ink, fontSize = 20.sp); BodyCaption(label) }
                    }
                }
                BodyCaption("Last check-in · " + (dates.maxOrNull()?.let { LocalDate.parse(it).format(format) } ?: "None yet"))
                HorizontalDivider(color = FBorder)
                Caption("CHECK-IN HISTORY")
            }
            Column(Modifier.fillMaxWidth().calendarSwipes(calendarSwipe), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HapticTextButton(onClick = { advance(-1) }) { Text("‹") }
                    Text(if (monthly) date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")) else monday.format(format),
                        Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    HapticTextButton(enabled = last < day, onClick = { advance(1) }) { Text("›") }
                }
                val gridStart = first.minusDays(first.dayOfWeek.value - 1L)
                val weeks = if (monthly) 6 else 1
                repeat(weeks) { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    (0L..6L).forEach { offset ->
                        val cell = gridStart.plusWeeks(week.toLong()).plusDays(offset)
                        if (cell < first || cell > last) {
                            Spacer(Modifier.weight(1f))
                            return@forEach
                        }
                        val active = cell == date
                        Column(Modifier.weight(1f).background(if (active) Accent else Tile, RoundedCornerShape(6.dp))
                            .appHapticClickable(enabled = cell <= day) { selectDate(cell) }
                            .padding(vertical = if (monthly) 2.dp else 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            val fg = if (active) OnFilled else Muted
                            Text(cell.dayOfWeek.name.take(1), color = fg, fontSize = 10.sp)
                            Text(cell.dayOfMonth.toString(), color = fg, fontSize = 14.sp)
                            Text(if (cell.toString() in dates) "✓" else "·", color = fg,
                                fontSize = if (monthly) 10.sp else 14.sp, lineHeight = if (monthly) 12.sp else 20.sp)
                        }
                    }
                }
            }
            }
            OutlinedTextField(
                value = dateEntry,
                onValueChange = { input ->
                    val digits = input.filter(Char::isDigit).take(8)
                    dateEntry = digits
                    parseDateEntry(formatDateDigits(digits))?.let(::selectDate)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                label = { Text("CUSTOM DATE · DD/MM/YYYY", fontFamily = PlexMonoFamily, fontSize = 11.sp) },
                placeholder = { Text("DD/MM/YYYY", fontFamily = PlexMonoFamily) },
                visualTransformation = DateEntryVisualTransformation(),
                isError = dateEntryInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = PlexMonoFamily, fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink, unfocusedTextColor = Ink,
                    focusedBorderColor = Accent, unfocusedBorderColor = Muted,
                    focusedLabelColor = Accent, unfocusedLabelColor = Muted,
                    cursorColor = Accent, errorBorderColor = RailRed
                )
            )
            if (dateEntryInvalid) Text("Enter a valid date", color = RailRed, fontFamily = ManropeFamily, fontSize = 12.sp)
        }
            BodyCaption(date.format(format) + if (checked) " · Checked in" else " · No check-in",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                if (date <= LocalDate.now()) Command(checkAction, true) {
                    if (date < LocalDate.now()) confirming = true else if (date == day) toggle(habit)
                    else update(plan.reviseHistory(habit, date))
                }
                Spacer(Modifier.weight(1f))
                Command("Close", action = dismiss)
            }
        }
    }
    if (confirming) AlertDialog(
        onDismissRequest = { confirming = false },
        shape = RoundedCornerShape(18.dp),
        containerColor = Paper,
        titleContentColor = Ink,
        textContentColor = Muted,
        tonalElevation = 0.dp,
        title = { Text("Edit past check-in?", fontFamily = ManropeFamily, fontWeight = FontWeight.Medium) },
        text = { Text("${habit.name} · ${date.format(format)}", fontFamily = ManropeFamily) },
        confirmButton = { Command(checkAction, true) { update(plan.reviseHistory(habit, date)); confirming = false } },
        dismissButton = { Command("Cancel", action = { confirming = false }) }
    )
}

private data class TimelineSpan(val entry: TaskWithRelatedNames, val start: Int, val end: Int)

@Composable
private fun timelineRailColor(entry: TaskWithRelatedNames): Color = when (entry.task.priority.lowercase()) {
    "high" -> RailRed
    "low" -> Muted
    else -> Accent
}

@Composable
internal fun HourlyTimeline(
    tasks: List<TaskWithRelatedNames>,
    expanded: Boolean,
    pastCompletedIds: Set<String>,
    hourBounds: (Int, androidx.compose.ui.geometry.Rect) -> Unit,
    previewMinute: Int? = null,
    row: @Composable (TaskWithRelatedNames, String, Boolean, Boolean) -> Unit
) {
    val scheduled = tasks.mapNotNull { entry ->
        val start = parseThreadTime(entry.task.startTime) ?: return@mapNotNull null
        val minute = start.hour * 60 + start.minute
        val end = parseThreadTime(entry.task.endTime)
        val endMinute = end?.let { it.hour * 60 + it.minute }
        TimelineSpan(entry, minute, endMinute?.takeIf { it > minute } ?: minOf(1440, minute + 45))
    }.sortedBy { it.start }
    val anytime = tasks.filter { parseThreadTime(it.task.startTime) == null }
    val hourLabelWidth = 46.dp
    val railWidth = 20.dp
    val railGap = 12.dp
    if (anytime.isNotEmpty()) {
        Row(Modifier.fillMaxWidth()) {
            Caption("Anytime", Modifier.width(hourLabelWidth).padding(top = 3.dp))
            Column(Modifier.weight(1f)) {
                anytime.forEachIndexed { index, task -> row(task, "", true, index == 0) }
            }
        }
    }
    val groups = mutableListOf<IntRange>()
    for (span in scheduled) {
        val hours = span.start / 60..(span.end - 1) / 60
        val previous = groups.lastOrNull()
        if (previous != null && hours.first <= previous.last) {
            groups[groups.lastIndex] = previous.first..maxOf(previous.last, hours.last)
        } else groups.add(hours)
    }
    val idleColor = IdleRail
    val previewColor = Accent.copy(alpha = 0.16f)
    val paper = Paper
    var nextHour = 0
    for (group in groups + listOf(24..24)) {
        if (expanded) {
            for (hour in nextHour until group.first) {
                Row(Modifier.fillMaxWidth().height(44.dp)
                    .onGloballyPositioned { hourBounds(hour, it.boundsInRoot()) }
                    .background(if (previewMinute?.div(60) == hour) previewColor else Color.Transparent)) {
                    Caption("%02d:%02d".format(hour, previewMinute?.takeIf { it / 60 == hour }?.rem(60) ?: 0),
                        Modifier.width(hourLabelWidth))
                    Canvas(Modifier.width(railWidth).fillMaxHeight()) {
                        drawLine(idleColor, Offset(center.x, 0f), Offset(center.x, size.height), 2.dp.toPx())
                        drawCircle(idleColor, 5.5.dp.toPx(), Offset(center.x, 6.5.dp.toPx()))
                        drawCircle(paper, 2.5.dp.toPx(), Offset(center.x, 6.5.dp.toPx()))
                    }
                }
            }
        }
        if (group.first == 24) break
        val entries = scheduled.filter { it.start / 60 in group }
        val colors = entries.map { timelineRailColor(it.entry) }
        val laneEnds = mutableListOf<Int>()
        val lanes = entries.map { span ->
            val lane = laneEnds.indexOfFirst { it <= span.start }
            if (lane < 0) {
                laneEnds.add(span.end)
                laneEnds.lastIndex
            } else {
                laneEnds[lane] = span.end
                lane
            }
        }
        val startMinute = group.first * 60
        Layout(
            modifier = Modifier.fillMaxWidth(),
            content = {
                entries.forEach { span ->
                    key(span.entry.task.id) {
                        val task = span.entry.task
                        val end = parseThreadTime(task.endTime)
                        val range = if (end != null && end > parseThreadTime(task.startTime)!!) {
                            "${task.startTime}–${task.endTime}"
                        } else task.startTime.orEmpty()
                        Box { row(span.entry, range, false, false) }
                    }
                }
                for (hour in group) {
                    Row(Modifier.onGloballyPositioned { hourBounds(hour, it.boundsInRoot()) }
                        .background(if (previewMinute?.div(60) == hour) previewColor else Color.Transparent)) {
                        val minute = previewMinute?.takeIf { it / 60 == hour }?.rem(60) ?: 0
                        Caption("%02d:%02d".format(hour, minute), Modifier.width(hourLabelWidth))
                    }
                }
                Canvas(Modifier) {
                    val x = center.x
                    val scale = size.height / (group.count() * 60)
                    val inset = 6.5.dp.toPx()
                    fun y(minute: Int) = ((minute - startMinute) * scale + inset).coerceAtMost(size.height)
                    drawLine(idleColor, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                    entries.forEachIndexed { index, span ->
                        val tint = colors[index]
                        val startY = (y(span.start) + (TaskMetadataHeight / 2 - 6.5.dp).toPx()).coerceAtMost(y(span.end))
                        drawLine(tint, Offset(x, startY), Offset(x, y(span.end)), 2.dp.toPx())
                        drawCircle(tint, 2.5.dp.toPx(), Offset(x, y(span.end)))
                    }
                    for (hour in group) {
                        val minute = hour * 60
                        val active = entries.indexOfFirst { it.start <= minute && minute < it.end }
                        val tint = colors.getOrElse(active) { idleColor }
                        drawCircle(tint, 5.5.dp.toPx(), Offset(x, y(minute)))
                        drawCircle(paper, 2.5.dp.toPx(), Offset(x, y(minute)))
                    }
                    entries.forEachIndexed { index, span ->
                        val center = Offset(x, (y(span.start) + (TaskMetadataHeight / 2 - 6.5.dp).toPx()).coerceAtMost(size.height))
                        drawCircle(colors[index], 5.5.dp.toPx(), center)
                        drawCircle(paper, 2.5.dp.toPx(), center)
                        if (span.entry.task.id in pastCompletedIds) {
                            drawLine(colors[index], center + Offset(-3.dp.toPx(), 0f),
                                center + Offset(-1.dp.toPx(), 2.dp.toPx()), 1.5.dp.toPx())
                            drawLine(colors[index], center + Offset(-1.dp.toPx(), 2.dp.toPx()),
                                center + Offset(4.dp.toPx(), -3.dp.toPx()), 1.5.dp.toPx())
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val contentStart = (hourLabelWidth + railWidth + railGap).roundToPx()
            val cardWidth = ((constraints.maxWidth - contentStart) / laneEnds.size).coerceAtLeast(1)
            val cards = entries.indices.map { index ->
                measurables[index].measure(Constraints.fixedWidth(cardWidth))
            }
            val minimumHourHeight = 44.dp.roundToPx()
            val heightPerHour = cards.indices.fold(minimumHourHeight) { height, index ->
                val span = entries[index]
                maxOf(height, ceil(cards[index].height * 60f / (span.end - span.start).coerceAtLeast(15)).toInt())
            }
            val height = heightPerHour * group.count()
            val labels = group.mapIndexed { index, _ ->
                measurables[entries.size + index].measure(Constraints.fixed(constraints.maxWidth, heightPerHour))
            }
            val rail = measurables.last().measure(Constraints.fixed(railWidth.roundToPx(), height))
            val contentHeight = cards.indices.maxOf { index ->
                ((entries[index].start - startMinute) * heightPerHour / 60f).roundToInt() + cards[index].height
            }
            layout(constraints.maxWidth, maxOf(height, contentHeight)) {
                labels.forEachIndexed { index, label -> label.placeRelative(0, index * heightPerHour) }
                rail.placeRelative(hourLabelWidth.roundToPx(), 0)
                cards.forEachIndexed { index, card ->
                    val y = ((entries[index].start - startMinute) * heightPerHour / 60f).roundToInt()
                    card.placeRelative(contentStart + lanes[index] * cardWidth, y)
                }
            }
        }
        nextHour = group.last + 1
    }
}

@Composable
internal fun FocusDeck(
    item: TaskWithRelatedNames, timer: ThreadTimer, now: Long, estimate: Int?, layout: String,
    linkedNotes: List<NoteWithRelatedNames>, modifier: Modifier = Modifier,
    details: () -> Unit, openNote: (String) -> Unit, chooseLayout: (String) -> Unit,
    back: () -> Unit
) {
    val circle = layout == "D1_D2"
    val active = timer.taskId == item.task.id
    var minutes by rememberSaveable(item.task.id) { mutableIntStateOf(energyMinutes(timer.energy)) }
    var custom by rememberSaveable(item.task.id) { mutableStateOf<String?>(null) }
    val left = if (active) timer.left(now) else minutes * 60_000L
    val elapsed = if (active) timer.elapsed(now) else 0L
    val paused = active && timer.deadline == 0L
    val status = when {
        !active -> if (circle) "READY TO FOCUS" else "SUGGESTED SESSION"
        elapsed > timer.duration -> "+${focusTime(elapsed - timer.duration)} OVERTIME"
        paused -> "${focusTime(elapsed)} ELAPSED · PAUSED"
        else -> "${focusTime(elapsed)} ELAPSED"
    }
    val firstNote = linkedNotes.firstOrNull()?.note
    val noteLabel = if (firstNote == null) "Add a note ↗" else {
        val title = if (firstNote.isEncrypted) "Locked note" else firstNote.title
        val count = linkedNotes.size
        "$title · $count ${if (count == 1) "note" else "notes"} ↗"
    }
    val selectEnergy: (String) -> Unit = { energy ->
        timer.selectEnergy(energy)
        minutes = energyMinutes(energy)
    }
    custom?.let { input ->
        val validMinutes = input.toIntOrNull()?.takeIf { it in 1..720 }
        AlertDialog(
            onDismissRequest = { custom = null },
            title = { Text("Custom focus time", color = Ink) },
            text = {
                OutlinedTextField(
                    input, { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text("Minutes (1–720)") }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(enabled = validMinutes != null, onClick = {
                    validMinutes?.let { minutes = it }
                    custom = null
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { custom = null }) { Text("Cancel") } },
            containerColor = Paper
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val viewportHeight = maxHeight
        val dialWidth = minOf(maxWidth, if (circle) 270.dp else 300.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = viewportHeight),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                ThemedBackButton("← BACK", back)
                Spacer(Modifier.weight(1f))
                FocusDesignIcon(circle) { chooseLayout(if (circle) "D3_D4" else "D1_D2") }
            }
            Column(Modifier.padding(top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusText(
                    when { circle -> "Focus Deck"; active -> "Stay with one thing."; else -> "Find your focus." },
                    size = when { circle -> 40; active -> 33; else -> 37 },
                    weight = FontWeight.Medium
                )
                if (!circle) FocusText(
                    if (active) "Your place is saved if you step away." else "How much attention can you give?",
                    size = 14, color = Muted
                )
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                val plannedMinutes = if (active) (timer.duration / 60_000L).toInt() else minutes
                val progress = if (active && timer.duration > 0L) {
                    (elapsed.toFloat() / timer.duration).coerceIn(0f, 1f)
                } else null
                FocusDial(circle, progress, timer.energy, plannedMinutes, focusTime(left + 999), status, dialWidth)
            }
            if (!circle && !active) {
                Column(Modifier.padding(top = 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusPresets(timer.energy, circle, selectEnergy)
                    FocusDuration(minutes, circle) { custom = minutes.toString() }
                    HorizontalDivider(color = Muted.copy(alpha = .22f))
                }
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val project = (item.projectName ?: "Personal").uppercase()
                FocusText(
                    if (circle) "$project ↗" else "YOUR TASK / $project ↗",
                    size = 11, color = Accent, modifier = Modifier.appHapticClickable(onClick = details)
                )
                FocusText(item.task.taskName, 30, weight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth().appHapticClickable(onClick = details))
                FocusText(noteLabel, 13, Muted, modifier = Modifier.appHapticClickable {
                    if (firstNote == null || linkedNotes.size > 1) details() else openNote(firstNote.id)
                })
                estimate?.let { target ->
                    val spent = timer.focusedMillis(item.task.id, now)
                    if (spent > 0) {
                        val difference = target * 60_000L - spent
                        val delta = (kotlin.math.abs(difference) + 59_999L) / 60_000L
                        val summary = if (difference < 0) "$delta min over estimate" else "$delta min remaining"
                        FocusText("$target min estimate · $summary", 12, Muted)
                    }
                }
            }
            if (circle && !active) {
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FocusPresets(timer.energy, circle, selectEnergy)
                    FocusDuration(minutes, circle) { custom = minutes.toString() }
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    active -> {
                        FocusPrimary(if (paused) "▷  Resume session" else "Ⅱ  Pause session") {
                            if (paused) timer.resume() else timer.pause()
                        }
                        FocusText(
                            if (circle) "Your timer continues if you leave this screen.\nFinishing focus does not mark the task done."
                            else "${timer.duration / 60_000L}-minute session · ${timer.energy} energy\nTask completion remains a separate choice.",
                            12, Muted
                        )
                        Surface(
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            color = Tile, shape = RoundedCornerShape(12.dp)
                        ) {
                            FocusText("End session", 13, modifier = Modifier
                                .appHapticClickable(role = Role.Button, onClick = timer::end)
                                .padding(horizontal = 16.dp, vertical = 12.dp))
                        }
                    }
                    timer.taskId == null -> {
                        FocusPrimary(if (circle) "▷  Start $minutes-minute session" else "▷  Start focus") {
                            timer.start(item.task.id, minutes, timer.energy)
                        }
                        FocusText(if (circle) "One task at a time. Completion stays your choice."
                        else "Energy suggests a duration. Your task and daily budget stay the same.", 12, Muted)
                    }
                    else -> {
                        FocusText("Another task has the active session.", 13, Muted)
                        Command("End current session", action = timer::end)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
private fun FocusText(
    value: String, size: Int, color: Color = Ink, weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier
) {
    val family = if (android.os.Build.VERSION.SDK_INT >= 26) remember(weight) {
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font(
                resId = com.example.alivetasks.R.font.manrope_variable,
                weight = weight,
                variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                    androidx.compose.ui.text.font.FontVariation.weight(weight.weight)
                )
            )
        )
    } else ManropeFamily
    Text(value, modifier, color = color, fontFamily = family, fontWeight = weight,
        fontSize = size.sp, lineHeight = (size * 1.25f).sp)
}

@Composable
private fun FocusPrimary(label: String, action: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).appHapticClickable(role = Role.Button, onClick = action),
        color = Ink, shape = RoundedCornerShape(7.dp)
    ) {
        Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            FocusText(label, 14, OnFilled, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FocusDial(
    circle: Boolean, progress: Float?, energy: String, plannedMinutes: Int,
    time: String, status: String, width: Dp
) {
    val accent = Accent
    val faint = Muted.copy(alpha = .30f)
    val spent = if (com.example.alivetasks.ui.theme.LocalDarkAppearance.current) Color(0xff84909d) else Color(0xff8b97a3)
    val marker = Ink
    val markerOutline = Paper
    val light = focusEnergyColor("Light")
    val deep = focusEnergyColor("Deep")
    val selectedDot = when (energy) { "Light" -> 6; "Deep" -> 24; else -> 12 }
    val selectedCount = selectedDot + 1
    val lightDots = if (plannedMinutes <= 10) selectedCount else {
        (selectedCount * 10f / plannedMinutes).roundToInt()
            .coerceIn(1, selectedCount - if (plannedMinutes > 20) 2 else 1)
    }
    val lightAndSteadyDots = if (plannedMinutes <= 20) selectedCount else {
        (selectedCount * 20f / plannedMinutes).roundToInt().coerceIn(lightDots + 1, selectedCount - 1)
    }
    val minutes = plannedMinutes.coerceAtLeast(1)
    val bands = listOf(
        minOf(minutes, 10) to light,
        (minutes - 10).coerceIn(0, 10) to accent,
        (minutes - 20).coerceAtLeast(0) to deep
    )
    val elapsedMinutes = (progress ?: 0f) * minutes
    var elapsedArcDots = 0f
    val arcColors = if (circle) emptyList() else buildList {
        val dotCounts = listOf(lightDots, lightAndSteadyDots - lightDots, selectedCount - lightAndSteadyDots)
        var bandStart = 0
        bands.forEachIndexed { index, (bandMinutes, color) ->
            val count = dotCounts[index]
            if (count > 0) {
                val elapsedDots = ((elapsedMinutes - bandStart) / bandMinutes).coerceIn(0f, 1f) * count
                elapsedArcDots += elapsedDots
                repeat(count) { dot ->
                    add(lerp(color, spent, (elapsedDots - dot).coerceIn(0f, 1f)))
                }
            }
            bandStart += bandMinutes
        }
    }
    // Match the coordinates in the design export and scale the whole dial on narrower displays.
    val scale = width.value / if (circle) 270f else 300f
    Box(Modifier.width(width).height(if (circle) width else (220 * scale).dp)) {
        Canvas(Modifier.matchParentSize()) {
            if (circle) {
                val stroke = Stroke(2.5.dp.toPx())
                var bandStart = 0
                var pointer: Offset? = null
                bands.forEachIndexed { index, (duration, color) ->
                    if (duration == 0) return@forEachIndexed
                    val radius = size.width * (192f + 34f * index) / 540f
                    val bandEnd = bandStart + duration
                    val fraction = ((elapsedMinutes - bandStart) / duration).coerceIn(0f, 1f)
                    if (fraction == 0f) {
                        drawCircle(color, radius, style = stroke)
                    } else if (fraction < 1f) {
                        drawArc(
                            color = color, startAngle = -90f + 360f * fraction,
                            sweepAngle = 360f * (1f - fraction), useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f), style = stroke
                        )
                    }
                    if (progress != null && elapsedMinutes >= bandStart && elapsedMinutes < bandEnd) {
                        val angle = -Math.PI / 2 + 2 * Math.PI * fraction
                        pointer = Offset(
                            center.x + radius * cos(angle).toFloat(),
                            center.y + radius * sin(angle).toFloat()
                        )
                    }
                    bandStart = bandEnd
                }
                pointer?.let { position ->
                    drawCircle(markerOutline, 6.dp.toPx(), position)
                    drawCircle(marker, 4.5.dp.toPx(), position)
                }
            } else {
                val unit = size.width / 300f
                for (dot in 0..24) {
                    val angle = Math.PI * (1 + dot / 24.0)
                    drawCircle(
                        arcColors.getOrElse(dot) { faint },
                        (if (progress == null && dot == selectedDot) 5.5f else 2.5f) * unit,
                        Offset((150f + 124f * cos(angle).toFloat()) * unit, (143f + 124f * sin(angle).toFloat()) * unit)
                    )
                }
                if (progress != null) {
                    // The lead dot tracks the same transition as the fading dots.
                    val positionIndex = (elapsedArcDots - .5f).coerceIn(0f, selectedDot.toFloat())
                    val angle = Math.PI * (1 + positionIndex / 24.0)
                    val position = Offset(
                        (150f + 124f * cos(angle).toFloat()) * unit,
                        (143f + 124f * sin(angle).toFloat()) * unit
                    )
                    drawCircle(markerOutline, 7f * unit, position)
                    drawCircle(marker, 5f * unit, position)
                }
            }
        }
        Column(
            if (circle) Modifier.align(Alignment.Center) else Modifier.align(Alignment.TopCenter).padding(top = (83 * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!circle) {
                val energyColor = focusEnergyColor(energy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(focusEnergyIcon(energy), contentDescription = null, tint = energyColor, modifier = Modifier.size(13.dp))
                    FocusText(energy.uppercase(), 10, energyColor)
                }
            }
            FocusText(time, 46, weight = FontWeight.Medium)
            Text(status, color = Muted, fontFamily = PlexMonoFamily, fontSize = 9.sp)
        }
        if (!circle) {
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = (14 * scale).dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("LIGHT", color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp)
                Text("DEEP", color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun FocusDesignIcon(circle: Boolean, toggle: () -> Unit) {
    val accent = Accent
    Surface(
        Modifier.size(48.dp).appHapticClickable(
            onClickLabel = if (circle) "Switch to Arc" else "Switch to Circle", role = Role.Button, onClick = toggle
        ),
        color = Tile, shape = CircleShape
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(23.dp)) {
                if (!circle) {
                    drawCircle(accent, radius = size.minDimension * .42f, style = Stroke(1.5.dp.toPx()))
                    drawCircle(accent, radius = size.minDimension * .27f, style = Stroke(1.dp.toPx()))
                } else {
                    for (dot in 0..8) {
                        val angle = Math.PI * (1 + dot / 8.0)
                        val radius = size.width * .42f
                        drawCircle(accent, if (dot == 4) 2.dp.toPx() else 1.dp.toPx(),
                            Offset(center.x + radius * cos(angle).toFloat(), center.y + 3.dp.toPx() + radius * sin(angle).toFloat()))
                    }
                }
            }
        }
    }
}

private fun focusTime(millis: Long): String = "%02d:%02d".format(millis / 60_000L, millis / 1000L % 60L)
private fun energyMinutes(value: String) = when (value) { "Light" -> 10; "Deep" -> 45; else -> 20 }

@Composable
private fun focusEnergyColor(energy: String): Color {
    val dark = com.example.alivetasks.ui.theme.LocalDarkAppearance.current
    return when (energy) {
        "Light" -> if (dark) Color(0xff80d3c1) else Color(0xff25816f)
        "Deep" -> if (dark) Color(0xffffa479) else Color(0xffb94216)
        else -> Accent
    }
}

private fun focusEnergyIcon(energy: String) = when (energy) {
    "Light" -> Icons.Outlined.Eco
    "Deep" -> Icons.Outlined.LocalFireDepartment
    else -> Icons.Outlined.Waves
}

@Composable
private fun FocusPresets(selected: String, circle: Boolean, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Light", "Steady", "Deep").forEach { label ->
            val isSelected = selected == label
            val energyColor = focusEnergyColor(label)
            Surface(
                Modifier.weight(1f).heightIn(min = 44.dp).appHapticClickable(role = Role.Button) { choose(label) },
                color = if (isSelected) energyColor else Tile, shape = RoundedCornerShape(7.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(focusEnergyIcon(label), contentDescription = null,
                        tint = if (isSelected) OnFilled else energyColor, modifier = Modifier.size(15.dp))
                    FocusText(if (circle) "$label · ${energyMinutes(label)}m" else label, 12,
                        if (isSelected) OnFilled else Ink)
                }
            }
        }
    }
}

@Composable
private fun FocusDuration(minutes: Int, circle: Boolean, edit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FocusText(if (circle) "Session duration" else "A little room to make progress.",
            12, Muted, modifier = Modifier.weight(1f))
        Row(
            Modifier.appHapticClickable(onClickLabel = "Custom focus minutes", role = Role.Button, onClick = edit)
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FocusText("$minutes min", 13, Accent)
            Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanningSheet(tasks: List<TaskWithRelatedNames>, plan: DayPlan,
                          focusedMinutes: (String) -> Int,
                          move: (TaskWithRelatedNames) -> Unit, dismiss: () -> Unit) {
    var capacity by rememberSaveable { mutableIntStateOf(plan.capacity) }
    val estimates = remember { mutableStateMapOf<String, Int>().apply {
        tasks.forEach { row -> plan.estimateOrNull(row.task.id)?.let { put(row.task.id, it) } }
    } }
    val planned = estimates.values.sum()
    val over = planned > capacity
    val unestimated = tasks.count { it.task.status != "Done" && it.task.id !in estimates }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var choosingMove by rememberSaveable { mutableStateOf(false) }
    fun save() {
        plan.limit(capacity)
        estimates.forEach(plan::allocate)
    }
    val moving = choosingMove && over
    val groups = tasks.groupBy { it.projectName ?: "Personal" }
    val allocations = groups.values.map { rows ->
        val tint = rows.first().projectColor?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: RailPlum
        BudgetAllocation(
            rows.sumOf { estimates[it.task.id] ?: 0 },
            tint,
            rows.sumOf { focusedMinutes(it.task.id).coerceIn(0, estimates[it.task.id] ?: 0) }
        )
    }.filter { it.minutes > 0 }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.statusBarsPadding(),
        dragHandle = null, containerColor = if (com.example.alivetasks.ui.theme.LocalDarkAppearance.current) Tile else Color(0xfff5f8fb)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (moving) "Choose a task to move" else "Time budget",
                    Modifier.weight(1f), color = Ink, fontSize = 25.sp)
                Text("×", Modifier.appHapticClickable(onClickLabel = "Close", onClick = dismiss).padding(10.dp), color = Muted, fontSize = 22.sp)
            }
            Caption(plan.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")).uppercase())
            Spacer(Modifier.height(16.dp))
            Caption(if (over) "OVER CAPACITY" else "BUDGET NOT ALLOCATED")
            Row(verticalAlignment = Alignment.Bottom) {
                Text(abs(capacity - planned).toString(), color = if (over) RailRed else Accent, fontSize = 64.sp, lineHeight = 72.sp)
                Text(" min", color = Muted, fontSize = 22.sp)
            }
            Spacer(Modifier.height(12.dp))
            CapacityStrip(planned, capacity, allocations, allocationTray = true)
            val focusWithinEstimates = allocations.sumOf { it.focusedMinutes }
            if (focusWithinEstimates > 0) Caption("${focusWithinEstimates}m focused within estimates", Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Caption("${planned}m estimated")
                Spacer(Modifier.weight(1f))
                Text("${capacity}m capacity · Edit ↗", Modifier.appHapticClickable { editing = "capacity" }.padding(vertical = 8.dp),
                    color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
            }
            if (!moving && unestimated > 0) {
                BodyCaption(
                    "$unestimated open ${if (unestimated == 1) "task has" else "tasks have"} no estimate. Only estimated work counts toward the budget.",
                    Modifier.padding(bottom = 8.dp)
                )
            }
            tasks.filter { !moving || it.task.status != "Done" }.forEach { row ->
                val editable = row.task.status != "Done"
                Row(Modifier.fillMaxWidth().appHapticClickable(enabled = editable) {
                    if (moving) { save(); dismiss(); move(row) } else editing = row.task.id
                }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.task.taskName, Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                    Text(if (moving) "Move ↗" else (estimates[row.task.id]?.let { "${it}m" } ?: "Set time") + if (editable) " ⌄" else "",
                        color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                }
                HorizontalDivider(color = FBorder)
            }
            Spacer(Modifier.height(14.dp))
            val breakdown = groups.mapNotNull { (name, rows) -> rows.sumOf { estimates[it.task.id] ?: 0 }.takeIf { it > 0 }?.let { "$name ${it}m" } }
            Text(if (over) "Each bar = 5m. First ${capacity}m fit your capacity; the final ${planned-capacity}m exceed it. Shorten estimates or move a task."
                else "Each bar = 5 minutes." + if (breakdown.isEmpty()) "" else " " + breakdown.joinToString(" · ") + ".",
                color = if (over) RailRed else Muted, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(16.dp))
            val canMove = over && tasks.any { it.task.status != "Done" }
            if (canMove) {
                Command(if (moving) "Back to allocation" else "Choose a task to move") {
                    choosingMove = !choosingMove
                }
                Spacer(Modifier.height(8.dp))
            }
            if (!moving) FPrimaryButton("Save allocation") {
                save()
                dismiss()
            }
        }
    }
    editing?.let { key ->
        var input by rememberSaveable(key) { mutableStateOf((if (key == "capacity") capacity else estimates[key])?.toString().orEmpty()) }
        val minutes = input.toIntOrNull()?.takeIf { it in 1..9999 }
        val invalidMinutes = input.isNotEmpty() && minutes == null
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(if (key == "capacity") "Edit capacity" else "Task estimate") },
            text = { OutlinedTextField(input, { input = it.filter(Char::isDigit).take(4) }, singleLine = true, label = { Text("Minutes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = invalidMinutes,
                supportingText = if (invalidMinutes) ({ Text("Enter a whole number from 1 to 9999.") }) else null) },
            confirmButton = { HapticTextButton(enabled = minutes != null, onClick = {
                minutes?.let { if (key == "capacity") capacity = it else estimates[key] = it }
                editing = null
            }) { Text("Apply") } }, dismissButton = { HapticTextButton(onClick = { editing = null }) { Text("Cancel") } })
    }
}
