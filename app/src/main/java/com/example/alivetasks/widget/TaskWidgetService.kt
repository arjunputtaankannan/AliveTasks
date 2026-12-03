package com.example.alivetasks.widget

import android.content.Intent
import android.widget.RemoteViewsService

class TaskWidgetService : RemoteViewsService() {
    companion object {
        internal const val EXTRA_COMPACT = "compact_task_rows"
        internal const val EXTRA_DETAILED = "detailed_task_rows"
    }

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskRemoteViewsFactory(
            applicationContext,
            widgetId = intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, -1),
            compact = intent.getBooleanExtra(EXTRA_COMPACT, false),
            detailed = intent.getBooleanExtra(EXTRA_DETAILED, false)
        )
    }
}
