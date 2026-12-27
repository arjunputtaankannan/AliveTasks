package com.example.alivetasks.ui.common

import com.example.alivetasks.ui.icons.ModernIcons

import androidx.compose.foundation.layout.*
import com.example.alivetasks.data.model.TaskWithRelatedNames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.automirrored.outlined.Notes
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.ui.tasks.ListScheduleButton
import com.example.alivetasks.ui.tasks.TaskReminderDialog
import com.example.alivetasks.ui.tasks.primaryReminder
import com.example.alivetasks.reminder.encodeReminderRules
import com.example.alivetasks.reminder.decodeReminderRules
import com.example.alivetasks.reminder.shiftReminderRules
import com.example.alivetasks.ui.projects.loadProjectTypes
import com.example.alivetasks.reminder.ReminderManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreationTray(state: SheetState, dismiss: () -> Unit, growToStatusBar: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val glass = LocalHomeGlass.current
    val radius = 24.dp
    val trayShape = RoundedCornerShape(topStart = radius, topEnd = radius)
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = state, dragHandle = null,
        modifier = if (growToStatusBar) Modifier.statusBarsPadding() else Modifier,
        shape = trayShape,
        containerColor = if (glass) Color.Transparent else Paper, contentColor = Ink) {
        Column(Modifier.fillMaxWidth().threadGlassOverlay(radius, Paper, trayShape).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
            content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FocusCreationTitle(state: SheetState, requester: FocusRequester) {
    val keyboard = LocalSoftwareKeyboardController.current
    var focusedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(state.currentValue) {
        if (!focusedOnce && state.currentValue == SheetValue.Expanded) {
            focusedOnce = true
            requester.requestFocus()
            keyboard?.show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectCaptureSheet(
    vm: MainViewModel,
    tasks: List<TaskWithRelatedNames>,
    dismiss: () -> Unit,
    initialTaskId: String? = null,
    original: Project? = null
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val nameField = rememberTextFieldState(original?.name.orEmpty())
    val name = nameField.text.toString()
    var emoji by rememberSaveable { mutableStateOf(original?.emoji) }
    val descriptionField = rememberTextFieldState(original?.description.orEmpty())
    val description = descriptionField.text.toString()
    val detailsFocus = remember { FocusRequester() }
    var showDetails by rememberSaveable { mutableStateOf(description.isNotBlank()) }
    var requestDetails by remember { mutableStateOf(false) }
    LaunchedEffect(requestDetails) {
        if (requestDetails) {
            detailsFocus.requestFocus()
            keyboard?.show()
            requestDetails = false
        }
    }
    var date by rememberSaveable { mutableStateOf(original?.endDate) }
    var startDate by rememberSaveable { mutableStateOf(original?.startDate) }
    var reminder by rememberSaveable { mutableStateOf(original?.reminderTimeMillis) }
    var reminderRulesJson by rememberSaveable { mutableStateOf(original?.reminderRulesJson) }
    var reminderMode by rememberSaveable { mutableStateOf(original?.reminderMode ?: ReminderManager.MODE_NOTIFICATION) }
    val reminders = decodeReminderRules(reminderRulesJson, reminder, reminderMode)
    val (nextReminder, nextMode) = reminders.primaryReminder(
        Task(taskName = name, dueStartDate = startDate ?: date, dueEndDate = date, startTime = original?.startTime))
    var priority by rememberSaveable { mutableStateOf(TaskPriority.from(original?.priority ?: TaskPriority.ShouldDo.label).label) }
    var priorityMenu by remember { mutableStateOf(false) }
    var pickingReminder by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }
    var typeIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    val types = remember(context) { loadProjectTypes(context) }
    val initialLinks = rememberSaveable(original?.id) {
        ArrayList(tasks.filter { original != null && it.task.projectId == original.id && it.task.deletedAt == null }
            .map { it.task.id })
    }
    var linkedIds by rememberSaveable(original?.id) {
        mutableStateOf(if (original == null) ArrayList(listOfNotNull(initialTaskId)) else initialLinks)
    }
    var choosingTasks by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    var nameRequired by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val taskChoices = remember(tasks, original?.id) {
        captureTaskChoices(tasks.filter { it.task.projectId == null || it.task.projectId == original?.id })
    }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, { if (!saving) dismiss() }) {
        ThemedDatePickerHost {
            ListScheduleButton(Task(id = original?.id ?: "project-draft", taskName = name,
                dueStartDate = startDate ?: date, dueEndDate = date), LocalDate.now(), null,
                enabled = !saving, dateOnly = true, trigger = { openDate ->
            Column {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TrayTitle(nameField, if (original == null) "New project" else "Edit project",
                        "Enter a project name", titleFocus, "Project icon", emoji, !saving) { emoji = it }
                    if (nameRequired && name.isBlank()) Text("Enter a project name.", color = RailRed)
                    if (original == null) Box {
                        HapticTextButton(enabled = !saving, onClick = { typeMenu = true }) {
                            Text(typeIndex?.let { types.getOrNull(it)?.name } ?: "Project type")
                        }
                        ThreadDropdownMenu(typeMenu, { typeMenu = false }) {
                            HapticDropdownMenuItem(text = { Text("No template") }, onClick = { typeIndex = null; typeMenu = false })
                            types.forEachIndexed { index, type ->
                                HapticDropdownMenuItem(text = { Text(type.name) }, onClick = { typeIndex = index; typeMenu = false })
                            }
                        }
                    }
                    if (showDetails) {
                        BodyCaption("Description")
                        TrayInput(descriptionField, "Description", "Add details", detailsFocus, !saving, isTitle = false)
                    }
                    listOfNotNull(startDate, date).distinct().takeIf { it.isNotEmpty() }?.let { dates ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HapticTextButton(enabled = !saving, onClick = { keyboard?.hide(); openDate() }) {
                                Text(dates.joinToString(" – ", transform = ::shortDate))
                            }
                            HapticIconButton(enabled = !saving, onClick = { date = null; startDate = null }) {
                                Icon(ModernIcons.Close, "Clear project dates", tint = Muted)
                            }
                        }
                    }
                    nextReminder?.let { at ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HapticTextButton(enabled = !saving, onClick = { keyboard?.hide(); pickingReminder = true }) {
                                Text(if (reminders.size > 1) "${reminders.size} reminders"
                                    else taskDetailTimestamp(at, LocalUse24HourTime.current))
                            }
                            HapticIconButton(enabled = !saving, onClick = { reminder = null; reminderRulesJson = "[]" }) {
                                Icon(ModernIcons.CircledClose, "Clear project reminders", tint = Muted)
                            }
                        }
                    }
                    CaptureLinkedItems(
                        CaptureLinkedGroup(CaptureLink.TASK, taskChoices, linkedIds.toSet()) {
                            keyboard?.hide()
                            choosingTasks = true
                        },
                        enabled = !saving
                    )
                    Box {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(ModernIcons.Flag, null, tint = taskPriorityColor(priority), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            DetailProperty("Priority", priority, enabled = !saving) {
                                keyboard?.hide()
                                priorityMenu = true
                            }
                        }
                        ThreadDropdownMenu(priorityMenu, { priorityMenu = false }) {
                            PriorityOptions(priority) { priority = it; priorityMenu = false }
                        }
                    }
                    if (saveError) Text("Couldn’t save the project. Check your task selection and try again.", color = RailRed)
                }
                HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HapticIconButton(enabled = !saving, onClick = {
                        if (showDetails && description.isBlank()) showDetails = false
                        else { showDetails = true; requestDetails = true }
                    }) {
                        CaptureToolbarIcon(ModernIcons.RoundedNote, "Project description", showDetails || description.isNotBlank())
                    }
                    HapticIconButton(enabled = !saving, onClick = {
                        keyboard?.hide()
                        openDate()
                    }) {
                        CaptureToolbarIcon(ModernIcons.RoundedCalendar, "Project dates", date != null || startDate != null)
                    }
                    if (original == null) {
                        CaptureLinkButton(CaptureLink.TASK, linkedIds.isNotEmpty(), !saving) { keyboard?.hide(); choosingTasks = true }
                    } else {
                        HapticTextButton(enabled = !saving, onClick = { keyboard?.hide(); choosingTasks = true }) {
                            Icon(CaptureLink.TASK.icon, null, tint = Ink, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tasks (${linkedIds.size})", color = Ink)
                        }
                    }
                    HapticIconButton(enabled = !saving, onClick = { keyboard?.hide(); pickingReminder = true }) {
                        CaptureToolbarIcon(reminderModeIcon(nextMode), "Project reminders", nextReminder != null)
                    }
                    Spacer(Modifier.weight(1f))
                    CaptureSaveIcon(!saving, if (saving) "Saving project" else "Save project") {
                        if (name.isBlank()) {
                            nameRequired = true
                            titleFocus.requestFocus()
                            keyboard?.show()
                            return@CaptureSaveIcon
                        }
                        val selected = linkedIds.toSet()
                        saving = true
                        saveError = false
                        scope.launch {
                            try {
                                val details = description.trim().ifBlank { null }
                                if (original == null) vm.createLinkedProject(name.trim(), details, date, selected, emoji,
                                    startDate = startDate, reminderTimeMillis = reminder,
                                    milestoneNames = typeIndex?.let { types.getOrNull(it)?.milestones }.orEmpty(),
                                    priority = priority, reminderMode = reminderMode, reminderRulesJson = reminderRulesJson)
                                else vm.saveProjectDetails(original.copy(name = name.trim(), description = details,
                                    startDate = startDate, endDate = date, emoji = emoji, reminderTimeMillis = reminder,
                                    reminderMode = reminderMode, priority = priority, reminderRulesJson = reminderRulesJson),
                                    initialLinks.toSet(), selected)
                                keyboard?.hide()
                                dismiss()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                saveError = true
                            } finally {
                                saving = false
                            }
                        }
                    }
                }
            }
            }) { from, through, _, _, _ ->
                reminderRulesJson = shiftReminderRules(reminderRulesJson, startDate ?: date, from.toString(), through.toString())
                startDate = from.toString()
                date = through.toString()
            }
            if (pickingReminder) {
                val draft = Task(taskName = name, dueStartDate = startDate ?: date, dueEndDate = date,
                    startTime = original?.startTime)
                TaskReminderDialog(draft, reminder, reminderMode, reminderRulesJson,
                    dismiss = { pickingReminder = false }) { rules ->
                    val (at, mode) = rules.primaryReminder(draft)
                    reminder = at
                    reminderMode = mode
                    reminderRulesJson = encodeReminderRules(rules)
                    pickingReminder = false
                }
            }
        }
    }
    if (choosingTasks) CaptureLinkPicker(CaptureLink.TASK, taskChoices, linkedIds.toSet(),
        dismiss = { choosingTasks = false }, title = if (original == null) "Add tasks" else "Project tasks",
        hint = if (original == null) "Tasks without a project" else "Select unassigned tasks to add them. Uncheck to unlink.") {
        linkedIds = ArrayList(it)
        choosingTasks = false
    }
}

@Composable
internal fun CaptureSave(enabled: Boolean, label: String = "Save", action: () -> Unit) {
    HapticTextButton(enabled = enabled, onClick = action) {
        Text(label, color = if (enabled) Accent else Muted, fontFamily = ManropeFamily)
    }
}

@Composable
internal fun CaptureSaveIcon(enabled: Boolean, label: String, action: () -> Unit) {
    HapticIconButton(enabled = enabled, onClick = action) {
        Icon(ModernIcons.Save, label, tint = if (enabled) Ink else Muted, modifier = Modifier.size(22.dp))
    }
}
