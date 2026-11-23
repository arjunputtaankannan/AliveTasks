package com.example.alivetasks.ui.daythread

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.text.ChecklistPrefix
import com.example.alivetasks.ui.text.NoteEditorColors
import com.example.alivetasks.ui.text.SlashAction
import com.example.alivetasks.ui.text.applySlashAction
import com.example.alivetasks.ui.text.moveTrailingSpaceOutsideInlineFormat
import com.example.alivetasks.ui.text.noteMarkdownVisualTransformation
import com.example.alivetasks.ui.text.slashQueryOf
import com.example.alivetasks.ui.text.toggleDelimitedStyle
import com.example.alivetasks.ui.text.toggleWrap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

internal class NoteAccess {
    var unlockedId by mutableStateOf<String?>(null)
    fun clear() { unlockedId = null }
}

internal class NoteDraftMemory {
    internal var draft: NoteEditorDraft? = null
}

internal class NoteEditorDraft(original: Note?, initialBody: String, initialProjectId: String?) {
    var title by mutableStateOf(original?.title.orEmpty())
    var body by mutableStateOf(TextFieldValue(initialBody))
    var projectId by mutableStateOf(initialProjectId)
    var taskIds by mutableStateOf(original?.links().orEmpty())
}

private enum class VaultAction { Open, Lock, RemoveLock }

@Composable
internal fun NoteVaultGate(
    note: Note, access: NoteAccess, vm: MainViewModel, back: () -> Unit,
    content: @Composable (String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var action by remember(note.id) { mutableStateOf<VaultAction?>(null) }
    var error by remember(note.id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val opened = note.isEncrypted && access.unlockedId == note.id
    val plain by produceState<String?>(null, opened, note.id, note.content) {
        value = null
        if (opened) {
            value = withContext(Dispatchers.IO) {
                runCatching { VaultCryptoManager.decryptNoteContent(note.content) }.getOrNull()
            }
            if (value == null) error = "This note could not be decrypted on this device."
        }
    }
    val visibleBody = if (note.isEncrypted) plain.takeIf { opened } else note.content
    if (visibleBody == null) {
        ThemedBackButton("← BACK TO YOUR WORK", back)
        Spacer(Modifier.height(18.dp))
        Heading("Locked note")
        BodyCaption("Enter your Vault PIN to view or edit this note.")
        Spacer(Modifier.height(12.dp))
        if (!opened) FPrimaryButton("Unlock note") { action = VaultAction.Open }
    } else {
        content(visibleBody) { action = if (note.isEncrypted) VaultAction.RemoveLock else VaultAction.Lock }
    }
    error?.let { Text(it, color = RailRed) }

    if (action != null) {
        val mode = action ?: return
        val setup = !VaultCryptoManager.isVaultPinSet(context)
        VaultPinDialog(setup, mode, busy, dismiss = { if (!busy) action = null }) { pin, invalid ->
            if (!setup && !VaultCryptoManager.verifyVaultPin(context, pin)) {
                invalid("Incorrect Vault PIN.")
                return@VaultPinDialog
            }
            busy = true
            scope.launch {
                error = null
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        if (setup) VaultCryptoManager.setVaultPin(context, pin)
                        when (mode) {
                            VaultAction.Open -> Unit
                            VaultAction.Lock -> vm.saveThreadNote(
                                note.copy(content = VaultCryptoManager.encryptNoteContent(note.content), isEncrypted = true),
                                isNew = false
                            )
                            VaultAction.RemoveLock -> vm.saveThreadNote(
                                note.copy(content = VaultCryptoManager.decryptNoteContent(note.content), isEncrypted = false),
                                isNew = false
                            )
                        }
                    }
                }
                busy = false
                if (result.isSuccess) {
                    if (mode == VaultAction.Open) access.unlockedId = note.id else access.clear()
                    action = null
                } else invalid("Could not update the note. Try again.")
            }
        }
    }
}

@Composable
private fun VaultPinDialog(
    setup: Boolean, action: VaultAction, busy: Boolean, dismiss: () -> Unit,
    submit: (String, (String) -> Unit) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val label = when {
        setup -> "Set Vault PIN"
        action == VaultAction.Lock -> "Lock note"
        action == VaultAction.RemoveLock -> "Remove note lock"
        else -> "Unlock note"
    }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = Paper, title = { Text(label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (setup) BodyCaption("Choose a PIN with at least four digits. You’ll use it to open locked notes.")
                VaultPinField("Vault PIN", pin, enabled = !busy) { pin = it; error = null }
                if (setup) VaultPinField("Confirm PIN", confirm, enabled = !busy) { confirm = it; error = null }
                error?.let { Text(it, color = RailRed) }
            }
        },
        confirmButton = {
            TextButton(enabled = pin.length >= 4 && !busy, onClick = {
                if (setup && pin != confirm) error = "The PINs don’t match."
                else submit(pin) { error = it }
            }) { Text(if (busy) "Working…" else if (setup) "Set PIN" else label) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Cancel") } }
    )
}

@Composable
private fun VaultPinField(label: String, value: String, enabled: Boolean, change: (String) -> Unit) {
    OutlinedTextField(
        value, { change(it.filter(Char::isDigit).take(32)) },
        label = { Text(label) }, enabled = enabled, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
internal fun NoteDraftScreen(
    original: Note?, initialBody: String, initialProjectId: String?,
    projects: List<ProjectWithStats>, tasks: List<TaskWithRelatedNames>, vm: MainViewModel, back: () -> Unit,
    memory: NoteDraftMemory = remember { NoteDraftMemory() }
) {
    val editor = remember(original?.id, memory) {
        memory.draft ?: NoteEditorDraft(original, initialBody, initialProjectId).also { memory.draft = it }
    }
    var title by editor::title
    var body by editor::body
    var projectId by editor::projectId
    var taskIds by editor::taskIds
    var preview by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf<String?>(null) }
    var showLink by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val draft = remember(original?.id) { original ?: Note(title = "", content = "") }
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val grant = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (grant.isSuccess) body = replaceNoteSelection(body, "\n![Image]($uri)\n")
            else error = "Could not keep access to this image."
        }
    }
    val dirty = title != original?.title.orEmpty() || body.text != initialBody ||
        projectId != initialProjectId || taskIds != original?.links().orEmpty()
    val leave: () -> Unit = { if (!saving) { if (dirty) confirmExit = true else back() } }
    BackHandler(onBack = leave)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemedBackButton("← BACK", leave)
        Heading(if (original == null) "A note to keep." else "Edit note")
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") },
            singleLine = true, enabled = !saving, shape = RoundedCornerShape(12.dp))
        CommandStrip {
            val project = projects.firstOrNull { it.project.id == projectId }?.project?.name
            Command(project ?: "Link project") { picker = "Project" }
            Command(if (taskIds.isEmpty()) "Link tasks" else "${taskIds.size} linked tasks") { picker = "Tasks" }
            Command(if (preview) "Edit text" else "Preview") { preview = !preview }
        }
        if (preview) {
            NoteBlocks(body.text)
        } else {
            CommandStrip {
                Command("Bold") { body = toggleWrap(body, "**", "bold") }
                Command("Italic") { body = toggleWrap(body, "*", "italic") }
                Command("Underline") { body = toggleDelimitedStyle(body, "<u>", "</u>", "underline") }
                Command("Strike") { body = toggleDelimitedStyle(body, "~~", "~~", "strikethrough") }
                Command("Heading") { body = toggleNotePrefix(body, "# ") }
                Command("Bullet") { body = toggleNotePrefix(body, "- ") }
                Command("Numbered") { body = toggleNotePrefix(body, "1. ") }
                Command("Checklist") { body = toggleNotePrefix(body, "- [ ] ") }
                Command("Quote") { body = toggleNotePrefix(body, "> ") }
                Command("Code") { body = toggleDelimitedStyle(body, "`", "`", "code") }
                Command("Divider") { body = replaceNoteSelection(body, "\n\n---\n\n") }
                Command("Link") { showLink = true }
                if (!draft.isEncrypted) Command("Image") { imagePicker.launch(arrayOf("image/*")) }
            }
            val colors = NoteEditorColors(Accent, Muted, Tile)
            val formatting = remember(colors) { noteMarkdownVisualTransformation(24, colors) }
            OutlinedTextField(body, { body = continueNoteList(body, moveTrailingSpaceOutsideInlineFormat(body, it)) },
                Modifier.fillMaxWidth().heightIn(min = 220.dp, max = 420.dp),
                label = { Text("Note body") }, minLines = 7, enabled = !saving,
                visualTransformation = formatting,
                shape = RoundedCornerShape(12.dp))
            slashQueryOf(body)?.let { query ->
                val options = SlashAction.entries.filter {
                    (it != SlashAction.IMAGE || !draft.isEncrypted) &&
                        it.name.replace('_', ' ').contains(query, ignoreCase = true)
                }
                if (options.isNotEmpty()) CommandStrip {
                    options.forEach { action ->
                        Command(action.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercaseChar)) {
                            body = applySlashAction(body, action)
                            when (action) {
                                SlashAction.LINK -> showLink = true
                                SlashAction.IMAGE -> imagePicker.launch(arrayOf("image/*"))
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
        error?.let { Text(it, color = RailRed) }
        Button(
            enabled = !saving && (title.isNotBlank() || body.text.isNotBlank()),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                saving = true
                error = null
                val savedTitle = title.trim().ifBlank { "Untitled" }
                val savedBody = body.text
                val linkedIds = taskIds.toList()
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val stored = if (draft.isEncrypted) VaultCryptoManager.encryptNoteContent(savedBody) else savedBody
                            vm.saveThreadNote(draft.copy(
                                title = savedTitle, content = stored, projectId = projectId,
                                taskId = linkedIds.firstOrNull(),
                                taskIdsJson = linkedIds.takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() }
                            ), isNew = original == null)
                        }
                    }
                    saving = false
                    if (result.isSuccess) back() else error = "Could not save the note. Your edits are still here."
                }
            }
        ) { Text(if (saving) "Saving…" else "Save note") }
    }

    if (confirmExit) AlertDialog(
        onDismissRequest = { confirmExit = false }, containerColor = Paper,
        title = { Text("Discard unsaved changes?") },
        confirmButton = { TextButton(onClick = back) { Text("Discard") } },
        dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Keep editing") } }
    )
    picker?.let { type ->
        var query by remember(type) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { picker = null }, containerColor = Paper, title = { Text("Link ${type.lowercase()}") },
            text = {
                Column {
                    OutlinedTextField(query, { query = it }, label = { Text("Search") }, singleLine = true)
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 260.dp)) {
                        if (type == "Project") {
                            item { Record("No project", "") { projectId = null; picker = null } }
                            projects.filter { it.project.deletedAt == null && it.project.name.contains(query, true) }.forEach { row ->
                                item { Record(row.project.name, if (projectId == row.project.id) "Selected" else "") {
                                    projectId = row.project.id
                                    picker = null
                                } }
                            }
                        } else {
                            tasks.filter { it.task.deletedAt == null && it.task.taskName.contains(query, true) }.forEach { row ->
                                item {
                                    val selected = row.task.id in taskIds
                                    Record(row.task.taskName, if (selected) "Linked" else "") {
                                        taskIds = if (selected) taskIds - row.task.id else taskIds + row.task.id
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picker = null }) { Text("Done") } }
        )
    }
    if (showLink) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLink = false }, containerColor = Paper, title = { Text("Insert link") },
            text = { OutlinedTextField(url, { url = it }, label = { Text("https://…") }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = noteWebLink(url) != null, onClick = {
                    val label = body.text.substring(body.selection.min, body.selection.max).ifBlank { url.trim() }
                    body = replaceNoteSelection(body, "[${label.replace("]", "")}](${url.trim()})")
                    showLink = false
                }) { Text("Insert") }
            },
            dismissButton = { TextButton(onClick = { showLink = false }) { Text("Cancel") } }
        )
    }
}

internal fun noteWebLink(value: String?): String? {
    val uri = value?.trim()?.let(android.net.Uri::parse) ?: return null
    return uri.takeIf { it.scheme?.lowercase() in setOf("http", "https") && !it.host.isNullOrBlank() }?.toString()
}

internal suspend fun persistNoteChecklist(vm: MainViewModel, note: Note, body: String, lineIndex: Int): Boolean {
    val lines = body.split('\n').toMutableList()
    val line = lines.getOrNull(lineIndex) ?: return false
    val marker = ChecklistPrefix.find(line) ?: return false
    val state = marker.groups[2] ?: return false
    lines[lineIndex] = line.replaceRange(state.range, if (state.value == " ") "x" else " ")
    return withContext(Dispatchers.IO) {
        runCatching {
            val text = lines.joinToString("\n")
            val stored = if (note.isEncrypted) VaultCryptoManager.encryptNoteContent(text) else text
            vm.saveThreadNote(note.copy(content = stored), isNew = false)
        }.isSuccess
    }
}

@Composable
internal fun NoteAttachment(label: String, source: String?) {
    val context = LocalContext.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, context, source) {
        value = null
        val uri = source?.let(android.net.Uri::parse)?.takeIf { it.scheme == "content" } ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                resolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val image = bitmap
    if (image != null) Image(image, label, Modifier.fillMaxWidth().heightIn(max = 280.dp), contentScale = ContentScale.Fit)
    else BodyCaption("▧  $label")
}

private val NoteListPrefix = Regex("""^(\s*)(?:(- \[(?: |x|X)] )|([-•] )|(\d+)\. )""")
private val NoteBlockPrefix = Regex("""^(?:#{1,3} |> |- \[(?: |x|X)] |[-•] |\d+\. )""")

internal fun toggleNotePrefix(value: TextFieldValue, prefix: String): TextFieldValue {
    val text = value.text
    val start = text.lastIndexOf('\n', value.selection.min - 1) + 1
    val end = text.indexOf('\n', maxOf(start, value.selection.max - 1)).let { if (it < 0) text.length else it }
    val lines = text.substring(start, end).split('\n')
    val remove = lines.all { it.startsWith(prefix) || prefix == "1. " && Regex("""^\d+\. """).containsMatchIn(it) }
    val formatted = lines.mapIndexed { index, line ->
        val plain = line.replaceFirst(NoteBlockPrefix, "")
        if (remove) plain else (if (prefix == "1. ") "${index + 1}. " else prefix) + plain
    }.joinToString("\n")
    val selection = if (value.selection.collapsed) TextRange(start + formatted.length) else TextRange(start, start + formatted.length)
    return TextFieldValue(text.replaceRange(start, end, formatted), selection)
}

internal fun continueNoteList(previous: TextFieldValue, next: TextFieldValue): TextFieldValue {
    val caret = previous.selection.start
    if (!previous.selection.collapsed || next.text != previous.text.replaceRange(caret, caret, "\n")) return next
    val start = previous.text.lastIndexOf('\n', caret - 1) + 1
    val line = previous.text.substring(start, caret)
    val match = NoteListPrefix.find(line) ?: return next
    if (line.substring(match.value.length).isBlank()) {
        return TextFieldValue(previous.text.removeRange(start, caret), TextRange(start))
    }
    val prefix = match.groupValues[1] + when {
        match.groupValues[2].isNotEmpty() -> "- [ ] "
        match.groupValues[4].isNotEmpty() -> "${(match.groupValues[4].toIntOrNull() ?: 0) + 1}. "
        else -> match.groupValues[3]
    }
    val insert = caret + 1
    return TextFieldValue(next.text.replaceRange(insert, insert, prefix), TextRange(insert + prefix.length))
}

private fun replaceNoteSelection(value: TextFieldValue, replacement: String): TextFieldValue {
    val start = value.selection.min
    return TextFieldValue(value.text.replaceRange(start, value.selection.max, replacement), TextRange(start + replacement.length))
}
