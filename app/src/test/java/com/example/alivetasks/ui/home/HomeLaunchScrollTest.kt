package com.example.alivetasks.ui.home

import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeLaunchScrollTest {
    private val done = TaskWithRelatedNames(Task(id = "done", taskName = "Finished", status = "Done"))
    private val open = TaskWithRelatedNames(Task(id = "open", taskName = "Next", status = "In progress"))
    private val essential = TaskWithRelatedNames(Task(id = "essential", taskName = "Important", priority = "Essential"))

    @Test fun skipsCompletedEssentialAndOtherFinishedTasks() {
        val finished = essential.copy(task = essential.task.copy(status = "Done"))
        val rows = listOf(done, finished, open).pinHomeEssential(finished.task.id)
        assertEquals(4, firstOpenHomeTaskIndex(rows, 5))
    }

    @Test fun openEssentialUsesDisplayedOrderAndMeasuredHeaderCount() {
        val rows = listOf(done, open, essential).pinHomeEssential(essential.task.id)
        assertEquals(2, firstOpenHomeTaskIndex(rows, 5))
        assertEquals(3, firstOpenHomeTaskIndex(rows, 6))
    }

    @Test fun noJumpForEmptyFinishedOrUnmeasuredLists() {
        assertNull(firstOpenHomeTaskIndex(emptyList(), 2))
        assertNull(firstOpenHomeTaskIndex(listOf(done), 3))
        assertNull(firstOpenHomeTaskIndex(listOf(done, open), 1))
    }
}
