package com.example.alivetasks.widget

import android.content.Intent
import android.widget.RemoteViewsService
import com.example.alivetasks.widget.TaskRemoteViewsFactory

class TaskWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskRemoteViewsFactory(applicationContext)
    }
}
