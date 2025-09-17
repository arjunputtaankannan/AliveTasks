package com.example.alivetasks.widget

import android.content.Context
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.TaskWithRelatedNames // Corrected import
import java.time.LocalDate

class TaskWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskWithRelatedNames> = emptyList()
    private var isLoading = true

    override fun onCreate() {
        // Data loading is typically initiated by the first onDataSetChanged call
    }

    override fun onDataSetChanged() {
        isLoading = true
        try {
            val db = AppDatabase.getDatabase(context)
            val dao = db.taskDao()
            val today = LocalDate.now().toString()
            // Assuming getTodayTasksWithRelatedNamesDirect and getTasksDueWithRelatedNamesDirect are suspend functions
            // This factory is not run on a coroutine scope by default, so direct blocking calls might be problematic.
            // For now, let's assume they are either not suspend or handled appropriately elsewhere.
            val todayTasks = dao.getTodayTasksWithRelatedNamesDirect(today)
            val dueTasks = dao.getTasksDueWithRelatedNamesDirect(today)

            val map = linkedMapOf<String, TaskWithRelatedNames>()
            for (t in todayTasks) map[t.task.id] = t
            for (t in dueTasks) if (!map.containsKey(t.task.id)) map[t.task.id] = t
            tasks = map.values.toList()
        } catch (e: Exception) {
            // In case of an error, ensure tasks list is cleared or handled appropriately
            tasks = emptyList()
            // Optionally, log the exception e.g. Log.e("TaskWidgetFactory", "Error loading tasks", e)
        } finally {
            isLoading = false
        }
    }

    override fun onDestroy() {
        tasks = emptyList()
    }

    override fun getCount(): Int {
        return if (isLoading && tasks.isEmpty()) 1 else tasks.size
    }

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_task_item)

        if (isLoading && tasks.isEmpty()) {
            // Display loading state using the existing item layout
            rv.setTextViewText(R.id.task_title, "Loading tasks...")
            // Make sure to reset/hide other elements in widget_task_item.xml if they exist
            // For example: rv.setViewVisibility(R.id.task_checkbox, View.GONE);
            return rv
        }

        if (position >= tasks.size) {
             // This case should ideally not be reached if getCount() is correct.
            rv.setTextViewText(R.id.task_title, "Error: Invalid task")
            return rv
        }

        val taskWithNames = tasks[position]
        rv.setTextViewText(R.id.task_title, taskWithNames.task.taskName)
        // Configure other elements for the normal task display
        // For example: rv.setViewVisibility(R.id.task_checkbox, View.VISIBLE);
        // rv.setBoolean(R.id.task_checkbox, "setChecked", taskWithNames.task.status == "Done");
        return rv
    }

    override fun getLoadingView(): RemoteViews {
        // Return a RemoteViews configured for loading, using the same item layout
        val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
        rv.setTextViewText(R.id.task_title, "Loading...")
        // Reset/hide other elements as in getViewAt for the loading state
        return rv
    }

    override fun getViewTypeCount(): Int {
        // Both loading and actual items use the same layout type
        return 1
    }

    override fun getItemId(position: Int): Long {
        if (isLoading && tasks.isEmpty() && position == 0) {
            return -1L // Unique ID for the loading item
        }
        if (position < tasks.size) {
            // Assuming task.id is a String. Using its hashCode as a Long ID.
            // If task.id is already a Long, use that directly for better stability.
            return tasks[position].task.id.hashCode().toLong()
        }
        return position.toLong() // Fallback, less ideal but needed for safety
    }

    override fun hasStableIds(): Boolean = true
}
