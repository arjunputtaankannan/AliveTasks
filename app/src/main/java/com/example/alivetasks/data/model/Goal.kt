package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey
    val id: String,
    val goalName: String,
    val status: String,
    val createdTime: String?, // Added field
    val lastEditedTime: String? // Added field
)
