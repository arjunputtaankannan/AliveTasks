package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.MainActivity
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture
import kotlinx.coroutines.runBlocking
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule

class NoteWidgetItemFactory(
    private val context: Context,
    private val intent: Intent
) : RemoteViewsService.RemoteViewsFactory {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private data class Card(
        val title: String,
        val type: Capture,
        val id: String? = null,
        val summary: String? = null,
        val detail: String? = null
    )
    private var cards = emptyList<Card>()
    private var appearance = PinnedWidgetAppearance.DARK

    companion object {
        internal const val PREFS_NAME = "com.example.alivetasks.widget.SingularNoteWidget"
        internal const val PREF_PREFIX_KEY = "singular_note_"
        internal const val PREF_TYPE = "selected_item_type_"
        internal const val PREF_SELECTED_NOTE_ID = "selected_note_id_"
    }

    override fun onCreate() {
        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        loadNotes()
    }

    private fun loadNotes() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        appearance = PinnedWidgetAppearance.read(context, appWidgetId)
        val id = prefs.getString(PREF_SELECTED_NOTE_ID + appWidgetId, null)
        val type = Capture.entries.firstOrNull { it.name == prefs.getString(PREF_TYPE + appWidgetId, null) } ?: Capture.NOTE
        val db = AppDatabase.getDatabase(context)
        cards = try {
            if (type == Capture.NOTE && (id == null || id == "ALL_NOTES")) {
                db.noteDao().getAllNotesWithRelatedNamesDirect().map(::noteCard)
                    .ifEmpty { listOf(Card("No notes yet.", type)) }
            } else {
                val card = id?.let { runBlocking {
                    when (type) {
                        Capture.NOTE -> db.noteDao().getNoteWithRelatedNamesByIdDirect(id)
                            ?.takeIf { it.note.deletedAt == null }?.let(::noteCard)
                        Capture.TASK -> db.taskDao().getTaskByIdDirect(id)?.takeIf { it.deletedAt == null }?.let {
                            val dates = range(it.dueStartDate?.let(::dateLabel), it.dueEndDate?.let(::dateLabel))
                            val times = range(it.startTime, it.endTime)
                            val schedule = listOfNotNull(dates, times).joinToString(" · ")
                            Card(it.taskName, type, id, it.status, schedule.takeIf(String::isNotBlank)
                                ?.let { date -> listOfNotNull(date, it.taskDescription?.takeIf(String::isNotBlank)).joinToString("\n") }
                                ?: it.taskDescription)
                        }
                        Capture.PROJECT -> db.projectDao().getProjectByIdDirect(id)?.takeIf { it.deletedAt == null }?.let {
                            val status = it.status.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercaseChar)
                            val detail = listOfNotNull(it.formatSchedule(), it.description?.takeIf(String::isNotBlank)).joinToString("\n")
                            Card(it.name, type, id, status, detail)
                        }
                        Capture.HABIT -> db.habitDao().getHabitByIdDirect(id)?.let {
                            val streak = "${it.streak}-day streak"
                            val detail = it.lastCompletionDate?.let { date -> "Last check-in · ${dateLabel(date)}" }
                                ?: "No check-ins yet"
                            Card(it.name, type, id, streak, detail)
                        }
                    }
                } }
                listOf(card ?: Card("This ${type.type.lowercase()} is no longer available.", type))
            }
        } catch (e: Exception) {
            Log.e("NoteWidgetItemFactory", "Could not load pinned content", e)
            listOf(Card("Couldn’t load this widget. Tap to open Alive Tasks.", type))
        }
    }

    private fun dateLabel(date: String): String =
        runCatching {
            java.time.LocalDate.parse(date).format(
                java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
            )
        }.getOrDefault(date)

    private fun range(start: String?, end: String?): String? = when {
        start == null -> end
        end == null || end == start -> start
        else -> "$start – $end"
    }

    private fun noteCard(item: NoteWithRelatedNames): Card {
        val note = item.note
        if (note.isEncrypted) return Card("Locked note", Capture.NOTE, note.id)
        return Card(note.title.ifBlank { "Untitled note" }, Capture.NOTE, note.id, item.projectName, note.content)
    }

    override fun onDataSetChanged() {
        loadNotes()
    }

    override fun onDestroy() { cards = emptyList() }
    override fun getCount() = cards.size

    override fun getViewAt(position: Int): RemoteViews? {
        val card = cards.getOrNull(position) ?: return null
        val view = RemoteViews(context.packageName, R.layout.widget_note_scroll_item)
        view.setImageViewResource(R.id.widget_item_icon, card.type.itemIcon)
        view.setInt(R.id.widget_item_icon, "setColorFilter", appearance.accent)
        view.setTextColor(R.id.widget_item_type, appearance.accent)
        view.setTextColor(R.id.widget_item_title, appearance.title)
        view.setTextColor(R.id.widget_item_summary, appearance.accent)
        view.setTextColor(R.id.widget_item_detail, appearance.detail)
        view.setTextViewText(R.id.widget_item_type, card.type.type)
        view.setTextViewText(R.id.widget_item_title, card.title)
        view.setOptionalText(R.id.widget_item_summary, card.summary)
        view.setOptionalText(R.id.widget_item_detail, card.detail)
        val target = Intent(context, MainActivity::class.java)
        if (card.id != null) {
            target.action = HomeScreenShortcuts.ACTION_OPEN_ITEM
            target.putExtra(HomeScreenShortcuts.EXTRA_ITEM_TYPE, card.type.name)
            target.putExtra(HomeScreenShortcuts.EXTRA_ITEM_ID, card.id)
        }
        view.setOnClickFillInIntent(R.id.note_item_container, target)
        return view
    }

    private fun RemoteViews.setOptionalText(id: Int, text: String?) {
        setTextViewText(id, text.orEmpty())
        setViewVisibility(id, if (text.isNullOrBlank()) View.GONE else View.VISIBLE)
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = cards.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds() = true
}
