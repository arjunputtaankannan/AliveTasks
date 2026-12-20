package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "project_milestones",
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
data class ProjectMilestone(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val title: String,
    val plannedAt: String? = null,
    val completedAt: Long? = null,
    val linkedTaskIdsJson: String? = null,
    @ColumnInfo(defaultValue = "0") val autoCompleted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val position: Int = 0
)
