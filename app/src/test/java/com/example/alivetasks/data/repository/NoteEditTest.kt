package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.Note
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteEditTest {
    private val original = Note(title = "Draft", content = "First")
    private val edit = original.copy(content = "Second")

    @Test fun acceptsUnchangedEditorSnapshot() {
        assertTrue(original.canApplyEdit(edit, original))
    }

    @Test fun rejectsConcurrentChangesEvenWithIdenticalTimestamps() {
        assertFalse(original.copy(taskId = "other").canApplyEdit(edit, original))
        assertFalse(original.copy(isEncrypted = true).canApplyEdit(edit, original))
        assertFalse(original.copy(content = "call note").canApplyEdit(edit, original))
    }

    @Test fun staleEditCannotResurrectArchivedNotes() {
        val archived = original.copy(deletedAt = 100L)
        assertFalse(archived.canApplyEdit(edit, original))
        assertFalse(archived.canApplyEdit(edit, null))
    }
}
