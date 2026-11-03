package com.example.alivetasks.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.alivetasks.DateUtils
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import com.example.alivetasks.ui.theme.AppTheme
import java.util.Calendar
import java.util.Locale

// Project palette removed — all projects follow the active app theme cleanly

@Composable
fun ProjectsScreen(
    mainViewModel: MainViewModel,
    projectsWithStats: List<ProjectWithStats>,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddNewTaskForProject: (projectId: String) -> Unit,
    onAddNewNoteForProject: (projectId: String) -> Unit,
    initialAddProject: Boolean = false,
    onAddProjectHandled: () -> Unit = {}
) {
    val colors = AppTheme.colors

    var showProjectDialog by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<Project?>(null) }
    var expandedProjectId by remember { mutableStateOf<String?>(null) }
    var selectedProjectForTray by remember { mutableStateOf<ProjectWithStats?>(null) }
    var activeReadNote by remember { mutableStateOf<NoteWithRelatedNames?>(null) }

    LaunchedEffect(initialAddProject) {
        if (initialAddProject) {
            projectToEdit = null
            showProjectDialog = true
            onAddProjectHandled()
        }
    }

    if (activeReadNote != null) {
        val projectsList = remember(projectsWithStats) { projectsWithStats.map { it.project } }
        FullScreenNoteEditor(
            noteToEdit = activeReadNote,
            projects = projectsList,
            allTasks = allTasks,
            mainViewModel = mainViewModel,
            onBack = {
                activeReadNote = null
                mainViewModel.setNoteEditorOpen(false)
            },
            onSave = { title, content, projId, taskId, colorHex, isPinned, reminderTimeMillis, reminderMode, isEncrypted ->
                if (activeReadNote != null) {
                    mainViewModel.updateNote(
                        activeReadNote!!.note.copy(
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
                activeReadNote = null
                mainViewModel.setNoteEditorOpen(false)
            },
            onDelete = { noteId ->
                mainViewModel.deleteNote(noteId)
                activeReadNote = null
                mainViewModel.setNoteEditorOpen(false)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .padding(horizontal = 16.dp)
    ) {
        // Modern Editorial Header (Matching Notes & Home screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Projects",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "${projectsWithStats.size} active workspaces",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = colors.textSecondary
                )
            }

            // New Project Signature Pill Action Button
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.actionPillBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        projectToEdit = null
                        showProjectDialog = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.RoundedPlus,
                        contentDescription = "New Project",
                        tint = colors.actionPillContent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = colors.actionPillContent
                    )
                }
            }
        }

        if (projectsWithStats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.RoundedFolder,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = colors.textSecondary
                            )
                        }
                    }
                    Text(
                        text = "No projects created yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Tap New to organize tasks and notes together",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(projectsWithStats, key = { it.project.id }) { item ->
                    val isExpanded = expandedProjectId == item.project.id
                    val projectTasks = remember(allTasks, item.project.id) {
                        allTasks.filter { it.task.projectId == item.project.id }
                    }
                    val projectNotes = remember(allNotes, item.project.id) {
                        allNotes.filter { it.note.projectId == item.project.id }
                    }

                    ProjectCard(
                        projectWithStats = item,
                        isExpanded = isExpanded,
                        tasks = projectTasks,
                        notes = projectNotes,
                        onClickProject = {
                            selectedProjectForTray = item
                        },
                        onOpenNote = { note ->
                            activeReadNote = note
                            mainViewModel.setNoteEditorOpen(true)
                        },
                        onToggleExpand = {
                            expandedProjectId = if (isExpanded) null else item.project.id
                        },
                        onEdit = {
                            projectToEdit = item.project
                            showProjectDialog = true
                        },
                        onDelete = {
                            mainViewModel.deleteProject(item.project.id)
                        },
                        onTaskStatusChange = onTaskStatusChange,
                        onEditTask = onEditTask,
                        onAddTask = { onAddNewTaskForProject(item.project.id) },
                        onAddNote = { onAddNewNoteForProject(item.project.id) },
                        onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                        onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) }
                    )
                }
            }
        }
    }

    if (showProjectDialog) {
        ProjectDialog(
            projectToEdit = projectToEdit,
            onDismiss = { showProjectDialog = false },
            onSave = { name, description, colorHex, iconName, startDate, endDate, startTime, endTime ->
                if (projectToEdit == null) {
                    mainViewModel.createProject(name, description, colorHex, iconName, startDate, endDate, startTime, endTime)
                } else {
                    mainViewModel.updateProject(
                        projectToEdit!!.copy(
                            name = name,
                            description = description,
                            colorHex = colorHex,
                            iconName = iconName,
                            startDate = startDate,
                            endDate = endDate,
                            startTime = startTime,
                            endTime = endTime
                        )
                    )
                }
                showProjectDialog = false
            }
        )
    }

    if (selectedProjectForTray != null) {
        ProjectDetailSheet(
            projectWithStats = selectedProjectForTray!!,
            allTasks = allTasks,
            allNotes = allNotes,
            onDismiss = { selectedProjectForTray = null },
            onTaskStatusChange = onTaskStatusChange,
            onEditTask = onEditTask,
            onAddTask = {
                val projId = selectedProjectForTray?.project?.id
                selectedProjectForTray = null
                if (projId != null) {
                    onAddNewTaskForProject(projId)
                }
            },
            onOpenNote = { note ->
                selectedProjectForTray = null
                activeReadNote = note
                mainViewModel.setNoteEditorOpen(true)
            },
            onStartFocus = { task ->
                selectedProjectForTray = null
                mainViewModel.setActiveFocusTask(task)
            },
            onToggleSubtask = { taskId, subtaskId ->
                mainViewModel.toggleSubtaskCompletion(taskId, subtaskId)
            },
            onViewInProjectsTab = null
        )
    }
}

@Composable
fun ProjectCard(
    projectWithStats: ProjectWithStats,
    isExpanded: Boolean,
    tasks: List<TaskWithRelatedNames>,
    notes: List<NoteWithRelatedNames>,
    onClickProject: () -> Unit,
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTask: () -> Unit,
    onAddNote: () -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((taskId: String, subtaskId: String) -> Unit)? = null
) {
    val colors = AppTheme.colors
    val project = projectWithStats.project
    val progress = if (projectWithStats.totalTasks > 0) {
        projectWithStats.completedTasks.toFloat() / projectWithStats.totalTasks
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClickProject() },
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.cardBorder,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ProjectIcons.getIcon(project.iconName, project.name, project.description),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.5.sp
                        ),
                        color = colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onEdit() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.PenNib,
                                contentDescription = "Edit Project",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onDelete() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.Trash,
                                contentDescription = "Delete Project",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onToggleExpand() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = "Expand",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (!project.description.isNullOrBlank()) {
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }

            val scheduleStr = project.formatSchedule()
            if (scheduleStr != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.cardBorder,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Clock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = scheduleStr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Text(
                        text = "${projectWithStats.completedTasks}/${projectWithStats.totalTasks} tasks done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Text(
                        text = "${projectWithStats.totalNotes} notes",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colors.actionPillBackground,
                trackColor = colors.cardSurfaceSubtle,
                drawStopIndicator = {}
            )

            // Expanded content: Tasks & Notes
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = colors.cardSurfaceSubtle, thickness = 1.dp)

                    // Project Tasks section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TASKS (${tasks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddTask() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ModernIcons.RoundedPlus, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(12.dp))
                                Text("Add Task", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                            }
                        }
                    }

                    if (tasks.isEmpty()) {
                        Text(
                            text = "No tasks in this project yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        tasks.forEach { taskWithProject ->
                            TaskCardItem(
                                taskWithProject = taskWithProject,
                                onStatusToggle = onTaskStatusChange,
                                onClick = { onEditTask(taskWithProject) },
                                onStartFocus = onStartFocus,
                                onToggleSubtask = onToggleSubtask
                            )
                        }
                    }

                    // Project Notes section
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NOTES (${notes.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddNote() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ModernIcons.RoundedPlus, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(12.dp))
                                Text("Add Note", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                            }
                        }
                    }

                    if (notes.isEmpty()) {
                        Text(
                            text = "No notes linked to this project",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        notes.forEach { noteWithRelated ->
                            NoteCardItem(
                                noteWithRelated = noteWithRelated,
                                onTogglePin = { _, _ -> },
                                onClick = { onOpenNote(noteWithRelated) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDialog(
    projectToEdit: Project?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?, colorHex: String?, iconName: String?, startDate: String?, endDate: String?, startTime: String?, endTime: String?) -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var name by remember { mutableStateOf(projectToEdit?.name ?: "") }
    var description by remember { mutableStateOf(projectToEdit?.description ?: "") }
    var selectedIconId by remember {
        mutableStateOf(projectToEdit?.iconName ?: ProjectIcons.ALL[0].id)
    }
    var startDate by remember { mutableStateOf(projectToEdit?.startDate) }
    var endDate by remember { mutableStateOf(projectToEdit?.endDate) }
    var startTime by remember { mutableStateOf(projectToEdit?.startTime) }
    var endTime by remember { mutableStateOf(projectToEdit?.endTime) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (projectToEdit == null) "New Project" else "Edit Project",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = null
                    },
                    label = { Text("Project Name *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.actionPillBackground,
                        unfocusedBorderColor = colors.cardBorder.brush.let { colors.textMuted.copy(alpha = 0.3f) },
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.actionPillBackground,
                        unfocusedBorderColor = colors.cardBorder.brush.let { colors.textMuted.copy(alpha = 0.3f) },
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Project Icon",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ProjectIcons.ALL) { opt ->
                        val isSelected = opt.id.equals(selectedIconId, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.actionPillBackground else colors.cardSurfaceSubtle,
                            border = if (isSelected) null else colors.cardBorder,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIconId = opt.id }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = opt.icon,
                                    contentDescription = opt.label,
                                    tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Project Timeline / Schedule Section (Multi-Day & Time support)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Calendar,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "PROJECT SCHEDULE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = colors.textSecondary
                                )
                            }

                            if (startDate != null || endDate != null || startTime != null || endTime != null) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFFEF4444),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            startDate = null
                                            endDate = null
                                            startTime = null
                                            endTime = null
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Dates row: Start Date & End Date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Start Date
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (startDate != null) colors.actionPillBackground.copy(alpha = 0.12f) else colors.cardBackground,
                                border = if (startDate != null) BorderStroke(1.dp, colors.actionPillBackground) else colors.cardBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showStartDatePicker = true }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Start Date",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textMuted
                                    )
                                    val startDisplay = startDate?.let { DateUtils.formatMillisToDisplayDate(DateUtils.parseUTCStringToMillis(it)) } ?: "Set Date"
                                    Text(
                                        text = startDisplay,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (startDate != null) colors.textPrimary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // End Date
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (endDate != null) colors.actionPillBackground.copy(alpha = 0.12f) else colors.cardBackground,
                                border = if (endDate != null) BorderStroke(1.dp, colors.actionPillBackground) else colors.cardBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showEndDatePicker = true }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "End Date",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textMuted
                                    )
                                    val endDisplay = endDate?.let { DateUtils.formatMillisToDisplayDate(DateUtils.parseUTCStringToMillis(it)) } ?: "Set Date"
                                    Text(
                                        text = endDisplay,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (endDate != null) colors.textPrimary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Times row: Start Time & End Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Start Time
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (startTime != null) colors.actionPillBackground.copy(alpha = 0.12f) else colors.cardBackground,
                                border = if (startTime != null) BorderStroke(1.dp, colors.actionPillBackground) else colors.cardBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val cal = Calendar.getInstance()
                                        val defaultH = startTime?.split(":")?.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.HOUR_OF_DAY)
                                        val defaultM = startTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                                        android.app.TimePickerDialog(context, { _, hourOfDay, minute ->
                                            startTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                        }, defaultH, defaultM, false).show()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Start Time",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textMuted
                                    )
                                    Text(
                                        text = startTime ?: "Set Time",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (startTime != null) colors.textPrimary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // End Time
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (endTime != null) colors.actionPillBackground.copy(alpha = 0.12f) else colors.cardBackground,
                                border = if (endTime != null) BorderStroke(1.dp, colors.actionPillBackground) else colors.cardBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val cal = Calendar.getInstance()
                                        val defaultH = endTime?.split(":")?.getOrNull(0)?.toIntOrNull() ?: ((cal.get(Calendar.HOUR_OF_DAY) + 1) % 24)
                                        val defaultM = endTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                                        android.app.TimePickerDialog(context, { _, hourOfDay, minute ->
                                            endTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                        }, defaultH, defaultM, false).show()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "End Time",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textMuted
                                    )
                                    Text(
                                        text = endTime ?: "Set Time",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (endTime != null) colors.textPrimary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.actionPillBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (name.isBlank()) {
                            nameError = "Project name cannot be empty"
                            return@clickable
                        }
                        onSave(name.trim(), description.ifBlank { null }, null, selectedIconId, startDate, endDate, startTime, endTime)
                    }
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold,
                    color = colors.actionPillContent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp)
    )

    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate?.let { DateUtils.parseUTCStringToMillis(it) } ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    startDate = DateUtils.formatMillisToUTCString(picked)
                    showStartDatePicker = false
                }) {
                    Text("OK", color = colors.actionPillBackground)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate?.let { DateUtils.parseUTCStringToMillis(it) } ?: (startDate?.let { DateUtils.parseUTCStringToMillis(it) } ?: System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    endDate = DateUtils.formatMillisToUTCString(picked)
                    showEndDatePicker = false
                }) {
                    Text("OK", color = colors.actionPillBackground)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
