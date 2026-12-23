package com.example.alivetasks.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

/** Converts task and project dates between persisted UTC dates and local display dates. */
object DateUtils {
    private val utcDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val displayDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

    fun getTodayMillis(): Long = Calendar.getInstance().timeInMillis

    fun formatMillisToUTCString(milliseconds: Long?): String? = milliseconds?.let {
        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(utcDateFormatter)
    }

    fun formatMillisToDisplayDate(milliseconds: Long?): String = milliseconds?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(displayDateFormatter)
    } ?: "Not set"

    fun parseUTCStringToMillis(dateString: String?): Long? {
        if (dateString.isNullOrBlank()) return null
        return runCatching {
            LocalDate.parse(dateString, utcDateFormatter)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }
}

/** Parses persisted ISO calendar dates without propagating malformed legacy values. */
internal fun String?.parseLocalDateOrNull(): LocalDate? =
    this?.takeIf(String::isNotBlank)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
