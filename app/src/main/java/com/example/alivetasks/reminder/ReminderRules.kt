package com.example.alivetasks.reminder

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.Task
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal const val MAX_REMINDER_RULES = 12

internal data class ReminderRule(
    val first: LocalDate, val last: LocalDate, val time: LocalTime, val mode: String,
    val beforeStartMinutes: Long? = null
) {
    fun within(start: String?, end: String?): ReminderRule? {
        val lower = start.reminderDate()
        val upper = lower?.let { end.reminderDate()?.coerceAtLeast(it) ?: it }
        val from = maxOf(first, lower ?: first)
        val through = minOf(last, upper ?: last)
        return if (from <= through) copy(first = from, last = through) else null
    }

    fun next(after: Long, start: String?, end: String?, zone: ZoneId = ZoneId.systemDefault(),
        startTime: String? = null): Long? {
        if (beforeStartMinutes != null) {
            val day = start.reminderDate() ?: return null
            val clock = startTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.of(9, 0)
            return day.atTime(clock).atZone(zone).minusMinutes(beforeStartMinutes).toInstant().toEpochMilli()
                .takeIf { it > after }
        }
        val (from, through) = within(start, end) ?: return null
        var day = maxOf(from, Instant.ofEpochMilli(after).atZone(zone).toLocalDate())
        if (day > through) return null
        fun timeOn(date: LocalDate) = date.atTime(time).atZone(zone).toInstant().toEpochMilli()
        if (timeOn(day) <= after) {
            if (day >= through) return null
            day = day.plusDays(1)
        }
        return timeOn(day)
    }
}

private fun String?.reminderDate(): LocalDate? = this?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

internal fun shiftReminderRules(json: String?, oldStart: String?, newStart: String?, newEnd: String?): String? {
    if (json == null) return null
    val from = oldStart.reminderDate()
    val to = newStart.reminderDate()
    val delta = if (from != null && to != null) ChronoUnit.DAYS.between(from, to) else 0L
    return encodeReminderRules(decodeReminderRules(json).mapNotNull { rule ->
        if (rule.beforeStartMinutes != null) {
            to?.let { rule.copy(first = it, last = it) }
        } else rule.copy(first = rule.first.plusDays(delta), last = rule.last.plusDays(delta)).within(newStart, newEnd)
    })
}

internal fun decodeReminderRules(json: String?, legacyTime: Long? = null, legacyMode: String = ReminderManager.MODE_NOTIFICATION): List<ReminderRule> {
    if (json == null) {
        val dateTime = legacyTime?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) } ?: return emptyList()
        return listOf(ReminderRule(dateTime.toLocalDate(), dateTime.toLocalDate(), dateTime.toLocalTime(), legacyMode))
    }
    return runCatching {
        val array = JSONArray(json)
        List(minOf(array.length(), MAX_REMINDER_RULES)) { index ->
            val row = array.getJSONObject(index)
            ReminderRule(LocalDate.parse(row.getString("first")), LocalDate.parse(row.getString("last")),
                LocalTime.parse(row.getString("time")), row.getString("mode"),
                row.optLong("beforeStartMinutes").takeIf { it > 0 })
        }
    }.getOrDefault(emptyList())
}

internal fun encodeReminderRules(rules: List<ReminderRule>): String = JSONArray().apply {
    rules.forEach { rule ->
        put(JSONObject().put("first", rule.first.toString()).put("last", rule.last.toString())
            .put("time", rule.time.toString()).put("mode", rule.mode)
            .put("beforeStartMinutes", rule.beforeStartMinutes))
    }
}.toString()

internal fun Task.titleReminderMode(): String? =
    titleReminderMode(reminderRulesJson, reminderTimeMillis, reminderMode, dueStartDate, dueEndDate, startTime)

internal fun Project.titleReminderMode(): String? =
    titleReminderMode(reminderRulesJson, reminderTimeMillis, reminderMode, startDate ?: endDate, endDate, startTime)

private fun titleReminderMode(json: String?, legacyTime: Long?, legacyMode: String, start: String?, end: String?, startTime: String?): String? {
    if (json == null) return legacyMode.takeIf { legacyTime != null }
    val rules = decodeReminderRules(json)
    val now = System.currentTimeMillis()
    return rules.mapNotNull { rule -> rule.next(now, start, end, startTime = startTime)?.let { it to rule.mode } }
        .minByOrNull { it.first }?.second ?: rules.firstOrNull()?.mode
}
