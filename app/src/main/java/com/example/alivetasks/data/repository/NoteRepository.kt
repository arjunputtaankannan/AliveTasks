package com.example.alivetasks.data.repository

import android.content.Context
import android.text.format.DateFormat
import androidx.room.withTransaction
import com.example.alivetasks.data.AppDatabase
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
            content = content,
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
            if (reminderTimeMillis != null) {
                val actualTrigger = if (reminderTimeMillis <= System.currentTimeMillis()) {
                    System.currentTimeMillis() + 2_000L
                } else {
                    reminderTimeMillis
                }
                val projectName = projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
                ReminderManager.scheduleReminder(
                    context = context,
                    taskId = note.id,
                    taskTitle = note.title,
                    priority = "Note",
                    projectName = projectName,
                    description = note.content,
                    type = "NOTE",
                    reminderMode = reminderMode,
                    triggerTimeMillis = actualTrigger
                )
            }
            notifyNoteWidgetsChanged()
        }
        return note
    }

    suspend fun updateNote(note: Note) = withContext(Dispatchers.IO) {
        saveNoteAndLinks(note, insertIfMissing = false)
        if (note.reminderTimeMillis != null) {
            val actualTrigger = if (note.reminderTimeMillis <= System.currentTimeMillis()) {
                System.currentTimeMillis() + 2_000L
            } else {
                note.reminderTimeMillis
            }
            val projectName = note.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = note.id,
                taskTitle = note.title,
                priority = "Note",
                projectName = projectName,
                description = note.content,
                type = "NOTE",
                reminderMode = note.reminderMode,
                triggerTimeMillis = actualTrigger
            )
        } else {
            ReminderManager.cancelReminder(context, note.id)
        }
        notifyNoteWidgetsChanged()
    }

    suspend fun upsertNoteDraft(note: Note) = withContext(Dispatchers.IO) {
        val saved = saveNoteAndLinks(note, insertIfMissing = true)
        if (saved.reminderTimeMillis != null) {
            val projectName = saved.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = saved.id,
                taskTitle = saved.title,
                priority = "Note",
                projectName = projectName,
                description = saved.content,
                type = "NOTE",
                reminderMode = saved.reminderMode,
                triggerTimeMillis = saved.reminderTimeMillis.coerceAtLeast(System.currentTimeMillis() + 2_000L)
            )
        } else ReminderManager.cancelReminder(context, saved.id)
        notifyNoteWidgetsChanged()
    }

    private suspend fun saveNoteAndLinks(note: Note, insertIfMissing: Boolean): Note = database.withTransaction {
        val existing = noteDao.getNoteByIdDirect(note.id)
        check(existing != null || insertIfMissing)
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
    }

    suspend fun toggleNoteEncrypted(noteId: String, isEncrypted: Boolean) = withContext(Dispatchers.IO) {
        noteDao.updateEncryptionStatus(noteId, isEncrypted, System.currentTimeMillis())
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
        if (note != null && note.reminderTimeMillis != null && note.reminderTimeMillis > System.currentTimeMillis()) {
            val projectName = note.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = note.id,
                taskTitle = note.title,
                priority = "Note",
                projectName = projectName,
                description = note.content,
                type = "NOTE",
                reminderMode = note.reminderMode,
                triggerTimeMillis = note.reminderTimeMillis
            )
        }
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
