package com.example.alivetasks.data.dao

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.isEssential
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EssentialProjectsTest {
    private val previous = listOf("a" to "HIGH", "b" to "Essential", "c" to "MEDIUM", "d" to null)
    private val first = Project(id = "a", name = "First", priority = "HIGH", lastEditedTime = 1L)
    private val second = Project(id = "b", name = "Second", priority = "Essential", lastEditedTime = 2L)

    @Test fun upgradeHonorsPinAndDemotesOtherEssentials() {
        assertEquals(mapOf("a" to "Should Do", "b" to "Should Do", "c" to "Essential"),
            upgradedProjectPriorities(previous, "c"))
    }

    @Test fun stalePinFallsBackToNewestEssentialOnly() {
        assertEquals(mapOf("a" to "Essential", "b" to "Should Do"), upgradedProjectPriorities(previous, "missing"))
        assertTrue(upgradedProjectPriorities(previous.drop(2), null).isEmpty())
    }

    @Test fun restoringProjectsCannotReplaceAnotherEssential() {
        val restored = incomingProjectPriorities(listOf(first, second), "local")
        assertTrue(restored.all { it.priority == "Should Do" })
        assertEquals("a", incomingProjectPriorities(listOf(first, second), "a").single { it.isEssential }.id)
    }

    @Test fun newWorkspaceGetsOneEssentialAcrossAllDates() {
        val restored = incomingProjectPriorities(listOf(first.copy(startDate = "2026-01-01"),
            second.copy(startDate = "2027-01-01")), null)
        assertEquals("b", restored.single { it.isEssential }.id)
        assertEquals("Should Do", restored.first().priority)
    }

    @Test fun archivedAndDeletedProjectsCannotClaimHome() {
        val restored = incomingProjectPriorities(listOf(first, second.copy(archivedAt = 5L),
            second.copy(id = "c", deletedAt = 2L)), "b")
        assertEquals("a", restored.single { it.isEssential }.id)
        assertEquals("Essential", restored.first().priority)
    }
}
