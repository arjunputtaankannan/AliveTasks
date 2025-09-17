package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.RoomWarnings
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames // Updated import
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

    @Query("SELECT * FROM tasks ORDER BY dueStartDate ASC")
    suspend fun getAllTasksDirect(): List<Task>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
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

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT tasks.*, plans.planName AS planName, goals.goalName AS goalName FROM tasks LEFT JOIN plans ON tasks.planId = plans.id LEFT JOIN goals ON plans.goalId = goals.id WHERE tasks.dueStartDate IS NULL OR tasks.dueStartDate = '' ORDER BY tasks.createdTime DESC") // Corrected to createdTime
    fun observeTasksNoDueDateWithRelatedNames(): Flow<List<TaskWithRelatedNames>>

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE planId = :planId")
    suspend fun deleteTasksByPlanId(planId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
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

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT tasks.*, plans.planName AS planName, goals.goalName AS goalName FROM tasks LEFT JOIN plans ON tasks.planId = plans.id LEFT JOIN goals ON plans.goalId = goals.id WHERE dueStartDate <= :today AND (dueEndDate IS NULL OR dueEndDate >= :today)")
    fun getTodayTasks(today: String): Flow<List<TaskWithRelatedNames>>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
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

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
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

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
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
    fun getTasksDueWithRelatedNamesDirect(today: String): List<TaskWithRelatedNames>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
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
    fun getTodayTasksWithRelatedNamesDirect(today: String): List<TaskWithRelatedNames>

}

