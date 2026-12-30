package com.example.alivetasks.data.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation

data class TaskWithRelatedNames(
    @Embedded
    val task: Task,

    @ColumnInfo(name = "projectName")
    val projectName: String? = null,

    @ColumnInfo(name = "projectColor")
    val projectColor: String? = null,
    val projectEmoji: String? = null
)

data class NoteWithRelatedNames(
    @Embedded
    val note: Note,

    @ColumnInfo(name = "projectName")
    val projectName: String? = null,

    @ColumnInfo(name = "taskName")
    val taskName: String? = null,

    @ColumnInfo(name = "projectColor")
    val projectColor: String? = null,
    val projectEmoji: String? = null
)

data class ProjectWithStats(
    @Embedded
    val project: Project,

    @ColumnInfo(name = "totalTasks")
    val totalTasks: Int = 0,

    @ColumnInfo(name = "completedTasks")
    val completedTasks: Int = 0,

    @ColumnInfo(name = "totalNotes")
    val totalNotes: Int = 0,

    @Relation(parentColumn = "id", entityColumn = "projectId")
    val milestones: List<ProjectMilestone> = emptyList()
)
