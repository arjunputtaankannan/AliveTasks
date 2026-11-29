package com.example.alivetasks.ui.daythread

import androidx.compose.runtime.compositionLocalOf
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val LocalUse24HourTime = compositionLocalOf { true }

private val Time24Hour = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val Time12Hour = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

internal fun LocalTime.formatThreadTime(use24HourTime: Boolean): String =
    format(if (use24HourTime) Time24Hour else Time12Hour)

internal fun formatCalendarMinute(minute: Int, use24HourTime: Boolean): String =
    if (minute == 1440 && use24HourTime) "24:00"
    else LocalTime.ofSecondOfDay(minute % 1440 * 60L).formatThreadTime(use24HourTime)
