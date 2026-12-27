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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.reminder.TaskReminderReceiver
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.*

private val modes = linkedMapOf(
    ReminderManager.MODE_NOTIFICATION to "Notification",
    ReminderManager.MODE_ALARM to "Alarm",
    ReminderManager.MODE_CALL to "Call"
)

internal fun reminderName(mode: String) = modes[mode] ?: "Notification"

@Composable
internal fun TaskReminderDialog(
    task: Task, saved: Long?, initialMode: String, dismiss: () -> Unit,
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
        containerColor = Paper,
        title = { Text(if (saved == null) "Set reminder" else "Edit reminder", color = Ink, fontFamily = ManropeFamily) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modes.forEach { (value, label) ->
                        val active = mode == value
                        val color = if (active) ActionLabel else Ink
                        val select = rememberAppHapticAction { mode = value }
                        Surface(
                            Modifier.weight(1f).clip(RoundedCornerShape(HomeControlRadius))
                                .selectable(active, role = Role.RadioButton, onClick = select),
                            color = if (active) ActionFill else Tile,
                            shape = RoundedCornerShape(HomeControlRadius)
                        ) {
                            Column(Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(reminderModeIcon(value), null, tint = color, modifier = Modifier.size(20.dp))
                                Text(label, color = color, fontFamily = ManropeFamily, fontSize = 11.sp)
                            }
                        }
                    }
                }
                BodyCaption(when (mode) {
                    ReminderManager.MODE_ALARM -> "Sounds an alarm with options to dismiss or snooze."
                    ReminderManager.MODE_CALL -> "Reads the reminder aloud when you answer."
                    else -> "Shows a notification you can open or snooze."
                })
                DetailCard {
                    DetailProperty("Date", shortDate(selected.toLocalDate().toString()),
                        leadingIcon = ModernIcons.RoundedCalendar) {
                        datePicker(selected.toLocalDate()) { selected = it.atTime(selected.toLocalTime()) }
                    }
                    TasksDivider()
                    DetailProperty("Time", selected.toLocalTime().formatThreadTime(use24), leadingIcon = ModernIcons.Clock) {
                        timePicker = true
                    }
                }
                if (start != null && task.startTime != null && start > now) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FActionButton("At start", Modifier.weight(1f), primary = false) { selected = start }
                        if (start.minusMinutes(10) > now) {
                            FActionButton("10 min before", Modifier.weight(1f), primary = false) { selected = start.minusMinutes(10) }
                        }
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
                }) {
                    Icon(ModernIcons.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(issue.first, color = Accent)
                }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel", color = Muted) } },
        confirmButton = {
            HapticTextButton(enabled = !expired, onClick = {
                if (target <= System.currentTimeMillis()) expired = true else apply(target, mode)
            }) { Text(if (saved == null) "Set reminder" else "Save", color = if (expired) Muted else Accent) }
        }
    )
}
