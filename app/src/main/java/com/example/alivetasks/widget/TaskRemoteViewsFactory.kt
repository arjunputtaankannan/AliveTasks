package com.example.alivetasks.widget

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.widget.TaskWidgetReceiver
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class TaskRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskWithRelatedNames> = emptyList()
    private val TAG = "TaskRemoteViewsFactory"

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
            tasks = map.values.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onDataSetChanged: ${e.message}", e)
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
            Log.e(TAG, "Error in getCount: ${e.message}", e)
            0
        }
    }

    override fun getViewAt(position: Int): RemoteViews {
        try {
            if (position < 0 || position >= tasks.size) {
                 Log.e(TAG, "Invalid position in getViewAt: $position, tasks size: ${tasks.size}")
                 return RemoteViews(context.packageName, R.layout.widget_task_item).apply {
                     setTextViewText(R.id.task_title, "Error loading task")
                 }
            }
            val taskItem = tasks[position]
            val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
            rv.setTextViewText(R.id.task_title, taskItem.task.taskName)

            val iconRes = if (taskItem.task.status == "Done") R.drawable.ic_widget_checkbox_checked else R.drawable.ic_widget_checkbox_unchecked
            rv.setImageViewResource(R.id.task_check, iconRes)

            val intent = Intent().apply {
                action = TaskWidgetReceiver.ACTION_TOGGLE_TASK_STATUS
                putExtra(TaskWidgetReceiver.EXTRA_TASK_ID, taskItem.task.id)
                putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, taskItem.task.status != "Done")
            }
            rv.setOnClickFillInIntent(R.id.task_check, intent)

            return rv
        } catch (e: Exception) {
            Log.e(TAG, "Error in getViewAt position $position: ${e.message}", e)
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
            Log.e(TAG, "Error in getItemId for position $position: ${e.message}", e)
            return position.toLong()
        }
    }

    override fun hasStableIds(): Boolean = true
}
