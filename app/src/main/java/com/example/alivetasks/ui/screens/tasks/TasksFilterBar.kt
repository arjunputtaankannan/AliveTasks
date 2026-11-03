package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

@Composable
fun TasksFilterBar(
    projects: List<Project>,
    selectedProjectIdFilter: String?,
    onSelectProjectFilter: (String?) -> Unit,
    quickFilter: TaskQuickFilter,
    onSelectQuickFilter: (TaskQuickFilter) -> Unit,
    activeTasksCount: Int,
    todayTasksCount: Int,
    upcomingTasksCount: Int,
    inboxTasksCount: Int,
    doneTasksCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Projects Dropdown Filter Pill
        item {
            var projectMenuExpanded by remember { mutableStateOf(false) }
            val selectedProject = projects.find { it.id == selectedProjectIdFilter }

            Box {
                Surface(
                    shape = CircleShape,
                    color = if (selectedProject != null) colors.actionPillBackground else colors.secondaryPillBackground,
                    border = if (selectedProject != null) null else colors.secondaryPillBorder,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { projectMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selectedProject != null) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(colors.actionPillContent.copy(alpha = 0.75f), CircleShape)
                            )
                            Text(
                                text = selectedProject.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.actionPillContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = ModernIcons.Close,
                                contentDescription = "Clear Project Filter",
                                tint = colors.actionPillContent,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onSelectProjectFilter(null) }
                            )
                        } else {
                            Icon(
                                imageVector = ModernIcons.RoundedFolder,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "All Projects",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = projectMenuExpanded,
                    onDismissRequest = { projectMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Projects", fontWeight = if (selectedProjectIdFilter == null) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = { Icon(ModernIcons.RoundedFolder, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = if (selectedProjectIdFilter == null) {
                            { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                        } else null,
                        onClick = {
                            onSelectProjectFilter(null)
                            projectMenuExpanded = false
                        }
                    )

                    if (projects.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        projects.forEach { proj ->
                            DropdownMenuItem(
                                text = { Text(proj.name, fontWeight = if (selectedProjectIdFilter == proj.id) FontWeight.Bold else FontWeight.Normal) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(colors.textSecondary, CircleShape)
                                    )
                                },
                                trailingIcon = if (selectedProjectIdFilter == proj.id) {
                                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                                } else null,
                                onClick = {
                                    onSelectProjectFilter(proj.id)
                                    projectMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Subtle Divider
        item {
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .width(1.dp)
                    .background(colors.dividerColor)
            )
        }

        // 3. Status Filters: Active, Today, Upcoming, Inbox, Done
        val filterPills = listOf(
            Triple(TaskQuickFilter.ALL, "Active", activeTasksCount),
            Triple(TaskQuickFilter.TODAY, "Today", todayTasksCount),
            Triple(TaskQuickFilter.UPCOMING, "Upcoming", upcomingTasksCount),
            Triple(TaskQuickFilter.NO_DATE, "Inbox", inboxTasksCount),
            Triple(TaskQuickFilter.COMPLETED, "Done", doneTasksCount)
        )

        items(filterPills) { (filterType, label, count) ->
            val isSelected = quickFilter == filterType
            Surface(
                shape = CircleShape,
                color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                border = if (isSelected) null else colors.secondaryPillBorder,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelectQuickFilter(filterType) }
            ) {
                Text(
                    text = "$label ($count)",
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.actionPillContent else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}
