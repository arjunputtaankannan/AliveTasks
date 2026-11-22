package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.draw.clip
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens

private val COLOR_PRIORITY_HIGH = NotesTokens.PriorityHigh
private val COLOR_PRIORITY_MEDIUM = NotesTokens.PriorityMedium
private val COLOR_PRIORITY_LOW = NotesTokens.PriorityLow

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TaskSheetMetadataSection(
    projects: List<Project>,
    selectedProjectId: String?,
    onSelectProjectId: (String?) -> Unit,
    selectedPriority: String,
    onSelectPriority: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TaskUiPalette.colors
    var showProjectPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Project Chip / Dropdown Selector
        val selectedProj = projects.find { it.id == selectedProjectId }
        Box(modifier = Modifier.weight(1f)) {
            Surface(
                onClick = { showProjectPicker = true },
                shape = RoundedCornerShape(NotesTokens.CardRadius),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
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
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose project", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Priority Segmented Selector
        Surface(
            shape = RoundedCornerShape(NotesTokens.CardRadius),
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
                        shape = RoundedCornerShape(NotesTokens.Space9),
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

    if (showProjectPicker) {
        ModalBottomSheet(
            onDismissRequest = { showProjectPicker = false },
            containerColor = NotesTokens.Surface,
            contentColor = NotesTokens.TextPrimary,
            scrimColor = NotesTokens.Scrim,
            shape = RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius),
            dragHandle = {
                Box(
                    Modifier.padding(top = NotesTokens.Space8, bottom = NotesTokens.Space8)
                        .size(width = NotesTokens.Space36, height = NotesTokens.Space4)
                        .clip(RoundedCornerShape(NotesTokens.Space4))
                        .background(NotesTokens.TextFaint)
                )
            }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NotesTokens.SheetHorizontal)
                    .padding(bottom = NotesTokens.Space20),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
            ) {
                Text("Choose project", color = NotesTokens.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Place this task in a project or keep it in your inbox", color = NotesTokens.TextTertiary, fontSize = 13.sp)

                val options: List<Pair<String?, String>> = buildList {
                    add(null to "Inbox")
                    projects.forEach { add(it.id to it.name) }
                }
                options.forEach { (projectId, name) ->
                    val selected = projectId == selectedProjectId
                    Surface(
                        onClick = {
                            onSelectProjectId(projectId)
                            showProjectPicker = false
                        },
                        shape = RoundedCornerShape(NotesTokens.CardRadius),
                        color = if (selected) NotesTokens.SurfaceRaised else NotesTokens.Surface,
                        border = if (selected) BorderStroke(1.dp, NotesTokens.AccentBlue.copy(alpha = .45f)) else BorderStroke(1.dp, NotesTokens.Hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = NotesTokens.Space14, vertical = NotesTokens.Space12),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
                        ) {
                            Icon(ModernIcons.RoundedFolder, contentDescription = null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space18))
                            Text(name, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type14, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space18))
                        }
                    }
                }
            }
        }
    }
}
