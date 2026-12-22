package com.example.alivetasks.util

import com.example.alivetasks.data.model.Subtask
import com.example.alivetasks.data.model.SubtaskHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar

object RecurrenceHelper {

    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKDAYS = "WEEKDAYS"
    const val WEEKLY = "WEEKLY"
    const val BIWEEKLY = "BIWEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"

    val ALL_RULES = listOf(
        NONE to "Does not repeat",
        DAILY to "Daily",
        WEEKDAYS to "Every Weekday (Mon–Fri)",
        WEEKLY to "Weekly",
        BIWEEKLY to "Every 2 Weeks",
        MONTHLY to "Monthly",
        YEARLY to "Yearly"
    )

    fun getLabel(rule: String?): String {
        return ALL_RULES.find { it.first == rule }?.second ?: "Does not repeat"
    }

    fun getShortLabel(rule: String?): String? {
        return when (rule) {
            DAILY -> "Daily"
            WEEKDAYS -> "Weekdays"
            WEEKLY -> "Weekly"
            BIWEEKLY -> "Every 2w"
            MONTHLY -> "Monthly"
            YEARLY -> "Yearly"
            else -> null
        }
    }

    /**
     * Computes the next start date and end date based on the recurrence rule.
     * Preserves duration between start and end date if multi-day.
     * Advances from max(currentStartDate, today) so overdue recurring tasks roll forward properly.
     */
    fun computeNextDates(
        currentStartDate: String?,
        currentEndDate: String?,
        rule: String?
    ): Pair<String, String?> {
        val today = LocalDate.now()
        val baseDate = if (!currentStartDate.isNullOrBlank()) {
            try {
                val parsed = LocalDate.parse(currentStartDate)
                if (parsed.isBefore(today)) today else parsed
            } catch (_: Exception) {
                today
            }
        } else {
            today
        }

        val nextStart = when (rule) {
            DAILY -> baseDate.plusDays(1)
            WEEKDAYS -> {
                var next = baseDate.plusDays(1)
                while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                    next = next.plusDays(1)
                }
                next
            }
            WEEKLY -> baseDate.plusWeeks(1)
            BIWEEKLY -> baseDate.plusWeeks(2)
            MONTHLY -> baseDate.plusMonths(1)
            YEARLY -> baseDate.plusYears(1)
            else -> baseDate.plusDays(1)
        }

        val nextStartStr = nextStart.format(DateTimeFormatter.ISO_LOCAL_DATE)

        // Calculate next end date preserving multi-day difference if end date exists
        val nextEndStr = if (!currentStartDate.isNullOrBlank() && !currentEndDate.isNullOrBlank()) {
            try {
                val startParsed = LocalDate.parse(currentStartDate)
                val endParsed = LocalDate.parse(currentEndDate)
                val durationDays = ChronoUnit.DAYS.between(startParsed, endParsed)
                if (durationDays > 0) {
                    nextStart.plusDays(durationDays).format(DateTimeFormatter.ISO_LOCAL_DATE)
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        return Pair(nextStartStr, nextEndStr)
    }

    /** Advances one recurrence from the task's scheduled date, independent of today's date. */
    fun nextDatesFromScheduledDate(
        currentStartDate: String?,
        currentEndDate: String?,
        rule: String?
    ): Pair<String, String?> {
        val start = currentStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        val next = when (rule) {
            DAILY -> start.plusDays(1)
            WEEKDAYS -> {
                var date = start.plusDays(1)
                while (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) date = date.plusDays(1)
                date
            }
            WEEKLY -> start.plusWeeks(1)
            BIWEEKLY -> start.plusWeeks(2)
            MONTHLY -> start.plusMonths(1)
            YEARLY -> start.plusYears(1)
            else -> start.plusDays(1)
        }
        val duration = if (currentStartDate != null && currentEndDate != null) {
            runCatching { ChronoUnit.DAYS.between(LocalDate.parse(currentStartDate), LocalDate.parse(currentEndDate)) }.getOrNull()
        } else null
        return next.toString() to duration?.takeIf { it > 0 }?.let { next.plusDays(it).toString() }
    }

    /**
     * Shifts reminder timestamp to align with the new start date.
     */
    fun computeNextReminder(
        currentReminderMillis: Long?,
        oldStartDate: String?,
        newStartDate: String?
    ): Long? {
        if (currentReminderMillis == null || oldStartDate.isNullOrBlank() || newStartDate.isNullOrBlank()) {
            return null
        }
        return try {
            val oldDate = LocalDate.parse(oldStartDate)
            val newDate = LocalDate.parse(newStartDate)
            val dayDiff = ChronoUnit.DAYS.between(oldDate, newDate)
            currentReminderMillis + (dayDiff * 24 * 60 * 60 * 1000L)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Resets subtasks completion to false for the fresh recurring cycle.
     */
    fun resetSubtasks(subtasksJson: String?): String? {
        if (subtasksJson.isNullOrBlank()) return subtasksJson
        val subtasks = SubtaskHelper.parseJson(subtasksJson)
        val resetList = subtasks.map { it.copy(isDone = false) }
        return SubtaskHelper.toJson(resetList)
    }
}
