package com.example.alivetasks.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.alivetasks.di.RepositoryEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskWidgetReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TOGGLE_TASK_STATUS = "com.example.alivetasks.widget.ACTION_TOGGLE_TASK_STATUS"
        const val ACTION_SET_HABIT_CHECK_IN = "com.example.alivetasks.widget.SET_HABIT_CHECK_IN"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_DONE = "extra_is_done"
    }

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SET_HABIT_CHECK_IN) {
            if (!com.example.alivetasks.data.repository.SettingsRepository.dailyRitualsEnabled(context)) return
            val id = intent.getStringExtra(HomeScreenShortcuts.EXTRA_ITEM_ID) ?: return
            val checked = intent.getBooleanExtra(EXTRA_IS_DONE, false)
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = com.example.alivetasks.data.AppDatabase.getDatabase(context).habitDao()
                    val habit = dao.getHabitByIdDirect(id)?.takeIf { it.archivedAt == null } ?: return@launch
                    val today = java.time.LocalDate.now()
                    val plan = com.example.alivetasks.ui.daythread.DayPlan(
                        context.getSharedPreferences("day_thread", Context.MODE_PRIVATE), today)
                    if ((today.toString() in plan.history(habit)) != checked) {
                        EntryPointAccessors.fromApplication(context, RepositoryEntryPoint::class.java)
                            .appRepository().updateHabit(plan.reviseHistory(habit, today))
                    }
                    val manager = android.appwidget.AppWidgetManager.getInstance(context)
                    val ids = NoteWidgetProvider.widgetIds(context, manager)
                    if (ids.isNotEmpty()) manager.notifyAppWidgetViewDataChanged(ids, com.example.alivetasks.R.id.widget_note_list_view)
                } catch (error: Exception) {
                    android.util.Log.e("TaskWidgetReceiver", "Habit check-in failed", error)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        if (intent.action == ACTION_TOGGLE_TASK_STATUS) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
            val isDone = intent.getBooleanExtra(EXTRA_IS_DONE, false)

            val hiltEntryPoint =
                EntryPointAccessors.fromApplication(context, RepositoryEntryPoint::class.java)
            val appRepository = hiltEntryPoint.appRepository()

            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                val newStatus = if (isDone) "Done" else "In progress"
                try {
                    appRepository.updateTaskStatus(taskId, newStatus)
                } catch (e: Exception) {
                    // Ignore
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
