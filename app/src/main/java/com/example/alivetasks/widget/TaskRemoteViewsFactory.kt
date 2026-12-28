package com.example.alivetasks.widget

import com.example.alivetasks.util.parseLocalDateOrNull

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.notes.links
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class TaskRemoteViewsFactory(
    private val context: Context,
    private val widgetId: Int,
    private val compact: Boolean,
    private val detailed: Boolean
) : RemoteViewsService.RemoteViewsFactory {

    private sealed interface Row {
        data class Heading(val label: String) : Row
        data class Task(val item: TaskWithRelatedNames, val note: NoteLabel?) : Row
    }

    private data class NoteLabel(val title: String, val colorHex: String?)

    private var appearance = PinnedWidgetAppearance.DARK
    private var rows: List<Row> = emptyList()
    private val tag = "TaskRemoteViewsFactory"

    override fun onCreate() {
        loadTasks()
    }

    private fun loadTasks() {
        try {
            appearance = PinnedWidgetAppearance.read(context, widgetId)
            val db = AppDatabase.getDatabase(context)
            val dao = db.taskDao()
            val allTasks = dao.getAllTasksWithRelatedNamesDirect()
            val noteLabels = buildMap<String, NoteLabel> {
                if (detailed) {
                    for (entry in db.noteDao().getAllNotesWithRelatedNamesDirect()) {
                        val note = entry.note
                        val title = when {
                            note.isEncrypted -> context.getString(R.string.widget_locked_note)
                            else -> note.title.trim().ifBlank { context.getString(R.string.widget_untitled_note) }
                        }
                        val label = NoteLabel(title, note.colorHex.takeUnless { note.isEncrypted })
                        for (taskId in note.links()) putIfAbsent(taskId, label)
                    }
                }
            }
            val today = LocalDate.now()
            val upcomingLimit = today.plusDays(7)
            val overdue = mutableListOf<Row.Task>()
            val unscheduled = mutableListOf<Row.Task>()
            val scheduled = sortedMapOf<LocalDate, MutableList<Row.Task>>()
            val history = sortedMapOf<LocalDate, MutableList<Row.Task>>(reverseOrder())

            for (item in allTasks) {
                val task = item.task
                val due = parseDate(task.dueStartDate) ?: parseDate(task.dueEndDate)
                if (due != null && due > upcomingLimit) continue
                val done = task.status == "Done"
                val isOverdue = !done && due != null && due < today
                val row = Row.Task(item, noteLabels[task.id])
                if (isOverdue) {
                    overdue.add(row)
                    continue
                }

                val isScheduledNow = due != null && due >= today
                val day = if (done && !isScheduledNow) {
                    task.completedAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
                        ?: due
                } else due
                when {
                    day == null -> unscheduled.add(row)
                    day < today -> history.getOrPut(day) { mutableListOf() }.add(row)
                    else -> scheduled.getOrPut(day) { mutableListOf() }.add(row)
                }
            }

            rows = buildList {
                addSection("Overdue", overdue)
                scheduled.forEach { (day, items) -> addSection(dayLabel(day, today), items) }
                addSection("No date", unscheduled)
                history.forEach { (day, items) -> addSection(dayLabel(day, today), items) }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error loading tasks in widget", e)
            rows = emptyList()
        }
    }

    private fun MutableList<Row>.addSection(title: String, tasks: List<Row.Task>) {
        if (tasks.isEmpty()) return
        add(Row.Heading(title))
        addAll(tasks.sortedBy { it.item.task.status == "Done" })
    }

    private fun parseDate(value: String?): LocalDate? =
        value.parseLocalDateOrNull()

    private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> day.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }

    override fun onDataSetChanged() {
        loadTasks()
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        val row = rows.getOrNull(position) ?: return null
        if (row is Row.Heading) {
            return RemoteViews(context.packageName, R.layout.widget_task_day_header).apply {
                setTextColor(R.id.widget_task_day_label, appearance.detail)
                setTextViewText(R.id.widget_task_day_label, row.label)
            }
        }
        row as Row.Task
        val layout = when {
            compact -> R.layout.widget_task_item_compact
            detailed -> R.layout.widget_task_item_detailed
            else -> R.layout.widget_task_item
        }
        val rv = RemoteViews(context.packageName, layout)
        val item = row.item
        val task = item.task
        val isDone = task.status == "Done"
        val priority = com.example.alivetasks.data.model.TaskPriority.from(task.priority)
        val light = Color.luminance(appearance.title) < 0.5f
        val priorityColor = com.example.alivetasks.ui.theme.TaskPriorityColors.argb(context, priority, dark = !light)

        val projectName = item.projectName?.takeIf(String::isNotBlank)
        val projectColor = appearance.recordTint(item.projectColor)
        val title = SpannableStringBuilder(task.taskName)
        if (!detailed && projectName != null) {
            title.append(if (projectColor == null) " — " else "  ").append(widgetRecordLabel(projectName, projectColor))
        }
        rv.setTextViewText(R.id.task_title, title)
        val essential = priority == com.example.alivetasks.data.model.TaskPriority.Essential
        if (essential) {
            rv.setImageViewResource(R.id.task_priority_star,
                if (isDone) R.drawable.ic_task_star_filled else R.drawable.ic_task_star_outline)
            rv.setInt(R.id.task_priority_star, "setColorFilter",
                priorityColor)
            rv.setViewVisibility(R.id.task_priority_star, View.VISIBLE)
        } else {
            rv.setViewVisibility(R.id.task_priority_star, View.GONE)
        }

        if (detailed) {
            val details = SpannableStringBuilder(priority.label)
            if (!isDone) details.setSpan(ForegroundColorSpan(priorityColor), 0, priority.label.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            row.note?.let {
                details.append(" · ").append(widgetRecordLabel("Note: ${it.title}", appearance.recordTint(it.colorHex)))
            }
            projectName?.let { details.append(" · ").append(widgetRecordLabel(it, projectColor)) }
            rv.setTextViewText(R.id.widget_task_metadata, details)
            rv.setTextColor(R.id.widget_task_metadata, if (isDone) Color.GRAY else appearance.detail)
            rv.setViewVisibility(R.id.widget_task_metadata, if (details.isBlank()) View.GONE else View.VISIBLE)
        }

        rv.setImageViewResource(R.id.task_check, R.drawable.ic_widget_checkbox_unchecked)
        rv.setViewVisibility(R.id.task_check, if (isDone) View.GONE else View.VISIBLE)
        rv.setViewVisibility(R.id.task_completion_tick, if (isDone) View.VISIBLE else View.GONE)
        rv.setTextColor(R.id.task_completion_tick, appearance.title)

        if (isDone) {
            rv.setTextColor(R.id.task_title, Color.GRAY)
            rv.setInt(R.id.task_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
        } else {
            rv.setInt(R.id.task_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            rv.setTextColor(R.id.task_title, appearance.title)

        }

        rv.setContentDescription(R.id.widget_task_checkbox_target,
            if (isDone) "Reopen ${task.taskName}" else "Complete ${task.taskName}")
        val rowIntent = Intent().setData(
            Uri.Builder().scheme("alivetasks").authority("widget-task").appendPath(task.id).build()
        )
        val checkboxIntent = Intent(rowIntent).putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, !isDone)
        rv.setOnClickFillInIntent(R.id.widget_task_row, rowIntent)
        rv.setOnClickFillInIntent(R.id.task_title, rowIntent)
        if (detailed) rv.setOnClickFillInIntent(R.id.widget_task_metadata, rowIntent)
        rv.setOnClickFillInIntent(R.id.widget_task_checkbox_target, checkboxIntent)

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 2

    override fun getItemId(position: Int): Long = when (val row = rows.getOrNull(position)) {
        is Row.Task -> row.item.task.id.hashCode().toLong() shl 1
        is Row.Heading -> (row.label.hashCode().toLong() shl 1) or 1
        null -> position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
