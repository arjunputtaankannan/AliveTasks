package com.example.alivetasks.ui.screens.tasks

import java.util.Calendar

object TaskSheetUtils {

    fun formatDisplayTime(timeStr: String?): String? {
        if (timeStr.isNullOrBlank()) return null
        return try {
            val parts = timeStr.split(":")
            val h = parts[0].toInt()
            val m = parts.getOrNull(1)?.toInt() ?: 0
            val ampm = if (h >= 12) "PM" else "AM"
            val h12 = if (h % 12 == 0) 12 else h % 12
            if (m == 0) "$h12 $ampm" else "%d:%02d %s".format(h12, m, ampm)
        } catch (_: Exception) {
            timeStr
        }
    }

    fun addMinutesToTime(timeStr: String, minutesToAdd: Int): String {
        val parts = timeStr.split(":")
        val h = parts[0].toInt()
        val m = parts.getOrNull(1)?.toInt() ?: 0
        val totalMins = (h * 60 + m + minutesToAdd) % (24 * 60)
        val newH = totalMins / 60
        val newM = totalMins % 60
        return "%02d:%02d".format(newH, newM)
    }

    fun computeRelativeReminderMillis(dateMillis: Long?, startTimeStr: String?, offsetMinutes: Int): Long? {
        if (startTimeStr.isNullOrBlank()) return null
        val parts = startTimeStr.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val min = parts.getOrNull(1)?.toIntOrNull() ?: return null

        val cal = Calendar.getInstance()
        val baseMillis = dateMillis ?: cal.timeInMillis
        cal.timeInMillis = baseMillis
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, min)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        return cal.timeInMillis - (offsetMinutes * 60_000L)
    }

    fun computeUntimedReminderMillis(preset: String): Long {
        val now = System.currentTimeMillis()
        return when (preset) {
            "15m" -> now + 15 * 60_000L
            "30m" -> now + 30 * 60_000L
            "1h" -> now + 60 * 60_000L
            "2h" -> now + 120 * 60_000L
            "tonight" -> {
                Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 20)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }.timeInMillis
            }
            "tomorrow" -> {
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            else -> now + 60 * 60_000L
        }
    }

    fun isSameDay(millis1: Long, millis2: Long): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = millis1 }
        val c2 = Calendar.getInstance().apply { timeInMillis = millis2 }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }
}
