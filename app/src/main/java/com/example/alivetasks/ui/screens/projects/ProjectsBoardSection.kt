package com.example.alivetasks.ui.screens.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

@Composable
fun ProjectsBoardSection(
    projectsWithStats: List<ProjectWithStats>,
    allTasks: List<TaskWithRelatedNames>,
    todayDateStr: String,
    onClickProject: (ProjectWithStats) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    val stages = remember { ProjectBoardStage.values().toList() }

    val projectsByStage = remember(projectsWithStats, allTasks, todayDateStr) {
        val map = mutableMapOf<ProjectBoardStage, MutableList<Pair<ProjectWithStats, ProjectHealth>>>()
        stages.forEach { map[it] = mutableListOf() }

        projectsWithStats.forEach { item ->
            val pTasks = allTasks.filter { it.task.projectId == item.project.id }
            val health = ProjectProductivityHelper.computeHealth(item, pTasks, todayDateStr)
            val stage = ProjectProductivityHelper.computeBoardStage(item, health)
            map[stage]?.add(item to health)
        }
        map
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        stages.forEach { stage ->
            val itemsInStage = projectsByStage[stage] ?: emptyList()

            // Column container
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.cardSurfaceSubtle,
                border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.6f)),
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Column Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(stage.colorLong),
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Text(
                                text = stage.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                ),
                                color = colors.textPrimary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.dividerColor)
                        ) {
                            Text(
                                text = "${itemsInStage.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = colors.dividerColor.copy(alpha = 0.5f), thickness = 1.dp)

                    // Cards Column List
                    if (itemsInStage.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No goals in this stage",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(itemsInStage, key = { it.first.project.id }) { (item, health) ->
                                BoardProjectCard(
                                    projectWithStats = item,
                                    health = health,
                                    allTasks = allTasks,
                                    onClick = { onClickProject(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardProjectCard(
    projectWithStats: ProjectWithStats,
    health: ProjectHealth,
    allTasks: List<TaskWithRelatedNames>,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val project = projectWithStats.project

    val projectTasks = remember(allTasks, project.id) {
        allTasks.filter { it.task.projectId == project.id }
    }
    val priority = remember(projectTasks) {
        ProjectProductivityHelper.computeEffectivePriority(projectTasks)
    }

    val progress = remember(projectWithStats.totalTasks, projectWithStats.completedTasks) {
        if (projectWithStats.totalTasks > 0) {
            projectWithStats.completedTasks.toFloat() / projectWithStats.totalTasks
        } else 0f
    }
    val progressPercent = (progress * 100).toInt()

    val parsedColor = remember(project.colorHex) {
        if (!project.colorHex.isNullOrBlank()) {
            try {
                Color(android.graphics.Color.parseColor(project.colorHex))
            } catch (_: Exception) {
                null
            }
        } else null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Theme icon + Title + Priority
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.cardSurfaceSubtle,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ProjectIcons.getIcon(project.iconName, project.name, project.description),
                            contentDescription = null,
                            tint = parsedColor ?: colors.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Priority Badge
                val (prioBg, prioText) = when (priority) {
                    UiConstants.Priority.HIGH -> Color(0xFFEF4444).copy(alpha = 0.15f) to Color(0xFFEF4444)
                    UiConstants.Priority.MEDIUM -> Color(0xFFF59E0B).copy(alpha = 0.15f) to Color(0xFFF59E0B)
                    else -> colors.cardSurfaceSubtle to colors.textSecondary
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = prioBg
                ) {
                    Text(
                        text = priority.take(3).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        color = prioText,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            if (!project.description.isNullOrBlank()) {
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Health badge if At Risk
            if (health == ProjectHealth.AT_RISK) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.size(5.dp)
                        ) {}
                        Text(
                            text = "At Risk / Overdue",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFFEF4444)
                        )
                    }
                }
            }

            // Progress Bar & Counts
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${projectWithStats.completedTasks}/${projectWithStats.totalTasks} tasks",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = colors.textSecondary
                    )
                    Text(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = colors.textPrimary
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = parsedColor ?: colors.actionPillBackground,
                    trackColor = colors.cardSurfaceSubtle,
                    drawStopIndicator = {}
                )
            }
        }
    }
}
