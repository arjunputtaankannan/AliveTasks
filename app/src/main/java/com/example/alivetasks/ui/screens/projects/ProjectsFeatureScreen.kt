package com.example.alivetasks.ui.screens.projects

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.screens.notes.noteTint
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

internal enum class ProjectScope { ALL, PINNED, ACTIVE, COMPLETED }
internal enum class ProjectLayout { LIST, GRID }
internal enum class ProjectOrder { DEADLINE, RECENT, TITLE, PRIORITY, PROGRESS }
internal enum class ProjectGrouping { HEALTH, STATUS, PRIORITY, DUE_DATE, NONE }

internal data class ProjectEntry(
    val item: ProjectWithStats,
    val health: ProjectHealth,
    val metrics: ProjectProductivityHelper.Metrics,
    val milestones: List<ProjectMilestone>
)

@Composable
fun ProjectsFeatureScreen(
    mainViewModel: MainViewModel,
    projectsWithStats: List<ProjectWithStats>,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddNewTaskForProject: (String) -> Unit,
    onAddNewNoteForProject: (String) -> Unit,
    initialAddProject: Boolean,
    onAddProjectHandled: () -> Unit
) {
    val archivedProjects by mainViewModel.archivedProjectsWithStats.collectAsStateWithLifecycle()
    val milestones by mainViewModel.projectMilestones.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val todayText = remember(today) { today.toString() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val hostView = LocalView.current

    var selectedScope by rememberSaveable { mutableStateOf(ProjectScope.ALL.name) }
    var layout by rememberSaveable { mutableStateOf(ProjectLayout.LIST.name) }
    var order by rememberSaveable { mutableStateOf(ProjectOrder.DEADLINE.name) }
    var newestFirst by rememberSaveable { mutableStateOf(false) }
    var grouping by rememberSaveable { mutableStateOf(ProjectGrouping.HEALTH.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var onlyBehind by rememberSaveable { mutableStateOf(false) }
    var onlyOverdue by rememberSaveable { mutableStateOf(false) }
    var dueThisMonth by rememberSaveable { mutableStateOf(false) }
    var includeCompleted by rememberSaveable { mutableStateOf(true) }
    var selectedPriorities by rememberSaveable { mutableStateOf(setOf("HIGH", "MEDIUM", "LOW")) }
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorProject by remember { mutableStateOf<Project?>(null) }
    var editorIsNew by remember { mutableStateOf(false) }
    var menuProject by remember { mutableStateOf<ProjectWithStats?>(null) }
    var pendingDeleteUndo by remember { mutableStateOf<Project?>(null) }
    var activeReadNote by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var showScreenIndex by remember { mutableStateOf(false) }

    LaunchedEffect(editorProject, activeReadNote, selectedProjectId) {
        mainViewModel.setTabFullscreenOpen(editorProject != null || activeReadNote != null || selectedProjectId != null)
    }
    DisposableEffect(Unit) {
        onDispose {
            mainViewModel.setTabFullscreenOpen(false)
            mainViewModel.setProjectAmbientColor(null)
        }
    }

    val allEntries = remember(projectsWithStats, archivedProjects, milestones, allTasks, todayText, showArchived) {
        val source = projectsWithStats + if (showArchived) archivedProjects else emptyList()
        source.map { item ->
            val projectMilestones = milestones.filter { it.projectId == item.project.id }
            val tasks = allTasks.filter { it.task.projectId == item.project.id }
            ProjectEntry(
                item = item,
                health = ProjectProductivityHelper.computeHealth(
                    item,
                    tasks,
                    todayText,
                    projectMilestones.size,
                    projectMilestones.count { it.completedAt != null }
                ),
                metrics = ProjectProductivityHelper.metrics(
                    item, todayText, projectMilestones.size,
                    projectMilestones.count { it.completedAt != null }
                ),
                milestones = projectMilestones
            )
        }
    }

    val scopeEntries = remember(allEntries, selectedScope, showArchived) {
        when (ProjectScope.valueOf(selectedScope)) {
            ProjectScope.ALL -> allEntries
            ProjectScope.PINNED -> allEntries.filter { it.item.project.isPinned }
            ProjectScope.ACTIVE -> allEntries.filter {
                it.item.project.status != "DONE" && it.health != ProjectHealth.COMPLETED
            }
            ProjectScope.COMPLETED -> allEntries.filter {
                it.item.project.status == "DONE" || it.health == ProjectHealth.COMPLETED
            }
        }
    }

    val filtered = remember(
        scopeEntries, query, onlyBehind, onlyOverdue, dueThisMonth, includeCompleted,
        selectedPriorities, allTasks, allNotes, todayText
    ) {
        val q = query.trim().lowercase()
        scopeEntries.filter { entry ->
            val project = entry.item.project
            val relatedTaskMatches = allTasks.any {
                it.task.projectId == project.id && it.task.taskName.lowercase().contains(q)
            }
            val relatedNoteMatches = allNotes.any {
                it.note.projectId == project.id && it.note.title.lowercase().contains(q)
            }
            val matchesSearch = q.isBlank() || project.name.lowercase().contains(q) ||
                project.description.orEmpty().lowercase().contains(q) || relatedTaskMatches || relatedNoteMatches
            val priority = project.priority?.uppercase() ?: "MEDIUM"
            val tasks = allTasks.filter { it.task.projectId == project.id }
            val hasOverdue = tasks.any {
                it.task.status != "Done" && (it.task.dueEndDate ?: it.task.dueStartDate)?.let { date -> date < todayText } == true
            }
            val monthEnd = today.withDayOfMonth(today.lengthOfMonth()).toString()
            val dueThisMonthMatch = !project.endDate.isNullOrBlank() && project.endDate >= todayText && project.endDate <= monthEnd
            matchesSearch && (!onlyBehind || entry.health == ProjectHealth.BEHIND || entry.health == ProjectHealth.AT_RISK) &&
                (!onlyOverdue || hasOverdue || entry.health == ProjectHealth.BEHIND) &&
                (!dueThisMonth || dueThisMonthMatch) &&
                (includeCompleted || entry.health != ProjectHealth.COMPLETED) &&
                selectedPriorities.contains(priority)
        }
    }

    val sorted = remember(filtered, order, newestFirst) {
        val comparator = when (ProjectOrder.valueOf(order)) {
            ProjectOrder.DEADLINE -> compareBy<ProjectEntry> { it.item.project.endDate ?: "9999-12-31" }
            ProjectOrder.RECENT -> compareByDescending<ProjectEntry> { it.item.project.lastEditedTime }
            ProjectOrder.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.item.project.name }
            ProjectOrder.PRIORITY -> compareBy<ProjectEntry> {
                when (it.item.project.priority?.uppercase()) { "HIGH" -> 0; "LOW" -> 2; else -> 1 }
            }
            ProjectOrder.PROGRESS -> compareByDescending<ProjectEntry> { it.metrics.progress }
        }
        if (newestFirst) filtered.sortedWith(comparator.reversed()) else filtered.sortedWith(comparator)
    }

    val grouped = remember(sorted, grouping, todayText) {
        val map = linkedMapOf<String, List<ProjectEntry>>()
        when (ProjectGrouping.valueOf(grouping)) {
            ProjectGrouping.NONE -> map[""] = sorted
            ProjectGrouping.HEALTH -> {
                val behind = sorted.filter { it.health == ProjectHealth.BEHIND || it.health == ProjectHealth.AT_RISK }
                val onTrack = sorted.filter { it.health == ProjectHealth.ON_TRACK }
                val paused = sorted.filter { it.health == ProjectHealth.PAUSED }
                val completed = sorted.filter { it.health == ProjectHealth.COMPLETED }
                if (behind.isNotEmpty()) map["BEHIND SCHEDULE"] = behind
                if (onTrack.isNotEmpty()) map["ON TRACK"] = onTrack
                if (paused.isNotEmpty()) map["PAUSED"] = paused
                if (completed.isNotEmpty()) map["COMPLETED"] = completed
            }
            ProjectGrouping.STATUS -> listOf("NOT_STARTED", "IN_PROGRESS", "ON_HOLD", "DONE").forEach { status ->
                val values = sorted.filter { it.item.project.status == status }
                if (values.isNotEmpty()) map[status.replace('_', ' ')] = values
            }
            ProjectGrouping.PRIORITY -> listOf("HIGH", "MEDIUM", "LOW").forEach { priority ->
                val values = sorted.filter { (it.item.project.priority ?: "MEDIUM").equals(priority, true) }
                if (values.isNotEmpty()) map["$priority PRIORITY"] = values
            }
            ProjectGrouping.DUE_DATE -> {
                val overdue = sorted.filter { it.metrics.daysLeft != null && it.metrics.daysLeft < 0 }
                val soon = sorted.filter { it.metrics.daysLeft != null && it.metrics.daysLeft in 0..7 }
                val later = sorted.filter { it.metrics.daysLeft == null || it.metrics.daysLeft > 7 }
                if (overdue.isNotEmpty()) map["OVERDUE"] = overdue
                if (soon.isNotEmpty()) map["DUE THIS WEEK"] = soon
                if (later.isNotEmpty()) map["LATER / NO DATE"] = later
            }
        }
        map
    }

    LaunchedEffect(initialAddProject) {
        if (initialAddProject) {
            editorProject = Project(name = "", colorHex = NotesTokens.ProjectPalette.first().hex, status = "NOT_STARTED")
            editorIsNew = true
            onAddProjectHandled()
        }
    }

    LaunchedEffect(pendingDeleteUndo) {
        val deleted = pendingDeleteUndo ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = "Deleted ${deleted.name}",
            actionLabel = "Undo",
            withDismissAction = true,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) mainViewModel.updateProject(deleted.copy(deletedAt = null))
        pendingDeleteUndo = null
    }

    val selectedEntry = remember(selectedProjectId, allEntries, projectsWithStats, archivedProjects, milestones, allTasks, todayText) {
        val id = selectedProjectId ?: return@remember null
        val item = (projectsWithStats + archivedProjects).firstOrNull { it.project.id == id } ?: return@remember null
        val projectMilestones = milestones.filter { it.projectId == id }
        val projectTasks = allTasks.filter { it.task.projectId == id }
        ProjectEntry(
            item,
            ProjectProductivityHelper.computeHealth(
                item, projectTasks, todayText, projectMilestones.size,
                projectMilestones.count { it.completedAt != null }
            ),
            ProjectProductivityHelper.metrics(
                item, todayText, projectMilestones.size,
                projectMilestones.count { it.completedAt != null }
            ),
            projectMilestones
        )
    }

    val ambientAccent = editorProject?.let { projectAccent(it.colorHex) }
        ?: selectedEntry?.let { projectAccent(it.item.project.colorHex) }
    LaunchedEffect(ambientAccent) {
        mainViewModel.setProjectAmbientColor(ambientAccent?.toArgb())
    }
    SideEffect {
        (hostView.context as? Activity)?.window?.let { window ->
            window.statusBarColor = if (ambientAccent != null) Color.Transparent.toArgb() else NotesTokens.Background.toArgb()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) window.isStatusBarContrastEnforced = false
            WindowCompat.getInsetsController(window, hostView).isAppearanceLightStatusBars = false
        }
    }

    val density = LocalDensity.current
    val statusBarResourceId = remember(hostView) {
        hostView.resources.getIdentifier("status_bar_height", "dimen", "android")
    }
    val statusBarInsetPx = remember(hostView, statusBarResourceId) {
        if (statusBarResourceId != 0) hostView.resources.getDimensionPixelSize(statusBarResourceId).toFloat() else 0f
    }
    val navigationInsetPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val configuration = LocalConfiguration.current
    val statusBarHeight = with(density) { statusBarInsetPx.toDp() }
    val gradientContentHeightPx = with(density) {
        (configuration.screenHeightDp.dp.toPx() - statusBarInsetPx - navigationInsetPx).coerceAtLeast(0f)
    }

    BackHandler(enabled = editorProject != null || selectedProjectId != null) {
        if (editorProject != null) editorProject = null else selectedProjectId = null
    }

    Box(Modifier.fillMaxSize().background(NotesTokens.Background)) {
        if (ambientAccent != null && statusBarHeight > 0.dp) {
            Box(
                Modifier.align(Alignment.TopCenter)
                    .offset(y = -statusBarHeight)
                    .fillMaxWidth()
                    .height(statusBarHeight)
                    .drawBehind {
                        drawRect(NotesTokens.Background)
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(
                                    ambientAccent.copy(alpha = .20f),
                                    ambientAccent.copy(alpha = .07f),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    size.width * .28f,
                                    statusBarInsetPx - gradientContentHeightPx * .04f
                                ),
                                radius = size.width * 1.2f
                            )
                        )
                    }
            )
        }
        when {
            activeReadNote != null -> {
                val note = activeReadNote!!
                com.example.alivetasks.ui.screens.notes.FullScreenNoteEditor(
                    noteToEdit = note,
                    projects = projectsWithStats.map { it.project },
                    allTasks = allTasks,
                    mainViewModel = mainViewModel,
                    onBack = { activeReadNote = null },
                    onSave = { title, content, projectId, taskId, colorHex, isPinned, reminderTimeMillis, reminderMode, isEncrypted ->
                        mainViewModel.updateNote(
                            note.note.copy(
                                title = title, content = content, projectId = projectId, taskId = taskId,
                                colorHex = colorHex, isPinned = isPinned, reminderTimeMillis = reminderTimeMillis,
                                reminderMode = reminderMode, isEncrypted = isEncrypted
                            )
                        )
                        activeReadNote = null
                    },
                    onDelete = { noteId -> mainViewModel.deleteNote(noteId); activeReadNote = null }
                )
            }
            editorProject != null -> {
                val project = editorProject!!
                val currentMilestones = milestones.filter { it.projectId == project.id }
                ProjectEditorScreen(
                    project = project,
                    isNew = editorIsNew,
                    mainViewModel = mainViewModel,
                    allTasks = allTasks,
                    allNotes = allNotes,
                    milestones = currentMilestones,
                    onBack = { editorProject = null },
                    onNewTask = { onAddNewTaskForProject(project.id) },
                    onNewNote = { onAddNewNoteForProject(project.id) },
                    onSave = { savedProject, taskIds, noteIds, savedMilestones, savedAttachments, onSaved ->
                        mainViewModel.saveProjectDraft(
                            savedProject,
                            editorIsNew,
                            taskIds,
                            noteIds,
                            savedMilestones,
                            savedAttachments,
                            onSaved = {
                                editorProject = null
                                editorIsNew = false
                                selectedProjectId = savedProject.id
                                onSaved()
                            }
                        )
                    }
                )
            }
            selectedEntry != null -> {
                ProjectDetailScreen(
                    entry = selectedEntry,
                    tasks = allTasks.filter { it.task.projectId == selectedEntry.item.project.id },
                    notes = allNotes.filter { it.note.projectId == selectedEntry.item.project.id },
                    allTasks = allTasks,
                    allNotes = allNotes,
                    mainViewModel = mainViewModel,
                    onBack = { selectedProjectId = null },
                    onEdit = { editorProject = selectedEntry.item.project; editorIsNew = false },
                    onOpenMenu = { menuProject = selectedEntry.item },
                    onUpdateProject = { mainViewModel.updateProject(it.project) },
                    onTaskStatusChange = onTaskStatusChange,
                    onEditTask = onEditTask,
                    onAddTask = { onAddNewTaskForProject(selectedEntry.item.project.id) },
                    onAddNote = { onAddNewNoteForProject(selectedEntry.item.project.id) },
                    onOpenNote = { activeReadNote = it }
                )
            }
            else -> {
                ProjectsHome(
                    entries = grouped,
                    shownCount = sorted.size,
                    metaText = "${allEntries.size} projects · ${allEntries.count { it.health == ProjectHealth.BEHIND || it.health == ProjectHealth.AT_RISK }} behind · ${allEntries.count { it.metrics.daysLeft in 0L..7L }} due this week",
                    hasProjects = projectsWithStats.isNotEmpty() || archivedProjects.isNotEmpty(),
                    scope = ProjectScope.valueOf(selectedScope),
                    layout = ProjectLayout.valueOf(layout),
                    query = query,
                    order = ProjectOrder.valueOf(order),
                    onOpenScreenIndex = if (BuildConfig.DEBUG) ({ showScreenIndex = true }) else null,
                    onScope = { selectedScope = it.name },
                    onQuery = { query = it },
                    onFilter = { showFilters = true },
                    onOpenProject = { selectedProjectId = it.item.project.id },
                    onMenuProject = { menuProject = it.item },
                    onPinProject = { entry -> mainViewModel.updateProject(entry.item.project.copy(isPinned = !entry.item.project.isPinned)) }
                )
            }
        }

        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp))
    }

    if (showFilters) {
        ProjectsFilterSheet(
            scopeLabel = selectedScope.lowercase().replaceFirstChar { it.uppercase() },
            projectCount = scopeEntries.size,
            order = ProjectOrder.valueOf(order),
            layout = ProjectLayout.valueOf(layout),
            onLayout = { layout = it.name },
            newestFirst = newestFirst,
            grouping = ProjectGrouping.valueOf(grouping),
            includeArchived = showArchived,
            onlyBehind = onlyBehind,
            onlyOverdue = onlyOverdue,
            dueThisMonth = dueThisMonth,
            includeCompleted = includeCompleted,
            priorities = selectedPriorities,
            resultCount = sorted.size,
            totalCount = scopeEntries.size,
            onDismiss = { showFilters = false },
            onOrder = { order = it.name },
            onDirection = { newestFirst = it },
            onGrouping = { grouping = it.name },
            onArchived = { showArchived = it },
            onBehind = { onlyBehind = it },
            onOverdue = { onlyOverdue = it },
            onMonth = { dueThisMonth = it },
            onCompleted = { includeCompleted = it },
            onPriorities = { selectedPriorities = it },
            onReset = {
                order = ProjectOrder.DEADLINE.name
                newestFirst = false
                grouping = ProjectGrouping.HEALTH.name
                showArchived = false
                onlyBehind = false
                onlyOverdue = false
                dueThisMonth = false
                includeCompleted = true
                selectedPriorities = setOf("HIGH", "MEDIUM", "LOW")
            }
        )
    }

    if (showScreenIndex) {
        DebugScreenIndexSheet(onDismiss = { showScreenIndex = false })
    }

    if (menuProject != null) {
        val project = menuProject!!.project
        ProjectActionSheet(
            project = project,
            taskCount = menuProject!!.totalTasks,
            onDismiss = { menuProject = null },
            onAction = { action ->
                menuProject = null
                when (action) {
                    ProjectMenuAction.COMPLETE -> mainViewModel.updateProject(project.copy(status = "DONE"))
                    ProjectMenuAction.EDIT -> { editorProject = project; editorIsNew = false }
                    ProjectMenuAction.PIN -> mainViewModel.updateProject(project.copy(isPinned = !project.isPinned))
                    ProjectMenuAction.DUPLICATE -> mainViewModel.saveProject(
                        project.copy(
                            id = UUID.randomUUID().toString(), name = "${project.name} copy", isPinned = false,
                            archivedAt = null, deletedAt = null, createdTime = System.currentTimeMillis(),
                            lastEditedTime = System.currentTimeMillis()
                        ),
                        isNew = true
                    )
                    ProjectMenuAction.EXPORT -> {
                        val tasks = allTasks.filter { it.task.projectId == project.id }
                        val notes = allNotes.filter { it.note.projectId == project.id }
                        val markdown = buildString {
                            appendLine("# ${project.name}")
                            project.description?.takeIf { it.isNotBlank() }?.let { appendLine("\n$it") }
                            appendLine("\n## Tasks")
                            tasks.forEach { appendLine("- [${if (it.task.status == "Done") "x" else " "}] ${it.task.taskName}") }
                            appendLine("\n## Notes")
                            notes.forEach { appendLine("- ${if (it.note.isEncrypted) "Locked note" else it.note.title}") }
                        }
                        mainViewModel.shareExport(project.name, markdown)
                    }
                    ProjectMenuAction.ARCHIVE -> mainViewModel.updateProject(project.copy(archivedAt = System.currentTimeMillis()))
                    ProjectMenuAction.DELETE -> {
                        mainViewModel.deleteProject(project.id)
                        pendingDeleteUndo = project
                        selectedProjectId = null
                    }
                }
            }
        )
    }
}

@Composable
private fun ProjectsHome(
    entries: Map<String, List<ProjectEntry>>,
    shownCount: Int,
    metaText: String,
    hasProjects: Boolean,
    scope: ProjectScope,
    layout: ProjectLayout,
    query: String,
    order: ProjectOrder,
    onOpenScreenIndex: (() -> Unit)?,
    onScope: (ProjectScope) -> Unit,
    onQuery: (String) -> Unit,
    onFilter: () -> Unit,
    onOpenProject: (ProjectEntry) -> Unit,
    onMenuProject: (ProjectEntry) -> Unit,
    onPinProject: (ProjectEntry) -> Unit
) {
    val allEntries = entries.values.flatten()
    val scrollPadding = PaddingValues(
        start = NotesTokens.PageHorizontal,
        end = NotesTokens.PageHorizontal,
        top = NotesTokens.Space2,
        bottom = NotesTokens.Space104
    )
    Column(Modifier.fillMaxSize().background(NotesTokens.Background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Projects", color = NotesTokens.TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                Text(
                    metaText,
                    color = NotesTokens.TextTertiary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onOpenScreenIndex != null) Modifier.clickable(onClick = onOpenScreenIndex) else Modifier,
                )
            }
            IconButtonSurface(Icons.Filled.FilterList, "Sort and filter", onFilter)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(46.dp),
            color = NotesTokens.Surface,
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(18.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isBlank()) Text("Search goals, tasks, notes", color = NotesTokens.TextTertiary, fontSize = 13.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = 13.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(NotesTokens.TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotBlank()) {
                    IconButton(onClick = { onQuery("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Clear, "Clear search", tint = NotesTokens.TextSecondary, modifier = Modifier.size(17.dp))
                    }
                } else {
                    Icon(Icons.Filled.Mic, "Voice search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(NotesTokens.Space8))
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = NotesTokens.PageHorizontal).height(NotesTokens.Space40),
            color = NotesTokens.Surface,
            shape = CircleShape
        ) {
            Row(Modifier.fillMaxSize().padding(NotesTokens.Space3), verticalAlignment = Alignment.CenterVertically) {
                ProjectScope.values().forEach { item ->
                    val selected = scope == item
                    Row(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(NotesTokens.Space17))
                            .background(if (selected) NotesTokens.TextPrimary else Color.Transparent)
                            .clickable { onScope(item) }
                            .padding(horizontal = NotesTokens.Space3),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item == ProjectScope.PINNED) {
                            Icon(
                                Icons.Filled.FavoriteBorder,
                                null,
                                tint = if (selected) NotesTokens.Background else NotesTokens.TextTertiary,
                                modifier = Modifier.size(NotesTokens.Space12)
                            )
                            Spacer(Modifier.width(NotesTokens.Space3))
                        }
                        Text(
                            when (item) {
                                ProjectScope.ALL -> "All"
                                ProjectScope.PINNED -> "Pinned"
                                ProjectScope.ACTIVE -> "Active"
                                ProjectScope.COMPLETED -> "Completed"
                            },
                            color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary,
                            fontSize = NotesTokens.Type10,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(NotesTokens.Space7))

        if (allEntries.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val showNoResults = query.isNotBlank() || hasProjects
                Text(if (showNoResults) "No matching projects" else "No projects yet", color = NotesTokens.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(if (showNoResults) "Try another name or adjust the filters." else "Start with one goal and a few useful milestones.", color = NotesTokens.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                if (!hasProjects) Text("Use the + button to create your first goal.", color = NotesTokens.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        } else if (layout == ProjectLayout.LIST) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = scrollPadding,
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)
            ) {
                entries.forEach { (heading, projects) ->
                    if (heading.isNotBlank()) item(key = "project-section-$heading") { ProjectSectionLabel(heading, projects.size) }
                    items(projects, key = { it.item.project.id }) { entry ->
                        ProjectGoalCard(
                            entry = entry,
                            onClick = { onOpenProject(entry) },
                            onPin = { onPinProject(entry) },
                            onMenu = { onMenuProject(entry) }
                        )
                    }
                }
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = NotesTokens.PageHorizontal,
                    end = NotesTokens.PageHorizontal,
                    top = NotesTokens.Space4,
                    bottom = NotesTokens.Space104
                ),
                horizontalArrangement = Arrangement.spacedBy(NotesTokens.GridGap),
                verticalItemSpacing = NotesTokens.GridGap
            ) {
                entries.forEach { (heading, projects) ->
                    if (heading.isNotBlank()) item(span = StaggeredGridItemSpan.FullLine, key = "grid-section-$heading") {
                        ProjectSectionLabel(heading, projects.size)
                    }
                    items(projects, key = { it.item.project.id }) { entry ->
                        ProjectGoalGridCard(
                            entry = entry,
                            onClick = { onOpenProject(entry) },
                            onPin = { onPinProject(entry) },
                            onMenu = { onMenuProject(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconButtonSurface(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = NotesTokens.Surface
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, description, tint = NotesTokens.TextSecondary, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun ProjectSectionLabel(label: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        val tint = when (label) {
            "BEHIND SCHEDULE", "AT RISK", "OVERDUE" -> NotesTokens.HealthBehind
            "ON TRACK" -> NotesTokens.HealthOnTrack
            "COMPLETED", "DONE" -> NotesTokens.AccentBlue
            "PAUSED", "ON HOLD" -> NotesTokens.TextTertiary
            else -> NotesTokens.TextTertiary
        }
        Box(Modifier.size(6.dp).background(tint, CircleShape))
        Text(label, color = NotesTokens.TextTertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(count.toString(), color = NotesTokens.TextFaint, fontSize = 10.sp)
    }
}

@Composable
private fun ProjectGoalCard(entry: ProjectEntry, onClick: () -> Unit, onPin: () -> Unit, onMenu: () -> Unit) {
    val project = entry.item.project
    val accent = projectAccent(project.colorHex)
    val cardColor = projectCardTint(project)
    val pinTint = projectPinTint(cardColor, project.isPinned)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = cardColor,
        border = BorderStroke(NotesTokens.Space1, NotesTokens.Hairline)
    ) {
        Column(
            Modifier.padding(horizontal = NotesTokens.Space13, vertical = NotesTokens.Space8),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)) {
                ProjectIconTile(project, accent, NotesTokens.Space30)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                    Text(project.name, color = NotesTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        project.description?.takeIf { it.isNotBlank() } ?: relativeTouched(project.lastEditedTime),
                        color = if (project.description.isNullOrBlank()) NotesTokens.TextTertiary else NotesTokens.TextSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPin, modifier = Modifier.size(26.dp)) {
                        Icon(if (project.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "${if (project.isPinned) "Unpin" else "Pin"} ${project.name}", tint = pinTint, modifier = Modifier.size(NotesTokens.Space14))
                    }
                    IconButton(onClick = onMenu, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Filled.MoreVert, "Manage ${project.name}", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                    }
                }
            }
            GoalTrack(entry.metrics.progress, entry.metrics.elapsed, accent)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${(entry.metrics.progress * 100).toInt()}% · ${entry.item.completedTasks}/${entry.item.totalTasks} tasks",
                    color = NotesTokens.TextSecondary,
                    fontSize = NotesTokens.TimestampSize,
                    maxLines = 1
                )
                Text(remainingLabel(entry.metrics.daysLeft), color = NotesTokens.TextTertiary, fontSize = NotesTokens.TimestampSize, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                MilestoneRatio(entry.milestones, accent)
                Spacer(Modifier.weight(1f))
                HealthTag(entry.health, entry.metrics, compact = true)
                PriorityTag(project.priority)
            }
        }
    }
}

@Composable
private fun ProjectGoalGridCard(entry: ProjectEntry, onClick: () -> Unit, onPin: () -> Unit, onMenu: () -> Unit) {
    val project = entry.item.project
    val accent = projectAccent(project.colorHex)
    val cardColor = projectCardTint(project)
    val pinTint = projectPinTint(cardColor, project.isPinned)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = cardColor,
        border = BorderStroke(NotesTokens.Space1, NotesTokens.Hairline)
    ) {
        Column(
            Modifier.padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space8),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProjectIconTile(project, accent, 28.dp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onPin, modifier = Modifier.size(NotesTokens.Space24)) {
                    Icon(if (project.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "${if (project.isPinned) "Unpin" else "Pin"} ${project.name}", tint = pinTint, modifier = Modifier.size(NotesTokens.Space14))
                }
                IconButton(onClick = onMenu, modifier = Modifier.size(NotesTokens.Space24)) {
                    Icon(Icons.Filled.MoreVert, "Manage ${project.name}", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                }
            }
            Text(project.name, color = NotesTokens.TextPrimary, fontSize = NotesTokens.CardTitleSize, lineHeight = NotesTokens.Type17, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                project.description?.takeIf { it.isNotBlank() } ?: relativeTouched(project.lastEditedTime),
                color = if (project.description.isNullOrBlank()) NotesTokens.TextTertiary else NotesTokens.TextSecondary,
                fontSize = NotesTokens.BodySize,
                lineHeight = NotesTokens.Type16,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            GoalTrack(entry.metrics.progress, entry.metrics.elapsed, accent)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${(entry.metrics.progress * 100).toInt()}% · ${entry.item.completedTasks}/${entry.item.totalTasks}", color = NotesTokens.TextSecondary, fontSize = NotesTokens.TimestampSize, maxLines = 1)
                Text(remainingLabel(entry.metrics.daysLeft), color = NotesTokens.TextTertiary, fontSize = NotesTokens.TimestampSize, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) {
                MilestoneRatio(entry.milestones, accent)
                HealthTag(entry.health, entry.metrics, compact = true)
                Spacer(Modifier.weight(1f))
                PriorityTag(project.priority)
            }
        }
    }
}

private fun projectCardTint(project: Project): Color =
    if (project.colorHex.isNullOrBlank()) NotesTokens.Surface else noteTint(project.id, project.colorHex)

private fun projectPinTint(background: Color, isPinned: Boolean): Color = when {
    isPinned -> NotesTokens.HeartActive
    background.luminance() > .28f -> Color(0xFF555762)
    else -> Color(0xFF9294A0)
}

@Composable
private fun ProjectIconTile(project: Project, accent: Color, size: androidx.compose.ui.unit.Dp) {
    Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = .14f), modifier = Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(ProjectIcons.getIcon(project.iconName, project.name, project.description), project.name, tint = accent, modifier = Modifier.size(size * .52f))
        }
    }
}

@Composable
private fun GoalTrack(progress: Float, elapsed: Float, accent: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(4.dp)) {
        val width = maxWidth
        Box(Modifier.fillMaxSize().clip(CircleShape).background(NotesTokens.ProjectProgressTrack))
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(accent))
        Box(
            Modifier.offset(x = width * elapsed.coerceIn(0f, 1f) - 1.dp).width(2.dp).fillMaxHeight()
                .clip(CircleShape).background(NotesTokens.ProjectTodayTick)
        )
    }
}

@Composable
private fun MilestoneRatio(milestones: List<ProjectMilestone>, accent: Color) {
    if (milestones.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        milestones.take(3).forEach { milestone ->
            Box(Modifier.size(5.dp).background(if (milestone.completedAt != null) accent else NotesTokens.TextFaint, CircleShape))
        }
        Text("${milestones.count { it.completedAt != null }}/${milestones.size}", color = NotesTokens.TextTertiary, fontSize = 9.5.sp)
    }
}

@Composable
private fun PriorityTag(priority: String?) {
    val (label, tint) = when (priority?.uppercase()) {
        "HIGH" -> "High" to NotesTokens.PriorityHigh
        "LOW" -> "Low" to NotesTokens.PriorityLow
        else -> "Medium" to NotesTokens.PriorityMedium
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(5.dp).background(tint, CircleShape))
        Text(label, color = tint.copy(alpha = .9f), fontSize = 9.5.sp, maxLines = 1)
    }
}

@Composable
private fun HealthTag(health: ProjectHealth, metrics: ProjectProductivityHelper.Metrics, compact: Boolean = false) {
    val label = when (health) {
        ProjectHealth.BEHIND -> if (compact) "Behind" else metrics.daysBehind?.let { "$it days behind" } ?: "Behind"
        ProjectHealth.AT_RISK -> "At risk"
        ProjectHealth.ON_TRACK -> "On track"
        ProjectHealth.PAUSED -> "Paused"
        ProjectHealth.COMPLETED -> "Completed"
    }
    val tint = when (health) {
        ProjectHealth.BEHIND, ProjectHealth.AT_RISK -> NotesTokens.HealthBehind
        ProjectHealth.ON_TRACK -> NotesTokens.HealthOnTrack
        ProjectHealth.PAUSED -> NotesTokens.TextTertiary
        ProjectHealth.COMPLETED -> NotesTokens.AccentBlue
    }
    Surface(shape = RoundedCornerShape(6.dp), color = tint.copy(alpha = .12f)) {
        Text(label, color = tint, fontSize = if (compact) 8.5.sp else 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp), maxLines = 1)
    }
}

internal fun projectAccent(hex: String?): Color = hex?.let {
    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
} ?: NotesTokens.AccentBlue

private fun dayPosition(project: Project, elapsed: Float): String {
    val days = runCatching {
        ChronoUnit.DAYS.between(LocalDate.parse(project.startDate), LocalDate.parse(project.endDate)).coerceAtLeast(1)
    }.getOrNull() ?: return "No timeline"
    return "day ${(elapsed * days).toInt().coerceIn(0, days.toInt())} of $days"
}

internal fun remainingLabel(daysLeft: Long?): String = when {
    daysLeft == null -> "No date"
    daysLeft < 0 -> "${-daysLeft}d overdue"
    daysLeft == 0L -> "Due today"
    else -> "$daysLeft d left"
}

internal fun relativeTouched(time: Long): String {
    val age = (System.currentTimeMillis() - time).coerceAtLeast(0L)
    val minutes = age / 60_000L
    return when {
        minutes < 1 -> "touched just now"
        minutes < 60 -> "touched ${minutes}m ago"
        minutes < 24 * 60 -> "touched ${minutes / 60}h ago"
        else -> "touched ${minutes / (24 * 60)}d ago"
    }
}
