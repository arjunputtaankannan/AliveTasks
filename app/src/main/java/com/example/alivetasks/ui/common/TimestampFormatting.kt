package com.example.alivetasks.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.alivetasks.data.model.Task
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

internal fun parseThreadTime(value: String?): LocalTime? =
    value?.trim()?.padStart(5, '0')?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

internal fun LocalTime.formatThreadTime(use24HourTime: Boolean): String =
    format(if (use24HourTime) Time24Hour else Time12Hour)

internal fun shortDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("MMM d"))
}.getOrDefault(value)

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


internal fun Task.scheduleDateTimeLabel(use24HourTime: Boolean): String? {
    val date = listOfNotNull(dueStartDate, dueEndDate).distinct()
        .joinToString(" – ", transform = ::shortDate).takeIf(String::isNotEmpty)
    val start = parseThreadTime(startTime)?.formatThreadTime(use24HourTime)
    val end = parseThreadTime(endTime)?.formatThreadTime(use24HourTime)
    val time = when {
        start != null && end != null -> "$start – $end"
        end != null -> "Ends at $end"
        else -> start
    }
    return listOfNotNull(date, time).joinToString(" · ").takeIf(String::isNotEmpty)
}

internal fun taskDetailTimestamp(value: Long, use24HourTime: Boolean): String =
    formatThreadTimestamp(value, use24HourTime, TimestampStyle.FULL_DATE_TIME)

internal fun shortTimestamp(value: Long): String =
    formatThreadTimestamp(value, use24HourTime = true, TimestampStyle.DATE_ONLY)

@Composable
internal fun collectionTimestamp(value: Long): String = runCatching {
    formatThreadTimestamp(value, LocalUse24HourTime.current, TimestampStyle.CONTEXTUAL_DATE_TIME)
}.getOrDefault("")
