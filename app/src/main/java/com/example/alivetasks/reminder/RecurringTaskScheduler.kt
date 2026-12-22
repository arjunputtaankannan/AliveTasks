package com.example.alivetasks.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.repository.AppRepository
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

object RecurringTaskScheduler {
    const val ACTION_RUN = "com.example.alivetasks.RUN_RECURRING_TASKS"
    private const val REQUEST_CODE = 8042

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RepositoryEntryPoint {
        fun repository(): AppRepository
    }

    fun reconcileAndSchedule(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runOccurrenceGeneration(appContext)
            } catch (error: Exception) {
                Log.e("RecurringTaskScheduler", "Could not generate recurring occurrences", error)
            } finally {
                scheduleNext(appContext)
            }
        }
    }

    internal suspend fun runOccurrenceGeneration(context: Context) {
        EntryPointAccessors.fromApplication(context.applicationContext, RepositoryEntryPoint::class.java)
            .repository().generateDueRecurringOccurrences()
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleNext(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, RecurringTaskReceiver::class.java).setAction(ACTION_RUN)
        val pendingIntent = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(2, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val trigger = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent)
            }
        } catch (error: Exception) {
            Log.e("RecurringTaskScheduler", "Could not schedule 2 AM recurrence alarm", error)
        }
    }
}

class RecurringTaskReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != RecurringTaskScheduler.ACTION_RUN) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                RecurringTaskScheduler.runOccurrenceGeneration(context)
            } catch (error: Exception) {
                Log.e("RecurringTaskScheduler", "Could not generate recurring occurrences", error)
            } finally {
                RecurringTaskScheduler.scheduleNext(context.applicationContext)
                pendingResult.finish()
            }
        }
    }
}
