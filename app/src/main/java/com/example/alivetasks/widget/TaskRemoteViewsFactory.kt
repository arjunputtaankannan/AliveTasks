package com.example.alivetasks.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class TaskRemoteViewsFactory(private val context: Context, private val compact: Boolean) : RemoteViewsService.RemoteViewsFactory {

    private sealed interface Row {
        data class Heading(val label: String) : Row
        data class Task(val item: TaskWithRelatedNames, val overdue: Boolean) : Row
    }

    private var rows: List<Row> = emptyList()
    private val tag = "TaskRemoteViewsFactory"

    override fun onCreate() {
        loadTasks()
    }

    private fun loadTasks() {
        try {
            val db = AppDatabase.getDatabase(context)
            val dao = db.taskDao()
            val allTasks = dao.getAllTasksWithRelatedNamesDirect()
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
                val row = Row.Task(item, isOverdue)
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
        value?.takeIf(String::isNotBlank)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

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
                setTextViewText(R.id.widget_task_day_label, row.label)
            }
        }
        row as Row.Task
        val layout = if (compact) R.layout.widget_task_item_compact else R.layout.widget_task_item
        val rv = RemoteViews(context.packageName, layout)
        val item = row.item
        val task = item.task
        val isDone = task.status == "Done"

        val titleText = if (item.projectName != null) {
            "${task.taskName}  •  ${item.projectName}"
        } else {
            task.taskName
        }

        rv.setTextViewText(R.id.task_title, titleText)

        val iconRes = if (isDone) R.drawable.ic_widget_checkbox_checked else R.drawable.ic_widget_checkbox_unchecked
        rv.setImageViewResource(R.id.task_check, iconRes)

        if (isDone) {
            rv.setTextColor(R.id.task_title, Color.GRAY)
            rv.setInt(R.id.task_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
            rv.setFloat(R.id.task_check, "setAlpha", 0.45f)
            rv.setViewVisibility(R.id.error_icon, View.GONE)
        } else {
            rv.setInt(R.id.task_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            rv.setTextColor(R.id.task_title, context.getColor(R.color.widget_text_color))
            rv.setFloat(R.id.task_check, "setAlpha", 1.0f)

            rv.setViewVisibility(R.id.error_icon, if (row.overdue) View.VISIBLE else View.GONE)
        }

        rv.setContentDescription(R.id.task_check,
            if (isDone) "Reopen ${task.taskName}" else "Complete ${task.taskName}")
        val rowIntent = Intent().putExtra(TaskWidgetReceiver.EXTRA_TASK_ID, task.id)
        val checkboxIntent = Intent(rowIntent).putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, !isDone)
        rv.setOnClickFillInIntent(R.id.widget_task_row, rowIntent)
        rv.setOnClickFillInIntent(R.id.task_check, checkboxIntent)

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
