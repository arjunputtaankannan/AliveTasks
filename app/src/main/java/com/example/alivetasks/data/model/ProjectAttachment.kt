package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "project_attachments",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class ProjectAttachment(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val kind: String,
    val uriOrUrl: String,
    val name: String,
    val sizeBytes: Long? = null,
    val addedAt: Long = System.currentTimeMillis()
)
