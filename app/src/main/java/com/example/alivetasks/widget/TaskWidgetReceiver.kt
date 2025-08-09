package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.alivetasks.R
import com.example.alivetasks.di.NotionRepositoryEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskWidgetReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TOGGLE_TASK_STATUS = "com.example.alivetasks.widget.ACTION_TOGGLE_TASK_STATUS"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_DONE = "extra_is_done"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TASK_STATUS) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
            val isDone = intent.getBooleanExtra(EXTRA_IS_DONE, false)

            val hiltEntryPoint =
                EntryPointAccessors.fromApplication(context, NotionRepositoryEntryPoint::class.java)
            val notionRepository = hiltEntryPoint.notionRepository()

            CoroutineScope(Dispatchers.IO).launch {
                val newStatus = if (isDone) "Done" else "In progress"
                try {
                    notionRepository.updateTaskStatus(taskId, newStatus)
                } catch (e: Exception) {
                    // Exception handling as before
                } finally {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val componentName = ComponentName(context, TaskWidgetProvider::class.java)
                    val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
                    appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)

                    for (appWidgetId in appWidgetIds) {
                        val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                            action = TaskWidgetProvider.ACTION_RESET_REFRESH_UI
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            // Set component to ensure the broadcast is handled by TaskWidgetProvider
                            component = componentName 
                        }
                        context.sendBroadcast(resetUIIntent)
                    }
                }
            }
        }
    }
}
