package com.example.alivetasks.ui.projects

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.domain.project.isMilestoneDateValid
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.navigation.LibraryBack
import com.example.alivetasks.util.parseLocalDateOrNull
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val targetDateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy")

internal fun milestoneDateLabel(date: String): String =
    date.parseLocalDateOrNull()?.format(targetDateFormat) ?: date

@Composable
private fun MilestoneDateField(
    date: String?, startDate: String?, endDate: String?, enabled: Boolean = true,
    trigger: (@Composable (() -> Unit) -> Unit)? = null,
    onChange: (String?) -> Unit
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val open = { focus.clearFocus(); picking = true }
    if (trigger != null) trigger(open)
    else HapticTextButton(onClick = open, enabled = enabled) {
        Icon(ModernIcons.RoundedCalendar, null, Modifier.size(18.dp), tint = Muted)
        Spacer(Modifier.width(8.dp))
        Text(date?.let { "Target · " + milestoneDateLabel(it) } ?: if (enabled) "Set target date" else "Undated",
            color = if (enabled) supportingAccent(Tile) else Muted)
    }
    if (!picking || !enabled) return
    val lower = startDate.parseLocalDateOrNull()
    val upper = endDate.parseLocalDateOrNull()
    val initial = (date.parseLocalDateOrNull() ?: LocalDate.now())
        .coerceAtLeast(lower ?: LocalDate.MIN).coerceAtMost(upper ?: LocalDate.MAX)
    var selected by rememberSaveable(date, startDate, endDate) { mutableStateOf(initial.toString()) }
    var month by rememberSaveable(initial) { mutableStateOf(YearMonth.from(initial).toString()) }
    val day = LocalDate.parse(selected)
    ThreadAlertDialog(
        onDismissRequest = { picking = false },
        title = { Text("Target date") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (lower != null || upper != null) BodyCaption(
                    listOfNotNull(startDate?.let { "From " + milestoneDateLabel(it) }, endDate?.let { "Through " + milestoneDateLabel(it) })
                        .joinToString(" · ")
                )
                ScheduleRangeCalendar(YearMonth.parse(month), day, day,
                    changeMonth = { month = YearMonth.parse(month).plusMonths(it).toString() },
                    dateEnabled = { (lower == null || it >= lower) && (upper == null || it <= upper) },
                    pick = { selected = it.toString() })
                if (date != null) HapticTextButton(onClick = { picking = false; onChange(null) }) { Text("Clear date", color = Ink) }
            }
        },
        dismissButton = { HapticTextButton(onClick = { picking = false }) { Text("Cancel", color = Ink) } },
        confirmButton = { DialogConfirmButton("Set date", isMilestoneDateValid(selected, startDate, endDate)) {
            picking = false
            onChange(selected)
        } }
    )
}

@Composable
internal fun MilestoneEditorDialog(
    initialTitle: String, initialDate: String?, startDate: String?, endDate: String?, editing: Boolean,
    dismiss: () -> Unit, save: suspend (String, String?) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var date by rememberSaveable { mutableStateOf(initialDate) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val valid = isMilestoneDateValid(date, startDate, endDate)
    val scope = rememberCoroutineScope()
    ThreadAlertDialog(
        onDismissRequest = { if (!saving) dismiss() },
        title = { Text(if (editing) "Edit milestone" else "Add milestone") },
        text = {
            val focus = LocalFocusManager.current
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), enabled = !saving,
                    label = { Text("Milestone name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
                MilestoneDateField(date, startDate, endDate, !saving) { date = it }
                if (!valid) Text("Choose a date within the project timeline.", color = RailRed)
                if (failed) Text("Couldn’t save. Check the project dates and try again.", color = RailRed)
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss, enabled = !saving) { Text("Cancel", color = if (saving) Muted else Ink) } },
        confirmButton = {
            DialogConfirmButton(if (editing) "Save" else "Add", title.isNotBlank() && valid && !saving) {
                saving = true
                scope.launch {
                    try { save(title.trim(), date) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                    finally { saving = false }
                }
            }
        }
    )
}

@Composable
internal fun ProjectMilestonesPage(
    project: Project, steps: List<ProjectMilestone>, vm: MainViewModel, feedback: SnackbarHostState,
    back: () -> Unit, add: () -> Unit
) {
    val editable = project.archivedAt == null
    val notify = LocalThreadFeedback.current
    val next = steps.indexOfFirst { it.completedAt == null }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    DetailPage(rememberLazyListState(), feedback, header = {
        LibraryBack("← PROJECT", back) { Caption("MILESTONES") }
    }, footer = {
        if (editable) DetailEditAction("Add milestone", ModernIcons.MilestonePin, add)
    }, clipScrollContentToSafeArea = true) {
        item {
            Text(project.name, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 22.sp, lineHeight = 28.sp)
            BodyCaption(if (steps.isEmpty()) "No milestones yet" else
                "${steps.count { it.completedAt != null }} of ${steps.size} complete",
                Modifier.padding(top = 4.dp, bottom = 12.dp))
        }
        itemsIndexed(steps, key = { _, step -> step.id }) { index, step ->
            MilestoneRailEntry(steps, index, next, editable,
                toggle = {
                    vm.toggleProjectMilestone(step.id, step.completedAt == null) { notify("Couldn’t update the milestone.") }
                },
                edit = { editing = step.id },
                schedule = {
                    val date = step.plannedAt?.let(::milestoneDateLabel)
                    if (editable) {
                        MilestoneDateField(step.plannedAt, project.startDate, project.endDate, trigger = { open ->
                            TrailScheduleLink(date ?: "Set target date", open, icon = ModernIcons.RoundedCalendar)
                        }) { target ->
                            scope.launch {
                                try { vm.setMilestonePlannedDate(step.id, target) }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { feedback.showSnackbar("Couldn’t update the target. Check project dates.") }
                            }
                        }
                    } else {
                        Text(date ?: "Undated", Modifier.weight(1f), color = Muted, fontFamily = SecondaryFontFamily,
                            fontSize = 10.sp, lineHeight = 14.sp, textAlign = TextAlign.End)
                    }
                }
            ) {
                DetailOptionsMenu("Options for ${step.title}") { close ->
                    DropdownMenuItem(text = { Text("Edit milestone", color = Ink) }, onClick = { close(); editing = step.id })
                    DropdownMenuItem(text = { Text("Delete milestone", color = RailRed) }, onClick = { close(); deleting = step.id })
                }
            }
        }
    }
    if (!editable) return
    steps.firstOrNull { it.id == editing }?.let { step ->
        MilestoneEditorDialog(step.title, step.plannedAt, project.startDate, project.endDate, true,
            { editing = null }) { title, date ->
            vm.updateProjectMilestone(step.copy(title = title, plannedAt = date))
            editing = null
        }
    }
    steps.firstOrNull { it.id == deleting }?.let { step ->
        ThreadAlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete milestone?") },
            text = { Text(step.title) },
            dismissButton = { HapticTextButton(onClick = { deleting = null }) { Text("Cancel", color = Ink) } },
            confirmButton = { DialogConfirmButton("Delete") {
                vm.deleteProjectMilestone(step.id) { notify("Couldn’t delete the milestone.") }
                deleting = null
            } })
    }
}
