package com.example.alivetasks.util

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskPriority
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.Locale

data class ParsedTaskResult(
    val cleanTitle: String,
    val dueDate: String?,
    val priority: String?,
    val projectId: String?,
    val dateBadge: String?,
    val priorityBadge: String?,
    val projectBadge: String?,
    val reminderTimeMillis: Long? = null,
    val reminderBadge: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val timeBadge: String? = null,
    val recurrenceRule: String? = null,
    val recurrenceBadge: String? = null
)

object TaskNaturalLanguageParser {

    fun parse(input: String, projects: List<Project>): ParsedTaskResult {
        if (input.isBlank()) {
            return ParsedTaskResult(
                cleanTitle = "",
                dueDate = null,
                priority = null,
                projectId = null,
                dateBadge = null,
                priorityBadge = null,
                projectBadge = null,
                reminderTimeMillis = null,
                reminderBadge = null
            )
        }

        var workingText = input
        val today = LocalDate.now()
        val dateBadgeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        var detectedDate: LocalDate? = null
        var dateBadge: String? = null

        // 1. Parse Project tag (#project)
        var detectedProjectId: String? = null
        var projectBadge: String? = null
        val hashtagRegex = Regex("""#(\w+)""")
        val hashtagMatch = hashtagRegex.find(workingText)
        if (hashtagMatch != null) {
            val tag = hashtagMatch.groupValues[1]
            val matchedProject = projects.find { it.name.replace(" ", "").equals(tag, ignoreCase = true) }
                ?: projects.find { it.name.contains(tag, ignoreCase = true) }
            if (matchedProject != null) {
                detectedProjectId = matchedProject.id
                projectBadge = matchedProject.name
                workingText = workingText.replace(hashtagMatch.value, "").trim()
            }
        }

        // 2. Parse Priority: p1 / high / urgent, p2 / med / medium, p3 / low
        var detectedPriority: String? = null
        var priorityBadge: String? = null
        val priorityHighRegex = Regex("""\b(p1|priority 1|!high|high|urgent)\b""", RegexOption.IGNORE_CASE)
        val priorityMedRegex = Regex("""\b(p2|priority 2|!med|!medium|medium|med)\b""", RegexOption.IGNORE_CASE)
        val priorityLowRegex = Regex("""\b(p3|priority 3|!low|low)\b""", RegexOption.IGNORE_CASE)

        if (priorityHighRegex.containsMatchIn(workingText)) {
            detectedPriority = TaskPriority.Essential.label
            priorityBadge = detectedPriority
            workingText = workingText.replace(priorityHighRegex, "").trim()
        } else if (priorityMedRegex.containsMatchIn(workingText)) {
            detectedPriority = TaskPriority.ShouldDo.label
            priorityBadge = detectedPriority
            workingText = workingText.replace(priorityMedRegex, "").trim()
        } else if (priorityLowRegex.containsMatchIn(workingText)) {
            detectedPriority = TaskPriority.NiceToDo.label
            priorityBadge = detectedPriority
            workingText = workingText.replace(priorityLowRegex, "").trim()
        }

        // 3. Parse Reminders / Relative Time (e.g. "in 1 hour", "in 30 mins", "at 5pm")
        var detectedReminderMillis: Long? = null
        var reminderBadge: String? = null

        val inHoursRegex = Regex("""\bin\s+(\d+)\s*(hour|hr|hours|hrs)\b""", RegexOption.IGNORE_CASE)
        val inMinsRegex = Regex("""\bin\s+(\d+)\s*(min|mins|minute|minutes)\b""", RegexOption.IGNORE_CASE)
        val atTimeRegex = Regex("""\bat\s+(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)

        val inHoursMatch = inHoursRegex.find(workingText)
        val inMinsMatch = inMinsRegex.find(workingText)
        val atTimeMatch = atTimeRegex.find(workingText)

        if (inHoursMatch != null) {
            val hrs = inHoursMatch.groupValues[1].toLongOrNull() ?: 1L
            detectedReminderMillis = System.currentTimeMillis() + hrs * 3600_000L
            reminderBadge = "In $hrs hr"
            workingText = workingText.replace(inHoursMatch.value, "").trim()
        } else if (inMinsMatch != null) {
            val mins = inMinsMatch.groupValues[1].toLongOrNull() ?: 30L
            detectedReminderMillis = System.currentTimeMillis() + mins * 60_000L
            reminderBadge = "In $mins min"
            workingText = workingText.replace(inMinsMatch.value, "").trim()
        } else if (atTimeMatch != null) {
            val hour = atTimeMatch.groupValues[1].toIntOrNull() ?: 12
            val min = atTimeMatch.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: 0
            val ampm = atTimeMatch.groupValues[3].lowercase(Locale.getDefault())
            val cal = Calendar.getInstance()
            var h = hour % 12
            if (ampm == "pm") h += 12
            cal.set(Calendar.HOUR_OF_DAY, h)
            cal.set(Calendar.MINUTE, min)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            detectedReminderMillis = cal.timeInMillis
            val displayMin = if (min == 0) "" else ":%02d".format(min)
            reminderBadge = "At $hour$displayMin $ampm"
            workingText = workingText.replace(atTimeMatch.value, "").trim()
        }

        // 3b. Parse Schedule Time Blocks (e.g. "09:15-11:15", "9am - 11am", "14:00-15:30")
        var detectedStartTime: String? = null
        var detectedEndTime: String? = null
        var timeBadge: String? = null

        val range24Regex = Regex("""\b(\d{1,2})[:.](\d{2})\s*(?:-|–|to)\s*(\d{1,2})[:.](\d{2})\b""")
        val range12Regex = Regex("""\b(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)\s*(?:-|–|to)\s*(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)

        val match24 = range24Regex.find(workingText)
        val match12 = range12Regex.find(workingText)

        if (match24 != null) {
            val h1 = match24.groupValues[1].toIntOrNull() ?: 9
            val m1 = match24.groupValues[2].toIntOrNull() ?: 0
            val h2 = match24.groupValues[3].toIntOrNull() ?: (h1 + 1)
            val m2 = match24.groupValues[4].toIntOrNull() ?: 0
            detectedStartTime = "%02d:%02d".format(h1, m1)
            detectedEndTime = "%02d:%02d".format(h2, m2)
            timeBadge = "$detectedStartTime–$detectedEndTime"
            workingText = workingText.replace(match24.value, "").trim()
        } else if (match12 != null) {
            val h1Raw = match12.groupValues[1].toIntOrNull() ?: 9
            val m1Raw = match12.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: 0
            val ampm1 = match12.groupValues[3].lowercase(Locale.getDefault())

            val h2Raw = match12.groupValues[4].toIntOrNull() ?: 10
            val m2Raw = match12.groupValues[5].ifEmpty { "0" }.toIntOrNull() ?: 0
            val ampm2 = match12.groupValues[6].lowercase(Locale.getDefault())

            var h1 = h1Raw % 12
            if (ampm1 == "pm") h1 += 12
            var h2 = h2Raw % 12
            if (ampm2 == "pm") h2 += 12

            detectedStartTime = "%02d:%02d".format(h1, m1Raw)
            detectedEndTime = "%02d:%02d".format(h2, m2Raw)
            timeBadge = "$detectedStartTime–$detectedEndTime"
            workingText = workingText.replace(match12.value, "").trim()
        }

        // 4. Parse Dates (relative words)
        val todayRegex = Regex("""\b(today|tonight)\b""", RegexOption.IGNORE_CASE)
        val tomorrowRegex = Regex("""\b(tomorrow|tmrw)\b""", RegexOption.IGNORE_CASE)
        val nextWeekRegex = Regex("""\b(next week)\b""", RegexOption.IGNORE_CASE)

        if (todayRegex.containsMatchIn(workingText)) {
            detectedDate = today
            dateBadge = "Today · ${today.format(dateBadgeFormatter)}"
            workingText = workingText.replace(todayRegex, "").trim()
        } else if (tomorrowRegex.containsMatchIn(workingText)) {
            val tomorrow = today.plusDays(1)
            detectedDate = tomorrow
            dateBadge = "Tomorrow · ${tomorrow.format(dateBadgeFormatter)}"
            workingText = workingText.replace(tomorrowRegex, "").trim()
        } else if (nextWeekRegex.containsMatchIn(workingText)) {
            val nextWeek = today.plusDays(7)
            detectedDate = nextWeek
            dateBadge = "Next Week · ${nextWeek.format(dateBadgeFormatter)}"
            workingText = workingText.replace(nextWeekRegex, "").trim()
        } else {
            // Days of the week (e.g. "on monday", "next friday", "friday")
            val daysMap = mapOf(
                "monday" to DayOfWeek.MONDAY,
                "mon" to DayOfWeek.MONDAY,
                "tuesday" to DayOfWeek.TUESDAY,
                "tue" to DayOfWeek.TUESDAY,
                "wednesday" to DayOfWeek.WEDNESDAY,
                "wed" to DayOfWeek.WEDNESDAY,
                "thursday" to DayOfWeek.THURSDAY,
                "thu" to DayOfWeek.THURSDAY,
                "friday" to DayOfWeek.FRIDAY,
                "fri" to DayOfWeek.FRIDAY,
                "saturday" to DayOfWeek.SATURDAY,
                "sat" to DayOfWeek.SATURDAY,
                "sunday" to DayOfWeek.SUNDAY,
                "sun" to DayOfWeek.SUNDAY
            )

            for ((dayStr, dayEnum) in daysMap) {
                val dayRegex = Regex("""\b(next\s+)?$dayStr\b""", RegexOption.IGNORE_CASE)
                if (dayRegex.containsMatchIn(workingText)) {
                    val nextDate = today.with(TemporalAdjusters.next(dayEnum))
                    detectedDate = nextDate
                    val weekday = dayEnum.name.lowercase(Locale.getDefault())
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                    dateBadge = "$weekday · ${nextDate.format(dateBadgeFormatter)}"
                    workingText = workingText.replace(dayRegex, "").trim()
                    break
                }
            }
        }

        // 5. Parse Recurrence (daily, weekly, weekdays, monthly, yearly, every day, every week)
        var detectedRecurrence: String? = null
        var recurrenceBadge: String? = null

        val dailyRegex = Regex("""\b(daily|every\s+day)\b""", RegexOption.IGNORE_CASE)
        val weekdaysRegex = Regex("""\b(every\s+weekday|weekdays)\b""", RegexOption.IGNORE_CASE)
        val biweeklyRegex = Regex("""\b(every\s+2\s+weeks|biweekly)\b""", RegexOption.IGNORE_CASE)
        val weeklyRegex = Regex("""\b(weekly|every\s+week)\b""", RegexOption.IGNORE_CASE)
        val monthlyRegex = Regex("""\b(monthly|every\s+month)\b""", RegexOption.IGNORE_CASE)
        val yearlyRegex = Regex("""\b(yearly|annually|every\s+year)\b""", RegexOption.IGNORE_CASE)

        if (weekdaysRegex.containsMatchIn(workingText)) {
            detectedRecurrence = RecurrenceHelper.WEEKDAYS
            recurrenceBadge = "Weekdays"
            workingText = workingText.replace(weekdaysRegex, "").trim()
        } else if (dailyRegex.containsMatchIn(workingText)) {
            detectedRecurrence = RecurrenceHelper.DAILY
            recurrenceBadge = "Daily"
            workingText = workingText.replace(dailyRegex, "").trim()
        } else if (biweeklyRegex.containsMatchIn(workingText)) {
            detectedRecurrence = RecurrenceHelper.BIWEEKLY
            recurrenceBadge = "Every 2w"
            workingText = workingText.replace(biweeklyRegex, "").trim()
        } else if (weeklyRegex.containsMatchIn(workingText)) {
            detectedRecurrence = RecurrenceHelper.WEEKLY
            recurrenceBadge = "Weekly"
            workingText = workingText.replace(weeklyRegex, "").trim()
        } else if (monthlyRegex.containsMatchIn(workingText)) {
            detectedRecurrence = RecurrenceHelper.MONTHLY
            recurrenceBadge = "Monthly"
            workingText = workingText.replace(monthlyRegex, "").trim()
        } else if (yearlyRegex.containsMatchIn(workingText)) {
            detectedRecurrence = RecurrenceHelper.YEARLY
            recurrenceBadge = "Yearly"
            workingText = workingText.replace(yearlyRegex, "").trim()
        }

        // Clean extra whitespace
        val cleanTitle = workingText.replace(Regex("""\s+"""), " ").trim()

        return ParsedTaskResult(
            cleanTitle = cleanTitle.ifBlank { input.trim() },
            dueDate = detectedDate?.toString(),
            priority = detectedPriority,
            projectId = detectedProjectId,
            dateBadge = dateBadge,
            priorityBadge = priorityBadge,
            projectBadge = projectBadge,
            reminderTimeMillis = detectedReminderMillis,
            reminderBadge = reminderBadge,
            startTime = detectedStartTime,
            endTime = detectedEndTime,
            timeBadge = timeBadge,
            recurrenceRule = detectedRecurrence,
            recurrenceBadge = recurrenceBadge
        )
    }
}
