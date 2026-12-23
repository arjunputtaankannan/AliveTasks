package com.example.alivetasks.focus

import com.example.alivetasks.MainActivity
import com.example.alivetasks.R

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.example.alivetasks.di.RepositoryEntryPoint
import com.example.alivetasks.ui.home.ThreadTimer
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class FocusSurfaces private constructor(private val context: Context) {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private var serviceRequested = false
    private val notificationHandler = Handler(Looper.getMainLooper())
    private val deadlineUpdate = Runnable { updateNotification() }
    private val prefs = context.getSharedPreferences("day_thread", Context.MODE_PRIVATE)
    val timer = ThreadTimer(prefs, onChanged = ::updateNotification)

    fun setVisible(visible: Boolean, inPip: Boolean) {
        updateNotification()
    }

    fun setTaskDetails(id: String, title: String, estimate: Int?) {
        val estimateMinutes = estimate?.takeIf { it > 0 } ?: 0
        if (prefs.getString("focus.title/$id", null) == title &&
                prefs.getInt("focus.estimate/$id", 0) == estimateMinutes) return
        prefs.edit().putString("focus.title/$id", title).putInt("focus.estimate/$id", estimateMinutes).apply()
        updateNotification()
    }

    private fun updateNotification() {
        notificationHandler.removeCallbacks(deadlineUpdate)
        if (timer.taskId == null || timer.sessionToken == null) {
            serviceRequested = false
            context.stopService(Intent(context, FocusTimerService::class.java))
            notifications.cancel(NotificationId)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        if (!notifications.areNotificationsEnabled()) return

        val untilDeadline = timer.deadline - System.currentTimeMillis()
        if (untilDeadline > 0L) notificationHandler.postDelayed(deadlineUpdate, untilDeadline)

        if (!serviceRequested) {
            serviceRequested = true
            try {
                val service = Intent(context, FocusTimerService::class.java)
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service)
                else context.startService(service)
            } catch (error: RuntimeException) {
                serviceRequested = false
                Log.e("FocusSurfaces", "Could not start focus timer service", error)
            }
        }
        currentNotification()?.let { notifications.notify(NotificationId, it) }
    }

    internal fun currentNotification(): Notification? {
        val id = timer.taskId ?: return null
        val token = timer.sessionToken ?: return null

        val now = System.currentTimeMillis()
        val running = timer.deadline > 0L
        val countdown = running && timer.deadline > now
        val timerBase = if (countdown) timer.deadline else now - timer.elapsed(now)
        val title = prefs.getString("focus.title/$id", null) ?: "Focus timer"
        val estimate = prefs.getInt("focus.estimate/$id", 0)
        val totalFocusedMinutes = timer.recordedMillis(id) / 60_000L
        val info = buildList {
            add("Session ${timer.duration / 60_000L}m")
            add("Estimate ${estimate}m")
            add("Total focus ${totalFocusedMinutes}m")
        }.joinToString(" · ")
        val open = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).setAction(OpenFocus).putExtra(TaskId, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun control(action: String): PendingIntent {
            val intent = Intent(context, FocusNotificationReceiver::class.java)
                .setAction(action)
                .putExtra(SessionToken, token)
            return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val pauseLabel = if (running) "Pause" else "Resume"
        val pauseIcon = if (running) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val pause = control(if (running) Pause else Resume)
        val stop = control(Stop)
        val done = control(Done)

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(NotificationChannel(Channel, "Focus timer", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { setSound(null, null); enableVibration(false); setShowBadge(false) })
            Notification.Builder(context, Channel)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context).setPriority(Notification.PRIORITY_DEFAULT)
        }
        builder.setSmallIcon(R.drawable.ic_focus_notification)
            .setContentTitle(title)
            .setContentText(info)
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(running)
            .setUsesChronometer(running)
            .setChronometerCountDown(countdown)
            .setWhen(timerBase)
            .addAction(action(pauseIcon, pauseLabel, pause))
            .addAction(action(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stop))
            .addAction(action(R.drawable.ic_checkmark_for_widget, "Mark done", done))
        if (Build.VERSION.SDK_INT >= 36 && running && notifications.canPostPromotedNotifications()) {
            // The framework builder method is absent from the compile SDK's public stubs.
            builder.addExtras(Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
        }
        return builder.build()
    }

    private fun action(icon: Int, label: String, pendingIntent: PendingIntent): Notification.Action =
        Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(context, icon), label, pendingIntent).build()

    companion object {
        private const val Channel = "focus_timer"
        internal const val NotificationId = 4107
        const val OpenFocus = "com.example.alivetasks.focus.OPEN"
        const val TaskId = "focus_task_id"
        const val SessionToken = "focus_session_token"
        const val Pause = "com.example.alivetasks.focus.PAUSE"
        const val Resume = "com.example.alivetasks.focus.RESUME"
        const val Stop = "com.example.alivetasks.focus.STOP"
        const val Done = "com.example.alivetasks.focus.DONE"

        private var instance: FocusSurfaces? = null
        fun get(context: Context): FocusSurfaces =
            instance ?: FocusSurfaces(context.applicationContext).also { instance = it }
    }
}

class FocusTimerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = FocusSurfaces.get(this).currentNotification()
        if (notification == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        startForeground(FocusSurfaces.NotificationId, notification)
        return START_STICKY
    }
}

class FocusNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timer = FocusSurfaces.get(context).timer
        val id = timer.taskId ?: return
        val token = intent.getStringExtra(FocusSurfaces.SessionToken) ?: return
        if (token != timer.sessionToken) return
        when (intent.action) {
            FocusSurfaces.Pause -> if (timer.deadline > 0L) timer.pause()
            FocusSurfaces.Resume -> if (timer.deadline == 0L) timer.resume()
            FocusSurfaces.Stop -> timer.end(timer.elapsed(System.currentTimeMillis()))
            FocusSurfaces.Done -> {
                val actualAtTap = timer.elapsed(System.currentTimeMillis())
                val result = goAsync()
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    try {
                        val repository = EntryPointAccessors.fromApplication(
                            context.applicationContext, RepositoryEntryPoint::class.java
                        ).appRepository()
                        val receipt = repository.changeTaskStatusWithUndo(id, true)
                        if (receipt != null && timer.sessionToken == token) timer.end(actualAtTap)
                    } catch (error: Exception) {
                        Log.e("FocusNotification", "Could not complete the Focus task", error)
                    } finally {
                        result.finish()
                    }
                }
            }
        }
    }
}

internal fun focusClock(millis: Long): String {
    val seconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
