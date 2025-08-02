package com.example.alivetasks.data.notion.model

import androidx.room.Embedded
import androidx.room.ColumnInfo
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task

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
