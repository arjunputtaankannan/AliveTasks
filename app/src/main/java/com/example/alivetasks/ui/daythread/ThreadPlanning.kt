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


@Composable
internal fun RitualCards(habits: List<Habit>, today: LocalDate, plan: DayPlan, history: () -> Unit, toggle: (Habit) -> Unit) {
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
                .appHapticClickable(enabled = editable, onClickLabel = if (checked) "Undo check-in" else "Check in") { toggle(habit) }.padding(11.dp)) {
                Text(if (!editable) "·   ${habit.name}" else if (checked) "✓   ${habit.name}" else "＋   ${habit.name}", color = if (editable) Ink else Muted)
                Spacer(Modifier.height(7.dp))
                val monday = today.minusDays(today.dayOfWeek.value - 1L)
                Caption((0L..6L).joinToString(" ") { if (monday.plusDays(it).toString() in dates) "●" else "·" })
                Caption("${habit.streak} day streak")
            }
        }
    }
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
                    "high" -> androidx.compose.ui.graphics.Color(0xffa64d3f)
                    "low" -> Muted
                    else -> Accent
                }
            } ?: androidx.compose.ui.graphics.Color(0xffbdc9d5)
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
        Canvas(Modifier.size(224.dp)) {
            val radius = size.minDimension * .46f
            for (i in 0..32) {
                val angle = Math.PI * (1 + i / 32.0)
                drawCircle(if (i / 32f <= fraction) Accent else Muted.copy(alpha = .3f),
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
internal fun PlanningSheet(mode: String, tasks: List<TaskWithRelatedNames>, plan: DayPlan,
                          move: (TaskWithRelatedNames) -> Unit, dismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = Paper) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (mode) {
                else -> {
                    var capacity by rememberSaveable { mutableIntStateOf(plan.capacity) }
                    val estimates = remember { mutableStateMapOf<String, Int>().apply {
                        tasks.forEach { row -> plan.estimateOrNull(row.task.id)?.let { put(row.task.id, it) } }
                    } }
                    val planned = estimates.values.sum()
                    val unestimated = tasks.count { it.task.status != "Done" && it.task.id !in estimates }
                    fun save() {
                        plan.limit(capacity)
                        estimates.forEach(plan::allocate)
                    }
                    Text(if (planned > capacity) "A little too much today" else "Today’s time budget",
                        color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp)
                    Caption(plan.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")).uppercase())
                    Spacer(Modifier.height(3.dp))
                    Caption(if (planned > capacity) "OVER CAPACITY" else "UNALLOCATED TODAY")
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${kotlin.math.abs(capacity - planned)}", color = if (planned > capacity) Color(0xffa64d3f) else Accent,
                            fontFamily = ManropeFamily, fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(7.dp))
                        Text("min", Modifier.padding(bottom = 6.dp), color = Muted, fontFamily = ManropeFamily, fontSize = 18.sp)
                    }
                    CapacityStrip(planned, capacity, tasks.mapNotNull { row ->
                        estimates[row.task.id]?.let { minutes ->
                            val color = runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(row.projectColor)) }
                                .getOrDefault(Accent)
                            BudgetAllocation(minutes, color)
                        }
                    })
                    Spacer(Modifier.height(7.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Caption("${planned}m planned")
                        Spacer(Modifier.weight(1f))
                        Caption("${capacity}m capacity")
                    }
                    if (unestimated > 0) Caption("$unestimated ${if (unestimated == 1) "task" else "tasks"} not estimated")
                    if (planned > capacity) Caption("${planned - capacity} minutes over. Shorten estimates or move a task.")
                    CommandStrip {
                        Command("− 5") { capacity = (capacity - 5).coerceAtLeast(5) }
                        Caption("${capacity} min capacity")
                        Command("+ 5") { capacity += 5 }
                    }
                    tasks.forEach { row ->
                        Text(row.task.taskName, color = Ink)
                        if (row.task.status == "Done") {
                            Caption("Completed · ${estimates[row.task.id]?.let { "$it min allocated" } ?: "not estimated"}")
                        } else if (row.task.id !in estimates) {
                            CommandStrip {
                                Caption("Not estimated")
                                Command("Set 20 min") { estimates[row.task.id] = 20 }
                                if (planned > capacity) Command("Reschedule ↗") { save(); dismiss(); move(row) }
                            }
                        } else {
                            val value = estimates.getValue(row.task.id)
                            CommandStrip {
                                Command("−") { estimates[row.task.id] = (value - 5).coerceAtLeast(5) }
                                Caption("$value min")
                                Command("+") { estimates[row.task.id] = value + 5 }
                                if (planned > capacity) Command("Reschedule ↗") { save(); dismiss(); move(row) }
                            }
                        }
                    }
                    Command("Save allocation", true) { save(); dismiss() }
                }
            }
            Command("Close", action = dismiss)
            Spacer(Modifier.height(12.dp))
        }
    }
}
