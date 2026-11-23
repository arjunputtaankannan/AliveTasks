package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.snapshotFlow
import com.example.alivetasks.data.model.*
import java.time.LocalDate
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect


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
        Row(
            Modifier.appHapticClickable(onClick = history, role = Role.Button).padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("DAILY RITUALS", color = Muted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = PlexMonoFamily)
            Text("↗", Modifier.padding(start = 4.dp), color = Accent, fontFamily = PlexMonoFamily, fontSize = 13.sp, lineHeight = 16.sp)
        }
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
                Text(if (!editable) "·   ${habit.name}" else if (checked) "✓   ${habit.name}" else "＋   ${habit.name}",
                    color = if (editable) Ink else Muted, minLines = 2, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Column(Modifier.padding(top = 7.dp)) {
                    val monday = today.minusDays(today.dayOfWeek.value - 1L)
                    Caption((0L..6L).joinToString(" ") { if (monday.plusDays(it).toString() in dates) "●" else "·" })
                    Caption("${habit.streak} day streak")
                }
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
            Column(Modifier.fillMaxWidth().offset(y = (-8).dp).calendarSwipes(detailSwipe),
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

@Composable
internal fun HourlyTimeline(tasks: List<TaskWithRelatedNames>, plan: DayPlan,
                           row: @Composable (TaskWithRelatedNames, String, Boolean) -> Unit) {
    val anytime = tasks.filter { it.task.startTime == null }
    val timed = tasks.filter { it.task.startTime != null }
        .groupBy { runCatching { java.time.LocalTime.parse(it.task.startTime).hour }.getOrDefault(-1) }
    if (anytime.isNotEmpty()) {
        Caption("ANYTIME / ALL-DAY · ${anytime.size}")
        Column {
            anytime.forEach { task ->
                row(task, "ANYTIME", true)
            }
        }
    }
    Column {
        (0..23).forEach { hour ->
            val entries = timed[hour].orEmpty().sortedBy { it.task.startTime }
            val color = entries.firstOrNull()?.let { entry ->
                when (entry.task.priority.lowercase()) {
                    "high" -> RailRed
                    "low" -> Muted
                    else -> Accent
                }
            } ?: IdleRail
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                Caption("%02d:00".format(hour), Modifier.width(46.dp).padding(top = 1.dp))
                Box(Modifier.width(18.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    Canvas(Modifier.fillMaxSize()) {
                        val x = center.x
                        drawLine(color, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                    }
                    Spacer(Modifier.padding(top = 1.dp).size(11.dp).background(Paper, CircleShape).border(3.dp, color, CircleShape))
                }
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    if (entries.isEmpty()) Spacer(Modifier.height(44.dp))
                    else entries.forEach { entry -> row(entry, entry.task.startTime.orEmpty(), false) }
                }
            }
        }
    }
}

@Composable
internal fun FocusDeck(item: TaskWithRelatedNames, timer: ThreadTimer, now: Long, estimate: Int?, details: () -> Unit) {
    var minutes by rememberSaveable(item.task.id) { mutableIntStateOf(energyMinutes(timer.energy)) }
    var customMinutes by rememberSaveable(item.task.id) { mutableStateOf(minutes.toString()) }
    val active = timer.taskId == item.task.id
    val left = if (active) timer.left(now) else minutes * 60_000L
    Heading(if (active) "Stay with one thing." else "Find your focus.")
    BodyCaption(if (active) "Your place is saved if you step away." else "How much attention can you give?")
    Box(Modifier.fillMaxWidth().height(228.dp), contentAlignment = Alignment.Center) {
        val fraction = energyFraction(timer.energy)
        val activeColor = Accent
        val idleColor = Muted.copy(alpha = .3f)
        Canvas(Modifier.size(224.dp)) {
            val radius = size.minDimension * .46f
            for (i in 0..32) {
                val angle = Math.PI * (1 + i / 32.0)
                drawCircle(if (i / 32f <= fraction) activeColor else idleColor,
                    if (i / 32f <= fraction) 2.7.dp.toPx() else 2.dp.toPx(),
                    Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat()))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val seconds = (left + 999) / 1000
            if (!active) Caption(timer.energy.uppercase())
            Heading("%02d:%02d".format(seconds / 60, seconds % 60))
            Caption(if (!active) "SUGGESTED SESSION" else {
                val elapsed = timer.elapsed(now)
                if (left == 0L) "+%02d:%02d OVERTIME".format(elapsed / 60_000L, (elapsed / 1000L) % 60L)
                else "%02d:%02d ELAPSED".format(elapsed / 60_000L, (elapsed / 1000L) % 60L)
            })
        }
    }
    EnergyChoices(timer.energy) { label ->
        timer.selectEnergy(label)
        if (!active) {
            minutes = energyMinutes(label)
            customMinutes = minutes.toString()
        }
    }
    if (!active) {
        OutlinedTextField(
            value = customMinutes,
            onValueChange = { value ->
                customMinutes = value.filter(Char::isDigit).take(3)
                customMinutes.toIntOrNull()?.takeIf { it in 1..720 }?.let { minutes = it }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Custom focus minutes") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
    val focusedMillis = timer.focusedMillis(item.task.id, now)
    estimate?.let { minutesEstimate ->
        val remaining = timer.estimateRemaining(item.task.id, minutesEstimate, now)
        val focusedMinutes = ((focusedMillis + 59_999L) / 60_000L)
        BodyCaption(if (remaining > 0) "$minutesEstimate min estimate · ${(remaining + 59_999L) / 60_000L} min remaining"
            else "$minutesEstimate min estimate · ${focusedMinutes - minutesEstimate} min over estimate")
    }
    Caption(item.projectName?.uppercase() ?: "PERSONAL")
    Heading(item.task.taskName)
    Command("Task details & notes ↗", action = details)
    if (active) {
        Command(if (timer.deadline == 0L) "Resume session" else "Pause session", true) {
            if (timer.deadline == 0L) timer.resume() else timer.pause()
        }
        BodyCaption("${timer.duration / 60_000L}-minute session · ${timer.energy.lowercase()} energy.\nTask completion remains a separate choice.")
        Command("End session", action = timer::end)
    } else if (timer.taskId == null) {
        Command("▷  Start $minutes-minute session", true) {
            timer.start(item.task.id, minutes, timer.energy)
        }
    } else {
        Caption("Another task has the active session.")
        Command("End current session", action = timer::end)
    }
}

private fun energyMinutes(value: String) = when (value) { "Light" -> 10; "Deep" -> 45; else -> 20 }
private fun energyFraction(value: String) = when (value) { "Light" -> .34f; "Deep" -> 1f; else -> .67f }

@Composable
private fun EnergyChoices(selected: String, choose: (String) -> Unit) {
    CommandStrip {
        listOf("Light", "Steady", "Deep").forEach { label ->
            Command("$label · ${energyMinutes(label)}", label == selected) { choose(label) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanningSheet(tasks: List<TaskWithRelatedNames>, plan: DayPlan,
                          move: (TaskWithRelatedNames) -> Unit, dismiss: () -> Unit) {
    var capacity by rememberSaveable { mutableIntStateOf(plan.capacity) }
    val estimates = remember { mutableStateMapOf<String, Int>().apply {
        tasks.forEach { row -> plan.estimateOrNull(row.task.id)?.let { put(row.task.id, it) } }
    } }
    val planned = estimates.values.sum()
    val over = planned > capacity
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
        BudgetAllocation(rows.sumOf { estimates[it.task.id] ?: 0 }, tint)
    }.filter { it.minutes > 0 }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.statusBarsPadding(),
        dragHandle = null, containerColor = if (com.example.alivetasks.ui.theme.LocalDarkAppearance.current) Tile else Color(0xfff5f8fb)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (moving) "Choose a task to move" else if (over) "A little too much today" else "Today’s time budget",
                    Modifier.weight(1f), color = Ink, fontSize = 25.sp)
                Text("×", Modifier.appHapticClickable(onClickLabel = "Close", onClick = dismiss).padding(10.dp), color = Muted, fontSize = 22.sp)
            }
            Caption(plan.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")).uppercase())
            Spacer(Modifier.height(16.dp))
            Caption(if (over) "OVER CAPACITY" else "UNALLOCATED TODAY")
            Row(verticalAlignment = Alignment.Bottom) {
                Text(abs(capacity - planned).toString(), color = if (over) RailRed else Accent, fontSize = 64.sp, lineHeight = 72.sp)
                Text(" min", color = Muted, fontSize = 22.sp)
            }
            Spacer(Modifier.height(12.dp))
            CapacityStrip(planned, capacity, allocations, allocationTray = true)
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Caption("${planned}m planned")
                Spacer(Modifier.weight(1f))
                Text("${capacity}m capacity · Edit ↗", Modifier.appHapticClickable { editing = "capacity" }.padding(vertical = 8.dp),
                    color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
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
                else "Each bar = 5 minutes. " + (breakdown + "Free ${capacity-planned}m").joinToString(" · ") + ".",
                color = if (over) RailRed else Muted, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(16.dp))
            val canMove = over && tasks.any { it.task.status != "Done" }
            FPrimaryButton(if (moving) "Back to allocation" else if (canMove) "Choose a task to move" else "Save today’s allocation") {
                if (canMove) choosingMove = !choosingMove else { save(); dismiss() }
            }
        }
    }
    editing?.let { key ->
        var input by rememberSaveable(key) { mutableStateOf((if (key == "capacity") capacity else estimates[key])?.toString().orEmpty()) }
        val minutes = input.toIntOrNull()?.takeIf { it > 0 }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(if (key == "capacity") "Edit capacity" else "Task estimate") },
            text = { OutlinedTextField(input, { input = it.filter(Char::isDigit).take(4) }, singleLine = true, label = { Text("Minutes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) },
            confirmButton = { HapticTextButton(enabled = minutes != null, onClick = {
                minutes?.let { if (key == "capacity") capacity = it else estimates[key] = it }
                editing = null
            }) { Text("Apply") } }, dismissButton = { HapticTextButton(onClick = { editing = null }) { Text("Cancel") } })
    }
}
