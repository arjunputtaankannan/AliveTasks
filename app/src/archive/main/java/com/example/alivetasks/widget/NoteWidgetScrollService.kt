package com.example.alivetasks.widget

import android.content.Intent
import android.widget.RemoteViewsService

class NoteWidgetScrollService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return NoteWidgetItemFactory(applicationContext, intent)
    }
}
