package com.example.alivetasks.ui.daythread

import com.example.alivetasks.data.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduledTaskMinutesTest {
    private val date = LocalDate.of(2026, 11, 29)

    @Test
    fun returnsMinutesForAnExplicitRange() {
        val task = Task(taskName = "Review", dueStartDate = date.toString(), startTime = "14:15", endTime = "15:05")
        assertEquals(50, scheduledTaskMinutes(task))
        assertEquals(50, scheduledTaskMinutes(task, date))
        assertNull(scheduledTaskMinutes(task.copy(endTime = null)))
        assertNull(scheduledTaskMinutes(task.copy(endTime = "13:00")))
    }

    @Test
    fun keepsFullEstimateButAllocatesOnlyEachDaysPortion() {
        val nextDay = date.plusDays(1)
        val task = Task(taskName = "Overnight export", dueStartDate = date.toString(),
            dueEndDate = nextDay.toString(), startTime = "23:45", endTime = "00:30")
        assertEquals(45, scheduledTaskMinutes(task))
        assertEquals(15, scheduledTaskMinutes(task, date))
        assertEquals(30, scheduledTaskMinutes(task, nextDay))
        assertNull(scheduledTaskMinutes(task, nextDay.plusDays(1)))
    }
}
