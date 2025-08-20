package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R

class NoteWidgetItemFactory(
    private val context: Context,
    private val intent: Intent
) : RemoteViewsService.RemoteViewsFactory {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var noteText: String = ""
    private lateinit var prefs: SharedPreferences

    companion object {
        internal const val PREFS_NAME = "com.example.alivetasks.widget.SingularNoteWidget"
        internal const val PREF_PREFIX_KEY = "singular_note_"
    }

    override fun onCreate() {
        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadNote()
    }

    private fun loadNote() {
        noteText = prefs.getString(PREF_PREFIX_KEY + appWidgetId, "Tap to edit...") ?: "Tap to edit..."
    }

    override fun onDataSetChanged() {
        loadNote()
    }

    override fun onDestroy() {
    }

    override fun getCount(): Int = 1

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_note_scroll_item)
        views.setTextViewText(R.id.widget_note_item_text, noteText)

        val fillInIntent = Intent()
        fillInIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        views.setOnClickFillInIntent(R.id.note_item_container, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true
}
