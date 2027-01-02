package com.example.alivetasks.ui.common

import com.example.alivetasks.ui.icons.ModernIcons

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import com.example.alivetasks.data.model.TaskWithRelatedNames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.input.rememberTextFieldState
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.domain.project.isMilestoneDateValid
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.ui.tasks.ListScheduleButton
import com.example.alivetasks.ui.tasks.TaskReminderDialog
import com.example.alivetasks.ui.tasks.primaryReminder
import com.example.alivetasks.reminder.encodeReminderRules
import com.example.alivetasks.reminder.decodeReminderRules
import com.example.alivetasks.reminder.shiftReminderRules
import com.example.alivetasks.ui.projects.loadProjectTypes
import com.example.alivetasks.ui.projects.MilestoneEditorDialog
import com.example.alivetasks.reminder.ReminderManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
        GlassOverlayContent {
            Column(Modifier.fillMaxWidth().threadGlassOverlay(radius, Paper, trayShape).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
                content = content)
        }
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

private data class DraftMilestone(val title: String, val date: String?)

private val draftMilestonesSaver = listSaver<List<DraftMilestone>, String>(
    save = { drafts -> drafts.flatMap { listOf(it.title, it.date.orEmpty()) } },
    restore = { values -> values.chunked(2).map { DraftMilestone(it[0], it[1].ifBlank { null }) } }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectCaptureSheet(
    vm: MainViewModel,
    tasks: List<TaskWithRelatedNames>,
    dismiss: () -> Unit,
    initialTaskId: String? = null,
    original: Project? = null,
    existingMilestones: List<ProjectMilestone> = emptyList(),
    onCreated: (String) -> Unit = {}
) {
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val nameField = rememberTextFieldState(original?.name.orEmpty())
    val name = nameField.text.toString()
    var emoji by rememberSaveable { mutableStateOf(original?.emoji) }

    val descriptionField = rememberTextFieldState(original?.description.orEmpty())
    val description = descriptionField.text.toString()
    val detailsFocus = remember { FocusRequester() }
    var date by rememberSaveable { mutableStateOf(original?.endDate) }
    var startDate by rememberSaveable { mutableStateOf(original?.startDate) }
    var reminder by rememberSaveable { mutableStateOf(original?.reminderTimeMillis) }
    var reminderRulesJson by rememberSaveable { mutableStateOf(original?.reminderRulesJson) }
    var reminderMode by rememberSaveable { mutableStateOf(original?.reminderMode ?: ReminderManager.MODE_NOTIFICATION) }
    val reminders = decodeReminderRules(reminderRulesJson, reminder, reminderMode)
    val (nextReminder, nextMode) = reminders.primaryReminder(
        Task(taskName = name, dueStartDate = startDate ?: date, dueEndDate = date, startTime = original?.startTime))
    val initialPriority = TaskPriority.from(original?.priority ?: TaskPriority.ShouldDo.label).label
    var priority by rememberSaveable { mutableStateOf(initialPriority) }
    var priorityMenu by remember { mutableStateOf(false) }
    var pickingReminder by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }
    var templateName by rememberSaveable(original?.id) { mutableStateOf(original?.templateName) }
    val context = LocalContext.current
    val types = remember(context) { loadProjectTypes(context) }
    val selectedType = types.firstOrNull { it.name == templateName }
    val allowMilestones = original == null && selectedType == null
    var draftMilestones by rememberSaveable(original?.id, stateSaver = draftMilestonesSaver) {
        mutableStateOf(emptyList<DraftMilestone>())
    }
    var editingMilestone by rememberSaveable(original?.id) { mutableStateOf<Int?>(null) }
    val invalidDraft = if (allowMilestones) draftMilestones.indexOfFirst {
        !isMilestoneDateValid(it.date, startDate, date)
    } else -1
    val datesChanged = startDate != original?.startDate || date != original?.endDate
    val invalidExisting = if (datesChanged) existingMilestones.firstOrNull {
        !isMilestoneDateValid(it.plannedAt, startDate, date)
    } else null
    val validTimeline = invalidDraft < 0 && invalidExisting == null
    val colorHex = when {
        selectedType != null -> selectedType.colorHex
        templateName == original?.templateName -> original?.colorHex
        else -> null
    }
    val initialLinks = rememberSaveable(original?.id) {
        ArrayList(tasks.filter { original != null && it.task.projectId == original.id && it.task.deletedAt == null }
            .map { it.task.id })
    }
    var linkedIds by rememberSaveable(original?.id) {
        mutableStateOf(if (original == null) ArrayList(listOfNotNull(initialTaskId)) else initialLinks)
    }
    var choosingTasks by rememberSaveable { mutableStateOf(false) }
    var choosingNotes by rememberSaveable { mutableStateOf(false) }
    val notesFeed by vm.notesFeed.collectAsStateWithLifecycle()
    val noteChoices = remember(notesFeed.notes, original?.id) {
        captureNoteChoices(notesFeed.notes.filter { it.note.projectId == null || it.note.projectId == original?.id })
    }
    val currentNoteIds = notesFeed.notes.filter { original != null && it.note.projectId == original.id && it.note.deletedAt == null }
        .map { it.note.id }
    var noteBaseline by rememberSaveable(original?.id) { mutableStateOf<ArrayList<String>?>(null) }
    var chosenNotes by rememberSaveable(original?.id) { mutableStateOf<ArrayList<String>?>(null) }
    val linkedNoteIds = (chosenNotes ?: currentNoteIds).toSet()
    fun changeNotes(ids: Set<String>) {
        if (noteBaseline == null) noteBaseline = ArrayList(currentNoteIds)
        chosenNotes = ArrayList(ids)
    }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    var nameRequired by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val taskChoices = remember(tasks, original?.id) {
        captureTaskChoices(tasks.filter { it.task.projectId == null || it.task.projectId == original?.id })
    }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val hasChanges = name != original?.name.orEmpty() || description != original?.description.orEmpty() ||
        emoji != original?.emoji || colorHex != original?.colorHex || date != original?.endDate || startDate != original?.startDate ||
        reminder != original?.reminderTimeMillis || reminderRulesJson != original?.reminderRulesJson ||
        priority != initialPriority || templateName != original?.templateName || draftMilestones.isNotEmpty() ||
        linkedIds.toSet() != (if (original == null) setOfNotNull(initialTaskId) else initialLinks.toSet()) ||
        (chosenNotes != null && linkedNoteIds != noteBaseline.orEmpty().toSet())
    val blockDismiss by rememberUpdatedState(saving || hasChanges)
    val leave by rememberUpdatedState(newValue = {
        if (!saving) {
            if (hasChanges) {
                keyboard?.hide()
                confirmDiscard = true
            } else dismiss()
        }
    })
    val confirmSheetChange: (SheetValue) -> Boolean = remember {
        { target ->
            if (target == SheetValue.Hidden && blockDismiss) {
                leave()
                false
            } else true
        }
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirmSheetChange)
    fun submitProject() {
        if (saving || !validTimeline) return
        if (name.isBlank()) {
            nameRequired = true
            titleFocus.requestFocus()
            keyboard?.show()
            return
        }
        val selected = linkedIds.toSet()
        saving = true
        saveError = false
        scope.launch {
            try {
                val details = description.trim().ifBlank { null }
                val created = if (original == null) vm.createLinkedProject(name.trim(), details, date, selected, emoji,
                    startDate = startDate, reminderTimeMillis = reminder,
                    milestoneNames = selectedType?.milestones ?: draftMilestones.map { it.title },
                    milestoneDates = if (allowMilestones) draftMilestones.map { it.date } else emptyList(),
                    priority = priority, reminderMode = reminderMode, reminderRulesJson = reminderRulesJson,
                    noteIds = linkedNoteIds, colorHex = colorHex, templateName = selectedType?.name)
                else {
                    vm.saveProjectDetails(original.copy(name = name.trim(), description = details,
                        startDate = startDate, endDate = date, emoji = emoji, colorHex = colorHex, templateName = templateName, reminderTimeMillis = reminder,
                        reminderMode = reminderMode, priority = priority, reminderRulesJson = reminderRulesJson),
                        initialLinks.toSet(), selected, noteBaseline?.toSet() ?: linkedNoteIds, linkedNoteIds)
                    null
                }
                keyboard?.hide()
                created?.let { onCreated(it.id) }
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

    FocusCreationTitle(state, titleFocus)
    CreationTray(state, leave) {
        ThemedDatePickerHost {
            ListScheduleButton(Task(id = original?.id ?: "project-draft", taskName = name,
                dueStartDate = startDate ?: date, dueEndDate = date), LocalDate.now(), null,
                enabled = !saving, dateOnly = true, trigger = { openDate ->
            Column {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val title = if (original == null) "New project" else "Edit project"
                    TrayTitleLayout(title, icon = {
                        val preview: (@Composable () -> Unit)? = if (colorHex == null) null else ({
                            RecordIcon(emoji, ModernIcons.Project, colorHex)
                        })
                        EmojiIconButton(emoji, "Project icon", !saving, preview = preview) { emoji = it }
                    }, trailing = {
                        CaptureSaveIcon(!saving && validTimeline, if (saving) "Saving project" else "Save project", action = ::submitProject)
                    }) {
                        TrayInput(nameField, title, "Enter a project name", titleFocus, !saving, isTitle = true)
                    }
                    if (nameRequired && name.isBlank()) Text("Enter a project name.", color = RailRed)
                    TrayInput(descriptionField, "Description", "Add details", detailsFocus, !saving, isTitle = false)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOfNotNull(startDate, date).distinct().takeIf { it.isNotEmpty() }?.let { dates ->
                            QuickAddValue(dates.joinToString(" – ", transform = ::shortDate), ModernIcons.RoundedCalendar, !saving,
                                removeLabel = "Clear project dates", remove = { date = null; startDate = null }) {
                                keyboard?.hide()
                                openDate()
                            }
                        }
                        nextReminder?.let { at ->
                            QuickAddValue(if (reminders.size > 1) "${reminders.size} reminders"
                                else taskDetailTimestamp(at, LocalUse24HourTime.current), reminderModeIcon(nextMode), !saving,
                                removeLabel = "Clear project reminders", remove = { reminder = null; reminderRulesJson = "[]" }) {
                                keyboard?.hide()
                                pickingReminder = true
                            }
                        }
                        QuickAddValue(priority, ModernIcons.Flag, !saving, tint = taskPriorityColor(priority)) {
                            priorityMenu = true
                        }
                        selectedType?.let { type ->
                            QuickAddValue(type.name, ModernIcons.ProjectTemplate, !saving,
                                colorHex = type.colorHex, emoji = type.emoji,
                                removeLabel = "Clear project template", remove = { if (emoji == selectedType?.emoji) emoji = null; templateName = null }) {
                                typeMenu = true
                            }
                        }
                        if (allowMilestones) draftMilestones.forEachIndexed { index, milestone ->
                            val label = milestone.title + (milestone.date?.let { " · ${shortDate(it)}" } ?: "")
                            QuickAddValue(label, ModernIcons.MilestonePin, !saving,
                                tint = if (index == invalidDraft) RailRed else Color.Unspecified,
                                removeLabel = "Remove milestone ${milestone.title}",
                                remove = { draftMilestones = draftMilestones.toMutableList().apply { removeAt(index) } }) {
                                keyboard?.hide()
                                editingMilestone = index
                            }
                        }
                        taskChoices.filter { it.id in linkedIds }.forEach { task ->
                            QuickAddValue(task.label, ModernIcons.RoundedTasks, !saving, emoji = task.emoji,
                                removeLabel = "Unlink task", remove = { linkedIds = ArrayList(linkedIds - task.id) }) {
                                keyboard?.hide()
                                choosingTasks = true
                            }
                        }
                        noteChoices.filter { it.id in linkedNoteIds }.forEach { note ->
                            QuickAddValue(note.label, if (note.locked) ModernIcons.Lock else ModernIcons.RoundedNote,
                                !saving, emoji = note.emoji, colorHex = note.colorHex, removeLabel = "Unlink note",
                                remove = { changeNotes(linkedNoteIds - note.id) }) {
                                keyboard?.hide()
                                choosingNotes = true
                            }
                        }
                    }
                    when {
                        invalidDraft >= 0 -> HapticTextButton(onClick = {
                            keyboard?.hide()
                            editingMilestone = invalidDraft
                        }) {
                            Text("Edit “${draftMilestones[invalidDraft].title}” to fit the project dates.", color = RailRed)
                        }
                        invalidExisting != null -> Text(
                            "Choose dates that include “${invalidExisting.title}” or change its date in project details first.",
                            color = RailRed
                        )
                        selectedType != null && draftMilestones.isNotEmpty() ->
                            BodyCaption("Only template milestones will be saved. Clear the template to return to your milestones.")
                    }
                    if (saveError) Text("Couldn’t save the project. Check your task and note selections and try again.", color = RailRed)
                }
                HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                        HapticIconButton(enabled = !saving, onClick = {
                            keyboard?.hide()
                            openDate()
                        }) {
                            CaptureToolbarIcon(ModernIcons.RoundedCalendar, "Project dates", date != null || startDate != null)
                        }
                        HapticIconButton(enabled = !saving, onClick = { keyboard?.hide(); pickingReminder = true }) {
                            CaptureToolbarIcon(reminderModeIcon(nextMode), "Project reminders", nextReminder != null)
                        }
                        Box {
                            HapticIconButton(enabled = !saving, onClick = { priorityMenu = true }) {
                                CaptureToolbarIcon(ModernIcons.Flag, "Project priority", true)
                            }
                            if (priorityMenu) AboveCaptureMenu(dismiss = { priorityMenu = false }) {
                                PriorityOptions(priority) { priority = it; priorityMenu = false }
                            }
                        }
                        Box {
                            HapticIconButton(enabled = !saving, onClick = { typeMenu = true }) {
                                CaptureToolbarIcon(ModernIcons.ProjectTemplate, "Project template", templateName != null)
                            }
                            if (typeMenu) AboveCaptureMenu(dismiss = { typeMenu = false }) {
                                types.forEach { type ->
                                    HapticDropdownMenuItem(text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            RecordIcon(type.emoji, ModernIcons.ProjectTemplate, type.colorHex, size = 24.dp)
                                            Text(type.name, color = Ink)
                                        }
                                    },
                                        onClick = {
                                            if (emoji == null || emoji == selectedType?.emoji) emoji = type.emoji
                                            templateName = type.name
                                            typeMenu = false
                                        })
                                }
                            }
                        }
                        if (allowMilestones) HapticIconButton(enabled = !saving, onClick = {
                            keyboard?.hide()
                            editingMilestone = draftMilestones.size
                        }) {
                            CaptureToolbarIcon(ModernIcons.MilestonePin, "Add milestone", draftMilestones.isNotEmpty())
                        }
                        CaptureLinkButton(CaptureLink.TASK, linkedIds.isNotEmpty(), !saving) { keyboard?.hide(); choosingTasks = true }
                        CaptureLinkButton(CaptureLink.NOTE, linkedNoteIds.isNotEmpty(), !saving && notesFeed.loaded) {
                            keyboard?.hide()
                            choosingNotes = true
                        }
                    }
                }
            }
            }) { from, through, _, _, _ ->
                reminderRulesJson = shiftReminderRules(reminderRulesJson, startDate ?: date, from.toString(), through.toString())
                startDate = from.toString()
                date = through.toString()
            }
            if (allowMilestones) editingMilestone?.let { index ->
                val existing = draftMilestones.getOrNull(index)
                MilestoneEditorDialog(
                    existing?.title.orEmpty(), existing?.date, startDate, date,
                    existing != null, { editingMilestone = null }
                ) { title, target ->
                    val draft = DraftMilestone(title.trim(), target)
                    draftMilestones = draftMilestones.toMutableList().apply {
                        if (existing == null) add(draft) else this[index] = draft
                    }
                    editingMilestone = null
                }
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
        hint = if (original == null) "Tasks without a project" else "Select unassigned tasks to add them. Uncheck to unlink.",
        creationViewModel = vm) {
        linkedIds = ArrayList(it)
        choosingTasks = false
    }
    if (choosingNotes) CaptureLinkPicker(CaptureLink.NOTE, noteChoices, linkedNoteIds,
        dismiss = { choosingNotes = false }, title = if (original == null) "Add notes" else "Project notes",
        hint = "Choose notes that aren’t linked to another project.", creationViewModel = vm) {
        changeNotes(it)
        choosingNotes = false
    }
    if (confirmDiscard) CaptureDiscardDialog("project", { confirmDiscard = false }, dismiss)
}

@Composable
internal fun CaptureDiscardDialog(item: String, keepEditing: () -> Unit, discard: () -> Unit) {
    ThreadAlertDialog(
        onDismissRequest = keepEditing,
        title = { Text("Discard draft?") },
        text = { Text("Your unsaved $item changes will be lost.") },
        dismissButton = { HapticTextButton(onClick = keepEditing) { Text("Keep editing", color = Ink) } },
        confirmButton = { HapticTextButton(onClick = discard) { Text("Discard", color = RailRed) } }
    )
}

@Composable
internal fun CaptureSave(enabled: Boolean, label: String = "Save", action: () -> Unit) {
    HapticTextButton(primary = true, enabled = enabled, onClick = action) {
        Text(label, color = if (!enabled) Muted else if (LocalHomeGlass.current) ActionLabel else Accent, fontFamily = PrimaryFontFamily)
    }
}

@Composable
internal fun CaptureSaveIcon(enabled: Boolean, label: String, ready: Boolean = true, action: () -> Unit) {
    Box(
        Modifier.size(StandardTouchTarget)
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(enabled = enabled, role = Role.Button, onClick = action),
        contentAlignment = Alignment.Center
    ) {
        GlassIconFace(enabled && ready) {
            Icon(ModernIcons.Save, label, tint = if (enabled && ready) PrimaryControlTint else Muted,
                modifier = Modifier.size(24.dp))
        }
    }
}
