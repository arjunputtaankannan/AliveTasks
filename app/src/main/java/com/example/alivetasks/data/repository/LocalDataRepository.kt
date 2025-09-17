package com.example.alivetasks.data.repository

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.alivetasks.R
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.PlanWithGoalName
import com.example.alivetasks.data.model.TaskWithRelatedNames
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
class LocalDataRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val goalDao: GoalDao,
    private val planDao: PlanDao,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao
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

    fun observePlansWithGoalName(): Flow<List<PlanWithGoalName>> {
        return planDao.getAllPlansWithGoalName()
    }

    fun observePlans(): Flow<List<Plan>> {
        return planDao.getAllPlans()
    }

    fun observeTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getAllTasksWithRelatedNames()
    }

    fun observeTasksNoDueDateWithRelatedNames(): Flow<List<TaskWithRelatedNames>> {
        return taskDao.observeTasksNoDueDateWithRelatedNames()
    }

    fun observeTodayTasksWithRelatedNames(todayMillis: Long): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getTodayTasksWithRelatedNames(
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis))
        )
    }

    fun observeTasksDueWithRelatedNames(todayMillis: Long): Flow<List<TaskWithRelatedNames>> {
         return taskDao.getTasksDueWithRelatedNames(
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis))
        )
    }

    fun observeUpcomingTasksWithRelatedNames(todayMillis: Long): Flow<List<TaskWithRelatedNames>> {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis))
        return taskDao.getUpcomingTasksWithRelatedNames(todayStr)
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
            habitDao.updateHabit(habit) // lastUpdatedTime removed as it's not in Habit.kt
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
                    // lastUpdatedTime removed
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
                        // lastUpdatedTime removed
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
            val newTask = Task(
                id = UUID.randomUUID().toString(),
                taskName = name,
                taskDescription = description,
                dueStartDate = startDateMillis?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) },
                dueEndDate = endDateMillis?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) },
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
            val currentTask = taskDao.getTaskByIdDirect(taskId) ?: return@withContext
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val updatedTask = currentTask.copy(
                taskName = name,
                taskDescription = description,
                dueStartDate = startDateMillis?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) },
                dueEndDate = endDateMillis?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) },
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
            val task = taskDao.getTaskByIdDirect(taskId)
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
    suspend fun createGoal(goalNameParam: String, goalDescription: String?): Goal {
         return withContext(Dispatchers.IO) {
            val currentTime = getCurrentTimestamp()
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val newGoal = Goal(
                id = UUID.randomUUID().toString(),
                goalName = goalNameParam, // Use goalNameParam for clarity
                // description = goalDescription, // Goal.kt does not have 'description', only 'goalName'
                status = STATUS_IN_PROGRESS, // Added default status as Goal.kt requires it
                createdTime = isoFormatter.format(Date(currentTime)),
                lastEditedTime = isoFormatter.format(Date(currentTime))
            )
            goalDao.insertGoal(newGoal)
            newGoal
        }
    }

    suspend fun updateGoal(goal: Goal) {
        withContext(Dispatchers.IO) {
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            goalDao.updateGoal(
                goal.copy(
                    lastEditedTime = isoFormatter.format(Date(getCurrentTimestamp()))
                )
            )
        }
    }

    suspend fun deleteGoal(goalId: String) {
        withContext(Dispatchers.IO) {
            planDao.deletePlansByGoalId(goalId)
            goalDao.deleteGoalById(goalId)
        }
    }

    // --- Plan Functions (Local DB) ---
    suspend fun createPlan(planNameParam: String, planDescription: String?, goalId: String?): Plan {
        return withContext(Dispatchers.IO) {
            val currentTime = getCurrentTimestamp()
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            val newPlan = Plan(
                id = UUID.randomUUID().toString(),
                planName = planNameParam, // Use planNameParam for clarity
                // description = planDescription, // Plan.kt does not have 'description', only 'planName'
                status = STATUS_IN_PROGRESS, // Added default status as Plan.kt requires it
                goalId = goalId,
                createdTime = isoFormatter.format(Date(currentTime)),
                lastEditedTime = isoFormatter.format(Date(currentTime))
            )
            planDao.insertPlan(newPlan)
            newPlan
        }
    }

    suspend fun updatePlan(plan: Plan) {
         withContext(Dispatchers.IO) {
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            planDao.updatePlan(
                plan.copy(
                    lastEditedTime = isoFormatter.format(Date(getCurrentTimestamp()))
                )
            )
        }
    }

    suspend fun deletePlan(planId: String) {
        withContext(Dispatchers.IO) {
            taskDao.deleteTasksByPlanId(planId) // Ensure TaskDao has this method
            planDao.deletePlanById(planId)
            notifyWidgetDataChanged()
        }
    }
}
