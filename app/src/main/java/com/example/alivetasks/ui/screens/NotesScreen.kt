package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.alivetasks.data.crypto.VaultCryptoManager
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.text.selection.SelectionContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.outlined.PushPin
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.reminder.ReminderManager
import java.util.Calendar
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.NoteCardItem

val NOTE_COLORS = listOf(
    Pair("Default", null),
    Pair("Yellow", "#FEF08A"),
    Pair("Mint", "#BBF7D0"),
    Pair("Sky", "#BAE6FD"),
    Pair("Lavender", "#E9D5FF"),
    Pair("Peach", "#FED7AA"),
    Pair("Coral", "#FECDD3")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean = false,
    onClearInitialAddNote: () -> Unit = {},
    autoFocusQuickAdd: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val searchQuery by mainViewModel.noteSearchQuery.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()

    var selectedProjectIdFilter by remember { mutableStateOf<String?>(null) }
    var noteToEdit by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var showNoteEditor by remember { mutableStateOf(initialAddNote) }
    val quickAddFocusRequester = remember { FocusRequester() }

    var unlockedNoteIds by remember { mutableStateOf(setOf<String>()) }
    var noteToUnlock by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var showUnlockPinDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    val handleNoteClick = { noteWithRelated: NoteWithRelatedNames ->
        if (noteWithRelated.note.isEncrypted && !unlockedNoteIds.contains(noteWithRelated.note.id)) {
            noteToUnlock = noteWithRelated
            if (!VaultCryptoManager.isVaultPinSet(context)) {
                showSetPinDialog = true
            } else {
                showUnlockPinDialog = true
            }
        } else {
            noteToEdit = noteWithRelated
            showNoteEditor = true
        }
    }

    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) {
            delay(150)
            try {
                quickAddFocusRequester.requestFocus()
            } catch (e: Exception) {}
            onAutoFocusHandled()
        }
    }

    LaunchedEffect(initialAddNote) {
        if (initialAddNote) {
            noteToEdit = null
            showNoteEditor = true
            onClearInitialAddNote()
        }
    }

    val filteredNotes = remember(notes, selectedProjectIdFilter) {
        if (selectedProjectIdFilter == null) {
            notes
        } else {
            notes.filter { it.note.projectId == selectedProjectIdFilter }
        }
    }

    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.note.isPinned } }
    val unpinnedNotes = remember(filteredNotes) { filteredNotes.filter { !it.note.isPinned } }

    // If editor is open, render Full Screen Note Editor (NO POPUP!)
    if (showNoteEditor) {
        FullScreenNoteEditor(
            noteToEdit = noteToEdit,
            projects = projects,
            allTasks = allTasks,
            onBack = { showNoteEditor = false },
            onSave = { title, content, projId, taskId, colorHex, isPinned, reminderTimeMillis, reminderMode, isEncrypted ->
                if (noteToEdit == null) {
                    mainViewModel.createNote(title, content, projId, taskId, colorHex, reminderTimeMillis, reminderMode, isEncrypted)
                } else {
                    mainViewModel.updateNote(
                        noteToEdit!!.note.copy(
                            title = title,
                            content = content,
                            projectId = projId,
                            taskId = taskId,
                            colorHex = colorHex,
                            isPinned = isPinned,
                            reminderTimeMillis = reminderTimeMillis,
                            reminderMode = reminderMode,
                            isEncrypted = isEncrypted
                        )
                    )
                }
                showNoteEditor = false
            },
            onDelete = { noteId ->
                mainViewModel.deleteNote(noteId)
                showNoteEditor = false
            }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { mainViewModel.setSearchQuery(it) },
                    placeholder = { Text("Search notes...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { mainViewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                // Project Filter Chips Row (if projects exist)
                if (projects.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedProjectIdFilter == null,
                                onClick = { selectedProjectIdFilter = null },
                                label = { Text("All Notes") }
                            )
                        }
                        items(projects, key = { it.id }) { proj ->
                            FilterChip(
                                selected = selectedProjectIdFilter == proj.id,
                                onClick = {
                                    selectedProjectIdFilter =
                                        if (selectedProjectIdFilter == proj.id) null else proj.id
                                },
                                label = { Text(proj.name) }
                            )
                        }
                    }
                }

                if (filteredNotes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No notes match your search" else "No notes yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = "Tap + to write a note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pinnedNotes.isNotEmpty()) {
                            item {
                                Text(
                                    text = "PINNED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(pinnedNotes, key = { it.note.id }) { noteWithRelated ->
                                NoteCardItem(
                                    noteWithRelated = noteWithRelated,
                                    onTogglePin = { id, pinned -> mainViewModel.toggleNotePinned(id, pinned) },
                                    onClick = { handleNoteClick(noteWithRelated) }
                                )
                            }
                        }

                        if (unpinnedNotes.isNotEmpty()) {
                            if (pinnedNotes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "OTHERS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                                    )
                                }
                            }
                            items(unpinnedNotes, key = { it.note.id }) { noteWithRelated ->
                                NoteCardItem(
                                    noteWithRelated = noteWithRelated,
                                    onTogglePin = { id, pinned -> mainViewModel.toggleNotePinned(id, pinned) },
                                    onClick = { handleNoteClick(noteWithRelated) }
                                )
                            }
                        }
                    }
                }

                // Quick Add Note Input Bar (Unified with Bottom Navbar Plus Button)
                QuickAddNoteInputBar(
                    selectedProjectId = selectedProjectIdFilter,
                    focusRequester = quickAddFocusRequester,
                    onQuickAddStateChanged = onQuickAddStateChanged,
                    onAddNote = { title, projId ->
                        mainViewModel.createNote(
                            title = title,
                            content = "",
                            projectId = projId
                        )
                    }
                )
            }

        if (showSetPinDialog) {
            SetVaultPinDialog(
                onDismiss = {
                    showSetPinDialog = false
                    noteToUnlock = null
                },
                onPinSet = {
                    showSetPinDialog = false
                    noteToUnlock?.let {
                        unlockedNoteIds = unlockedNoteIds + it.note.id
                        noteToEdit = it
                        showNoteEditor = true
                        noteToUnlock = null
                    }
                }
            )
        }

        if (showUnlockPinDialog && noteToUnlock != null) {
            UnlockVaultPinDialog(
                noteTitle = noteToUnlock!!.note.title,
                onDismiss = {
                    showUnlockPinDialog = false
                    noteToUnlock = null
                },
                onUnlocked = {
                    unlockedNoteIds = unlockedNoteIds + noteToUnlock!!.note.id
                    noteToEdit = noteToUnlock
                    showNoteEditor = true
                    showUnlockPinDialog = false
                    noteToUnlock = null
                }
            )
        }
    }
}

// -------------------------------------------------------------
// FULL SCREEN NOTE EDITOR (Apple Notes / Notion Style - NO POPUPS)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenNoteEditor(
    noteToEdit: NoteWithRelatedNames?,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    onBack: () -> Unit,
    onSave: (title: String, content: String, projectId: String?, taskId: String?, colorHex: String?, isPinned: Boolean, reminderTimeMillis: Long?, reminderMode: String, isEncrypted: Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var isEncrypted by remember { mutableStateOf(noteToEdit?.note?.isEncrypted ?: false) }
    var title by remember { mutableStateOf(noteToEdit?.note?.title ?: "") }
    var content by remember {
        mutableStateOf(
            if (noteToEdit?.note?.isEncrypted == true) {
                VaultCryptoManager.decryptNoteContent(noteToEdit.note.content)
            } else {
                noteToEdit?.note?.content ?: ""
            }
        )
    }
    var showSetPinDialogInEditor by remember { mutableStateOf(false) }
    var selectedProjectId by remember { mutableStateOf(noteToEdit?.note?.projectId) }
    var selectedTaskId by remember { mutableStateOf(noteToEdit?.note?.taskId) }
    var selectedColorHex by remember { mutableStateOf(noteToEdit?.note?.colorHex) }
    var isPinned by remember { mutableStateOf(noteToEdit?.note?.isPinned ?: false) }
    var reminderTimeMillis by remember { mutableStateOf(noteToEdit?.note?.reminderTimeMillis) }
    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var reminderMode by remember {
        mutableStateOf(noteToEdit?.note?.reminderMode ?: ReminderManager.MODE_NOTIFICATION)
    }
    var showReminderDialog by remember { mutableStateOf(false) }
    var isReadOnly by remember { mutableStateOf(noteToEdit != null) }

    val clipboardManager = LocalClipboardManager.current
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            ttsEngine?.stop()
            ttsEngine?.shutdown()
            ttsEngine = null
        }
    }

    var isProjectDropdownExpanded by remember { mutableStateOf(false) }
    var isTaskDropdownExpanded by remember { mutableStateOf(false) }

    val tonight8Pm = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
    }

    val noteBgColor = remember(selectedColorHex) {
        if (selectedColorHex != null) {
            try {
                Color(android.graphics.Color.parseColor(selectedColorHex)).copy(alpha = 0.15f)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    if (showReminderDialog) {
        val in5Seconds = remember { System.currentTimeMillis() + 5_000L }
        val in15Minutes = remember { System.currentTimeMillis() + 15 * 60_000L }
        val in1Hour = remember { System.currentTimeMillis() + 60 * 60 * 1000L }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dialogIcon = when (reminderMode) {
                        ReminderManager.MODE_ALARM -> "⏰"
                        ReminderManager.MODE_CALL -> "📞"
                        else -> "🔔"
                    }
                    Text(dialogIcon, fontSize = 20.sp)
                    Text("Note Reminder & Alert", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Alert Type 3-Way Segment Selector
                    Text(
                        text = "ALERT TYPE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val modes = listOf(
                                Triple(ReminderManager.MODE_NOTIFICATION, "Notification", "🔔"),
                                Triple(ReminderManager.MODE_ALARM, "Alarm", "⏰"),
                                Triple(ReminderManager.MODE_CALL, "Mock Call", "📞")
                            )

                            modes.forEach { (mode, label, icon) ->
                                val isSelected = reminderMode == mode
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { reminderMode = mode }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 7.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(icon, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = when (reminderMode) {
                            ReminderManager.MODE_ALARM -> "⏰ Rings continuous loud alarm clock with full-screen dismiss controls"
                            ReminderManager.MODE_CALL -> "📞 Simulates incoming call and reads note aloud with voice TTS"
                            else -> "🔔 High-priority push notification in notification shade with quick actions"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Text(
                        text = "QUICK PRESETS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val is5sSelected = selectedPreset == "5s" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in5Seconds) < 4_000L)
                        FilterChip(
                            selected = is5sSelected,
                            onClick = {
                                selectedPreset = "5s"
                                reminderTimeMillis = System.currentTimeMillis() + 5_000L
                            },
                            label = { Text("⚡ In 5s", fontSize = 11.sp) }
                        )
                        val is15mSelected = selectedPreset == "15m" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in15Minutes) < 60_000L)
                        FilterChip(
                            selected = is15mSelected,
                            onClick = {
                                selectedPreset = "15m"
                                reminderTimeMillis = System.currentTimeMillis() + 15 * 60_000L
                            },
                            label = { Text("15m", fontSize = 11.sp) }
                        )
                        val is1HourSelected = selectedPreset == "1h" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in1Hour) < 120_000L)
                        FilterChip(
                            selected = is1HourSelected,
                            onClick = {
                                selectedPreset = "1h"
                                reminderTimeMillis = System.currentTimeMillis() + 3600_000L
                            },
                            label = { Text("1h", fontSize = 11.sp) }
                        )
                        val isTonightSelected = selectedPreset == "tonight" || (reminderTimeMillis != null && reminderTimeMillis == tonight8Pm)
                        FilterChip(
                            selected = isTonightSelected,
                            onClick = {
                                selectedPreset = "tonight"
                                reminderTimeMillis = tonight8Pm
                            },
                            label = { Text("Tonight", fontSize = 11.sp) }
                        )
                    }

                    // Pick Custom Time Surface
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val cal = Calendar.getInstance()
                                reminderTimeMillis?.let { cal.timeInMillis = it }
                                android.app.TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        val c = Calendar.getInstance()
                                        c.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                        c.set(Calendar.MINUTE, minute)
                                        c.set(Calendar.SECOND, 0)
                                        if (c.timeInMillis <= System.currentTimeMillis()) {
                                            c.add(Calendar.DAY_OF_YEAR, 1)
                                        }
                                        selectedPreset = "custom"
                                        reminderTimeMillis = c.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    false
                                ).show()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (reminderTimeMillis != null) {
                                    java.text.SimpleDateFormat("EEE, MMM d • h:mm a", java.util.Locale.getDefault())
                                        .format(java.util.Date(reminderTimeMillis!!))
                                } else "Pick custom time...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (reminderTimeMillis != null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            )
                            Text("⏰", fontSize = 16.sp)
                        }
                    }

                    // Instant Test Button matching selected mode
                    val noteTitle = if (title.isNotBlank()) title.trim() else "Quick Note Preview"
                    val noteDesc = content.ifBlank { "This note has no text content." }
                    val noteProj = projects.find { it.id == selectedProjectId }?.name

                    OutlinedButton(
                        onClick = {
                            when (reminderMode) {
                                ReminderManager.MODE_ALARM -> {
                                    ReminderManager.launchAlarmImmediately(
                                        context = context,
                                        id = noteToEdit?.note?.id ?: "note_test_${System.currentTimeMillis()}",
                                        title = noteTitle,
                                        description = noteDesc,
                                        type = "NOTE",
                                        projectName = noteProj
                                    )
                                }
                                ReminderManager.MODE_CALL -> {
                                    ReminderManager.launchMockCallImmediately(
                                        context = context,
                                        id = noteToEdit?.note?.id ?: "note_test_${System.currentTimeMillis()}",
                                        title = noteTitle,
                                        description = noteDesc,
                                        type = "NOTE",
                                        projectName = noteProj
                                    )
                                }
                                else -> {
                                    ReminderManager.showNotificationImmediately(
                                        context = context,
                                        id = noteToEdit?.note?.id ?: "note_test_${System.currentTimeMillis()}",
                                        title = noteTitle,
                                        description = noteDesc,
                                        type = "NOTE",
                                        projectName = noteProj
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        val (btnIcon, btnText) = when (reminderMode) {
                            ReminderManager.MODE_ALARM -> "⏰" to "Test Alarm Clock Now"
                            ReminderManager.MODE_CALL -> "📞" to "Test Mock Call Now (Voice Reads Note)"
                            else -> "🔔" to "Test Push Notification Now"
                        }
                        Text(btnIcon, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(btnText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showReminderDialog = false }) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    reminderTimeMillis = null
                    selectedPreset = null
                    showReminderDialog = false
                }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    if (isReadOnly) {
                        val selectedProj = projects.find { it.id == selectedProjectId }
                        Column {
                            Text(
                                text = selectedProj?.name ?: "Personal Note",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val dateDisplay = remember(noteToEdit) {
                                val ts = noteToEdit?.note?.createdTime ?: System.currentTimeMillis()
                                SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ts))
                            }
                            Text(
                                text = dateDisplay,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = if (noteToEdit == null) "New Note" else "Edit Note",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Notes")
                    }
                },
                actions = {
                    if (isReadOnly) {
                        // 1. Text-To-Speech Listen Button (Clear Active / Inactive states)
                        IconButton(onClick = {
                            if (isSpeaking) {
                                ttsEngine?.stop()
                                isSpeaking = false
                            } else {
                                val textToSpeak = if (title.isNotBlank()) "$title. $content" else content
                                if (textToSpeak.isNotBlank()) {
                                    if (ttsEngine == null) {
                                        ttsEngine = TextToSpeech(context) { status ->
                                            if (status == TextToSpeech.SUCCESS) {
                                                ttsEngine?.language = Locale.getDefault()
                                                ttsEngine?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "NOTE_TTS")
                                                isSpeaking = true
                                            }
                                        }
                                    } else {
                                        ttsEngine?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "NOTE_TTS")
                                        isSpeaking = true
                                    }
                                    Toast.makeText(context, "Reading note aloud...", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop Reading" else "Listen to Note",
                                tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // 2. Compact Edit Button
                        FilledTonalButton(
                            onClick = { isReadOnly = false },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        }

                        // 3. Overflow 3-Dots Menu (Prevents TopAppBar collapsing on mobile)
                        var showMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Note Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Unpin Note" else "Pin Note") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = null,
                                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        isPinned = !isPinned
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text(if (isEncrypted) "Unlock (Decrypt Note)" else "Lock Note (Encrypt AES-256)") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isEncrypted) Icons.Default.LockOpen else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (isEncrypted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        if (!isEncrypted) {
                                            if (!VaultCryptoManager.isVaultPinSet(context)) {
                                                showSetPinDialogInEditor = true
                                            } else {
                                                isEncrypted = true
                                                val cipher = VaultCryptoManager.encryptNoteContent(content.trim())
                                                onSave(
                                                    title.trim(),
                                                    cipher,
                                                    selectedProjectId,
                                                    selectedTaskId,
                                                    selectedColorHex,
                                                    isPinned,
                                                    reminderTimeMillis,
                                                    reminderMode,
                                                    true
                                                )
                                                Toast.makeText(context, "Note is now locked & encrypted!", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            isEncrypted = false
                                            onSave(
                                                title.trim(),
                                                content.trim(),
                                                selectedProjectId,
                                                selectedTaskId,
                                                selectedColorHex,
                                                isPinned,
                                                reminderTimeMillis,
                                                reminderMode,
                                                false
                                            )
                                            Toast.makeText(context, "Note lock removed", Toast.LENGTH_SHORT).show()
                                        }
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text(if (reminderTimeMillis != null) "Edit Reminder" else "Set Reminder") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (reminderMode) {
                                                ReminderManager.MODE_CALL -> Icons.Default.Call
                                                else -> Icons.Default.Notifications
                                            },
                                            contentDescription = null,
                                            tint = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showReminderDialog = true
                                        showMoreMenu = false
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text("Copy Note") },
                                    leadingIcon = {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                                    },
                                    onClick = {
                                        val copyText = if (title.isNotBlank()) "$title\n\n$content" else content
                                        clipboardManager.setText(AnnotatedString(copyText))
                                        Toast.makeText(context, "Note copied to clipboard", Toast.LENGTH_SHORT).show()
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Share Note") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Share, contentDescription = null)
                                    },
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, title)
                                            putExtra(Intent.EXTRA_TEXT, if (title.isNotBlank()) "$title\n\n$content" else content)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Note via"))
                                        showMoreMenu = false
                                    }
                                )

                                if (noteToEdit != null) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Delete Note", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onDelete(noteToEdit.note.id)
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Edit Mode Actions: Pin, Overflow More menu, Save
                        IconButton(onClick = { isPinned = !isPinned }) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = "Pin Note",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }

                        var showEditMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showEditMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Note Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            DropdownMenu(
                                expanded = showEditMoreMenu,
                                onDismissRequest = { showEditMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isEncrypted) "Remove Lock" else "Encrypt & Lock") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isEncrypted) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = if (isEncrypted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        if (!isEncrypted) {
                                            if (!VaultCryptoManager.isVaultPinSet(context)) {
                                                showSetPinDialogInEditor = true
                                            } else {
                                                isEncrypted = true
                                                Toast.makeText(context, "Note will be encrypted with AES-256 on save", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            isEncrypted = false
                                            Toast.makeText(context, "Encryption turned off", Toast.LENGTH_SHORT).show()
                                        }
                                        showEditMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text(if (reminderTimeMillis != null) "Edit Reminder" else "Set Reminder") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (reminderMode) {
                                                ReminderManager.MODE_CALL -> Icons.Default.Call
                                                else -> Icons.Default.Notifications
                                            },
                                            contentDescription = null,
                                            tint = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showReminderDialog = true
                                        showEditMoreMenu = false
                                    }
                                )

                                if (noteToEdit != null) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Delete Note", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        },
                                        onClick = {
                                            showEditMoreMenu = false
                                            onDelete(noteToEdit.note.id)
                                        }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val finalReminderTime = when (selectedPreset) {
                                    "5s" -> System.currentTimeMillis() + 5_000L
                                    "15m" -> System.currentTimeMillis() + 15 * 60_000L
                                    "1h" -> System.currentTimeMillis() + 60 * 60_000L
                                    "tonight" -> tonight8Pm
                                    else -> reminderTimeMillis
                                }
                                val finalContent = if (isEncrypted) {
                                    VaultCryptoManager.encryptNoteContent(content.trim())
                                } else {
                                    content.trim()
                                }
                                onSave(
                                    title.trim(),
                                    finalContent,
                                    selectedProjectId,
                                    selectedTaskId,
                                    selectedColorHex,
                                    isPinned,
                                    finalReminderTime,
                                    reminderMode,
                                    isEncrypted
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = noteBgColor ?: MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = noteBgColor ?: MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            if (isReadOnly) {
                // Read-Only Clean Viewing Mode
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Active Text-To-Speech Speaking Banner
                        if (isSpeaking) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .clickable {
                                        ttsEngine?.stop()
                                        isSpeaking = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Reading note aloud...",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = "Stop",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (title.isNotBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            )
                        }

                        // Top Stats & Badges Bar (Intelligently uses all top vertical space)
                        val wordCount = remember(content) {
                            if (content.isBlank()) 0 else content.trim().split("\\s+".toRegex()).size
                        }
                        val readTimeMin = remember(wordCount) { (wordCount / 180).coerceAtLeast(1) }
                        val charCount = remember(content) { content.length }
                        val selectedProj = projects.find { it.id == selectedProjectId }
                        val selectedTask = allTasks.find { it.task.id == selectedTaskId }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "📊 $wordCount words • ${readTimeMin}m read",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            if (selectedProj != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "📁 " + selectedProj.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (selectedTask != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "✓ " + selectedTask.task.taskName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isEncrypted) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "Encrypted",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            if (reminderTimeMillis != null) {
                                val rIcon = when (reminderMode) {
                                    ReminderManager.MODE_ALARM -> "⏰"
                                    ReminderManager.MODE_CALL -> "📞"
                                    else -> "🔔"
                                }
                                val rText = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(reminderTimeMillis!!))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.clickable { showReminderDialog = true }
                                ) {
                                    Text(
                                        text = "$rIcon $rText",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(bottom = 14.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        )

                        if (content.isNotBlank()) {
                            Text(
                                text = content,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 26.sp,
                                    fontSize = 16.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "No additional text content. Tap 'Edit' to add details.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                }
            } else {
                if (isEncrypted) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "End-to-End Encrypted (AES-256-GCM) • Private & Secure",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Note Title (Large Frameless Input)
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = {
                        Text(
                            "Title",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Full Canvas Body Field (Expandable, fills available screen)
                TextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = {
                        Text(
                            "Start typing your note, ideas, meeting summary, or checklist...",
                            style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // Bottom Properties & Color Dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Color Palette Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Color:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.outline
                        )

                        NOTE_COLORS.forEach { (_, hex) ->
                            val isSelected = selectedColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hex != null) Color(android.graphics.Color.parseColor(hex))
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }

                    // Links to Project and Task Chips Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Link to Project Chip
                        val selectedProj = projects.find { it.id == selectedProjectId }
                        ExposedDropdownMenuBox(
                            expanded = isProjectDropdownExpanded,
                            onExpandedChange = { isProjectDropdownExpanded = !isProjectDropdownExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .clickable { isProjectDropdownExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = selectedProj?.name ?: "Link Project",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isProjectDropdownExpanded)
                                }
                            }

                            ExposedDropdownMenu(
                                expanded = isProjectDropdownExpanded,
                                onDismissRequest = { isProjectDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("No Project (Standalone)") },
                                    onClick = {
                                        selectedProjectId = null
                                        isProjectDropdownExpanded = false
                                    }
                                )
                                projects.forEach { proj ->
                                    DropdownMenuItem(
                                        text = { Text(proj.name) },
                                        onClick = {
                                            selectedProjectId = proj.id
                                            isProjectDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Link to Task Chip
                        val selectedTask = allTasks.find { it.task.id == selectedTaskId }
                        ExposedDropdownMenuBox(
                            expanded = isTaskDropdownExpanded,
                            onExpandedChange = { isTaskDropdownExpanded = !isTaskDropdownExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .clickable { isTaskDropdownExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = selectedTask?.task?.taskName ?: "Link Task",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isTaskDropdownExpanded)
                                }
                            }

                            ExposedDropdownMenu(
                                expanded = isTaskDropdownExpanded,
                                onDismissRequest = { isTaskDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("No Task (Standalone)") },
                                    onClick = {
                                        selectedTaskId = null
                                        isTaskDropdownExpanded = false
                                    }
                                )
                                allTasks.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t.task.taskName) },
                                        onClick = {
                                            selectedTaskId = t.task.id
                                            isTaskDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Lock & Encrypt Toggle Card (Modern Discovery)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isEncrypted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!isEncrypted) {
                                    if (!VaultCryptoManager.isVaultPinSet(context)) {
                                        showSetPinDialogInEditor = true
                                    } else {
                                        isEncrypted = true
                                        Toast.makeText(context, "Note will be encrypted on save", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    isEncrypted = false
                                    Toast.makeText(context, "Encryption turned off", Toast.LENGTH_SHORT).show()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isEncrypted) Icons.Filled.Lock else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = if (isEncrypted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isEncrypted) "Lock Enabled (AES-256-GCM)" else "Encrypt & Lock Note",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isEncrypted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isEncrypted) "Protected with hardware-backed key & vault PIN" else "Protect passwords or confidential details",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Switch(
                                checked = isEncrypted,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (!VaultCryptoManager.isVaultPinSet(context)) {
                                            showSetPinDialogInEditor = true
                                        } else {
                                            isEncrypted = true
                                        }
                                    } else {
                                        isEncrypted = false
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showSetPinDialogInEditor) {
            SetVaultPinDialog(
                onDismiss = { showSetPinDialogInEditor = false },
                onPinSet = {
                    showSetPinDialogInEditor = false
                    isEncrypted = true
                    Toast.makeText(context, "Note will be encrypted on save", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}


@Composable
private fun QuickAddNoteInputBar(
    selectedProjectId: String?,
    focusRequester: FocusRequester,
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit,
    onAddNote: (title: String, projectId: String?) -> Unit
) {
    var quickAddNoteText by remember { mutableStateOf("") }

    val submitNote = {
        if (quickAddNoteText.isNotBlank()) {
            onAddNote(quickAddNoteText.trim(), selectedProjectId)
            quickAddNoteText = ""
        }
    }

    LaunchedEffect(quickAddNoteText) {
        onQuickAddStateChanged(quickAddNoteText.isNotBlank(), submitNote)
    }

    DisposableEffect(Unit) {
        onDispose {
            onQuickAddStateChanged(false) {}
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "noteIndicator")
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "noteArrow"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (quickAddNoteText.isNotBlank()) {
            androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = quickAddNoteText,
                    onValueChange = { quickAddNoteText = it },
                    placeholder = {
                        Text(
                            "Quick add note...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.outline)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { submitNote() }
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            AnimatedVisibility(
                visible = quickAddNoteText.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(y = arrowOffset.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Tap (+) below or press Enter to add note",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(y = arrowOffset.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SetVaultPinDialog(
    onDismiss: () -> Unit,
    onPinSet: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Set Vault PIN", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Create a 4-digit PIN to secure and encrypt your private notes with AES-256-GCM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { pin = it; errorText = null } },
                    label = { Text("Enter 4-digit PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { confirmPin = it; errorText = null } },
                    label = { Text("Confirm PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length < 4) {
                        errorText = "PIN must be at least 4 digits"
                    } else if (pin != confirmPin) {
                        errorText = "PINs do not match"
                    } else {
                        VaultCryptoManager.setVaultPin(context, pin)
                        Toast.makeText(context, "Vault PIN created successfully!", Toast.LENGTH_SHORT).show()
                        onPinSet()
                    }
                }
            ) {
                Text("Set PIN & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UnlockVaultPinDialog(
    noteTitle: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Unlock Encrypted Note", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This note \"${if (noteTitle.isBlank()) "Untitled Note" else noteTitle}\" is protected with AES-256-GCM encryption. Enter your Vault PIN to unlock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            pin = it
                            errorText = null
                        }
                    },
                    label = { Text("Vault PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (VaultCryptoManager.verifyVaultPin(context, pin)) {
                        onUnlocked()
                    } else {
                        errorText = "Incorrect Vault PIN. Please try again."
                    }
                }
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
