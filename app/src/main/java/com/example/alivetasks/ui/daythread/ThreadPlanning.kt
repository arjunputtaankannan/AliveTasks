package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.*
import java.time.LocalDate
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import kotlin.math.*


@Composable
internal fun RitualCards(habits: List<Habit>, today: LocalDate, plan: DayPlan, history: () -> Unit, toggle: (Habit) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Caption("DAILY RITUALS") }
        TextButton(onClick = history) { Text("Week history ↗", color = Accent) }
    }
    if (habits.isEmpty()) Command("Add your first ritual", action = history)
    else Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        habits.forEach { habit ->
            val dates = plan.history(habit)
            val checked = today.toString() in dates
            val editable = today <= LocalDate.now()
            Column(Modifier.widthIn(min = 128.dp).background(Tile, RoundedCornerShape(9.dp))
                .clickable(enabled = editable, onClickLabel = if (checked) "Undo check-in" else "Check in") { toggle(habit) }.padding(11.dp)) {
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
internal fun FocusDeck(item: TaskWithRelatedNames, timer: ThreadTimer, now: Long, energy: Boolean, details: () -> Unit) {
    var minutes by rememberSaveable(item.task.id, energy) { mutableIntStateOf(if (energy) energyMinutes(timer.energy) else 20) }
    val active = timer.taskId == item.task.id
    val left = if (active) timer.left(now) else minutes * 60_000L
    Heading(if (!energy) "Focus Deck" else if (active) "Stay with one thing." else "Find your focus.")
    Box(Modifier.fillMaxWidth().height(255.dp), contentAlignment = Alignment.Center) {
        val ring = androidx.compose.foundation.shape.CircleShape
        if (energy) {
            val fraction = energyFraction(timer.energy)
            Canvas(Modifier.size(224.dp)) {
                val radius = size.minDimension * .46f
                for (i in 0..32) {
                    val angle = Math.PI * (1 + i / 32.0)
                    drawCircle(if (i / 32f <= fraction) Accent else Muted.copy(alpha = .3f),
                        if (i / 32f <= fraction) 3.dp.toPx() else 2.dp.toPx(),
                        Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat()))
                }
            }
        } else {
        Spacer(Modifier.size(226.dp).border(1.dp, Tile, ring))
        Spacer(Modifier.size(212.dp).border(1.dp, Tile, ring))
        CircularProgressIndicator(progress = { if (active && timer.duration > 0) left.toFloat() / timer.duration else 1f },
            modifier = Modifier.size(192.dp), color = Accent, trackColor = Tile, strokeWidth = 3.dp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val seconds = (left + 999) / 1000
            Heading("%02d:%02d".format(seconds / 60, seconds % 60))
            Caption(if (!active) "READY TO FOCUS" else if (timer.deadline == 0L) "PAUSED" else "IN SESSION")
        }
    }
    Caption(item.projectName ?: "PERSONAL")
    Heading(item.task.taskName)
    Command("Task details & notes ↗", action = details)
    if (energy) EnergyChoices(timer.energy) { label ->
        timer.selectEnergy(label)
        if (!active) minutes = energyMinutes(label)
    }
    if (active) {
        Command(if (timer.deadline == 0L) "Resume session" else "Pause session", true) {
            if (timer.deadline == 0L) timer.resume() else timer.pause()
        }
        Command("End session", action = timer::end)
    } else if (timer.taskId == null) {
        if (!energy) CommandStrip { listOf(15, 25, 45).forEach { value ->
            Command("$value min", minutes == value) { minutes = value }
        } }
        Command("▷  Start $minutes-minute session", true) {
            timer.start(item.task.id, minutes, if (energy) timer.energy else null)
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
                "Essential" -> {
                    var selected by rememberSaveable { mutableStateOf(plan.essential) }
                    var confirmReplacement by rememberSaveable { mutableStateOf(false) }
                    Heading("One essential.")
                    Caption("What would make today feel worthwhile?")
                    tasks.forEach { row -> Record((if (selected == row.task.id) "◉  " else "○  ") + row.task.taskName, row.projectName ?: "Personal") {
                        selected = row.task.id
                    } }
                    Command("Save essential", true) {
                        if (plan.essential != null && plan.essential != selected) confirmReplacement = true
                        else { plan.choose(selected); dismiss() }
                    }
                    Command("Keep today without an essential") { plan.choose(null); dismiss() }
                    if (confirmReplacement) AlertDialog(
                        onDismissRequest = { confirmReplacement = false },
                        title = { Text("Replace today’s essential?") },
                        text = { Text("The current essential will be replaced with the task you selected.") },
                        confirmButton = {
                            TextButton(onClick = { plan.choose(selected); confirmReplacement = false; dismiss() }) { Text("Replace") }
                        },
                        dismissButton = { TextButton(onClick = { confirmReplacement = false }) { Text("Keep current") } }
                    )
                }
                else -> {
                    var capacity by rememberSaveable { mutableIntStateOf(plan.capacity) }
                    val estimates = remember { mutableStateMapOf<String, Int>().apply {
                        tasks.forEach { row -> plan.estimateOrNull(row.task.id)?.let { put(row.task.id, it) } }
                    } }
                    val planned = estimates.values.sum()
                    val unestimated = tasks.count { it.task.id !in estimates }
                    fun save() {
                        plan.limit(capacity)
                        estimates.forEach(plan::allocate)
                    }
                    Heading(if (planned > capacity) "A little too much today" else "Today’s time budget")
                    Caption("${kotlin.math.abs(capacity - planned)} min " +
                        (if (planned > capacity) "over capacity" else "available") +
                        if (unestimated > 0) " · $unestimated tasks not estimated" else "")
                    CapacityStrip(planned, capacity, tasks.mapNotNull { row ->
                        estimates[row.task.id]?.let { minutes ->
                            val color = runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(row.projectColor)) }
                                .getOrDefault(Accent)
                            minutes to color
                        }
                    })
                    if (planned > capacity) Caption("${planned - capacity} minutes over. Choose a task below to schedule on another day.")
                    CommandStrip {
                        Command("− 5") { capacity = (capacity - 5).coerceAtLeast(5) }
                        Caption("${capacity} min capacity")
                        Command("+ 5") { capacity += 5 }
                    }
                    tasks.forEach { row ->
                        Text(row.task.taskName, color = Ink)
                        if (row.task.id !in estimates) {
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

@Composable
internal fun ReorderTask(item: TaskWithRelatedNames, index: Int, ids: List<String>, plan: DayPlan) {
    val height = with(LocalDensity.current) { 78.dp.toPx() }
    var shift by remember(item.task.id) { mutableFloatStateOf(0f) }
    fun move(to: Int) {
        if (to != index) plan.prioritize(ids.toMutableList().apply { add(to, removeAt(index)) })
        shift = 0f
    }
    Row(Modifier.fillMaxWidth().height(68.dp).graphicsLayer { translationY = shift }.background(Tile),
        verticalAlignment = Alignment.CenterVertically) {
        Text(item.task.taskName, Modifier.weight(1f).padding(8.dp), maxLines = 2, color = Ink)
        if (index > 0) TextButton(onClick = { move(index - 1) }) { Text("↑") }
        if (index < ids.lastIndex) TextButton(onClick = { move(index + 1) }) { Text("↓") }
        Box(Modifier.size(48.dp).pointerInput(ids) {
            detectVerticalDragGestures(onDragEnd = {
                move((index + (shift / height).roundToInt()).coerceIn(ids.indices))
            }, onDragCancel = { shift = 0f }) { change, amount -> change.consume(); shift += amount }
        }, contentAlignment = Alignment.Center) { Text("☰", color = Accent) }
    }
}
