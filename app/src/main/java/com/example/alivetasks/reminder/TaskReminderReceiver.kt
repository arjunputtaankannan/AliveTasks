package com.example.alivetasks.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.compose.ui.graphics.toArgb
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.repository.AppRepository
import com.example.alivetasks.ui.theme.ActionNavy
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TaskReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: AppRepository

    companion object {
        const val TAG = "TaskReminderReceiver"
        const val CHANNEL_NOTIFICATIONS = "alive_tasks_notifications_v4"
        const val CHANNEL_ALARMS = "alive_tasks_alarms_v4"
        const val CHANNEL_CALLS = "alive_tasks_calls_v4"

        private const val ACTION_DISMISS = "com.example.alivetasks.ACTION_DISMISS"
        const val ACTION_MARK_DONE = "com.example.alivetasks.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.example.alivetasks.ACTION_SNOOZE"
        const val ACTION_SCHEDULE_REMINDER = "com.example.alivetasks.ACTION_SCHEDULE_REMINDER"

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                // Purge legacy poisoned channels that locked into TYPE_RINGTONE
                try { nm.deleteNotificationChannel("alive_tasks_reminders_channel") } catch (e: Exception) {}
                try { nm.deleteNotificationChannel("alive_tasks_reminders_channel_v2") } catch (e: Exception) {}

                // 1. Gentle Notification Channel (Default notification chime/beep)
                val notifUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val notifAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
                val notifChannel = NotificationChannel(
                    CHANNEL_NOTIFICATIONS,
                    "Task Notifications",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Gentle push notifications for tasks and notes"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 200, 250)
                    setSound(notifUri, notifAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }

                // 2. Alarm Channel (Alarm clock sound)
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val alarmAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                val alarmChannel = NotificationChannel(
                    CHANNEL_ALARMS,
                    "Task Alarms",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen alarm alerts for critical tasks"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
                    setSound(alarmUri, alarmAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }

                // 3. Incoming Call Channel (Phone caller ringtone)
                val callUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                val callAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .build()
                val callChannel = NotificationChannel(
                    CHANNEL_CALLS,
                    "Incoming Mock Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Realistic incoming phone call alerts for urgent tasks"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 1000, 800, 1000)
                    setSound(callUri, callAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }

                nm.createNotificationChannel(notifChannel)
                nm.createNotificationChannel(alarmChannel)
                nm.createNotificationChannel(callChannel)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getIntExtra(ReminderManager.EXTRA_RULE_SLOT, -1)
        if (intent.action != ReminderManager.ACTION_ALARM_TRIGGER || slot < 0) {
            handleReminder(context, intent)
            return
        }
        val id = intent.getStringExtra(ReminderManager.EXTRA_ID) ?: return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (ReminderManager.advanceRule(context, id, intent.getStringExtra(ReminderManager.EXTRA_TYPE) ?: "TASK",
                    slot, intent.getStringExtra(ReminderManager.EXTRA_RULE_TOKEN),
                    intent.getLongExtra(ReminderManager.EXTRA_RULE_TRIGGER, 0),
                    intent.getBooleanExtra(ReminderManager.EXTRA_RULE_SNOOZED, false))) handleReminder(context, intent)
            } finally {
                result.finish()
            }
        }
    }

    private fun handleReminder(context: Context, intent: Intent) {
        val entityId = intent.getStringExtra(ReminderManager.EXTRA_ID) ?: return
        val slot = intent.getIntExtra(ReminderManager.EXTRA_RULE_SLOT, -1)
        val ruleToken = intent.getStringExtra(ReminderManager.EXTRA_RULE_TOKEN)
        val alertId = ReminderManager.alertId(entityId, slot)
        val title = intent.getStringExtra(ReminderManager.EXTRA_TITLE) ?: "Task Reminder"
        val description = intent.getStringExtra(ReminderManager.EXTRA_DESCRIPTION)
        val type = intent.getStringExtra(ReminderManager.EXTRA_TYPE) ?: "TASK"
        val priority = intent.getStringExtra(ReminderManager.EXTRA_PRIORITY) ?: "Medium"
        val projectName = intent.getStringExtra(ReminderManager.EXTRA_PROJECT)
        val isMockCall = intent.getBooleanExtra(ReminderManager.EXTRA_IS_MOCK_CALL, false)
        val reminderMode = intent.getStringExtra(ReminderManager.EXTRA_REMINDER_MODE)
            ?: if (isMockCall) ReminderManager.MODE_CALL else ReminderManager.MODE_NOTIFICATION

        Log.d(TAG, "onReceive triggered for '$title' ($type) mode=$reminderMode, action=${intent.action}")
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            ACTION_SCHEDULE_REMINDER -> {
                val delaySeconds = intent.getLongExtra("extra_delay_seconds", 5L)
                val triggerTime = intent.getLongExtra("extra_trigger_time", System.currentTimeMillis() + delaySeconds * 1000L)
                ReminderManager.scheduleReminder(
                    context = context,
                    taskId = entityId,
                    taskTitle = title,
                    priority = priority,
                    projectName = projectName,
                    description = description,
                    type = type,
                    reminderMode = reminderMode,
                    triggerTimeMillis = triggerTime
                )
                Log.d(TAG, "Scheduled reminder for $entityId at $triggerTime ($reminderMode)")
                return
            }
            ACTION_DISMISS, ACTION_MARK_DONE -> {
                notificationManager.cancel(alertId)
                if (type == "TASK" && (intent.action == ACTION_MARK_DONE || slot < 0)) {
                    val result = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            if (intent.action == ACTION_MARK_DONE) repository.updateTaskStatus(entityId, "Done")
                            else repository.clearTaskReminder(entityId)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to complete reminder task", e)
                        } finally {
                            result.finish()
                        }
                    }
                }
                return
            }
            ACTION_SNOOZE -> {
                notificationManager.cancel(alertId)
                val snoozeTime = System.currentTimeMillis() + 10 * 60 * 1000L
                ReminderManager.scheduleReminder(
                    context = context,
                    taskId = entityId,
                    taskTitle = title,
                    priority = priority,
                    projectName = projectName,
                    description = description,
                    type = type,
                    reminderMode = reminderMode,
                    triggerTimeMillis = snoozeTime, ruleSlot = slot, ruleToken = ruleToken, snoozed = slot >= 0
                )
                Log.d(TAG, "Snoozed $entityId for 10 minutes ($reminderMode)")
                return
            }
        }

        // 1. Acquire WakeLock to turn on screen
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val wakeLockDuration = if (reminderMode == ReminderManager.MODE_NOTIFICATION) 5_000L else 15_000L
            val wakeLock = powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "AliveTasks:ReminderWakeLock"
            )
            wakeLock?.acquire(wakeLockDuration)
        } catch (e: Exception) {
            Log.w(TAG, "WakeLock acquire failed: ${e.message}")
        }

        // 2. Ensure Dedicated Channels and Select Target Channel
        ensureChannels(context)

        val targetChannelId = when (reminderMode) {
            ReminderManager.MODE_ALARM -> CHANNEL_ALARMS
            ReminderManager.MODE_CALL -> CHANNEL_CALLS
            else -> CHANNEL_NOTIFICATIONS
        }

        val ringtoneUri = when (reminderMode) {
            ReminderManager.MODE_ALARM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ReminderManager.MODE_CALL -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        val vibratePattern = when (reminderMode) {
            ReminderManager.MODE_ALARM -> longArrayOf(0, 600, 400, 600, 400, 600)
            ReminderManager.MODE_CALL -> longArrayOf(0, 1000, 800, 1000)
            else -> longArrayOf(0, 250, 200, 250)
        }

        // 3. Prepare Pending Intents
        val callIntent = Intent(context, MockCallActivity::class.java).apply {
            putExtra(ReminderManager.EXTRA_ID, entityId)
            putExtra(ReminderManager.EXTRA_TITLE, title)
            putExtra(ReminderManager.EXTRA_DESCRIPTION, description)
            putExtra(ReminderManager.EXTRA_TYPE, type)
            putExtra(ReminderManager.EXTRA_PRIORITY, priority)
            putExtra(ReminderManager.EXTRA_PROJECT, projectName)
            putExtra(ReminderManager.EXTRA_IS_MOCK_CALL, isMockCall)
            putExtra(ReminderManager.EXTRA_REMINDER_MODE, reminderMode)
            putExtra(ReminderManager.EXTRA_RULE_SLOT, slot)
            putExtra(ReminderManager.EXTRA_RULE_TOKEN, ruleToken)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alertId,
            callIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
        )

        // Open App Intent for Standard Notification
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (type == "PROJECT") {
                val shortcuts = com.example.alivetasks.widget.HomeScreenShortcuts
                action = shortcuts.ACTION_OPEN_ITEM
                putExtra(shortcuts.EXTRA_ITEM_TYPE, "PROJECT")
                putExtra(shortcuts.EXTRA_ITEM_ID, entityId)
            }
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            alertId + 5,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Snooze 10m
        val snoozeIntent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(ReminderManager.EXTRA_ID, entityId)
            putExtra(ReminderManager.EXTRA_TITLE, title)
            putExtra(ReminderManager.EXTRA_DESCRIPTION, description)
            putExtra(ReminderManager.EXTRA_TYPE, type)
            putExtra(ReminderManager.EXTRA_PRIORITY, priority)
            putExtra(ReminderManager.EXTRA_PROJECT, projectName)
            putExtra(ReminderManager.EXTRA_IS_MOCK_CALL, isMockCall)
            putExtra(ReminderManager.EXTRA_REMINDER_MODE, reminderMode)
            putExtra(ReminderManager.EXTRA_RULE_SLOT, slot)
            putExtra(ReminderManager.EXTRA_RULE_TOKEN, ruleToken)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            alertId + 1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Mark Done
        val doneIntent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(ReminderManager.EXTRA_ID, entityId)
            putExtra(ReminderManager.EXTRA_TYPE, type)
            putExtra(ReminderManager.EXTRA_RULE_SLOT, slot)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            alertId + 2,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPendingIntent = PendingIntent.getBroadcast(
            context, alertId, Intent(doneIntent).setAction(ACTION_DISMISS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 4. Build Notification based on reminderMode
        val alertLabel = when (reminderMode) {
            ReminderManager.MODE_ALARM -> "Alarm"
            ReminderManager.MODE_CALL -> "Incoming reminder call"
            else -> when (type) {
                "NOTE" -> "Note reminder"
                "PROJECT" -> "Project reminder"
                else -> "Task reminder"
            }
        }

        val details = description?.trim()?.takeIf(String::isNotEmpty)
        val contextLine = listOfNotNull(
            projectName?.trim()?.takeIf(String::isNotEmpty),
            priority.takeIf { type == "TASK" || type == "PROJECT" && it.isNotBlank() && it != "Project" }
                ?.let { "Priority: ${TaskPriority.from(it).label}" }
        ).joinToString(" · ")
        val fallback = when (reminderMode) {
            ReminderManager.MODE_ALARM -> "Tap to open alarm controls"
            ReminderManager.MODE_CALL -> "Tap to answer call"
            else -> "Due now"
        }
        val notifText = contextLine.ifBlank { details ?: fallback }
        val expandedText = if (contextLine.isNotBlank() && details != null) "$contextLine\n\n$details" else notifText

        val builder = NotificationCompat.Builder(context, targetChannelId)
            .setSmallIcon(R.drawable.ic_reminder_status)
            .setColor(ActionNavy.toArgb())
            .setSubText(alertLabel)
            .setContentTitle(title)
            .setContentText(notifText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setSound(ringtoneUri)
            .setVibrate(vibratePattern)
            .setAutoCancel(true)
            .setDeleteIntent(dismissPendingIntent)

        when (reminderMode) {
            ReminderManager.MODE_NOTIFICATION -> {
                builder.setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setContentIntent(openAppPendingIntent)
                    .addAction(R.drawable.ic_launcher_foreground, "Snooze 10m", snoozePendingIntent)
                if (type != "PROJECT") builder.addAction(R.drawable.ic_launcher_foreground, "Mark Done", donePendingIntent)
            }
            ReminderManager.MODE_ALARM -> {
                builder.setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setContentIntent(fullScreenPendingIntent)
                    .setFullScreenIntent(fullScreenPendingIntent, true)
                    .addAction(R.drawable.ic_launcher_foreground, "Dismiss", dismissPendingIntent)
                    .addAction(R.drawable.ic_launcher_foreground, "Snooze 10m", snoozePendingIntent)
                if (type != "PROJECT") builder.addAction(R.drawable.ic_launcher_foreground, "Mark Done", donePendingIntent)
            }
            ReminderManager.MODE_CALL -> {
                builder.setCategory(NotificationCompat.CATEGORY_CALL)
                    .setOngoing(true)
                    .setContentIntent(fullScreenPendingIntent)
                    .setFullScreenIntent(fullScreenPendingIntent, true)
                    .addAction(R.drawable.ic_launcher_foreground, "Answer 📞", fullScreenPendingIntent)
                    .addAction(R.drawable.ic_launcher_foreground, "Snooze 10m", snoozePendingIntent)
                if (type != "PROJECT") builder.addAction(R.drawable.ic_launcher_foreground, "Mark Done", donePendingIntent)
            }
        }

        if (!notificationManager.areNotificationsEnabled()) {
            Log.e(TAG, "Notifications are disabled for AliveTasks; reminder '$title' cannot be shown")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = notificationManager.getNotificationChannel(targetChannelId)
            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
                Log.e(TAG, "Notification channel '$targetChannelId' is disabled; reminder '$title' cannot alert")
                return
            }
        }

        if (Build.VERSION.SDK_INT >= 34 &&
            (reminderMode == ReminderManager.MODE_ALARM || reminderMode == ReminderManager.MODE_CALL) &&
            !notificationManager.canUseFullScreenIntent()
        ) {
            Log.w(TAG, "Full-screen access is disabled; '$title' will be delivered as a notification instead of opening its full-screen alert")
        }

        try {
            notificationManager.notify(alertId, builder.build())
            Log.i(TAG, "Posted $reminderMode reminder notification for '$title' ($type)")
        } catch (error: SecurityException) {
            Log.e(TAG, "Notification permission denied while posting reminder '$title'", error)
        }

        // Android restricts starting activities directly from a background receiver.
        // The full-screen PendingIntent above is the supported path for call/alarm alerts.
    }
}
