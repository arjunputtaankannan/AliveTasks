package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.alivetasks.data.model.ProjectAttachment
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectAttachmentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: ProjectAttachment)

    @Query("SELECT * FROM project_attachments WHERE projectId = :projectId ORDER BY addedAt DESC")
    fun observeForProject(projectId: String): Flow<List<ProjectAttachment>>

    @Query("SELECT * FROM project_attachments WHERE projectId = :projectId ORDER BY addedAt DESC")
    suspend fun getForProject(projectId: String): List<ProjectAttachment>

    @Query("DELETE FROM project_attachments WHERE id = :attachmentId")
    suspend fun delete(attachmentId: String)
}
