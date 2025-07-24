package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [ForeignKey(
        entity = Plan::class,
        parentColumns = ["id"],
        childColumns = ["planId"],
        onDelete = ForeignKey.CASCADE  // Defines action on deletion of parent Plan
    )]
)
data class Task(
    @PrimaryKey
    val id: String,
    val taskName: String,
    val status: String,
    val dueStartDate: String?, // Renamed from dueDate
    val dueEndDate: String?,   // New field for end date
    val planId: String?,       // Assuming a Task can exist without a Plan initially
    val createdTime: String?, // Added field
    val lastEditedTime: String? // Added field
)
