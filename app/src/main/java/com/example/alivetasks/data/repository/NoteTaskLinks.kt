package com.example.alivetasks.data.repository

import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.model.Note
import org.json.JSONArray

internal fun Note.linkedTaskIds(): Set<String> = buildSet {
    taskId?.let(::add)
    val ids = JSONArray(taskIdsJson ?: "[]")
    for (index in 0 until ids.length()) {
        ids.optString(index).takeIf(String::isNotBlank)?.let(::add)
    }
}

internal fun Note.withoutTaskLink(task: String): Note {
    val ids = JSONArray(taskIdsJson ?: "[]")
    for (index in ids.length() - 1 downTo 0) {
        if (ids.optString(index) == task) ids.remove(index)
    }
    return copy(taskId = taskId?.takeUnless { it == task }, taskIdsJson = ids.toString())
}

/** Call inside the same Room transaction as the new assignment. */
internal suspend fun NoteDao.detachTaskFromOtherNotes(taskId: String, keepNoteId: String) {
    findNotesWithTaskLink(taskId).forEach { note ->
        if (note.id != keepNoteId) updateNote(note.withoutTaskLink(taskId))
    }
}
