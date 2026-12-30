package com.example.alivetasks.ui.notes

import com.example.alivetasks.data.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NoteDraftTest {
    @Test fun taskDraftFollowsTheTaskAcrossProjects() {
        val key = draftKey(null, "first-project", "task")
        assertEquals(key, draftKey(null, "second-project", "task"))
        assertEquals(key, draftKey(null, null, "task"))
        assertNotEquals(key, draftKey(null, "first-project", "another-task"))
    }

    @Test fun editingAndQuickAddKeepSeparateDrafts() {
        val generic = draftKey(null, null, null)
        val project = draftKey(null, "item", null)
        val task = draftKey(null, null, "item")
        val edit = draftKey("item", null, null)
        assertEquals(4, setOf(generic, project, task, edit).size)
        assertEquals(edit, draftKey("item", "project", "task"))
    }

    @Test fun recoveryDetectsChangesThatDoNotAdvanceTheEditTime() {
        val note = Note(title = "Memo", content = "First", taskId = "task")
        val before = note.draftSource()
        assertEquals(before, note.copy().draftSource())
        assertNotEquals(before, note.copy(taskId = null).draftSource())
        assertNotEquals(before, note.copy(taskIdsJson = "[\"task\",\"next\"]").draftSource())
        assertNotEquals(before, note.copy(typeName = "Meeting").draftSource())
        assertNotEquals(before, note.copy(isEncrypted = true).draftSource())
    }

    @Test fun savedDraftRetainsReminderButRemovesClearedLinks() {
        val base = Note(title = "Old", content = "First", isPinned = true, reminderTimeMillis = 1234L,
            projectId = "project", taskId = "task", taskIdsJson = "[\"task\"]")
        val draft = DraftContent("  ", "**Second**", null, null, null, null, emptyList())
        assertEquals(
            base.copy(title = "Untitled", content = "**Second**", projectId = null, taskId = null, taskIdsJson = null),
            draft.toNote(base)
        )
    }
}
