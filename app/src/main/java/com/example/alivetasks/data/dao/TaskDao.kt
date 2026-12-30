package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import kotlinx.coroutines.flow.Flow

internal suspend fun TaskDao.normalizeIncomingPriority(task: Task): Task {
    val priority = TaskPriority.from(task.priority)
    val start = task.dueStartDate.orEmpty()
    val end = task.dueEndDate.orEmpty().ifBlank { start }
    val conflicts = priority == TaskPriority.Essential && task.deletedAt == null && start.isNotBlank() &&
        essentialsInRange(task.id, start, end).isNotEmpty()
    return task.copy(priority = (if (conflicts) TaskPriority.ShouldDo else priority).label)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdTime DESC")
    suspend fun getTasksForBackup(): List<Task>

    @Upsert
    suspend fun upsertBackupTask(task: Task)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<Task>)

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun getTaskById(taskId: String): Flow<Task?>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskByIdDirect(taskId: String): Task?

    @Query("SELECT * FROM tasks WHERE recurrenceRule IS NOT NULL AND recurrenceRule != 'NONE' AND recurrenceNextGenerated = 0 AND deletedAt IS NULL")
    suspend fun getRecurringTasksNeedingOccurrence(): List<Task>

    @Query("""
        SELECT id FROM tasks
            WHERE id != :taskId AND deletedAt IS NULL
              AND lower(trim(priority)) IN ('essential', 'high', 'must do', 'today’s essential', 'today''s essential')
              AND dueStartDate != '' AND dueStartDate <= :endDate
              AND COALESCE(NULLIF(dueEndDate, ''), dueStartDate) >= :startDate
    """)
    suspend fun essentialsInRange(taskId: String, startDate: String, endDate: String): List<String>

    @Query("UPDATE tasks SET priority = :priority, lastEditedTime = :editedTime WHERE id IN (:ids)")
    suspend fun updatePriorities(ids: List<String>, priority: String, editedTime: Long)

    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY dueStartDate ASC")
    fun getTasksByProjectId(projectId: String): Flow<List<Task>>

    @Query("""
        SELECT 
            tasks.*, 
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks 
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.projectId = :projectId AND tasks.deletedAt IS NULL
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTasksWithProjectByProjectId(projectId: String): Flow<List<TaskWithRelatedNames>>

    @Query("""
        SELECT 
            tasks.*, 
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks 
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.deletedAt IS NULL
        ORDER BY tasks.createdTime DESC
    """)
    fun getAllTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>>

    @Query("""
        SELECT 
            tasks.*, 
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks 
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.deletedAt IS NULL
        ORDER BY tasks.createdTime DESC
    """)
    fun getAllTasksWithRelatedNamesDirect(): List<TaskWithRelatedNames>

    @Query("""
        SELECT tasks.*, projects.name AS projectName, projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks 
        LEFT JOIN projects ON tasks.projectId = projects.id 
        WHERE (tasks.dueStartDate IS NULL OR tasks.dueStartDate = '') AND tasks.deletedAt IS NULL 
        ORDER BY tasks.createdTime DESC
    """)
    fun observeTasksNoDueDateWithRelatedNames(): Flow<List<TaskWithRelatedNames>>

    @Query("""
        SELECT
            tasks.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' 
          AND tasks.dueStartDate <= :today 
          AND :today <= COALESCE(NULLIF(TRIM(tasks.dueEndDate), ''), tasks.dueStartDate)
          AND tasks.deletedAt IS NULL
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTodayTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>>

    @Query("""
        SELECT
            tasks.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' 
          AND tasks.dueStartDate <= :today 
          AND :today <= COALESCE(NULLIF(TRIM(tasks.dueEndDate), ''), tasks.dueStartDate)
          AND tasks.deletedAt IS NULL
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTodayTasksWithRelatedNamesDirect(today: String): List<TaskWithRelatedNames>

    @Query("""
        SELECT
            tasks.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != ''
          AND (
            (tasks.dueEndDate IS NOT NULL AND tasks.dueEndDate != '' AND tasks.dueEndDate < :today)
            OR
            ((tasks.dueEndDate IS NULL OR tasks.dueEndDate = '') AND tasks.dueStartDate < :today)
          )
          AND tasks.status != 'Done'
          AND tasks.deletedAt IS NULL
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTasksDueWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>>

    @Query("""
        SELECT
            tasks.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != ''
          AND (
            (tasks.dueEndDate IS NOT NULL AND tasks.dueEndDate != '' AND tasks.dueEndDate < :today)
            OR
            ((tasks.dueEndDate IS NULL OR tasks.dueEndDate = '') AND tasks.dueStartDate < :today)
          )
          AND tasks.status != 'Done'
          AND tasks.deletedAt IS NULL
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getTasksDueWithRelatedNamesDirect(today: String): List<TaskWithRelatedNames>

    @Query("""
        SELECT
            tasks.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' AND tasks.dueStartDate > :today
          AND tasks.status != 'Done'
          AND tasks.deletedAt IS NULL
        ORDER BY tasks.dueStartDate ASC
    """)
    fun getUpcomingTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>>

    @Query("""
        SELECT 
            tasks.*, 
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji
        FROM tasks 
        LEFT JOIN projects ON tasks.projectId = projects.id
        WHERE tasks.deletedAt IS NOT NULL
        ORDER BY tasks.deletedAt DESC
    """)
    fun getDeletedTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>>

    @Query("UPDATE tasks SET deletedAt = :deletedAt WHERE id = :taskId")
    suspend fun softDeleteTask(taskId: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET deletedAt = NULL WHERE id = :taskId")
    suspend fun restoreTask(taskId: String)

    @Query("DELETE FROM tasks WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrashTasks()

    @Query("UPDATE tasks SET priority = :priority, lastEditedTime = :editedTime WHERE id = :taskId AND deletedAt IS NULL")
    suspend fun updatePriority(taskId: String, priority: String, editedTime: Long = System.currentTimeMillis()): Int

    @Query("UPDATE tasks SET status = :status, lastEditedTime = :editedTime, completedAt = :completedAt WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: String, status: String, editedTime: Long = System.currentTimeMillis(), completedAt: Long?)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("SELECT id FROM tasks WHERE id IN (:ids)")
    suspend fun getExistingIds(ids: List<String>): List<String>

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteTasksByIds(ids: List<String>)

    @Query("DELETE FROM tasks WHERE projectId = :projectId")
    suspend fun deleteTasksByProjectId(projectId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}
