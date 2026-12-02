package com.example.alivetasks

import android.app.Application
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.reminder.ReminderManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Asynchronously pre-warm Room SQLite database so cold queries don't stall UI
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(this@MyApplication)
                db.openHelper.readableDatabase
                db.invalidationTracker.addObserver(object : androidx.room.InvalidationTracker.Observer("tasks", "projects", "habits") {
                    override fun onInvalidated(tables: Set<String>) {
                        val manager = android.appwidget.AppWidgetManager.getInstance(this@MyApplication)
                        val provider = android.content.ComponentName(this@MyApplication, com.example.alivetasks.widget.NoteWidgetProvider::class.java)
                        val ids = manager.getAppWidgetIds(provider)
                        if (ids.isNotEmpty()) manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_note_list_view)
                    }
                })
                ReminderManager.rescheduleSavedReminders(this@MyApplication)
            } catch (_: Exception) {}
        }
    }
}
