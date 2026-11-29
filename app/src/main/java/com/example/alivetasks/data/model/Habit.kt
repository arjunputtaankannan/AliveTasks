package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val streak: Int = 0,
    val maximumStreak: Int = 0,
    val lastCompletionDate: String? = null,
    val archivedAt: Long? = null,
    val emoji: String? = null
)
