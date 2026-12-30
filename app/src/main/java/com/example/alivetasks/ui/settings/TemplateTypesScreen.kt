package com.example.alivetasks.ui.settings

import androidx.activity.compose.BackHandler
import android.widget.Toast
import com.example.alivetasks.data.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAdd
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionEmptyState
import com.example.alivetasks.ui.library.CollectionOverview
import com.example.alivetasks.ui.library.TaskViewMenuOption
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import com.example.alivetasks.ui.navigation.PageTitleTopPadding
import com.example.alivetasks.ui.navigation.FloatingViewDock
import com.example.alivetasks.ui.navigation.FloatingViewTab
import com.example.alivetasks.ui.navigation.LibraryBack
import com.example.alivetasks.ui.projects.ProjectTypeEditor
import com.example.alivetasks.ui.projects.loadProjectTypes
import com.example.alivetasks.ui.projects.saveProjectTypes
import com.example.alivetasks.ui.search.ThreadSearchMatch

internal enum class TemplatePage(val title: String, val itemLabel: String) {
    PROJECT("Project templates", "Project template"),
    NOTE("Note templates", "Note template");

    val icon get() = if (this == PROJECT) ModernIcons.ProjectTemplate else ModernIcons.NoteTemplate
    val addLabel get() = "Add ${itemLabel.lowercase()}"
}

internal data class TemplateRow(val name: String, val colorHex: String?, val emoji: String?, val detail: String?)

@Composable
internal fun TemplateTypesScreen(initialPage: TemplatePage, onBack: () -> Unit) {
    val context = LocalContext.current
    var projectTypes by remember(context) { mutableStateOf(loadProjectTypes(context)) }
    var noteTypes by remember(context) { mutableStateOf(loadNoteTypes(context)) }
    var page by rememberSaveable(initialPage) { mutableStateOf(initialPage) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val projectScroll = rememberLazyListState()
    val noteScroll = rememberLazyListState()
    val resultsScroll = rememberLazyListState()
    val scroll = if (page == TemplatePage.PROJECT) projectScroll else noteScroll
    val swipeHandle = remember { SwipePageHandle() }
    val tabs = remember {
        listOf(
            FloatingViewTab(TemplatePage.PROJECT.name, TemplatePage.PROJECT.title,
                ModernIcons.ProjectTemplate, ModernIcons.FolderFilled),
            FloatingViewTab(TemplatePage.NOTE.name, TemplatePage.NOTE.title,
                ModernIcons.NoteTemplate, ModernIcons.NoteTemplateFilled)
        )
    }
    val projectRows = remember(projectTypes) {
        projectTypes.map { type ->
            val count = type.milestones.size
            TemplateRow(type.name, type.colorHex, type.emoji, when (count) {
                0 -> null
                1 -> "1 milestone"
                else -> "$count milestones"
            })
        }
    }
    val noteRows = remember(noteTypes) {
        noteTypes.map { type ->
            TemplateRow(type.name, type.colorHex, type.emoji, "Includes starter details".takeIf { type.starterDetails.isNotBlank() })
        }
    }
    val scope = rememberCoroutineScope()
    var updating by remember { mutableStateOf(false) }
    fun updateTemplates(action: suspend () -> Unit) {
        if (updating) return
        updating = true
        scope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Toast.makeText(context, "Could not update the template", Toast.LENGTH_SHORT).show()
            } finally {
                updating = false
            }
        }
    }
    val rows = if (page == TemplatePage.PROJECT) projectRows else noteRows

    editing?.let { index ->
        val closeEditor = { if (!updating) editing = null }
        if (page == TemplatePage.PROJECT) {
            val previous = projectTypes.getOrNull(index)
            ProjectTypeEditor(previous, projectTypes.filterIndexed { item, _ -> item != index }.map { it.name },
                onBack = closeEditor) { updated ->
                updateTemplates {
                    if (previous != null) {
                        AppDatabase.getDatabase(context).projectDao().updateTemplateAppearance(
                            previous.name, updated.name, updated.colorHex, previous.emoji, updated.emoji)
                    }
                    projectTypes = projectTypes.toMutableList().apply {
                        if (index == size) add(updated) else this[index] = updated
                    }
                    saveProjectTypes(context, projectTypes)
                    editing = null
                }
            }
        } else {
            val previous = noteTypes.getOrNull(index)
            NoteTypeEditor(previous, noteTypes.filterIndexed { item, _ -> item != index }.map { it.name },
                onBack = closeEditor) { updated ->
                updateTemplates {
                    if (previous != null) {
                        AppDatabase.getDatabase(context).noteDao().updateTemplateAppearance(
                            previous.name, updated.name, updated.colorHex, previous.emoji, updated.emoji)
                    }
                    noteTypes = noteTypes.toMutableList().apply {
                        if (index == size) add(updated) else this[index] = updated
                    }
                    saveNoteTypes(context, noteTypes)
                    editing = null
                }
            }
        }
        return
    }

    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        SwipePages(
            page = page,
            neighbor = { step -> TemplatePage.entries.getOrNull(page.ordinal + step) },
            onPage = { page = it },
            modifier = Modifier.fillMaxSize(),
            enabled = !expanded && deleting == null,
            handle = swipeHandle
        ) { visiblePage, active ->
            val visibleRows = if (visiblePage == TemplatePage.PROJECT) projectRows else noteRows
            LazyColumn(
                modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                state = if (visiblePage == TemplatePage.PROJECT) projectScroll else noteScroll,
                contentPadding = PaddingValues(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "collection-header") {
                    LibraryBack("← SETTINGS", onBack)
                    Spacer(Modifier.height(PageTitleTopPadding))
                    CollectionOverview(visiblePage.title, visibleRows.size, emptyList(), totalLabel = "TOTAL")
                }
                if (visibleRows.isEmpty()) item {
                    CollectionEmptyState("No ${visiblePage.title.lowercase()} yet.", visiblePage.addLabel,
                        actionIcon = visiblePage.icon,
                        detail = if (visiblePage == TemplatePage.PROJECT) "Create a template for milestones in new projects."
                        else "Create a template for starter details in new notes.") {
                        if (active) editing = 0
                    }
                }
                itemsIndexed(visibleRows) { index, row ->
                    TemplateTypeRow(
                        type = visiblePage,
                        row = row,
                        edit = { if (active) editing = index },
                        delete = { if (active) deleting = index }
                    )
                }
            }
        }
        if (!expanded) {
            FloatingViewDock(tabs, page.name, scrollState = scroll, swipeHandle = swipeHandle,
                modifier = Modifier.zIndex(1f)) { page = TemplatePage.valueOf(it) }
        }
        FloatingQuickAdd(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            onQuickAdd = {},
            showHabits = false,
            searchMatches = { input ->
                val term = input.trim()
                if (term.isEmpty()) emptyList()
                else rows.mapIndexedNotNull { index, row ->
                    if (row.name.contains(term, ignoreCase = true)) {
                        ThreadSearchMatch(row.name, page.itemLabel, index.toString(), colorHex = row.colorHex, emoji = row.emoji)
                    } else null
                }
            },
            query = query,
            onQueryChange = { query = it },
            resultsScroll = resultsScroll,
            notesLoaded = true,
            onSearchResult = { destination ->
                destination.toIntOrNull()?.takeIf { it in rows.indices }?.let { index ->
                    query = null
                    expanded = false
                    scroll.requestScrollToItem(index + 1)
                }
            },
            modifier = Modifier.fillMaxSize(),
            quickActions = listOf(FloatingQuickAddAction(page.name, page.addLabel, page.icon)),
            onQuickAction = { editing = rows.size }
        )
    }

    deleting?.let { index ->
        rows.getOrNull(index)?.let { row ->
            ThreadAlertDialog(
                onDismissRequest = { if (!updating) deleting = null },
                title = { Text("Delete ${page.itemLabel.lowercase()}?") },
                text = { Text(row.name) },
                dismissButton = { HapticTextButton(onClick = { if (!updating) deleting = null }) { Text("Cancel") } },
                confirmButton = {
                    HapticTextButton(onClick = {
                        updateTemplates {
                            if (page == TemplatePage.PROJECT) {
                                AppDatabase.getDatabase(context).projectDao()
                                    .updateTemplateAppearance(row.name, null, null, row.emoji, null)
                                projectTypes = projectTypes.filterIndexed { item, _ -> item != index }
                                saveProjectTypes(context, projectTypes)
                            } else {
                                AppDatabase.getDatabase(context).noteDao()
                                    .updateTemplateAppearance(row.name, null, null, row.emoji, null)
                                noteTypes = noteTypes.filterIndexed { item, _ -> item != index }
                                saveNoteTypes(context, noteTypes)
                            }
                            deleting = null
                        }
                    }) { Text("Delete") }
                }
            )
        }
    }
}

@Composable
internal fun TemplateTypeRow(type: TemplatePage, row: TemplateRow, edit: () -> Unit, delete: () -> Unit) {
    ThreadGlassPanel(16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(onClick = edit),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecordIcon(row.emoji, type.icon, row.colorHex, size = 24.dp)
                    Text(row.name, color = Ink, fontFamily = PrimaryFontFamily)
                }
                row.detail?.let { BodyCaption(it, Modifier.padding(start = 32.dp)) }
            }
            DetailOptionsMenu("${type.itemLabel} options", compact = true) { dismiss ->
                TaskViewMenuOption("Edit", icon = ModernIcons.PenNib) { dismiss(); edit() }
                TaskViewMenuOption("Delete", icon = ModernIcons.Trash) { dismiss(); delete() }
            }
        }
    }
}
