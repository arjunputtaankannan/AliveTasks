package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.alivetasks.R
import com.example.alivetasks.data.repository.LocalDataRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TaskWidgetReceiver : BroadcastReceiver() {

    @Inject
    lateinit var localDataRepository: LocalDataRepository

    companion object {
        const val ACTION_TOGGLE_TASK_STATUS = "com.example.alivetasks.widget.ACTION_TOGGLE_TASK_STATUS"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_DONE = "extra_is_done" // This represents the NEW desired state
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TASK_STATUS) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
            // EXTRA_IS_DONE represents the new state. If true, task should be marked done.
            val shouldBeMarkedDone = intent.getBooleanExtra(EXTRA_IS_DONE, false)

            CoroutineScope(Dispatchers.IO).launch {
                val newStatus = if (shouldBeMarkedDone) LocalDataRepository.STATUS_DONE else LocalDataRepository.STATUS_TODO
                try {
                    localDataRepository.updateTaskStatus(taskId, newStatus)
                } catch (e: Exception) {
                    // Log error or handle as needed
                } finally {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val componentName = ComponentName(context, TaskWidgetProvider::class.java)
                    val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
                    appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)

                    // It might be beneficial to send a specific action to update the widget UI
                    // instead of just notifying data changed, if more complex UI updates are needed.
                    // For now, notifyAppWidgetViewDataChanged should trigger onDataSetChanged in the factory.
                    // The existing ACTION_RESET_REFRESH_UI broadcast can also be kept if it serves a purpose.
                    for (appWidgetId in appWidgetIds) {
                        val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                            action = TaskWidgetProvider.ACTION_RESET_REFRESH_UI
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            component = componentName 
                        }
                        context.sendBroadcast(resetUIIntent)
                    }
                }
            }
        }
    }
}
