package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.DateUtils
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.Subtask
import com.example.alivetasks.data.model.SubtaskHelper
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.util.TaskNaturalLanguageParser
import java.time.LocalTime
import java.util.Calendar

private val COLOR_PRIORITY_HIGH = Color(0xFFEF4444)
private val COLOR_PRIORITY_MEDIUM = Color(0xFFF59E0B)
private val COLOR_PRIORITY_LOW = Color(0xFF10B981)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSheetContent(
    taskToEdit: TaskWithRelatedNames?,
    onDismissRequest: () -> Unit,
    onSave: (
        originalTask: Task?,
        name: String,
        description: String?,
        startDate: String?,
        endDate: String?,
        projectId: String?,
        priority: String?,
        subtasksJson: String?,
        reminderTimeMillis: Long?,
        reminderMode: String,
        startTime: String?,
        endTime: String?
    ) -> Unit,
    onDelete: (String) -> Unit,
    projects: List<Project>,
    isAddTaskFromWidget: Boolean = false,
    presetDateString: String? = null,
    presetProjectId: String? = null,
    presetStartTime: String? = null,
    presetEndTime: String? = null
) {
    val context = LocalContext.current

    val todayMillis = remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }
    val tomorrowMillis = remember(todayMillis) { todayMillis + 24 * 60 * 60 * 1000L }
    val nextWeekMillis = remember(todayMillis) { todayMillis + 7 * 24 * 60 * 60 * 1000L }

    var taskName by remember { mutableStateOf(taskToEdit?.task?.taskName ?: "") }
    var taskDescription by remember { mutableStateOf(taskToEdit?.task?.taskDescription ?: "") }
    var taskNameError by remember { mutableStateOf<String?>(null) }

    var startTime by remember {
        mutableStateOf(taskToEdit?.task?.startTime ?: presetStartTime)
    }
    var endTime by remember {
        mutableStateOf(taskToEdit?.task?.endTime ?: presetEndTime)
    }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var selectedStartDateMillis by remember {
        mutableStateOf(
            if (taskToEdit == null && presetDateString != null) {
                DateUtils.parseUTCStringToMillis(presetDateString)
            } else if (taskToEdit == null) {
                todayMillis
            } else {
                DateUtils.parseUTCStringToMillis(taskToEdit.task.dueStartDate)
            }
        )
    }
    var selectedEndDateMillis by remember {
        mutableStateOf(
            if (taskToEdit != null && !taskToEdit.task.dueEndDate.isNullOrBlank()) {
                DateUtils.parseUTCStringToMillis(taskToEdit.task.dueEndDate)
            } else {
                null
            }
        )
    }

    var reminderTimeMillis by remember { mutableStateOf(taskToEdit?.task?.reminderTimeMillis) }
    var reminderOffsetMinutes by remember { mutableStateOf<Int?>(null) }
    var selectedUntimedPreset by remember { mutableStateOf<String?>(null) }

    var reminderMode by remember {
        mutableStateOf(taskToEdit?.task?.reminderMode ?: ReminderManager.MODE_NOTIFICATION)
    }
    var selectedProjectId by remember { mutableStateOf(taskToEdit?.task?.projectId ?: presetProjectId) }
    var selectedPriority by remember { mutableStateOf(taskToEdit?.task?.priority ?: "Medium") }

    // Subtasks / Checklist state
    var subtasks by remember {
        mutableStateOf(taskToEdit?.task?.subtasks ?: emptyList())
    }
    var newSubtaskInput by remember { mutableStateOf("") }

    var isProjectDropdownExpanded by remember { mutableStateOf(false) }

    // Live NLP detection
    val nlpResult = remember(taskName, projects) {
        TaskNaturalLanguageParser.parse(taskName, projects)
    }

    // Initialize relative offset if task is already configured with reminder & startTime
    LaunchedEffect(Unit) {
        val existingReminder = taskToEdit?.task?.reminderTimeMillis
        val existingStart = taskToEdit?.task?.startTime
        if (existingReminder != null && existingStart != null) {
            val startMillis = computeRelativeReminderMillis(selectedStartDateMillis, existingStart, 0)
            if (startMillis != null) {
                val diffMins = ((startMillis - existingReminder) / 60_000L).toInt()
                if (diffMins in listOf(0, 15, 30, 60, 120, 1440)) {
                    reminderOffsetMinutes = diffMins
                }
            }
        }
    }

    // Dynamically recalculate reminder when date or startTime or reminderOffsetMinutes changes
    LaunchedEffect(selectedStartDateMillis, startTime, reminderOffsetMinutes) {
        if (reminderOffsetMinutes != null && startTime != null) {
            reminderTimeMillis = computeRelativeReminderMillis(selectedStartDateMillis ?: todayMillis, startTime, reminderOffsetMinutes!!)
        }
    }

    // Dynamically recalculate reminder if an untimed preset is active
    LaunchedEffect(selectedStartDateMillis, selectedUntimedPreset) {
        if (startTime == null && selectedUntimedPreset != null) {
            reminderTimeMillis = computeUntimedReminderMillis(selectedUntimedPreset!!)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // -------------------------------------------------------------
        // Top Action Header Bar
        // -------------------------------------------------------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (taskToEdit == null) "New Task" else "Edit Task",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                )
                Text(
                    text = if (taskToEdit == null) "Smart schedule & modern task details" else "Modify schedule, alerts & checklist",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (taskToEdit != null) {
                    IconButton(
                        onClick = { onDelete(taskToEdit.task.id) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Task",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // Modern Clean Hero Title & Description Input
        // -------------------------------------------------------------
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                TextField(
                    value = taskName,
                    onValueChange = {
                        taskName = it
                        if (it.isNotBlank()) taskNameError = null
                    },
                    placeholder = {
                        Text(
                            "What do you want to accomplish?",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            )
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (taskNameError != null) {
                    Text(
                        text = taskNameError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 16.dp, top = 2.dp)
                    )
                }

                // Natural Language Quick Parsed Badges
                if (taskToEdit == null && (nlpResult.dateBadge != null || nlpResult.priorityBadge != null || nlpResult.projectBadge != null || nlpResult.reminderBadge != null || nlpResult.timeBadge != null)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Sparkle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Smart:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        nlpResult.timeBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    startTime = nlpResult.startTime
                                    endTime = nlpResult.endTime
                                    taskName = nlpResult.cleanTitle
                                    if (reminderOffsetMinutes == null) reminderOffsetMinutes = 15
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = ModernIcons.Clock,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }

                        nlpResult.reminderBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    nlpResult.reminderTimeMillis?.let { reminderTimeMillis = it }
                                    taskName = nlpResult.cleanTitle
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = ModernIcons.Bell,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }

                        nlpResult.dateBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    nlpResult.dueDate?.let { d -> selectedStartDateMillis = DateUtils.parseUTCStringToMillis(d) }
                                    taskName = nlpResult.cleanTitle
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = ModernIcons.Calendar,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }

                        nlpResult.priorityBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    nlpResult.priority?.let { p -> selectedPriority = p }
                                    taskName = nlpResult.cleanTitle
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }

                        nlpResult.projectBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    nlpResult.projectId?.let { id -> selectedProjectId = id }
                                    taskName = nlpResult.cleanTitle
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = ModernIcons.RoundedFolder,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                TextField(
                    value = taskDescription,
                    onValueChange = { taskDescription = it },
                    placeholder = {
                        Text(
                            "Add notes, description or links...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        }

        // -------------------------------------------------------------
        // Modern Compact Metadata Bar: Project & Priority Row
        // -------------------------------------------------------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Project Chip / Dropdown Selector
            val selectedProj = projects.find { it.id == selectedProjectId }
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    onClick = { isProjectDropdownExpanded = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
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
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedProj?.name ?: "Inbox",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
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
                                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Inbox (No Project)")
                            }
                        },
                        onClick = {
                            selectedProjectId = null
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
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Text(proj.name)
                                }
                            },
                            onClick = {
                                selectedProjectId = proj.id
                                isProjectDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // Priority Segmented Selector
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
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
                            onClick = { selectedPriority = prio },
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
                                    color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // Modern Unified Schedule & Time Block Card (Multi-Day Support)
        // -------------------------------------------------------------
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "SCHEDULE & TIME BLOCK",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    if (selectedStartDateMillis != null || selectedEndDateMillis != null || startTime != null || endTime != null || reminderTimeMillis != null) {
                        TextButton(
                            onClick = {
                                selectedStartDateMillis = null
                                selectedEndDateMillis = null
                                startTime = null
                                endTime = null
                                reminderOffsetMinutes = null
                                selectedUntimedPreset = null
                                reminderTimeMillis = null
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("Clear All", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // Quick Date Chips (Set Start Date)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dateChips = listOf(
                        "Today" to todayMillis,
                        "Tomorrow" to tomorrowMillis,
                        "Next Week" to nextWeekMillis
                    )
                    dateChips.forEach { (label, targetMillis) ->
                        val isSelected = selectedStartDateMillis != null && isSameDay(selectedStartDateMillis!!, targetMillis) && selectedEndDateMillis == null
                        Surface(
                            onClick = {
                                selectedStartDateMillis = targetMillis
                                selectedEndDateMillis = null
                                if (reminderOffsetMinutes != null && startTime != null) {
                                    reminderTimeMillis = computeRelativeReminderMillis(targetMillis, startTime, reminderOffsetMinutes!!)
                                }
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // START SLOT: Start Date & Start Time Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Start Date Card
                    Surface(
                        onClick = { showStartDatePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedStartDateMillis != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (selectedStartDateMillis != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else Color.Transparent
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Start Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selectedStartDateMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedStartDateMillis != null) DateUtils.formatMillisToDisplayDate(selectedStartDateMillis) else "Set Date",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                    color = if (selectedStartDateMillis != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Start Time Card
                    Surface(
                        onClick = {
                            val defaultHour = startTime?.split(":")?.getOrNull(0)?.toIntOrNull() ?: 9
                            val defaultMin = startTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                            android.app.TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    val newStart = "%02d:%02d".format(hourOfDay, minute)
                                    startTime = newStart
                                    if (endTime == null) {
                                        endTime = addMinutesToTime(newStart, 60)
                                    }
                                    if (reminderOffsetMinutes == null) {
                                        reminderOffsetMinutes = 15
                                        selectedUntimedPreset = null
                                        reminderTimeMillis = computeRelativeReminderMillis(selectedStartDateMillis ?: todayMillis, newStart, 15)
                                    }
                                },
                                defaultHour,
                                defaultMin,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (startTime != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (startTime != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else Color.Transparent
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Start Time",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (startTime != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatDisplayTime(startTime) ?: "All Day",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                    color = if (startTime != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // END SLOT: End Date & End Time Cards (Multi-day Range)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // End Date Card
                    val hasMultiDayEnd = selectedEndDateMillis != null && (selectedStartDateMillis == null || !isSameDay(selectedStartDateMillis!!, selectedEndDateMillis!!))
                    Surface(
                        onClick = { showEndDatePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasMultiDayEnd) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (hasMultiDayEnd) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else Color.Transparent
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "End Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (hasMultiDayEnd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasMultiDayEnd) DateUtils.formatMillisToDisplayDate(selectedEndDateMillis) else "Same Day",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                    color = if (hasMultiDayEnd) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // End Time Card
                    Surface(
                        onClick = {
                            val defaultHour = endTime?.split(":")?.getOrNull(0)?.toIntOrNull()
                                ?: (startTime?.split(":")?.getOrNull(0)?.toIntOrNull()?.plus(1) ?: 10)
                            val defaultMin = endTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                            android.app.TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    endTime = "%02d:%02d".format(hourOfDay, minute)
                                },
                                defaultHour.coerceAtMost(23),
                                defaultMin,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (endTime != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (endTime != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else Color.Transparent
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "End Time",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (endTime != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatDisplayTime(endTime) ?: "Set End",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                    color = if (endTime != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Quick Duration & Multi-Day Shortcuts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    val timeShortcuts = listOf(
                        30 to "30m",
                        60 to "1h",
                        120 to "2h"
                    )
                    timeShortcuts.forEach { (mins, label) ->
                        Surface(
                            onClick = {
                                val nowHour = java.time.LocalTime.now().hour
                                val baseStart = startTime ?: "%02d:00".format(nowHour)
                                startTime = baseStart
                                endTime = addMinutesToTime(baseStart, mins)
                                if (reminderOffsetMinutes == null) {
                                    reminderOffsetMinutes = 15
                                    selectedUntimedPreset = null
                                    reminderTimeMillis = computeRelativeReminderMillis(selectedStartDateMillis ?: todayMillis, baseStart, 15)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Day shortcuts for multi-day
                    val dayShortcuts = listOf(
                        1 to "+1 Day",
                        2 to "+2 Days",
                        7 to "+1 Week"
                    )
                    dayShortcuts.forEach { (days, label) ->
                        val isDaySelected = selectedEndDateMillis != null && selectedStartDateMillis != null &&
                                ((selectedEndDateMillis!! - selectedStartDateMillis!!) / 86400000L).toInt() == days
                        Surface(
                            onClick = {
                                val baseStart = selectedStartDateMillis ?: todayMillis
                                if (selectedStartDateMillis == null) selectedStartDateMillis = baseStart
                                selectedEndDateMillis = baseStart + (days * 86400000L)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDaySelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (isDaySelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isDaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Modernized Reminders & Alerts Section
        // (Smart Relative Presets, No Debug Junk Buttons)
        // -------------------------------------------------------------
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val headerIcon = when (reminderMode) {
                            ReminderManager.MODE_ALARM -> ModernIcons.Clock
                            ReminderManager.MODE_CALL -> ModernIcons.Phone
                            else -> ModernIcons.Bell
                        }
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "REMINDERS & ALERTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    if (reminderTimeMillis != null || reminderOffsetMinutes != null || selectedUntimedPreset != null) {
                        TextButton(
                            onClick = {
                                reminderTimeMillis = null
                                reminderOffsetMinutes = null
                                selectedUntimedPreset = null
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // 1. Alert Type Segmented Selector: Notification, Alarm, Mock Call
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modes = listOf(
                            Triple(ReminderManager.MODE_NOTIFICATION, "Notification", ModernIcons.Bell),
                            Triple(ReminderManager.MODE_ALARM, "Alarm", ModernIcons.Clock),
                            Triple(ReminderManager.MODE_CALL, "Mock Call", ModernIcons.Phone)
                        )

                        modes.forEach { (mode, label, icon) ->
                            val isSelected = reminderMode == mode
                            Surface(
                                onClick = { reminderMode = mode },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }



                // 2. Smart Quick Presets (Relative to start time or Untimed)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (startTime != null) "Quick Options (relative to ${formatDisplayTime(startTime)}):" else "Quick Options:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (startTime != null) {
                            val relativeOptions = listOf(
                                0 to "At start",
                                15 to "15m before",
                                30 to "30m before",
                                60 to "1h before",
                                120 to "2h before"
                            )
                            relativeOptions.forEach { (offset, label) ->
                                val isSelected = reminderOffsetMinutes == offset && reminderTimeMillis != null
                                Surface(
                                    onClick = {
                                        if (isSelected) {
                                            reminderOffsetMinutes = null
                                            reminderTimeMillis = null
                                        } else {
                                            if (selectedStartDateMillis == null) selectedStartDateMillis = todayMillis
                                            reminderOffsetMinutes = offset
                                            selectedUntimedPreset = null
                                            reminderTimeMillis = computeRelativeReminderMillis(selectedStartDateMillis ?: todayMillis, startTime, offset)
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        } else {
                            val untimedOptions = listOf(
                                "15m" to "In 15m",
                                "30m" to "In 30m",
                                "1h" to "In 1h",
                                "2h" to "In 2h",
                                "tonight" to "Tonight",
                                "tomorrow" to "Tomorrow"
                            )
                            untimedOptions.forEach { (presetKey, label) ->
                                val isSelected = selectedUntimedPreset == presetKey && reminderTimeMillis != null
                                Surface(
                                    onClick = {
                                        if (isSelected) {
                                            selectedUntimedPreset = null
                                            reminderTimeMillis = null
                                        } else {
                                            selectedUntimedPreset = presetKey
                                            reminderOffsetMinutes = null
                                            reminderTimeMillis = computeUntimedReminderMillis(presetKey)
                                            if (presetKey == "tomorrow") {
                                                selectedStartDateMillis = tomorrowMillis
                                            } else if (selectedStartDateMillis == null) {
                                                selectedStartDateMillis = todayMillis
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Custom Time Picker Surface Card
                Surface(
                    onClick = {
                        val cal = Calendar.getInstance()
                        reminderTimeMillis?.let { cal.timeInMillis = it }
                        android.app.TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val c = Calendar.getInstance()
                                (selectedStartDateMillis ?: todayMillis).let { c.timeInMillis = it }
                                c.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                c.set(Calendar.MINUTE, minute)
                                c.set(Calendar.SECOND, 0)
                                c.set(Calendar.MILLISECOND, 0)
                                if (c.timeInMillis <= System.currentTimeMillis()) {
                                    c.add(Calendar.DAY_OF_YEAR, 1)
                                }
                                reminderOffsetMinutes = null
                                selectedUntimedPreset = null
                                reminderTimeMillis = c.timeInMillis
                                if (selectedStartDateMillis == null) {
                                    selectedStartDateMillis = c.timeInMillis
                                }
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            false
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else Color.Transparent
                    )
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (reminderMode) {
                                    ReminderManager.MODE_ALARM -> Icons.Default.Alarm
                                    ReminderManager.MODE_CALL -> Icons.Default.Call
                                    else -> Icons.Default.Notifications
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                            Column {
                                val modeTitle = when (reminderMode) {
                                    ReminderManager.MODE_ALARM -> "Alarm Scheduled"
                                    ReminderManager.MODE_CALL -> "Mock Call Scheduled"
                                    else -> "Notification Alert"
                                }
                                Text(
                                    text = if (reminderTimeMillis != null) modeTitle else "No Reminder Scheduled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                val reminderSummary = if (reminderTimeMillis != null) {
                                    val timeFormat = java.text.SimpleDateFormat("EEE, MMM d • h:mm a", java.util.Locale.getDefault())
                                        .format(java.util.Date(reminderTimeMillis!!))
                                    val relativeLabel = when {
                                        reminderOffsetMinutes != null && startTime != null -> {
                                            when (reminderOffsetMinutes) {
                                                0 -> " (At start)"
                                                15 -> " (15m before)"
                                                30 -> " (30m before)"
                                                60 -> " (1h before)"
                                                120 -> " (2h before)"
                                                1440 -> " (1d before)"
                                                else -> " (${reminderOffsetMinutes}m before)"
                                            }
                                        }
                                        selectedUntimedPreset != null -> {
                                            when (selectedUntimedPreset) {
                                                "15m" -> " (in 15m)"
                                                "30m" -> " (in 30m)"
                                                "1h" -> " (in 1h)"
                                                "2h" -> " (in 2h)"
                                                "tonight" -> " (tonight)"
                                                "tomorrow" -> " (tomorrow)"
                                                else -> ""
                                            }
                                        }
                                        else -> ""
                                    }
                                    "$timeFormat$relativeLabel"
                                } else "Tap to choose custom time"
                                Text(
                                    text = reminderSummary,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Pick Time",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = ModernIcons.Clock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // Subtasks / Checklist Section (Things 3 / TickTick Style)
        // -------------------------------------------------------------
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val doneCount = subtasks.count { it.isDone }
                val totalCount = subtasks.size
                val checklistProgress = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUBTASKS & CHECKLIST",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )

                    if (totalCount > 0) {
                        Text(
                            text = "$doneCount of $totalCount completed (${(checklistProgress * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (totalCount > 0) {
                    LinearProgressIndicator(
                        progress = { checklistProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                }

                // Existing subtask items
                subtasks.forEachIndexed { index, st ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val updated = subtasks.toMutableList()
                                updated[index] = st.copy(isDone = !st.isDone)
                                subtasks = updated
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (st.isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (st.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = st.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (st.isDone) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (st.isDone) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = {
                                val updated = subtasks.toMutableList()
                                updated.removeAt(index)
                                subtasks = updated
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Delete subtask",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Quick Add Subtask Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = newSubtaskInput,
                        onValueChange = { newSubtaskInput = it },
                        placeholder = { Text("+ Add a step or subtask...", style = MaterialTheme.typography.bodySmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newSubtaskInput.isNotBlank()) {
                                    subtasks = subtasks + Subtask(title = newSubtaskInput.trim())
                                    newSubtaskInput = ""
                                }
                            }
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    if (newSubtaskInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                subtasks = subtasks + Subtask(title = newSubtaskInput.trim())
                                newSubtaskInput = ""
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add subtask",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (showStartDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = selectedStartDateMillis ?: System.currentTimeMillis()
            )
            DatePickerDialog(
                onDismissRequest = { showStartDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val picked = datePickerState.selectedDateMillis
                        selectedStartDateMillis = picked
                        if (picked != null && selectedEndDateMillis != null && selectedEndDateMillis!! < picked) {
                            selectedEndDateMillis = picked
                        }
                        showStartDatePicker = false
                    }) {
                        Text("Set Start Date", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showStartDatePicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showEndDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = selectedEndDateMillis ?: selectedStartDateMillis ?: System.currentTimeMillis()
            )
            DatePickerDialog(
                onDismissRequest = { showEndDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val picked = datePickerState.selectedDateMillis
                        selectedEndDateMillis = picked
                        if (picked != null && selectedStartDateMillis != null && picked < selectedStartDateMillis!!) {
                            selectedStartDateMillis = picked
                        }
                        showEndDatePicker = false
                    }) {
                        Text("Set End Date", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        selectedEndDateMillis = null
                        showEndDatePicker = false
                    }) {
                        Text("Clear End Date")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // -------------------------------------------------------------
        // Save & Cancel Action Buttons
        // -------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismissRequest,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = {
                    val finalName = if (nlpResult.cleanTitle.isNotBlank()) nlpResult.cleanTitle else taskName.trim()
                    if (finalName.isBlank()) {
                        taskNameError = "Please enter a task name"
                        return@Button
                    }
                    val startDateStr = DateUtils.formatMillisToUTCString(selectedStartDateMillis)
                    val endDateStr = if (selectedEndDateMillis != null) DateUtils.formatMillisToUTCString(selectedEndDateMillis) else null
                    val finalSubtasksJson = SubtaskHelper.toJson(subtasks)
                    val finalReminderTime = reminderTimeMillis

                    onSave(
                        taskToEdit?.task,
                        finalName,
                        taskDescription.ifBlank { null },
                        startDateStr,
                        endDateStr,
                        selectedProjectId,
                        selectedPriority,
                        finalSubtasksJson,
                        finalReminderTime,
                        reminderMode,
                        startTime,
                        endTime
                    )
                },
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (taskToEdit == null) "Create Task" else "Save Changes",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

private fun formatDisplayTime(timeStr: String?): String? {
    if (timeStr.isNullOrBlank()) return null
    return try {
        val parts = timeStr.split(":")
        val h = parts[0].toInt()
        val m = parts.getOrNull(1)?.toInt() ?: 0
        val ampm = if (h >= 12) "PM" else "AM"
        val h12 = if (h % 12 == 0) 12 else h % 12
        if (m == 0) "$h12 $ampm" else "%d:%02d %s".format(h12, m, ampm)
    } catch (e: Exception) {
        timeStr
    }
}

private fun addMinutesToTime(timeStr: String, minutesToAdd: Int): String {
    val parts = timeStr.split(":")
    val h = parts[0].toInt()
    val m = parts.getOrNull(1)?.toInt() ?: 0
    val totalMins = (h * 60 + m + minutesToAdd) % (24 * 60)
    val newH = totalMins / 60
    val newM = totalMins % 60
    return "%02d:%02d".format(newH, newM)
}

private fun computeRelativeReminderMillis(dateMillis: Long?, startTimeStr: String?, offsetMinutes: Int): Long? {
    if (startTimeStr.isNullOrBlank()) return null
    val parts = startTimeStr.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val min = parts.getOrNull(1)?.toIntOrNull() ?: return null

    val cal = Calendar.getInstance()
    val baseMillis = dateMillis ?: cal.timeInMillis
    cal.timeInMillis = baseMillis
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, min)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    return cal.timeInMillis - (offsetMinutes * 60_000L)
}

private fun computeUntimedReminderMillis(preset: String): Long {
    val now = System.currentTimeMillis()
    return when (preset) {
        "15m" -> now + 15 * 60_000L
        "30m" -> now + 30 * 60_000L
        "1h" -> now + 60 * 60_000L
        "2h" -> now + 120 * 60_000L
        "tonight" -> {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 20)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }.timeInMillis
        }
        "tomorrow" -> {
            Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        else -> now + 60 * 60_000L
    }
}

private fun isSameDay(millis1: Long, millis2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = millis1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = millis2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
