package com.example.alivetasks.data.backup

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.alivetasks.R

internal class BackupNotifications(context: Context) {
    private val context = context.applicationContext
    private val manager = this.context.getSystemService(NotificationManager::class.java)

    fun progress(message: String) = post(message, inProgress = true)
    fun complete(message: String) = post(message, inProgress = false)
    fun clear() = manager?.cancel(Tag, NotificationId)

    @SuppressLint("MissingPermission")
    private fun post(message: String, inProgress: Boolean) {
        val notifications = manager ?: return
        if (!notifications.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notifications.createNotificationChannel(
                    NotificationChannel(Channel, "Backups", NotificationManager.IMPORTANCE_LOW)
                )
            }
            val notification = NotificationCompat.Builder(context, Channel)
                .setContentTitle("AliveTasks backup")
                .setContentText(message)
                .setSmallIcon(R.drawable.alive_launcher_monochrome)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setOngoing(inProgress)
                .setTimeoutAfter(if (inProgress) 15 * 60_000L else 30_000L)
                .setProgress(0, 0, inProgress)
            notifications.notify(Tag, NotificationId, notification.build())
        } catch (_: SecurityException) {
            // Permission can be revoked between the check and posting.
        }
    }

    companion object {
        private const val Channel = "backup_progress"
        private const val Tag = "alive_backup"
        private const val NotificationId = 1
    }
}
