package com.example.alivetasks.ui.screens.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.example.alivetasks.data.model.formatSchedule
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.LongPressActionMenu
import com.example.alivetasks.ui.LongPressMenuAction
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectGridCard(
    projectWithStats: ProjectWithStats,
    onClickProject: () -> Unit,
    allTasks: List<TaskWithRelatedNames> = emptyList(),
    todayDateStr: String = LocalDate.now().toString(),
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    var showContextMenu by remember { mutableStateOf(false) }
    val project = projectWithStats.project

    val parsedColor = remember(project.colorHex) {
        if (!project.colorHex.isNullOrBlank()) {
            try {
                Color(android.graphics.Color.parseColor(project.colorHex))
            } catch (_: Exception) {
                null
            }
        } else null
    }

    val progress = remember(projectWithStats.totalTasks, projectWithStats.completedTasks) {
        if (projectWithStats.totalTasks > 0) {
            projectWithStats.completedTasks.toFloat() / projectWithStats.totalTasks
        } else 0f
    }

    val today = remember(todayDateStr) {
        try { LocalDate.parse(todayDateStr) } catch (_: Exception) { LocalDate.now() }
    }

    val projectTasks = remember(allTasks, project.id) {
        allTasks.filter { it.task.projectId == project.id }
    }

    val health = remember(projectWithStats, projectTasks, todayDateStr) {
        ProjectProductivityHelper.computeHealth(projectWithStats, projectTasks, todayDateStr)
    }

    val relativeTargetStr = remember(project.endDate, today) {
        ProjectProductivityHelper.formatRelativeTargetDate(project.endDate, today)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClickProject, onLongClick = { showContextMenu = true }),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row: Icon container + Health indicator / target
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.secondaryPillBorder,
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

                // Health Badge or Target pill
                when {
                    health == ProjectHealth.AT_RISK -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Surface(shape = CircleShape, color = Color(0xFFEF4444), modifier = Modifier.size(5.dp)) {}
                                Text(
                                    text = "At Risk",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                    relativeTargetStr != null -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.cardSurfaceSubtle
                        ) {
                            Text(
                                text = relativeTargetStr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    parsedColor != null -> {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(parsedColor, CircleShape)
                        )
                    }
                }
            }

            // Project Title & Description
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!project.description.isNullOrBlank()) {
                    Text(
                        text = project.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        ),
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Progress Section
            if (projectWithStats.totalTasks > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = parsedColor ?: MaterialTheme.colorScheme.primary,
                        trackColor = colors.cardSurfaceSubtle
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${projectWithStats.completedTasks}/${projectWithStats.totalTasks} done",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = colors.textMuted
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary
                        )
                    }
                }
            }

            // Stats Badges Row: Tasks & Notes count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.secondaryPillBorder
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedTasks,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${projectWithStats.totalTasks}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textSecondary
                        )
                    }
                }

                if (projectWithStats.totalNotes > 0) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedChat,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${projectWithStats.totalNotes}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
    LongPressActionMenu(
        expanded = showContextMenu,
        onDismiss = { showContextMenu = false },
        actions = buildList {
            if (onEdit != null) add(LongPressMenuAction("Edit") { showContextMenu = false; onEdit() })
            if (onDelete != null) add(LongPressMenuAction("Delete", destructive = true) { showContextMenu = false; onDelete() })
        }
    )
}
