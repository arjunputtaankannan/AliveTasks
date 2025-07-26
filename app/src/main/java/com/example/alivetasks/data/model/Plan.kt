package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index // Import Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plans",
    foreignKeys = [ForeignKey(
        entity = Goal::class,
        parentColumns = ["id"],
        childColumns = ["goalId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [ // Add index here
        Index(value = ["goalId"])
    ]
)
data class Plan(
    @PrimaryKey
    val id: String,
    val planName: String,
    val status: String,
    val goalId: String?, // Nullable if a plan can exist without a goal
    val createdTime: String?, // Added field
    val lastEditedTime: String? // Added field
)
