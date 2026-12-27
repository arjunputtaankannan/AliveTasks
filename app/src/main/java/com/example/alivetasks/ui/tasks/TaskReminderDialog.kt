package com.example.alivetasks.ui.tasks
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.reminder.TaskReminderReceiver
import java.time.*

private val modes = linkedMapOf(
    ReminderManager.MODE_NOTIFICATION to "Notification",
    ReminderManager.MODE_ALARM to "Alarm",
    ReminderManager.MODE_CALL to "Call"
)

internal fun reminderName(mode: String) = modes[mode] ?: "Notification"

@Composable
internal fun TaskReminderDialog(
    task: Task, saved: Long?, initialMode: String, dismiss: () -> Unit, notificationOnly: Boolean = false,
    apply: (Long, String) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val start = task.dueStartDate?.let { LocalDate.parse(it).atTime(parseThreadTime(task.startTime) ?: LocalTime.of(9, 0)) }
    val now = LocalDateTime.now()
    var selected by remember {
        mutableStateOf(saved?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime() }
            ?: start?.takeIf { it > now } ?: now.plusMinutes(10).withSecond(0).withNano(0))
    }
    var mode by remember { mutableStateOf(initialMode) }
    var timePicker by remember { mutableStateOf(false) }
    val use24 = LocalUse24HourTime.current
    val datePicker = LocalThemedDatePicker.current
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
    if (timePicker) {
        ScheduleTimePicker("Reminder", selected.toLocalTime(), use24, { timePicker = false }) {
            selected = selected.toLocalDate().atTime(it)
            timePicker = false
        }
        return
    }
    val target = selected.atZone(zone).toInstant().toEpochMilli()
    var expired by remember(target) { mutableStateOf(target <= System.currentTimeMillis()) }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Reminder", color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!notificationOnly) LibraryTabs(modes.values.toList(), reminderName(mode)) { name ->
                    mode = modes.entries.first { it.value == name }.key
                }
                if (mode == ReminderManager.MODE_CALL) BodyCaption("A simulated incoming call plays your task reminder. Allow full-screen alerts for it to appear while the phone is locked.")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    HapticTextButton(onClick = { datePicker(selected.toLocalDate()) { selected = it.atTime(selected.toLocalTime()) } }) {
                        Text(shortDate(selected.toLocalDate().toString()), color = Accent)
                    }
                    HapticTextButton(onClick = { timePicker = true }) {
                        Text(selected.toLocalTime().formatThreadTime(use24), color = Accent)
                    }
                }
                if (start != null && task.startTime != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        HapticTextButton(onClick = { selected = start }) { Text("At start", color = Ink) }
                        HapticTextButton(onClick = { selected = start.minusMinutes(10) }) { Text("10 min before", color = Ink) }
                    }
                }
                if (expired) Text("Choose a future date and time.", color = RailRed, fontSize = 13.sp)
                if (issue != null) HapticTextButton(onClick = {
                    val uri = Uri.parse("package:" + context.packageName)
                    val action = Intent(issue.second)
                    if (Build.VERSION.SDK_INT >= 26 && issue.second in listOf(Settings.ACTION_APP_NOTIFICATION_SETTINGS, Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)) {
                        action.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        action.putExtra(Settings.EXTRA_CHANNEL_ID, channel)
                    } else action.data = uri
                    settings.launch(if (action.resolveActivity(context.packageManager) != null) action
                        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                }) { Text(issue.first + " ↗", color = Accent) }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel", color = Muted) } },
        confirmButton = {
            HapticTextButton(enabled = !expired, onClick = {
                if (target <= System.currentTimeMillis()) expired = true else apply(target, mode)
            }) { Text("Set reminder", color = if (expired) Muted else Accent) }
        }
    )
}
