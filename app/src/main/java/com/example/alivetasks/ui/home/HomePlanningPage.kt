package com.example.alivetasks.ui.home
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.LocalDate
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.*

@Composable
internal fun PlanningPage(tasks: List<TaskWithRelatedNames>, plan: DayPlan,
                          readOnly: Boolean, focusedMinutes: (String) -> Int,
                          move: (TaskWithRelatedNames, LocalDate) -> Unit,
                          moveToInbox: (TaskWithRelatedNames) -> Unit) {
    val chooseDate = LocalThemedDatePicker.current
    val capacity = plan.capacity
    val estimates = tasks.associate { row -> row.task.id to plan.estimateFor(row.task) }
    val (doneTasks, openTasks) = tasks.partition { it.task.status == "Done" }
    val completedMinutes = doneTasks.sumOf { focusedMinutes(it.task.id).takeIf { minutes -> minutes > 0 } ?: estimates[it.task.id] ?: 0 }
    val planned = openTasks.sumOf { estimates[it.task.id] ?: 0 }
    val allocated = planned + completedMinutes
    val over = allocated > capacity
    val unestimated = openTasks.count { estimates[it.task.id] == null }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var choosingMove by rememberSaveable { mutableStateOf(false) }
    val moving = !readOnly && choosingMove
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DayThreadHeading("Time budget")
        ThreadGlassPanel(16.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Caption(plan.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")).uppercase())
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Caption(if (over) "OVER CAPACITY" else "BUDGET NOT ALLOCATED")
                        val balance = abs(capacity - allocated).toString()
                        Text("$balance min", color = if (over) RailRed else Accent,
                            fontSize = if (balance.length > 3) 40.sp else 50.sp, lineHeight = 56.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BudgetLegendItem("Done", focusEnergyColor("Light"))
                        BudgetLegendItem("Planned", Accent)
                        BudgetLegendItem("Available", Ink.copy(alpha = .18f))
                        BudgetLegendItem("Over budget", RailRed)
                    }
                }
                Spacer(Modifier.height(8.dp))
                CapacityStrip(allocated, capacity, completedMinutes, allocationTray = true)
                BodyCaption("Each bar = 5 minutes", Modifier.padding(top = 4.dp))
                if (over && !readOnly && openTasks.isNotEmpty()) {
                    Text("Shorten an estimate or move a task to free up time.",
                        Modifier.padding(top = 8.dp), color = RailRed, fontSize = 12.sp)
                }
                val focusTotal = tasks.sumOf { focusedMinutes(it.task.id) }
                if (focusTotal > 0) Caption("${focusTotal}m focused", Modifier.padding(top = 4.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Caption("${completedMinutes}m done · ${planned}m planned")
                    Spacer(Modifier.weight(1f))
                    if (readOnly) Caption("${capacity}m capacity")
                    else Text("${capacity}m capacity · Edit ↗", Modifier.clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button) { editing = "capacity" }.padding(vertical = 8.dp),
                        color = Accent, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
                }
            }
        }
        if (!readOnly && openTasks.isNotEmpty()) {
            if (moving) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Choose a task to move", Modifier.weight(1f), color = Ink,
                        style = MaterialTheme.typography.titleMedium)
                    ThreadTextButton(onClick = { choosingMove = false }) { Text("Cancel") }
                }
                BodyCaption("Reschedule a task or put it back in your Inbox.")
            } else {
                FPrimaryButton("Move a task") { choosingMove = true }
            }
        }
        if (!moving && unestimated > 0) {
            BodyCaption(
                "$unestimated open ${if (unestimated == 1) "task has" else "tasks have"} no estimate. Only estimated work counts toward the budget.",
                Modifier.padding(bottom = 8.dp)
            )
        }
        if (!moving && openTasks.isNotEmpty()) {
            Caption("OPEN · ${openTasks.size}" + if (readOnly) " · READ ONLY" else "", Modifier.padding(top = 8.dp))
        }
        openTasks.forEach { row ->
            if (moving) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(row.task.taskName, color = Ink, fontSize = 14.sp)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        TaskActionLink("Choose a date", icon = ModernIcons.RoundedCalendar) {
                            chooseDate(plan.date) { date ->
                                if (date != plan.date) move(row, date)
                            }
                        }
                        TaskActionLink("Move to Inbox", icon = ModernIcons.Inbox) { moveToInbox(row) }
                        val today = LocalDate.now()
                        if (plan.date != today) {
                            TaskActionLink("Move to today", primary = true, icon = ModernIcons.RoundedCalendar) { move(row, today) }
                        }
                    }
                }
            } else {
                val rowAction = if (readOnly) Modifier else Modifier.clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button) { editing = row.task.id }
                Row(Modifier.fillMaxWidth().then(rowAction).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(row.task.taskName, Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                    Spacer(Modifier.width(8.dp))
                    val minutes = estimates[row.task.id]?.let { "${it}m" }
                    val label = if (readOnly) minutes ?: "No estimate" else "${minutes ?: "Set estimate"} ⌄"
                    Column(horizontalAlignment = Alignment.End) {
                        Text(label, color = if (readOnly) Muted else Accent, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
                        val actual = focusedMinutes(row.task.id)
                        if (actual > 0) BodyCaption("${actual}m focused")
                    }
                }
            }
            HorizontalDivider(color = compactListDividerColor())
        }
        if (!moving && doneTasks.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Caption("DONE · ${doneTasks.size} · READ ONLY")
            BodyCaption("Recorded focus time counts toward your budget. Tasks without a recording use their estimate.", Modifier.padding(top = 4.dp))
            doneTasks.forEach { row ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    CompletionTick(Muted)
                    Text(row.task.taskName, Modifier.weight(1f), color = Muted, fontSize = 14.sp)
                    val duration = focusedMinutes(row.task.id).takeIf { it > 0 }?.let { "${it}m focused" }
                        ?: estimates[row.task.id]?.let { "${it}m estimated" } ?: "No estimate"
                    Text(duration,
                        color = Muted, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
                }
                HorizontalDivider(color = compactListDividerColor())
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    editing?.takeUnless { readOnly }?.let { key ->
        EstimateMinutesDialog(
            initial = if (key == "capacity") capacity else estimates[key],
            title = if (key == "capacity") "Edit capacity" else "Task estimate",
            dismiss = { editing = null }
        ) { minutes ->
            if (key == "capacity") plan.limit(minutes)
            else openTasks.firstOrNull { it.task.id == key }?.let { plan.setEstimate(it.task, minutes) }
            editing = null
        }
    }
}

@Composable
private fun BudgetLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(width = 5.dp, height = 14.dp).background(color))
        BodyCaption(label)
    }
}

@Composable
internal fun EstimateMinutesDialog(
    initial: Int?, title: String = "Task estimate", dismiss: () -> Unit, apply: (Int) -> Unit
) {
    var input by rememberSaveable(initial, title) { mutableStateOf(initial?.toString().orEmpty()) }
    val minutes = input.toIntOrNull()?.takeIf { it in 1..9999 }
    val invalid = input.isNotEmpty() && minutes == null
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(input, { input = it.filter(Char::isDigit).take(4) }, singleLine = true,
                label = { Text("Minutes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = invalid, supportingText = if (invalid) ({ Text("Enter a whole number from 1 to 9999.") }) else null)
        },
        confirmButton = {
            HapticTextButton(primary = true, enabled = minutes != null, onClick = { minutes?.let(apply) }) { Text("Apply") }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } }
    )
}
