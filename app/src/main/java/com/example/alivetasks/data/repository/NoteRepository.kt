package com.example.alivetasks.data.repository

import android.content.Context
import android.text.format.DateFormat
import androidx.room.withTransaction
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.TaskNoteChange
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.widget.WidgetDataNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val noteDao: NoteDao,
    private val projectDao: ProjectDao,
    private val widgetDataNotifier: WidgetDataNotifier,
    private val database: AppDatabase
) : NotesFeedRepository {
    override fun observeAllNotes(): Flow<List<NoteWithRelatedNames>> = noteDao.getAllNotesWithRelatedNames()

    fun observeRecentNotes(): Flow<List<NoteWithRelatedNames>> = noteDao.getRecentNotesWithRelatedNames()

    fun observeActiveNoteCount(): Flow<Int> = noteDao.observeActiveNoteCount()

    fun observeNotesForProject(projectId: String): Flow<List<NoteWithRelatedNames>> =
        noteDao.getNotesByProjectId(projectId)

    fun observeNotesForTask(taskId: String): Flow<List<NoteWithRelatedNames>> =
        noteDao.getNotesByTaskId(taskId)

    fun searchNotes(query: String): Flow<List<NoteWithRelatedNames>> =
        noteDao.searchNotes(query)

    internal suspend fun saveReminderCallNote(
        sourceId: String, sourceType: String, sourceTitle: String, text: String
    ) =
        withContext(Dispatchers.IO) {
            require(text.isNotBlank())
            val capturedAt = Date()
            val timestamp = "${DateFormat.getMediumDateFormat(context).format(capturedAt)} · " +
                DateFormat.getTimeFormat(context).format(capturedAt)
            val heading = sourceTitle.lineSequence().filter(String::isNotBlank).joinToString(" ").trim()
            val title = if (heading.isBlank()) "Call note" else "Call note · $heading"
            val entry = "### Call note · $timestamp\n$text"
            database.withTransaction {
                val task = sourceId.takeIf { sourceType == "TASK" }
                    ?.let { database.taskDao().getTaskByIdDirect(it) }
                    ?.takeIf { it.deletedAt == null }
                val linkedNotes = task?.let { noteDao.findNotesWithTaskLink(it.id).filter { note -> note.deletedAt == null } }.orEmpty()
                val existing = when (sourceType) {
                    "TASK" -> linkedNotes.singleOrNull()
                    "NOTE" -> noteDao.getNoteByIdDirect(sourceId)?.takeIf { it.deletedAt == null }
                    else -> null
                }
                if (existing != null && !existing.isEncrypted) {
                    val body = existing.content.trimEnd()
                    val appended = if (body.isEmpty()) entry else "$body\n\n$entry"
                    noteDao.updateNote(existing.copy(content = appended, lastEditedTime = System.currentTimeMillis()))
                } else {
                    val projectId = (if (sourceType == "PROJECT") sourceId else task?.projectId)
                        ?.let { projectDao.getProjectByIdDirect(it) }
                        ?.takeIf { it.deletedAt == null }
                        ?.id
                    noteDao.insertNote(Note(title = title, content = entry,
                        projectId = projectId, taskId = task?.id?.takeIf { linkedNotes.isEmpty() }))
                }
            }
            notifyNoteWidgetsChanged()
        }

    suspend fun createNote(
        title: String,
        content: String,
        projectId: String? = null,
        taskId: String? = null,
        colorHex: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = ReminderManager.MODE_NOTIFICATION,
        isEncrypted: Boolean = false
    ): Note {
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = title,
            content = if (isEncrypted) withContext(Dispatchers.IO) {
                VaultCryptoManager.encryptNoteContent(content)
            } else content,
            projectId = projectId,
            taskId = taskId,
            colorHex = colorHex,
            isPinned = false,
            isEncrypted = isEncrypted,
            createdTime = System.currentTimeMillis(),
            lastEditedTime = System.currentTimeMillis(),
            reminderTimeMillis = reminderTimeMillis,
            isMockCall = (reminderMode == ReminderManager.MODE_CALL),
            reminderMode = reminderMode
        )
        withContext(Dispatchers.IO) {
            database.withTransaction {
                note.linkedTaskIds().forEach { noteDao.detachTaskFromOtherNotes(it, note.id) }
                noteDao.insertNote(note)
            }
            syncReminder(note)
            notifyNoteWidgetsChanged()
        }
        return note
    }

    suspend fun updateNote(note: Note, original: Note? = null) = withContext(Dispatchers.IO) {
        val saved = saveNoteAndLinks(note, insertIfMissing = false, original = original)
        syncReminder(saved)
        notifyNoteWidgetsChanged()
    }

    suspend fun upsertNoteDraft(note: Note) = withContext(Dispatchers.IO) {
        val saved = saveNoteAndLinks(note, insertIfMissing = true)
        syncReminder(saved)
        notifyNoteWidgetsChanged()
    }

    private suspend fun syncReminder(note: Note) {
        val trigger = note.reminderTimeMillis
        if (note.deletedAt != null || trigger == null || trigger <= System.currentTimeMillis()) {
            ReminderManager.cancelReminder(context, note.id)
            return
        }
        ReminderManager.scheduleReminder(
            context = context,
            taskId = note.id,
            taskTitle = if (note.isEncrypted) "Locked note" else note.title,
            priority = "Note",
            projectName = note.projectId?.let { projectDao.getProjectByIdDirect(it)?.name },
            description = note.content.takeUnless { note.isEncrypted },
            type = "NOTE",
            reminderMode = note.reminderMode,
            triggerTimeMillis = trigger
        )
    }

    private suspend fun saveNoteAndLinks(
        note: Note, insertIfMissing: Boolean, original: Note? = null
    ): Note = database.withTransaction {
        val existing = noteDao.getNoteByIdDirect(note.id)
        if (existing == null) {
            if (!insertIfMissing) throw NoteChangedException()
        } else if (!existing.canApplyEdit(note, original)) {
            throw NoteChangedException()
        }
        val saved = note.copy(lastEditedTime = System.currentTimeMillis())
        if (saved.deletedAt == null) {
            val previousLinks = existing?.linkedTaskIds().orEmpty()
            (saved.linkedTaskIds() - previousLinks).forEach { noteDao.detachTaskFromOtherNotes(it, saved.id) }
        }
        if (existing == null) noteDao.insertNote(saved) else noteDao.updateNote(saved)
        saved
    }

    suspend fun toggleNotePinned(noteId: String, isPinned: Boolean) = withContext(Dispatchers.IO) {
        noteDao.updatePinStatus(noteId, isPinned, System.currentTimeMillis())
        notifyNoteWidgetsChanged()
    }

    suspend fun deleteNote(noteId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, noteId)
        noteDao.softDeleteNote(noteId, System.currentTimeMillis())
        notifyNoteWidgetsChanged()
    }

    fun observeDeletedNotes(): Flow<List<NoteWithRelatedNames>> = noteDao.getDeletedNotesWithRelatedNames()

    suspend fun restoreNote(noteId: String) = withContext(Dispatchers.IO) {
        val note = database.withTransaction {
            val archived = noteDao.getNoteByIdDirect(noteId) ?: return@withTransaction null
            var restored = archived
            archived.linkedTaskIds().forEach { taskId ->
                if (noteDao.findNotesWithTaskLink(taskId).any { it.id != noteId && it.deletedAt == null }) {
                    restored = restored.withoutTaskLink(taskId)
                }
            }
            if (restored != archived) noteDao.updateNote(restored)
            noteDao.restoreNote(noteId)
            noteDao.getNoteByIdDirect(noteId)
        }
        if (note != null) syncReminder(note)
        notifyNoteWidgetsChanged()
    }

    suspend fun permanentlyDeleteNote(noteId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, noteId)
        noteDao.deleteNoteById(noteId)
        notifyNoteWidgetsChanged()
    }

    suspend fun emptyTrashNotes() = withContext(Dispatchers.IO) {
        noteDao.emptyTrashNotes()
        notifyNoteWidgetsChanged()
    }

    private fun notifyNoteWidgetsChanged() = widgetDataNotifier.refreshNotes()
}

internal class NoteChangedException : IllegalStateException("Note changed while editing")

// A linked task can change without updating lastEditedTime, so compare the complete
// editor snapshot when available. Never let a late write restore an archived note.
internal fun Note.canApplyEdit(edit: Note, original: Note?): Boolean =
    deletedAt == null && edit.deletedAt == null && id == edit.id &&
        if (original != null) this == original else lastEditedTime == edit.lastEditedTime
