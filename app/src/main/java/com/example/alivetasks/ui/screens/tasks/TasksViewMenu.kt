package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

@Composable
fun TasksViewMenu(
    currentMode: TasksLayoutMode,
    onSelectMode: (TasksLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = colors.secondaryPillBackground,
            border = colors.secondaryPillBorder,
            modifier = Modifier
                .clip(CircleShape)
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = when (currentMode) {
                        TasksLayoutMode.LIST -> ModernIcons.RoundedTasks
                        TasksLayoutMode.EISENHOWER -> ModernIcons.Asterisk
                        TasksLayoutMode.KANBAN -> ModernIcons.RoundedFolder
                        TasksLayoutMode.CALENDAR -> ModernIcons.RoundedCalendar
                    },
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when (currentMode) {
                        TasksLayoutMode.LIST -> "List"
                        TasksLayoutMode.EISENHOWER -> "Matrix"
                        TasksLayoutMode.KANBAN -> "Kanban"
                        TasksLayoutMode.CALENDAR -> "Calendar"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Switch Layout",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("List View") },
                leadingIcon = {
                    Icon(
                        ModernIcons.RoundedTasks,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.LIST) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.LIST) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.LIST)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Eisenhower Matrix") },
                leadingIcon = {
                    Icon(
                        ModernIcons.Asterisk,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.EISENHOWER) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.EISENHOWER) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.EISENHOWER)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Kanban Board") },
                leadingIcon = {
                    Icon(
                        ModernIcons.RoundedFolder,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.KANBAN) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.KANBAN) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.KANBAN)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Calendar View") },
                leadingIcon = {
                    Icon(
                        ModernIcons.RoundedCalendar,
                        contentDescription = null,
                        tint = if (currentMode == TasksLayoutMode.CALENDAR) colors.textPrimary else colors.textMuted
                    )
                },
                trailingIcon = if (currentMode == TasksLayoutMode.CALENDAR) {
                    { Icon(ModernIcons.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(TasksLayoutMode.CALENDAR)
                    expanded = false
                }
            )
        }
    }
}
