package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R
import com.example.alivetasks.widget.TaskWidgetReceiver.Companion.ACTION_TOGGLE_TASK_STATUS

open class TaskWidgetProvider : AppWidgetProvider() {

    companion object {
        internal fun components(context: Context) = listOf(
            ComponentName(context, TaskWidgetProvider::class.java),
            ComponentName(context, GlassTaskWidgetProvider::class.java)
        )

        internal fun widgetIds(context: Context, manager: AppWidgetManager) =
            components(context).flatMap { manager.getAppWidgetIds(it).asIterable() }.toIntArray()

        private fun layoutFor(context: Context, manager: AppWidgetManager, id: Int): Int =
            if (manager.getAppWidgetInfo(id)?.provider == ComponentName(context, GlassTaskWidgetProvider::class.java)) {
                R.layout.widget_tasks_glass
            } else R.layout.widget_layout

        const val ACTION_MANUAL_REFRESH = "com.example.alivetasks.widget.ACTION_MANUAL_REFRESH"
        const val ACTION_RESET_REFRESH_UI = "com.example.alivetasks.widget.ACTION_RESET_REFRESH_UI"
        const val ACTION_ADD_TASK = "com.example.alivetasks.widget.ACTION_ADD_TASK"
        private const val REFRESH_DELAY_MS = 300L
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val serviceIntent = Intent(context, TaskWidgetService::class.java)
            serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            serviceIntent.data = Uri.parse(serviceIntent.toUri(Intent.URI_INTENT_SCHEME))

            val views = RemoteViews(context.packageName, layoutFor(context, appWidgetManager, appWidgetId))
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)

            views.setViewVisibility(R.id.btn_refresh, View.VISIBLE)
            views.setViewVisibility(R.id.pb_refresh_loading, View.GONE)

            val toggleTaskIntent = Intent(context, TaskWidgetReceiver::class.java).apply {
                action = ACTION_TOGGLE_TASK_STATUS
            }
            val togglePendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val togglePendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId, 
                toggleTaskIntent,
                togglePendingIntentFlags
            )
            views.setPendingIntentTemplate(R.id.widget_list, togglePendingIntent)

            val manualRefreshIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                action = ACTION_MANUAL_REFRESH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val manualRefreshFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingManualRefresh = PendingIntent.getBroadcast(
                context,
                appWidgetId + 1, 
                manualRefreshIntent,
                manualRefreshFlags
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, pendingManualRefresh)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 2, 
                openAppIntent,
                openAppPendingIntentFlags
            )
            views.setOnClickPendingIntent(R.id.tv_widget_title, openAppPendingIntent)

            val addTaskIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_ADD_TASK
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val addTaskPendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val addTaskPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 3, 
                addTaskIntent,
                addTaskPendingIntentFlags
            )
            views.setOnClickPendingIntent(R.id.btn_add_task_fab, addTaskPendingIntent)

            val prefs = context.getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE)
            val accentColor = try {
                Color.parseColor(prefs.getString("accent_color_hex", "#2563EB") ?: "#2563EB")
            } catch (_: IllegalArgumentException) {
                Color.parseColor("#2563EB")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.btn_add_task_fab,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(accentColor)
                )
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        if (ACTION_MANUAL_REFRESH == action) {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val views = RemoteViews(context.packageName, layoutFor(context, appWidgetManager, appWidgetId))
                views.setViewVisibility(R.id.btn_refresh, View.GONE)
                views.setViewVisibility(R.id.pb_refresh_loading, View.VISIBLE)
                appWidgetManager.partiallyUpdateAppWidget(appWidgetId, views)

                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list)
                
                Handler(Looper.getMainLooper()).postDelayed({
                    val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                        this.action = ACTION_RESET_REFRESH_UI
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    }
                    context.sendBroadcast(resetUIIntent)
                }, REFRESH_DELAY_MS)
            }
        } else if (ACTION_RESET_REFRESH_UI == action) {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
            }
        }
    }
}

class GlassTaskWidgetProvider : TaskWidgetProvider()
