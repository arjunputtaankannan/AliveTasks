package com.example.alivetasks.widget

import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Centralizes data refresh broadcasts used by task and note writers. */
@Singleton
class WidgetDataNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    // Both collections include linked records. The provider refreshes lists and pinned items together.
    fun refreshTasks() = refreshNotes()

    fun refreshNotes() {
        runCatching {
            context.sendBroadcast(Intent(context, NoteWidgetProvider::class.java).apply {
                action = NoteWidgetProvider.ACTION_NOTE_UPDATED
            })
        }.onFailure { Log.e("WidgetDataNotifier", "Could not refresh note widgets", it) }
    }
}
