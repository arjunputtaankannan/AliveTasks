package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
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
import com.example.alivetasks.util.RecurrenceHelper
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskCaptureSheet(
    selectedDay: LocalDate,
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
    val id = rememberSaveable { UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf<String?>(null) }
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
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var linkedNoteId by rememberSaveable { mutableStateOf<String?>(null) }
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
            IconTitleRow(emoji, "Task icon", !saving, onIconChange = { emoji = it }) {
                CaptureInput(title, { title = it }, "New task", !saving, Modifier.focusRequester(requestTitle), true)
            }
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
                CaptureLinkedItems(
                    CaptureLinkedGroup(CaptureLink.PROJECT, projectChoices, setOfNotNull(projectId)) {
                        keyboard?.hide()
                        picker = "project"
                    },
                    CaptureLinkedGroup(CaptureLink.NOTE, noteChoices, setOfNotNull(linkedNoteId)) {
                        keyboard?.hide()
                        picker = "note"
                    },
                    enabled = !saving
                )
                if (priority != "Medium") Caption("$priority priority")
            }
            if (saveFailed) Text("Couldn’t save the task. Try again.", color = RailRed, fontSize = 13.sp)
            if (title.isBlank() && !saving) {
                Text("Enter a task title to save.", color = Muted, fontSize = 12.sp)
            }
            HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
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
                    if (priorityMenu) AbovePriorityMenu(dismiss = { priorityMenu = false }) {
                        listOf("Low", "Medium", "High").forEach { option ->
                            HapticDropdownMenuItem(text = { Text("$option priority") }, onClick = {
                                priority = option
                                priorityMenu = false
                            })
                        }
                    }
                }
                CaptureLinkButton(CaptureLink.PROJECT, projectId != null, !saving) { keyboard?.hide(); picker = "project" }
                CaptureLinkButton(CaptureLink.NOTE, linkedNoteId != null, !saving) { keyboard?.hide(); picker = "note" }
            }
            HapticTextButton(enabled = title.isNotBlank() && !saving, onClick = {
                saving = true
                saveFailed = false
                viewModel.createTask(
                    title.trim(), description.trim().ifBlank { null }, startDate, endDate, projectId, priority,
                    startTime = startTime, endTime = endTime, recurrenceRule = recurrence, linkedNoteId = linkedNoteId, emoji = emoji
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
    when (picker) {
        "project" -> CaptureLinkPicker(CaptureLink.PROJECT, projectChoices, setOfNotNull(projectId),
            dismiss = { picker = null }, clearLabel = "Personal") { ids ->
            projectId = ids.firstOrNull()
            picker = null
        }
        "note" -> CaptureLinkPicker(CaptureLink.NOTE, noteChoices, setOfNotNull(linkedNoteId),
            dismiss = { picker = null }, clearLabel = "No linked note") { ids ->
            linkedNoteId = ids.firstOrNull()
            picker = null
        }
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
