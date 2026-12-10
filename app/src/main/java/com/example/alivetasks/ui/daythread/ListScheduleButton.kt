package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.util.RecurrenceHelper
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListScheduleButton(
    task: Task,
    selectedDay: LocalDate,
    estimate: Int?,
    enabled: Boolean = true,
    emptyLabel: String? = null,
    trigger: (@Composable (() -> Unit) -> Unit)? = null,
    onSave: (LocalDate, LocalDate, LocalTime?, LocalTime?, String) -> Unit
) {
    val use24HourTime = LocalUse24HourTime.current
    var editing by remember(task.id) { mutableStateOf(false) }
    var date by remember(task.id) { mutableStateOf(selectedDay) }
    var endDate by remember(task.id) { mutableStateOf(selectedDay) }
    var repeat by remember(task.id) { mutableStateOf(RecurrenceHelper.NONE) }
    var repeatMenu by remember(task.id) { mutableStateOf(false) }
    var start by remember(task.id) { mutableStateOf<LocalTime?>(null) }
    var end by remember(task.id) { mutableStateOf<LocalTime?>(null) }
    var timeField by remember(task.id) { mutableStateOf<String?>(null) }
    var pickingEnd by remember(task.id) { mutableStateOf(false) }
    var month by remember(task.id) { mutableStateOf(YearMonth.from(selectedDay)) }

    val openSchedule: () -> Unit = {
        date = task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: selectedDay
        endDate = task.dueEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.coerceAtLeast(date) ?: date
        month = YearMonth.from(date)
        pickingEnd = false
        repeat = task.recurrenceRule ?: RecurrenceHelper.NONE
        start = parseThreadTime(task.startTime)
        end = parseThreadTime(task.endTime)
        editing = true
    }
    if (trigger != null) trigger(openSchedule)
    else Row(
        Modifier.heightIn(min = LibraryButtonHeight).clip(RoundedCornerShape(12.dp)).background(Tile)
            .appHapticClickable(enabled = enabled, onClick = openSchedule).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Outlined.Schedule, "Edit schedule", tint = Accent, modifier = Modifier.size(17.dp))
        Text(emptyLabel ?: taskScheduleLabel(task, estimate), color = Ink, fontSize = 11.sp)
    }

    if (timeField != null) {
        val field = checkNotNull(timeField)
        val initial = if (field == "Start") start ?: LocalTime.of(9, 0)
            else end ?: start?.plusMinutes((estimate ?: 30).toLong()) ?: LocalTime.of(9, 30)
        val picker = rememberTimePickerState(initial.hour, initial.minute, is24Hour = use24HourTime)
        ThreadAlertDialog(
            onDismissRequest = { timeField = null },
            title = { Text("$field time") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(picker) } },
            confirmButton = {
                TextButton(onClick = {
                    val time = LocalTime.of(picker.hour, picker.minute)
                    if (field == "Start") start = time else end = time
                    timeField = null
                }) { Text("Set time") }
            },
            dismissButton = { TextButton(onClick = { timeField = null }) { Text("Cancel") } },
            containerColor = Paper
        )
    }
    if (editing && timeField == null) {
        val from = start
        val until = end
        val minutes = if (from != null && until != null) Duration.between(date.atTime(from), endDate.atTime(until)).toMinutes() else null
        val valid = endDate >= date && ((from == null && until == null) || (minutes != null && minutes >= MinTaskDuration))
        ThreadAlertDialog(
            onDismissRequest = { editing = false },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ScheduleRangeCalendar(month, date, endDate,
                        changeMonth = { month = month.plusMonths(it) }) { picked ->
                        if (!pickingEnd) {
                            date = picked
                            endDate = picked
                            pickingEnd = true
                        } else {
                            endDate = maxOf(date, picked)
                            date = minOf(date, picked)
                            pickingEnd = false
                        }
                    }
                    HorizontalDivider(color = Tile)
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Schedule, null, tint = Muted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        if (from == null && until == null) {
                            Text("Set time", Modifier.weight(1f).appHapticClickable { timeField = "Start" }
                                .padding(vertical = 10.dp), color = Ink)
                        } else {
                            Text(from?.formatThreadTime(use24HourTime) ?: "Start",
                                Modifier.appHapticClickable { timeField = "Start" }.padding(vertical = 10.dp),
                                color = Accent, fontSize = 12.sp, maxLines = 1)
                            Text(" – ", color = Muted, maxLines = 1)
                            Text(until?.formatThreadTime(use24HourTime) ?: "End",
                                Modifier.appHapticClickable { timeField = "End" }.padding(vertical = 10.dp),
                                color = Accent, fontSize = 12.sp, maxLines = 1)
                            if (valid && minutes != null) {
                                val hours = minutes / 60
                                val rest = minutes % 60
                                Text(" · " + if (hours == 0L) "$rest min" else "${hours}h ${rest}m",
                                    color = Muted, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    HorizontalDivider(color = Tile)
                    Box {
                        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).appHapticClickable { repeatMenu = true },
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Repeat, null, tint = Muted, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(if (repeat == RecurrenceHelper.NONE) "Repeat" else "Repeat · ${RecurrenceHelper.getLabel(repeat)}",
                                color = Ink)
                        }
                        ThreadDropdownMenu(expanded = repeatMenu, onDismissRequest = { repeatMenu = false }) {
                            RecurrenceHelper.ALL_RULES.forEach { (rule, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { repeat = rule; repeatMenu = false })
                            }
                        }
                    }
                    if (!valid) Text(
                        if (endDate < date) "Choose an end date on or after the start date."
                        else "Choose a start and end at least $MinTaskDuration minutes apart.",
                        color = RailRed
                    )
                    if (from != null || until != null) {
                        TextButton(onClick = { start = null; end = null }) { Text("Set as Anytime") }
                    }
                }
            },
            confirmButton = { TextButton(enabled = valid, onClick = {
                onSave(date, endDate, from, until, repeat)
                editing = false
            }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
            containerColor = Paper
        )
    }
}


@Composable
private fun ScheduleRangeCalendar(
    month: YearMonth,
    start: LocalDate,
    end: LocalDate,
    changeMonth: (Long) -> Unit,
    pick: (LocalDate) -> Unit
) {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value % 7
    val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM")
    val dayDescription = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { changeMonth(-1) }) {
            Icon(Icons.Outlined.KeyboardArrowLeft, "Previous month", tint = Ink)
        }
        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Ink)
        IconButton(onClick = { changeMonth(1) }) {
            Icon(Icons.Outlined.KeyboardArrowRight, "Next month", tint = Ink)
        }
    }
    Text(
        if (start == end) start.format(dayFormat) else "${start.format(dayFormat)} → ${end.format(dayFormat)}",
        color = Accent, fontSize = 12.sp
    )
    Row(Modifier.fillMaxWidth()) {
        listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
            Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                Text(label, color = Muted, fontSize = 10.sp)
            }
        }
    }
    repeat(6) { week ->
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { weekday ->
                val number = week * 7 + weekday - leading + 1
                if (number !in 1..month.lengthOfMonth()) {
                    Spacer(Modifier.weight(1f).height(33.dp))
                } else {
                    val day = month.atDay(number)
                    val inRange = day in start..end
                    val endpoint = day == start || day == end
                    Box(Modifier.weight(1f).height(33.dp)
                        .appHapticClickable { pick(day) }
                        .semantics {
                            contentDescription = day.format(dayDescription)
                            selected = inRange
                        }, contentAlignment = Alignment.Center) {
                        if (inRange && start != end) {
                            Box(Modifier.fillMaxWidth().height(26.dp).background(Accent.copy(alpha = 0.16f)))
                        }
                        Box(Modifier.size(28.dp).background(
                            if (endpoint) ActionFill else androidx.compose.ui.graphics.Color.Transparent,
                            androidx.compose.foundation.shape.CircleShape
                        ), contentAlignment = Alignment.Center) {
                            Text(number.toString(), color = if (endpoint) ActionLabel else Ink, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
