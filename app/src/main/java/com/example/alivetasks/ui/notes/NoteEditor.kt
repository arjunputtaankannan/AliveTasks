package com.example.alivetasks.ui.notes
import androidx.compose.runtime.saveable.rememberSaveable

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.settings.loadNoteTypes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.input.TextFieldState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.input.key.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.alivetasks.ui.text.noteWebLink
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

internal class NoteEditorDraft(original: Note?, initialBody: String, initialProjectId: String?, initialTaskId: String? = null) {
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
}

private enum class VaultAction { Open, Lock, RemoveLock }

@Composable
internal fun NoteVaultGate(
    note: Note, access: NoteAccess, vm: MainViewModel, back: () -> Unit, hasDraft: Boolean = false,
    content: @Composable (String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var action by remember(note.id) { mutableStateOf<VaultAction?>(null) }
    var error by remember(note.id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val opened = note.isEncrypted && access.unlockedId == note.id
    var decryptionAttempt by remember(note.id) { mutableIntStateOf(0) }
    val plain by produceState<String?>(null, opened, note.id, note.content, decryptionAttempt) {
        value = null
        if (opened) {
            error = null
            value = withContext(Dispatchers.IO) {
                runCatching { VaultCryptoManager.decryptNoteContent(note.content) }.getOrNull()
            }
            if (value == null) error = "This note could not be decrypted on this device."
        }
    }
    val visibleBody = if (note.isEncrypted) plain.takeIf { opened } else note.content
    if (visibleBody == null) {
        ThemedBackButton("← BACK TO YOUR WORK", back)
        Spacer(Modifier.height(16.dp))
        Heading("Locked note")
        if (opened && error == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            BodyCaption("Unlocking note…", Modifier.padding(top = 8.dp))
        } else if (opened) {
            BodyCaption("This device couldn’t unlock the note. You can retry or return to your notes.")
            Command("Try again") { decryptionAttempt++ }
        } else if (hasDraft) BodyCaption("The Vault locked when you left the app. Your draft is still here. Unlock to continue editing.")
        else BodyCaption("Enter your Vault PIN to view or edit this note.")
        Spacer(Modifier.height(8.dp))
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
    ThreadAlertDialog(
        onDismissRequest = dismiss, containerColor = Paper, title = { Text(label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun NoteFormatAction(icon: ImageVector, label: String, enabled: Boolean, action: () -> Unit) {
    HapticIconButton(enabled = enabled, onClick = action) {
        Icon(icon, label, tint = Ink, modifier = Modifier.size(22.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteDraftScreen(
    original: Note?, initialBody: String, initialProjectId: String?,
    projects: List<ProjectWithStats>, tasks: List<TaskWithRelatedNames>, vm: MainViewModel, back: () -> Unit,
    memory: NoteDraftMemory = remember { NoteDraftMemory() },
    initialTaskId: String? = null,
    onCreated: (String) -> Unit = {}
) {
    val editor = remember(original?.id, memory) {
        memory.draft ?: NoteEditorDraft(original, initialBody, initialProjectId, initialTaskId).also { memory.draft = it }
    }
    val title = editor.titleField.text.toString()
    var emoji by editor::emoji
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
    val feedback = LocalThreadFeedback.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val grant = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (grant.isSuccess) body = replaceNoteSelection(body, "\n![Image]($uri)\n")
            else error = "Android didn’t grant lasting access to this image. Choose it again from a different folder or app."
        }
    }
    val dirty = editor.dirty
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val leave: () -> Unit = {
        if (!saving) {
            if (dirty) {
                keyboard?.hide()
                confirmExit = true
            } else back()
        }
    }
    val titleFocus = remember { FocusRequester() }
    var bodyFocused by remember { mutableStateOf(false) }

    val taskChoices = remember(tasks) { captureTaskChoices(tasks) }
    val projectChoices = remember(projects, projectId) { captureProjectChoices(projects, projectId) }
    val openTaskPicker = { keyboard?.hide(); picker = "Tasks" }
    val openProjectPicker = { keyboard?.hide(); picker = "Project" }

    val formatTools: @Composable () -> Unit = {
        CommandStrip {
            NoteFormatAction(Icons.Outlined.FormatBold, "Bold", !saving) { body = toggleWrap(body, "**", "bold") }
            NoteFormatAction(Icons.Outlined.FormatItalic, "Italic", !saving) { body = toggleWrap(body, "*", "italic") }
            NoteFormatAction(Icons.Outlined.FormatUnderlined, "Underline", !saving) { body = toggleDelimitedStyle(body, "<u>", "</u>", "underline") }
            NoteFormatAction(Icons.Outlined.StrikethroughS, "Strike", !saving) { body = toggleDelimitedStyle(body, "~~", "~~", "strikethrough") }
            NoteFormatAction(Icons.Outlined.Title, "Heading", !saving) { body = toggleNotePrefix(body, "# ") }
            NoteFormatAction(Icons.AutoMirrored.Outlined.FormatListBulleted, "Bullet", !saving) { body = toggleNotePrefix(body, "- ") }
            NoteFormatAction(Icons.Outlined.FormatListNumbered, "Numbered", !saving) { body = toggleNotePrefix(body, "1. ") }
            NoteFormatAction(ModernIcons.RoundedTasks, "Checklist", !saving) { body = toggleNotePrefix(body, "- [ ] ") }
            NoteFormatAction(Icons.Outlined.FormatQuote, "Quote", !saving) { body = toggleNotePrefix(body, "> ") }
            NoteFormatAction(Icons.Outlined.Code, "Code", !saving) { body = toggleDelimitedStyle(body, "`", "`", "code") }
            NoteFormatAction(Icons.Outlined.HorizontalRule, "Divider", !saving) { body = replaceNoteSelection(body, "\n\n---\n\n") }
            NoteFormatAction(Icons.Outlined.Link, "Link", !saving) { showLink = true }
            if (!draft.isEncrypted) NoteFormatAction(Icons.Outlined.Image, "Image", !saving) { imagePicker.launch(arrayOf("image/*")) }
        }
    }

    val linkedItems: @Composable () -> Unit = {
        CaptureLinkedItems(
            CaptureLinkedGroup(CaptureLink.PROJECT, projectChoices, setOfNotNull(projectId), openProjectPicker),
            CaptureLinkedGroup(CaptureLink.TASK, taskChoices, taskIds, openTaskPicker),
            enabled = !saving
        )
    }
    val editorContent: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (preview) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    NoteBlocks(body.text)
                }
            } else {
                val colors = NoteEditorColors(Accent, Muted, Tile)
                val formatting = remember(colors) { noteMarkdownVisualTransformation(24, colors) }
                var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                val updateText: (TextFieldValue) -> Unit = {
                    body = continueNoteList(body, moveTrailingSpaceOutsideInlineFormat(body, it))
                }
                Box(Modifier.fillMaxWidth().weight(1f, fill = false).protectTextDrag()) {
                    androidx.compose.foundation.text.BasicTextField(body, updateText,
                        Modifier.fillMaxWidth().onFocusChanged { bodyFocused = it.isFocused }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown || !body.selection.collapsed ||
                                    event.isShiftPressed || event.isAltPressed || event.isCtrlPressed ||
                                    event.isMetaPressed || saving) return@onPreviewKeyEvent false
                                val down = event.key == Key.DirectionDown
                                if (!down && event.key != Key.DirectionUp) return@onPreviewKeyEvent false
                                val lines = layout ?: return@onPreviewKeyEvent false
                                val visible = formatting.filter(body.annotatedString)
                                if (lines.layoutInput.text.text != visible.text.text) return@onPreviewKeyEvent false
                                // Arrow keys move through displayed lines, not hidden URLs and markup.
                                val caret = visible.offsetMapping.originalToTransformed(body.selection.start)
                                val target = lines.getLineForOffset(caret) + if (down) 1 else -1
                                val next = when {
                                    target < 0 -> 0
                                    target >= lines.lineCount -> visible.text.length
                                    else -> lines.getOffsetForPosition(Offset(lines.getCursorRect(caret).left,
                                        (lines.getLineTop(target) + lines.getLineBottom(target)) / 2f))
                                }
                                body = body.copy(selection = TextRange(visible.offsetMapping.transformedToOriginal(next)),
                                    composition = null)
                                true
                            },
                        onTextLayout = { layout = it },
                        enabled = !saving, minLines = 3, visualTransformation = formatting,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = PrimaryFontFamily,
                            fontSize = 15.sp, lineHeight = 22.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Accent),
                        decorationBox = { input ->
                            Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 8.dp)) {
                                if (body.text.isEmpty()) BodyCaption("Add details")
                                input()
                            }
                        })
                }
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
        }
    }
    val saveNote: () -> Unit = {
        saving = true
        error = null
        val savedTitle = title.trim().ifBlank { "Untitled" }
        val savedEmoji = emoji
        val savedColor = editor.colorHex
        val savedType = editor.typeName
        val savedBody = body.text
        val linkedIds = taskIds.toList()
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stored = if (draft.isEncrypted) VaultCryptoManager.encryptNoteContent(savedBody) else savedBody
                    vm.saveThreadNote(draft.copy(
                        title = savedTitle, content = stored, projectId = projectId, emoji = savedEmoji,
                        colorHex = savedColor, typeName = savedType,
                        taskId = linkedIds.firstOrNull(),
                        taskIdsJson = linkedIds.takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() }
                    ), isNew = original == null)
                }
            }
            saving = false
            if (result.isSuccess) {
                feedback("Note saved")
                if (original == null) onCreated(draft.id)
                back()
            } else error = "Could not save the note. Your edits are still here."
        }
    }
    val saveLabel = if (saving) "Saving…" else if (error?.startsWith("Could not save") == true) "Retry save" else "Save note"
    val canSave = !saving && (title.isNotBlank() || body.text.isNotBlank())
    var showRequired by rememberSaveable { mutableStateOf(false) }
    val preventDismissal by rememberUpdatedState(saving || dirty)
    val onLeave by rememberUpdatedState(leave)
    // Material3 keys the sheet state on this callback. Keep it stable while the draft changes.
    val confirmSheetChange: (SheetValue) -> Boolean = remember {
        { target ->
            if (target == SheetValue.Hidden && preventDismissal) {
                onLeave()
                false
            } else true
        }
    }
    val state = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = confirmSheetChange
    )
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, leave, growToStatusBar = true) {
        val titleLabel = if (original == null) "New note" else "Edit note"
        TrayTitleLayout(titleLabel, icon = {
            val preview: (@Composable () -> Unit)? = if (editor.colorHex == null) null else ({
                RecordIconTile(emoji, ModernIcons.RoundedNote, editor.colorHex)
            })
            EmojiIconButton(emoji, "Note icon", !saving, preview = preview) { emoji = it }
        },
            trailing = { CaptureColorPicker("Note color", editor.colorHex, !saving) { editor.colorHex = it } }) {
            TrayInput(editor.titleField, titleLabel, "Note title", titleFocus, !saving, isTitle = true)
        }
        val noteTypes = remember(context) { loadNoteTypes(context) }
        var typeMenu by remember { mutableStateOf(false) }
        if (noteTypes.isNotEmpty() || editor.typeName != null) Box {
            QuickAddValue(editor.typeName ?: "Note type", ModernIcons.ProjectTemplate, !saving,
                colorHex = editor.colorHex) { typeMenu = true }
            if (typeMenu) AboveCaptureMenu(dismiss = { typeMenu = false }, preferAbove = false) {
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    HapticDropdownMenuItem(text = { Text("No type") }) {
                        editor.typeName = null
                        typeMenu = false
                    }
                    noteTypes.forEach { type ->
                        HapticDropdownMenuItem(text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RecordIconTile(null, ModernIcons.RoundedNote, type.colorHex, size = 24.dp)
                                Text(type.name)
                            }
                        }) {
                            if (editor.typeName != type.name) {
                                editor.typeName = type.name
                                editor.colorHex = type.colorHex
                            }
                            typeMenu = false
                        }
                    }
                }
            }
        }
        if (showRequired && title.isBlank() && body.text.isBlank()) {
            Text("Enter a title or write some note text.", color = RailRed)
        }
        editorContent(Modifier.weight(1f, fill = false))
        linkedItems()
        HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CaptureLinkButton(CaptureLink.PROJECT, projectId != null, !saving, openProjectPicker)
            CaptureLinkButton(CaptureLink.TASK, taskIds.isNotEmpty(), !saving, openTaskPicker)
            Spacer(Modifier.weight(1f))
            HapticIconButton(enabled = !saving, onClick = { preview = !preview }) {
                CaptureToolbarIcon(if (preview) ModernIcons.PenNib else ModernIcons.Preview,
                    if (preview) "Edit text" else "Preview", preview)
            }
            CaptureSaveIcon(!saving, saveLabel) {
                if (canSave) saveNote() else {
                    showRequired = true
                    titleFocus.requestFocus()
                    keyboard?.show()
                }
            }
        }
        if (!preview && bodyFocused) {
            HorizontalDivider(color = FBorder)
            formatTools()
        }
    }

    if (confirmExit) CaptureDiscardDialog("note", { confirmExit = false }, back)
    when (picker) {
        "Project" -> CaptureLinkPicker(CaptureLink.PROJECT, projectChoices, setOfNotNull(projectId),
            dismiss = { picker = null }, clearLabel = "No project", creationViewModel = vm) { ids ->
            projectId = ids.firstOrNull()
            picker = null
        }
        "Tasks" -> {
            val notes by vm.notesFeed.collectAsStateWithLifecycle()
            val previousNotes = remember(notes.notes, draft.id) {
                notes.notes.flatMap { entry ->
                    val note = entry.note
                    if (note.id == draft.id || note.deletedAt != null) emptyList()
                    else {
                        val name = if (note.isEncrypted) "Locked note" else note.title.ifBlank { "Untitled note" }
                        note.links().map { taskId -> taskId to name }
                    }
                }.groupBy({ it.first }, { it.second })
            }
            val destination = title.trim().ifBlank { if (original == null) "New note" else "Untitled note" }
            CaptureLinkPicker(
                CaptureLink.TASK, taskChoices, taskIds, dismiss = { picker = null },
                emptyMessage = "There are no tasks to link.",
                creationViewModel = vm, newTaskProjectId = projectId,
                selectionWarning = { taskId ->
                    previousNotes[taskId]?.distinct()?.joinToString { "“$it”" }?.let { source ->
                        "On save, moves from $source to “$destination”."
                    }
                }
            ) {
                taskIds = it
                picker = null
            }
        }
    }
    if (showLink) {
        var url by remember { mutableStateOf("") }
        ThreadAlertDialog(
            onDismissRequest = { showLink = false }, containerColor = Paper, title = { Text("Insert link") },
            text = { OutlinedTextField(url, { url = it }, label = { Text("https://…") }, singleLine = true) },
            confirmButton = {
                val address = noteWebLink(url)
                TextButton(enabled = address != null, onClick = {
                    val label = body.text.substring(body.selection.min, body.selection.max).ifBlank { url.trim() }
                    if (address != null) body = replaceNoteSelection(body, "[${label.replace("]", "")}]($address)")
                    showLink = false
                }) { Text("Insert") }
            },
            dismissButton = { TextButton(onClick = { showLink = false }) { Text("Cancel") } }
        )
    }
}

internal suspend fun persistNoteChecklist(vm: MainViewModel, note: Note, body: String, lineIndex: Int): Boolean {
    val lines = body.split('\n').toMutableList()
    val line = lines.getOrNull(lineIndex) ?: return false
    val marker = ChecklistPrefix.find(line) ?: return false
    val state = marker.groups[2] ?: return false
    lines[lineIndex] = line.replaceRange(state.range, if (state.value == " ") "x" else " ")
    return persistNoteBody(vm, note, lines.joinToString("\n"))
}

internal suspend fun persistNoteBody(vm: MainViewModel, note: Note, text: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val stored = if (note.isEncrypted) VaultCryptoManager.encryptNoteContent(text) else text
            vm.saveThreadNote(note.copy(content = stored), isNew = false)
        }.isSuccess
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
