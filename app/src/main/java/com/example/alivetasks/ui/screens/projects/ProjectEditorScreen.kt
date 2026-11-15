package com.example.alivetasks.ui.screens.projects

import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Composable
internal fun ProjectEditorScreen(
    project: Project,
    isNew: Boolean,
    mainViewModel: MainViewModel,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    milestones: List<ProjectMilestone>,
    onBack: () -> Unit,
    onNewTask: () -> Unit,
    onNewNote: () -> Unit,
    onSave: (Project, Set<String>, Set<String>, List<ProjectMilestone>, List<ProjectAttachment>, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val existingAttachments by remember(project.id, mainViewModel) { mainViewModel.observeProjectAttachments(project.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var name by remember(project.id) { mutableStateOf(project.name) }
    var why by remember(project.id) { mutableStateOf(project.description.orEmpty()) }
    var colorHex by remember(project.id) { mutableStateOf(project.colorHex ?: NotesTokens.ProjectPalette.first().hex) }
    var iconName by remember(project.id) { mutableStateOf(project.iconName ?: ProjectIcons.ALL.first().id) }
    var status by remember(project.id) { mutableStateOf(project.status) }
    var priority by remember(project.id) { mutableStateOf(project.priority ?: "MEDIUM") }
    var startDate by remember(project.id) { mutableStateOf(project.startDate) }
    var endDate by remember(project.id) { mutableStateOf(project.endDate) }
    var taskIds by remember(project.id) { mutableStateOf(allTasks.filter { it.task.projectId == project.id }.map { it.task.id }.toSet()) }
    var noteIds by remember(project.id) { mutableStateOf(allNotes.filter { it.note.projectId == project.id }.map { it.note.id }.toSet()) }
    var milestoneDrafts by remember(project.id, milestones) { mutableStateOf(milestones.toList()) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var linkTarget by remember { mutableStateOf<String?>(null) }
    var addMilestone by remember { mutableStateOf(false) }
    var showAttachmentTray by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkDraft by remember { mutableStateOf("") }
    var attachmentDrafts by remember(project.id, existingAttachments) { mutableStateOf(existingAttachments) }
    val accent = projectAccent(colorHex)
    val isDirty = name.trim() != project.name ||
        why.trim().ifBlank { null } != project.description ||
        colorHex != (project.colorHex ?: NotesTokens.ProjectPalette.first().hex) ||
        iconName != (project.iconName ?: ProjectIcons.ALL.first().id) ||
        status != project.status ||
        priority != (project.priority ?: "MEDIUM") ||
        startDate != project.startDate ||
        endDate != project.endDate ||
        taskIds != allTasks.filter { it.task.projectId == project.id }.map { it.task.id }.toSet() ||
        noteIds != allNotes.filter { it.note.projectId == project.id }.map { it.note.id }.toSet() ||
        milestoneDrafts != milestones ||
        attachmentDrafts != existingAttachments

    fun saveLocalAttachment(kind: String, uri: Uri, displayName: String, sizeBytes: Long? = null) {
        attachmentDrafts = attachmentDrafts + ProjectAttachment(
            projectId = project.id,
            kind = kind,
            uriOrUrl = uri.toString(),
            name = displayName,
            sizeBytes = sizeBytes
        )
    }

    fun copyUriToProjectStorage(uri: Uri, kind: String) {
        runCatching {
            val displayName = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: kind.lowercase()
            val folder = File(context.filesDir, "project-attachments").apply { mkdirs() }
            val extension = displayName.substringAfterLast('.', "bin").take(8)
            val target = File(folder, "${kind.lowercase()}-${UUID.randomUUID()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Could not open selected file")
            saveLocalAttachment(kind, Uri.fromFile(target), displayName, target.length())
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) copyUriToProjectStorage(uri, "PHOTO")
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) copyUriToProjectStorage(uri, "FILE")
    }
    val scanCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) runCatching {
            val folder = File(context.filesDir, "project-attachments").apply { mkdirs() }
            val target = File(folder, "scan-${UUID.randomUUID()}.jpg")
            FileOutputStream(target).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            saveLocalAttachment("SCAN", Uri.fromFile(target), target.name, target.length())
        }
    }

    fun currentProject(): Project = project.copy(
        name = name.trim(),
        description = why.trim().ifBlank { null },
        colorHex = colorHex,
        iconName = iconName,
        status = status,
        priority = priority,
        startDate = startDate,
        endDate = endDate,
        createdTime = if (isNew) System.currentTimeMillis() else project.createdTime,
        lastEditedTime = System.currentTimeMillis()
    )

    fun saveDraft(onSaved: () -> Unit) {
        if (name.isNotBlank()) onSave(currentProject(), taskIds, noteIds, milestoneDrafts, attachmentDrafts, onSaved)
    }

    LaunchedEffect(allTasks, project.id) {
        taskIds = taskIds + allTasks.filter { it.task.projectId == project.id }.map { it.task.id }
    }
    LaunchedEffect(allNotes, project.id) {
        noteIds = noteIds + allNotes.filter { it.note.projectId == project.id }.map { it.note.id }
    }
    BackHandler(onBack = onBack)

    ProjectAmbientBackground(accent) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EditorCloseButton(onBack)
            Column(Modifier.weight(1f)) {
                Text(if (isNew) "New project" else "Editing project", color = NotesTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        isDirty -> "Unsaved changes"
                        isNew -> "Not saved yet"
                        else -> "No changes yet"
                    },
                    color = NotesTokens.TextTertiary,
                    fontSize = 10.5.sp
                )
            }
            Button(
                onClick = { saveDraft {} },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)
            ) { Text(if (isNew) "Create" else "Save", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            item {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(color = NotesTokens.TextPrimary, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.6).sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(projectAccent(colorHex)),
                    decorationBox = { inner -> Box { if (name.isBlank()) Text("Project name", color = NotesTokens.TextTertiary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold); inner() } }
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Surface(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).clickable { showColorPicker = true }, color = NotesTokens.Surface, shape = RoundedCornerShape(11.dp), border = BorderStroke(1.dp, NotesTokens.WhiteOverlay6)) {
                        Box(contentAlignment = Alignment.Center) { Box(Modifier.size(16.dp).background(projectAccent(colorHex), CircleShape)) }
                    }
                    Surface(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).clickable { showIconPicker = true }, color = NotesTokens.Surface, shape = RoundedCornerShape(11.dp), border = BorderStroke(1.dp, NotesTokens.WhiteOverlay6)) {
                        Box(contentAlignment = Alignment.Center) { androidx.compose.material3.Icon(ProjectIcons.getIcon(iconName, name, why), null, tint = projectAccent(colorHex), modifier = Modifier.size(19.dp)) }
                    }
                    FieldPill(statusName(status), statusAccent(status), Modifier.weight(1f)) { linkTarget = "STATUS" }
                    FieldPill(priorityName(priority), priorityAccent(priority), Modifier.weight(.8f)) { linkTarget = "PRIORITY" }
                }
            }

            item {
                Surface(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(11.dp)).clickable {
                    val initial = runCatching { LocalDate.parse(startDate ?: endDate) }.getOrDefault(LocalDate.now())
                    DatePickerDialog(context, { _, year, month, day ->
                        val date = LocalDate.of(year, month + 1, day).toString()
                        if (startDate.isNullOrBlank() || endDate != null) { startDate = date; endDate = null } else endDate = date
                    }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
                }, color = NotesTokens.Surface, shape = RoundedCornerShape(11.dp), border = BorderStroke(1.dp, NotesTokens.WhiteOverlay6)) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        androidx.compose.material3.Icon(Icons.Filled.CalendarMonth, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(15.dp))
                        Text(
                            if (startDate == null && endDate == null) "Set project timeline" else "${startDate?.let(::shortDate) ?: "Start"} → ${endDate?.let(::shortDate) ?: "End date"}",
                            color = NotesTokens.TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text("⌄", color = NotesTokens.TextTertiary, fontSize = 13.sp)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditorSectionTitle("WHY THIS MATTERS")
                    BasicTextField(
                        value = why,
                        onValueChange = { why = it },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = NotesTokens.TextSecondary, fontSize = 13.sp, lineHeight = 19.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(projectAccent(colorHex)),
                        decorationBox = { inner -> Box { if (why.isBlank()) Text("Describe the outcome you want…", color = NotesTokens.TextTertiary, fontSize = 13.sp); inner() } }
                    )
                }
            }

            item {
                EditorSectionHeading("MILESTONES", milestoneDrafts.size, primaryAction = "Add", onPrimary = { addMilestone = true })
            }
            items(milestoneDrafts, key = { it.id }) { milestone ->
                Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(if (milestone.completedAt == null) Icons.Filled.RadioButtonUnchecked else Icons.Filled.Check, null, tint = if (milestone.completedAt == null) projectAccent(colorHex) else NotesTokens.TextTertiary, modifier = Modifier.size(15.dp))
                    Text(milestone.title, color = NotesTokens.TextSecondary, fontSize = 11.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    milestone.plannedAt?.takeIf { it.isNotBlank() }?.let { Text(shortDate(it), color = NotesTokens.TextTertiary, fontSize = 10.sp) }
                    IconButton(onClick = { milestoneDrafts = milestoneDrafts.filterNot { it.id == milestone.id } }, modifier = Modifier.size(30.dp)) {
                        androidx.compose.material3.Icon(Icons.Filled.DeleteOutline, "Remove milestone", tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            item { EditorSectionHeading("TASKS", taskIds.size, "New", "Link existing", { saveDraft(onNewTask) }, { linkTarget = "TASKS" }) }
            items(allTasks.filter { it.task.id in taskIds }, key = { "editor-task-${it.task.id}" }) { task ->
                EditorLinkRow(task.task.taskName, "${task.task.priority} · ${task.task.dueStartDate?.let(::shortDate) ?: "no due date"}", NotesTokens.AccentBlue) {
                    taskIds = taskIds - task.task.id
                }
            }

            item { EditorSectionHeading("NOTES", noteIds.size, "New", "Link existing", { saveDraft(onNewNote) }, { linkTarget = "NOTES" }) }
            items(allNotes.filter { it.note.id in noteIds }, key = { "editor-note-${it.note.id}" }) { note ->
                EditorLinkRow(if (note.note.isEncrypted) "Locked note" else note.note.title, if (note.note.isEncrypted) "Hidden preview" else relativeTouched(note.note.lastEditedTime), NotesTokens.AccentBlue) {
                    noteIds = noteIds - note.note.id
                }
            }

            item {
                EditorSectionHeading("ATTACHMENTS", attachmentDrafts.size, primaryAction = "Add", onPrimary = { showAttachmentTray = true })
                attachmentDrafts.forEach { attachment ->
                    val accent = when (attachment.kind) {
                        "PHOTO" -> NotesTokens.AccentBlue
                        "SCAN" -> NotesTokens.AccentAmber
                        "LINK" -> NotesTokens.AccentGreen
                        else -> NotesTokens.HeartActive
                    }
                    EditorLinkRow(attachment.name, attachment.kind.lowercase().replaceFirstChar(Char::uppercase), accent) {
                        attachmentDrafts = attachmentDrafts.filterNot { it.id == attachment.id }
                    }
                }
            }
            item {
                Text("Tasks and notes linked here remain the same records in their own tabs.", color = NotesTokens.TextFaint, fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
    }

    if (showColorPicker) {
        ProjectColorPickerSheet(colorHex, onDismiss = { showColorPicker = false }, onSelect = { colorHex = it; showColorPicker = false })
    }
    if (showIconPicker) {
        ProjectIconPickerSheet(iconName, onDismiss = { showIconPicker = false }, onSelect = { iconName = it; showIconPicker = false })
    }
    when (linkTarget) {
        "TASKS" -> ProjectLinkSelectionSheet(
            title = "Link tasks",
            subtitle = "Tasks stay in the Tasks tab and are counted once.",
            rows = allTasks.filter { it.task.projectId == null || it.task.projectId == project.id }.map { it.task.id to it.task.taskName },
            selected = taskIds,
            onDismiss = { linkTarget = null },
            onSelected = { taskIds = it; linkTarget = null }
        )
        "NOTES" -> ProjectLinkSelectionSheet(
            title = "Link notes",
            subtitle = "Notes stay in the Notes tab and are not copied.",
            rows = allNotes.filter { it.note.projectId == null || it.note.projectId == project.id }.map { it.note.id to if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled" } },
            selected = noteIds,
            onDismiss = { linkTarget = null },
            onSelected = { noteIds = it; linkTarget = null }
        )
        "STATUS" -> ProjectChoiceSheet("Status", listOf("NOT_STARTED" to "Not started", "IN_PROGRESS" to "In progress", "ON_HOLD" to "On hold", "DONE" to "Done"), status, { linkTarget = null }) { status = it; linkTarget = null }
        "PRIORITY" -> ProjectChoiceSheet("Priority", listOf("HIGH" to "High", "MEDIUM" to "Medium", "LOW" to "Low"), priority, { linkTarget = null }) { priority = it; linkTarget = null }
    }
    if (addMilestone) {
        AddProjectDraftMilestoneSheet(project.id, milestoneDrafts.size, { addMilestone = false }) { milestone ->
            milestoneDrafts = milestoneDrafts + milestone
            addMilestone = false
        }
    }
    if (showAttachmentTray) {
        ProjectEditorAttachmentTray(
            onDismiss = { showAttachmentTray = false },
            onPhoto = { showAttachmentTray = false; photoPicker.launch("image/*") },
            onFile = { showAttachmentTray = false; filePicker.launch(arrayOf("*/*")) },
            onLink = { showAttachmentTray = false; showLinkDialog = true },
            onScan = { showAttachmentTray = false; scanCamera.launch(null) }
        )
    }
    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = NotesTokens.Surface,
            title = { Text("Add link", color = NotesTokens.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = linkDraft,
                    onValueChange = { linkDraft = it },
                    singleLine = true,
                    label = { Text("URL") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val raw = linkDraft.trim()
                    if (raw.isNotBlank()) {
                        val url = if (Uri.parse(raw).scheme.isNullOrBlank()) "https://$raw" else raw
                        saveLocalAttachment("LINK", Uri.parse(url), url)
                        linkDraft = ""
                        showLinkDialog = false
                    }
                }, enabled = linkDraft.isNotBlank()) { Text("Add", color = NotesTokens.AccentBlue) }
            },
            dismissButton = { TextButton(onClick = { showLinkDialog = false }) { Text("Cancel", color = NotesTokens.TextSecondary) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectColorPickerSheet(selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { EditorHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text("Project colour", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Colours identify this project in lists and progress.", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 13.dp))
            NotesTokens.ProjectPalette.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    row.forEach { swatch ->
                        Column(Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelect(swatch.hex) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(30.dp).background(swatch.color, CircleShape), contentAlignment = Alignment.Center) {
                                if (selected.equals(swatch.hex, true)) androidx.compose.material3.Icon(Icons.Filled.Check, "Selected", tint = NotesTokens.Background, modifier = Modifier.size(17.dp))
                            }
                            Text(swatch.label, color = NotesTokens.TextSecondary, fontSize = 9.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectIconPickerSheet(selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { EditorHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text("Project icon", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
            LazyColumn(Modifier.heightIn(max = 390.dp)) {
                items(ProjectIcons.ALL.chunked(5)) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { option ->
                            val chosen = selected == option.id
                            Surface(Modifier.weight(1f).aspectRatio(1f).padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelect(option.id) }, color = if (chosen) NotesTokens.SurfaceRaised else Color.Transparent, shape = RoundedCornerShape(12.dp), border = if (chosen) BorderStroke(1.dp, NotesTokens.AccentBlue.copy(alpha = .6f)) else null) {
                                Box(contentAlignment = Alignment.Center) { androidx.compose.material3.Icon(option.icon, option.label, tint = if (chosen) NotesTokens.AccentBlue else NotesTokens.TextSecondary, modifier = Modifier.size(21.dp)) }
                            }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectLinkSelectionSheet(title: String, subtitle: String, rows: List<Pair<String, String>>, selected: Set<String>, onDismiss: () -> Unit, onSelected: (Set<String>) -> Unit) {
    var draft by remember(selected) { mutableStateOf(selected) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { EditorHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text(title, color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            if (rows.isEmpty()) Text("No unlinked items available.", color = NotesTokens.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(vertical = 18.dp))
            LazyColumn(Modifier.heightIn(max = 260.dp)) {
                items(rows, key = { it.first }) { (id, label) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).clickable { draft = draft.toMutableSet().apply { if (contains(id)) remove(id) else add(id) } }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(draft.contains(id), onCheckedChange = { checked -> draft = draft.toMutableSet().apply { if (checked) add(id) else remove(id) } }, colors = CheckboxDefaults.colors(checkedColor = NotesTokens.AccentBlue))
                        Text(label, color = NotesTokens.TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = NotesTokens.TextSecondary) }
                Button(onClick = { onSelected(draft) }, colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Done", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectChoiceSheet(title: String, options: List<Pair<String, String>>, selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { EditorHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            Text(title, color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            options.forEach { (value, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onSelect(value) }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected.equals(value, true), onClick = { onSelect(value) }, colors = RadioButtonDefaults.colors(selectedColor = NotesTokens.AccentBlue))
                    Text(label, color = NotesTokens.TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun FieldPill(label: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier.height(38.dp).clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick), color = NotesTokens.Surface, shape = RoundedCornerShape(11.dp), border = BorderStroke(1.dp, accent.copy(alpha = .23f))) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(5.dp).background(accent, CircleShape))
            Text(label, color = NotesTokens.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            androidx.compose.material3.Icon(Icons.Filled.ArrowDropDown, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun EditorSectionTitle(title: String) {
    Text(title, color = NotesTokens.TextTertiary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

@Composable
private fun EditorSectionHeading(title: String, count: Int, primaryAction: String? = null, secondaryAction: String? = null, onPrimary: () -> Unit = {}, onSecondary: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = NotesTokens.TextTertiary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text("  $count", color = NotesTokens.TextFaint, fontSize = 9.5.sp)
        Spacer(Modifier.weight(1f))
        if (primaryAction != null) TextButton(onClick = onPrimary, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("+ $primaryAction", color = NotesTokens.TextSecondary, fontSize = 10.sp) }
        if (secondaryAction != null) TextButton(onClick = onSecondary, contentPadding = PaddingValues(horizontal = 5.dp)) { androidx.compose.material3.Icon(Icons.Filled.Link, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(12.dp)); Text(secondaryAction, color = NotesTokens.TextSecondary, fontSize = 10.sp) }
    }
}

@Composable
private fun EditorLinkRow(title: String, meta: String, accent: Color, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(3.dp).height(20.dp).background(accent, CircleShape))
        Column(Modifier.weight(1f)) { Text(title, color = NotesTokens.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(meta, color = NotesTokens.TextTertiary, fontSize = 9.5.sp) }
        IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) { androidx.compose.material3.Icon(Icons.Filled.Close, "Unlink", tint = NotesTokens.TextTertiary, modifier = Modifier.size(14.dp)) }
    }
}

@Composable
private fun EditorCloseButton(onClick: () -> Unit) {
    Surface(
        Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(11.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(Icons.Filled.Close, "Close editor", tint = NotesTokens.TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProjectDraftMilestoneSheet(projectId: String, position: Int, onDismiss: () -> Unit, onAdd: (ProjectMilestone) -> Unit) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { EditorHandle() }
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add milestone", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Milestone name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Target date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel", color = NotesTokens.TextSecondary)
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) onAdd(
                            ProjectMilestone(
                                projectId = projectId,
                                title = title.trim(),
                                plannedAt = date.trim().takeIf { it.isNotBlank() },
                                position = position
                            )
                        )
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)
                ) {
                    Text("Add", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectEditorAttachmentTray(
    onDismiss: () -> Unit,
    onPhoto: () -> Unit,
    onFile: () -> Unit,
    onLink: () -> Unit,
    onScan: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { EditorHandle() }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            Text("Add attachment", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Keep files with this project.", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 10.dp))
            EditorAttachmentAction(Icons.Filled.Photo, "Photo", "From gallery", NotesTokens.AccentBlue, onPhoto)
            EditorAttachmentAction(Icons.Filled.Description, "File", "PDF, documents, and more", NotesTokens.HeartActive, onFile)
            EditorAttachmentAction(Icons.Filled.Link, "Link", "Add a website URL", NotesTokens.AccentGreen, onLink)
            EditorAttachmentAction(Icons.Filled.Scanner, "Scan document", "Use the camera", NotesTokens.AccentAmber, onScan)
        }
    }
}

@Composable
private fun EditorAttachmentAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = .14f), modifier = Modifier.size(34.dp)) {
            Box(contentAlignment = Alignment.Center) { androidx.compose.material3.Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp)) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = NotesTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = NotesTokens.TextTertiary, fontSize = 10.5.sp)
        }
        Text("›", color = NotesTokens.TextTertiary, fontSize = 18.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorHandle() {
    Box(Modifier.padding(top = 9.dp, bottom = 9.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(NotesTokens.TextTertiary.copy(alpha = .5f)))
}

private fun shortDate(date: String?): String = date?.let { runCatching { LocalDate.parse(it).let { parsed -> "${parsed.month.name.take(3).lowercase().replaceFirstChar(Char::uppercase)} ${parsed.dayOfMonth}" } }.getOrDefault(it) } ?: ""
