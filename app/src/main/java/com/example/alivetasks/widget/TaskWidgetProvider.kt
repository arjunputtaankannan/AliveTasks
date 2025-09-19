package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R
import com.example.alivetasks.data.Repository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TaskWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var localDataRepository: Repository

    companion object {
        const val ACTION_MANUAL_REFRESH = "com.example.alivetasks.widget.ACTION_MANUAL_REFRESH"
        const val ACTION_RESET_REFRESH_UI = "com.example.alivetasks.widget.ACTION_RESET_REFRESH_UI"
        const val ACTION_ADD_TASK = "com.example.alivetasks.widget.ACTION_ADD_TASK"
        private const val REFRESH_DELAY_MS = 300L

        // Constants from TaskWidgetReceiver
        const val ACTION_TOGGLE_TASK_STATUS = "com.example.alivetasks.widget.ACTION_TOGGLE_TASK_STATUS"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_DONE = "extra_is_done" // This represents the NEW desired state
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val serviceIntent = Intent(context, TaskWidgetService::class.java)
            serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)

            views.setViewVisibility(R.id.btn_refresh, View.VISIBLE)
            views.setViewVisibility(R.id.pb_refresh_loading, View.GONE)

            val toggleTaskIntent = Intent(context, TaskWidgetProvider::class.java).apply {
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

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action
        val appWidgetIdFromIntent = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        if (ACTION_MANUAL_REFRESH == action) {
            if (appWidgetIdFromIntent != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                views.setViewVisibility(R.id.btn_refresh, View.GONE)
                views.setViewVisibility(R.id.pb_refresh_loading, View.VISIBLE)
                appWidgetManager.partiallyUpdateAppWidget(appWidgetIdFromIntent, views)

                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIdFromIntent, R.id.widget_list)
                
                Handler(Looper.getMainLooper()).postDelayed({
                    val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                        this.action = ACTION_RESET_REFRESH_UI
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetIdFromIntent)
                    }
                    context.sendBroadcast(resetUIIntent)
                }, REFRESH_DELAY_MS)
            }
        } else if (ACTION_RESET_REFRESH_UI == action) {
            if (appWidgetIdFromIntent != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                onUpdate(context, appWidgetManager, intArrayOf(appWidgetIdFromIntent))
            }
        } else if (ACTION_TOGGLE_TASK_STATUS == action) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID)
            if (taskId == null) {
                // Optionally, log this or handle the error
                return
            }
            val shouldBeMarkedDone = intent.getBooleanExtra(EXTRA_IS_DONE, false)

            CoroutineScope(Dispatchers.IO).launch {
                val newStatus = if (shouldBeMarkedDone) Repository.STATUS_DONE else Repository.STATUS_TODO
                try {
                    localDataRepository.updateTaskStatus(taskId, newStatus)
                } catch (e: Exception) {
                    // Log error or handle as needed
                } finally {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val componentName = ComponentName(context, TaskWidgetProvider::class.java)
                    val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
                    appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)

                    for (currentAppWidgetId in appWidgetIds) {
                        val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                            this.action = ACTION_RESET_REFRESH_UI
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, currentAppWidgetId)
                        }
                        context.sendBroadcast(resetUIIntent)
                    }
                }
            }
        }
    }
}
