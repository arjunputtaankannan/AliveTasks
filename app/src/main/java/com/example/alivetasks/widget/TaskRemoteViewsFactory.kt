package com.example.alivetasks.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.widget.TaskWidgetReceiver
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.format.DateTimeParseException

class TaskRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskWithRelatedNames> = emptyList()
    private val tag = "TaskRemoteViewsFactory"

    override fun onCreate() {
    }

    override fun onDataSetChanged() {
        try {
            val db = AppDatabase.getDatabase(context)
            val dao = db.taskDao()
            val today = LocalDate.now().toString()
            val todayTasks = runBlocking { dao.getTodayTasksWithRelatedNamesDirect(today) }
            val dueTasks = runBlocking { dao.getTasksDueWithRelatedNamesDirect(today) }

            val map = linkedMapOf<String, TaskWithRelatedNames>()
            for (t in todayTasks) map[t.task.id] = t
            for (t in dueTasks) if (!map.containsKey(t.task.id)) map[t.task.id] = t
            
            tasks = map.values.sortedWith(compareBy { it.task.status == "Done" })

        } catch (e: Exception) {
            Log.e(tag, "Error in onDataSetChanged: ${e.message}", e)
            tasks = emptyList()
        }
    }

    override fun onDestroy() {
        tasks = emptyList()
    }

    override fun getCount(): Int {
        return try {
            tasks.size
        } catch (e: Exception) {
            Log.e(tag, "Error in getCount: ${e.message}", e)
            0
        }
    }

    override fun getViewAt(position: Int): RemoteViews {
        try {
            if (position < 0 || position >= tasks.size) {
                 Log.e(tag, "Invalid position in getViewAt: $position, tasks size: ${tasks.size}")
                 return RemoteViews(context.packageName, R.layout.widget_task_item).apply {
                     setTextViewText(R.id.task_title, "Error loading task")
                 }
            }
            val taskItem = tasks[position]
            val task = taskItem.task
            val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
            rv.setTextViewText(R.id.task_title, task.taskName)

            val iconRes = if (task.status == "Done") R.drawable.ic_widget_checkbox_checked else R.drawable.ic_widget_checkbox_unchecked
            rv.setImageViewResource(R.id.task_check, iconRes)

            var isDueOrOverdue = false
            if (task.status != "Done" && task.dueEndDate != null) {
                try {
                    val dueDateString = task.dueEndDate.split('T')[0]
                    val dueDate = LocalDate.parse(dueDateString)
                    val today = LocalDate.now()
                    isDueOrOverdue = !dueDate.isAfter(today)
                } catch (e: DateTimeParseException) {
                    Log.e(tag, "Error parsing dueEndDate for task ${task.id}: ${task.dueEndDate}", e)
                }
            }

            if (task.status == "Done") {
                rv.setTextColor(R.id.task_title, Color.GRAY)
                rv.setInt(R.id.task_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
                rv.setFloat(R.id.task_check, "setAlpha", 0.4f)
            } else {
                rv.setInt(R.id.task_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
                if (isDueOrOverdue) {
                    rv.setTextColor(R.id.task_title, Color.RED)
                } else {
                    rv.setTextColor(R.id.task_title, context.getColor(R.color.widget_text_color))
                }
                rv.setInt(R.id.task_check, "setColorFilter", 0) // Clear any color filter
                rv.setFloat(R.id.task_check, "setAlpha", 1.0f) // Ensure full opacity
            }

            val intent = Intent().apply {
                action = TaskWidgetReceiver.ACTION_TOGGLE_TASK_STATUS
                putExtra(TaskWidgetReceiver.EXTRA_TASK_ID, task.id)
                putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, task.status != "Done")
            }
            rv.setOnClickFillInIntent(R.id.task_check, intent)

            return rv
        } catch (e: Exception) {
            Log.e(tag, "Error in getViewAt position $position: ${e.message}", e)
            return RemoteViews(context.packageName, R.layout.widget_task_item).apply {
                setTextViewText(R.id.task_title, "Error")
            }
        }
    }

    override fun getLoadingView(): RemoteViews? {
        return null
    }

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
         try {
            return tasks.getOrNull(position)?.task?.id?.hashCode()?.toLong() ?: position.toLong()
        } catch (e: Exception) {
            Log.e(tag, "Error in getItemId for position $position: ${e.message}", e)
            return position.toLong()
        }
    }

    override fun hasStableIds(): Boolean = true
}
