package com.example.alivetasks.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import java.time.LocalDate

class TaskWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskWithRelatedNames> = emptyList()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val db = AppDatabase.getDatabase(context)
        val dao = db.taskDao()
        val today = LocalDate.now().toString()
        val todayTasks = dao.getTodayTasksWithRelatedNamesDirect(today)
        val dueTasks = dao.getTasksDueWithRelatedNamesDirect(today)

        val map = linkedMapOf<String, TaskWithRelatedNames>()
        for (t in todayTasks) map[t.task.id] = t
        for (t in dueTasks) if (!map.containsKey(t.task.id)) map[t.task.id] = t
        tasks = map.values.toList()
    }

    override fun onDestroy() {
        tasks = emptyList()
    }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val task = tasks[position]
        val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
        rv.setTextViewText(R.id.task_title, task.task.taskName)
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
