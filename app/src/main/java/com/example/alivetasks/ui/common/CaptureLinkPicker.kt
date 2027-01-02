package com.example.alivetasks.ui.common

import com.example.alivetasks.ui.navigation.LibraryBack
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.ui.notes.NoteDraftScreen
import com.example.alivetasks.ui.tasks.TaskCaptureSheet
import java.time.LocalDate
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionEmptyState

internal enum class CaptureLink(val label: String, val plural: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    TASK("task", "tasks", ModernIcons.RoundedTasks),
    PROJECT("project", "projects", ModernIcons.Project),
    BOOK("book", "books", ModernIcons.RoundedBook),
    NOTE("note", "notes", ModernIcons.RoundedNote),
    GROUP("secret group", "secret groups", ModernIcons.RoundedGroup)
}

internal data class CaptureChoice(
    val id: String, val label: String, val context: String? = null,
    val emoji: String? = null, val locked: Boolean = false, val colorHex: String? = null,
    val contextColorHex: String? = null,
    val contextEmoji: String? = null
)

internal fun captureTaskChoices(tasks: List<TaskWithRelatedNames>, unassignedOnly: Boolean = false) =
    tasks.filter { it.task.deletedAt == null && (!unassignedOnly || it.task.projectId == null) }
        .map { CaptureChoice(it.task.id, it.task.taskName, it.projectName, it.task.emoji, contextColorHex = it.projectColor, contextEmoji = it.projectEmoji) }

internal fun captureProjectChoices(projects: List<ProjectWithStats>, selectedId: String?) =
    projects.filter { it.project.deletedAt == null && (it.project.archivedAt == null || it.project.id == selectedId) }
        .map { CaptureChoice(it.project.id, it.project.name, emoji = it.project.emoji, colorHex = it.project.colorHex) }

internal fun captureNoteChoices(notes: List<NoteWithRelatedNames>) =
    notes.filter { it.note.deletedAt == null }.map { entry ->
        val note = entry.note
        CaptureChoice(note.id, if (note.isEncrypted) "Locked note" else note.title.ifBlank { "Untitled note" },
            entry.projectName, note.emoji.takeUnless { note.isEncrypted }, locked = note.isEncrypted,
            colorHex = note.colorHex.takeUnless { note.isEncrypted }, contextColorHex = entry.projectColor, contextEmoji = entry.projectEmoji)
    }

@Composable
internal fun CaptureLinkButton(type: CaptureLink, selected: Boolean, enabled: Boolean, open: () -> Unit) {
    HapticIconButton(enabled = enabled, onClick = open) {
        CaptureToolbarIcon(type.icon, "Link ${if (type == CaptureLink.TASK) type.plural else type.label}", selected)
    }
}

@Composable
internal fun CaptureToolbarIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean
) {
    val glass = LocalHomeGlass.current
    val selectedFill = Accent.copy(alpha = if (glass) .22f else .14f)
    // The selected fill and the glass below it must share the exact same bounds and corners.
    val face = if (glass) Modifier.fillMaxSize() else Modifier.size(32.dp)
    val shape = if (glass) GlassIconShape else RoundedCornerShape(HomeControlRadius)
    Box(
        face.background(if (selected) selectedFill else Color.Transparent, shape)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = if (selected) supportingAccent(selectedFill.compositeOver(Paper)) else Muted,
            modifier = Modifier.size(19.dp))
    }
}

internal class CaptureLinkedGroup(
    val type: CaptureLink,
    choices: List<CaptureChoice>,
    ids: Set<String>,
    val open: () -> Unit
) {
    val linked = choices.filter { it.id in ids }
}

@Composable
internal fun CaptureLinkedItems(
    vararg groups: CaptureLinkedGroup, enabled: Boolean,
    extraPill: (@Composable () -> Unit)? = null
) {
    if (extraPill == null && groups.all { it.linked.isEmpty() }) return
    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (extraPill != null) item(key = "extra-pill") { extraPill() }
        groups.forEach { group ->
            items(group.linked, key = { "${group.type.name}:${it.id}" }) { item ->
                ThreadGlassPanel(10.dp, Modifier.appHapticClickable(enabled = enabled, onClick = group.open)) {
                    Row(Modifier.widthIn(max = 230.dp).heightIn(min = 36.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CaptureChoiceIcon(item, group.type.icon, size = 16.dp)
                        Text(item.label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CaptureLinkPicker(
    type: CaptureLink, choices: List<CaptureChoice>, selectedIds: Set<String>, dismiss: () -> Unit,
    clearLabel: String? = null, hint: String? = null, emptyMessage: String? = null,
    title: String? = null,
    addAction: Pair<String, () -> Unit>? = null,
    singleSelection: Boolean = clearLabel != null,
    choicesOpenScreen: Boolean = false,
    creationViewModel: MainViewModel? = null,
    newTaskProjectId: String? = null,
    selectionWarning: ((String) -> String?)? = null,
    choiceIcon: (@Composable (CaptureChoice) -> Unit)? = null,
    apply: (Set<String>) -> Unit
) {
    val multiple = !singleSelection
    var creating by rememberSaveable(type) { mutableStateOf(false) }
    var query by rememberSaveable(type) { mutableStateOf("") }
    var selection by rememberSaveable(type) { mutableStateOf(ArrayList(selectedIds)) }
    fun toggle(id: String) {
        selection = ArrayList(selection).apply {
            if (!remove(id)) add(id)
        }
    }
    val results = remember(choices, query) {
        val term = query.trim()
        choices.filter { it.label.contains(term, true) || it.context?.contains(term, true) == true }
    }
    val canCreate = creationViewModel != null && type != CaptureLink.BOOK && type != CaptureLink.GROUP
    val create = addAction ?: if (canCreate) ("New ${type.label}" to { creating = true }) else null
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val dark = LocalDarkAppearance.current
        LaunchedEffect(view, dark) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
        }
        ThreadFullscreenOverlay(popup = true) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryBack("← BACK", dismiss)
                OverlayTitle(title ?: "Link ${if (multiple) type.plural else type.label}")
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Search ${type.plural}") }, shape = RoundedCornerShape(12.dp))
                hint?.let { BodyCaption(it) }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (choices.isNotEmpty() && create != null) item {
                        CaptureChoiceRow(create.first, null, false, type.icon, opensScreen = true, choose = create.second)
                    }
                    if (clearLabel != null) item {
                        CaptureChoiceRow(clearLabel, null, selectedIds.isEmpty(), ModernIcons.CircledClose) { apply(emptySet()) }
                    }
                    items(results, key = { it.id }) { choice ->
                        val selected = choice.id in (if (multiple) selection else selectedIds)
                        CaptureChoiceRow(choice.label, choice.context,
                            selected, type.icon,
                            choice = choice, opensScreen = choicesOpenScreen, checkbox = multiple,
                            warning = if (selected) selectionWarning?.invoke(choice.id) else null,
                            leading = if (choiceIcon != null) { { choiceIcon(choice) } } else null) {
                            if (multiple) toggle(choice.id) else apply(setOf(choice.id))
                        }
                    }
                    if (results.isEmpty()) item {
                        if (choices.isEmpty()) {
                            CollectionEmptyState(emptyMessage ?: "No ${type.plural} available.",
                                actionLabel = create?.first, actionIcon = type.icon,
                                detail = if (create != null) "Create a ${type.label} to link it here."
                                    else "There’s nothing available to link from this list.") { create?.second?.invoke() }
                        } else {
                            CollectionEmptyState("No matching ${type.plural}.", "Clear search",
                                actionIcon = ModernIcons.CircledClose, detail = "Try a different name or clear the search.") {
                                query = ""
                            }
                        }
                    }
                }
                if (multiple) {
                    HorizontalDivider(color = FBorder)
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Caption("${selection.size} selected", Modifier.weight(1f))
                        CaptureSave(true, "Done") {
                            val available = choices.mapTo(hashSetOf()) { it.id }
                            apply(selection.filterTo(linkedSetOf()) { it in available })
                        }
                    }
                }
            }
        }
    }
    if (creating && creationViewModel != null) {
        CreatePickerItem(type, creationViewModel, newTaskProjectId, dismiss = { creating = false }) { id ->
            creating = false
            apply(if (multiple) selection.toSet() + id else setOf(id))
        }
    }
}

@Composable
private fun CreatePickerItem(
    type: CaptureLink,
    vm: MainViewModel,
    taskProjectId: String?,
    dismiss: () -> Unit,
    onCreated: (String) -> Unit
) {
    when (type) {
        CaptureLink.TASK -> {
            val projects by vm.projectsWithStats.collectAsStateWithLifecycle()
            val notes by vm.notesFeed.collectAsStateWithLifecycle()
            TaskCaptureSheet(
                selectedDay = LocalDate.now(), original = null, initialDate = null, initialEndDate = null,
                initialProjectId = taskProjectId, projects = projects.orEmpty(), notes = notes.notes, viewModel = vm,
                onSaved = { dismiss() }, dismiss = dismiss, onCreated = onCreated
            )
        }
        CaptureLink.PROJECT -> {
            val tasks by vm.allTasks.collectAsStateWithLifecycle()
            ProjectCaptureSheet(vm, tasks, dismiss = dismiss, onCreated = onCreated)
        }
        CaptureLink.NOTE -> {
            val projects by vm.projectsWithStats.collectAsStateWithLifecycle()
            val tasks by vm.allTasks.collectAsStateWithLifecycle()
            NoteDraftScreen(null, "", null, projects.orEmpty(), tasks, vm, back = dismiss, onCreated = onCreated)
        }
        CaptureLink.BOOK, CaptureLink.GROUP -> Unit
    }
}

@Composable
internal fun CaptureChoiceRow(
    label: String, context: String?, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector,
    choice: CaptureChoice? = null, opensScreen: Boolean = false, checkbox: Boolean = false,
    warning: String? = null, leading: (@Composable () -> Unit)? = null, choose: () -> Unit
) {
    val haptic = rememberAppHapticFeedback()
    ThreadGlassPanel(14.dp, Modifier.fillMaxWidth().selectable(selected, role = if (checkbox) Role.Checkbox else Role.Button, onClick = { haptic(); choose() })) {
        Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (leading != null) leading() else CaptureChoiceIcon(choice, icon, size = 20.dp)
            Column(Modifier.weight(1f)) {
                Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
                context?.let {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (choice?.contextColorHex != null || choice?.contextEmoji != null) RecordIcon(choice?.contextEmoji, ModernIcons.Project,
                            choice?.contextColorHex, size = 16.dp)
                        Caption(it)
                    }
                }
                warning?.let { Text(it, color = RailRed, fontSize = 13.sp) }
            }
            if (checkbox) TaskCheckboxMark(selected)
            else if (selected) CompletionTick(tint = Accent)
            if (opensScreen) ListLinkArrow(Ink)
        }
    }
}

@Composable
private fun CaptureChoiceIcon(
    choice: CaptureChoice?, fallback: androidx.compose.ui.graphics.vector.ImageVector,
    size: androidx.compose.ui.unit.Dp
) {
    RecordIcon(choice?.emoji, if (choice?.locked == true) ModernIcons.Lock else fallback,
        choice?.colorHex, size = size, tint = Accent)
}

@Composable
internal fun QuickAddValue(
    label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean,
    tint: Color = Color.Unspecified, removeLabel: String? = null, remove: (() -> Unit)? = null,
    emoji: String? = null, colorHex: String? = null,
    open: () -> Unit
) {
    val fill = secondaryValueFill()
    val labelColor = if (enabled && fill != null) supportingAccent(fill) else Ink
    ThreadGlassPanel(HomeControlRadius, tint = fill) {
        Row(
            Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.heightIn(min = ControlPillHeight)
                    .appHapticClickable(enabled = enabled, onClick = open)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val color = if (tint == Color.Unspecified) labelColor else tint
                RecordIcon(emoji, icon, colorHex, size = 14.dp, tint = color)
                Text(label, color = labelColor, fontFamily = PrimaryFontFamily, fontSize = 11.sp, maxLines = 1)
            }
            if (remove != null) {
                HapticIconButton(enabled = enabled, onClick = remove, modifier = Modifier.size(34.dp), showGlassFace = false) {
                    Icon(ModernIcons.Close, removeLabel, tint = Muted, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
