package com.example.alivetasks.data.model

/** True when [date] falls inside the task's inclusive scheduled date range. */
internal fun Task.isScheduledOn(date: String): Boolean =
    !dueStartDate.isNullOrBlank() && dueStartDate <= date && (dueEndDate?.takeIf { it.isNotBlank() } ?: dueStartDate) >= date

/** True when an unfinished task's scheduled range ended before [date]. */
internal fun Task.isOverdueOn(date: String): Boolean =
    status != "Done" && !dueStartDate.isNullOrBlank() && (dueEndDate?.takeIf { it.isNotBlank() } ?: dueStartDate) < date
