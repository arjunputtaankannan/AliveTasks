package com.example.alivetasks.ui.common

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons

internal enum class CaptureLink(val label: String, val plural: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    TASK("task", "tasks", ModernIcons.RoundedTasks),
    PROJECT("project", "projects", ModernIcons.RoundedFolder),
    BOOK("book", "books", ModernIcons.RoundedBook),
    NOTE("note", "notes", ModernIcons.RoundedNote)
}

internal data class CaptureChoice(val id: String, val label: String, val context: String? = null)

internal fun captureTaskChoices(tasks: List<TaskWithRelatedNames>, unassignedOnly: Boolean = false) =
    tasks.filter { it.task.deletedAt == null && (!unassignedOnly || it.task.projectId == null) }
        .map { CaptureChoice(it.task.id, it.task.taskName, it.projectName) }

internal fun captureProjectChoices(projects: List<ProjectWithStats>, selectedId: String?) =
    projects.filter { it.project.deletedAt == null && (it.project.archivedAt == null || it.project.id == selectedId) }
        .map { CaptureChoice(it.project.id, it.project.name) }

internal fun captureNoteChoices(notes: List<NoteWithRelatedNames>) =
    notes.filter { it.note.deletedAt == null }.map {
        CaptureChoice(it.note.id, if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled note" }, it.projectName)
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
    Box(
        Modifier.size(32.dp).background(if (selected) ActionFill else Color.Transparent, RoundedCornerShape(HomeControlRadius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = if (selected) ActionLabel else Muted, modifier = Modifier.size(19.dp))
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
internal fun CaptureLinkedItems(vararg groups: CaptureLinkedGroup, enabled: Boolean) {
    if (groups.all { it.linked.isEmpty() }) return
    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        groups.forEach { group ->
            items(group.linked, key = { "${group.type.name}:${it.id}" }) { item ->
                ThreadGlassPanel(10.dp, Modifier.appHapticClickable(enabled = enabled, onClick = group.open)) {
                    Row(Modifier.widthIn(max = 230.dp).heightIn(min = 36.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(group.type.icon, "Linked ${group.type.label}", tint = Accent, modifier = Modifier.size(16.dp))
                        Text(item.label, color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp,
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
    outsideProject: List<CaptureChoice> = emptyList(),
    title: String? = null,
    addAction: Pair<String, () -> Unit>? = null,
    singleSelection: Boolean = clearLabel != null,
    choicesOpenScreen: Boolean = false,
    apply: (Set<String>) -> Unit
) {
    val multiple = !singleSelection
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
                .padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.height(4.dp))
                ThemedBackButton("← BACK", dismiss)
                DayThreadHeading(title ?: "Link ${if (multiple) type.plural else type.label}")
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Search ${type.plural}") }, shape = RoundedCornerShape(12.dp))
                hint?.let { BodyCaption(it) }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (addAction != null) item {
                        CaptureChoiceRow(addAction.first, null, false, type.icon, opensScreen = true, choose = addAction.second)
                    }
                    if (clearLabel != null) item {
                        CaptureChoiceRow(clearLabel, null, selectedIds.isEmpty(), Icons.Outlined.RemoveCircleOutline) { apply(emptySet()) }
                    }
                    if (outsideProject.isNotEmpty()) {
                        item { BodyCaption("Linked outside this project. Tap a task to remove its link.") }
                        items(outsideProject, key = { it.id }) { choice ->
                            CaptureChoiceRow(choice.label, choice.context ?: "No project",
                                choice.id in selection, type.icon, checkbox = true) { toggle(choice.id) }
                        }
                        if (choices.isNotEmpty()) item { Caption("Tasks in this project") }
                    }
                    items(results, key = { it.id }) { choice ->
                        CaptureChoiceRow(choice.label, choice.context,
                            if (multiple) choice.id in selection else choice.id in selectedIds, type.icon, opensScreen = choicesOpenScreen, checkbox = multiple) {
                            if (multiple) toggle(choice.id) else apply(setOf(choice.id))
                        }
                    }
                    if (results.isEmpty()) item {
                        BodyCaption(if (choices.isEmpty() && emptyMessage != null) emptyMessage else "No matching ${type.plural}.")
                    }
                }
                if (multiple) {
                    HorizontalDivider(color = FBorder)
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Caption("${selection.size} selected", Modifier.weight(1f))
                        CaptureSave(true, "Done") {
                            val available = choices.mapTo(hashSetOf()) { it.id }
                            outsideProject.mapTo(available) { it.id }
                            apply(selection.filterTo(linkedSetOf()) { it in available })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptureChoiceRow(
    label: String, context: String?, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector,
    opensScreen: Boolean = false, checkbox: Boolean = false, choose: () -> Unit
) {
    val haptic = rememberAppHapticFeedback()
    ThreadGlassPanel(14.dp, Modifier.fillMaxWidth().selectable(selected, role = if (checkbox) Role.Checkbox else Role.Button, onClick = { haptic(); choose() })) {
        Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (checkbox) TaskCheckboxMark(selected)
            else Icon(icon, null, tint = Accent, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 16.sp)
                context?.let { Caption(it) }
            }
            if (selected && !checkbox) CompletionTick(tint = Accent)
            if (opensScreen) Icon(Icons.Outlined.ArrowOutward, null, tint = Ink, modifier = Modifier.size(16.dp))
        }
    }
}
