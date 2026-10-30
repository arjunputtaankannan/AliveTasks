package com.example.alivetasks.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

object ReminderManager {

    private const val TAG = "ReminderManager"
    const val ACTION_ALARM_TRIGGER = "com.example.alivetasks.ACTION_ALARM_TRIGGER"
    const val EXTRA_ID = "extra_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_DESCRIPTION = "extra_description"
    const val EXTRA_TYPE = "extra_type" // "TASK" or "NOTE"
    const val EXTRA_PRIORITY = "extra_priority"
    const val EXTRA_PROJECT = "extra_project"
    const val EXTRA_IS_MOCK_CALL = "extra_is_mock_call"
    const val EXTRA_REMINDER_MODE = "extra_reminder_mode" // "NOTIFICATION", "ALARM", "CALL"

    const val MODE_NOTIFICATION = "NOTIFICATION"
    const val MODE_ALARM = "ALARM"
    const val MODE_CALL = "CALL"

    // Backward-compatibility aliases
    const val EXTRA_TASK_ID = EXTRA_ID
    const val EXTRA_TASK_TITLE = EXTRA_TITLE
    const val EXTRA_TASK_PRIORITY = EXTRA_PRIORITY
    const val EXTRA_TASK_PROJECT = EXTRA_PROJECT

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleReminder(
        context: Context,
        taskId: String,
        taskTitle: String,
        priority: String = "Medium",
        projectName: String? = null,
        description: String? = null,
        type: String = "TASK",
        reminderMode: String = MODE_NOTIFICATION,
        isMockCall: Boolean = (reminderMode == MODE_CALL),
        triggerTimeMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ID, taskId)
            putExtra(EXTRA_TITLE, taskTitle)
            putExtra(EXTRA_DESCRIPTION, description)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_PRIORITY, priority)
            putExtra(EXTRA_PROJECT, projectName)
            putExtra(EXTRA_IS_MOCK_CALL, isMockCall)
            putExtra(EXTRA_REMINDER_MODE, reminderMode)
        }

        val requestCode = taskId.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deltaSeconds = (triggerTimeMillis - System.currentTimeMillis()) / 1000
        Log.d(TAG, "Scheduling reminder [$reminderMode] for '$taskTitle' ($type) in ${deltaSeconds}s (at $triggerTimeMillis)")

        try {
            // setAlarmClock is guaranteed on Android 14 Vivo/Samsung/Pixel to wake up from Doze and screen off
            val targetActivity = if (reminderMode == MODE_NOTIFICATION) com.example.alivetasks.MainActivity::class.java else MockCallActivity::class.java
            val showIntent = Intent(context, targetActivity).apply {
                putExtra(EXTRA_ID, taskId)
                putExtra(EXTRA_TITLE, taskTitle)
                putExtra(EXTRA_DESCRIPTION, description)
                putExtra(EXTRA_TYPE, type)
                putExtra(EXTRA_PRIORITY, priority)
                putExtra(EXTRA_PROJECT, projectName)
                putExtra(EXTRA_IS_MOCK_CALL, isMockCall)
                putExtra(EXTRA_REMINDER_MODE, reminderMode)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val showPendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerTimeMillis, showPendingIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            Log.d(TAG, "Successfully scheduled with AlarmClockInfo: '$taskTitle' ($reminderMode)")
        } catch (e: Exception) {
            Log.w(TAG, "setAlarmClock failed (${e.message}), trying setExactAndAllowWhileIdle")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                }
            } catch (e2: Exception) {
                Log.e(TAG, "setExact failed (${e2.message}), fallback to set()")
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
            }
        }
    }

    fun launchMockCallImmediately(
        context: Context,
        id: String,
        title: String,
        description: String? = null,
        type: String = "TASK",
        priority: String = "Medium",
        projectName: String? = null
    ) {
        val intent = Intent(context, MockCallActivity::class.java).apply {
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_DESCRIPTION, description)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_PRIORITY, priority)
            putExtra(EXTRA_PROJECT, projectName)
            putExtra(EXTRA_IS_MOCK_CALL, true)
            putExtra(EXTRA_REMINDER_MODE, MODE_CALL)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }

    fun launchAlarmImmediately(
        context: Context,
        id: String,
        title: String,
        description: String? = null,
        type: String = "TASK",
        priority: String = "Medium",
        projectName: String? = null
    ) {
        val intent = Intent(context, MockCallActivity::class.java).apply {
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_DESCRIPTION, description)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_PRIORITY, priority)
            putExtra(EXTRA_PROJECT, projectName)
            putExtra(EXTRA_IS_MOCK_CALL, false)
            putExtra(EXTRA_REMINDER_MODE, MODE_ALARM)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }

    fun showNotificationImmediately(
        context: Context,
        id: String,
        title: String,
        description: String? = null,
        type: String = "TASK",
        priority: String = "Medium",
        projectName: String? = null
    ) {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_DESCRIPTION, description)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_PRIORITY, priority)
            putExtra(EXTRA_PROJECT, projectName)
            putExtra(EXTRA_IS_MOCK_CALL, false)
            putExtra(EXTRA_REMINDER_MODE, MODE_NOTIFICATION)
        }
        context.sendBroadcast(intent)
    }

    fun cancelReminder(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
        }
        val requestCode = taskId.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled reminder for task $taskId")
        }
    }
}
