package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import com.example.alivetasks.ui.screens.notes.FullScreenNoteEditor
import com.example.alivetasks.ui.screens.projects.*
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
    val uiAnimationsEnabled by mainViewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()

    var showProjectDialog by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<Project?>(null) }
    var expandedProjectId by remember { mutableStateOf<String?>(null) }
    var selectedProjectForTray by remember { mutableStateOf<ProjectWithStats?>(null) }
    var activeReadNote by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var isGridView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilterId by remember { mutableStateOf("all") }
    val noteProjectsList = remember(projectsWithStats) { projectsWithStats.map { it.project } }

    LaunchedEffect(initialAddProject) {
        if (initialAddProject) {
            projectToEdit = null
            showProjectDialog = true
            onAddProjectHandled()
        }
    }

    LaunchedEffect(activeReadNote) {
        mainViewModel.setNoteEditorOpen(activeReadNote != null)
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

    // Filter Capsules calculation
    val filterCapsules = remember(projectsWithStats) {
        val list = mutableListOf<ProjectCapsuleItem>()
        // All
        list.add(
            ProjectCapsuleItem(
                id = "all",
                title = "All",
                count = projectsWithStats.size,
                subLabel = "Total",
                icon = ModernIcons.RoundedFolder,
                type = ProjectFilterType.ALL
            )
        )
        // Active
        val activeCount = projectsWithStats.count { it.totalTasks == 0 || it.completedTasks < it.totalTasks }
        list.add(
            ProjectCapsuleItem(
                id = "active",
                title = "Active",
                count = activeCount,
                subLabel = "Ongoing",
                icon = ModernIcons.Zap,
                type = ProjectFilterType.ACTIVE
            )
        )
        // Completed
        val completedCount = projectsWithStats.count { it.totalTasks > 0 && it.completedTasks == it.totalTasks }
        list.add(
            ProjectCapsuleItem(
                id = "completed",
                title = "Done",
                count = completedCount,
                subLabel = "100%",
                icon = ModernIcons.Check,
                type = ProjectFilterType.COMPLETED
            )
        )
        // Scheduled
        val scheduledCount = projectsWithStats.count { !it.project.startDate.isNullOrBlank() || !it.project.endDate.isNullOrBlank() }
        list.add(
            ProjectCapsuleItem(
                id = "scheduled",
                title = "Dates",
                count = scheduledCount,
                subLabel = "Timeline",
                icon = ModernIcons.Clock,
                type = ProjectFilterType.SCHEDULED
            )
        )
        // With Notes
        val notesCount = projectsWithStats.count { it.totalNotes > 0 }
        list.add(
            ProjectCapsuleItem(
                id = "notes",
                title = "Notes",
                count = notesCount,
                subLabel = "Docs",
                icon = ModernIcons.RoundedChat,
                type = ProjectFilterType.NOTES
            )
        )
        list
    }

    // Filtered Projects computation
    val filteredProjects = remember(projectsWithStats, activeFilterId, searchQuery) {
        var result = when (activeFilterId) {
            "active" -> projectsWithStats.filter { it.totalTasks == 0 || it.completedTasks < it.totalTasks }
            "completed" -> projectsWithStats.filter { it.totalTasks > 0 && it.completedTasks == it.totalTasks }
            "scheduled" -> projectsWithStats.filter { !it.project.startDate.isNullOrBlank() || !it.project.endDate.isNullOrBlank() }
            "notes" -> projectsWithStats.filter { it.totalNotes > 0 }
            else -> projectsWithStats
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            result = result.filter { item ->
                item.project.name.lowercase().contains(q) ||
                        item.project.description?.lowercase()?.contains(q) == true
            }
        }
        result
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .padding(horizontal = 16.dp)
    ) {
        // Editorial Header (following Notes Screen theme)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Projects",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = colors.textPrimary
            )

            // Grid vs List View Mode Toggle Button
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                modifier = Modifier
                    .size(38.dp)
                    .clickable { isGridView = !isGridView }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = "Toggle Grid or List View",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Horizontal Capsules Bar (following Notes Screen theme)
        ProjectsCapsulesBar(
            filterCapsules = filterCapsules,
            activeFilterId = activeFilterId,
            uiAnimationsEnabled = uiAnimationsEnabled,
            onFilterSelected = { activeFilterId = it }
        )

        // Search Bar (following Notes Screen theme)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.secondaryPillBackground,
            border = colors.secondaryPillBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shadowElevation = if (colors.isDark) 0.dp else 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search workspaces, projects, goals...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = colors.textMuted
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.textPrimary,
                            fontSize = 13.5.sp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Projects Content: Empty State, Staggered Grid, or List
        AnimatedContent(
            targetState = isGridView,
            transitionSpec = {
                if (uiAnimationsEnabled) {
                    (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 1.02f, animationSpec = tween(180)))
                } else {
                    EnterTransition.None.togetherWith(ExitTransition.None)
                }
            },
            label = "projectsViewModeSwitch",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { targetIsGrid ->
            if (filteredProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp, bottom = 110.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    tint = colors.textMuted
                                )
                            }
                        }
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No projects match '$searchQuery'" else "No projects found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Tap the + button to create a workspace",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            } else if (targetIsGrid) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalItemSpacing = 8.dp
                ) {
                    items(filteredProjects, key = { it.project.id }) { item ->
                        ProjectGridCard(
                            projectWithStats = item,
                            onClickProject = {
                                selectedProjectForTray = item
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredProjects, key = { it.project.id }) { item ->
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
            mainViewModel = mainViewModel,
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
