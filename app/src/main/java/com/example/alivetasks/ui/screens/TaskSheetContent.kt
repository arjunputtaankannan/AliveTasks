package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.util.DateUtils
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.SubtaskHelper
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.screens.tasks.*
import com.example.alivetasks.util.TaskNaturalLanguageParser
import java.util.Calendar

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
        endTime: String?,
        recurrenceRule: String?
    ) -> Unit,
    onDelete: (String) -> Unit,
    projects: List<Project>,
    isAddTaskFromWidget: Boolean = false,
    presetDateString: String? = null,
    presetProjectId: String? = null,
    presetStartTime: String? = null,
    presetEndTime: String? = null,
    presetTaskName: String? = null,
    presetDescription: String? = null
) {
    val colors = TaskUiPalette.colors

    val todayMillis = remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }

    var taskName by remember { mutableStateOf(taskToEdit?.task?.taskName ?: (presetTaskName ?: "")) }
    var taskDescription by remember { mutableStateOf(taskToEdit?.task?.taskDescription ?: (presetDescription ?: "")) }
    var taskNameError by remember { mutableStateOf<String?>(null) }

    var startTime by remember {
        mutableStateOf(taskToEdit?.task?.startTime ?: presetStartTime)
    }
    var endTime by remember {
        mutableStateOf(taskToEdit?.task?.endTime ?: presetEndTime)
    }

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
    var recurrenceRule by remember { mutableStateOf(taskToEdit?.task?.recurrenceRule) }

    // Subtasks / Checklist state
    var subtasks by remember {
        mutableStateOf(taskToEdit?.task?.subtasks ?: emptyList())
    }

    // Live NLP detection
    val nlpResult = remember(taskName, projects) {
        TaskNaturalLanguageParser.parse(taskName, projects)
    }

    // Initialize relative offset if task is already configured with reminder & startTime
    LaunchedEffect(Unit) {
        val existingReminder = taskToEdit?.task?.reminderTimeMillis
        val existingStart = taskToEdit?.task?.startTime
        if (existingReminder != null && existingStart != null) {
            val startMillis = TaskSheetUtils.computeRelativeReminderMillis(selectedStartDateMillis, existingStart, 0)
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
            reminderTimeMillis = TaskSheetUtils.computeRelativeReminderMillis(selectedStartDateMillis ?: todayMillis, startTime, reminderOffsetMinutes!!)
        }
    }

    // Dynamically recalculate reminder if an untimed preset is active
    LaunchedEffect(selectedStartDateMillis, selectedUntimedPreset) {
        if (startTime == null && selectedUntimedPreset != null) {
            reminderTimeMillis = TaskSheetUtils.computeUntimedReminderMillis(selectedUntimedPreset!!)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NotesTokens.SheetHorizontal)
                .padding(top = NotesTokens.Space8),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space12)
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
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = colors.textPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (taskToEdit != null) {
                    Surface(
                        onClick = { onDelete(taskToEdit.task.id) },
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(NotesTokens.Space12),
                        color = NotesTokens.SurfaceHigh
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.Trash,
                            contentDescription = "Delete Task",
                            tint = NotesTokens.Destructive,
                            modifier = Modifier.size(20.dp)
                        )
                        }
                    }
                }
                Surface(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(NotesTokens.Space12),
                    color = NotesTokens.SurfaceHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ModernIcons.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // Modern Clean Hero Title & Description Input
        // -------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = NotesTokens.Space4),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space4)
        ) {
                BasicTextField(
                    value = taskName,
                    onValueChange = {
                        taskName = it
                        if (it.isNotBlank()) taskNameError = null
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = NotesTokens.Space6),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (taskName.isBlank()) {
                                Text(
                                    "What do you want to accomplish?",
                                    style = MaterialTheme.typography.titleLarge.copy(color = colors.textMuted)
                                )
                            }
                            innerTextField()
                        }
                    }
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
                if (taskToEdit == null && (nlpResult.dateBadge != null || nlpResult.priorityBadge != null || nlpResult.projectBadge != null || nlpResult.reminderBadge != null || nlpResult.timeBadge != null || nlpResult.recurrenceBadge != null)) {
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
                                tint = colors.actionPillBackground,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Smart:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.actionPillBackground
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

                        nlpResult.recurrenceBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    recurrenceRule = nlpResult.recurrenceRule
                                    taskName = nlpResult.cleanTitle
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = ModernIcons.RoundedRepeat,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = NotesTokens.Hairline)

                BasicTextField(
                    value = taskDescription,
                    onValueChange = { taskDescription = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space48).padding(vertical = NotesTokens.Space6),
                    maxLines = 3,
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.TopStart) {
                            if (taskDescription.isBlank()) {
                                Text(
                                    "Add notes, description or links...",
                                    style = MaterialTheme.typography.bodyLarge.copy(color = colors.textMuted)
                                )
                            }
                            innerTextField()
                        }
                    }
                )
        }

        // -------------------------------------------------------------
        // Metadata Bar: Project & Priority Row
        // -------------------------------------------------------------
        TaskSheetMetadataSection(
            projects = projects,
            selectedProjectId = selectedProjectId,
            onSelectProjectId = { selectedProjectId = it },
            selectedPriority = selectedPriority,
            onSelectPriority = { selectedPriority = it }
        )

        // -------------------------------------------------------------
        // Modern Unified Schedule & Time Block Section
        // -------------------------------------------------------------
        TaskSheetScheduleSection(
            selectedStartDateMillis = selectedStartDateMillis,
            onSelectStartDateMillis = { selectedStartDateMillis = it },
            selectedEndDateMillis = selectedEndDateMillis,
            onSelectEndDateMillis = { selectedEndDateMillis = it },
            startTime = startTime,
            onSelectStartTime = { startTime = it },
            endTime = endTime,
            onSelectEndTime = { endTime = it },
            recurrenceRule = recurrenceRule,
            onSelectRecurrenceRule = { recurrenceRule = it },
            onClearSchedule = {
                selectedStartDateMillis = null
                selectedEndDateMillis = null
                startTime = null
                endTime = null
                reminderOffsetMinutes = null
                selectedUntimedPreset = null
                reminderTimeMillis = null
                recurrenceRule = null
            },
            onRelativeReminderRequested = { offset ->
                if (reminderOffsetMinutes == null) {
                    reminderOffsetMinutes = offset
                    selectedUntimedPreset = null
                    if (startTime != null) {
                        reminderTimeMillis = TaskSheetUtils.computeRelativeReminderMillis(
                            selectedStartDateMillis ?: todayMillis,
                            startTime,
                            offset
                        )
                    }
                }
            }
        )

        // -------------------------------------------------------------
        // Modernized Reminders & Alerts Section
        // -------------------------------------------------------------
        TaskSheetReminderSection(
            reminderMode = reminderMode,
            onSelectReminderMode = { reminderMode = it },
            reminderTimeMillis = reminderTimeMillis,
            onSelectReminderTimeMillis = { reminderTimeMillis = it },
            reminderOffsetMinutes = reminderOffsetMinutes,
            onSelectReminderOffsetMinutes = { reminderOffsetMinutes = it },
            selectedUntimedPreset = selectedUntimedPreset,
            onSelectUntimedPreset = { selectedUntimedPreset = it },
            selectedStartDateMillis = selectedStartDateMillis,
            onSelectStartDateMillis = { selectedStartDateMillis = it },
            startTime = startTime,
            onClearReminder = {
                reminderTimeMillis = null
                reminderOffsetMinutes = null
                selectedUntimedPreset = null
            }
        )

        // -------------------------------------------------------------
        // Subtasks / Checklist Section
        // -------------------------------------------------------------
        TaskSheetSubtasksSection(
            subtasks = subtasks,
            onSubtasksChange = { subtasks = it }
        )
        }

        // -------------------------------------------------------------
        // Persistent save actions stay reachable while the form scrolls.
        // -------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .background(NotesTokens.Surface)
                .padding(horizontal = NotesTokens.SheetHorizontal, vertical = NotesTokens.Space10),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismissRequest,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(NotesTokens.Space12),
                border = colors.secondaryPillBorder
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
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
                        endTime,
                        recurrenceRule
                    )
                },
                modifier = Modifier
                    .weight(1.4f)
                    .height(48.dp),
                shape = RoundedCornerShape(NotesTokens.Space12),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.actionPillBackground,
                    contentColor = colors.actionPillContent
                )
            ) {
                Text(
                    text = if (taskToEdit == null) "Create Task" else "Save Changes",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
