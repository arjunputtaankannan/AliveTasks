package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.util.RecurrenceHelper
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskCaptureSheet(
    selectedDay: LocalDate,
    projects: List<ProjectWithStats>,
    viewModel: MainViewModel,
    onSaved: (scheduled: Boolean) -> Unit,
    dismiss: () -> Unit
) {
    val requestTitle = remember { FocusRequester() }
    val requestDetails = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val id = rememberSaveable { UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var showDescription by rememberSaveable { mutableStateOf(false) }
    var focusDetails by remember { mutableStateOf(false) }
    var startDate by rememberSaveable { mutableStateOf<String?>(null) }
    var endDate by rememberSaveable { mutableStateOf<String?>(null) }
    var startTime by rememberSaveable { mutableStateOf<String?>(null) }
    var endTime by rememberSaveable { mutableStateOf<String?>(null) }
    var recurrence by rememberSaveable { mutableStateOf<String?>(null) }
    var priority by rememberSaveable { mutableStateOf("Medium") }
    var projectId by rememberSaveable { mutableStateOf<String?>(null) }
    var priorityMenu by remember { mutableStateOf(false) }
    var projectMenu by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    val draft = Task(id = id, taskName = title, dueStartDate = startDate, dueEndDate = endDate,
        startTime = startTime, endTime = endTime, recurrenceRule = recurrence)
    val estimate = scheduledTaskMinutes(draft)

    LaunchedEffect(sheetState.currentValue) {
        if (sheetState.currentValue == SheetValue.Expanded) {
            requestTitle.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(focusDetails) {
        if (focusDetails) {
            requestDetails.requestFocus()
            keyboard?.show()
            focusDetails = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) dismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = Paper,
        contentColor = Ink
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 10.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CaptureInput(title, { title = it }, "New task", !saving, Modifier.focusRequester(requestTitle), true)
                if (showDescription) {
                    CaptureInput(description, { description = it }, "Add details", !saving,
                        Modifier.focusRequester(requestDetails), false)
                }
                startDate?.let { date ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val range = listOfNotNull(date, endDate).distinct().joinToString(" → ", transform = ::shortDate)
                        val details = listOfNotNull(range,
                            if (startTime == null) "Anytime" else taskScheduleLabel(draft, estimate),
                            recurrence?.takeUnless { it == RecurrenceHelper.NONE }?.let(RecurrenceHelper::getLabel))
                        Text(details.joinToString(" · "), Modifier.weight(1f), color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                        HapticIconButton(enabled = !saving, onClick = {
                            startDate = null
                            endDate = null
                            startTime = null
                            endTime = null
                            recurrence = null
                        }) { Icon(Icons.Outlined.Close, "Clear schedule", tint = Muted, modifier = Modifier.size(18.dp)) }
                    }
                }
                val projectName = projects.firstOrNull { it.project.id == projectId }?.project?.name
                if (projectName != null || priority != "Medium") {
                    Caption(listOfNotNull(projectName, priority.takeUnless { it == "Medium" }?.let { "$it priority" }).joinToString(" · "))
                }
                if (saveFailed) Text("Couldn’t save the task. Try again.", color = RailRed, fontSize = 13.sp)
            }
            HorizontalDivider(color = FBorder)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HapticIconButton(enabled = !saving, onClick = {
                    if (showDescription && description.isBlank()) showDescription = false
                    else { showDescription = true; focusDetails = true }
                }) { Icon(Icons.Outlined.Notes, "Task description", tint = if (showDescription) Accent else Muted) }
                ListScheduleButton(draft, selectedDay, estimate, enabled = !saving, trigger = { open ->
                    HapticIconButton(enabled = !saving, onClick = { keyboard?.hide(); open() }) {
                        Icon(Icons.Outlined.Schedule, "Task schedule", tint = if (startDate != null) Accent else Muted)
                    }
                }) { from, until, start, end, repeat ->
                    startDate = from.toString()
                    endDate = until.toString()
                    startTime = start?.toString()
                    endTime = end?.toString()
                    recurrence = repeat
                }
                Box {
                    HapticIconButton(enabled = !saving, onClick = { priorityMenu = true }) {
                        Icon(Icons.Outlined.Flag, "Task priority", tint = if (priority == "Medium") Muted else Accent)
                    }
                    DropdownMenu(expanded = priorityMenu, onDismissRequest = { priorityMenu = false }) {
                        listOf("Low", "Medium", "High").forEach { option ->
                            HapticDropdownMenuItem(text = { Text("$option priority") }, onClick = {
                                priority = option
                                priorityMenu = false
                            })
                        }
                    }
                }
                Box {
                    HapticIconButton(enabled = !saving, onClick = { projectMenu = true }) {
                        Icon(Icons.Outlined.Layers, "Task project", tint = if (projectId == null) Muted else Accent)
                    }
                    DropdownMenu(expanded = projectMenu, onDismissRequest = { projectMenu = false }) {
                        HapticDropdownMenuItem(text = { Text("Personal") }, onClick = { projectId = null; projectMenu = false })
                        projects.filter { it.project.archivedAt == null && it.project.deletedAt == null }.forEach { entry ->
                            HapticDropdownMenuItem(text = { Text(entry.project.name) }, onClick = {
                                projectId = entry.project.id
                                projectMenu = false
                            })
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                HapticTextButton(enabled = title.isNotBlank() && !saving, onClick = {
                    saving = true
                    saveFailed = false
                    viewModel.createTask(
                        title.trim(), description.trim().ifBlank { null }, startDate, endDate, projectId, priority,
                        startTime = startTime, endTime = endTime, recurrenceRule = recurrence
                    ) { success ->
                        saving = false
                        if (success) { keyboard?.hide(); onSaved(startDate != null) }
                        else saveFailed = true
                    }
                }) {
                    Text(if (saving) "Saving…" else "Save", color = if (title.isNotBlank() && !saving) Accent else Muted,
                        fontFamily = ManropeFamily)
                }
            }
        }
    }
}

@Composable
private fun CaptureInput(value: String, change: (String) -> Unit, label: String, enabled: Boolean,
                         modifier: Modifier, singleLine: Boolean) {
    val style = TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = if (singleLine) 21.sp else 15.sp)
    BasicTextField(value, change, modifier.fillMaxWidth().semantics { contentDescription = label },
        enabled = enabled, singleLine = singleLine, maxLines = if (singleLine) 1 else 4,
        textStyle = style, cursorBrush = SolidColor(Accent),
        keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
        decorationBox = { field ->
            Box(Modifier.fillMaxWidth().heightIn(min = 45.dp).padding(vertical = 9.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(label, style = style.copy(color = Muted))
                field()
            }
        })
}
