package com.example.alivetasks.ui.screens.projects

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.util.DateUtils
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDialog(
    projectToEdit: Project?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?, colorHex: String?, iconName: String?, startDate: String?, endDate: String?, startTime: String?, endTime: String?, priority: String?, status: String) -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var name by remember { mutableStateOf(projectToEdit?.name ?: "") }
    var description by remember { mutableStateOf(projectToEdit?.description ?: "") }
    var selectedIconId by remember {
        mutableStateOf(projectToEdit?.iconName ?: ProjectIcons.ALL[0].id)
    }
    var priority by remember {
        mutableStateOf(projectToEdit?.priority ?: UiConstants.Priority.MEDIUM)
    }
    var status by remember {
        mutableStateOf(projectToEdit?.status ?: "IN_PROGRESS")
    }
    var startDate by remember { mutableStateOf(projectToEdit?.startDate) }
    var endDate by remember { mutableStateOf(projectToEdit?.endDate) }
    var startTime by remember { mutableStateOf(projectToEdit?.startTime) }
    var endTime by remember { mutableStateOf(projectToEdit?.endTime) }

    var showDateRangePicker by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (projectToEdit == null) "New Project" else "Edit Project",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = null
                    },
                    label = { Text("Project Name *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.actionPillBackground,
                        unfocusedBorderColor = colors.cardBorder.brush.let { colors.textMuted.copy(alpha = 0.3f) },
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.actionPillBackground,
                        unfocusedBorderColor = colors.cardBorder.brush.let { colors.textMuted.copy(alpha = 0.3f) },
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Project Status Selection
                Text(
                    text = "Project Status",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("NOT_STARTED", "Not Started", Color(0xFF94A3B8)),
                        Triple("IN_PROGRESS", "In Progress", Color(0xFF3B82F6)),
                        Triple("ON_HOLD", "On Hold", Color(0xFFF59E0B)),
                        Triple("DONE", "Done", Color(0xFF10B981))
                    ).forEach { (statusVal, statusLabel, statusColor) ->
                        val isSelected = status.equals(statusVal, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) statusColor.copy(alpha = 0.16f) else colors.cardSurfaceSubtle,
                            border = BorderStroke(1.dp, if (isSelected) statusColor else colors.dividerColor.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { status = statusVal }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (isSelected) statusColor else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Priority Selection
                Text(
                    text = "Project Priority",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(UiConstants.Priority.HIGH, "High", Color(0xFFEF4444)),
                        Triple(UiConstants.Priority.MEDIUM, "Medium", Color(0xFFF59E0B)),
                        Triple(UiConstants.Priority.LOW, "Low", Color(0xFF3B82F6))
                    ).forEach { (prioVal, prioLabel, prioColor) ->
                        val isSelected = priority.equals(prioVal, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) prioColor.copy(alpha = 0.16f) else colors.cardSurfaceSubtle,
                            border = BorderStroke(1.dp, if (isSelected) prioColor else colors.dividerColor.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { priority = prioVal }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) prioColor else colors.textMuted,
                                    modifier = Modifier.size(6.dp)
                                ) {}
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = prioLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = if (isSelected) prioColor else colors.textSecondary
                                )
                            }
                        }
                    }
                }

                // Project Icon
                Text(
                    text = "Project Icon",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ProjectIcons.ALL) { opt ->
                        val isSelected = opt.id.equals(selectedIconId, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.actionPillBackground else colors.cardSurfaceSubtle,
                            border = if (isSelected) null else colors.cardBorder,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIconId = opt.id }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = opt.icon,
                                    contentDescription = opt.label,
                                    tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Unified Single Input Box for Date Range & Time Picker
                Text(
                    text = "Project Timeline & Hours",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDateRangePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.cardBackground,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = ModernIcons.Calendar,
                                        contentDescription = null,
                                        tint = if (startDate != null) colors.actionPillBackground else colors.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Column {
                                val hasDates = startDate != null || endDate != null
                                val summary = when {
                                    startDate != null && endDate != null && startDate == endDate -> {
                                        val timeStr = if (startTime != null && endTime != null) " • $startTime – $endTime" else ""
                                        "$startDate$timeStr"
                                    }
                                    startDate != null && endDate != null -> {
                                        val timeStr = if (startTime != null && endTime != null) " ($startTime – $endTime)" else ""
                                        "$startDate – $endDate$timeStr"
                                    }
                                    startDate != null -> "From $startDate"
                                    endDate != null -> "Until $endDate"
                                    else -> "Tap to set date range & hours"
                                }
                                Text(
                                    text = if (hasDates) "Timeline" else "Date Range & Time",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = colors.textMuted
                                )
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (hasDates) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (hasDates) colors.textPrimary else colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (startDate != null || endDate != null || startTime != null || endTime != null) {
                            IconButton(
                                onClick = {
                                    startDate = null
                                    endDate = null
                                    startTime = null
                                    endTime = null
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.actionPillBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (name.isBlank()) {
                            nameError = "Project name cannot be empty"
                            return@clickable
                        }
                        onSave(name.trim(), description.ifBlank { null }, null, selectedIconId, startDate, endDate, startTime, endTime, priority, status)
                    }
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold,
                    color = colors.actionPillContent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp)
    )

    // Unified Date Range & Time Dialog
    if (showDateRangePicker) {
        val dateRangePickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = startDate?.let { DateUtils.parseUTCStringToMillis(it) } ?: System.currentTimeMillis(),
            initialSelectedEndDateMillis = endDate?.let { DateUtils.parseUTCStringToMillis(it) } ?: System.currentTimeMillis()
        )

        AlertDialog(
            onDismissRequest = { showDateRangePicker = false },
            title = {
                Text(
                    text = "Select Date Range & Time",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.height(300.dp)) {
                        DateRangePicker(
                            state = dateRangePickerState,
                            title = null,
                            headline = null,
                            showModeToggle = false
                        )
                    }

                    // Optional Time Row
                    HorizontalDivider(color = colors.dividerColor.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.cardSurfaceSubtle,
                            border = colors.cardBorder,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val cal = Calendar.getInstance()
                                    val defaultH = startTime?.split(":")?.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.HOUR_OF_DAY)
                                    val defaultM = startTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(context, { _, hourOfDay, minute ->
                                        startTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                    }, defaultH, defaultM, false).show()
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text("Start Time", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = colors.textMuted)
                                Text(
                                    startTime ?: "Set Time",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (startTime != null) colors.textPrimary else colors.textMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.cardSurfaceSubtle,
                            border = colors.cardBorder,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val cal = Calendar.getInstance()
                                    val defaultH = endTime?.split(":")?.getOrNull(0)?.toIntOrNull() ?: ((cal.get(Calendar.HOUR_OF_DAY) + 1) % 24)
                                    val defaultM = endTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(context, { _, hourOfDay, minute ->
                                        endTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                    }, defaultH, defaultM, false).show()
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text("End Time", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = colors.textMuted)
                                Text(
                                    endTime ?: "Set Time",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (endTime != null) colors.textPrimary else colors.textMuted
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    dateRangePickerState.selectedStartDateMillis?.let {
                        startDate = DateUtils.formatMillisToUTCString(it)
                    }
                    dateRangePickerState.selectedEndDateMillis?.let {
                        endDate = DateUtils.formatMillisToUTCString(it)
                    }
                    showDateRangePicker = false
                }) {
                    Text("Apply", color = colors.actionPillBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.cardBackground,
            shape = RoundedCornerShape(22.dp)
        )
    }
}
