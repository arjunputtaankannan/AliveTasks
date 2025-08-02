package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index // Import Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [ForeignKey(
        entity = Plan::class,
        parentColumns = ["id"],
        childColumns = ["planId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [ // Add indices here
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
    val taskDescription: String?, // Added
    val priority: String?        // Added
)
