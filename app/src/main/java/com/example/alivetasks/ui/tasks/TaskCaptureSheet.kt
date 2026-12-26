package com.example.alivetasks.ui.tasks
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.alivetasks.reminder.ReminderManager
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.Subtask
import com.example.alivetasks.data.model.SubtaskHelper
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.data.model.TaskNoteChange
import com.example.alivetasks.util.RecurrenceHelper
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TaskCaptureSheet(
    selectedDay: LocalDate,
    original: Task?,
    initialDate: String?,
    initialEndDate: String?,
    initialProjectId: String?,
    projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>,
    viewModel: MainViewModel,
    onSaved: (scheduled: Boolean) -> Unit,
    dismiss: () -> Unit
) {
    val requestTitle = remember { FocusRequester() }
    val requestDetails = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val id = rememberSaveable { original?.id ?: UUID.randomUUID().toString() }
    val titleField = rememberTextFieldState(original?.taskName.orEmpty())
    val title = titleField.text.toString()
    var emoji by rememberSaveable { mutableStateOf(original?.emoji) }
    val descriptionField = rememberTextFieldState(original?.taskDescription.orEmpty())
    val description = descriptionField.text.toString()
    var showDescription by rememberSaveable { mutableStateOf(description.isNotBlank()) }
    var showSubtasks by rememberSaveable { mutableStateOf(false) }
    var subtaskNames by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var focusDetails by remember { mutableStateOf(false) }
    var startDate by rememberSaveable { mutableStateOf(original?.dueStartDate ?: initialDate) }
    var endDate by rememberSaveable { mutableStateOf(original?.dueEndDate ?: initialEndDate) }
    var startTime by rememberSaveable { mutableStateOf(original?.startTime) }
    var endTime by rememberSaveable { mutableStateOf(original?.endTime) }
    var recurrence by rememberSaveable { mutableStateOf(original?.recurrenceRule) }
    var priority by rememberSaveable { mutableStateOf(taskPriorityText(original?.priority.orEmpty())) }
    var projectId by rememberSaveable { mutableStateOf(original?.projectId ?: initialProjectId) }
    var reminder by rememberSaveable { mutableStateOf(original?.reminderTimeMillis) }
    var mode by rememberSaveable { mutableStateOf(original?.reminderMode ?: ReminderManager.MODE_NOTIFICATION) }
    var pickingReminder by remember { mutableStateOf(false) }
    var priorityMenu by remember { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    val linkedIds = remember(notes, id) {
        if (original == null) emptyList() else notes.filter { id in it.note.links() }.map { it.note.id }
    }
    var noteChanged by rememberSaveable { mutableStateOf(false) }
    var chosenNote by rememberSaveable { mutableStateOf<String?>(null) }
    val linkedNoteId = if (noteChanged) chosenNote else linkedIds.singleOrNull()
    val multipleNotes = linkedIds.size > 1
    val projectChoices = remember(projects, projectId) { captureProjectChoices(projects, projectId) }
    val noteChoices = remember(notes) { captureNoteChoices(notes) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val hasChanges = title != original?.taskName.orEmpty() ||
        description != original?.taskDescription.orEmpty() ||
        emoji != original?.emoji ||
        startDate != (original?.dueStartDate ?: initialDate) ||
        endDate != (original?.dueEndDate ?: initialEndDate) ||
        startTime != original?.startTime || endTime != original?.endTime ||
        recurrence != original?.recurrenceRule ||
        priority != taskPriorityText(original?.priority.orEmpty()) ||
        projectId != (original?.projectId ?: initialProjectId) ||
        reminder != original?.reminderTimeMillis ||
        (reminder != null && mode != (original?.reminderMode ?: ReminderManager.MODE_NOTIFICATION)) ||
        (noteChanged && chosenNote != linkedIds.singleOrNull()) ||
        subtaskNames.isNotEmpty()
    val blockDismiss by rememberUpdatedState(saving || hasChanges)
    val requestDiscard by rememberUpdatedState(newValue = {
        if (!saving) {
            keyboard?.hide()
            confirmDiscard = true
        }
    })
    val confirmSheetChange = remember {
        { value: SheetValue ->
            if (value == SheetValue.Hidden && blockDismiss) {
                requestDiscard()
                false
            } else true
        }
    }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = confirmSheetChange
    )
    val draft = Task(id = id, taskName = title, dueStartDate = startDate, dueEndDate = endDate,
        startTime = startTime, endTime = endTime, recurrenceRule = recurrence)
    val estimate = scheduledTaskMinutes(draft)

    FocusCreationTitle(sheetState, requestTitle)
    LaunchedEffect(focusDetails) {
        if (focusDetails) {
            requestDetails.requestFocus()
            keyboard?.show()
            focusDetails = false
        }
    }

    ListScheduleButton(draft, selectedDay, estimate, enabled = !saving, trigger = { openSchedule ->
        CreationTray(sheetState, dismiss = {
            if (!saving) {
                if (hasChanges) requestDiscard() else dismiss()
            }
        }) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val titleLabel = if (original == null) "New task" else "Edit task"
                TrayTitle(titleField, titleLabel, "Enter a task title", requestTitle, "Task icon", emoji, !saving) { emoji = it }
                if (showDescription) {
                    TrayInput(descriptionField, "Description", "Add details", requestDetails, !saving, isTitle = false)
                }
                val use24 = LocalUse24HourTime.current
                val scheduleLabel = draft.scheduleDateTimeLabel(use24)
                val repeatLabel = recurrence?.takeUnless { it == RecurrenceHelper.NONE }?.let(RecurrenceHelper::getLabel)
                val noteIds = if (multipleNotes) linkedIds.toSet() else setOfNotNull(linkedNoteId)
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (scheduleLabel != null) QuickAddValue(
                        listOfNotNull(scheduleLabel, repeatLabel).joinToString(" · "), ModernIcons.Clock, !saving,
                        removeLabel = "Clear schedule",
                        remove = {
                            reminder = null
                            startDate = null
                            endDate = null
                            startTime = null
                            endTime = null
                            recurrence = if (original == null) null else RecurrenceHelper.NONE
                        }
                    ) { keyboard?.hide(); openSchedule() }
                    reminder?.let { at ->
                        QuickAddValue(
                            reminderName(mode) + " · " + taskDetailTimestamp(at, use24), ModernIcons.Bell, !saving,
                            removeLabel = "Remove reminder", remove = { reminder = null }
                        ) { keyboard?.hide(); pickingReminder = true }
                    }
                    projectChoices.firstOrNull { it.id == projectId }?.let { project ->
                        QuickAddValue(project.label, ModernIcons.RoundedFolder, !saving) { keyboard?.hide(); picker = "project" }
                    }
                    noteChoices.filter { it.id in noteIds }.forEach { note ->
                        QuickAddValue(note.label, ModernIcons.RoundedChat, !saving && !multipleNotes) {
                            keyboard?.hide()
                            picker = "note"
                        }
                    }
                    if (priority != Task.NO_PRIORITY) {
                        QuickAddValue(priority, ModernIcons.Flag, !saving, tint = taskPriorityColor(priority)) { priorityMenu = true }
                    }
                    if (original == null) {
                        val label = if (subtaskNames.isEmpty()) "Add subtasks" else "Subtasks (" + subtaskNames.size + ")"
                        QuickAddValue(label, ModernIcons.RoundedTasks, !saving) { keyboard?.hide(); showSubtasks = true }
                    }
                }
            }
            if (saveFailed) Text("Couldn’t save the task. Try again.", color = RailRed, fontSize = 13.sp)
            HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    HapticIconButton(enabled = !saving, onClick = {
                        if (showDescription && description.isBlank()) showDescription = false
                        else { showDescription = true; focusDetails = true }
                    }) { Icon(ModernIcons.Description, "Task description", tint = if (showDescription) Accent else Muted) }
                    HapticIconButton(enabled = !saving, onClick = { keyboard?.hide(); openSchedule() }) {
                        Icon(ModernIcons.Clock, "Task schedule", tint = if (startDate != null) Accent else Muted)
                    }
                    if (original?.status != "Done") HapticIconButton(enabled = !saving,
                        onClick = { keyboard?.hide(); pickingReminder = true }) {
                        Icon(ModernIcons.Bell, "Task reminder", tint = if (reminder != null) Accent else Muted)
                    }
                    Box {
                        HapticIconButton(enabled = !saving, onClick = { priorityMenu = true }) {
                            Icon(ModernIcons.Flag, "Task priority", tint = taskPriorityColor(priority))
                        }
                        if (priorityMenu) AbovePriorityMenu(dismiss = { priorityMenu = false }) {
                            PriorityOptions(priority) { option ->
                                priority = option
                                priorityMenu = false
                            }
                        }
                    }
                    CaptureLinkButton(CaptureLink.PROJECT, projectId != null, !saving) { keyboard?.hide(); picker = "project" }
                    CaptureLinkButton(CaptureLink.NOTE, multipleNotes || linkedNoteId != null, !saving && !multipleNotes) { keyboard?.hide(); picker = "note" }
                }
                HapticTextButton(enabled = title.isNotBlank() && !saving, onClick = {
                    saving = true
                    saveFailed = false
                    val saved: (Boolean) -> Unit = { success ->
                        saving = false
                        if (success) { keyboard?.hide(); onSaved(startDate != null) }
                        else saveFailed = true
                    }
                    val name = title.trim()
                    val details = description.trim().ifBlank { null }
                    if (original == null) {
                        val subtasks = subtaskNames
                        viewModel.createTask(
                            name, details, startDate, endDate, projectId, priority,
                            subtasksJson = subtasks.takeIf { it.isNotEmpty() }
                                ?.let { names -> SubtaskHelper.toJson(names.map { Subtask(title = it) }) },
                            reminderTimeMillis = reminder, reminderMode = mode,
                            startTime = startTime, endTime = endTime, recurrenceRule = recurrence,
                            linkedNoteId = linkedNoteId, emoji = emoji, onSaved = saved
                        )
                    } else {
                        val previousNote = linkedIds.singleOrNull()
                        viewModel.updateTask(
                            original.copy(emoji = emoji), name, details, startDate, endDate, projectId, priority,
                            reminderTimeMillis = reminder, reminderMode = mode,
                            startTime = startTime, endTime = endTime, newRecurrenceRule = recurrence,
                            noteChange = if (noteChanged && !multipleNotes && previousNote != linkedNoteId)
                                TaskNoteChange(previousNote, linkedNoteId) else null,
                            onSaved = saved
                        )
                    }
                }) {
                    Text(if (saving) "Saving…" else "Save", color = if (title.isNotBlank() && !saving) Accent else Muted,
                        fontFamily = ManropeFamily)
                }
            }
        }
    }) { from, until, start, end, repeat ->
        reminder = ReminderManager.shiftReminder(reminder, startDate, startTime, from.toString(), start?.toString())
        startDate = from.toString()
        endDate = until.toString()
        startTime = start?.toString()
        endTime = end?.toString()
        recurrence = repeat
    }
    if (showSubtasks) QuickAddSubtasksDialog(subtaskNames, dismiss = { showSubtasks = false }) { names ->
        subtaskNames = names
        showSubtasks = false
    }
    if (confirmDiscard) {
        ThreadAlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard draft?") },
            text = { Text("Your unsaved task changes will be lost.") },
            dismissButton = { HapticTextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") } },
            confirmButton = {
                HapticTextButton(onClick = {
                    confirmDiscard = false
                    dismiss()
                }) { Text("Discard", color = RailRed) }
            }
        )
    }
    if (pickingReminder) TaskReminderDialog(draft, reminder, mode, dismiss = { pickingReminder = false }) { at, kind ->
        reminder = at
        mode = kind
        pickingReminder = false
    }
    when (picker) {
        "project" -> CaptureLinkPicker(CaptureLink.PROJECT, projectChoices, setOfNotNull(projectId),
            dismiss = { picker = null }, clearLabel = "Personal") { ids ->
            projectId = ids.firstOrNull()
            picker = null
        }
        "note" -> CaptureLinkPicker(CaptureLink.NOTE, noteChoices, setOfNotNull(linkedNoteId),
            dismiss = { picker = null }, clearLabel = "No linked note") { ids ->
            chosenNote = ids.firstOrNull()
            noteChanged = true
            picker = null
        }
    }
}

@Composable
private fun QuickAddValue(
    label: String, icon: ImageVector, enabled: Boolean,
    tint: Color = Color.Unspecified, removeLabel: String? = null, remove: (() -> Unit)? = null,
    open: () -> Unit
) {
    ThreadGlassPanel(HomeControlRadius) {
        Row(
            Modifier.widthIn(max = 270.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f, fill = false).heightIn(min = 34.dp)
                    .appHapticClickable(enabled = enabled, onClick = open)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, null, tint = if (tint == Color.Unspecified) Ink else tint, modifier = Modifier.size(15.dp))
                Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (remove != null) {
                HapticIconButton(enabled = enabled, onClick = remove, modifier = Modifier.size(34.dp)) {
                    Icon(ModernIcons.Close, removeLabel, tint = Muted, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickAddSubtasksDialog(initial: List<String>, dismiss: () -> Unit, save: (ArrayList<String>) -> Unit) {
    var names by rememberSaveable { mutableStateOf(ArrayList(initial)) }
    var input by rememberSaveable { mutableStateOf("") }
    fun add() {
        val name = input.trim()
        if (name.isNotEmpty()) {
            names = ArrayList(names).apply { add(name) }
            input = ""
        }
    }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Subtasks", fontFamily = ManropeFamily) },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                names.forEachIndexed { index, name ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
                        HapticIconButton(onClick = { names = ArrayList(names).apply { removeAt(index) } }) {
                            Icon(ModernIcons.Close, "Remove subtask $name", tint = Muted)
                        }
                    }
                }
                if (names.isNotEmpty()) Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(input, { input = it }, Modifier.weight(1f),
                        singleLine = true, label = { Text("Subtask name") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { add() }))
                    HapticIconButton(enabled = input.isNotBlank(), onClick = ::add) {
                        Icon(ModernIcons.RoundedPlus, "Add subtask", tint = if (input.isBlank()) Muted else Ink)
                    }
                }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = { HapticTextButton(onClick = { add(); save(names) }) { Text("Done") } }
    )
}

private object AbovePriorityPosition : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val start = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.left
            else anchorBounds.right - popupContentSize.width
        return IntOffset(
            start.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            (anchorBounds.top - popupContentSize.height).coerceAtLeast(0)
        )
    }
}

@Composable
private fun AbovePriorityMenu(dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Popup(
        popupPositionProvider = AbovePriorityPosition,
        onDismissRequest = dismiss,
        properties = PopupProperties(focusable = false)
    ) {
        val radius = 12.dp
        Surface(
            modifier = Modifier.threadGlassOverlay(radius, Paper),
            shape = RoundedCornerShape(radius),
            color = overlayContainerColor(Tile),
            shadowElevation = if (LocalHomeGlass.current) 0.dp else 4.dp
        ) {
            Column(Modifier.width(IntrinsicSize.Max).padding(vertical = 8.dp), content = content)
        }
    }
}
