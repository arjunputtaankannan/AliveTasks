package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

private val COLOR_PRIORITY_HIGH = Color(0xFFEF4444)
private val COLOR_PRIORITY_MEDIUM = Color(0xFFF59E0B)
private val COLOR_PRIORITY_LOW = Color(0xFF10B981)

@Composable
fun TaskSheetMetadataSection(
    projects: List<Project>,
    selectedProjectId: String?,
    onSelectProjectId: (String?) -> Unit,
    selectedPriority: String,
    onSelectPriority: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var isProjectDropdownExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Project Chip / Dropdown Selector
        val selectedProj = projects.find { it.id == selectedProjectId }
        Box(modifier = Modifier.weight(1f)) {
            Surface(
                onClick = { isProjectDropdownExpanded = true },
                shape = RoundedCornerShape(12.dp),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedFolder,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = selectedProj?.name ?: "Inbox",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = isProjectDropdownExpanded,
                onDismissRequest = { isProjectDropdownExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(ModernIcons.RoundedFolder, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Text("Inbox (No Project)")
                        }
                    },
                    onClick = {
                        onSelectProjectId(null)
                        isProjectDropdownExpanded = false
                    }
                )
                projects.forEach { proj ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(ModernIcons.RoundedFolder, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                Text(proj.name)
                            }
                        },
                        onClick = {
                            onSelectProjectId(proj.id)
                            isProjectDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // Priority Segmented Selector
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.secondaryPillBackground,
            border = colors.secondaryPillBorder,
            modifier = Modifier.weight(1.15f)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val priorities = listOf(
                    Pair("Low", COLOR_PRIORITY_LOW),
                    Pair("Medium", COLOR_PRIORITY_MEDIUM),
                    Pair("High", COLOR_PRIORITY_HIGH)
                )
                priorities.forEach { (prio, color) ->
                    val isSelected = selectedPriority.equals(prio, ignoreCase = true)
                    Surface(
                        onClick = { onSelectPriority(prio) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) color.copy(alpha = 0.18f) else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, color.copy(alpha = 0.6f)) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (prio == "Medium") "Med" else prio,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = if (isSelected) color else colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
