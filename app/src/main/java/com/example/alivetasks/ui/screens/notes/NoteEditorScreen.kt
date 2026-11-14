package com.example.alivetasks.ui.screens.notes

import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.TaskSheetContent
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import com.example.alivetasks.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenNoteEditor(
    noteToEdit: NoteWithRelatedNames?,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    onSave: (title: String, content: String, projectId: String?, taskId: String?, colorHex: String?, isPinned: Boolean, reminderTimeMillis: Long?, reminderMode: String, isEncrypted: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    presetTitle: String? = null,
    presetContent: String? = null
) {
    BackHandler { onBack() }
    val colors = AppTheme.colors
    val context = LocalContext.current
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()

    var selectedProjectForDetails by remember { mutableStateOf<ProjectWithStats?>(null) }
    var selectedTaskForDetails by remember { mutableStateOf<TaskWithRelatedNames?>(null) }
    var isEncrypted by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.isEncrypted ?: false) }
    var title by remember(noteToEdit?.note?.id, presetTitle) { mutableStateOf(noteToEdit?.note?.title ?: (presetTitle ?: "")) }
    var content by remember(noteToEdit?.note?.id, presetContent) {
        mutableStateOf(
            if (noteToEdit?.note?.isEncrypted == true) {
                VaultCryptoManager.decryptNoteContent(noteToEdit.note.content)
            } else {
                noteToEdit?.note?.content ?: (presetContent ?: "")
            }
        )
    }
    var showSetPinDialogInEditor by remember { mutableStateOf(false) }
    var selectedProjectId by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.projectId) }
    var selectedTaskId by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.taskId) }
    var selectedColorHex by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.colorHex) }
    var isPinned by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.isPinned ?: false) }
    var reminderTimeMillis by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.reminderTimeMillis) }
    var reminderMode by remember(noteToEdit?.note?.id) {
        mutableStateOf(noteToEdit?.note?.reminderMode ?: ReminderManager.MODE_NOTIFICATION)
    }
    var showReminderDialog by remember { mutableStateOf(false) }
    var isReadOnly by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit != null) }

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

    var showProjectPickerDialog by remember { mutableStateOf(false) }
    var showTaskPickerDialog by remember { mutableStateOf(false) }

    val isDark = colors.isDark
    val cardBgColor = remember(selectedColorHex, colors) {
        colors.tintedCardBackground(selectedColorHex)
    }
    val cardBorder = remember(selectedColorHex, colors) {
        colors.tintedCardBorder(selectedColorHex)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    Text(
                        text = "Notes",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(38.dp)
                            .clickable { onBack() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.ArrowLeft,
                                contentDescription = "Back to Notes",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                actions = {
                    if (isReadOnly) {
                        // TTS Audio Listen Button
                        Surface(
                            shape = CircleShape,
                            color = if (isSpeaking) colors.actionPillBackground else colors.circleButtonBackground,
                            border = if (isSpeaking) null else colors.circleButtonBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable {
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
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ModernIcons.Speaker,
                                    contentDescription = if (isSpeaking) "Stop Reading" else "Listen to Note",
                                    tint = if (isSpeaking) colors.actionPillContent else colors.circleButtonTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Overflow 3-Dots Menu Button
                        var showMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = colors.circleButtonBackground,
                                border = colors.circleButtonBorder,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { showMoreMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Note Options",
                                        tint = colors.circleButtonTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Unpin Note" else "Pin Note") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = ModernIcons.Pin,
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
                                            imageVector = if (isEncrypted) ModernIcons.LockOpen else ModernIcons.Lock,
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
                                            imageVector = ModernIcons.Clock,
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
                                        Icon(ModernIcons.Copy, contentDescription = null, modifier = Modifier.size(18.dp))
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
                                        Icon(ModernIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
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
                                            Icon(ModernIcons.Trash, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onDelete(noteToEdit.note.id)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Edit Button Pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(38.dp)
                                .clickable { isReadOnly = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.PenNib,
                                    contentDescription = null,
                                    tint = colors.actionPillContent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = colors.actionPillContent
                                )
                            }
                        }
                    } else {
                        // Edit Mode Actions: Pin, Overflow menu, Save
                        Surface(
                            shape = CircleShape,
                            color = if (isPinned) colors.actionPillBackground else colors.circleButtonBackground,
                            border = if (isPinned) null else colors.circleButtonBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { isPinned = !isPinned }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ModernIcons.Pin,
                                    contentDescription = "Pin Note",
                                    tint = if (isPinned) colors.actionPillContent else colors.circleButtonTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        var showEditMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = colors.circleButtonBackground,
                                border = colors.circleButtonBorder,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { showEditMoreMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Note Options",
                                        tint = colors.circleButtonTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showEditMoreMenu,
                                onDismissRequest = { showEditMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Copy Note") },
                                    leadingIcon = {
                                        Icon(ModernIcons.Copy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        val copyText = if (title.isNotBlank()) "$title\n\n$content" else content
                                        clipboardManager.setText(AnnotatedString(copyText))
                                        Toast.makeText(context, "Note copied to clipboard", Toast.LENGTH_SHORT).show()
                                        showEditMoreMenu = false
                                    }
                                )

                                if (noteToEdit != null) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Delete Note", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(ModernIcons.Trash, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showEditMoreMenu = false
                                            onDelete(noteToEdit.note.id)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Save Capsule Button
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(38.dp)
                                .clickable {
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
                                        reminderTimeMillis,
                                        reminderMode,
                                        isEncrypted
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Check,
                                    contentDescription = null,
                                    tint = colors.actionPillContent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = colors.actionPillContent
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.screenBackground
                )
            )
        },
        containerColor = colors.screenBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBgColor,
                border = cardBorder,
                shadowElevation = if (isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isReadOnly) {
                    NoteReadOnlyContent(
                        title = title,
                        content = content,
                        isSpeaking = isSpeaking,
                        isDark = isDark,
                        selectedProjectId = selectedProjectId,
                        selectedTaskId = selectedTaskId,
                        isEncrypted = isEncrypted,
                        reminderTimeMillis = reminderTimeMillis,
                        projects = projects,
                        allTasks = allTasks,
                        onStopSpeaking = {
                            ttsEngine?.stop()
                            isSpeaking = false
                        },
                        onProjectClick = { proj ->
                            selectedProjectForDetails = projectsWithStats.find { it.project.id == proj.id }
                                ?: ProjectWithStats(
                                    project = proj,
                                    totalTasks = allTasks.count { it.task.projectId == proj.id },
                                    completedTasks = allTasks.count { it.task.projectId == proj.id && it.task.status == UiConstants.TaskStatus.DONE }
                                )
                        },
                        onTaskClick = { task ->
                            selectedTaskForDetails = task
                        }
                    )
                } else {
                    NoteEditContent(
                        title = title,
                        onTitleChange = { title = it },
                        content = content,
                        onContentChange = { content = it },
                        isEncrypted = isEncrypted,
                        isDark = isDark,
                        selectedProjectId = selectedProjectId,
                        selectedTaskId = selectedTaskId,
                        reminderTimeMillis = reminderTimeMillis,
                        projects = projects,
                        allTasks = allTasks,
                        onOpenReminderDialog = { showReminderDialog = true },
                        onToggleEncryption = {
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
                        },
                        onOpenProjectPicker = { showProjectPickerDialog = true },
                        onClearProject = { selectedProjectId = null },
                        onOpenTaskPicker = { showTaskPickerDialog = true },
                        onClearTask = { selectedTaskId = null },
                        onClearReminder = { reminderTimeMillis = null }
                    )
                }
            }
        }

        if (showReminderDialog) {
            NoteReminderScheduleDialog(
                reminderMode = reminderMode,
                onReminderModeChange = { reminderMode = it },
                reminderTimeMillis = reminderTimeMillis,
                onReminderTimeChange = { reminderTimeMillis = it },
                onDismiss = { showReminderDialog = false }
            )
        }

        if (showProjectPickerDialog) {
            ProjectPickerDialog(
                projects = projects,
                allTasks = allTasks,
                selectedProjectId = selectedProjectId,
                onSelectProject = { selectedProjectId = it },
                onDismiss = { showProjectPickerDialog = false }
            )
        }

        if (showTaskPickerDialog) {
            TaskPickerDialog(
                allTasks = allTasks,
                selectedTaskId = selectedTaskId,
                onSelectTask = { selectedTaskId = it },
                onDismiss = { showTaskPickerDialog = false }
            )
        }

        // Project Detail Bottom Sheet
        if (selectedProjectForDetails != null) {
            val allNotes by mainViewModel.notes.collectAsStateWithLifecycle()
            ProjectDetailSheet(
                projectWithStats = selectedProjectForDetails!!,
                allTasks = allTasks,
                allNotes = allNotes,
                mainViewModel = mainViewModel,
                onDismiss = { selectedProjectForDetails = null },
                onTaskStatusChange = { taskId, isDone ->
                    mainViewModel.updateTaskStatus(taskId, isDone)
                },
                onEditTask = { task ->
                    selectedProjectForDetails = null
                    selectedTaskForDetails = task
                },
                onAddTask = {
                    selectedProjectForDetails = null
                },
                onOpenNote = { _ ->
                    selectedProjectForDetails = null
                }
            )
        }

        // Task Detail Bottom Sheet
        if (selectedTaskForDetails != null) {
            val taskSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { selectedTaskForDetails = null },
                sheetState = taskSheetState,
                modifier = Modifier.statusBarsPadding(),
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                TaskSheetContent(
                    taskToEdit = selectedTaskForDetails,
                    onDismissRequest = { selectedTaskForDetails = null },
                    onSave = { originalTask, name, description, startDate, endDate, projectId, priority, subtasksJson, reminderTimeMillis, reminderMode, startTime, endTime, recurrenceRule ->
                        if (originalTask != null) {
                            mainViewModel.updateTask(
                                taskToUpdate = originalTask,
                                newName = name,
                                newDescription = description,
                                newStartDate = startDate,
                                newEndDate = endDate,
                                newProjectId = projectId,
                                newPriority = priority,
                                newSubtasksJson = subtasksJson,
                                reminderTimeMillis = reminderTimeMillis,
                                reminderMode = reminderMode,
                                startTime = startTime,
                                endTime = endTime,
                                newRecurrenceRule = recurrenceRule
                            )
                        }
                        selectedTaskForDetails = null
                    },
                    onDelete = { taskId ->
                        mainViewModel.deleteTask(taskId)
                        selectedTaskForDetails = null
                    },
                    projects = projects
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteReadOnlyContent(
    title: String,
    content: String,
    isSpeaking: Boolean,
    isDark: Boolean,
    selectedProjectId: String?,
    selectedTaskId: String?,
    isEncrypted: Boolean,
    reminderTimeMillis: Long?,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    onStopSpeaking: () -> Unit,
    onProjectClick: (Project) -> Unit,
    onTaskClick: (TaskWithRelatedNames) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    SelectionContainer {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            if (isSpeaking) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xFF32303A) else Color(0xFFF0EBE5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clickable { onStopSpeaking() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Speaker,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Reading note aloud...",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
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
                        .padding(bottom = 10.dp)
                )
            }

            val wordCount = remember(content) {
                if (content.isBlank()) 0 else content.trim().split("\\s+".toRegex()).size
            }
            val readTimeMin = remember(wordCount) { (wordCount / 180).coerceAtLeast(1) }
            val selectedProj = projects.find { it.id == selectedProjectId }
            val selectedTask = allTasks.find { it.task.id == selectedTaskId }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Word Count & Read Time Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Sparkle,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "$wordCount words • ${readTimeMin}m read",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = colors.textPrimary
                        )
                    }
                }

                // Project Pill
                if (selectedProj != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier.clickable { onProjectClick(selectedProj) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = ProjectIcons.getIcon(selectedProj.iconName, selectedProj.name, selectedProj.description),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = selectedProj.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // Task Pill
                if (selectedTask != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier.clickable { onTaskClick(selectedTask) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedTasks,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = selectedTask.task.taskName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Encrypted Security Badge
                if (isEncrypted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFEFF6FF)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Lock,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Encrypted",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = Color(0xFF60A5FA)
                            )
                        }
                    }
                }

                // Reminder Badge
                if (reminderTimeMillis != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Clock,
                                contentDescription = null,
                                tint = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1),
                                modifier = Modifier.size(13.dp)
                            )
                            val reminderText = run {
                                val isToday = android.text.format.DateUtils.isToday(reminderTimeMillis)
                                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(reminderTimeMillis))
                                if (isToday) "Today, $timeStr" else {
                                    val dStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(reminderTimeMillis))
                                    "$dStr, $timeStr"
                                }
                            }
                            Text(
                                text = reminderText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(bottom = 16.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
            )

            if (content.isNotBlank()) {
                NoteMarkdownRenderer(
                    content = content,
                    modifier = Modifier.fillMaxWidth()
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
}

@Composable
fun NoteEditContent(
    title: String,
    onTitleChange: (String) -> Unit,
    content: String,
    onContentChange: (String) -> Unit,
    isEncrypted: Boolean,
    isDark: Boolean,
    selectedProjectId: String?,
    selectedTaskId: String?,
    reminderTimeMillis: Long?,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    onOpenReminderDialog: () -> Unit,
    onToggleEncryption: () -> Unit,
    onOpenProjectPicker: () -> Unit,
    onClearProject: () -> Unit,
    onOpenTaskPicker: () -> Unit,
    onClearTask: () -> Unit,
    onClearReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val selectedProj = projects.find { it.id == selectedProjectId }
    val selectedTask = allTasks.find { it.task.id == selectedTaskId }
    val hasReminder = reminderTimeMillis != null

    var contentValue by remember {
        mutableStateOf(TextFieldValue(text = content, selection = TextRange(content.length)))
    }

    LaunchedEffect(content) {
        if (content != contentValue.text) {
            contentValue = contentValue.copy(text = content)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .imePadding()
    ) {
        if (isEncrypted) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "End-to-End Encrypted (AES-256-GCM) • Private & Secure",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Title Field with Action Icons sticking to the right corner
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            TextField(
                value = title,
                onValueChange = onTitleChange,
                placeholder = {
                    Text(
                        "Title",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textMuted.copy(alpha = 0.45f)
                        )
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    color = colors.textPrimary
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.actionPillBackground
                ),
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 4
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 2.dp)
            ) {
                // Reminder Icon Button
                Surface(
                    shape = CircleShape,
                    color = if (hasReminder) {
                        if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                    } else colors.secondaryPillBackground,
                    border = if (hasReminder) null else colors.secondaryPillBorder,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { onOpenReminderDialog() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.Bell,
                            contentDescription = if (hasReminder) "Edit Reminder" else "Set Reminder",
                            modifier = Modifier.size(17.dp),
                            tint = if (hasReminder) {
                                if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                            } else colors.textSecondary
                        )
                    }
                }

                // Lock Icon Button (sticking to the far right corner)
                Surface(
                    shape = CircleShape,
                    color = if (isEncrypted) {
                        if (colors.isDark) Color(0xFF1E293B) else Color(0xFFEFF6FF)
                    } else colors.secondaryPillBackground,
                    border = if (isEncrypted) null else colors.secondaryPillBorder,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { onToggleEncryption() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isEncrypted) ModernIcons.Lock else ModernIcons.LockOpen,
                            contentDescription = if (isEncrypted) "Encrypted Note" else "Lock Note",
                            modifier = Modifier.size(17.dp),
                            tint = if (isEncrypted) Color(0xFF60A5FA) else colors.textSecondary
                        )
                    }
                }
            }
        }

        // Inline Metadata Properties Bar (Projects & Tasks)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Project Pill
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedProj != null) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                    border = if (selectedProj != null) colors.cardBorder else colors.secondaryPillBorder,
                    modifier = Modifier.clickable { onOpenProjectPicker() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedFolder,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (selectedProj != null) colors.textPrimary else colors.textSecondary
                        )
                        Text(
                            text = selectedProj?.name ?: "Add Project",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selectedProj != null) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.5.sp
                            ),
                            color = if (selectedProj != null) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedProj != null) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Project",
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onClearProject() },
                                tint = colors.textMuted
                            )
                        }
                    }
                }
            }

            // Task Pill
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTask != null) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                    border = if (selectedTask != null) colors.cardBorder else colors.secondaryPillBorder,
                    modifier = Modifier.clickable { onOpenTaskPicker() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedTasks,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (selectedTask != null) colors.textPrimary else colors.textSecondary
                        )
                        Text(
                            text = selectedTask?.task?.taskName ?: "Link Task",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selectedTask != null) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.5.sp
                            ),
                            color = if (selectedTask != null) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedTask != null) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Task",
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onClearTask() },
                                tint = colors.textMuted
                            )
                        }
                    }
                }
            }

            // Active Reminder Pill
            if (hasReminder) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE),
                        modifier = Modifier.clickable { onOpenReminderDialog() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Clock,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                            )
                            val reminderText = run {
                                val isToday = android.text.format.DateUtils.isToday(reminderTimeMillis)
                                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(reminderTimeMillis))
                                if (isToday) "Today, $timeStr" else {
                                    val dStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(reminderTimeMillis))
                                    "$dStr, $timeStr"
                                }
                            }
                            Text(
                                text = reminderText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                            )
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Reminder",
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onClearReminder() },
                                tint = colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
        )

        // Content Body Field
        TextField(
            value = contentValue,
            onValueChange = {
                contentValue = it
                if (it.text != content) {
                    onContentChange(it.text)
                }
            },
            placeholder = {
                Text(
                    "Start typing your note, ideas, meeting summary, or checklist...",
                    style = MaterialTheme.typography.bodyLarge.copy(color = colors.textMuted.copy(alpha = 0.5f))
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 24.sp,
                color = colors.textPrimary
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.actionPillBackground
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Modern Markdown Formatting Toolbar (docked right above keyboard)
        NoteFormattingBar(
            contentValue = contentValue,
            onContentValueChange = {
                contentValue = it
                onContentChange(it.text)
            },
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
