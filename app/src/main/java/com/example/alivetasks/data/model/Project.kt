package com.example.alivetasks.data.model

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String? = null,
    val colorHex: String? = null,
    val iconName: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val priority: String? = "MEDIUM",
    val status: String = "IN_PROGRESS",
    val createdTime: Long = System.currentTimeMillis(),
    val lastEditedTime: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val isPinned: Boolean = false,
    val archivedAt: Long? = null,
    val deletedAt: Long? = null,
    val emoji: String? = null,
    val reminderTimeMillis: Long? = null,
    @ColumnInfo(defaultValue = "'NOTIFICATION'") val reminderMode: String = "NOTIFICATION",
    val reminderRulesJson: String? = null,
    val templateName: String? = null
)

internal val Project.isEssential: Boolean
    get() = archivedAt == null && deletedAt == null && TaskPriority.from(priority) == TaskPriority.Essential

fun Project.formatSchedule(): String? {
    if (startDate.isNullOrBlank() && endDate.isNullOrBlank() && startTime.isNullOrBlank() && endTime.isNullOrBlank()) {
        return null
    }

    fun parseAndFormat(isoDate: String?): String? {
        if (isoDate.isNullOrBlank()) return null
        return try {
            val inSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val outSdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }
            inSdf.parse(isoDate)?.let { outSdf.format(it) }
        } catch (_: Exception) {
            isoDate
        }
    }

    val startDisplay = parseAndFormat(startDate)
    val endDisplay = parseAndFormat(endDate)

    return when {
        startDate != null && endDate != null && startDate == endDate -> {
            val timePart = when {
                startTime != null && endTime != null -> " • $startTime – $endTime"
                startTime != null -> " • $startTime"
                else -> ""
            }
            "$startDisplay$timePart"
        }
        startDate != null && endDate != null -> {
            val sTime = if (startTime != null) " $startTime" else ""
            val eTime = if (endTime != null) " $endTime" else ""
            "$startDisplay$sTime – $endDisplay$eTime"
        }
        startDate != null -> {
            val sTime = if (startTime != null) " • $startTime" else ""
            "From $startDisplay$sTime"
        }
        endDate != null -> {
            val eTime = if (endTime != null) " • $endTime" else ""
            "Until $endDisplay$eTime"
        }
        startTime != null && endTime != null -> "$startTime – $endTime"
        startTime != null -> "Starts at $startTime"
        else -> null
    }
}
