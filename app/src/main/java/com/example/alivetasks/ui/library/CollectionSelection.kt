package com.example.alivetasks.ui.library

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.CollectionBatchAction
import com.example.alivetasks.data.model.CollectionBatchAction.*

internal class CollectionSelection {
    var active by mutableStateOf(false)
        private set
    var ids by mutableStateOf(emptySet<String>())
        private set
    var busy by mutableStateOf(false)

    fun start() { active = true }

    fun toggle(id: String) {
        if (busy) return
        active = true
        ids = if (id in ids) ids - id else ids + id
    }

    fun selectAllOrClear(available: Set<String>) {
        if (!busy) ids = if (ids.containsAll(available)) emptySet() else available
    }

    fun close() {
        if (busy) return
        ids = emptySet()
        active = false
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.collectionItemClick(
    id: String,
    selection: CollectionSelection,
    openLabel: String? = null,
    open: () -> Unit
): Modifier {
    val haptic = rememberAppHapticFeedback()
    val target = clip(RoundedCornerShape(HomeControlRadius))
    return if (selection.active) {
        target.semantics { toggleableState = ToggleableState(id in selection.ids) }
            .appHapticClickable(enabled = !selection.busy, role = Role.Checkbox) { selection.toggle(id) }
    } else {
        target.combinedClickable(
            role = Role.Button, onClickLabel = openLabel, onLongClickLabel = "Select item",
            onClick = { haptic(); open() },
            onLongClick = { haptic(); selection.toggle(id) }
        )
    }
}

internal val CollectionBatchAction.label: String
    get() = when (this) {
        CompleteTasks -> "Mark done"
        ReopenTasks -> "Reopen"
        ArchiveTasks, ArchiveNotes, ArchiveProjects -> "Archive"
        RestoreTasks, RestoreNotes, RestoreProjects -> "Restore"
        FavoriteNotes -> "Add to favorites"
        UnfavoriteNotes -> "Remove from favorites"
    }

internal val CollectionBatchAction.resultLabel: String
    get() = when (this) {
        CompleteTasks -> "Completed"
        ReopenTasks -> "Reopened"
        ArchiveTasks, ArchiveNotes, ArchiveProjects -> "Archived"
        RestoreTasks, RestoreNotes, RestoreProjects -> "Restored"
        FavoriteNotes -> "Added to favorites"
        UnfavoriteNotes -> "Removed from favorites"
    }

@Composable
internal fun CollectionSelectionBar(
    selection: CollectionSelection,
    available: Set<String>,
    actions: Map<CollectionBatchAction, Set<String>>,
    onAction: (CollectionBatchAction, Set<String>) -> Unit
) {
    val count = selection.ids.count { it in available }
    var menu by remember { mutableStateOf(false) }
    var archive by remember { mutableStateOf<Pair<CollectionBatchAction, Set<String>>?>(null) }
    val shape = RoundedCornerShape(HomeControlRadius)
    GlassOverlayContent {
        Row(
            Modifier.fillMaxWidth().clip(shape).threadGlassOverlay(HomeControlRadius, Paper)
                .then(if (LocalHomeGlass.current) Modifier else Modifier.background(Tile))
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HapticIconButton(onClick = selection::close, enabled = !selection.busy) {
                androidx.compose.material3.Icon(ModernIcons.Close, "Exit selection", tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text(if (selection.busy) "Updating…" else "$count selected", color = Ink,
                    fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            HapticTextButton(
                enabled = available.isNotEmpty() && !selection.busy,
                onClick = { selection.selectAllOrClear(available) }
            ) {
                Text(if (count > 0 && count == available.size) "Clear" else "Select all", color = Ink, fontSize = 11.sp)
            }
            Box {
                HapticTextButton(
                    enabled = actions.isNotEmpty() && !selection.busy,
                    onClick = { menu = true }
                ) {
                    Text("Actions", color = if (actions.isNotEmpty() && !selection.busy) Ink else Muted, fontSize = 11.sp)
                    androidx.compose.material3.Icon(ModernIcons.ChevronDown, null, tint = Muted, modifier = Modifier.size(16.dp))
                }
                ThreadDropdownMenu(menu, { menu = false }, containerColor = Tile, radius = HomeControlRadius) {
                    actions.forEach { (action, ids) ->
                        DropdownMenuItem(
                            text = { Text("${action.label} (${ids.size})", color = Ink) },
                            modifier = Modifier.clip(shape),
                            onClick = {
                                menu = false
                                if (action in setOf(ArchiveTasks, ArchiveNotes, ArchiveProjects)) archive = action to ids
                                else onAction(action, ids)
                            }
                        )
                    }
                }
            }
        }
    }
    archive?.let { (action, ids) ->
        val item = when (action) {
            ArchiveTasks -> "task"
            ArchiveNotes -> "note"
            else -> "project"
        }
        val label = if (ids.size == 1) item else "${item}s"
        ThreadAlertDialog(
            title = { Text("Archive ${ids.size} $label?") },
            text = { Text("You can restore them from Archived.") },
            onDismissRequest = { archive = null },
            dismissButton = { HapticTextButton(onClick = { archive = null }) { Text("Cancel") } },
            confirmButton = {
                HapticTextButton(primary = true, onClick = {
                    archive = null
                    onAction(action, ids)
                }) { Text("Archive") }
            }
        )
    }
}

