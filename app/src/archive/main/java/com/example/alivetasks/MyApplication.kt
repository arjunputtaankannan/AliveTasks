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
                AppDatabase.getDatabase(this@MyApplication).openHelper.readableDatabase
                ReminderManager.rescheduleSavedReminders(this@MyApplication)
            } catch (_: Exception) {}
        }
    }
}
