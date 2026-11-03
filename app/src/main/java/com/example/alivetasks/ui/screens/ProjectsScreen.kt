package com.example.alivetasks.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import com.example.alivetasks.ui.screens.notes.FullScreenNoteEditor
import com.example.alivetasks.ui.screens.projects.ProjectCard
import com.example.alivetasks.ui.screens.projects.ProjectDialog
import com.example.alivetasks.ui.theme.AppTheme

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
        // Modern Editorial Header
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

// -----------------------------------------------------------------------------
// Backward Compatibility Delegates for External Callers
// -----------------------------------------------------------------------------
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
    onToggleSubtask: ((taskId: String, subtaskId: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) = com.example.alivetasks.ui.screens.projects.ProjectCard(
    projectWithStats = projectWithStats,
    isExpanded = isExpanded,
    tasks = tasks,
    notes = notes,
    onClickProject = onClickProject,
    onOpenNote = onOpenNote,
    onToggleExpand = onToggleExpand,
    onEdit = onEdit,
    onDelete = onDelete,
    onTaskStatusChange = onTaskStatusChange,
    onEditTask = onEditTask,
    onAddTask = onAddTask,
    onAddNote = onAddNote,
    onStartFocus = onStartFocus,
    onToggleSubtask = onToggleSubtask,
    modifier = modifier
)

@Composable
fun ProjectDialog(
    projectToEdit: Project?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?, colorHex: String?, iconName: String?, startDate: String?, endDate: String?, startTime: String?, endTime: String?) -> Unit
) = com.example.alivetasks.ui.screens.projects.ProjectDialog(
    projectToEdit = projectToEdit,
    onDismiss = onDismiss,
    onSave = onSave
)
