package com.example.alivetasks.ui.notes
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.widget.HomeScreenShortcuts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.ui.text.replaceNoteBlockTarget

@Composable
private fun NoteDetailScreen(
    entry: NoteWithRelatedNames, tasks: List<TaskWithRelatedNames>, projectEmoji: String?, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, body: String, changeLock: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState, editNote: () -> Unit
) {
    val note = entry.note
    val archived = note.deletedAt != null
    val context = androidx.compose.ui.platform.LocalContext.current
    val shortcutFeedback = LocalThreadFeedback.current
    val linkedTasks = remember(tasks, note.taskId, note.taskIdsJson) {
        val ids = note.links()
        tasks.filter { it.task.id in ids }
    }
    var savingBody by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun updateBody(error: String, save: suspend () -> Boolean) {
        if (!savingBody) {
            savingBody = true
            saveError = null
            scope.launch {
                if (!save()) saveError = error
                savingBody = false
            }
        }
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Note options") { dismiss ->
                if (archived) {
                    TaskViewMenuOption("Restore note", icon = ModernIcons.Restore) { dismiss(); vm.restoreNote(note.id) }
                } else {
                    TaskViewMenuOption(if (note.isPinned) "Remove favorite" else "Add favorite", icon = ModernIcons.Favorite) {
                        dismiss()
                        vm.toggleNotePinned(note.id, !note.isPinned)
                    }
                    TaskViewMenuOption(if (note.isEncrypted) "Remove note lock" else "Lock note",
                        icon = if (note.isEncrypted) ModernIcons.LockOpen else ModernIcons.Lock) {
                        dismiss()
                        changeLock()
                    }
                    if (HomeScreenShortcuts.isSupported(context)) {
                        TaskViewMenuOption("Add to home screen", icon = ModernIcons.RoundedHome) {
                            dismiss()
                            if (!HomeScreenShortcuts.pin(context, note)) shortcutFeedback("Could not add shortcut")
                        }
                    }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                    TaskViewMenuOption("Archive note", icon = ModernIcons.Archive) { dismiss(); vm.deleteNote(note.id); back() }
                }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore note", icon = ModernIcons.Restore) { vm.restoreNote(note.id) }
        else DetailEditAction("Edit note", edit = editNote)
    }) {
        item {
            DetailCard {
                DetailRecordHeader(
                    if (archived) "ARCHIVED NOTE" else "NOTE",
                    note.title.ifBlank { "Untitled" }, note.emoji, ModernIcons.RoundedNote, note.colorHex,
                    metadata = { note.typeName?.let { BodyCaption(it) } }
                )
                if (archived) NoteBlocks(body, detailed = true)
                else {
                    NoteBlocks(
                        body, detailed = true, onEdit = editNote,
                        replaceTarget = { block, replacement ->
                            updateBody("Could not update the attachment or link. Try editing the note.") {
                                val updated = replaceNoteBlockTarget(body, block, replacement)
                                updated != null && persistNoteBody(vm, note, updated)
                            }
                        },
                        replaceImages = !note.isEncrypted
                    ) { lineIndex ->
                        updateBody("Could not update the checklist.") { persistNoteChecklist(vm, note, body, lineIndex) }
                    }
                    saveError?.let { Text(it, color = RailRed) }
                }
                val labels = listOfNotNull(
                    "Favorite".takeIf { note.isPinned }, "Locked".takeIf { note.isEncrypted }
                )
                if (labels.isNotEmpty()) BodyCaption(labels.joinToString(" · "))
            }
        }
        item {
            val projectName = entry.projectName.takeIf { note.projectId != null }
            val projectTasks = if (projectName == null) emptyList() else linkedTasks.filter { it.task.projectId == note.projectId }
            val otherTasks = linkedTasks - projectTasks.toSet()
            if (projectName != null || otherTasks.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Caption("LINKED ITEMS")
                Spacer(Modifier.height(8.dp))
                DetailCard {
                    if (projectName != null) {
                        DetailProperty("Project", projectName,
                            iconColorHex = entry.projectColor,
                            leadingIcon = ModernIcons.Project, leadingEmoji = projectEmoji) {
                            visit("Project/${note.projectId}")
                        }
                    }
                    projectTasks.forEach { linked ->
                        DetailProperty("Task", linked.task.taskName,
                            leadingIcon = ModernIcons.RoundedTasks, leadingEmoji = linked.task.emoji) {
                            visit("Task/${linked.task.id}")
                        }
                    }
                    if (projectName != null && otherTasks.isNotEmpty()) TasksDivider()
                    otherTasks.forEachIndexed { index, linked ->
                        if (index > 0) TasksDivider()
                        DetailProperty("Task", linked.task.taskName,
                            leadingIcon = ModernIcons.RoundedTasks, leadingEmoji = linked.task.emoji) {
                            visit("Task/${linked.task.id}")
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Caption("ACTIVITY")
            Spacer(Modifier.height(8.dp))
            ThreadGlassPanel(16.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    DetailDates(note.createdTime, note.lastEditedTime)
                }
            }
        }
    }
}

@Composable
internal fun NoteDetailPage(
    note: NoteWithRelatedNames, tasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, access: NoteAccess,
    scroll: LazyListState, feedback: SnackbarHostState
) {
    val id = note.note.id
    val memory: NoteDraftMemory = androidx.lifecycle.viewmodel.compose.viewModel(key = "edit-note")
    var editing by remember(id) {
        mutableStateOf(note.note.deletedAt == null && memory.draft?.original?.id == id)
    }
    LaunchedEffect(id, note.note.deletedAt) {
        if (note.note.deletedAt != null) editing = false
        else if (!editing && memory.hasDraft(id)) editing = true
    }
    val locked = note.note.isEncrypted && access.unlockedId != id
    Column(if (locked) Modifier.fillMaxSize().statusBarsPadding().padding(24.dp) else Modifier.fillMaxSize()) {
        NoteVaultGate(note.note, access, vm, back, hasDraft = editing) { body, changeLock ->
            val projectEmoji = projects.firstOrNull { it.project.id == note.note.projectId }?.project?.emoji
            NoteDetailScreen(note, tasks, projectEmoji, vm, visit, back, body, changeLock, scroll, feedback) { editing = true }
            if (editing) NoteDraftScreen(note.note, body, note.note.projectId, projects, tasks, vm,
                back = { editing = false }, memory = memory)
        }
    }
}
