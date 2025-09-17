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
import com.example.alivetasks.data.Task // Changed import
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

internal data class TaskDisplayInfo(val taskItem: Task, val sourceType: String) // Changed type

class TaskRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var displayTasks: List<TaskDisplayInfo> = emptyList()
    private val tag = "TaskRemoteViewsFactory"

    override fun onCreate() {
    }

    private fun getPriorityOrder(priority: String?): Int {
        return when (priority) {
            "Must Do" -> 0
            "Should Do" -> 1
            "Nice to Do" -> 2
            "Delegate" -> 3
            "Eliminate" -> 4
            else -> 5
        }
    }

    override fun onDataSetChanged() {
        try {
            val db = AppDatabase.getDatabase(context)
            val dao = db.taskDao()
            val today = LocalDate.now().toString()

            val todayRawTasks = runBlocking { dao.getTodayTasksForWidget(today) } // Renamed
            val dueRawTasks = runBlocking { dao.getTasksDueForWidget(today) }     // Renamed

            val combinedTasksMap = mutableMapOf<String, TaskDisplayInfo>()

            dueRawTasks.forEach {
                combinedTasksMap[it.id] = TaskDisplayInfo(it, "due") // Adjusted access
            }

            todayRawTasks.forEach {
                if (!combinedTasksMap.containsKey(it.id)) {
                    combinedTasksMap[it.id] = TaskDisplayInfo(it, "today") // Adjusted access
                }
            }
            
displayTasks = combinedTasksMap.values.sortedWith(
                compareBy<TaskDisplayInfo> { it.taskItem.status == "Done" } // Adjusted access
                    .thenBy { getPriorityOrder(it.taskItem.priority) } // Adjusted access
            )

        } catch (e: Exception) {
            Log.e(tag, "Error in onDataSetChanged: ${e.message}", e)
            displayTasks = emptyList()
        }
    }

    override fun onDestroy() {
        displayTasks = emptyList()
    }

    override fun getCount(): Int {
        return try {
            displayTasks.size
        } catch (e: Exception) {
            Log.e(tag, "Error in getCount: ${e.message}", e)
            0
        }
    }

    override fun getViewAt(position: Int): RemoteViews {
        try {
            if (position < 0 || position >= displayTasks.size) {
                 Log.e(tag, "Invalid position in getViewAt: $position, tasks size: ${displayTasks.size}")
                 return RemoteViews(context.packageName, R.layout.widget_task_item).apply {
                     setTextViewText(R.id.task_title, "Error loading task")
                 }
            }
            val taskDisplayInfo = displayTasks[position]
            val task = taskDisplayInfo.taskItem // Adjusted access
            val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
            rv.setTextViewText(R.id.task_title, task.taskName)

            val iconRes = if (task.status == "Done") R.drawable.ic_widget_checkbox_checked else R.drawable.ic_widget_checkbox_unchecked
            rv.setImageViewResource(R.id.task_check, iconRes)

            if (task.status == "Done") {
                rv.setTextColor(R.id.task_title, Color.GRAY)
                rv.setInt(R.id.task_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
                rv.setFloat(R.id.task_check, "setAlpha", 0.4f)
                rv.setViewVisibility(R.id.error_icon, View.GONE)
            } else {
                rv.setInt(R.id.task_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
                rv.setTextColor(R.id.task_title, context.getColor(R.color.widget_text_color)) 

                if (taskDisplayInfo.sourceType == "due") {
                    rv.setViewVisibility(R.id.error_icon, View.VISIBLE)
                } else {
                    rv.setViewVisibility(R.id.error_icon, View.GONE)
                }
                rv.setInt(R.id.task_check, "setColorFilter", 0) 
                rv.setFloat(R.id.task_check, "setAlpha", 1.0f) 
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
            return displayTasks.getOrNull(position)?.taskItem?.id?.hashCode()?.toLong() ?: position.toLong() // Adjusted access
        } catch (e: Exception) {
            Log.e(tag, "Error in getItemId for position $position: ${e.message}", e)
            return position.toLong() 
        }
    }

    override fun hasStableIds(): Boolean = true
}
