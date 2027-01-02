package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("""
        UPDATE projects
        SET templateName = :name, colorHex = :colorHex,
            emoji = CASE WHEN emoji IS NULL OR emoji = :oldEmoji THEN :emoji ELSE emoji END
        WHERE templateName = :oldName
    """)
    suspend fun updateTemplateAppearance(oldName: String, name: String?, colorHex: String?, oldEmoji: String?, emoji: String?)

    @Upsert
    suspend fun upsertBackupProjects(projects: List<Project>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(projects: List<Project>)

    @Update
    suspend fun updateProject(project: Project)

    @Query("""UPDATE projects SET priority = :priority, lastEditedTime = :modified
        WHERE id = :id AND archivedAt IS NULL AND deletedAt IS NULL""")
    suspend fun setPriority(id: String, priority: String, modified: Long): Int

    @Query("""SELECT * FROM projects WHERE archivedAt IS NULL AND deletedAt IS NULL
        AND priority = 'Essential' LIMIT 1""")
    suspend fun essentialProject(): Project?

    @Query("""UPDATE projects SET reminderTimeMillis = :time, reminderMode = :mode,
        reminderRulesJson = :rules, lastEditedTime = :modified
        WHERE id = :id AND archivedAt IS NULL AND deletedAt IS NULL""")
    suspend fun setReminder(id: String, time: Long?, mode: String, rules: String, modified: Long): Int

    @Delete
    suspend fun deleteProject(project: Project)

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun getProjectById(projectId: String): Flow<Project?>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectByIdDirect(projectId: String): Project?

    @Query("SELECT * FROM projects WHERE archivedAt IS NULL AND deletedAt IS NULL ORDER BY createdTime DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("SELECT * FROM projects ORDER BY createdTime DESC")
    suspend fun getAllProjectsDirect(): List<Project>

    @Query("SELECT * FROM projects WHERE deletedAt IS NULL AND archivedAt IS NULL AND (reminderTimeMillis > :now OR reminderRulesJson IS NOT NULL)")
    fun getUpcomingProjectReminders(now: Long): List<Project>

    @Query("""
        SELECT
            p.id, p.name, p.description, p.colorHex, p.iconName,
            p.startDate, p.endDate, p.startTime, p.endTime, p.priority, p.status,
            p.createdTime, p.lastEditedTime, p.isPinned, p.archivedAt, p.deletedAt, p.emoji, p.reminderTimeMillis, p.reminderMode, p.reminderRulesJson, p.templateName,
            (SELECT COUNT(*) FROM tasks t WHERE t.projectId = p.id AND t.deletedAt IS NULL) AS totalTasks,
            (SELECT COUNT(*) FROM tasks t WHERE t.projectId = p.id AND t.status = 'Done' AND t.deletedAt IS NULL) AS completedTasks,
            (SELECT COUNT(*) FROM notes n WHERE n.projectId = p.id AND n.deletedAt IS NULL) AS totalNotes
        FROM projects p
        WHERE p.archivedAt IS NULL AND p.deletedAt IS NULL
        ORDER BY p.createdTime DESC
    """)
    @Transaction
    fun getAllProjectsWithStats(): Flow<List<ProjectWithStats>>

    @Query("""
        SELECT
            p.id, p.name, p.description, p.colorHex, p.iconName,
            p.startDate, p.endDate, p.startTime, p.endTime, p.priority, p.status,
            p.createdTime, p.lastEditedTime, p.isPinned, p.archivedAt, p.deletedAt, p.emoji, p.reminderTimeMillis, p.reminderMode, p.reminderRulesJson, p.templateName,
            (SELECT COUNT(*) FROM tasks t WHERE t.projectId = p.id AND t.deletedAt IS NULL) AS totalTasks,
            (SELECT COUNT(*) FROM tasks t WHERE t.projectId = p.id AND t.status = 'Done' AND t.deletedAt IS NULL) AS completedTasks,
            (SELECT COUNT(*) FROM notes n WHERE n.projectId = p.id AND n.deletedAt IS NULL) AS totalNotes
        FROM projects p
        WHERE p.archivedAt IS NOT NULL AND p.deletedAt IS NULL
        ORDER BY p.archivedAt DESC
    """)
    @Transaction
    fun getArchivedProjectsWithStats(): Flow<List<ProjectWithStats>>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectByIdOnce(projectId: String): Project?

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query(
        """UPDATE projects SET archivedAt = :archivedAt, lastEditedTime = :updatedAt
            WHERE id = :id AND deletedAt IS NULL
            AND ((archivedAt IS NULL AND :archivedAt IS NOT NULL)
                OR (archivedAt IS NOT NULL AND :archivedAt IS NULL))"""
    )
    suspend fun setProjectArchiveState(id: String, archivedAt: Long?, updatedAt: Long): Int

    @Query("SELECT id FROM projects WHERE id IN (:ids)")
    suspend fun getExistingIds(ids: List<String>): List<String>

    @Query("DELETE FROM projects WHERE id IN (:ids)")
    suspend fun deleteProjectsByIds(ids: List<String>)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()
}
