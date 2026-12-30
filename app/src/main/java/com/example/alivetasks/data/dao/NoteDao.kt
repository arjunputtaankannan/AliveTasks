package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, lastEditedTime DESC")
    suspend fun getNotesForBackup(): List<Note>

    @Query("""
        UPDATE notes
        SET typeName = :name, colorHex = :colorHex,
            emoji = CASE WHEN emoji IS NULL OR emoji = :oldEmoji THEN :emoji ELSE emoji END
        WHERE typeName = :oldName
    """)
    suspend fun updateTemplateAppearance(oldName: String, name: String?, colorHex: String?, oldEmoji: String?, emoji: String?)


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<Note>)

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun getNoteById(noteId: String): Flow<Note?>

    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteByIdDirect(noteId: String): Note?

    @Query("""SELECT * FROM notes
        WHERE taskId = :taskId OR instr(taskIdsJson, '"' || :taskId || '"') > 0""")
    suspend fun findNotesWithTaskLink(taskId: String): List<Note>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.deletedAt IS NULL
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getAllNotesWithRelatedNames(): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.deletedAt IS NULL
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
        LIMIT 4
    """)
    fun getRecentNotesWithRelatedNames(): Flow<List<NoteWithRelatedNames>>

    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt IS NULL")
    fun observeActiveNoteCount(): Flow<Int>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.id = :noteId
        LIMIT 1
    """)
    fun getNoteWithRelatedNamesByIdDirect(noteId: String): NoteWithRelatedNames?

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.deletedAt IS NULL
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getAllNotesWithRelatedNamesDirect(): List<NoteWithRelatedNames>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.projectId = :projectId AND notes.deletedAt IS NULL
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getNotesByProjectId(projectId: String): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE (notes.taskId = :taskId OR instr(notes.taskIdsJson, '"' || :taskId || '"') > 0)
          AND notes.deletedAt IS NULL
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getNotesByTaskId(taskId: String): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE (notes.title LIKE '%' || :query || '%' OR notes.content LIKE '%' || :query || '%') AND notes.deletedAt IS NULL
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun searchNotes(query: String): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            projects.colorHex AS projectColor, projects.emoji AS projectEmoji,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.deletedAt IS NOT NULL
        ORDER BY notes.deletedAt DESC
    """)
    fun getDeletedNotesWithRelatedNames(): Flow<List<NoteWithRelatedNames>>

    @Query("UPDATE notes SET deletedAt = :deletedAt WHERE id = :noteId")
    suspend fun softDeleteNote(noteId: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET deletedAt = NULL WHERE id = :noteId")
    suspend fun restoreNote(noteId: String)

    @Query("DELETE FROM notes WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrashNotes()

    @Query("UPDATE notes SET isPinned = :isPinned, lastEditedTime = :editedTime WHERE id = :noteId")
    suspend fun updatePinStatus(noteId: String, isPinned: Boolean, editedTime: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isEncrypted = :isEncrypted, lastEditedTime = :editedTime WHERE id = :noteId")
    suspend fun updateEncryptionStatus(noteId: String, isEncrypted: Boolean, editedTime: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: String)

    @Query("SELECT id FROM notes WHERE id IN (:ids)")
    suspend fun getExistingIds(ids: List<String>): List<String>

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun deleteNotesByIds(ids: List<String>)

    @Query("DELETE FROM notes WHERE projectId = :projectId")
    suspend fun deleteNotesByProjectId(projectId: String)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()
}
