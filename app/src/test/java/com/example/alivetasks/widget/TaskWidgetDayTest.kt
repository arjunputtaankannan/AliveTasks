package com.example.alivetasks.widget

import com.example.alivetasks.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TaskWidgetDayTest {
    private val today = LocalDate.of(2026, 12, 30)
    private val task = Task(taskName = "Plan", dueStartDate = "2026-12-29", dueEndDate = "2027-01-02")

    @Test fun rangeOnlyBecomesOverdueAfterItsFinalDay() {
        val start = LocalDate.parse(task.dueStartDate)
        val end = LocalDate.parse(task.dueEndDate)
        assertEquals(start, taskWidgetDay(task, start.minusDays(1)))
        assertEquals(today, taskWidgetDay(task, today))
        assertEquals(end, taskWidgetDay(task, end))
        assertEquals(end, taskWidgetDay(task, end.plusDays(1)))
    }

    @Test fun missingAndInvalidDatesFallBackToTheOtherEndpoint() {
        assertEquals(LocalDate.parse(task.dueEndDate), taskWidgetDay(task.copy(dueStartDate = null), today))
        assertEquals(LocalDate.parse(task.dueStartDate), taskWidgetDay(task.copy(dueEndDate = ""), today))
        assertNull(taskWidgetDay(task.copy(dueStartDate = "invalid", dueEndDate = null), today))
    }
}
