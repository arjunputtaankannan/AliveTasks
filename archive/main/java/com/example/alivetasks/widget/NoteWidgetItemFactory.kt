package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.MainActivity
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.NoteWithRelatedNames

class NoteWidgetItemFactory(
    private val context: Context,
    private val intent: Intent
) : RemoteViewsService.RemoteViewsFactory {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var notesList: List<NoteWithRelatedNames> = emptyList()

    companion object {
        internal const val PREFS_NAME = "com.example.alivetasks.widget.SingularNoteWidget"
        internal const val PREF_PREFIX_KEY = "singular_note_"
        internal const val PREF_SELECTED_NOTE_ID = "selected_note_id_"
    }

    override fun onCreate() {
        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        loadNotes()
    }

    private fun loadNotes() {
        try {
            val db = AppDatabase.getDatabase(context)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val selectedNoteId = prefs.getString(PREF_SELECTED_NOTE_ID + appWidgetId, null)
            if (!selectedNoteId.isNullOrBlank() && selectedNoteId != "ALL_NOTES") {
                val singleNote = db.noteDao().getNoteWithRelatedNamesByIdDirect(selectedNoteId)
                notesList = if (singleNote != null) listOf(singleNote) else db.noteDao().getAllNotesWithRelatedNamesDirect()
            } else {
                notesList = db.noteDao().getAllNotesWithRelatedNamesDirect()
            }
        } catch (e: Exception) {
            Log.e("NoteWidgetItemFactory", "Error loading notes for widget", e)
            notesList = emptyList()
        }
    }

    override fun onDataSetChanged() {
        loadNotes()
    }

    override fun onDestroy() {
        notesList = emptyList()
    }

    override fun getCount(): Int {
        return if (notesList.isEmpty()) 1 else notesList.size
    }

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_note_scroll_item)

        if (notesList.isEmpty()) {
            views.setTextViewText(R.id.widget_note_item_text, "📝 No notes yet.\nTap to open notes in AliveTasks.")
            val fillInIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            views.setOnClickFillInIntent(R.id.note_item_container, fillInIntent)
            return views
        }

        val noteItem = notesList[position]
        val note = noteItem.note
        val displayText = if (note.isEncrypted) {
            "🔒 Locked note"
        } else {
            val title = if (note.title.isBlank()) "Untitled Note" else note.title
            val projectBadge = if (noteItem.projectName != null) " [📁 ${noteItem.projectName}]" else ""
            val favoriteBadge = if (note.isPinned) "♥ " else ""
            "$favoriteBadge$title$projectBadge\n${note.content}"
        }
        views.setTextViewText(R.id.widget_note_item_text, displayText)

        val fillInIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        views.setOnClickFillInIntent(R.id.note_item_container, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return notesList.getOrNull(position)?.note?.id?.hashCode()?.toLong() ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
