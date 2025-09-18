package com.example.alivetasks.data // Changed package

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.alivetasks.R
// Removed old DAO imports, they are in the same package now
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class Repository @Inject constructor( // Changed class name
    @param:ApplicationContext private val context: Context,
    private val goalDao: GoalDao, // Will resolve from the same 'data' package
    private val planDao: PlanDao, // Will resolve from the same 'data' package
    private val taskDao: TaskDao, // Will resolve from the same 'data' package
    private val habitDao: HabitDao // Will resolve from the same 'data' package
) {

    companion object {
        const val ENTITY_HOME = "home"
        const val ENTITY_GOALS = "goals"
        const val ENTITY_PLANS = "plans"
        const val ENTITY_TASKS = "tasks"

        const val PRIORITY_HIGH = "High"
        const val PRIORITY_MEDIUM = "Medium"
        const val PRIORITY_LOW = "Low"
        const val PRIORITY_NONE = "None"

        const val STATUS_TODO = "To-Do"
        const val STATUS_IN_PROGRESS = "In Progress"
        const val STATUS_DONE = "Done"
    }

    private fun getCurrentTimestamp(): Long {
        return System.currentTimeMillis()
    }

    private fun getCurrentDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun getYesterdayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DATE, -1)
        return sdf.format(calendar.time)
    }

    private fun notifyWidgetDataChanged() {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, TaskWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        if (appWidgetIds.isNotEmpty()) {
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)
            for (appWidgetId in appWidgetIds) {
                val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                    action = TaskWidgetProvider.ACTION_RESET_REFRESH_UI
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    component = componentName
                }
                context.sendBroadcast(resetUIIntent)
            }
        }
    }

    // --- Observation Functions (Local DB) ---
    fun observeGoals(): Flow<List<Goal>> {
        return goalDao.getAllGoals()
    }

    fun observePlansWithGoalName(): Flow<List<Plan>> {
        return planDao.getAllPlansWithGoalName()
    }

    fun observePlans(): Flow<List<Plan>> {
        return planDao.getAllPlans()
    }

    fun observeAllTasks(): Flow<List<Task>> {
        return taskDao.observeAllTasks()
    }

    fun observeTasksNoDueDate(): Flow<List<Task>> {
        return taskDao.observeTasksNoDueDate()
    }

    fun observeTodayTasks(todayMillis: Long): Flow<List<Task>> {
        return taskDao.observeTodayTasks(
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis))
        )
    }

    fun observeTasksDue(todayMillis: Long): Flow<List<Task>> {
         return taskDao.observeTasksDue(
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis))
        )
    }

    fun observeUpcomingTasks(todayMillis: Long): Flow<List<Task>> {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis))
        return taskDao.observeUpcomingTasks(todayStr)
    }

    // --- Habit Functions (Local DB) ---
    fun observeHabits(): Flow<List<Habit>> {
        return habitDao.getAllHabits()
    }

    suspend fun insertHabit(habitName: String) {
        withContext(Dispatchers.IO) {
            val newHabit = Habit(
                id = UUID.randomUUID().toString(),
                name = habitName,
                streak = 0,
                maximumStreak = 0,
                lastCompletionDate = null
            )
            habitDao.insertHabit(newHabit)
        }
    }

    suspend fun updateHabit(habit: Habit) {
        withContext(Dispatchers.IO) {
            habitDao.updateHabit(habit)
        }
    }

    suspend fun deleteHabit(habit: Habit) {
        withContext(Dispatchers.IO) {
            habitDao.deleteHabit(habit)
        }
    }

    suspend fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) {
        withContext(Dispatchers.IO) {
            val habit = habitDao.getHabitByIdDirect(habitId) ?: return@withContext
            val today = getCurrentDateString()
            val yesterday = getYesterdayDateString()

            val updatedHabit = if (isDone) {
                if (habit.lastCompletionDate == today) {
                    return@withContext
                }
                val newStreak = if (habit.lastCompletionDate == yesterday) habit.streak + 1 else 1
                val newMaximumStreak = if (newStreak > habit.maximumStreak) newStreak else habit.maximumStreak
                habit.copy(
                    streak = newStreak,
                    maximumStreak = newMaximumStreak,
                    lastCompletionDate = today
                )
            } else {
                if (habit.lastCompletionDate == today) {
                    val (revertedStreak, revertedLastCompletionDate) = if (habit.streak > 1 && habitDao.getHabitByIdDirect(habitId)?.lastCompletionDate == yesterday) {
                        Pair(habit.streak -1, yesterday)
                    } else {
                        Pair(0, null)
                    }
                    habit.copy(
                        streak = revertedStreak,
                        lastCompletionDate = revertedLastCompletionDate
                    )
                } else {
                    return@withContext
                }
            }
            habitDao.updateHabit(updatedHabit)
        }
    }

    // --- Task Functions (Local DB) ---
    suspend fun createTask(name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, planId: String?, status: String, priority: String?): Task {
        return withContext(Dispatchers.IO) {
            val currentTime = getCurrentTimestamp()
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val newTask = Task(
                id = UUID.randomUUID().toString(),
                taskName = name,
                taskDescription = description,
                dueStartDate = startDateMillis?.let { dateFormatter.format(Date(it)) },
                dueEndDate = endDateMillis?.let { dateFormatter.format(Date(it)) },
                planId = planId,
                status = status,
                priority = priority,
                createdTime = isoFormatter.format(Date(currentTime)),
                lastEditedTime = isoFormatter.format(Date(currentTime))
            )
            taskDao.insertTask(newTask)
            notifyWidgetDataChanged()
            newTask
        }
    }

    suspend fun updateTask(
        taskId: String, name: String, description: String?,
        startDateMillis: Long?, endDateMillis: Long?, planId: String?,
        statusValue: String, priorityValue: String?
    ) {
        withContext(Dispatchers.IO) {
            val currentTask = taskDao.getTaskById(taskId) ?: return@withContext
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val updatedTask = currentTask.copy(
                taskName = name,
                taskDescription = description,
                dueStartDate = startDateMillis?.let { dateFormatter.format(Date(it)) },
                dueEndDate = endDateMillis?.let { dateFormatter.format(Date(it)) },
                planId = planId,
                status = statusValue,
                priority = priorityValue,
                lastEditedTime = isoFormatter.format(Date(getCurrentTimestamp()))
            )
            taskDao.updateTask(updatedTask)
            notifyWidgetDataChanged()
        }
    }

    suspend fun updateTaskStatus(taskId: String, newStatus: String) {
        withContext(Dispatchers.IO) {
            val task = taskDao.getTaskById(taskId)
            if (task != null) {
                val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                val updatedTask = task.copy(
                    status = newStatus,
                    lastEditedTime = isoFormatter.format(Date(getCurrentTimestamp()))
                )
                taskDao.updateTask(updatedTask)
                notifyWidgetDataChanged()
            }
        }
    }

    suspend fun deleteTask(taskId: String) {
        withContext(Dispatchers.IO) {
            taskDao.deleteTaskById(taskId)
            notifyWidgetDataChanged()
        }
    }

    // --- Goal Functions (Local DB) ---
    suspend fun createGoal(name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, priority: String?, status: String): Goal {
         return withContext(Dispatchers.IO) {
            val currentTime = getCurrentTimestamp()
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val newGoal = Goal(
                id = UUID.randomUUID().toString(),
                goalName = name,
                description = description,
                startDate = startDateMillis?.let { dateFormatter.format(Date(it)) },
                endDate = endDateMillis?.let { dateFormatter.format(Date(it)) },
                priority = priority,
                status = status,
                createdTime = isoFormatter.format(Date(currentTime)),
                lastEditedTime = isoFormatter.format(Date(currentTime))
            )
            goalDao.insertGoal(newGoal)
            newGoal
        }
    }

    suspend fun updateGoal(goalId: String, name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, priority: String?, status: String) {
        withContext(Dispatchers.IO) {
            val currentGoal = goalDao.getGoalByIdDirect(goalId) ?: return@withContext // Or handle error
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val updatedGoal = currentGoal.copy(
                goalName = name,
                description = description,
                startDate = startDateMillis?.let { dateFormatter.format(Date(it)) },
                endDate = endDateMillis?.let { dateFormatter.format(Date(it)) },
                priority = priority,
                status = status,
                lastEditedTime = isoFormatter.format(Date(getCurrentTimestamp()))
            )
            goalDao.updateGoal(updatedGoal)
        }
    }

    suspend fun deleteGoal(goalId: String) {
        withContext(Dispatchers.IO) {
            planDao.deletePlansByGoalId(goalId)
            goalDao.deleteGoalById(goalId)
        }
    }

    // --- Plan Functions (Local DB) ---
    suspend fun createPlan(name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, priority: String?, status: String, goalId: String?): Plan {
        return withContext(Dispatchers.IO) {
            val currentTime = getCurrentTimestamp()
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val newPlan = Plan(
                id = UUID.randomUUID().toString(),
                planName = name,
                description = description,
                startDate = startDateMillis?.let { dateFormatter.format(Date(it)) },
                endDate = endDateMillis?.let { dateFormatter.format(Date(it)) },
                priority = priority,
                status = status,
                goalId = goalId,
                createdTime = isoFormatter.format(Date(currentTime)),
                lastEditedTime = isoFormatter.format(Date(currentTime))
            )
            planDao.insertPlan(newPlan)
            newPlan
        }
    }

    suspend fun updatePlan(planId: String, name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, priority: String?, status: String, goalId: String?) {
         withContext(Dispatchers.IO) {
            val currentPlan = planDao.getPlanByIdDirect(planId) ?: return@withContext // Or handle error
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val updatedPlan = currentPlan.copy(
                planName = name,
                description = description,
                startDate = startDateMillis?.let { dateFormatter.format(Date(it)) },
                endDate = endDateMillis?.let { dateFormatter.format(Date(it)) },
                priority = priority,
                status = status,
                goalId = goalId,
                lastEditedTime = isoFormatter.format(Date(getCurrentTimestamp()))
            )
            planDao.updatePlan(updatedPlan)
        }
    }

    suspend fun deletePlan(planId: String) {
        withContext(Dispatchers.IO) {
            taskDao.deleteTasksByPlanId(planId)
            planDao.deletePlanById(planId)
            notifyWidgetDataChanged()
        }
    }
}
