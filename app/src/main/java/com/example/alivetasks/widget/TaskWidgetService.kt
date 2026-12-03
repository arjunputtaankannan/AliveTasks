package com.example.alivetasks.widget

import android.content.Intent
import android.widget.RemoteViewsService

class TaskWidgetService : RemoteViewsService() {
    companion object {
        internal const val EXTRA_COMPACT = "compact_task_rows"
    }

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskRemoteViewsFactory(applicationContext, intent.getBooleanExtra(EXTRA_COMPACT, false))
    }
}
