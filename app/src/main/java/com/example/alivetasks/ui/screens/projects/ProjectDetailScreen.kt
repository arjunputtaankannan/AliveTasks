package com.example.alivetasks.ui.screens.projects

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.R
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.common.ColorPickerTray
import com.example.alivetasks.ui.screens.notes.NotesTokens
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import com.example.alivetasks.util.DateUtils

private val ProjectRelatedListRowHeight = 64.dp
private val ProjectRelatedGridRowHeight = 128.dp

@Composable
internal fun ProjectDetailScreen(
    entry: ProjectEntry,
    tasks: List<TaskWithRelatedNames>,
    notes: List<NoteWithRelatedNames>,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenMenu: () -> Unit,
    onUpdateProject: (ProjectWithStats) -> Unit,
    startTitleEditing: Boolean = false,
    onTitleEditStarted: () -> Unit = {},
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTask: () -> Unit,
    onAddNote: () -> Unit,
    onOpenNote: (NoteWithRelatedNames) -> Unit
) {
    val project = entry.item.project
    val accent = projectAccent(project.colorHex)
    val context = LocalContext.current
    val attachments by remember(project.id, mainViewModel) { mainViewModel.observeProjectAttachments(project.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val relatedLayout by mainViewModel.projectRelatedLayout.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable(project.id) { mutableStateOf("TASKS") }
    val tabSwipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    val relatedRowCount = if (relatedLayout == "GRID") {
        maxOf((tasks.size + 1) / 2, (notes.size + 1) / 2).coerceAtLeast(1)
    } else {
        maxOf(tasks.size, notes.size).coerceAtLeast(1)
    }
    val relatedRowHeight = if (relatedLayout == "GRID") ProjectRelatedGridRowHeight else ProjectRelatedListRowHeight
    val relatedContentHeight = relatedRowHeight * relatedRowCount + 8.dp * (relatedRowCount - 1)
    var showStatusSheet by remember { mutableStateOf(false) }
    var showPrioritySheet by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showMilestones by remember { mutableStateOf(false) }
    var showAttachments by remember { mutableStateOf(false) }
    var linkTarget by remember { mutableStateOf<String?>(null) }
    var linkDialog by remember { mutableStateOf(false) }
    var linkValue by remember { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var editingTitle by remember(project.id) { mutableStateOf(false) }
    var titleDraft by remember(project.id) { mutableStateOf(project.name) }
    var editingDescription by remember(project.id) { mutableStateOf(false) }
    var descriptionDraft by remember(project.id) { mutableStateOf(project.description.orEmpty()) }

    fun saveProject(updated: com.example.alivetasks.data.model.Project) {
        onUpdateProject(entry.item.copy(project = updated.copy(lastEditedTime = System.currentTimeMillis())))
    }

    LaunchedEffect(project.name) {
        if (!editingTitle) titleDraft = project.name
    }
    LaunchedEffect(project.description) {
        if (!editingDescription) descriptionDraft = project.description.orEmpty()
    }
    LaunchedEffect(startTitleEditing, project.id) {
        if (startTitleEditing) {
            titleDraft = project.name
            editingTitle = true
            onTitleEditStarted()
        }
    }
    androidx.activity.compose.BackHandler(editingTitle || editingDescription) {
        if (editingTitle) {
            titleDraft = project.name
            editingTitle = false
        } else {
            descriptionDraft = project.description.orEmpty()
            editingDescription = false
        }
    }

    fun saveAttachment(kind: String, uri: Uri, name: String, size: Long? = null) {
        mainViewModel.saveProjectAttachment(
            ProjectAttachment(
                projectId = project.id,
                kind = kind,
                uriOrUrl = uri.toString(),
                name = name,
                sizeBytes = size
            )
        )
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val name = displayName(context, uri) ?: "Photo"
        saveAttachment("PHOTO", uri, name, displaySize(context, uri))
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val name = displayName(context, uri) ?: "File"
        saveAttachment("FILE", uri, name, displaySize(context, uri))
    }
    val scanCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap ?: return@rememberLauncherForActivityResult
        val folder = File(context.filesDir, "project-scans").apply { mkdirs() }
        val file = File(folder, "scan-${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        saveAttachment("SCAN", Uri.fromFile(file), file.name, file.length())
    }

    ProjectAmbientBackground(accent) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ProjectIconAction(Icons.Filled.ArrowBack, "Back", onBack)
                    Spacer(Modifier.weight(1f))
                    ProjectColorAction(project.colorHex) { showColorPicker = true }
                    Spacer(Modifier.width(8.dp))
                    ProjectIconAction(if (project.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "${if (project.isPinned) "Unpin" else "Pin"} project") {
                        onUpdateProject(entry.item.copy(project = project.copy(isPinned = !project.isPinned)))
                    }
                    Spacer(Modifier.width(8.dp))
                    ProjectIconAction(Icons.Filled.MoreVert, "Project actions", onOpenMenu)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            modifier = Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)).clickable(onClickLabel = "Edit project icon") { showIconPicker = true },
                            shape = RoundedCornerShape(15.dp),
                            color = accent.copy(alpha = .14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = .25f))
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(ProjectIcons.getIcon(project.iconName, project.name, project.description), null, tint = accent, modifier = Modifier.size(25.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (editingTitle) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BasicTextField(
                                        value = titleDraft,
                                        onValueChange = { titleDraft = it },
                                        modifier = Modifier.weight(1f),
                                        textStyle = androidx.compose.ui.text.TextStyle(color = NotesTokens.TextPrimary, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.6).sp),
                                        cursorBrush = SolidColor(accent),
                                        decorationBox = { inner -> Box { if (titleDraft.isBlank()) Text("Project name", color = NotesTokens.TextTertiary, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold); inner() } }
                                    )
                                    ProjectInlineEditAction(
                                        icon = Icons.Filled.Check,
                                        label = "Save title",
                                        accent = accent,
                                        primary = true,
                                        enabled = titleDraft.isNotBlank()
                                    ) {
                                        if (titleDraft.isNotBlank()) {
                                            saveProject(project.copy(name = titleDraft.trim()))
                                            editingTitle = false
                                        }
                                    }
                                    ProjectInlineEditAction(Icons.Filled.Close, "Cancel title edit", accent) {
                                        titleDraft = project.name
                                        editingTitle = false
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                    Text(project.name, color = NotesTokens.TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 29.sp, letterSpacing = (-.6).sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { titleDraft = project.name; editingTitle = true }, modifier = Modifier.size(30.dp).align(Alignment.Top)) {
                                        Icon(Icons.Filled.Edit, "Edit project title", tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (editingDescription) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BasicTextField(
                                value = descriptionDraft,
                                onValueChange = { descriptionDraft = it },
                                modifier = Modifier.weight(1f),
                                textStyle = androidx.compose.ui.text.TextStyle(color = NotesTokens.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp),
                                cursorBrush = SolidColor(accent),
                                decorationBox = { inner -> Box { if (descriptionDraft.isBlank()) Text("Describe this project…", color = NotesTokens.TextTertiary, fontSize = 12.sp); inner() } }
                            )
                            ProjectInlineEditAction(
                                icon = Icons.Filled.Check,
                                label = "Save description",
                                accent = accent,
                                primary = true
                            ) {
                                saveProject(project.copy(description = descriptionDraft.trim().ifBlank { null }))
                                editingDescription = false
                            }
                            ProjectInlineEditAction(Icons.Filled.Close, "Cancel description edit", accent) {
                                descriptionDraft = project.description.orEmpty()
                                editingDescription = false
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Text(
                                project.description?.takeIf { it.isNotBlank() } ?: "Add project description",
                                color = if (project.description.isNullOrBlank()) NotesTokens.TextTertiary else NotesTokens.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.weight(1f).clickable { descriptionDraft = project.description.orEmpty(); editingDescription = true }
                            )
                            IconButton(onClick = { descriptionDraft = project.description.orEmpty(); editingDescription = true }, modifier = Modifier.size(26.dp).align(Alignment.Top)) {
                                Icon(Icons.Filled.Edit, "Edit project description", tint = NotesTokens.TextTertiary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Text("Created ${formatDate(project.createdTime)} · edited ${relativeTouched(project.lastEditedTime).removePrefix("touched ")}", color = NotesTokens.TextTertiary, fontSize = 10.5.sp)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            Modifier.weight(2.2f).heightIn(min = 34.dp).clip(RoundedCornerShape(10.dp))
                                .clickable(onClickLabel = "Edit project dates") { showDateRangePicker = true },
                            color = accent.copy(alpha = .12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = .24f))
                        ) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Filled.CalendarMonth, null, tint = accent, modifier = Modifier.size(14.dp))
                                Text(
                                    if (project.startDate.isNullOrBlank() && project.endDate.isNullOrBlank()) "Pick date range" else "${project.startDate?.let(::fullDate) ?: "Start"} → ${project.endDate?.let(::fullDate) ?: "End"}",
                                    color = NotesTokens.TextSecondary,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        ClickableProjectChip(
                            statusName(project.status), statusAccent(project.status),
                            { showStatusSheet = true }, Modifier.weight(1f)
                        )
                        ClickableProjectChip(
                            priorityName(project.priority), priorityAccent(project.priority),
                            { showPrioritySheet = true }, Modifier.weight(.85f)
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${(entry.metrics.progress * 100).toInt()}%", color = NotesTokens.TextPrimary, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.7).sp)
                        Text("${entry.item.completedTasks} of ${entry.item.totalTasks} tasks", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
                        Spacer(Modifier.weight(1f))
                        if (tasks.count { isOverdue(it) } > 0) {
                            HealthLabel("${tasks.count { isOverdue(it) }} overdue", NotesTokens.HealthBehind)
                        } else if (entry.health == ProjectHealth.BEHIND || entry.health == ProjectHealth.AT_RISK) {
                            HealthLabel(entry.health.label, NotesTokens.HealthBehind)
                        }
                    }
                    ProjectDetailTrack(entry.metrics.progress, entry.metrics.elapsed, accent)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(project.startDate?.let(::shortDate) ?: "No start", color = NotesTokens.TextTertiary, fontSize = 10.sp)
                        Text(remainingLabel(entry.metrics.daysLeft), color = NotesTokens.TextSecondary, fontSize = 10.sp)
                        Text(project.endDate?.let(::shortDate) ?: "No deadline", color = NotesTokens.TextTertiary, fontSize = 10.sp)
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("MILESTONES ${entry.milestones.count { it.completedAt != null }}/${entry.milestones.size}", color = NotesTokens.TextTertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                    ProjectSectionManageButton(
                        label = when {
                            entry.milestones.size > 3 -> "View all"
                            entry.milestones.any { it.completedAt == null } -> "Mark done"
                            else -> "Manage"
                        },
                        accent = accent,
                        onClick = { showMilestones = true }
                    )
                }
                if (entry.milestones.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        itemsIndexed(entry.milestones, key = { _, milestone -> milestone.id }) { index, milestone ->
                            MilestonePreview(
                                milestone = milestone,
                                last = index == entry.milestones.lastIndex,
                                nextDone = entry.milestones.getOrNull(index + 1)?.completedAt != null,
                                accent = accent,
                                modifier = Modifier.width(118.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ATTACHMENTS ${attachments.size}", color = NotesTokens.TextTertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                    ProjectSectionManageButton(label = "Manage", accent = accent) { showAttachments = true }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(attachments, key = { it.id }) { attachment ->
                        AttachmentTile(
                            attachment = attachment,
                            projectAccent = accent,
                            onClick = {
                                val attachmentUri = Uri.parse(attachment.uriOrUrl)
                                if (attachment.kind in setOf("PHOTO", "SCAN") && attachmentUri.scheme == "file") {
                                    val path = attachmentUri.path
                                    previewBitmap = path?.let(BitmapFactory::decodeFile)
                                } else {
                                    val shareableUri = if (attachmentUri.scheme == "file") {
                                        androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            File(attachmentUri.path.orEmpty())
                                        )
                                    } else attachmentUri
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(shareableUri, contentType(attachment))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            }
                        )
                    }
                    item {
                        Surface(
                            modifier = Modifier.size(width = 88.dp, height = 72.dp).clip(RoundedCornerShape(12.dp)).clickable { showAttachments = true },
                            color = accent.copy(alpha = .12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = .28f))
                        ) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(Icons.Filled.Add, null, tint = accent, modifier = Modifier.size(20.dp))
                                Text("Add", color = accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().height(64.dp).projectSectionSwipe(selectedTab, tabSwipeThresholdPx) { selectedTab = it },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectTab("Tasks", tasks.size, selectedTab == "TASKS", accent) { selectedTab = "TASKS" }
                    ProjectTab("Notes", notes.size, selectedTab == "NOTES", accent) { selectedTab = "NOTES" }
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.offset(y = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProjectRelatedLayoutButton(relatedLayout, mainViewModel::setProjectRelatedLayout)
                        ProjectRelatedActionButton(
                            contentDescription = if (selectedTab == "TASKS") "Add task" else "Add note",
                            useDockAddIcon = true
                        ) {
                            if (selectedTab == "TASKS") onAddTask() else onAddNote()
                        }
                        ProjectRelatedActionButton(contentDescription = if (selectedTab == "TASKS") "Link task" else "Link note") {
                            linkTarget = selectedTab
                        }
                    }
                }
                HorizontalDivider(color = NotesTokens.Hairline, thickness = 1.dp)
            }

            item {
                Box(
                    Modifier.fillMaxWidth()
                        .height(relatedContentHeight)
                        .projectSectionSwipe(selectedTab, tabSwipeThresholdPx) { selectedTab = it }
                ) {
                    if (selectedTab == "TASKS") {
                        if (tasks.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                EmptyDetailSection("No linked tasks", "Add a task or link an existing one.")
                            }
                        } else if (relatedLayout == "GRID") {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tasks.chunked(2).forEach { rowTasks ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ProjectTaskGridCard(
                                            rowTasks[0],
                                            accent = accent,
                                            onClick = { onEditTask(rowTasks[0]) },
                                            onToggle = { onTaskStatusChange(rowTasks[0].task.id, rowTasks[0].task.status != "Done") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (rowTasks.size > 1) {
                                            ProjectTaskGridCard(
                                                rowTasks[1],
                                                accent = accent,
                                                onClick = { onEditTask(rowTasks[1]) },
                                                onToggle = { onTaskStatusChange(rowTasks[1].task.id, rowTasks[1].task.status != "Done") },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tasks.forEach { task ->
                                    ProjectTaskRow(
                                        task = task,
                                        accent = accent,
                                        onClick = { onEditTask(task) },
                                        onToggle = { onTaskStatusChange(task.task.id, task.task.status != "Done") }
                                    )
                                }
                            }
                        }
                    } else {
                        if (notes.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                EmptyDetailSection("No linked notes", "Add a note or link an existing one.")
                            }
                        } else if (relatedLayout == "GRID") {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                notes.chunked(2).forEach { rowNotes ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ProjectNoteGridCard(rowNotes[0], onClick = { onOpenNote(rowNotes[0]) }, modifier = Modifier.weight(1f))
                                        if (rowNotes.size > 1) {
                                            ProjectNoteGridCard(rowNotes[1], onClick = { onOpenNote(rowNotes[1]) }, modifier = Modifier.weight(1f))
                                        } else Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                notes.forEach { note ->
                                    ProjectNoteRow(note, onClick = { onOpenNote(note) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showColorPicker) {
        ColorPickerTray(
            title = "Project colour",
            subtitle = "Sets the accent used for this project and its progress.",
            selectedHex = project.colorHex,
            previewTitle = project.name,
            previewBody = project.description.orEmpty(),
            onSelect = { color -> saveProject(project.copy(colorHex = color)); showColorPicker = false },
            onDismiss = { showColorPicker = false },
        )
    }
    if (showIconPicker) {
        ProjectIconPickerSheet(
            selected = project.iconName ?: ProjectIcons.ALL.first().id,
            onDismiss = { showIconPicker = false },
            onSelect = { icon -> saveProject(project.copy(iconName = icon)); showIconPicker = false }
        )
    }
    if (showDateRangePicker) {
        ProjectDateRangePickerDialog(
            startDate = project.startDate,
            endDate = project.endDate,
            accent = accent,
            onDismiss = { showDateRangePicker = false },
            onApply = { start, end ->
                saveProject(project.copy(startDate = start, endDate = end))
                showDateRangePicker = false
            },
            onClear = {
                saveProject(project.copy(startDate = null, endDate = null))
                showDateRangePicker = false
            }
        )
    }
    when (linkTarget) {
        "TASKS" -> ProjectLinkSelectionSheet(
            title = "Link tasks",
            subtitle = "Tasks remain in Tasks and count once toward progress.",
            rows = allTasks.filter { it.task.projectId == null || it.task.projectId == project.id }
                .map { it.task.id to it.task.taskName },
            selected = tasks.mapTo(linkedSetOf()) { it.task.id },
            onDismiss = { linkTarget = null },
            onSelected = { selected ->
                allTasks.filter { it.task.projectId == null || it.task.projectId == project.id }.forEach { task ->
                    when {
                        task.task.projectId == project.id && task.task.id !in selected -> mainViewModel.setTaskProject(task.task.id, null)
                        task.task.projectId != project.id && task.task.id in selected -> mainViewModel.setTaskProject(task.task.id, project.id)
                    }
                }
                linkTarget = null
            }
        )
        "NOTES" -> ProjectLinkSelectionSheet(
            title = "Link notes",
            subtitle = "Notes remain in Notes; locked notes stay hidden in previews.",
            rows = allNotes.filter { it.note.projectId == null || it.note.projectId == project.id }
                .map { it.note.id to if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled" } },
            selected = notes.mapTo(linkedSetOf()) { it.note.id },
            onDismiss = { linkTarget = null },
            onSelected = { selected ->
                allNotes.filter { it.note.projectId == null || it.note.projectId == project.id }.forEach { note ->
                    when {
                        note.note.projectId == project.id && note.note.id !in selected -> mainViewModel.updateNote(note.note.copy(projectId = null))
                        note.note.projectId != project.id && note.note.id in selected -> mainViewModel.updateNote(note.note.copy(projectId = project.id))
                    }
                }
                linkTarget = null
            }
        )
        else -> Unit
    }

    if (showStatusSheet) {
        ProjectValuePickerSheet(
            title = "Status",
            subtitle = "Updates immediately · health recalculates",
            values = listOf("NOT_STARTED" to "Not started", "IN_PROGRESS" to "In progress", "ON_HOLD" to "On hold", "DONE" to "Done"),
            selected = project.status,
            onDismiss = { showStatusSheet = false },
            onSelect = { value -> onUpdateProject(entry.item.copy(project = project.copy(status = value))); showStatusSheet = false }
        )
    }
    if (showPrioritySheet) {
        ProjectValuePickerSheet(
            title = "Priority",
            subtitle = "Updates immediately · health stays derived",
            values = listOf("HIGH" to "High", "MEDIUM" to "Medium", "LOW" to "Low"),
            selected = project.priority ?: "MEDIUM",
            onDismiss = { showPrioritySheet = false },
            onSelect = { value -> onUpdateProject(entry.item.copy(project = project.copy(priority = value))); showPrioritySheet = false }
        )
    }
    if (showMilestones) {
        ProjectMilestonesSheet(
            projectId = project.id,
            milestones = entry.milestones,
            tasks = tasks,
            mainViewModel = mainViewModel,
            onCompleteProject = { onUpdateProject(entry.item.copy(project = project.copy(status = "DONE"))) },
            onDismiss = { showMilestones = false }
        )
    }
    if (showAttachments) {
        AddProjectAttachmentSheet(
            attachments = attachments,
            onRemove = { mainViewModel.deleteProjectAttachment(it.id) },
            onDismiss = { showAttachments = false },
            onPhoto = { showAttachments = false; photoPicker.launch("image/*") },
            onFile = { showAttachments = false; filePicker.launch(arrayOf("*/*")) },
            onLink = { showAttachments = false; linkDialog = true },
            onScan = { showAttachments = false; scanCamera.launch(null) }
        )
    }
    if (linkDialog) {
        AlertDialog(
            onDismissRequest = { linkDialog = false },
            containerColor = NotesTokens.Surface,
            title = { Text("Add link", color = NotesTokens.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = linkValue,
                    onValueChange = { linkValue = it },
                    singleLine = true,
                    placeholder = { Text("https://…") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NotesTokens.TextPrimary,
                        unfocusedTextColor = NotesTokens.TextPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = NotesTokens.TextTertiary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val url = linkValue.trim()
                    if (url.isNotBlank()) {
                        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
                        mainViewModel.saveProjectAttachment(ProjectAttachment(projectId = project.id, kind = "LINK", uriOrUrl = normalized, name = Uri.parse(normalized).host ?: normalized))
                    }
                    linkValue = ""
                    linkDialog = false
                }) { Text("Add", color = accent) }
            },
            dismissButton = { TextButton(onClick = { linkDialog = false }) { Text("Cancel", color = NotesTokens.TextSecondary) } }
        )
    }
    previewBitmap?.let { bitmap ->
        AlertDialog(
            onDismissRequest = { previewBitmap = null },
            containerColor = NotesTokens.Surface,
            title = { Text("Scanned document", color = NotesTokens.TextPrimary) },
            text = { androidx.compose.foundation.Image(bitmap.asImageBitmap(), null, modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) },
            confirmButton = { TextButton(onClick = { previewBitmap = null }) { Text("Close", color = accent) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectValuePickerSheet(
    title: String,
    subtitle: String,
    values: List<Pair<String, String>>,
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { FeatureHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            Text(title, color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            values.forEach { (value, label) ->
                val selectedNow = selected.equals(value, true)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (selectedNow) NotesTokens.SurfaceRaised else Color.Transparent).clickable { onSelect(value) }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RadioButton(selected = selectedNow, onClick = { onSelect(value) }, colors = RadioButtonDefaults.colors(selectedColor = NotesTokens.AccentBlue, unselectedColor = NotesTokens.TextTertiary))
                    Text(label, color = NotesTokens.TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectDateRangePickerDialog(
    startDate: String?,
    endDate: String?,
    accent: Color,
    onDismiss: () -> Unit,
    onApply: (String?, String?) -> Unit,
    onClear: () -> Unit
) {
    val rangeState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = DateUtils.parseUTCStringToMillis(startDate),
        initialSelectedEndDateMillis = DateUtils.parseUTCStringToMillis(endDate)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Project date range", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Box(Modifier.fillMaxWidth().height(420.dp)) {
                DateRangePicker(
                    state = rangeState,
                    modifier = Modifier.fillMaxSize(),
                    title = null,
                    headline = null,
                    showModeToggle = false,
                    colors = DatePickerDefaults.colors(
                        containerColor = NotesTokens.Surface,
                        selectedDayContainerColor = accent,
                        selectedDayContentColor = NotesTokens.Background,
                        todayDateBorderColor = accent
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onApply(
                    DateUtils.formatMillisToUTCString(rangeState.selectedStartDateMillis),
                    DateUtils.formatMillisToUTCString(rangeState.selectedEndDateMillis)
                )
            }) { Text("Apply", color = accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            Row {
                if (!startDate.isNullOrBlank() || !endDate.isNullOrBlank()) {
                    TextButton(onClick = onClear) { Text("Clear", color = NotesTokens.TextSecondary) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel", color = NotesTokens.TextSecondary) }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectMilestonesSheet(
    projectId: String,
    milestones: List<ProjectMilestone>,
    tasks: List<TaskWithRelatedNames>,
    mainViewModel: MainViewModel,
    onCompleteProject: () -> Unit,
    onDismiss: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var showCompletePrompt by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { FeatureHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            Text("Milestones", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("${milestones.count { it.completedAt != null }} of ${milestones.size} done · tap a circle to update", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 10.dp))
            if (milestones.isEmpty()) {
                Text("Milestones are checkpoints for the goal. Task progress is counted separately.", color = NotesTokens.TextSecondary, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 12.dp))
            }
            milestones.forEachIndexed { index, milestone ->
                Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = {
                        val markingDone = milestone.completedAt == null
                        val completesLast = markingDone && milestones.isNotEmpty() && milestones.all { it.id == milestone.id || it.completedAt != null }
                        mainViewModel.toggleProjectMilestone(milestone.id, markingDone)
                        if (completesLast) showCompletePrompt = true
                    }, modifier = Modifier.size(42.dp)) {
                        Icon(if (milestone.completedAt != null) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, if (milestone.completedAt != null) "Mark incomplete" else "Mark complete", tint = if (milestone.completedAt != null) NotesTokens.AccentBlue else NotesTokens.TextTertiary, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(milestone.title, color = NotesTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        milestone.plannedAt?.takeIf { it.isNotBlank() }?.let { Text("Planned ${shortDate(it)}", color = NotesTokens.TextTertiary, fontSize = 10.sp) }
                    }
                    IconButton(onClick = {
                        if (index > 0) {
                            val previous = milestones[index - 1]
                            mainViewModel.updateProjectMilestone(milestone.copy(position = previous.position))
                            mainViewModel.updateProjectMilestone(previous.copy(position = milestone.position))
                        }
                    }, enabled = index > 0, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.ArrowUpward, "Move up", tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = {
                        if (index < milestones.lastIndex) {
                            val next = milestones[index + 1]
                            mainViewModel.updateProjectMilestone(milestone.copy(position = next.position))
                            mainViewModel.updateProjectMilestone(next.copy(position = milestone.position))
                        }
                    }, enabled = index < milestones.lastIndex, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.ArrowDownward, "Move down", tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = { mainViewModel.deleteProjectMilestone(milestone.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.DeleteOutline, "Delete milestone", tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth().padding(top = 9.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(17.dp)); Text("Add milestone", Modifier.padding(start = 5.dp), fontSize = 12.sp)
            }
            Text("Milestones mark the arc; completing tasks updates progress. The last checkpoint never completes the project automatically.", color = NotesTokens.TextFaint, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
    if (showAdd) {
        AddMilestoneDialog(projectId, milestones, tasks, mainViewModel, onDismiss = { showAdd = false })
    }
    if (showCompletePrompt) {
        AlertDialog(
            onDismissRequest = { showCompletePrompt = false },
            containerColor = NotesTokens.Surface,
            title = { Text("All milestones complete", color = NotesTokens.TextPrimary) },
            text = { Text("Mark this project as complete?", color = NotesTokens.TextSecondary) },
            confirmButton = {
                TextButton(onClick = { onCompleteProject(); showCompletePrompt = false }) {
                    Text("Mark complete", color = NotesTokens.AccentBlue)
                }
            },
            dismissButton = { TextButton(onClick = { showCompletePrompt = false }) { Text("Not now", color = NotesTokens.TextSecondary) } }
        )
    }
}

@Composable
private fun AddMilestoneDialog(
    projectId: String,
    milestones: List<ProjectMilestone>,
    tasks: List<TaskWithRelatedNames>,
    mainViewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var plannedAt by remember { mutableStateOf("") }
    var linkedIds by remember { mutableStateOf(emptySet<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        title = { Text("Add milestone", color = NotesTokens.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, label = { Text("Milestone name") })
                OutlinedTextField(value = plannedAt, onValueChange = { plannedAt = it }, singleLine = true, label = { Text("Target date (YYYY-MM-DD)") })
                if (tasks.isNotEmpty()) {
                    Text("LINK TASKS", color = NotesTokens.TextTertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    LazyColumn(Modifier.heightIn(max = 130.dp)) {
                        items(tasks, key = { it.task.id }) { task ->
                            Row(Modifier.fillMaxWidth().height(40.dp).clickable {
                                linkedIds = linkedIds.toMutableSet().apply { if (contains(task.task.id)) remove(task.task.id) else add(task.task.id) }
                            }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(linkedIds.contains(task.task.id), onCheckedChange = { checked -> linkedIds = linkedIds.toMutableSet().apply { if (checked) add(task.task.id) else remove(task.task.id) } })
                                Text(task.task.taskName, color = NotesTokens.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) {
                    mainViewModel.saveProjectMilestone(
                        ProjectMilestone(
                            projectId = projectId,
                            title = title.trim(),
                            plannedAt = plannedAt.trim().takeIf { it.isNotBlank() },
                            linkedTaskIdsJson = if (linkedIds.isEmpty()) null else org.json.JSONArray(linkedIds.toList()).toString(),
                            position = milestones.size
                        )
                    )
                    onDismiss()
                }
            }, enabled = title.isNotBlank()) { Text("Add", color = NotesTokens.AccentBlue) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = NotesTokens.TextSecondary) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProjectAttachmentSheet(
    attachments: List<ProjectAttachment>,
    onRemove: (ProjectAttachment) -> Unit,
    onDismiss: () -> Unit,
    onPhoto: () -> Unit,
    onFile: () -> Unit,
    onLink: () -> Unit,
    onScan: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NotesTokens.Surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { FeatureHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            Text("Project attachments", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Files stay on this device · links preview inline", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 10.dp))
            if (attachments.isNotEmpty()) {
                Text("ATTACHED", color = NotesTokens.TextTertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 3.dp))
                LazyColumn(Modifier.heightIn(max = 176.dp)) {
                    items(attachments, key = { it.id }) { attachment ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 42.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(attachment.name, color = NotesTokens.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(attachment.kind.lowercase().replaceFirstChar(Char::uppercase), color = NotesTokens.TextTertiary, fontSize = 9.5.sp)
                            IconButton(onClick = { onRemove(attachment) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Filled.Close, "Remove ${attachment.name}", tint = NotesTokens.TextTertiary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = NotesTokens.Hairline, modifier = Modifier.padding(vertical = 7.dp))
            }
            Text("ADD", color = NotesTokens.TextTertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 3.dp))
            AttachmentAction(Icons.Filled.Photo, "Photo", "From gallery · JPG, PNG, HEIC", NotesTokens.AccentBlue, onPhoto)
            AttachmentAction(Icons.Filled.Description, "File", "PDF, docs, anything", NotesTokens.HeartActive, onFile)
            AttachmentAction(Icons.Filled.Link, "Link", "Paste a URL · opens in browser", NotesTokens.AccentGreen, onLink)
            AttachmentAction(Icons.Filled.Scanner, "Scan document", "Use the camera", NotesTokens.AccentAmber, onScan)
        }
    }
}

@Composable
private fun AttachmentAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, accent: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = .14f), modifier = Modifier.size(34.dp)) { Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp)) } }
        Column(Modifier.weight(1f)) { Text(title, color = NotesTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium); Text(sub, color = NotesTokens.TextTertiary, fontSize = 10.5.sp) }
        Text("›", color = NotesTokens.TextTertiary, fontSize = 18.sp)
    }
}

@Composable
private fun ProjectTaskRow(task: TaskWithRelatedNames, accent: Color, onClick: () -> Unit, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val done = task.task.status == "Done"
    val overdue = isOverdue(task)
    val priorityColor = priorityAccent(task.task.priority)
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(if (overdue) NotesTokens.HealthBehind.copy(alpha = .08f) else NotesTokens.Surface).clickable(onClick = onClick).padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
            ProjectTaskCheckbox(done = done, size = 22.dp, accent = accent)
        }
        Box(Modifier.width(4.dp).height(26.dp).clip(CircleShape).background(priorityColor))
        Column(Modifier.weight(1f)) {
            Text(task.task.taskName, color = if (done) NotesTokens.TextTertiary else NotesTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    overdue -> "Overdue · ${shortDate(task.task.dueEndDate ?: task.task.dueStartDate)} · ${task.task.priority}"
                    !task.task.dueStartDate.isNullOrBlank() -> "${shortDate(task.task.dueStartDate)} · ${task.task.priority}"
                    else -> task.task.priority
                },
                color = if (overdue) NotesTokens.HealthBehind else NotesTokens.TextTertiary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
        Text("›", color = NotesTokens.TextTertiary, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 6.dp))
    }
}

@Composable
private fun ProjectTaskCheckbox(done: Boolean, size: Dp, accent: Color) {
    val shape = RoundedCornerShape(size * 0.32f)
    Surface(
        modifier = Modifier.size(size).clip(shape),
        shape = shape,
        color = if (done) accent else NotesTokens.SurfaceHigh,
        border = if (done) null else BorderStroke(1.dp, NotesTokens.TextTertiary)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (done) {
                Icon(Icons.Filled.Check, "Mark incomplete", tint = NotesTokens.Background, modifier = Modifier.size(size * 0.6f))
            }
        }
    }
}

@Composable
private fun ProjectNoteRow(note: NoteWithRelatedNames, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(NotesTokens.Surface).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(9.dp), color = NotesTokens.AccentBlue.copy(alpha = .12f), modifier = Modifier.size(30.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Description, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(16.dp)) } }
        Column(Modifier.weight(1f)) {
            Text(if (note.note.isEncrypted) "Locked note" else note.note.title.ifBlank { "Untitled" }, color = NotesTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (note.note.isEncrypted) "Hidden from preview" else note.note.content.take(100).replace('\n', ' '), color = NotesTokens.TextTertiary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("›", color = NotesTokens.TextTertiary, fontSize = 18.sp)
    }
}

@Composable
private fun ProjectTaskGridCard(
    task: TaskWithRelatedNames,
    accent: Color,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = task.task.status == "Done"
    val overdue = isOverdue(task)
    val priorityColor = priorityAccent(task.task.priority)
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier.heightIn(min = 112.dp).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = if (overdue) NotesTokens.HealthBehind.copy(alpha = .08f) else NotesTokens.Surface
    ) {
        Column(
            Modifier.fillMaxWidth().padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggle, modifier = Modifier.size(27.dp)) {
                    ProjectTaskCheckbox(done = done, size = 19.dp, accent = accent)
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(3.dp).height(20.dp).clip(CircleShape).background(priorityColor))
            }
            Text(
                task.task.taskName,
                color = if (done) NotesTokens.TextTertiary else NotesTokens.TextPrimary,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                when {
                    overdue -> "Overdue · ${shortDate(task.task.dueEndDate ?: task.task.dueStartDate)}"
                    !task.task.dueStartDate.isNullOrBlank() -> "${shortDate(task.task.dueStartDate)} · ${task.task.priority}"
                    else -> task.task.priority
                },
                color = if (overdue) NotesTokens.HealthBehind else NotesTokens.TextTertiary,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProjectNoteGridCard(
    note: NoteWithRelatedNames,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier.heightIn(min = 112.dp).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = NotesTokens.Surface
    ) {
        Column(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Filled.Description, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(18.dp))
            Text(
                if (note.note.isEncrypted) "Locked note" else note.note.title.ifBlank { "Untitled" },
                color = NotesTokens.TextPrimary,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (note.note.isEncrypted) "Hidden from preview" else note.note.content.take(72).replace('\n', ' '),
                color = NotesTokens.TextTertiary,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AttachmentTile(attachment: ProjectAttachment, projectAccent: Color, onClick: () -> Unit) {
    Surface(Modifier.size(width = 88.dp, height = 72.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, projectAccent.copy(alpha = .18f))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val icon = when (attachment.kind) {
                "PHOTO" -> Icons.Filled.Photo
                "LINK" -> Icons.Filled.Link
                "SCAN" -> Icons.Filled.Scanner
                else -> Icons.Filled.InsertDriveFile
            }
            Icon(icon, null, tint = projectAccent, modifier = Modifier.size(19.dp))
            Text(attachment.name, color = NotesTokens.TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun ProjectTab(label: String, count: Int, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(Modifier.widthIn(min = 76.dp).fillMaxHeight().clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
        Text("$label  $count", color = if (selected) NotesTokens.TextPrimary else NotesTokens.TextTertiary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.padding(bottom = 9.dp))
        Box(Modifier.width(40.dp).height(2.dp).background(if (selected) accent else Color.Transparent, CircleShape))
    }
}

@Composable
private fun ProjectSectionManageButton(label: String, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    Surface(
        modifier = Modifier.clip(shape).clickable(onClick = onClick),
        color = accent.copy(alpha = .12f),
        shape = shape,
        border = BorderStroke(1.dp, accent.copy(alpha = .24f))
    ) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun ProjectRelatedLayoutButton(layout: String, onLayoutChange: (String) -> Unit) {
    val switchingToGrid = layout != "GRID"
    val description = if (switchingToGrid) "Switch to grid view" else "Switch to list view"
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = Modifier.size(30.dp).clip(shape)
            .clickable(onClickLabel = description) {
                onLayoutChange(if (switchingToGrid) "GRID" else "LIST")
            },
        shape = shape,
        color = NotesTokens.SurfaceRaised,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (layout == "GRID") Icons.Filled.GridView else Icons.AutoMirrored.Filled.ViewList,
                contentDescription = description,
                tint = NotesTokens.TextSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ProjectRelatedActionButton(
    contentDescription: String,
    useDockAddIcon: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = Modifier.size(30.dp).clip(shape)
            .clickable(onClickLabel = contentDescription, onClick = onClick),
        color = NotesTokens.SurfaceRaised,
        shape = shape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (useDockAddIcon) {
                Icon(
                    painter = painterResource(R.drawable.ic_dock_sparkles),
                    contentDescription = contentDescription,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = contentDescription,
                    tint = NotesTokens.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private fun Modifier.projectSectionSwipe(
    selectedTab: String,
    thresholdPx: Float,
    onTabChange: (String) -> Unit
): Modifier = pointerInput(selectedTab, thresholdPx) {
    var dragDistance = 0f
    detectHorizontalDragGestures(
        onDragStart = { dragDistance = 0f },
        onHorizontalDrag = { _, dragAmount -> dragDistance += dragAmount },
        onDragEnd = {
            when {
                selectedTab == "TASKS" && dragDistance < -thresholdPx -> onTabChange("NOTES")
                selectedTab == "NOTES" && dragDistance > thresholdPx -> onTabChange("TASKS")
            }
        },
        onDragCancel = { dragDistance = 0f }
    )
}

@Composable
private fun EmptyDetailSection(title: String, message: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = NotesTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(message, color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ClickableProjectChip(label: String, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth().heightIn(min = 34.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        color = accent.copy(alpha = .12f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = .28f))
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(label, color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProjectInlineEditAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val actionSize = 36.dp
    val shape = RoundedCornerShape(10.dp)
    val container = if (primary) accent.copy(alpha = if (enabled) .18f else .08f) else NotesTokens.Surface
    val tint = if (primary && enabled) accent else NotesTokens.TextSecondary
    Surface(
        modifier = Modifier.size(actionSize).clip(shape).clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        color = container,
        shape = shape,
        border = BorderStroke(1.dp, if (primary) accent.copy(alpha = if (enabled) .34f else .16f) else NotesTokens.WhiteOverlay6)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ProjectColorAction(colorHex: String?, onClick: () -> Unit) {
    val swatch = colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: NotesTokens.SurfaceHigh
    Surface(
        Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).clickable(onClickLabel = "Change project colour", onClick = onClick),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, NotesTokens.WhiteOverlay6)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(swatch).border(1.dp, NotesTokens.TextFaint.copy(alpha = .55f), CircleShape))
        }
    }
}

@Composable
private fun ProjectIconAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick), color = NotesTokens.Surface, shape = RoundedCornerShape(13.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, tint = NotesTokens.TextSecondary, modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun HealthLabel(label: String, color: Color) {
    Surface(shape = RoundedCornerShape(7.dp), color = color.copy(alpha = .14f)) {
        Text(label, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
    }
}

@Composable
private fun MilestonePreview(milestone: ProjectMilestone, last: Boolean, nextDone: Boolean, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.widthIn(min = 0.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(9.dp)
                    .clip(CircleShape)
                    .background(if (milestone.completedAt != null) accent else NotesTokens.Hairline)
            )
            if (!last) Box(Modifier.weight(1f).padding(horizontal = 4.dp).height(1.dp).background(if (nextDone) accent else NotesTokens.Hairline))
        }
        Text(milestone.title, color = if (milestone.completedAt != null) NotesTokens.TextPrimary else NotesTokens.TextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(milestone.plannedAt?.let(::shortDate) ?: if (milestone.completedAt != null) "done" else "not dated", color = NotesTokens.TextTertiary, fontSize = 9.sp, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMilestoneDialogPlaceholder() = Unit

@Composable
private fun ProjectDetailTrack(progress: Float, elapsed: Float, accent: Color) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(6.dp)) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(NotesTokens.ProjectProgressTrack))
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(accent))
        Box(Modifier.offset(x = maxWidth * elapsed.coerceIn(0f, 1f) - 1.dp).width(2.dp).fillMaxHeight().background(NotesTokens.ProjectTodayTick))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeatureHandle() {
    Box(Modifier.padding(top = 9.dp, bottom = 9.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(NotesTokens.TextTertiary.copy(alpha = .5f)))
}

internal fun statusName(status: String) = when (status.uppercase()) {
    "NOT_STARTED" -> "Not started"
    "ON_HOLD" -> "On hold"
    "DONE" -> "Done"
    else -> "In progress"
}

internal fun statusAccent(status: String) = when (status.uppercase()) {
    "NOT_STARTED" -> NotesTokens.TextTertiary
    "ON_HOLD" -> NotesTokens.PriorityMedium
    "DONE" -> NotesTokens.HealthOnTrack
    else -> NotesTokens.AccentBlue
}

internal fun priorityName(priority: String?) = when (priority?.uppercase()) { "HIGH" -> "High"; "LOW" -> "Low"; else -> "Medium" }
internal fun priorityAccent(priority: String?) = when (priority?.uppercase()) { "HIGH" -> NotesTokens.PriorityHigh; "LOW" -> NotesTokens.PriorityLow; else -> NotesTokens.PriorityMedium }
private fun isOverdue(task: TaskWithRelatedNames): Boolean = task.task.status != "Done" && (task.task.dueEndDate ?: task.task.dueStartDate)?.let { it < LocalDate.now().toString() } == true
private fun shortDate(date: String?): String = date?.let { runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())) }.getOrDefault(it) } ?: ""
private fun fullDate(date: String?): String = date?.let { runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())) }.getOrDefault(it) } ?: ""
private fun formatDate(time: Long): String = runCatching { java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(java.util.Date(time)) }.getOrDefault("")
private fun displayName(context: android.content.Context, uri: Uri): String? = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
private fun displaySize(context: android.content.Context, uri: Uri): Long? = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor -> if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null }
private fun contentType(attachment: ProjectAttachment): String? = when (attachment.kind) { "PHOTO", "SCAN" -> "image/*"; "LINK" -> "text/html"; else -> null }
