package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import com.example.alivetasks.ui.screens.notes.FullScreenNoteEditor
import com.example.alivetasks.ui.screens.projects.*
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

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

    // Page Controls State: View Mode, Group By, Sort By, Search Query, Filter Capsule
    var viewMode by remember { mutableStateOf(ProjectViewMode.LIST) }
    var groupBy by remember { mutableStateOf(ProjectGroupOption.TIMELINE) }
    var sortBy by remember { mutableStateOf(ProjectSortOption.NEAREST_DEADLINE) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilterId by remember { mutableStateOf("all") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    val today = remember { LocalDate.now() }
    val todayDateStr = remember(today) { today.toString() }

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

    // Projects paired with calculated health
    val projectsWithHealth = remember(projectsWithStats, allTasks, todayDateStr) {
        projectsWithStats.map { item ->
            val pTasks = allTasks.filter { it.task.projectId == item.project.id }
            val health = ProjectProductivityHelper.computeHealth(item, pTasks, todayDateStr)
            item to health
        }
    }

    // Portfolio Health metrics
    val totalProjectsCount = projectsWithStats.size
    val onTrackCount = remember(projectsWithHealth) {
        projectsWithHealth.count { it.second == ProjectHealth.ON_TRACK }
    }
    val atRiskCount = remember(projectsWithHealth) {
        projectsWithHealth.count { it.second == ProjectHealth.AT_RISK }
    }
    val completedCount = remember(projectsWithHealth) {
        projectsWithHealth.count { it.second == ProjectHealth.COMPLETED }
    }
    val avgProgressPercent = remember(projectsWithStats) {
        if (projectsWithStats.isNotEmpty()) {
            val totalRatios = projectsWithStats.sumOf {
                if (it.totalTasks > 0) (it.completedTasks.toDouble() / it.totalTasks.toDouble()) else 0.0
            }
            ((totalRatios / projectsWithStats.size) * 100).toInt()
        } else 0
    }

    // Filtered & Sorted Projects list
    val filteredAndSortedProjects = remember(
        projectsWithHealth,
        activeFilterId,
        searchQuery,
        sortBy
    ) {
        var list = projectsWithHealth.filter { (item, health) ->
            when (activeFilterId) {
                "on_track" -> health == ProjectHealth.ON_TRACK
                "at_risk" -> health == ProjectHealth.AT_RISK
                "completed" -> health == ProjectHealth.COMPLETED
                else -> true
            }
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter { (item, _) ->
                item.project.name.lowercase().contains(q) ||
                item.project.description?.lowercase()?.contains(q) == true
            }
        }

        list.sortedWith { a, b ->
            when (sortBy) {
                ProjectSortOption.NEAREST_DEADLINE -> {
                    val dateA = a.first.project.endDate
                    val dateB = b.first.project.endDate
                    when {
                        dateA == null && dateB == null -> 0
                        dateA == null -> 1
                        dateB == null -> -1
                        else -> dateA.compareTo(dateB)
                    }
                }
                ProjectSortOption.HEALTH_AT_RISK_FIRST -> {
                    fun healthWeight(h: ProjectHealth): Int = when (h) {
                        ProjectHealth.AT_RISK -> 0
                        ProjectHealth.ON_TRACK -> 1
                        ProjectHealth.COMPLETED -> 2
                    }
                    healthWeight(a.second).compareTo(healthWeight(b.second))
                }
                ProjectSortOption.PROGRESS_DESC -> {
                    val progA = if (a.first.totalTasks > 0) a.first.completedTasks.toFloat() / a.first.totalTasks else 0f
                    val progB = if (b.first.totalTasks > 0) b.first.completedTasks.toFloat() / b.first.totalTasks else 0f
                    progB.compareTo(progA)
                }
                ProjectSortOption.PROGRESS_ASC -> {
                    val progA = if (a.first.totalTasks > 0) a.first.completedTasks.toFloat() / a.first.totalTasks else 0f
                    val progB = if (b.first.totalTasks > 0) b.first.completedTasks.toFloat() / b.first.totalTasks else 0f
                    progA.compareTo(progB)
                }
                ProjectSortOption.NAME_AZ -> {
                    a.first.project.name.compareTo(b.first.project.name, ignoreCase = true)
                }
            }
        }
    }

    // Grouping computation for List and Grid modes
    val groupedSections = remember(filteredAndSortedProjects, groupBy, todayDateStr, allTasks) {
        val endOfWeek = today.plusDays((7 - today.dayOfWeek.value).toLong()).toString()
        val endOfMonth = today.withDayOfMonth(today.lengthOfMonth()).toString()

        when (groupBy) {
            ProjectGroupOption.TIMELINE -> {
                val map = linkedMapOf<String, MutableList<Pair<ProjectWithStats, ProjectHealth>>>()
                map["Overdue / At Risk"] = mutableListOf()
                map["Due This Week"] = mutableListOf()
                map["Due This Month"] = mutableListOf()
                map["Later / Ongoing"] = mutableListOf()
                map["Completed"] = mutableListOf()

                filteredAndSortedProjects.forEach { (item, health) ->
                    val endDate = item.project.endDate
                    when {
                        health == ProjectHealth.AT_RISK -> map["Overdue / At Risk"]?.add(item to health)
                        health == ProjectHealth.COMPLETED -> map["Completed"]?.add(item to health)
                        !endDate.isNullOrBlank() && endDate <= endOfWeek -> map["Due This Week"]?.add(item to health)
                        !endDate.isNullOrBlank() && endDate <= endOfMonth -> map["Due This Month"]?.add(item to health)
                        else -> map["Later / Ongoing"]?.add(item to health)
                    }
                }
                map.filter { it.value.isNotEmpty() }
            }
            ProjectGroupOption.HEALTH -> {
                val map = linkedMapOf<String, MutableList<Pair<ProjectWithStats, ProjectHealth>>>()
                map["At Risk"] = mutableListOf()
                map["On Track"] = mutableListOf()
                map["Completed"] = mutableListOf()

                filteredAndSortedProjects.forEach { (item, health) ->
                    when (health) {
                        ProjectHealth.AT_RISK -> map["At Risk"]?.add(item to health)
                        ProjectHealth.ON_TRACK -> map["On Track"]?.add(item to health)
                        ProjectHealth.COMPLETED -> map["Completed"]?.add(item to health)
                    }
                }
                map.filter { it.value.isNotEmpty() }
            }
            ProjectGroupOption.STATUS -> {
                val map = linkedMapOf<String, MutableList<Pair<ProjectWithStats, ProjectHealth>>>()
                map["In Progress"] = mutableListOf()
                map["Not Started"] = mutableListOf()
                map["On Hold"] = mutableListOf()
                map["Done"] = mutableListOf()

                filteredAndSortedProjects.forEach { (item, health) ->
                    when (item.project.status.uppercase()) {
                        "NOT_STARTED" -> map["Not Started"]?.add(item to health)
                        "ON_HOLD" -> map["On Hold"]?.add(item to health)
                        "DONE" -> map["Done"]?.add(item to health)
                        else -> map["In Progress"]?.add(item to health)
                    }
                }
                map.filter { it.value.isNotEmpty() }
            }
            ProjectGroupOption.PRIORITY -> {
                val map = linkedMapOf<String, MutableList<Pair<ProjectWithStats, ProjectHealth>>>()
                map["High Priority"] = mutableListOf()
                map["Medium Priority"] = mutableListOf()
                map["Low Priority"] = mutableListOf()

                filteredAndSortedProjects.forEach { (item, health) ->
                    val pTasks = allTasks.filter { it.task.projectId == item.project.id }
                    val prio = ProjectProductivityHelper.computeEffectivePriority(pTasks, item.project.priority)
                    when {
                        prio.equals("High", ignoreCase = true) -> map["High Priority"]?.add(item to health)
                        prio.equals("Low", ignoreCase = true) -> map["Low Priority"]?.add(item to health)
                        else -> map["Medium Priority"]?.add(item to health)
                    }
                }
                map.filter { it.value.isNotEmpty() }
            }
            ProjectGroupOption.NONE -> {
                emptyMap()
            }
        }
    }

    val density = LocalDensity.current
    var floatingHeaderHeightPx by remember { mutableIntStateOf(0) }
    val floatingHeaderHeightDp = with(density) {
        if (floatingHeaderHeightPx > 0) floatingHeaderHeightPx.toDp() else 148.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
    ) {
        // ── 1. SCROLLABLE MAIN CONTENT (Goes under floating header right to the top) ──
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            if (filteredAndSortedProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = floatingHeaderHeightDp + 24.dp, bottom = 110.dp),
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
            } else when (viewMode) {
                // ── A. BOARD (KANBAN) VIEW ──────────────────────────────────────
                ProjectViewMode.BOARD -> {
                    ProjectsBoardSection(
                        projectsWithStats = filteredAndSortedProjects.map { it.first },
                        allTasks = allTasks,
                        todayDateStr = todayDateStr,
                        onClickProject = { selectedProjectForTray = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = floatingHeaderHeightDp + 6.dp)
                    )
                }

                // ── B. 2-COLUMN GRID VIEW ──────────────────────────────────────
                ProjectViewMode.GRID -> {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = floatingHeaderHeightDp + 8.dp, bottom = 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp
                    ) {
                        if (groupBy == ProjectGroupOption.NONE || groupedSections.isEmpty()) {
                            items(filteredAndSortedProjects, key = { it.first.project.id }) { (item, _) ->
                                ProjectGridCard(
                                    projectWithStats = item,
                                    allTasks = allTasks,
                                    todayDateStr = todayDateStr,
                                    onClickProject = { selectedProjectForTray = item },
                                    onEdit = { projectToEdit = item.project; showProjectDialog = true },
                                    onDelete = { mainViewModel.deleteProject(item.project.id) }
                                )
                            }
                        } else {
                            groupedSections.forEach { (sectionTitle, sectionItems) ->
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    ProjectSectionHeader(
                                        title = sectionTitle,
                                        count = sectionItems.size
                                    )
                                }
                                items(sectionItems, key = { it.first.project.id }) { (item, _) ->
                                    ProjectGridCard(
                                        projectWithStats = item,
                                        allTasks = allTasks,
                                        todayDateStr = todayDateStr,
                                        onClickProject = { selectedProjectForTray = item },
                                        onEdit = { projectToEdit = item.project; showProjectDialog = true },
                                        onDelete = { mainViewModel.deleteProject(item.project.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // ── C. DETAILED LIST VIEW ──────────────────────────────────────
                ProjectViewMode.LIST -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = floatingHeaderHeightDp + 8.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (groupBy == ProjectGroupOption.NONE || groupedSections.isEmpty()) {
                            items(filteredAndSortedProjects, key = { it.first.project.id }) { (item, _) ->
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
                                    onClickProject = { selectedProjectForTray = item },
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
                                    onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) },
                                    todayDateStr = todayDateStr
                                )
                            }
                        } else {
                            groupedSections.forEach { (sectionTitle, sectionItems) ->
                                item(key = "header_$sectionTitle") {
                                    ProjectSectionHeader(
                                        title = sectionTitle,
                                        count = sectionItems.size
                                    )
                                }
                                items(sectionItems, key = { it.first.project.id }) { (item, _) ->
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
                                        onClickProject = { selectedProjectForTray = item },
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
                                        onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) },
                                        todayDateStr = todayDateStr
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 2. FLOATING TOP HEADER & FILTER ROW (Pinned on top with smooth backdrop) ──
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onGloballyPositioned { floatingHeaderHeightPx = it.size.height }
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0.0f to colors.screenBackground,
                        0.85f to colors.screenBackground,
                        1.0f to colors.screenBackground.copy(alpha = 0f)
                    )
                )
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ── TOP TITLE ROW ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. View Mode Switcher: single 38.dp button matching Notes tab
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                viewMode = when (viewMode) {
                                    ProjectViewMode.LIST -> ProjectViewMode.GRID
                                    ProjectViewMode.GRID -> ProjectViewMode.BOARD
                                    ProjectViewMode.BOARD -> ProjectViewMode.LIST
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (viewMode) {
                                    ProjectViewMode.LIST -> Icons.AutoMirrored.Filled.ViewList
                                    ProjectViewMode.GRID -> Icons.Filled.GridView
                                    ProjectViewMode.BOARD -> ModernIcons.Sparkle
                                },
                                contentDescription = "Switch View Mode",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 2. Group By icon button (38.dp matching Notes button)
                    Box {
                        val isGroupActive = groupBy != ProjectGroupOption.NONE
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (isGroupActive) colors.actionPillBackground else colors.secondaryPillBackground,
                            border = if (isGroupActive) null else colors.secondaryPillBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { groupMenuExpanded = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = "Group By",
                                    tint = if (isGroupActive) colors.actionPillContent else colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = groupMenuExpanded,
                            onDismissRequest = { groupMenuExpanded = false }
                        ) {
                            ProjectGroupOption.values().forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = opt.displayName,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (groupBy == opt) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (groupBy == opt) MaterialTheme.colorScheme.primary else colors.textPrimary
                                        )
                                    },
                                    onClick = { groupBy = opt; groupMenuExpanded = false }
                                )
                            }
                        }
                    }

                    // 3. Sort By icon button (38.dp matching Notes button)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { sortMenuExpanded = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort By",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            ProjectSortOption.values().forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = opt.displayName,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (sortBy == opt) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (sortBy == opt) MaterialTheme.colorScheme.primary else colors.textPrimary
                                        )
                                    },
                                    onClick = { sortBy = opt; sortMenuExpanded = false }
                                )
                            }
                        }
                    }

                    // 4. Search icon toggle — placed at the right last (38.dp matching Notes button)
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = if (isSearchOpen) colors.actionPillBackground else colors.secondaryPillBackground,
                        border = if (isSearchOpen) null else colors.secondaryPillBorder,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                isSearchOpen = !isSearchOpen
                                if (!isSearchOpen) searchQuery = ""
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.Search,
                                contentDescription = "Search",
                                tint = if (isSearchOpen) colors.actionPillContent else colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // ── EXPANDABLE SEARCH BAR ──────────────────────────────────────────────
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(150))
            ) {
                LaunchedEffect(isSearchOpen) {
                    if (isSearchOpen) searchFocusRequester.requestFocus()
                }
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
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search projects, descriptions...",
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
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
            }

            // ── UNIFIED PROJECT HEALTH 4-CARD ROW ──────────────────────────────────
            PortfolioHealthGrid(
                totalCount = totalProjectsCount,
                onTrackCount = onTrackCount,
                atRiskCount = atRiskCount,
                completedCount = completedCount,
                activeFilterId = activeFilterId,
                onFilterSelected = { activeFilterId = it }
            )
        }
    }

    if (showProjectDialog) {
        ProjectDialog(
            projectToEdit = projectToEdit,
            onDismiss = { showProjectDialog = false },
            onSave = { name, description, colorHex, iconName, startDate, endDate, startTime, endTime, priority, status ->
                if (projectToEdit == null) {
                    mainViewModel.createProject(name, description, colorHex, iconName, startDate, endDate, startTime, endTime, priority, status)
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
                            endTime = endTime,
                            priority = priority ?: projectToEdit!!.priority,
                            status = status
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
            onAddNote = {
                val projId = selectedProjectForTray?.project?.id
                selectedProjectForTray = null
                if (projId != null) {
                    onAddNewNoteForProject(projId)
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
// Section Header for Grouped Views
// -----------------------------------------------------------------------------
@Composable
fun ProjectSectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    // Group icon and accent color based on section title
    val (icon, accentColor) = when {
        title.contains("Overdue", ignoreCase = true) || title.contains("At Risk", ignoreCase = true) ->
            ModernIcons.Sparkle to Color(0xFFEF4444)
        title.contains("Week", ignoreCase = true) ->
            ModernIcons.Clock to Color(0xFFF59E0B)
        title.contains("Month", ignoreCase = true) ->
            ModernIcons.RoundedCalendar to Color(0xFF3B82F6)
        title.contains("Later", ignoreCase = true) || title.contains("Ongoing", ignoreCase = true) ->
            ModernIcons.Zap to Color(0xFF8B5CF6)
        title.contains("Completed", ignoreCase = true) || title.contains("Done", ignoreCase = true) ->
            ModernIcons.Check to Color(0xFF10B981)
        title.contains("On Track", ignoreCase = true) ->
            ModernIcons.Check to Color(0xFF10B981)
        title.contains("On Hold", ignoreCase = true) ->
            ModernIcons.Clock to Color(0xFFF59E0B)
        title.contains("High", ignoreCase = true) ->
            ModernIcons.RoundedFlame to Color(0xFFEF4444)
        title.contains("Medium", ignoreCase = true) ->
            ModernIcons.Zap to Color(0xFFF59E0B)
        title.contains("Low", ignoreCase = true) ->
            ModernIcons.RoundedFolder to Color(0xFF3B82F6)
        else ->
            ModernIcons.RoundedFolder to colors.textSecondary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = accentColor.copy(alpha = 0.12f),
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = colors.textPrimary
            )
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.cardSurfaceSubtle,
            border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.5f))
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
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
    onSave: (name: String, description: String?, colorHex: String?, iconName: String?, startDate: String?, endDate: String?, startTime: String?, endTime: String?, priority: String?, status: String) -> Unit
) = com.example.alivetasks.ui.screens.projects.ProjectDialog(
    projectToEdit = projectToEdit,
    onDismiss = onDismiss,
    onSave = onSave
)
