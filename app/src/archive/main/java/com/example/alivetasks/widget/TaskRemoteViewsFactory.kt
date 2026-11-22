package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.LocalDate

class TaskRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var tasksList: List<TaskWithRelatedNames> = emptyList()
    private val tag = "TaskRemoteViewsFactory"

    override fun onCreate() {
        loadTasks()
    }

    private fun loadTasks() {
        try {
            val db = AppDatabase.getDatabase(context)
            val dao = db.taskDao()
            val allTasks = dao.getAllTasksWithRelatedNamesDirect()
            val todayStr = LocalDate.now().toString()

            // Sort:
            // 1. Pending tasks first (tasks due today or overdue first, then other pending)
            // 2. Completed tasks last
            tasksList = allTasks.sortedWith(
                compareBy<TaskWithRelatedNames> { it.task.status == "Done" }
                    .thenByDescending {
                        val due = it.task.dueStartDate
                        if (!due.isNullOrBlank() && due <= todayStr) 2
                        else if (!due.isNullOrBlank()) 1
                        else 0
                    }
                    .thenByDescending { it.task.createdTime }
            )
        } catch (e: Exception) {
            Log.e(tag, "Error loading tasks in widget", e)
            tasksList = emptyList()
        }
    }

    override fun onDataSetChanged() {
        loadTasks()
    }

    override fun onDestroy() {
        tasksList = emptyList()
    }

    override fun getCount(): Int = tasksList.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
        if (position < 0 || position >= tasksList.size) return rv

        val item = tasksList[position]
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

            val todayStr = LocalDate.now().toString()
            if (!task.dueStartDate.isNullOrBlank() && task.dueStartDate < todayStr) {
                rv.setViewVisibility(R.id.error_icon, View.VISIBLE)
            } else {
                rv.setViewVisibility(R.id.error_icon, View.GONE)
            }
        }

        // Toggle intent for checkbox
        val toggleIntent = Intent().apply {
            action = TaskWidgetReceiver.ACTION_TOGGLE_TASK_STATUS
            putExtra(TaskWidgetReceiver.EXTRA_TASK_ID, task.id)
            putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, !isDone)
        }
        rv.setOnClickFillInIntent(R.id.task_check, toggleIntent)

        // Open app intent for row tap
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        rv.setOnClickFillInIntent(R.id.task_title, toggleIntent)

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return tasksList.getOrNull(position)?.task?.id?.hashCode()?.toLong() ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
