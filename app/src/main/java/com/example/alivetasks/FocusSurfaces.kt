package com.example.alivetasks

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.example.alivetasks.di.RepositoryEntryPoint
import com.example.alivetasks.ui.daythread.ThreadTimer
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class FocusSurfaces private constructor(private val context: Context) {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private var inBackground = true
    private var pictureInPicture = false
    private val prefs = context.getSharedPreferences("day_thread", Context.MODE_PRIVATE)
    val timer = ThreadTimer(prefs, onChanged = ::updateNotification)

    fun setVisible(visible: Boolean, inPip: Boolean) {
        inBackground = !visible
        pictureInPicture = inPip
        updateNotification()
    }

    fun setTaskTitle(id: String, title: String) {
        if (timer.taskId != id || prefs.getString("focus.title/$id", null) == title) return
        prefs.edit().putString("focus.title/$id", title).apply()
        updateNotification()
    }

    private fun updateNotification() {
        val id = timer.taskId
        val token = timer.sessionToken
        if (!inBackground || pictureInPicture || id == null || token == null) {
            notifications.cancel(NotificationId)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        if (!notifications.areNotificationsEnabled()) return

        val now = System.currentTimeMillis()
        val running = timer.deadline > 0L
        val open = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).setAction(OpenFocus).putExtra(TaskId, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun control(action: String, label: String, icon: Int): Notification.Action {
            val intent = Intent(context, FocusNotificationReceiver::class.java)
                .setAction(action)
                .putExtra(SessionToken, token)
            val tap = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(context, icon), label, tap).build()
        }

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(NotificationChannel(Channel, "Focus timer", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { setSound(null, null); enableVibration(false); setShowBadge(false) })
            Notification.Builder(context, Channel)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context).setPriority(Notification.PRIORITY_DEFAULT)
        }
        builder.setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(prefs.getString("focus.title/$id", null) ?: "Focus timer")
            .setContentText(if (running) "Focus in progress" else "Focus paused · ${focusClock(timer.left(now))} left")
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(running)
            .setUsesChronometer(running)
            .setChronometerCountDown(running && timer.deadline > now)
            .setWhen(if (timer.deadline > now) timer.deadline else now - timer.elapsed(now))
            .addAction(control(if (running) Pause else Resume, if (running) "Pause" else "Resume",
                if (running) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play))
            .addAction(control(Stop, "Stop", android.R.drawable.ic_menu_close_clear_cancel))
            .addAction(control(Done, "Mark done", R.drawable.ic_checkmark_for_widget))
        if (Build.VERSION.SDK_INT >= 36 && running) {
            // The framework builder method is absent from the compile SDK's public stubs.
            builder.addExtras(Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
        }
        notifications.notify(NotificationId, builder.build())
    }

    companion object {
        private const val Channel = "focus_timer"
        private const val NotificationId = 4107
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

class FocusNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timer = FocusSurfaces.get(context).timer
        val id = timer.taskId ?: return
        val token = intent.getStringExtra(FocusSurfaces.SessionToken) ?: return
        if (token != timer.sessionToken) return
        when (intent.action) {
            FocusSurfaces.Pause -> if (timer.deadline > 0L) timer.pause()
            FocusSurfaces.Resume -> if (timer.deadline == 0L) timer.resume()
            FocusSurfaces.Stop -> timer.end()
            FocusSurfaces.Done -> {
                val result = goAsync()
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    try {
                        val repository = EntryPointAccessors.fromApplication(
                            context.applicationContext, RepositoryEntryPoint::class.java
                        ).appRepository()
                        val receipt = repository.changeTaskStatusWithUndo(id, true)
                        if (receipt != null && timer.sessionToken == token) timer.end()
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
