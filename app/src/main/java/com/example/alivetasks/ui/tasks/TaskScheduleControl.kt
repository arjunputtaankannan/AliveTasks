package com.example.alivetasks.ui.tasks

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.util.RecurrenceHelper
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListScheduleButton(
    task: Task,
    selectedDay: LocalDate,
    estimate: Int?,
    enabled: Boolean = true,
    emptyLabel: String? = null,
    dateOnly: Boolean = false,
    trigger: (@Composable (() -> Unit) -> Unit)? = null,
    onSave: (LocalDate, LocalDate, LocalTime?, LocalTime?, String) -> Unit
) {
    val use24HourTime = LocalUse24HourTime.current
    val compact = LocalCompactHome.current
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
        date = task.dueStartDate.parseLocalDateOrNull() ?: selectedDay
        endDate = task.dueEndDate.parseLocalDateOrNull()
            ?.coerceAtLeast(date) ?: date
        month = YearMonth.from(date)
        pickingEnd = false
        repeat = task.recurrenceRule ?: RecurrenceHelper.NONE
        start = if (dateOnly) null else parseThreadTime(task.startTime)
        end = if (dateOnly) null else parseThreadTime(task.endTime)
        editing = true
    }
    if (trigger != null) trigger(openSchedule)
    else Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = "Edit schedule", onClick = openSchedule),
        contentAlignment = Alignment.Center
    ) {
        ThreadGlassPanel(HomeControlRadius) {
            Row(
                Modifier.heightIn(min = ControlPillHeight).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(ModernIcons.Clock, null, tint = Accent, modifier = Modifier.size(17.dp))
                val label = emptyLabel ?: if (compact) {
                    task.scheduleDateTimeLabel(use24HourTime) ?: shortDate(selectedDay.toString())
                } else taskScheduleLabel(task, estimate)
                Text(label, color = Ink, fontSize = 11.sp,
                    maxLines = if (compact) 2 else 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (timeField != null) {
        val field = checkNotNull(timeField)
        val initial = if (field == "Start") start ?: LocalTime.of(9, 0)
            else end ?: start?.plusMinutes((estimate ?: 30).toLong()) ?: LocalTime.of(9, 30)
        ScheduleTimePicker(
            field = field,
            initial = initial,
            use24HourTime = use24HourTime,
            onDismiss = { timeField = null }
        ) { time ->
            if (field == "Start") start = time else end = time
            timeField = null
        }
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
                    BodyCaption(if (pickingEnd) "Tap another date to set the end, or save for one day."
                        else "Tap one date for a day, or two dates for a range.")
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
                    if (!dateOnly) {
                    HorizontalDivider(color = Tile)
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(ModernIcons.Clock, null, tint = Muted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        if (from == null && until == null) {
                            Text("Set time", Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { timeField = "Start" }
                                .padding(vertical = 8.dp), color = Ink)
                        } else {
                            Text(from?.formatThreadTime(use24HourTime) ?: "Start",
                                Modifier.clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { timeField = "Start" }.padding(vertical = 8.dp),
                                color = Accent, fontSize = 12.sp, maxLines = 1)
                            Text(" – ", color = Muted, maxLines = 1)
                            Text(until?.formatThreadTime(use24HourTime) ?: "End",
                                Modifier.clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { timeField = "End" }.padding(vertical = 8.dp),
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
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { repeatMenu = true },
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(ModernIcons.RoundedRepeat, null, tint = Muted, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (repeat == RecurrenceHelper.NONE) "Repeat" else "Repeat · ${RecurrenceHelper.getLabel(repeat)}",
                                color = Ink)
                        }
                        ThreadDropdownMenu(expanded = repeatMenu, onDismissRequest = { repeatMenu = false }) {
                            RecurrenceHelper.ALL_RULES.forEach { (rule, label) ->
                                HapticDropdownMenuItem(text = { Text(label) }, onClick = { repeat = rule; repeatMenu = false })
                            }
                        }
                    }
                    if (!valid) Text(
                        if (endDate < date) "Choose an end date on or after the start date."
                        else "Choose a start and end at least $MinTaskDuration minutes apart.",
                        color = RailRed
                    )
                    if (from != null || until != null) {
                        ThreadTextButton(onClick = { start = null; end = null }) { Text("Set as Anytime") }
                    }
                    }
                }
            },
            confirmButton = { ThreadTextButton(primary = true, enabled = valid, onClick = {
                onSave(date, endDate, from, until, repeat)
                editing = false
            }) { Text("Done") } },
            dismissButton = { ThreadTextButton(onClick = { editing = false }) { Text("Cancel") } },
            containerColor = Tile,
            tonalElevation = 0.dp
        )
    }
}
