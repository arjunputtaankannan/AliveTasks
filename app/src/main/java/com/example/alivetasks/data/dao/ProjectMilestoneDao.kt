package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.alivetasks.data.model.ProjectMilestone
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectMilestoneDao {
    @Query("SELECT id FROM tasks WHERE projectId = :projectId AND deletedAt IS NULL AND status = 'Done'")
    suspend fun completedTaskIds(projectId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(milestone: ProjectMilestone)

    @Update
    suspend fun update(milestone: ProjectMilestone)

    @Query("UPDATE project_milestones SET plannedAt = :date WHERE id = :milestoneId")
    suspend fun setPlannedDate(milestoneId: String, date: String?)

    @Query("SELECT * FROM project_milestones WHERE projectId = :projectId ORDER BY position, plannedAt, title")
    fun observeForProject(projectId: String): Flow<List<ProjectMilestone>>

    @Query("SELECT * FROM project_milestones ORDER BY projectId, position, plannedAt, title")
    fun observeAll(): Flow<List<ProjectMilestone>>

    @Query("SELECT * FROM project_milestones WHERE projectId = :projectId ORDER BY position, plannedAt, title, id")
    suspend fun getForProject(projectId: String): List<ProjectMilestone>

    @Query("SELECT * FROM project_milestones WHERE id = :milestoneId LIMIT 1")
    suspend fun getById(milestoneId: String): ProjectMilestone?

    @Query("DELETE FROM project_milestones WHERE id = :milestoneId")
    suspend fun delete(milestoneId: String)
}
