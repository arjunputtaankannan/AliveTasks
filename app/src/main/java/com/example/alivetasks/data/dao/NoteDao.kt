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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note)

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun getNoteById(noteId: String): Flow<Note?>

    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteByIdDirect(noteId: String): Note?

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getAllNotesWithRelatedNames(): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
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
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getAllNotesWithRelatedNamesDirect(): List<NoteWithRelatedNames>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.projectId = :projectId
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getNotesByProjectId(projectId: String): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.taskId = :taskId
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun getNotesByTaskId(taskId: String): Flow<List<NoteWithRelatedNames>>

    @Query("""
        SELECT 
            notes.*,
            projects.name AS projectName,
            tasks.taskName AS taskName
        FROM notes
        LEFT JOIN projects ON notes.projectId = projects.id
        LEFT JOIN tasks ON notes.taskId = tasks.id
        WHERE notes.title LIKE '%' || :query || '%' OR notes.content LIKE '%' || :query || '%'
        ORDER BY notes.isPinned DESC, notes.lastEditedTime DESC
    """)
    fun searchNotes(query: String): Flow<List<NoteWithRelatedNames>>

    @Query("UPDATE notes SET isPinned = :isPinned, lastEditedTime = :editedTime WHERE id = :noteId")
    suspend fun updatePinStatus(noteId: String, isPinned: Boolean, editedTime: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isEncrypted = :isEncrypted, lastEditedTime = :editedTime WHERE id = :noteId")
    suspend fun updateEncryptionStatus(noteId: String, isEncrypted: Boolean, editedTime: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: String)

    @Query("DELETE FROM notes WHERE projectId = :projectId")
    suspend fun deleteNotesByProjectId(projectId: String)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()
}
