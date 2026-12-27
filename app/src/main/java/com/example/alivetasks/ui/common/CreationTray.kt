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
    val scope = rememberCoroutineScope()
    val taskChoices = remember(tasks, original?.id) {
        captureTaskChoices(tasks.filter { it.task.projectId == null || it.task.projectId == original?.id })
    }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, { if (!saving) dismiss() }) {
        ThemedDatePickerHost {
            val pickDate = LocalDateRangePicker.current
            Column {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TrayTitle(nameField, if (original == null) "New project" else "Edit project",
                        "Enter a project name", titleFocus, "Project icon", emoji, !saving) { emoji = it }
                    if (showDetails) {
                        BodyCaption("Description")
                        TrayInput(descriptionField, "Description", "Add details", detailsFocus, !saving, isTitle = false)
                    }
                    listOfNotNull(startDate, date).distinct().takeIf { it.isNotEmpty() }?.let { dates ->
                        Caption(dates.joinToString(" – ", transform = ::shortDate))
                    }
                    CaptureLinkedItems(
                        CaptureLinkedGroup(CaptureLink.TASK, taskChoices, linkedIds.toSet()) {
                            keyboard?.hide()
                            choosingTasks = true
                        },
                        enabled = !saving
                    )
                    if (saveError) Text("Couldn’t save the project. Check your task selection and try again.", color = RailRed)
                }
                HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HapticIconButton(enabled = !saving, onClick = {
                        if (showDetails && description.isBlank()) showDetails = false
                        else { showDetails = true; requestDetails = true }
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.Notes, "Project description", tint = if (showDetails || description.isNotBlank()) Accent else Muted)
                    }
                    HapticIconButton(enabled = !saving, onClick = {
                        keyboard?.hide()
                        pickDate((startDate ?: date)?.let(LocalDate::parse) ?: LocalDate.now(), date?.let(LocalDate::parse), emptySet()) { from, through ->
                            startDate = from.toString()
                            date = through.toString()
                        }
                    }) {
                        Icon(ModernIcons.RoundedCalendar, "Project target date", tint = if (date == null) Muted else Accent)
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
                    if (date != null || startDate != null) HapticTextButton(enabled = !saving, onClick = { date = null; startDate = null }) { Text("Clear date", color = Muted) }
                    Spacer(Modifier.weight(1f))
                    CaptureSave(name.isNotBlank() && !saving, if (saving) "Saving…" else "Save") {
                        val selected = linkedIds.toSet()
                        saving = true
                        saveError = false
                        scope.launch {
                            try {
                                val details = description.trim().ifBlank { null }
                                if (original == null) vm.createLinkedProject(name.trim(), details, date, selected, emoji, startDate = startDate)
                                else vm.saveProjectDetails(original.copy(name = name.trim(), description = details,
                                    startDate = startDate, endDate = date, emoji = emoji), initialLinks.toSet(), selected)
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
