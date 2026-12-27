package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "tasks",
    foreignKeys = [ForeignKey(
        entity = Project::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["dueStartDate"]),
        Index(value = ["dueEndDate"]),
        Index(value = ["deletedAt"])
    ]
)
data class Task(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val taskName: String,
    val taskDescription: String? = null,
    val status: String = "Not started", // "Not started", "In progress", "Done"
    val priority: String = NO_PRIORITY,
    val dueStartDate: String? = null,
    val dueEndDate: String? = null,
    val projectId: String? = null,
    val createdTime: Long = System.currentTimeMillis(),
    val lastEditedTime: Long = System.currentTimeMillis(),
    val subtasksJson: String? = null,
    val reminderTimeMillis: Long? = null,
    val isMockCall: Boolean = true,
    val reminderMode: String = "NOTIFICATION", // "NOTIFICATION", "ALARM", "CALL"
    val startTime: String? = null, // e.g. "09:15"
    val endTime: String? = null,   // e.g. "11:15"
    val rescheduleCount: Int = 0,
    val recurrenceRule: String? = null, // e.g. "DAILY", "WEEKDAYS", "WEEKLY", "BIWEEKLY", "MONTHLY", "YEARLY"
    val recurrenceNextGenerated: Boolean = false,
    val deletedAt: Long? = null,
    val completedAt: Long? = null,
    val emoji: String? = null,
    val reminderRulesJson: String? = null
) {
    companion object {
        const val NO_PRIORITY = "No priority"
    }

    val subtasks: List<Subtask>
        get() = SubtaskHelper.parseJson(subtasksJson)

    val completedSubtasksCount: Int
        get() = subtasks.count { it.isDone }

    val totalSubtasksCount: Int
        get() = subtasks.size
}

data class TaskNoteChange(val previousId: String?, val newId: String?)
