package com.example.alivetasks.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey
    val id: String,
    val goalName: String,
    val description: String? = null,
    val startDate: String? = null, // Added field
    val endDate: String? = null,   // Added field
    val priority: String? = null,  // Added field
    val status: String,
    val createdTime: String?,
    val lastEditedTime: String?
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val streak: Int = 0,
    val maximumStreak: Int = 0,
    val lastCompletionDate: String? = null
)

@Entity(
    tableName = "plans",
    foreignKeys = [ForeignKey(
        entity = Goal::class,
        parentColumns = ["id"],
        childColumns = ["goalId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index(value = ["goalId"])
    ]
)
data class Plan(
    @PrimaryKey
    val id: String,
    val planName: String,
    val description: String? = null,
    val startDate: String? = null, // Added field
    val endDate: String? = null,   // Added field
    val priority: String? = null,  // Added field
    val status: String,
    val goalId: String?,
    val createdTime: String?,
    val lastEditedTime: String?,
    val goalName: String? = null
)

@Entity(
    tableName = "tasks",
    foreignKeys = [ForeignKey(
        entity = Plan::class,
        parentColumns = ["id"],
        childColumns = ["planId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index(value = ["planId"]),
        Index(value = ["dueStartDate"]),
        Index(value = ["dueEndDate"])
    ]
)
data class Task(
    @PrimaryKey
    val id: String,
    val taskName: String,
    val status: String,
    val dueStartDate: String?,
    val dueEndDate: String?,
    val planId: String?,
    val createdTime: String?,
    val lastEditedTime: String?,
    val taskDescription: String?,
    val priority: String?,
    val planName: String? = null,
    val goalName: String? = null
)
