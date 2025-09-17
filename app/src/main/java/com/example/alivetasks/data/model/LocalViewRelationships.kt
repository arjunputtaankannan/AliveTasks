package com.example.alivetasks.data.model

import androidx.room.ColumnInfo
import androidx.room.Embedded

// These data classes are used for joining data from different tables for UI display.

data class PlanWithGoalName(
    @Embedded
    val plan: Plan,

    @ColumnInfo(name = "goalName")
    val goalName: String?
)

data class TaskWithRelatedNames(
    @Embedded
    val task: Task,

    @ColumnInfo(name = "planName")
    val planName: String?,

    @ColumnInfo(name = "goalName")
    val goalName: String?
)
