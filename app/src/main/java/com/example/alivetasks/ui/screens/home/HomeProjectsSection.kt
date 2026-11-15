package com.example.alivetasks.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.TaskSheetContent
import com.example.alivetasks.ui.screens.projects.ProjectHealth
import com.example.alivetasks.ui.screens.projects.ProjectProductivityHelper
import com.example.alivetasks.ui.theme.AppTheme
import kotlinx.coroutines.launch

@Composable
fun HomeProjectsSection(
    projectsWithStats: List<ProjectWithStats>,
    onProjectClick: (ProjectWithStats) -> Unit,
    onSeeAllClick: () -> Unit
) {
    if (projectsWithStats.isEmpty()) return

    val colors = AppTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val projGridRows = if (projectsWithStats.size <= 1) 1 else 2
    val projGridHeight = if (projGridRows == 1) 86.dp else 182.dp
    val projCardsPerPage = if (projGridRows == 1) 2 else 4
    val projPageCount = remember(projectsWithStats.size, projCardsPerPage) {
        (projectsWithStats.size + projCardsPerPage - 1) / projCardsPerPage
    }
    val projGridState = rememberLazyGridState()

    val currentProjPage by remember {
        derivedStateOf {
            val visibleItems = projGridState.layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) 0
            else {
                val firstItem = visibleItems.first().index
                val lastItem = visibleItems.last().index
                val midItem = (firstItem + lastItem) / 2
                (midItem / projCardsPerPage).coerceIn(0, (projPageCount - 1).coerceAtLeast(0))
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Active Projects",
            actionLabel = "See all",
            onAction = onSeeAllClick
        )

        LazyHorizontalGrid(
            state = projGridState,
            rows = GridCells.Fixed(projGridRows),
            modifier = Modifier
                .fillMaxWidth()
                .height(projGridHeight),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) {
            items(projectsWithStats, key = { it.project.id }) { item ->
                ProjectMiniCard(item = item) {
                    onProjectClick(item)
                }
            }
        }

        if (projPageCount > 1) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (page in 0 until projPageCount) {
                        val isSelected = page == currentProjPage
                        val dashWidth by animateDpAsState(
                            targetValue = if (isSelected) 18.dp else 6.dp,
                            label = "proj_dash_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(dashWidth)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) colors.textPrimary else colors.dividerColor
                                )
                                .clickable {
                                    coroutineScope.launch {
                                        projGridState.animateScrollToItem(page * projCardsPerPage)
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectMiniCard(
    item: ProjectWithStats,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val proj = item.project
    val progress = if (item.totalTasks > 0) item.completedTasks.toFloat() / item.totalTasks else 0f
    val animProg by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "projProg"
    )

    Surface(
        modifier = Modifier
            .width(172.dp)
            .height(86.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Project Theme Icon (Replaces the raw dot!)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.cardSurfaceSubtle,
                            border = colors.cardBorder,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ProjectIcons.getIcon(proj.iconName, proj.name, proj.description),
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            proj.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "${item.completedTasks}/${item.totalTasks} done",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                // Mini Arc
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 3.dp.toPx()
                        val inset = sw / 2f
                        val sz = Size(size.width - sw, size.height - sw)
                        drawArc(
                            colors.cardSurfaceSubtle,
                            -90f,
                            360f,
                            false,
                            Offset(inset, inset),
                            sz,
                            style = Stroke(sw, cap = StrokeCap.Round)
                        )
                        if (animProg > 0f) {
                            drawArc(
                                colors.actionPillBackground,
                                -90f,
                                360f * animProg,
                                false,
                                Offset(inset, inset),
                                sz,
                                style = Stroke(sw, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Text(
                        "${(animProg * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                }
            }
            // Linear Progress Bar
            LinearProgressIndicator(
                progress = { animProg },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = colors.actionPillBackground,
                trackColor = colors.cardSurfaceSubtle
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailSheet(
    projectWithStats: ProjectWithStats,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    onDismiss: () -> Unit,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTask: () -> Unit,
    onAddNote: (() -> Unit)? = null,
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((String, String) -> Unit)? = null,
    onViewInProjectsTab: (() -> Unit)? = null,
    mainViewModel: MainViewModel? = null
) {
    val colors = AppTheme.colors
    val project = projectWithStats.project

    // Inline navigation state inside the project tray
    var inlineNote by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var inlineTask by remember { mutableStateOf<TaskWithRelatedNames?>(null) }

    // Keep active inline task & note synced with real-time updates from Room
    val currentInlineTask = remember(inlineTask, allTasks) {
        if (inlineTask == null) null
        else allTasks.find { it.task.id == inlineTask!!.task.id } ?: inlineTask
    }
    val currentInlineNote = remember(inlineNote, allNotes) {
        if (inlineNote == null) null
        else allNotes.find { it.note.id == inlineNote!!.note.id } ?: inlineNote
    }
    val isSubView = currentInlineNote != null || currentInlineTask != null

    val projectTasks = remember(allTasks, project.id) {
        allTasks.filter { it.task.projectId == project.id }
    }
    val projectNotes = remember(allNotes, project.id) {
        allNotes.filter { it.note.projectId == project.id }
    }

    val todayDateStr = remember { java.time.LocalDate.now().toString() }
    val health = remember(projectWithStats, projectTasks, todayDateStr) {
        ProjectProductivityHelper.computeHealth(projectWithStats, projectTasks, todayDateStr)
    }
    val priority = remember(project.priority, projectTasks) {
        ProjectProductivityHelper.computeEffectivePriority(projectTasks, project.priority)
    }
    val overdueTasksCount = remember(projectTasks, todayDateStr) {
        projectTasks.count {
            it.task.status != UiConstants.TaskStatus.DONE &&
            !it.task.dueStartDate.isNullOrBlank() &&
            it.task.dueStartDate < todayDateStr
        }
    }

    val completedTasksCount = projectTasks.count { it.task.status == UiConstants.TaskStatus.DONE }
    val totalTasksCount = projectTasks.size
    val pendingTasksCount = totalTasksCount - completedTasksCount
    val progress = if (totalTasksCount > 0) completedTasksCount.toFloat() / totalTasksCount else 0f
    val animProgress by animateFloatAsState(progress, tween(600), label = "sheetProjProg")

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            if (isSubView) {
                inlineNote = null
                inlineTask = null
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding(),
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        properties = ModalBottomSheetDefaults.properties(
            shouldDismissOnBackPress = !isSubView
        ),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 14.dp, bottom = 12.dp)
                    .size(width = 40.dp, height = 4.5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.dividerColor.copy(alpha = 0.8f))
            )
        }
    ) {
        // BackHandler INSIDE the sheet wins over sheet's dismiss when viewing inline note/task
        BackHandler(enabled = isSubView) {
            inlineNote = null
            inlineTask = null
        }

        AnimatedContent(
            targetState = when {
                currentInlineNote != null -> "note"
                currentInlineTask != null -> "task"
                else -> "detail"
            },
            transitionSpec = {
                val goingIn = targetState != "detail"
                if (goingIn) {
                    (slideInHorizontally { it } + fadeIn(tween(200)))
                        .togetherWith(slideOutHorizontally { -it / 3 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn(tween(200)))
                        .togetherWith(slideOutHorizontally { it } + fadeOut(tween(160)))
                }
            },
            label = "trayNavTransition",
            modifier = Modifier.fillMaxSize()
        ) { view ->
            when (view) {
                "note" -> {
                    if (currentInlineNote != null) {
                        InlineNoteView(
                            noteWithRelated = currentInlineNote,
                            projectName = project.name,
                            onBack = { inlineNote = null },
                            onEditFull = {
                                onOpenNote(currentInlineNote)
                            }
                        )
                    }
                }
                "task" -> {
                    if (currentInlineTask != null) {
                        val allProjects by (mainViewModel?.projects?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
                        TaskSheetContent(
                            taskToEdit = currentInlineTask,
                            onDismissRequest = { inlineTask = null },
                            onSave = { originalTask, name, description, startDate, endDate, projId, priority, subtasksJson, reminderTimeMillis, reminderMode, startTime, endTime, recurrenceRule ->
                                val finalProjectId = projId ?: project.id
                                if (originalTask == null) {
                                    mainViewModel?.createTask(
                                        name = name,
                                        description = description,
                                        startDate = startDate,
                                        endDate = endDate,
                                        projectId = finalProjectId,
                                        priority = priority,
                                        subtasksJson = subtasksJson,
                                        reminderTimeMillis = reminderTimeMillis,
                                        reminderMode = reminderMode,
                                        startTime = startTime,
                                        endTime = endTime,
                                        recurrenceRule = recurrenceRule
                                    )
                                } else {
                                    mainViewModel?.updateTask(
                                        taskToUpdate = originalTask,
                                        newName = name,
                                        newDescription = description,
                                        newStartDate = startDate,
                                        newEndDate = endDate,
                                        newProjectId = finalProjectId,
                                        newPriority = priority,
                                        newSubtasksJson = subtasksJson,
                                        reminderTimeMillis = reminderTimeMillis,
                                        reminderMode = reminderMode,
                                        startTime = startTime,
                                        endTime = endTime,
                                        newRecurrenceRule = recurrenceRule
                                    )
                                }
                                inlineTask = null
                            },
                            onDelete = { taskId ->
                                mainViewModel?.deleteTask(taskId)
                                inlineTask = null
                            },
                            projects = allProjects,
                            presetProjectId = project.id
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(top = 10.dp, bottom = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header Row: Prominent Theme icon + Name + Projects Tab Shortcut
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = colors.cardSurfaceSubtle,
                                    border = colors.cardBorder,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = ProjectIcons.getIcon(project.iconName, project.name, project.description),
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp,
                                            letterSpacing = (-0.3).sp
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (!project.description.isNullOrBlank()) {
                                        Text(
                                            text = project.description,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            ),
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // "Projects Tab" shortcut pill (only shown when invoked outside Projects tab)
                            if (onViewInProjectsTab != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.cardSurfaceSubtle,
                                    border = BorderStroke(1.dp, colors.dividerColor),
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onDismiss()
                                            onViewInProjectsTab()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Projects Tab",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Badges Row: Project Status + Health Status + Priority + Schedule
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Project Status Badge (Not Started / In Progress / On Hold / Done)
                            val (statusLabel, statusColor) = when (project.status.uppercase()) {
                                "NOT_STARTED" -> "Not Started" to Color(0xFF94A3B8)
                                "ON_HOLD" -> "On Hold" to Color(0xFFF59E0B)
                                "DONE" -> "Done" to Color(0xFF10B981)
                                else -> "In Progress" to Color(0xFF3B82F6)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(shape = CircleShape, color = statusColor, modifier = Modifier.size(5.dp)) {}
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                                        color = statusColor
                                    )
                                }
                            }

                            // Health badge: On Track is Blue, Done is Green, At Risk is Red
                            when (health) {
                                ProjectHealth.BEHIND, ProjectHealth.AT_RISK -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFEF4444).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(shape = CircleShape, color = Color(0xFFEF4444), modifier = Modifier.size(5.dp)) {}
                                            Text("At Risk", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp), color = Color(0xFFEF4444))
                                        }
                                    }
                                }
                                ProjectHealth.COMPLETED -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.30f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(ModernIcons.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(10.dp))
                                            Text("Completed", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp), color = Color(0xFF10B981))
                                        }
                                    }
                                }
                                ProjectHealth.ON_TRACK -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF3B82F6).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.28f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(shape = CircleShape, color = Color(0xFF3B82F6), modifier = Modifier.size(5.dp)) {}
                                            Text("On Track", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp), color = Color(0xFF3B82F6))
                                        }
                                    }
                                }
                                ProjectHealth.PAUSED -> Unit
                            }

                            // Priority chip
                            val (prioBg, prioColor) = when (priority) {
                                UiConstants.Priority.HIGH -> Color(0xFFEF4444).copy(alpha = 0.12f) to Color(0xFFEF4444)
                                UiConstants.Priority.MEDIUM -> Color(0xFFF59E0B).copy(alpha = 0.12f) to Color(0xFFF59E0B)
                                else -> Color(0xFF3B82F6).copy(alpha = 0.12f) to Color(0xFF3B82F6)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = prioBg,
                                border = BorderStroke(1.dp, prioColor.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = priority,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = prioColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            // Schedule if present
                            val scheduleStr = project.formatSchedule()
                            if (scheduleStr != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.cardSurfaceSubtle,
                                    border = colors.cardBorder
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
                                                fontSize = 10.5.sp
                                            ),
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Stats row (Completed | Remaining | Overdue? | Notes)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardSurfaceSubtle
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "Completed",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        "$completedTasksCount",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF10B981)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardSurfaceSubtle
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "Remaining",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        "$pendingTasksCount",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                            if (overdueTasksCount > 0) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFFEF4444).copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.30f))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            "Overdue",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = Color(0xFFEF4444)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            "$overdueTasksCount",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFEF4444)
                                        )
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardSurfaceSubtle
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "Notes",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        "${projectNotes.size}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        // Progress row with Circular Indicator
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardSurfaceSubtle,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp)) {
                                    CircularProgressIndicator(
                                        progress = { animProgress },
                                        strokeWidth = 4.dp,
                                        color = when (health) {
                                            ProjectHealth.AT_RISK -> Color(0xFFEF4444)
                                            ProjectHealth.COMPLETED -> Color(0xFF10B981)
                                            else -> colors.actionPillBackground
                                        },
                                        trackColor = colors.cardBackground,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Text(
                                        text = "${(animProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                        color = colors.textPrimary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Overall Progress",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "$completedTasksCount of $totalTasksCount done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { animProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = when (health) {
                                            ProjectHealth.AT_RISK -> Color(0xFFEF4444)
                                            ProjectHealth.COMPLETED -> Color(0xFF10B981)
                                            else -> colors.actionPillBackground
                                        },
                                        trackColor = colors.cardBackground,
                                        drawStopIndicator = {}
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.dividerColor, thickness = 1.dp)

                        // Tasks Section
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TASKS ($totalTasksCount)",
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
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            ModernIcons.Sparkle,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            "Add Task",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }

                            if (projectTasks.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.cardSurfaceSubtle
                                ) {
                                    Text(
                                        text = "No tasks in this project yet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                projectTasks.forEach { taskWithProject ->
                                    val task = taskWithProject.task
                                    val isTaskOverdue = task.status != UiConstants.TaskStatus.DONE &&
                                            !task.dueStartDate.isNullOrBlank() &&
                                            task.dueStartDate < todayDateStr

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (isTaskOverdue) {
                                            // Overdue Banner styled cleanly like Home Screen Overdue Banner
                                            val overdueBg = if (colors.isDark) Color(0xFF2C1E20) else Color(0xFFFEF2F2)
                                            val overdueBorderColor = if (colors.isDark) Color(0xFFEF4444).copy(alpha = 0.35f) else Color(0xFFFCA5A5).copy(alpha = 0.65f)
                                            val overdueTextColor = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = overdueBg,
                                                border = BorderStroke(1.dp, overdueBorderColor),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xFFEF4444).copy(alpha = 0.16f),
                                                        modifier = Modifier.size(18.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = ModernIcons.Zap,
                                                                contentDescription = null,
                                                                tint = Color(0xFFEF4444),
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "Task Overdue • Due ${task.dueStartDate ?: "past"}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp
                                                        ),
                                                        color = overdueTextColor
                                                    )
                                                }
                                            }
                                        }

                                        TaskCardItem(
                                            taskWithProject = taskWithProject,
                                            onStatusToggle = onTaskStatusChange,
                                            onClick = { inlineTask = taskWithProject },
                                            onStartFocus = onStartFocus,
                                            onToggleSubtask = onToggleSubtask
                                        )
                                    }
                                }
                            }
                        }

                        // Notes Section
                        HorizontalDivider(color = colors.dividerColor, thickness = 1.dp)

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "NOTES (${projectNotes.size})",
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
                                        .clickable {
                                            if (onAddNote != null) {
                                                onAddNote()
                                            } else {
                                                mainViewModel?.createNote("New Note", "", projectId = project.id)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            ModernIcons.Sparkle,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            "Add Note",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }

                            if (projectNotes.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.cardSurfaceSubtle
                                ) {
                                    Text(
                                        text = "No notes linked to this project yet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                projectNotes.forEach { noteWithRelated ->
                                    NoteCardItem(
                                        noteWithRelated = noteWithRelated,
                                        onTogglePin = { _, _ -> },
                                        onClick = { inlineNote = noteWithRelated }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// INLINE NOTE VIEW (within Project Tray)
// -----------------------------------------------------------------------------
@Composable
private fun InlineNoteView(
    noteWithRelated: NoteWithRelatedNames,
    projectName: String,
    onBack: () -> Unit,
    onEditFull: () -> Unit
) {
    val colors = AppTheme.colors
    val note = noteWithRelated.note

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row: Back pill + Edit button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardSurfaceSubtle,
                border = BorderStroke(1.dp, colors.dividerColor),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onBack() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.ArrowLeft,
                        contentDescription = "Back to $projectName",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = projectName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onEditFull() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.PenNib,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Edit Note",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Note Title
        Text(
            text = if (note.title.isNotBlank()) note.title else "Untitled Note",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = (-0.4).sp
            ),
            color = colors.textPrimary
        )

        // Note Metadata Chips (Date, Pinned badge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (note.isPinned) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.actionPillBackground.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, colors.actionPillBackground.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Pin,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Pinned",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = colors.textPrimary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.cardSurfaceSubtle,
                border = BorderStroke(1.dp, colors.dividerColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                        text = "Updated ${java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a"))}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        color = colors.textSecondary
                    )
                }
            }
        }

        HorizontalDivider(color = colors.dividerColor, thickness = 1.dp)

        // Note Content Body
        if (note.content.isNotBlank()) {
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = colors.textPrimary
            )
        } else {
            Text(
                text = "Empty note",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                color = colors.textMuted
            )
        }
    }
}
