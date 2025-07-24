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

    @Query("SELECT * FROM tasks WHERE id = :taskId") // New direct getter
    suspend fun getTaskByIdDirect(taskId: String): Task? // New direct getter

    @Query("SELECT * FROM tasks WHERE planId = :planId ORDER BY dueStartDate ASC") // Changed dueDate to dueStartDate
    fun getTasksByPlanId(planId: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE dueStartDate = :date ORDER BY dueStartDate ASC") // Changed dueDate to dueStartDate
    fun getTasksByDueDate(date: String): Flow<List<Task>> // Function name remains, but now queries by dueStartDate

    @Query("SELECT * FROM tasks ORDER BY dueStartDate ASC") // Changed dueDate to dueStartDate
    fun getAllTasks(): Flow<List<Task>> // This will likely be replaced by the one below in ViewModel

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
    """) // Changed tasks.dueDate to tasks.dueStartDate
    fun getAllTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>> // New method

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE planId = :planId")
    suspend fun deleteTasksByPlanId(planId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

