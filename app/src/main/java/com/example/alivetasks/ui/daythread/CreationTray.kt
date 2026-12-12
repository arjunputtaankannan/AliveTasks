package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import com.example.alivetasks.data.model.TaskWithRelatedNames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
    initialTaskId: String? = null
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var name by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf<String?>(null) }
    var description by rememberSaveable { mutableStateOf("") }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable { mutableStateOf<String?>(null) }
    var linkedIds by rememberSaveable { mutableStateOf(ArrayList(listOfNotNull(initialTaskId))) }
    var choosingTasks by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val taskChoices = remember(tasks) { captureTaskChoices(tasks, unassignedOnly = true) }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, { if (!saving) dismiss() }) {
        ThemedDatePickerHost {
            val pickDate = LocalThemedDatePicker.current
            Column {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    IconTitleRow(emoji, "Project icon", !saving, onIconChange = { emoji = it }) {
                        CaptureInput(name, { name = it }, "New project", true, Modifier.focusRequester(titleFocus), true)
                    }
                    if (showDetails) CaptureInput(description, { description = it }, "Add details", true, Modifier, false)
                    date?.let { Caption("Target · ${shortDate(it)}") }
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
                    HapticIconButton(onClick = { showDetails = !showDetails }) {
                        Icon(Icons.Outlined.Notes, "Project description", tint = if (showDetails || description.isNotBlank()) Accent else Muted)
                    }
                    HapticIconButton(onClick = {
                        keyboard?.hide()
                        pickDate(date?.let(LocalDate::parse) ?: LocalDate.now()) { date = it.toString() }
                    }) {
                        Icon(Icons.Outlined.CalendarMonth, "Project target date", tint = if (date == null) Muted else Accent)
                    }
                    CaptureLinkButton(CaptureLink.TASK, linkedIds.isNotEmpty(), !saving) { keyboard?.hide(); choosingTasks = true }
                    if (date != null) HapticTextButton(onClick = { date = null }) { Text("Clear date", color = Muted) }
                    Spacer(Modifier.weight(1f))
                    CaptureSave(name.isNotBlank() && !saving, if (saving) "Saving…" else "Save") {
                        val selected = linkedIds.toSet()
                        saving = true
                        saveError = false
                        scope.launch {
                            try {
                                vm.createLinkedProject(name.trim(), description.trim().ifBlank { null }, date, selected, emoji)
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
        dismiss = { choosingTasks = false }, hint = "Tasks without a project") {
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
