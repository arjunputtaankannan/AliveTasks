package com.example.alivetasks.widget

import com.example.alivetasks.domain.habit.currentHabitStreak

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import com.example.alivetasks.ui.home.DayPlan
import com.example.alivetasks.ui.notes.links
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.MainActivity
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule

class NoteWidgetItemFactory(
    private val context: Context,
    private val intent: Intent
) : RemoteViewsService.RemoteViewsFactory {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private data class Day(val date: LocalDate, val checked: Boolean, val today: LocalDate)
    private data class Calendar(val title: String, val weeks: List<List<Day?>>, val monthly: Boolean)

    private data class Link(val type: Capture, val id: String, val label: String, val emoji: String? = null)
    private data class LinkGroup(val label: String, val links: List<Link>)

    private data class Card(
        val title: String,
        val type: Capture,
        val id: String? = null,
        val summary: String? = null,
        val detail: String? = null,
        val related: List<LinkGroup>? = null,
        val calendar: Calendar? = null,
        val checkedToday: Boolean? = null,
        val fullDetail: Boolean = false,
        val colorHex: String? = null,
        val summaryEmoji: String? = null,
        val emoji: String? = null
    )
    private sealed interface Row {
        data class Content(val card: Card) : Row
        data class Footer(val label: String) : Row
        data class Heading(val label: String) : Row
        data class HabitCalendar(val calendar: Calendar) : Row
        data class CheckIn(val id: String, val checked: Boolean) : Row
        data class Related(val link: Link) : Row
    }

    private var rows = emptyList<Row>()
    private enum class Size { SMALL, MEDIUM, LARGE }
    private var size = Size.SMALL
    private var widgetHeightDp = 0
    private var widgetWidthDp = 0
    private var appearance = PinnedWidgetAppearance.DARK

    companion object {
        internal const val PREFS_NAME = "com.example.alivetasks.widget.SingularNoteWidget"
        internal const val PREF_PREFIX_KEY = "singular_note_"
        internal const val PREF_TYPE = "selected_item_type_"
        internal const val PREF_SELECTED_NOTE_ID = "selected_note_id_"
    }

    override fun onCreate() {
        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    }

    private fun loadNotes() {
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        widgetHeightDp = height
        widgetWidthDp = width
        size = when {
            width >= 165 && height >= 220 -> Size.LARGE
            width >= 125 && height >= 130 -> Size.MEDIUM
            else -> Size.SMALL
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        appearance = PinnedWidgetAppearance.read(context, appWidgetId)
        val id = prefs.getString(PREF_SELECTED_NOTE_ID + appWidgetId, null)
        val type = Capture.entries.firstOrNull { it.name == prefs.getString(PREF_TYPE + appWidgetId, null) } ?: Capture.NOTE
        val db = AppDatabase.getDatabase(context)
        val cards = try {
            if (type == Capture.HABIT && !com.example.alivetasks.data.repository.SettingsRepository.dailyRitualsEnabled(context)) {
                listOf(Card("Daily rituals are off. Turn them on in Settings.", type))
            } else if (type == Capture.NOTE && (id == null || id == "ALL_NOTES")) {
                db.noteDao().getAllNotesWithRelatedNamesDirect().map(::noteCard)
                    .ifEmpty { listOf(Card("No notes yet.", type)) }
            } else {
                val card = id?.let { runBlocking {
                    when (type) {
                        Capture.NOTE -> db.noteDao().getNoteWithRelatedNamesByIdDirect(id)
                            ?.takeIf { it.note.deletedAt == null }?.let { item ->
                                val card = noteCard(item)
                                if (size == Size.SMALL || item.note.isEncrypted) card else {
                                    val tasks = item.note.links().asSequence().take(relatedLimit)
                                        .toList().mapNotNull { taskId -> db.taskDao().getTaskByIdDirect(taskId)?.takeIf { it.deletedAt == null }?.let { Link(Capture.TASK, it.id, it.taskName) } }
                                        .toList()
                                    val project = item.note.projectId?.let { projectId ->
                                        item.projectName?.let { Link(Capture.PROJECT, projectId, it, item.projectEmoji) }
                                    }
                                    card.copy(summary = null, related = relatedLines("Project", listOfNotNull(project), "Tasks", tasks))
                                }
                            }
                        Capture.TASK -> db.taskDao().getTaskByIdDirect(id)?.takeIf { it.deletedAt == null }?.let {
                            val dates = range(it.dueStartDate?.let(::dateLabel), it.dueEndDate?.let(::dateLabel))
                            val times = range(it.startTime, it.endTime)
                            val schedule = listOfNotNull(dates, times).joinToString(" · ")
                            Card(it.taskName, type, id, it.status, schedule.takeIf(String::isNotBlank)
                                ?.let { date -> listOfNotNull(date, it.taskDescription?.takeIf(String::isNotBlank)).joinToString("\n") }
                                ?: it.taskDescription,
                                related = if (size == Size.SMALL) null else {
                                    val project = it.projectId?.let { projectId ->
                                        db.projectDao().getProjectByIdDirect(projectId)?.takeIf { project -> project.deletedAt == null }
                                            ?.let { project -> Link(Capture.PROJECT, project.id, project.name, project.emoji) }
                                    }
                                    val notes = db.noteDao().getAllNotesWithRelatedNamesDirect().asSequence()
                                        .filter { note -> id in note.note.links() }.take(relatedLimit).map(::relatedNote).toList()
                                    relatedLines("Project", listOfNotNull(project), "Notes", notes)
                                })
                        }
                        Capture.PROJECT -> db.projectDao().getProjectByIdDirect(id)?.takeIf { it.deletedAt == null }?.let {
                            val status = it.status.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercaseChar)
                            val detail = listOfNotNull(it.formatSchedule(), it.description?.takeIf(String::isNotBlank)).joinToString("\n")
                            Card(it.name, type, id, status, detail, colorHex = it.colorHex, emoji = it.emoji, related = if (size == Size.SMALL) null else {
                                val tasks = db.taskDao().getTasksByProjectId(id).first().take(relatedLimit).map { task -> Link(Capture.TASK, task.id, task.taskName) }
                                val notes = db.noteDao().getAllNotesWithRelatedNamesDirect().asSequence()
                                    .filter { note -> note.note.projectId == id }.take(relatedLimit).map(::relatedNote).toList()
                                relatedLines("Tasks", tasks, "Notes", notes)
                            })
                        }
                        Capture.HABIT -> db.habitDao().getHabitByIdDirect(id)?.let {
                            val detail = it.lastCompletionDate?.let { date -> "Last check-in · ${dateLabel(date)}" }
                                ?: "No check-ins yet"
                            val today = LocalDate.now()
                            val history = DayPlan(context.getSharedPreferences("day_thread", Context.MODE_PRIVATE), today).history(it)
                            val streak = "${currentHabitStreak(history, today)}-day streak"
                            Card(it.name, type, id, streak, detail,
                                calendar = if (size == Size.SMALL) null else habitCalendar(today, history),
                                checkedToday = if (it.archivedAt == null) today.toString() in history else null)
                        }
                    }
                } }
                listOf(card ?: Card("This ${type.type.lowercase()} is no longer available.", type))
            }
        } catch (e: Exception) {
            Log.e("NoteWidgetItemFactory", "Could not load pinned content", e)
            listOf(Card("Couldn’t load this widget. Tap to open Alive Tasks.", type))
        }
        rows = buildList {
            for (card in cards) {
                add(Row.Content(card))
                if (card.id != null && card.checkedToday != null) add(Row.CheckIn(card.id, card.checkedToday))
                card.calendar?.let { add(Row.HabitCalendar(it)) }
                if (card.type == Capture.HABIT) card.detail?.let { add(Row.Footer(it)) }
                for (group in card.related.orEmpty()) {
                    add(Row.Heading(group.label))
                    group.links.forEach { add(Row.Related(it)) }
                }
            }
        }
    }

    private val relatedLimit get() = if (size == Size.LARGE) 6 else 2

    private fun relatedNote(item: NoteWithRelatedNames): Link =
        Link(Capture.NOTE, item.note.id,
            if (item.note.isEncrypted) "Locked note" else item.note.title.ifBlank { "Untitled note" },
            item.note.emoji.takeUnless { item.note.isEncrypted })

    private fun relatedLines(firstLabel: String, first: List<Link>, secondLabel: String, second: List<Link>): List<LinkGroup> =
        listOf(LinkGroup(firstLabel, first), LinkGroup(secondLabel, second)).filter { it.links.isNotEmpty() }

    private fun habitCalendar(today: LocalDate, history: Set<String>): Calendar {
        val month = size == Size.LARGE && widgetHeightDp >= 280
        val start = if (month) today.withDayOfMonth(1) else today.minusDays(6)
        val leading = if (month) start.dayOfWeek.value - 1 else 0
        val dayCount = if (month) today.lengthOfMonth() else 7
        val days: List<Day?> = List(leading + dayCount) { index ->
            if (index < leading) null else {
                val date = start.plusDays((index - leading).toLong())
                Day(date, date.toString() in history, today)
            }
        }
        val weeks = days.chunked(7).map { it + List(7 - it.size) { null } }
        val title = if (month) today.format(DateTimeFormatter.ofPattern("MMMM yyyy")) else "Last 7 days"
        return Calendar(title, weeks, month)
    }

    private fun RemoteViews.bindCalendar(calendar: Calendar) {
        removeAllViews(R.id.widget_habit_weeks)
        addView(R.id.widget_habit_weeks, RemoteViews(context.packageName, R.layout.widget_item_related_row).apply {
            setTextViewText(R.id.widget_related_label, calendar.title)
            setTextColor(R.id.widget_related_label, appearance.title)
        })
        val dayLayout = if (calendar.monthly) R.layout.widget_habit_day_month else R.layout.widget_habit_day
        // Reserve room for the habit summary, month heading, and check-in action.
        val weekRoom = (widgetHeightDp - 148) / calendar.weeks.size
        val rowHeightDp = if (calendar.monthly) {
            val cellWidth = ((widgetWidthDp - 24) / 7 - 2).coerceAtLeast(20)
            (weekRoom - 4).coerceIn(20, (cellWidth * 1.55f).toInt().coerceAtMost(76))
        } else {
            (widgetHeightDp - 137).coerceIn(36, 48)
        }
        val weekGap = if (calendar.monthly) (weekRoom - rowHeightDp).coerceIn(4, 8) else 4
        val gapPx = (weekGap * context.resources.displayMetrics.density).toInt()
        for ((index, week) in calendar.weeks.withIndex()) {
            val row = RemoteViews(context.packageName, R.layout.widget_habit_week)
            if (index < calendar.weeks.lastIndex) row.setViewPadding(R.id.widget_habit_week, 0, 0, 0, gapPx)
            for (day in week) {
                row.addView(R.id.widget_habit_week, RemoteViews(context.packageName, dayLayout).apply {
                    if (android.os.Build.VERSION.SDK_INT >= 31) {
                        setViewLayoutHeight(R.id.widget_habit_day, rowHeightDp.toFloat(),
                            android.util.TypedValue.COMPLEX_UNIT_DIP)
                    }
                    if (day == null) {
                        setViewVisibility(R.id.widget_habit_day, View.INVISIBLE)
                    } else {
                        val active = day.date == day.today
                        val foreground = if (active) {
                            if (android.graphics.Color.luminance(appearance.accent) > 0.45f) android.graphics.Color.BLACK
                            else android.graphics.Color.WHITE
                        } else appearance.detail
                        val tile = if (active) appearance.accent else appearance.title and 0x00ffffff or 0x18000000
                        if (android.os.Build.VERSION.SDK_INT >= 31) {
                            setColorStateList(R.id.widget_habit_day, "setBackgroundTintList",
                                android.content.res.ColorStateList.valueOf(tile))
                        } else {
                            setInt(R.id.widget_habit_day, "setBackgroundColor", tile)
                        }
                        val mark = if (day.checked) "✓" else if (day.date <= day.today) "·" else " "
                        val dateLabel = if (calendar.monthly) "${day.date.dayOfMonth}"
                            else "${day.date.dayOfWeek.name.take(1)}\n${day.date.dayOfMonth}"
                        setTextViewText(R.id.widget_habit_day, "$dateLabel\n$mark")
                        if (rowHeightDp >= 40) {
                            setTextViewTextSize(R.id.widget_habit_day, android.util.TypedValue.COMPLEX_UNIT_SP, if (rowHeightDp >= 54) 12f else 10f)
                        }
                        setTextColor(R.id.widget_habit_day, foreground)
                        setContentDescription(R.id.widget_habit_day,
                            "${dateLabel(day.date.toString())}${if (active) ", today" else ""}, " +
                                if (day.checked) "checked in" else if (day.date <= day.today) "no check-in" else "upcoming")
                    }
                })
            }
            addView(R.id.widget_habit_weeks, row)
        }
    }

    private fun dateLabel(date: String): String =
        runCatching {
            LocalDate.parse(date).format(
                DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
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
        return Card(
            note.title.ifBlank { "Untitled note" }, Capture.NOTE, note.id, item.projectName, note.content,
            fullDetail = note.projectId == null && note.links().isEmpty(),
            colorHex = note.colorHex, summaryEmoji = item.projectEmoji, emoji = note.emoji
        )
    }

    override fun onDataSetChanged() {
        loadNotes()
    }

    override fun onDestroy() { rows = emptyList() }
    override fun getCount() = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        val row = rows.getOrNull(position) ?: return null
        val card = when (row) {
            is Row.Content -> row.card
            is Row.Heading -> return RemoteViews(context.packageName, R.layout.widget_item_related_row).apply {
                setTextViewText(R.id.widget_related_label, row.label)
                setTextColor(R.id.widget_related_label, appearance.detail)
                setInt(R.id.widget_related_label, "setPaintFlags",
                    android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FAKE_BOLD_TEXT_FLAG)
                setOnClickFillInIntent(R.id.widget_related_label, Intent())
            }
            is Row.HabitCalendar -> return RemoteViews(context.packageName, R.layout.widget_habit_calendar).apply {
                bindCalendar(row.calendar)
            }
            is Row.Footer -> return RemoteViews(context.packageName, R.layout.widget_item_related_row).apply {
                setTextViewText(R.id.widget_related_label, row.label)
                setTextColor(R.id.widget_related_label, appearance.detail)
            }
            is Row.CheckIn -> return RemoteViews(context.packageName, R.layout.widget_habit_check_in).apply {
                setTextViewText(R.id.widget_related_label, if (row.checked) "✓ Checked in today · Undo" else "Check in today")
                setTextColor(R.id.widget_related_label, appearance.title)
                setInt(R.id.widget_related_label, "setBackgroundResource", appearance.taskAddBackground)
                setOnClickFillInIntent(R.id.widget_related_label, Intent(TaskWidgetReceiver.ACTION_SET_HABIT_CHECK_IN).apply {
                    putExtra(HomeScreenShortcuts.EXTRA_ITEM_ID, row.id)
                    putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, !row.checked)
                })
            }
            is Row.Related -> return RemoteViews(context.packageName, R.layout.widget_item_related_row).apply {
                setTextViewText(R.id.widget_related_label,
                    widgetRecordLabel(row.link.label, row.link.emoji))
                setTextColor(R.id.widget_related_label, appearance.title)
                setInt(R.id.widget_related_label, "setPaintFlags", android.graphics.Paint.ANTI_ALIAS_FLAG)
                setOnClickFillInIntent(R.id.widget_related_label, openItem(row.link.type, row.link.id))
            }
        }
        val view = RemoteViews(context.packageName, R.layout.widget_note_scroll_item)
        view.setImageViewBitmap(R.id.widget_item_icon, appearance.recordIcon(context, card.type.itemIcon, card.colorHex, card.emoji))
        view.setTextColor(R.id.widget_item_type, appearance.accent)
        view.setTextColor(R.id.widget_item_title, appearance.title)
        view.setTextColor(R.id.widget_item_summary, appearance.detail)
        view.setTextColor(R.id.widget_item_detail, appearance.detail)
        view.setTextViewText(R.id.widget_item_type, card.type.type)
        view.setTextViewText(R.id.widget_item_title, card.title)
        view.setOptionalText(R.id.widget_item_summary, card.summary?.let {
            widgetRecordLabel(it, card.summaryEmoji)
        })
        view.setInt(R.id.widget_item_detail, "setMaxLines", when {
            card.fullDetail -> Int.MAX_VALUE
            size == Size.SMALL -> 2
            size == Size.MEDIUM -> 3
            else -> 6
        })
        view.setOptionalText(R.id.widget_item_detail, card.detail.takeUnless { card.type == Capture.HABIT })
        view.setOnClickFillInIntent(R.id.note_item_container, openItem(card.type, card.id))
        return view
    }

    private fun openItem(type: Capture, id: String?): Intent = Intent().apply {
        if (id != null) {
            action = HomeScreenShortcuts.ACTION_OPEN_ITEM
            putExtra(HomeScreenShortcuts.EXTRA_ITEM_TYPE, type.name)
            putExtra(HomeScreenShortcuts.EXTRA_ITEM_ID, id)
        }
    }

    private fun RemoteViews.setOptionalText(id: Int, text: CharSequence?) {
        setTextViewText(id, text ?: "")
        setViewVisibility(id, if (text.isNullOrBlank()) View.GONE else View.VISIBLE)
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 4
    override fun getItemId(position: Int) = position.toLong()
    override fun hasStableIds() = false
}
