package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.alivetasks.ui.theme.AliveTasksTheme

class NoteWidgetConfigureActivity : PinnedItemPickerActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Set result to CANCELED by default so if user backs out, widget host aborts
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider
        if (provider != android.content.ComponentName(this, NoteWidgetProvider::class.java)) {
            finish()
            return
        }
        setContent { AliveTasksTheme { Picker() } }
    }

    override val includeNotesFeed = true

    internal override fun selectItem(type: HomeScreenShortcuts.Capture, item: Entry, bitmap: android.graphics.Bitmap?, emoji: String?) {
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + appWidgetId, item.id)
            .putString(NoteWidgetItemFactory.PREF_TYPE + appWidgetId, type.name).apply()
        val manager = AppWidgetManager.getInstance(this)
        NoteWidgetProvider.updateAppWidgetView(this, manager, appWidgetId)
        manager.notifyAppWidgetViewDataChanged(appWidgetId, com.example.alivetasks.R.id.widget_note_list_view)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }
}
