package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Update
    suspend fun updateProject(project: Project)

    @Delete
    suspend fun deleteProject(project: Project)

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun getProjectById(projectId: String): Flow<Project?>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectByIdDirect(projectId: String): Project?

    @Query("SELECT * FROM projects ORDER BY createdTime DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("SELECT * FROM projects ORDER BY createdTime DESC")
    suspend fun getAllProjectsDirect(): List<Project>

    @Query("""
        SELECT 
            p.*,
            (SELECT COUNT(*) FROM tasks t WHERE t.projectId = p.id AND t.deletedAt IS NULL) AS totalTasks,
            (SELECT COUNT(*) FROM tasks t WHERE t.projectId = p.id AND t.status = 'Done' AND t.deletedAt IS NULL) AS completedTasks,
            (SELECT COUNT(*) FROM notes n WHERE n.projectId = p.id AND n.deletedAt IS NULL) AS totalNotes
        FROM projects p
        ORDER BY p.createdTime DESC
    """)
    fun getAllProjectsWithStats(): Flow<List<ProjectWithStats>>

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()
}
