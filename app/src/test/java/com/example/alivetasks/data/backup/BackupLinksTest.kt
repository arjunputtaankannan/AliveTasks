package com.example.alivetasks.data.backup

import com.example.alivetasks.data.model.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupLinksTest {
    private val note = Note(
        title = "Review", content = "Keep me", taskId = "archived",
        taskIdsJson = """["archived","active"]"""
    )

    @Test fun retainsLinksWhenTaskExistsInBackupOrOnDevice() {
        assertEquals(note, note.withRestorableTaskLink(setOf("active", "archived")))
    }

    @Test fun oldBackupWithOmittedTaskCanStillRestoreNoteAndSecondaryLinks() {
        assertEquals(note.copy(taskId = null), note.withRestorableTaskLink(setOf("active")))
    }
}
