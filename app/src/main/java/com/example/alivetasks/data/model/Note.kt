package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["taskId"]),
        Index(value = ["isPinned"]),
        Index(value = ["deletedAt"])
    ]
)
data class Note(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val projectId: String? = null,
    val taskId: String? = null,
    /** JSON array of linked task IDs; taskId remains the primary legacy relation. */
    val taskIdsJson: String? = null,
    val colorHex: String? = null,
    val isPinned: Boolean = false,
    val isEncrypted: Boolean = false,
    val createdTime: Long = System.currentTimeMillis(),
    val lastEditedTime: Long = System.currentTimeMillis(),
    val reminderTimeMillis: Long? = null,
    val isMockCall: Boolean = true,
    val reminderMode: String = "NOTIFICATION", // "NOTIFICATION", "ALARM", "CALL"
    val deletedAt: Long? = null,
    val emoji: String? = null,
    val typeName: String? = null
)
