package com.example.alivetasks.domain.task

import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskDateRulesTest {
    private val today = "2026-12-30"
    private val task = Task(taskName = "Review", dueStartDate = "2026-12-29", dueEndDate = today)

    @Test fun multiDayTaskIsDueThroughItsLastDay() {
        val items = listOf(TaskWithRelatedNames(task))
        assertEquals(items, TaskCollections.scheduledFor(items, today))
        assertEquals(emptyList<TaskWithRelatedNames>(), TaskCollections.overdue(items, today))
        assertEquals(items, TaskCollections.overdue(items, "2026-12-31"))
    }

    @Test fun blankEndDateMeansOneDay() {
        val items = listOf(TaskWithRelatedNames(task.copy(dueStartDate = today, dueEndDate = "")))
        assertEquals(items, TaskCollections.scheduledFor(items, today))
        assertEquals(emptyList<TaskWithRelatedNames>(), TaskCollections.overdue(items, today))
    }

    @Test fun completedAndUnscheduledTasksAreNeverOverdue() {
        val items = listOf(task.copy(status = "Done"), task.copy(dueStartDate = null, dueEndDate = null))
            .map { TaskWithRelatedNames(it) }
        assertEquals(emptyList<TaskWithRelatedNames>(), TaskCollections.overdue(items, "2027-01-01"))
    }
}
