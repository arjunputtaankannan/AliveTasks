package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.alivetasks.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Centralizes data refresh broadcasts used by task and note writers. */
@Singleton
class WidgetDataNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    fun refreshTasks() {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            manager.notifyAppWidgetViewDataChanged(TaskWidgetProvider.widgetIds(context, manager), R.id.widget_list)
        }.onFailure { Log.e("WidgetDataNotifier", "Could not refresh task widgets", it) }
    }

    fun refreshNotes() {
        runCatching {
            context.sendBroadcast(Intent(context, NoteWidgetProvider::class.java).apply {
                action = NoteWidgetProvider.ACTION_NOTE_UPDATED
            })
        }.onFailure { Log.e("WidgetDataNotifier", "Could not refresh note widgets", it) }
    }
}
