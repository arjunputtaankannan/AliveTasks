package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Notifications
import com.example.alivetasks.reminder.ReminderManager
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
import com.example.alivetasks.data.model.TaskNoteChange
import com.example.alivetasks.util.RecurrenceHelper
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskCaptureSheet(
    selectedDay: LocalDate,
    original: Task?,
    initialDate: String?,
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val id = rememberSaveable { original?.id ?: UUID.randomUUID().toString() }
    val titleField = rememberTextFieldState(original?.taskName.orEmpty())
    val title = titleField.text.toString()
    var emoji by rememberSaveable { mutableStateOf(original?.emoji) }
    val descriptionField = rememberTextFieldState(original?.taskDescription.orEmpty())
    val description = descriptionField.text.toString()
    var showDescription by rememberSaveable { mutableStateOf(description.isNotBlank()) }
    var focusDetails by remember { mutableStateOf(false) }
    var startDate by rememberSaveable { mutableStateOf(original?.dueStartDate ?: initialDate) }
    var endDate by rememberSaveable { mutableStateOf(original?.dueEndDate) }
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

    CreationTray(sheetState, dismiss = { if (!saving) dismiss() }) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val titleLabel = if (original == null) "New task" else "Edit task"
            TrayTitle(titleField, titleLabel, "Enter a task title", requestTitle, "Task icon", emoji, !saving) { emoji = it }
            if (showDescription) {
                Text("Description", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                TrayInput(descriptionField, "Description", "Add details", requestDetails, !saving, isTitle = false)
            }
            reminder?.let { at ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HapticTextButton(modifier = Modifier.weight(1f), enabled = !saving,
                        onClick = { keyboard?.hide(); pickingReminder = true }) {
                        Text(reminderName(mode) + " · " + taskDetailTimestamp(at, LocalUse24HourTime.current),
                            color = Accent, fontSize = 13.sp)
                    }
                    HapticIconButton(enabled = !saving, onClick = { reminder = null }) {
                        Icon(Icons.Outlined.Close, "Remove reminder", tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            startDate?.let { date ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val range = listOfNotNull(date, endDate).distinct().joinToString(" → ", transform = ::shortDate)
                    val details = listOfNotNull(range,
                        if (startTime == null) "Anytime" else taskScheduleLabel(draft, estimate),
                        recurrence?.takeUnless { it == RecurrenceHelper.NONE }?.let(RecurrenceHelper::getLabel))
                    Text(details.joinToString(" · "), Modifier.weight(1f), color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                        HapticIconButton(enabled = !saving, onClick = {
                            reminder = null
                            startDate = null
                            endDate = null
                            startTime = null
                            endTime = null
                            recurrence = if (original == null) null else RecurrenceHelper.NONE
                        }) { Icon(Icons.Outlined.Close, "Clear schedule", tint = Muted, modifier = Modifier.size(18.dp)) }
                    }
                }
                CaptureLinkedItems(
                    CaptureLinkedGroup(CaptureLink.PROJECT, projectChoices, setOfNotNull(projectId)) {
                        keyboard?.hide()
                        picker = "project"
                    },
                    CaptureLinkedGroup(CaptureLink.NOTE, noteChoices, if (multipleNotes) linkedIds.toSet() else setOfNotNull(linkedNoteId)) {
                        keyboard?.hide()
                        if (!multipleNotes) picker = "note"
                    },
                    enabled = !saving
                )
                PriorityText(priority)
            }
            if (saveFailed) Text("Couldn’t save the task. Try again.", color = RailRed, fontSize = 13.sp)
            HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                HapticIconButton(enabled = !saving, onClick = {
                    if (showDescription && description.isBlank()) showDescription = false
                    else { showDescription = true; focusDetails = true }
                }) { Icon(Icons.AutoMirrored.Outlined.Notes, "Task description", tint = if (showDescription) Accent else Muted) }
                ListScheduleButton(draft, selectedDay, estimate, enabled = !saving, trigger = { open ->
                    HapticIconButton(enabled = !saving, onClick = { keyboard?.hide(); open() }) {
                        Icon(Icons.Outlined.Schedule, "Task schedule", tint = if (startDate != null) Accent else Muted)
                    }
                }) { from, until, start, end, repeat ->
                    reminder = ReminderManager.shiftReminder(reminder, startDate, startTime, from.toString(), start?.toString())
                    startDate = from.toString()
                    endDate = until.toString()
                    startTime = start?.toString()
                    endTime = end?.toString()
                    recurrence = repeat
                }
                if (original?.status != "Done") HapticIconButton(enabled = !saving,
                    onClick = { keyboard?.hide(); pickingReminder = true }) {
                    Icon(Icons.Outlined.Notifications, "Task reminder", tint = if (reminder != null) Accent else Muted)
                }
                Box {
                    HapticIconButton(enabled = !saving, onClick = { priorityMenu = true }) {
                        Icon(Icons.Outlined.Flag, "Task priority", tint = taskPriorityColor(priority))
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
                    viewModel.createTask(
                        name, details, startDate, endDate, projectId, priority,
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

// Let the text field handle selection first. Once a long press starts, keep
// remaining drag motion out of the scrollable column and the dismissible sheet.
internal fun Modifier.protectTextDrag() = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val deadline = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (change.uptimeMillis >= deadline) {
                if (change.position != change.previousPosition) change.consume()
            } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
        }
    }
}

@Composable
internal fun TrayTitle(
    state: TextFieldState, label: String, placeholder: String, requester: FocusRequester,
    iconLabel: String, emoji: String?, enabled: Boolean, onIconChange: (String?) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.padding(start = 56.dp), color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        IconTitleRow(emoji, iconLabel, enabled, onIconChange) {
            TrayInput(state, label, placeholder, requester, enabled, isTitle = true)
        }
    }
}

@Composable
internal fun TrayInput(
    state: TextFieldState, label: String, placeholder: String, requester: FocusRequester,
    enabled: Boolean, isTitle: Boolean
) {
    val style = TextStyle(color = Ink, fontFamily = ManropeFamily,
        fontSize = if (isTitle) 17.sp else 15.sp, lineHeight = if (isTitle) 24.sp else 22.sp)
    Box(Modifier.fillMaxWidth().protectTextDrag()) {
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth().focusRequester(requester).semantics { contentDescription = label },
            enabled = enabled,
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = if (isTitle) 3 else 5),
            textStyle = style,
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = if (isTitle) ImeAction.Done else ImeAction.Default),
            decorator = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) Text(placeholder, style = style, color = Muted, maxLines = 1)
                    field()
                }
            }
        )
    }
}

@Composable
internal fun CaptureInput(value: String, change: (String) -> Unit, label: String, enabled: Boolean,
                         modifier: Modifier, singleLine: Boolean) {
    val style = TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = if (singleLine) 17.sp else 15.sp)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        BasicTextField(
            value, change, modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled, singleLine = singleLine, maxLines = if (singleLine) 1 else 4,
            textStyle = style, cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart) { field() }
            }
        )
    }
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
