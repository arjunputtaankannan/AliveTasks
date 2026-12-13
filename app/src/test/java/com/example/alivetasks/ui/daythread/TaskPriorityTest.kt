package com.example.alivetasks.ui.daythread

import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskPriorityTest {
    private val unranked = TaskWithRelatedNames(Task(taskName = "A", createdTime = 1L))
    private val low = TaskWithRelatedNames(Task(taskName = "C", priority = "Low", createdTime = 2L))
    private val medium = TaskWithRelatedNames(Task(taskName = "B", priority = "Medium", createdTime = 3L))

    @Test
    fun newTaskHasNoPriorityAndCanBeDistinguishedFromExplicitMedium() {
        assertEquals("No priority", taskPriorityText(unranked.task.priority))
        assertEquals("Medium priority", taskPriorityText(medium.task.priority))
    }

    @Test
    fun everyQueueSortKeepsUnprioritizedTasksLast() {
        val entries = listOf(unranked, low, medium)
        QueueSort.entries.forEach { sort ->
            assertEquals(unranked, entries.sortedWith(queueComparator(sort)).last())
        }
        assertEquals(listOf(medium, low, unranked), entries.sortedWith(queueComparator(QueueSort.Priority)))
    }

    @Test
    fun homeKeepsManualOrderWithinPriorityBuckets() {
        val order = listOf(unranked.task.id, low.task.id, medium.task.id)
        val entries = listOf(medium, unranked, low)
        assertEquals(listOf(low, medium, unranked), entries.sortedWith(dayTaskOrder(order)))
    }
}
