package com.example.alivetasks.ui.tasks
import com.example.alivetasks.ui.common.*
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.navigation.LibraryTabs
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.reminder.ReminderRule
import com.example.alivetasks.reminder.MAX_REMINDER_RULES
import com.example.alivetasks.reminder.decodeReminderRules
import com.example.alivetasks.reminder.TaskReminderReceiver
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.*
import kotlinx.coroutines.delay

private val modes = linkedMapOf(
    ReminderManager.MODE_NOTIFICATION to "Notification",
    ReminderManager.MODE_ALARM to "Alarm",
    ReminderManager.MODE_CALL to "Call"
)

internal fun reminderName(mode: String) = modes[mode] ?: "Notification"

internal fun List<ReminderRule>.primaryReminder(task: Task): Pair<Long?, String> {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val next = mapNotNull { rule ->
        rule.next(now, task.dueStartDate, task.dueEndDate, zone, task.startTime)?.let { it to rule.mode }
    }.minByOrNull { it.first }
    return next ?: firstOrNull()?.let { rule ->
        (rule.next(Long.MIN_VALUE, task.dueStartDate, task.dueEndDate, zone, task.startTime)
            ?: rule.first.atTime(rule.time).atZone(zone).toInstant().toEpochMilli()) to rule.mode
    }
        ?: (null to ReminderManager.MODE_NOTIFICATION)
}

@Composable
internal fun TaskReminderDialog(
    task: Task, saved: Long?, initialMode: String, rulesJson: String?, dismiss: () -> Unit,
    apply: (List<ReminderRule>) -> Unit
) {
    val originalRules = remember { decodeReminderRules(rulesJson, saved, initialMode) }
    var rules by remember { mutableStateOf(originalRules) }
    var editing by remember { mutableStateOf<Int?>(if (rules.isEmpty()) 0 else null) }
    val use24 = LocalUse24HourTime.current
    val index = editing
    if (index != null) {
        key(index) {
            ReminderRulePicker(task, rules.getOrNull(index), initialMode, dismiss = {
                if (rules.isEmpty() && originalRules.isEmpty()) dismiss() else editing = null
            }) { rule ->
                val adding = index == rules.size
                rules = rules.toMutableList().apply {
                    if (adding) add(rule) else this[index] = rule
                }
                apply(rules)
                dismiss()
            }
        }
        return
    }
    val close = {
        if (rules != originalRules) apply(rules)
        dismiss()
    }
    ThreadAlertDialog(
        onDismissRequest = close,
        containerColor = Paper,
        title = { Text("Reminders", color = Ink, fontFamily = PrimaryFontFamily) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rules.isEmpty()) BodyCaption("No reminders yet. Add one to get an alert for this item.")
                rules.forEachIndexed { position, rule ->
                    if (position > 0) TasksDivider()
                    val schedule = rule.beforeStartMinutes?.let { "${offsetLabel(it)} before start" } ?: run {
                        val dates = if (rule.first == rule.last) shortDate(rule.first.toString())
                            else "Daily · ${shortDate(rule.first.toString())} – ${shortDate(rule.last.toString())}"
                        "$dates · ${rule.time.formatThreadTime(use24)}"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
                                .appHapticClickable(role = Role.Button, onClickLabel = "Edit reminder") { editing = position },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(reminderModeIcon(rule.mode), null, tint = Muted, modifier = Modifier.size(16.dp))
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Caption(reminderName(rule.mode))
                                    Icon(ModernIcons.ArrowOutward, null, tint = Muted, modifier = Modifier.size(12.dp))
                                }
                                BodyCaption(schedule)
                            }
                        }
                        ReminderClearButton("Remove reminder", iconSize = 20.dp) {
                            rules = rules.toMutableList().apply { removeAt(position) }
                        }
                    }
                }
                if (rules.size >= MAX_REMINDER_RULES) BodyCaption("You can save up to $MAX_REMINDER_RULES reminders per item.")
            }
        },
        dismissButton = { HapticTextButton(onClick = close) { Text("Close") } },
        confirmButton = {
            if (rules.size < MAX_REMINDER_RULES) {
                HapticTextButton(onClick = { editing = rules.size }) {
                    Icon(ModernIcons.RoundedPlus, null, tint = Accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add reminder", color = Accent)
                }
            }
        }
    )
}

@Composable
private fun ReminderRulePicker(task: Task, rule: ReminderRule?, initialMode: String, dismiss: () -> Unit,
    apply: (ReminderRule) -> Unit) {
    val now = LocalDateTime.now()
    val lower = task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val upper = lower?.let { start ->
        task.dueEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.coerceAtLeast(start) ?: start
    }
    val earliest = maxOf(now.toLocalDate(), lower ?: now.toLocalDate())
    val defaultDate = if (upper != null && earliest > upper) upper else earliest
    var first by remember { mutableStateOf(rule?.first ?: defaultDate) }
    var last by remember { mutableStateOf(rule?.last ?: defaultDate) }
    var repeat by remember { mutableStateOf(when {
        rule?.beforeStartMinutes != null -> "Before start"
        rule != null && rule.first != rule.last -> "Daily"
        else -> "Once"
    }) }
    var offset by remember { mutableLongStateOf(rule?.beforeStartMinutes ?: 15L) }
    var datePicker by remember { mutableStateOf(false) }
    var fixedDayTimePicker by remember { mutableStateOf(false) }
    var offsetPicker by remember { mutableStateOf(false) }
    var showPastStartWarning by remember { mutableStateOf(false) }
    var time by remember {
        mutableStateOf(rule?.time ?: if (defaultDate == now.toLocalDate()) now.plusMinutes(10).toLocalTime()
            .takeIf { it > now.toLocalTime() }?.withSecond(0)?.withNano(0) ?: LocalTime.MAX
        else parseThreadTime(task.startTime) ?: LocalTime.of(9, 0))
    }
    var mode by remember { mutableStateOf(rule?.mode ?: initialMode) }
    val use24 = LocalUse24HourTime.current
    val context = LocalContext.current
    val manager = context.getSystemService(NotificationManager::class.java)
    var refresh by remember { mutableIntStateOf(0) }
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    val channel = when (mode) {
        ReminderManager.MODE_ALARM -> TaskReminderReceiver.CHANNEL_ALARMS
        ReminderManager.MODE_CALL -> TaskReminderReceiver.CHANNEL_CALLS
        else -> TaskReminderReceiver.CHANNEL_NOTIFICATIONS
    }
    val issue = remember(mode, refresh) {
        when {
            !manager.areNotificationsEnabled() -> "Enable notifications" to Settings.ACTION_APP_NOTIFICATION_SETTINGS
            Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE ->
                "Enable this notification channel" to Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
            Build.VERSION.SDK_INT >= 31 && !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms() ->
                "Allow exact alarms to avoid delays" to Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
            Build.VERSION.SDK_INT >= 34 && mode != ReminderManager.MODE_NOTIFICATION && !manager.canUseFullScreenIntent() ->
                "Allow full-screen alerts when locked" to Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT
            else -> null
        }
    }
    fun dateEnabled(date: LocalDate) = date >= earliest && (upper == null || date <= upper)
    val startAt = lower?.atTime(parseThreadTime(task.startTime) ?: LocalTime.of(9, 0))
        ?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val startPassed = startAt != null && startAt <= currentTime
    val selectedRepeat = if (startPassed && repeat == "Before start") "Once" else repeat
    val early = selectedRepeat == "Before start"
    val daily = selectedRepeat == "Daily"
    LaunchedEffect(startAt) {
        if (startAt != null) {
            while (true) {
                currentTime = System.currentTimeMillis()
                if (currentTime >= startAt) break
                delay(1_000)
            }
        }
    }
    LaunchedEffect(startPassed) {
        if (startPassed && repeat == "Before start") {
            repeat = "Once"
            offsetPicker = false
            showPastStartWarning = true
        }
    }
    if (fixedDayTimePicker && lower != null) {
        ScheduleTimePicker("Reminder", time, use24, { fixedDayTimePicker = false }) { selectedTime ->
            first = lower
            last = lower
            time = selectedTime
            fixedDayTimePicker = false
        }
        return
    }
    if (datePicker) {
        ReminderSchedulePicker(first, if (daily) last else first, time, daily, ::dateEnabled,
            dismiss = { datePicker = false }) { from, through, selectedTime ->
            first = from
            last = through
            time = selectedTime
            datePicker = false
        }
        return
    }
    if (offsetPicker && early) {
        ReminderOffsetPicker(offset, startAt, currentTime, dismiss = { offsetPicker = false }) {
            offset = it
            offsetPicker = false
        }
        return
    }
    val draft = ReminderRule(if (early) lower ?: first else first, if (daily) last else if (early) lower ?: first else first,
        time, mode, beforeStartMinutes = offset.takeIf { early })
    val valid = (early || dateEnabled(first) && dateEnabled(draft.last)) &&
        draft.next(if (early) currentTime else System.currentTimeMillis(),
            task.dueStartDate, task.dueEndDate, startTime = task.startTime) != null
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        containerColor = Paper,
        title = { Text(if (rule == null) "Add reminder" else "Edit reminder", color = Ink, fontFamily = PrimaryFontFamily) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Caption("TYPE")
                LibraryTabs(modes.values.toList(), reminderName(mode),
                    grouped = useBuiltInGlassButtons,
                    icons = modes.entries.associate { (key, label) -> label to reminderModeIcon(key) }) { selected ->
                    mode = modes.entries.first { it.value == selected }.key
                }
                val repeats = buildList {
                    add("Once")
                    if (upper != null && earliest < upper || daily) add("Daily")
                    if (lower != null) add("Before start")
                }
                if (repeats.size > 1) {
                    Caption("WHEN")
                    LibraryTabs(repeats, selectedRepeat, icons = mapOf(
                        "Once" to ModernIcons.RoundedCalendar,
                        "Daily" to ModernIcons.RoundedRepeat,
                        "Before start" to ModernIcons.Clock
                    ), unavailable = if (startPassed) setOf("Before start") else emptySet()) { selected ->
                        if (selected == "Before start" && startAt != null && startAt <= System.currentTimeMillis()) {
                            currentTime = System.currentTimeMillis()
                            repeat = "Once"
                            last = first
                            showPastStartWarning = true
                        } else if (selected != selectedRepeat) {
                            showPastStartWarning = false
                            repeat = selected
                            if (selected == "Daily") {
                                first = earliest
                                last = upper ?: earliest
                            } else last = first
                        }
                    }
                }
                if (early) {
                    DetailProperty("Before", offsetLabel(offset), leadingIcon = ModernIcons.Clock) { offsetPicker = true }
                    ReminderOffsetFeedback(startAt, offset, currentTime) { offset = it }
                } else {
                    if (selectedRepeat == "Once" && showPastStartWarning) {
                        BodyCaption("The scheduled start has passed. Choose a future time for a one-time reminder.")
                    }
                    val dates = if (first == draft.last) shortDate(first.toString())
                        else "${shortDate(first.toString())} – ${shortDate(draft.last.toString())}"
                    DetailProperty("Schedule", "$dates · ${time.formatThreadTime(use24)}",
                        leadingIcon = ModernIcons.RoundedCalendar) {
                        if (lower != null && lower == upper && dateEnabled(lower) && !daily) {
                            fixedDayTimePicker = true
                        } else {
                            datePicker = true
                        }
                    }
                    if (!valid) BodyCaption("Choose a future time within the schedule.")
                }
                if (issue != null) HapticTextButton(onClick = {
                    val uri = Uri.parse("package:" + context.packageName)
                    val action = Intent(issue.second)
                    if (Build.VERSION.SDK_INT >= 26 && issue.second in listOf(Settings.ACTION_APP_NOTIFICATION_SETTINGS, Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)) {
                        action.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        action.putExtra(Settings.EXTRA_CHANNEL_ID, channel)
                    } else action.data = uri
                    settings.launch(if (action.resolveActivity(context.packageManager) != null) action
                        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                }) {
                    Icon(ModernIcons.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(issue.first, color = Accent)
                }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel", color = Muted) } },
        confirmButton = {
            HapticTextButton(enabled = valid, onClick = {
                if (draft.next(System.currentTimeMillis(), task.dueStartDate, task.dueEndDate, startTime = task.startTime) != null) apply(draft)
            }) { Text("Done", color = if (valid) Accent else Muted) }
        }
    )
}

@Composable
private fun ReminderSchedulePicker(
    first: LocalDate, last: LocalDate, initialTime: LocalTime, daily: Boolean, dateEnabled: (LocalDate) -> Boolean,
    dismiss: () -> Unit, apply: (LocalDate, LocalDate, LocalTime) -> Unit
) {
    var from by remember { mutableStateOf(first) }
    var through by remember { mutableStateOf(last) }
    var month by remember { mutableStateOf(YearMonth.from(first)) }
    var pickingEnd by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(initialTime) }
    var pickingTime by remember { mutableStateOf(false) }
    val use24 = LocalUse24HourTime.current
    if (pickingTime) {
        ScheduleTimePicker("Reminder", time, use24, { pickingTime = false }) {
            time = it
            pickingTime = false
        }
        return
    }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Reminder schedule", fontFamily = PrimaryFontFamily) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ScheduleRangeCalendar(month, from, through, changeMonth = { month = month.plusMonths(it) },
                    dateEnabled = dateEnabled) { picked ->
                    if (daily && pickingEnd) {
                        through = maxOf(from, picked)
                        from = minOf(from, picked)
                        pickingEnd = false
                    } else {
                        from = picked
                        through = picked
                        pickingEnd = daily
                    }
                }
                if (daily) BodyCaption(if (pickingEnd) "Select the last day, or save for one day." else "Select the first and last day.")
                TasksDivider()
                DetailProperty("Time", time.formatThreadTime(use24), leadingIcon = ModernIcons.Clock) {
                    pickingTime = true
                }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            HapticTextButton(enabled = dateEnabled(from) && dateEnabled(through), onClick = { apply(from, through, time) }) {
                Text("Done")
            }
        }
    )
}

private val offsetUnits = linkedMapOf("Minutes" to 1L, "Hours" to 60L, "Days" to 1440L)

private fun offsetLabel(minutes: Long): String = when {
    minutes % 1440 == 0L -> "${minutes / 1440} d"
    minutes % 60 == 0L -> "${minutes / 60} hr"
    else -> "$minutes min"
}

@Composable
private fun ReminderOffsetPicker(offset: Long, startAt: Long?, now: Long, dismiss: () -> Unit, apply: (Long) -> Unit) {
    var unit by remember { mutableStateOf(offsetUnits.entries.last { offset % it.value == 0L }.key) }
    var amount by remember { mutableStateOf((offset / offsetUnits.getValue(unit)).toString()) }
    val minutes = amount.toLongOrNull()?.takeIf { it > 0 }?.times(offsetUnits.getValue(unit))
    val valid = minutes != null && startAt != null && startAt - minutes * 60_000 > now
    val latestOffset = startAt?.let { (it - now - 1) / 60_000 } ?: 0L
    val presets = listOf(15L, 60L, 1440L).filter { it <= latestOffset }.ifEmpty {
        listOf(10L, 5L, 1L).filter { it <= latestOffset }
    }
    fun choose(preset: Long) {
        unit = offsetUnits.entries.last { preset % it.value == 0L }.key
        amount = (preset / offsetUnits.getValue(unit)).toString()
    }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Before start", fontFamily = PrimaryFontFamily) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (presets.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { preset ->
                            FActionButton(offsetLabel(preset), Modifier.weight(1f), primary = minutes == preset) {
                                choose(preset)
                            }
                        }
                    }
                }
                LibraryTabs(offsetUnits.keys.toList(), unit) { unit = it }
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(),
                    label = { Text(unit) }, singleLine = true, shape = RoundedCornerShape(HomeControlRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                if (minutes != null) ReminderOffsetFeedback(startAt, minutes, now, ::choose)
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            HapticTextButton(enabled = valid, onClick = {
                if (minutes != null && startAt != null && startAt - minutes * 60_000 > System.currentTimeMillis()) {
                    apply(minutes)
                }
            }) { Text("Done") }
        }
    )
}

@Composable
private fun ReminderOffsetFeedback(startAt: Long?, minutes: Long, now: Long, suggest: (Long) -> Unit) {
    if (startAt == null) return
    val use24 = LocalUse24HourTime.current
    val alertAt = startAt - minutes * 60_000
    val alertTime = taskDetailTimestamp(alertAt, use24)
    if (alertAt > now) {
        BodyCaption("Reminder at $alertTime")
    } else {
        val remaining = (startAt - now).coerceAtLeast(0)
        val latestOffset = (startAt - now - 1) / 60_000
        if (latestOffset > 0) {
            val startsIn = (remaining + 59_999) / 60_000
            BodyCaption("Starts in $startsIn min. Choose an early reminder up to ${offsetLabel(latestOffset)} before start.")
            val suggestion = listOf(15L, 10L, 5L, 1L).first { it <= latestOffset }
            val suggestedAt = taskDetailTimestamp(startAt - suggestion * 60_000, use24)
            HapticTextButton(onClick = { suggest(suggestion) }) {
                Text("Use ${offsetLabel(suggestion)} before · $suggestedAt", color = Accent)
            }
        } else if (remaining > 0) {
            BodyCaption("There’s less than a minute before the start, so an early reminder can’t be set.")
        } else {
            BodyCaption("The scheduled start has passed. Choose a one-time reminder to be notified later.")
        }
    }
}
