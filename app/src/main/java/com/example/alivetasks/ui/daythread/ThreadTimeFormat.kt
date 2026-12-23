package com.example.alivetasks.ui.daythread

import androidx.compose.runtime.compositionLocalOf
import java.time.LocalTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val LocalUse24HourTime = compositionLocalOf { true }

internal enum class TimestampStyle { DATE_ONLY, CONTEXTUAL_DATE_TIME, FULL_DATE_TIME }

private val Time24Hour = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val Time12Hour = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

internal fun LocalTime.formatThreadTime(use24HourTime: Boolean): String =
    format(if (use24HourTime) Time24Hour else Time12Hour)

internal fun formatThreadTimestamp(
    value: Long,
    use24HourTime: Boolean,
    style: TimestampStyle
): String = runCatching {
    val local = Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault())
    val datePattern = when (style) {
        TimestampStyle.DATE_ONLY -> "MMM d"
        TimestampStyle.CONTEXTUAL_DATE_TIME -> if (local.year == LocalDate.now().year) "MMM d" else "MMM d yyyy"
        TimestampStyle.FULL_DATE_TIME -> "d MMM yyyy"
    }
    val date = local.format(DateTimeFormatter.ofPattern(datePattern))
    if (style == TimestampStyle.DATE_ONLY) date
    else "$date · ${local.toLocalTime().formatThreadTime(use24HourTime)}"
}.getOrDefault("")

internal fun formatCalendarMinute(minute: Int, use24HourTime: Boolean): String =
    if (minute == 1440 && use24HourTime) "24:00"
    else LocalTime.ofSecondOfDay(minute % 1440 * 60L).formatThreadTime(use24HourTime)
