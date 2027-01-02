package com.example.alivetasks.ui.tasks

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull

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
    val openSchedule: () -> Unit = { editing = true }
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

    if (!editing) return
    val dates = remember {
        val first = task.dueStartDate.parseLocalDateOrNull() ?: selectedDay
        DateDraft(first, task.dueEndDate.parseLocalDateOrNull()?.coerceAtLeast(first))
    }
    val completionDays = LocalCompletionDays.current
    val markedDays = remember(completionDays) { completionDays() }
    var repeat by remember { mutableStateOf(task.recurrenceRule ?: RecurrenceHelper.NONE) }
    var repeatMenu by remember { mutableStateOf(false) }
    var start by remember { mutableStateOf(if (dateOnly) null else parseThreadTime(task.startTime)) }
    var end by remember { mutableStateOf(if (dateOnly) null else parseThreadTime(task.endTime)) }
    var expanded by remember { mutableStateOf(start != null || end != null) }
    var timeField by remember { mutableStateOf<String?>(null) }
    val from = start?.let { dates.start?.atTime(it) }
    val until = end?.let { dates.end?.atTime(it) }
    val minutes = if (from != null && until != null) Duration.between(from, until).toMinutes() else null
    val validTime = (start == null && end == null) || (minutes != null && minutes >= MinTaskDuration)
    DateSelectionDialog(dates, rangeEnabled = true, markedDays = markedDays,
        dismiss = { editing = false }, canSave = validTime,
        confirm = { first, last ->
            onSave(first, last, start, end, repeat)
            editing = false
        }) {
        if (!dateOnly) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
                .appHapticClickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
                Icon(ModernIcons.Clock, null, tint = Muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Set time", Modifier.weight(1f), color = Ink)
                Icon(if (expanded) ModernIcons.ChevronUp else ModernIcons.ChevronDown,
                    if (expanded) "Collapse" else "Expand", tint = Muted, modifier = Modifier.size(18.dp))
            }
            if (expanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField("START TIME", start, Modifier.weight(1f)) { timeField = "Start" }
                    TimeField("END TIME", end, Modifier.weight(1f)) { timeField = "End" }
                }
                if (start != null || end != null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (minutes != null && validTime) BodyCaption("Duration  ${minutes / 60}h ${minutes % 60}m")
                        Spacer(Modifier.weight(1f))
                        ThreadTextButton(onClick = { start = null; end = null }) { Text("Clear time", color = Accent) }
                    }
                }
            }
            if (dates.valid && !validTime) Text(
                "Choose a start and end at least $MinTaskDuration minutes apart.", color = RailRed, fontSize = 12.sp)
            HorizontalDivider(color = FBorder)
            Box {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { repeatMenu = true },
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(ModernIcons.Ritual, null, tint = Muted, modifier = Modifier.size(20.dp))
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
            if (!expanded && (start != null || end != null)) {
                ThreadTextButton(onClick = { start = null; end = null }) { Text("Set as Anytime", color = Accent) }
            }
        }
    }
    if (timeField != null) {
        val field = checkNotNull(timeField)
        val initial = if (field == "Start") start ?: LocalTime.of(9, 0)
            else end ?: start?.plusMinutes((estimate ?: 30).toLong()) ?: LocalTime.of(9, 30)
        key(field) {
            ScheduleTimePicker(
                field = field,
                initial = initial,
                use24HourTime = use24HourTime,
                onDismiss = { timeField = null }
            ) { time ->
                if (field == "Start") {
                    start = time
                    timeField = "End"
                } else {
                    end = time
                    timeField = null
                }
            }
        }
    }
}

@Composable
private fun TimeField(label: String, value: LocalTime?, modifier: Modifier, open: () -> Unit) {
    ThreadGlassPanel(HomeControlRadius, modifier.clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(onClick = open), color = Paper) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Caption(label)
            Text(value?.formatThreadTime(LocalUse24HourTime.current) ?: "—", color = Accent, fontSize = 14.sp)
        }
    }
}
