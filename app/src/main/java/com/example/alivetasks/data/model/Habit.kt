package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val streak: Int = 0,
    val maximumStreak: Int = 0,
    val lastCompletionDate: String? = null
    // val createdAt: Long = System.currentTimeMillis(), // Example: uncomment if needed
)
