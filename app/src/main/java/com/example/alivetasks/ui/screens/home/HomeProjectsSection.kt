package com.example.alivetasks.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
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
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((String, String) -> Unit)? = null,
    onViewInProjectsTab: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    val project = projectWithStats.project

    val projectTasks = remember(allTasks, project.id) {
        allTasks.filter { it.task.projectId == project.id }
    }
    val projectNotes = remember(allNotes, project.id) {
        allNotes.filter { it.note.projectId == project.id }
    }

    val completedTasksCount = projectTasks.count { it.task.status == UiConstants.TaskStatus.DONE }
    val totalTasksCount = projectTasks.size
    val pendingTasksCount = totalTasksCount - completedTasksCount
    val progress = if (totalTasksCount > 0) completedTasksCount.toFloat() / totalTasksCount else 0f
    val animProgress by animateFloatAsState(progress, tween(600), label = "sheetProjProg")

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.dividerColor)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row: Theme icon + Name + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Project Theme Icon (Replaces the raw dot!)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.cardBorder,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ProjectIcons.getIcon(project.iconName, project.name, project.description),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = (-0.3).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!project.description.isNullOrBlank()) {
                            Text(
                                text = project.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val scheduleStr = project.formatSchedule()
                        if (scheduleStr != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.cardSurfaceSubtle,
                                border = colors.cardBorder,
                                modifier = Modifier.padding(top = 4.dp)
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
                    }
                }

                // "Projects Tab" shortcut pill (only shown when invoked outside Projects tab)
                if (onViewInProjectsTab != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardSurfaceSubtle,
                        border = BorderStroke(1.dp, colors.dividerColor),
                        modifier = Modifier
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
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = colors.textSecondary
                            )
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            // Stats row (3 metric cards: Completed | Remaining | Notes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Completed",
                            style = MaterialTheme.typography.labelSmall,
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
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Remaining",
                            style = MaterialTheme.typography.labelSmall,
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
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Notes",
                            style = MaterialTheme.typography.labelSmall,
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

            // Progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    Text(
                        text = "${(animProgress * 100).toInt()}% done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { animProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = colors.actionPillBackground,
                    trackColor = colors.cardSurfaceSubtle,
                    drawStopIndicator = {}
                )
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
                        TaskCardItem(
                            taskWithProject = taskWithProject,
                            onStatusToggle = onTaskStatusChange,
                            onClick = { onEditTask(taskWithProject) },
                            onStartFocus = onStartFocus,
                            onToggleSubtask = onToggleSubtask
                        )
                    }
                }
            }

            // Notes Section
            if (projectNotes.isNotEmpty()) {
                HorizontalDivider(color = colors.dividerColor, thickness = 1.dp)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "NOTES (${projectNotes.size})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = colors.textPrimary
                    )

                    projectNotes.forEach { noteWithRelated ->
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
