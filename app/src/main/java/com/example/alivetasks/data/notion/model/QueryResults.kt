package com.example.alivetasks.data.notion.model

import androidx.room.Embedded
import androidx.room.ColumnInfo
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task

/**
 * Represents a Plan object along with the name of its related Goal.
 * Used as a return type for DAO queries that join Plans and Goals.
 */
data class PlanWithGoalName(
    @Embedded
    val plan: Plan,

    @ColumnInfo(name = "goalName") // Must match the alias used in the SQL query if different from Goal's goalName
    val goalName: String?
)

/**
 * Represents a Task object along with the name of its related Plan
 * and the name of the Goal associated with that Plan.
 * Used as a return type for DAO queries that join Tasks, Plans, and Goals.
 */
data class TaskWithRelatedNames(
    @Embedded
    val task: Task,

    @ColumnInfo(name = "planName") // Must match the alias used in the SQL query
    val planName: String?,

    @ColumnInfo(name = "goalName") // Must match the alias used in the SQL query
    val goalName: String?
)
