package com.example.alivetasks.ui.screens.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

@Composable
fun ProjectsControlsBar(
    viewMode: ProjectViewMode,
    onViewModeChange: (ProjectViewMode) -> Unit,
    groupBy: ProjectGroupOption,
    onGroupByChange: (ProjectGroupOption) -> Unit,
    sortBy: ProjectSortOption,
    onSortByChange: (ProjectSortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    var groupMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: View Mode Segmented Switcher (List | Grid | Board)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.secondaryPillBackground,
            border = colors.secondaryPillBorder,
            modifier = Modifier.height(34.dp)
        ) {
            Row(
                modifier = Modifier.padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // List
                val isList = viewMode == ProjectViewMode.LIST
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isList) colors.actionPillBackground else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onViewModeChange(ProjectViewMode.LIST) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = "List View",
                            tint = if (isList) colors.actionPillContent else colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "List",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isList) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isList) colors.actionPillContent else colors.textSecondary
                        )
                    }
                }

                // Grid
                val isGrid = viewMode == ProjectViewMode.GRID
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isGrid) colors.actionPillBackground else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onViewModeChange(ProjectViewMode.GRID) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = "Grid View",
                            tint = if (isGrid) colors.actionPillContent else colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Grid",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isGrid) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isGrid) colors.actionPillContent else colors.textSecondary
                        )
                    }
                }

                // Board (Kanban)
                val isBoard = viewMode == ProjectViewMode.BOARD
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isBoard) colors.actionPillBackground else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onViewModeChange(ProjectViewMode.BOARD) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Sparkle,
                            contentDescription = "Board View",
                            tint = if (isBoard) colors.actionPillContent else colors.textSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Board",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isBoard) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isBoard) colors.actionPillContent else colors.textSecondary
                        )
                    }
                }
            }
        }

        // Right: Group By & Sort By Dropdown Menus (visible in List & Grid modes)
        if (viewMode != ProjectViewMode.BOARD) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Group By Menu
                Box {
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { groupMenuExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Group:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textMuted
                            )
                            Text(
                                text = when (groupBy) {
                                    ProjectGroupOption.TIMELINE -> "Timeline"
                                    ProjectGroupOption.HEALTH -> "Health"
                                    ProjectGroupOption.STATUS -> "Status"
                                    ProjectGroupOption.PRIORITY -> "Priority"
                                    ProjectGroupOption.NONE -> "None"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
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
                                onClick = {
                                    onGroupByChange(opt)
                                    groupMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Sort By Menu
                Box {
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { sortMenuExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Sort:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textMuted
                            )
                            Text(
                                text = when (sortBy) {
                                    ProjectSortOption.NEAREST_DEADLINE -> "Deadline"
                                    ProjectSortOption.HEALTH_AT_RISK_FIRST -> "At Risk"
                                    ProjectSortOption.PROGRESS_DESC -> "Progress ↓"
                                    ProjectSortOption.PROGRESS_ASC -> "Progress ↑"
                                    ProjectSortOption.NAME_AZ -> "A-Z"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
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
                                onClick = {
                                    onSortByChange(opt)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
