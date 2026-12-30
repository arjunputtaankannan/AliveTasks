package com.example.alivetasks.ui.notes

import android.app.Application
import android.content.Context
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.repository.NoteChangedException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.conflate
import org.json.JSONArray
import org.json.JSONObject

// A task can move between projects while its draft is waiting for recovery.
internal fun draftKey(noteId: String?, projectId: String?, taskId: String?): String = when {
    noteId != null -> "edit/$noteId"
    taskId != null -> "new//$taskId"
    else -> "new/${projectId.orEmpty()}/"
}

// Changes to task links and template appearance can bypass lastEditedTime.
internal fun Note.draftSource() = listOf(
    id, projectId, taskId, taskIdsJson, typeName, colorHex, emoji, isEncrypted.toString()
)

internal enum class DraftResult { Saved, Discarded }

internal class NoteEditorDraft(val original: Note?, initialBody: String, initialProjectId: String?, initialTaskId: String? = null) {
    val storageKey = draftKey(original?.id, initialProjectId, initialTaskId)
    val legacyKey = if (original == null && initialTaskId != null && initialProjectId != null)
        "new/$initialProjectId/$initialTaskId" else null
    var autosave: Job? = null
    var recovered by mutableStateOf(false)
    var saving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var finished by mutableStateOf<DraftResult?>(null)
    var restored by mutableStateOf(false)
    val base = original ?: Note(title = "", content = "")
    private val isNew = original == null
    private var insertedStarterDetails: String? = null
    private val initialTitle = original?.title.orEmpty()
    private val initialEmoji = original?.emoji
    private val initialColor = original?.colorHex
    private val initialType = original?.typeName
    private val initialText = initialBody
    private val initialProject = initialProjectId
    private val initialTasks = original?.links() ?: setOfNotNull(initialTaskId)
    val titleField = TextFieldState(initialTitle)
    var emoji by mutableStateOf(initialEmoji)
    var colorHex by mutableStateOf(initialColor)
    var typeName by mutableStateOf(initialType)
    var body by mutableStateOf(TextFieldValue(initialBody))
    var projectId by mutableStateOf(initialProjectId)
    var taskIds by mutableStateOf(initialTasks)
    val dirty: Boolean get() = titleField.text.toString() != initialTitle || emoji != initialEmoji || body.text != initialText ||
        colorHex != initialColor || typeName != initialType || projectId != initialProject || taskIds != initialTasks

    fun applyStarterDetails(details: String) {
        if (!isNew) return
        val previousStarter = insertedStarterDetails
        insertedStarterDetails = null
        if (body.text.isBlank() || body.text == previousStarter) {
            if (details.isNotBlank() || previousStarter != null) body = TextFieldValue(details)
            insertedStarterDetails = details.takeIf { it.isNotBlank() }
        }
    }

    fun snapshot() = DraftContent(titleField.text.toString(), body.text, projectId, emoji, colorHex, typeName, taskIds.toList())

    fun restore(saved: DraftContent) {
        titleField.edit { replace(0, length, saved.title) }
        body = TextFieldValue(saved.body, TextRange(saved.body.length))
        projectId = saved.project
        emoji = saved.emoji
        colorHex = saved.color
        typeName = saved.type
        taskIds = saved.tasks.toSet()
        recovered = dirty
    }
}

internal data class DraftContent(
    val title: String, val body: String, val project: String?, val emoji: String?,
    val color: String?, val type: String?, val tasks: List<String>
) {
    fun encrypted(original: Note?) = VaultCryptoManager.encryptNoteContent(JSONObject().apply {
        put("title", title)
        put("body", body)
        put("project", project)
        put("emoji", emoji)
        put("color", color)
        put("type", type)
        put("tasks", JSONArray(tasks))
        put("version", original?.lastEditedTime ?: 0L)
        if (original != null) put("source", JSONArray(original.draftSource()))
    }.toString())

    fun toNote(base: Note) = base.copy(
        title = title.trim().ifBlank { "Untitled" },
        content = if (base.isEncrypted) VaultCryptoManager.encryptNoteContent(body) else body,
        projectId = project, emoji = emoji, colorHex = color, typeName = type,
        taskId = tasks.firstOrNull(), taskIdsJson = tasks.takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() }
    )

    companion object {
        fun decrypt(encrypted: String, original: Note?): DraftContent {
            val saved = JSONObject(VaultCryptoManager.decryptNoteContent(encrypted))
            require(saved.getLong("version") == (original?.lastEditedTime ?: 0L))
            if (saved.has("source")) {
                require(original != null && saved.getJSONArray("source").toString() == JSONArray(original.draftSource()).toString())
            }
            val links = saved.getJSONArray("tasks")
            return DraftContent(
                saved.getString("title"), saved.getString("body"), saved.optString("project").ifEmpty { null },
                saved.optString("emoji").ifEmpty { null }, saved.optString("color").ifEmpty { null },
                saved.optString("type").ifEmpty { null }, List(links.length()) { links.getString(it) }
            )
        }
    }
}

private const val AUTOSAVE_ERROR = "Draft autosave failed. Use Save note to keep your edits."

// Keep the writer alive when the Vault relocks or the editor leaves composition during a save.
// Decrypted text never enters saved instance state.
internal class NoteDraftMemory(application: Application) : AndroidViewModel(application) {
    private val prefs by lazy { application.getSharedPreferences("encrypted_note_drafts", Context.MODE_PRIVATE) }
    var draft: NoteEditorDraft? = null
        private set
    private var session: String? = null

    suspend fun hasDraft(id: String): Boolean = withContext(Dispatchers.IO) {
        prefs.contains(draftKey(id, null, null))
    }

    fun open(key: String, original: Note?, body: String, projectId: String?, taskId: String?): NoteEditorDraft {
        draft?.takeIf { session == key }?.let { return it }
        draft?.autosave?.cancel()
        session = key
        return NoteEditorDraft(original, body, projectId, taskId).also { draft = it }
    }

    fun observe(editor: NoteEditorDraft) {
        if (editor.autosave != null) return
        editor.autosave = viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) {
                    val encrypted = prefs.getString(editor.storageKey, null)
                        ?: editor.legacyKey?.let { prefs.getString(it, null) }
                    encrypted?.let { DraftContent.decrypt(it, editor.original) }
                }
                if (saved != null) editor.restore(saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                editor.error = "The previous draft could not be recovered. The saved note is unchanged."
            }
            editor.restored = true
            var hadEdits = false
            snapshotFlow { if (editor.dirty) editor.snapshot() else null }.conflate().collect { content ->
                if (content == null && !hadEdits) return@collect
                hadEdits = true
                try {
                    persist(editor, content)
                    if (editor.error == AUTOSAVE_ERROR) editor.error = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    editor.error = AUTOSAVE_ERROR
                }
            }
        }
    }

    private suspend fun persist(editor: NoteEditorDraft, content: DraftContent?) = withContext(Dispatchers.IO) {
        val encrypted = content?.encrypted(editor.original)
        ensureActive()
        val change = prefs.edit().putString(editor.storageKey, encrypted)
        editor.legacyKey?.let { change.remove(it) }
        check(change.commit())
    }

    fun finish(editor: NoteEditorDraft, save: (suspend (Note, Boolean, Note?) -> Unit)? = null) {
        if (editor.saving || editor.finished != null) return
        editor.saving = true
        editor.error = null
        viewModelScope.launch {
            if (save != null) {
                val snapshot = editor.snapshot()
                try {
                    withContext(Dispatchers.IO) {
                        save(snapshot.toNote(editor.base), editor.original == null, editor.original)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    editor.error = if (failure is NoteChangedException)
                        "This note changed elsewhere. Copy your edits before closing and reopening it."
                    else "Could not save the note. Your edits are still here."
                    editor.saving = false
                    return@launch
                }
            }
            // A delayed write must never bring back a discarded or successfully saved draft.
            editor.autosave?.cancelAndJoin()
            try {
                persist(editor, null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                editor.error = "Could not clear the local draft."
            }
            editor.finished = if (save == null) DraftResult.Discarded else DraftResult.Saved
        }
    }

    fun release(editor: NoteEditorDraft) {
        if (draft === editor) draft = null
    }
}
