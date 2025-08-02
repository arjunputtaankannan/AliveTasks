package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
    val status: String,
    val goalId: String?,
    val createdTime: String?,
    val lastEditedTime: String?
)
