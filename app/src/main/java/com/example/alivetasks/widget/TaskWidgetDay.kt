package com.example.alivetasks.widget

import com.example.alivetasks.data.model.Task
import com.example.alivetasks.util.parseLocalDateOrNull
import java.time.LocalDate

/** Keep an ongoing date range in Today until the last scheduled day has passed. */
internal fun taskWidgetDay(task: Task, today: LocalDate): LocalDate? {
    val start = task.dueStartDate.parseLocalDateOrNull()
    val end = task.dueEndDate.parseLocalDateOrNull()
    if (start == null) return end
    if (end == null || end < start) return start
    return today.coerceIn(start, end)
}
