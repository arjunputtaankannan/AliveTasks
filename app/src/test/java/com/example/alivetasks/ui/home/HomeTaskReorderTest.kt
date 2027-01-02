package com.example.alivetasks.ui.home

import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTaskReorderTest {
    private fun row(id: String, done: Boolean = false) = TaskWithRelatedNames(
        Task(id = id, taskName = id, status = if (done) "Done" else "Not started",
            priority = if (id == "essential") TaskPriority.Essential.label else Task.NO_PRIORITY)
    )

    private val finished = listOf(row("one", true), row("two", true))
    private val open = listOf(row("a"), row("b"))

    @Test fun onlyOpenNonEssentialRowsCanStartADrag() {
        assertFalse(row("essential").task.canReorderOnHome("essential"))
        assertFalse(row("essential", true).task.canReorderOnHome("essential"))
        assertFalse(finished.first().task.canReorderOnHome(null))
        assertTrue(open.first().task.canReorderOnHome("essential"))
    }

    @Test fun openEssentialAndFinishedRowsStayInPlaceDuringPreview() {
        val pending = open + row("essential")
        val day = HomeDayContent(finished + pending, pending, finished, emptyList(), emptyList(), essentialId = null)
        val preview = homeTaskRows(finished, pending, day.pinnedEssentialId, listOf("b", "a", "essential"))
        assertEquals(listOf("essential", "one", "two", "b", "a"), preview.map { it.task.id })
    }

    @Test fun completedEssentialStaysFirstDuringAndAfterDrag() {
        val done = finished + row("essential", true)
        val preview = homeTaskRows(done, open, "essential", listOf("b", "a"))
        assertEquals(listOf("essential", "one", "two", "b", "a"), preview.map { it.task.id })
        assertEquals(preview, homeTaskRows(done, open.reversed(), "essential"))
    }

    @Test fun stalePreviewDoesNotHideNewTasksOrReviveFinishedTasks() {
        val preview = homeTaskRows(finished, open, null, listOf("b", "one"))
        assertEquals(listOf("one", "two", "b", "a"), preview.map { it.task.id })
    }
}
