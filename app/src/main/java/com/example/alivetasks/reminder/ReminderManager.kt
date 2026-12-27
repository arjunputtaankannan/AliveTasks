package com.example.alivetasks.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.Instant
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.alivetasks.MainActivity
import com.example.alivetasks.data.AppDatabase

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

    // Timed reminders follow the task start. For all-day tasks keep the chosen local clock time.
    fun shiftReminder(at: Long?, oldDate: String?, oldTime: String?, date: String?, time: String?): Long? {
        if (at == null || oldDate == null) return at
        if (date == null) return null
        if (date == oldDate && time == oldTime) return at
        val zone = ZoneId.systemDefault()
        val alert = Instant.ofEpochMilli(at).atZone(zone)
        val oldDay = LocalDate.parse(oldDate)
        val newDay = LocalDate.parse(date)
        if (oldTime == null || time == null) {
            return alert.plusDays(newDay.toEpochDay() - oldDay.toEpochDay()).toInstant().toEpochMilli()
        }
        val before = oldDay.atTime(LocalTime.parse(oldTime)).atZone(zone)
        val after = newDay.atTime(LocalTime.parse(time)).atZone(zone)
        return at + (after.toInstant().toEpochMilli() - before.toInstant().toEpochMilli())
    }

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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Exact alarm access is unavailable; scheduling an idle-allowed inexact reminder for '$taskTitle'")
            scheduleIdleAllowedFallback(alarmManager, triggerTimeMillis, pendingIntent)
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                // Alarm-clock scheduling wakes the device reliably for both alarm and call alerts.
                val showIntent = Intent(
                    context,
                    if (reminderMode == MODE_NOTIFICATION) MainActivity::class.java
                    else MockCallActivity::class.java
                ).apply {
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
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerTimeMillis, showPendingIntent),
                    pendingIntent
                )
                Log.d(TAG, "Scheduled wake-up $reminderMode alarm for '$taskTitle'")
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Exact reminder scheduling failed for '$taskTitle' (${e.message}), trying idle-allowed fallback")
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
                Log.e(TAG, "Exact scheduling failed (${e2.message}), fallback to idle-allowed inexact alarm")
                scheduleIdleAllowedFallback(alarmManager, triggerTimeMillis, pendingIntent)
            }
        }
    }

    private fun scheduleIdleAllowedFallback(
        alarmManager: AlarmManager,
        triggerTimeMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Unlike set(), this can still be delivered while the device is idle.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Idle-allowed fallback failed (${e.message}); using the platform inexact alarm")
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
        }
    }

    /** Rebuild OS alarms from Room after Android clears them or the process is restarted. */
    fun rescheduleSavedReminders(context: Context) {
        val database = AppDatabase.getDatabase(context.applicationContext)
        val now = System.currentTimeMillis()
        var scheduledCount = 0

        database.taskDao().getAllTasksWithRelatedNamesDirect().forEach { item ->
            val task = item.task
            val reminderTime = task.reminderTimeMillis
            if (reminderTime != null && reminderTime > now && task.status != "Done") {
                scheduleReminder(
                    context = context,
                    taskId = task.id,
                    taskTitle = task.taskName,
                    priority = task.priority,
                    projectName = item.projectName,
                    description = task.taskDescription,
                    type = "TASK",
                    reminderMode = task.reminderMode,
                    triggerTimeMillis = reminderTime
                )
                scheduledCount++
            }
        }

        database.noteDao().getAllNotesWithRelatedNamesDirect().forEach { item ->
            val note = item.note
            val reminderTime = note.reminderTimeMillis
            if (reminderTime != null && reminderTime > now) {
                scheduleReminder(
                    context = context,
                    taskId = note.id,
                    taskTitle = note.title,
                    priority = "Note",
                    projectName = item.projectName,
                    description = note.content,
                    type = "NOTE",
                    reminderMode = note.reminderMode,
                    triggerTimeMillis = reminderTime
                )
                scheduledCount++
            }
        }

        database.projectDao().getUpcomingProjectReminders(now).forEach {
            syncProjectReminder(context, it)
            scheduledCount++
        }
        Log.i(TAG, "Restored $scheduledCount upcoming reminders")
    }

    fun syncProjectReminder(context: Context, project: com.example.alivetasks.data.model.Project) {
        val time = project.reminderTimeMillis
        if (time == null || time <= System.currentTimeMillis() || project.archivedAt != null || project.deletedAt != null) {
            cancelReminder(context, project.id)
        } else {
            scheduleReminder(context = context, taskId = project.id, taskTitle = project.name,
                priority = "Project", projectName = null, description = project.description,
                type = "PROJECT", reminderMode = project.reminderMode, triggerTimeMillis = time)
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
