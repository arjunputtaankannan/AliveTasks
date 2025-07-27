package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames // Added import
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<Task>)

    @Update
    suspend fun updateTask(task: Task)

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun getTaskById(taskId: String): Flow<Task?>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskByIdDirect(taskId: String): Task?

    @Query("SELECT * FROM tasks WHERE planId = :planId ORDER BY dueStartDate ASC")
    fun getTasksByPlanId(planId: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE dueStartDate = :date ORDER BY dueStartDate ASC")
    fun getTasksByDueDate(date: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY dueStartDate ASC")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY dueStartDate ASC") // New direct getter for all tasks
    suspend fun getAllTasksDirect(): List<Task> // New direct getter for all tasks

    /**
     * Fetches all tasks along with the name of their associated plan and the goal name for that plan.
     * Tasks without a plan (planId is NULL) will still be included,
     * as will plans without a goal (goalId is NULL).
     * In these cases, the respective names (planName, goalName) will be NULL.
     */
    @Query("""
        SELECT 
            tasks.*, 
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks 
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        ORDER BY tasks.dueStartDate ASC 
    """)
    fun getAllTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>>

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE planId = :planId")
    suspend fun deleteTasksByPlanId(planId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("""
        SELECT
            tasks.*,
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' 
          AND tasks.dueStartDate <= :today 
          AND :today <= COALESCE(tasks.dueEndDate, tasks.dueStartDate)
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTodayTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>>

    // Kept the original getTodayTasks for potential other usages, though the one above is more comprehensive for UI.
    @Query("SELECT * FROM tasks WHERE dueStartDate <= :today AND (dueEndDate IS NULL OR dueEndDate >= :today)")
    fun getTodayTasks(today: String): Flow<List<TaskWithRelatedNames>>

    /**
     * Fetches tasks that are due before today and are not marked as 'Done'.
     * 'today' should be a string in 'YYYY-MM-DD' format.
     */
    @Query("""
        SELECT
            tasks.*,
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != ''
          AND (
            (tasks.dueEndDate IS NOT NULL AND tasks.dueEndDate != '' AND tasks.dueEndDate < :today)
            OR
            ((tasks.dueEndDate IS NULL OR tasks.dueEndDate = '') AND tasks.dueStartDate < :today)
          )
          AND tasks.status != 'Done'
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTasksDueWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>>

    /**
     * Fetches tasks that are upcoming (due after today) and are not marked as 'Done'.
     * 'today' should be a string in 'YYYY-MM-DD' format.
     */
    @Query("""
        SELECT
            tasks.*,
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' AND tasks.dueStartDate > :today
          AND tasks.status != 'Done'
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getUpcomingTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>>
}

