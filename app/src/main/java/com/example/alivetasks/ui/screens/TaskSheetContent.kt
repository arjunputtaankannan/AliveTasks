package com.example.alivetasks.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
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
        reminderMode: String
    ) -> Unit,
    onDelete: (String) -> Unit,
    projects: List<Project>,
    isAddTaskFromWidget: Boolean = false,
    presetDateString: String? = null,
    presetProjectId: String? = null
) {
    var taskName by remember { mutableStateOf(taskToEdit?.task?.taskName ?: "") }
    var taskDescription by remember { mutableStateOf(taskToEdit?.task?.taskDescription ?: "") }
    var taskNameError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember {
        mutableStateOf(
            if (taskToEdit == null && isAddTaskFromWidget) {
                DateUtils.getTodayMillis()
            } else if (taskToEdit == null && presetDateString != null) {
                DateUtils.parseUTCStringToMillis(presetDateString)
            } else {
                DateUtils.parseUTCStringToMillis(taskToEdit?.task?.dueStartDate)
            }
        )
    }

    var reminderTimeMillis by remember { mutableStateOf(taskToEdit?.task?.reminderTimeMillis) }
    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var reminderMode by remember {
        mutableStateOf(taskToEdit?.task?.reminderMode ?: com.example.alivetasks.reminder.ReminderManager.MODE_NOTIFICATION)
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
    val tonight8Pm = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
    }
    val tomorrow9Am = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Action Header Bar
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
                    text = if (taskToEdit == null) "Natural Language Quick Add supported" else "Modify task details & checklist",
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

        // Modern Clean Title Input
        Surface(
            shape = RoundedCornerShape(16.dp),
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
                            "e.g. Finish report tomorrow #Work p1",
                            style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.outline)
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

                // Natural Language Preview Badges (Todoist Style)
                if (taskToEdit == null && (nlpResult.dateBadge != null || nlpResult.priorityBadge != null || nlpResult.projectBadge != null || nlpResult.reminderBadge != null)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Magic Parsed:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        nlpResult.reminderBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    nlpResult.reminderTimeMillis?.let { reminderTimeMillis = it }
                                    taskName = nlpResult.cleanTitle
                                },
                                label = { Text(badge, fontSize = 11.sp) }
                            )
                        }

                        nlpResult.dateBadge?.let { badge ->
                            AssistChip(
                                onClick = {
                                    nlpResult.dueDate?.let { d -> selectedDateMillis = DateUtils.parseUTCStringToMillis(d) }
                                    taskName = nlpResult.cleanTitle
                                },
                                label = { Text("📅 $badge", fontSize = 11.sp) }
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
                                label = { Text("📁 $badge", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextField(
                    value = taskDescription,
                    onValueChange = { taskDescription = it },
                    placeholder = {
                        Text(
                            "Add notes, description, or context...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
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

        // Subtasks / Checklist Section (Things 3 / TickTick Style)
        Surface(
            shape = RoundedCornerShape(16.dp),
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

        // Modern Segmented Priority Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PRIORITY",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.outline
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val priorities = listOf(
                    Triple("Low", COLOR_PRIORITY_LOW, "🟢"),
                    Triple("Medium", COLOR_PRIORITY_MEDIUM, "🟡"),
                    Triple("High", COLOR_PRIORITY_HIGH, "🔴")
                )

                priorities.forEach { (prio, color, icon) ->
                    val isSelected = selectedPriority.equals(prio, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedPriority = prio },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, color) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = icon, fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = prio,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) color else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Due Date Picker Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DUE DATE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.outline
                )

                if (selectedDateMillis != null) {
                    TextButton(
                        onClick = { selectedDateMillis = null },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Quick Preset Date Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isTodaySelected = selectedDateMillis != null && isSameDay(selectedDateMillis!!, todayMillis)
                FilterChip(
                    selected = isTodaySelected,
                    onClick = { selectedDateMillis = todayMillis },
                    label = { Text("Today", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )

                val isTomorrowSelected = selectedDateMillis != null && isSameDay(selectedDateMillis!!, tomorrowMillis)
                FilterChip(
                    selected = isTomorrowSelected,
                    onClick = { selectedDateMillis = tomorrowMillis },
                    label = { Text("Tomorrow", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )

                val isNextWeekSelected = selectedDateMillis != null && isSameDay(selectedDateMillis!!, nextWeekMillis)
                FilterChip(
                    selected = isNextWeekSelected,
                    onClick = { selectedDateMillis = nextWeekMillis },
                    label = { Text("Next Week", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )
            }

            // Custom Date Selector Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (selectedDateMillis != null) "Scheduled Date" else "No Due Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = DateUtils.formatMillisToDisplayDate(selectedDateMillis),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (selectedDateMillis != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    Text(
                        text = "Pick Date 📅",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Reminders & Alerts Section (Notification, Alarm, or Mock Call)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val context = LocalContext.current
            val in5Seconds = remember { System.currentTimeMillis() + 5_000L }
            val in15Minutes = remember { System.currentTimeMillis() + 15 * 60_000L }
            val in1Hour = remember { System.currentTimeMillis() + 60 * 60 * 1000L }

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
                        com.example.alivetasks.reminder.ReminderManager.MODE_ALARM -> "⏰"
                        com.example.alivetasks.reminder.ReminderManager.MODE_CALL -> "📞"
                        else -> "🔔"
                    }
                    Text(text = headerIcon, fontSize = 16.sp)
                    Text(
                        text = "REMINDERS & ALERTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                if (reminderTimeMillis != null || selectedPreset != null) {
                    TextButton(
                        onClick = {
                            reminderTimeMillis = null
                            selectedPreset = null
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // 1. Alert Type Segmented Selector: Notification, Alarm, Mock Call
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val modes = listOf(
                        Triple(com.example.alivetasks.reminder.ReminderManager.MODE_NOTIFICATION, "Notification", "🔔"),
                        Triple(com.example.alivetasks.reminder.ReminderManager.MODE_ALARM, "Alarm", "⏰"),
                        Triple(com.example.alivetasks.reminder.ReminderManager.MODE_CALL, "Mock Call", "📞")
                    )

                    modes.forEach { (mode, label, icon) ->
                        val isSelected = reminderMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { reminderMode = mode }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(icon, fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(4.dp))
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

            // Explanatory Subtitle
            Text(
                text = when (reminderMode) {
                    com.example.alivetasks.reminder.ReminderManager.MODE_ALARM -> "⏰ Rings continuous loud alarm clock with full-screen dismiss controls"
                    com.example.alivetasks.reminder.ReminderManager.MODE_CALL -> "📞 Simulates incoming call and reads task aloud with voice TTS"
                    else -> "🔔 High-priority push notification in notification shade with quick actions"
                },
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.outline),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // 2. Quick Presets Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val is5sSelected = selectedPreset == "5s" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in5Seconds) < 4_000L)
                FilterChip(
                    selected = is5sSelected,
                    onClick = {
                        selectedPreset = "5s"
                        reminderTimeMillis = System.currentTimeMillis() + 5_000L
                    },
                    label = { Text("⚡ In 5s", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )

                val is15mSelected = selectedPreset == "15m" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in15Minutes) < 60_000L)
                FilterChip(
                    selected = is15mSelected,
                    onClick = {
                        selectedPreset = "15m"
                        reminderTimeMillis = System.currentTimeMillis() + 15 * 60_000L
                    },
                    label = { Text("15m", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )

                val is1HourSelected = selectedPreset == "1h" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in1Hour) < 120_000L)
                FilterChip(
                    selected = is1HourSelected,
                    onClick = {
                        selectedPreset = "1h"
                        reminderTimeMillis = System.currentTimeMillis() + 60 * 60 * 1000L
                    },
                    label = { Text("1 Hour", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )

                val isTonightSelected = selectedPreset == "tonight" || (reminderTimeMillis != null && reminderTimeMillis == tonight8Pm)
                FilterChip(
                    selected = isTonightSelected,
                    onClick = {
                        selectedPreset = "tonight"
                        reminderTimeMillis = tonight8Pm
                    },
                    label = { Text("Tonight", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )

                val isTomorrowSelected = selectedPreset == "tomorrow" || (reminderTimeMillis != null && reminderTimeMillis == tomorrow9Am)
                FilterChip(
                    selected = isTomorrowSelected,
                    onClick = {
                        selectedPreset = "tomorrow"
                        reminderTimeMillis = tomorrow9Am
                    },
                    label = { Text("Tomorrow", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(10.dp)
                )
            }

            // 3. Custom Time Picker Surface Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        val cal = Calendar.getInstance()
                        reminderTimeMillis?.let { cal.timeInMillis = it }
                        android.app.TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val c = Calendar.getInstance()
                                selectedDateMillis?.let { c.timeInMillis = it }
                                c.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                c.set(Calendar.MINUTE, minute)
                                c.set(Calendar.SECOND, 0)
                                if (c.timeInMillis <= System.currentTimeMillis()) {
                                    c.add(Calendar.DAY_OF_YEAR, 1)
                                }
                                selectedPreset = "custom"
                                reminderTimeMillis = c.timeInMillis
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            false
                        ).show()
                    },
                shape = RoundedCornerShape(14.dp),
                color = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val modeLabel = when (reminderMode) {
                            com.example.alivetasks.reminder.ReminderManager.MODE_ALARM -> "⏰ Alarm Scheduled"
                            com.example.alivetasks.reminder.ReminderManager.MODE_CALL -> "📞 Mock Call Scheduled"
                            else -> "🔔 Notification Scheduled"
                        }
                        Text(
                            text = if (reminderTimeMillis != null) modeLabel else "No Reminder Scheduled",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = if (reminderTimeMillis != null) {
                                java.text.SimpleDateFormat("EEE, MMM d • h:mm a", java.util.Locale.getDefault())
                                    .format(java.util.Date(reminderTimeMillis!!))
                            } else "Tap to choose custom time",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }

                    Text(
                        text = "Pick Time ⏰",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 4. Instant Preview / Test Now Button matching current mode
            val testTitle = if (taskName.isNotBlank()) taskName.trim() else "Task Reminder Preview"
            val testDesc = taskDescription.ifBlank { "AliveTasks reminder: complete your task on time!" }
            val testProj = projects.find { it.id == selectedProjectId }?.name

            OutlinedButton(
                onClick = {
                    when (reminderMode) {
                        com.example.alivetasks.reminder.ReminderManager.MODE_ALARM -> {
                            com.example.alivetasks.reminder.ReminderManager.launchAlarmImmediately(
                                context = context,
                                id = taskToEdit?.task?.id ?: "preview_${System.currentTimeMillis()}",
                                title = testTitle,
                                description = testDesc,
                                type = "TASK",
                                priority = selectedPriority,
                                projectName = testProj
                            )
                        }
                        com.example.alivetasks.reminder.ReminderManager.MODE_CALL -> {
                            com.example.alivetasks.reminder.ReminderManager.launchMockCallImmediately(
                                context = context,
                                id = taskToEdit?.task?.id ?: "preview_${System.currentTimeMillis()}",
                                title = testTitle,
                                description = testDesc,
                                type = "TASK",
                                priority = selectedPriority,
                                projectName = testProj
                            )
                        }
                        else -> {
                            com.example.alivetasks.reminder.ReminderManager.showNotificationImmediately(
                                context = context,
                                id = taskToEdit?.task?.id ?: "preview_${System.currentTimeMillis()}",
                                title = testTitle,
                                description = testDesc,
                                type = "TASK",
                                priority = selectedPriority,
                                projectName = testProj
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                val (btnIcon, btnText) = when (reminderMode) {
                    com.example.alivetasks.reminder.ReminderManager.MODE_ALARM -> "⏰" to "Test Alarm Clock Now (Instant Preview)"
                    com.example.alivetasks.reminder.ReminderManager.MODE_CALL -> "📞" to "Test Mock Phone Call Now (Instant Preview)"
                    else -> "🔔" to "Test Push Notification Now (Instant Preview)"
                }
                Text(btnIcon, fontSize = 14.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(btnText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Project Picker Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "LINK TO PROJECT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.outline
            )

            ExposedDropdownMenuBox(
                expanded = isProjectDropdownExpanded,
                onExpandedChange = { isProjectDropdownExpanded = !isProjectDropdownExpanded }
            ) {
                val selectedProj = projects.find { it.id == selectedProjectId }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { isProjectDropdownExpanded = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedProj?.colorHex != null) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(selectedProj.colorHex)))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = selectedProj?.name ?: "No Project (Inbox)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                        }

                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = isProjectDropdownExpanded)
                    }
                }

                ExposedDropdownMenu(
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
                                Text("No Project (Inbox)")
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
                                    if (proj.colorHex != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(android.graphics.Color.parseColor(proj.colorHex)))
                                        )
                                    } else {
                                        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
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
        }

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = selectedDateMillis ?: System.currentTimeMillis()
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        selectedDateMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                    }) {
                        Text("Set Date", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Save & Cancel Action Buttons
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
                    val dateStr = DateUtils.formatMillisToUTCString(selectedDateMillis)
                    val finalSubtasksJson = SubtaskHelper.toJson(subtasks)
                    val finalReminderTime = when (selectedPreset) {
                        "5s" -> System.currentTimeMillis() + 5_000L
                        "15m" -> System.currentTimeMillis() + 15 * 60_000L
                        "1h" -> System.currentTimeMillis() + 60 * 60_000L
                        "tonight" -> tonight8Pm
                        "tomorrow" -> tomorrow9Am
                        else -> reminderTimeMillis
                    }

                    onSave(
                        taskToEdit?.task,
                        finalName,
                        taskDescription.ifBlank { null },
                        dateStr,
                        null,
                        selectedProjectId,
                        selectedPriority,
                        finalSubtasksJson,
                        finalReminderTime,
                        reminderMode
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

private fun isSameDay(millis1: Long, millis2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = millis1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = millis2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
