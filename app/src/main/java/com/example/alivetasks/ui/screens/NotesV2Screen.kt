package com.example.alivetasks.ui.screens

import android.content.Intent
import android.app.Activity
import android.widget.Toast
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.screens.notes.NoteReminderScheduleDialog
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

private enum class NotesV2Page(val label: String) {
    GRID("01 · Notes grid"), LIST("02 · Notes list"), SEARCH_RESULTS("03 · Search results"), SEARCH_START("04 · Search start"),
    SELECT("05 · Multi-select"), EDITOR("06 · Note editor"), DETAIL("07 · Note detail"), TASK_PICKER("08 · Link task"),
    PROJECT_PICKER("09 · Project picker"), NOTE_MENU("10 · Note menu"), LOCK_CONFIRM("11 · Lock note"), LOCKED("12 · Locked note")
}

private sealed interface PendingVaultAction {
    data class Open(val noteId: String) : PendingVaultAction
    data class Unlock(val noteId: String) : PendingVaultAction
    data class Lock(val noteIds: Set<String>) : PendingVaultAction
    data class Delete(val notes: List<NoteWithRelatedNames>) : PendingVaultAction
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NotesV2Screen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean = false,
    onClearInitialAddNote: () -> Unit = {},
    autoFocusQuickAdd: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = NotesTokens.TextPrimary,
        onPrimary = NotesTokens.Background,
        background = NotesTokens.Background,
        onBackground = NotesTokens.TextPrimary,
        surface = NotesTokens.Surface,
        onSurface = NotesTokens.TextPrimary,
        surfaceVariant = NotesTokens.SurfaceRaised,
        onSurfaceVariant = NotesTokens.TextSecondary,
        outline = NotesTokens.TextTertiary,
        error = NotesTokens.Destructive
    )) {
        NotesV2ScreenContent(mainViewModel, projects, allTasks, initialAddNote, onClearInitialAddNote, autoFocusQuickAdd, onAutoFocusHandled, onQuickAddStateChanged)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NotesV2ScreenContent(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean,
    onClearInitialAddNote: () -> Unit,
    autoFocusQuickAdd: Boolean,
    onAutoFocusHandled: () -> Unit,
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            window.statusBarColor = NotesTokens.Background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    val clipboard = LocalClipboardManager.current
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()
    val query by mainViewModel.noteSearchQuery.collectAsStateWithLifecycle()
    val recentSearches by mainViewModel.recentNoteSearches.collectAsStateWithLifecycle()
    val panelFilters by mainViewModel.notesPanelFilters.collectAsStateWithLifecycle()
    val panelProjectFilters by mainViewModel.notesPanelProjectFilters.collectAsStateWithLifecycle()
    val savedSort by mainViewModel.notesSort.collectAsStateWithLifecycle()
    val savedNewestFirst by mainViewModel.notesNewestFirst.collectAsStateWithLifecycle()
    val savedLayout by mainViewModel.notesLayout.collectAsStateWithLifecycle()
    val savedQuickFilter by mainViewModel.notesQuickFilter.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(if (savedLayout == "LIST") NotesV2Page.LIST else NotesV2Page.GRID) }
    var noteId by remember { mutableStateOf<String?>(null) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var lockTargetIds by remember { mutableStateOf(setOf<String>()) }
    var unlockedIds by remember { mutableStateOf(setOf<String>()) }
    var activeFilter by remember { mutableStateOf(savedQuickFilter) }
    var sort by remember { mutableStateOf(savedSort) }
    var newestFirst by remember { mutableStateOf(savedNewestFirst) }
    var showSort by remember { mutableStateOf(false) }
    var showSortPicker by remember { mutableStateOf(false) }
    var showProjectPicker by remember { mutableStateOf(false) }
    var projectSearch by remember { mutableStateOf("") }
    var showNoteDetails by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showSetPin by remember { mutableStateOf(false) }
    var showUnlockPin by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    val reminderPickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis() + 60 * 60 * 1000L)
    var pendingVaultAction by remember { mutableStateOf<PendingVaultAction?>(null) }
    var pickerQuery by remember { mutableStateOf("") }
    var editorTitle by remember { mutableStateOf("") }
    var editorBody by remember { mutableStateOf("") }
    var editorDirty by remember { mutableStateOf(false) }
    var editorIsNew by remember { mutableStateOf(false) }
    var editorProjectId by remember { mutableStateOf<String?>(null) }
    var editorColorHex by remember { mutableStateOf<String?>(null) }
    var editorTaskId by remember { mutableStateOf<String?>(null) }
    var editorReminder by remember { mutableStateOf<Long?>(null) }
    var editorReminderMode by remember { mutableStateOf(ReminderManager.MODE_NOTIFICATION) }
    var pickerReturnPage by remember { mutableStateOf(NotesV2Page.DETAIL) }
    var searchLoading by remember { mutableStateOf(false) }

    val currentItem = notes.firstOrNull { it.note.id == noteId }
    val currentNote = currentItem?.note
    val advancedFilteredNotes = remember(notes, panelFilters, panelProjectFilters) {
        notes.filter { matchesNotePanelFilters(it, panelFilters, panelProjectFilters) }
    }
    val favoriteNotes = remember(advancedFilteredNotes) { advancedFilteredNotes.filter { it.note.isPinned } }
    val filtered = remember(advancedFilteredNotes, activeFilter, query, sort, newestFirst) {
        val filters = setOf(activeFilter)
        var result = advancedFilteredNotes.filter { item ->
            ("Favorites" !in filters || item.note.isPinned) &&
                (("Vault" !in filters && "Locked" !in filters) || item.note.isEncrypted) &&
                ("Reminders" !in filters || item.note.reminderTimeMillis != null)
        }
        val q = query.trim()
        if (q.length >= 2 && page == NotesV2Page.SEARCH_RESULTS) result = result.filter {
            (!it.note.isEncrypted || unlockedIds.contains(it.note.id)) &&
                (it.note.title.contains(q, true) || it.note.content.contains(q, true) || it.projectName?.contains(q, true) == true)
        }
        when (sort) {
            "Created" -> result = if (newestFirst) result.sortedByDescending { it.note.createdTime } else result.sortedBy { it.note.createdTime }
            "Title" -> result = if (newestFirst) result.sortedBy { it.note.title.lowercase() } else result.sortedByDescending { it.note.title.lowercase() }
            "Project" -> result = if (newestFirst) result.sortedBy { it.projectName.orEmpty().lowercase() } else result.sortedByDescending { it.projectName.orEmpty().lowercase() }
            else -> result = if (newestFirst) result.sortedByDescending { it.note.lastEditedTime } else result.sortedBy { it.note.lastEditedTime }
        }
        result
    }

    fun openItem(item: NoteWithRelatedNames) {
        noteId = item.note.id
        if (item.note.isEncrypted && !unlockedIds.contains(item.note.id)) {
            pendingVaultAction = PendingVaultAction.Open(item.note.id)
            if (VaultCryptoManager.isVaultPinSet(context)) showUnlockPin = true else showSetPin = true
        } else page = NotesV2Page.DETAIL
    }
    fun openProjectPicker() { pickerReturnPage = page; page = NotesV2Page.PROJECT_PICKER }
    fun openTaskPicker() { pickerReturnPage = page; page = NotesV2Page.TASK_PICKER }
    fun openReminderPicker() {
        editorReminder = currentNote?.reminderTimeMillis ?: editorReminder
        editorReminderMode = currentNote?.reminderMode ?: editorReminderMode
        showReminderPicker = true
    }
    fun openLockFlow() {
        if ((page == NotesV2Page.EDITOR || page == NotesV2Page.LOCKED) && (editorDirty || editorIsNew)) {
            val old = notes.firstOrNull { it.note.id == noteId }?.note
            val stored = if (old?.isEncrypted == true) VaultCryptoManager.encryptNoteContent(editorBody) else editorBody
            val draft = (old ?: Note(id = noteId ?: UUID.randomUUID().toString(), title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskId, reminderTimeMillis = editorReminder)).copy(
                title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskId, reminderTimeMillis = editorReminder,
                reminderMode = editorReminderMode, isMockCall = editorReminderMode == ReminderManager.MODE_CALL, colorHex = editorColorHex
            )
            mainViewModel.upsertNoteDraft(draft)
            editorDirty = false
            page = NotesV2Page.GRID
        }
        val noteToChange = currentNote
        if (noteToChange?.isEncrypted == true) {
            pendingVaultAction = PendingVaultAction.Unlock(noteToChange.id)
            if (VaultCryptoManager.isVaultPinSet(context)) showUnlockPin = true else showSetPin = true
            return
        }
        lockTargetIds = if (selectedIds.isNotEmpty()) selectedIds else setOfNotNull(noteId)
        pendingVaultAction = PendingVaultAction.Lock(lockTargetIds)
        page = NotesV2Page.LOCK_CONFIRM
    }
    fun startEditor(item: NoteWithRelatedNames? = null) {
        noteId = item?.note?.id ?: UUID.randomUUID().toString()
        editorIsNew = item == null
        editorProjectId = item?.note?.projectId
        editorColorHex = item?.note?.colorHex
        editorTaskId = item?.note?.taskId
        editorReminder = item?.note?.reminderTimeMillis
        editorReminderMode = item?.note?.reminderMode ?: ReminderManager.MODE_NOTIFICATION
        editorTitle = item?.note?.title.orEmpty()
        editorBody = when {
            item == null -> ""
            item.note.isEncrypted -> VaultCryptoManager.decryptNoteContent(item.note.content)
            else -> item.note.content
        }
        editorDirty = false
        page = if (item?.note?.isEncrypted == true) NotesV2Page.LOCKED else NotesV2Page.EDITOR
    }
    fun saveEditor() {
        val old = notes.firstOrNull { it.note.id == noteId }?.note
        val stored = if (old?.isEncrypted == true) VaultCryptoManager.encryptNoteContent(editorBody) else editorBody
        val draft = (old ?: Note(id = noteId ?: UUID.randomUUID().toString(), title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskId, reminderTimeMillis = editorReminder)).copy(
            title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskId,
            reminderTimeMillis = editorReminder, reminderMode = editorReminderMode,
            isMockCall = editorReminderMode == ReminderManager.MODE_CALL, colorHex = editorColorHex
        )
        mainViewModel.upsertNoteDraft(draft)
        editorIsNew = false
        editorDirty = false
        page = NotesV2Page.GRID
    }
    fun toggleFavorite(item: NoteWithRelatedNames) {
        val wasFavorite = item.note.isPinned
        mainViewModel.toggleNotePinned(item.note.id, !wasFavorite)
        scope.launch {
            val result = snackbar.showSnackbar(if (wasFavorite) "Removed from favorites" else "Added to favorites", "Undo", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) mainViewModel.toggleNotePinned(item.note.id, wasFavorite)
        }
    }
    fun finishDelete(items: List<NoteWithRelatedNames>) {
        items.forEach { mainViewModel.deleteNote(it.note.id) }
        page = NotesV2Page.GRID
        selectedIds = emptySet()
        scope.launch {
            if (snackbar.showSnackbar("Deleted ${items.size} ${if (items.size == 1) "note" else "notes"}", "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                items.forEach { mainViewModel.restoreNote(it.note.id) }
            }
        }
    }
    fun finishLock(ids: Set<String>) {
        val toLock = notes.filter { ids.contains(it.note.id) && !it.note.isEncrypted }
        toLock.forEach { item ->
            mainViewModel.updateNote(item.note.copy(content = VaultCryptoManager.encryptNoteContent(item.note.content), isEncrypted = true))
        }
        if (toLock.isNotEmpty()) scope.launch {
            if (snackbar.showSnackbar(if (toLock.size == 1) "Note locked" else "${toLock.size} notes locked", "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                toLock.forEach { mainViewModel.updateNote(it.note) }
            }
        }
    }
    fun softDelete(items: List<NoteWithRelatedNames>) {
        if (items.any { it.note.isEncrypted }) {
            pendingVaultAction = PendingVaultAction.Delete(items)
            noteId = items.firstOrNull { it.note.isEncrypted }?.note?.id
            if (VaultCryptoManager.isVaultPinSet(context)) showUnlockPin = true else showSetPin = true
            return
        }
        finishDelete(items)
    }
    fun unlockNotePermanently(id: String) {
        val encryptedNote = notes.firstOrNull { it.note.id == id }?.note ?: return
        val plainText = VaultCryptoManager.decryptNoteContent(encryptedNote.content)
        mainViewModel.updateNote(encryptedNote.copy(content = plainText, isEncrypted = false))
        unlockedIds = unlockedIds - id
        noteId = id
        page = NotesV2Page.DETAIL
        scope.launch { snackbar.showSnackbar("Note unlocked", duration = SnackbarDuration.Short) }
    }
    fun continueAfterVaultPin() {
        val action = pendingVaultAction
        pendingVaultAction = null
        when (action) {
            is PendingVaultAction.Open -> {
                unlockedIds = unlockedIds + action.noteId
                noteId = action.noteId
                page = NotesV2Page.DETAIL
            }
            is PendingVaultAction.Unlock -> unlockNotePermanently(action.noteId)
            is PendingVaultAction.Lock -> {
                finishLock(action.noteIds)
                selectedIds = emptySet()
                page = NotesV2Page.GRID
            }
            is PendingVaultAction.Delete -> finishDelete(action.notes)
            null -> Unit
        }
    }

    LaunchedEffect(initialAddNote) {
        if (initialAddNote) { startEditor(); onClearInitialAddNote() }
    }
    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) { startEditor(); onAutoFocusHandled() }
    }
    LaunchedEffect(page, editorTitle, editorBody, editorProjectId, editorTaskId, editorReminder, editorReminderMode, editorColorHex, editorDirty, noteId) {
        if ((page == NotesV2Page.EDITOR || page == NotesV2Page.LOCKED) && editorDirty) {
            delay(600)
            val old = notes.firstOrNull { it.note.id == noteId }?.note
            val stored = if (old?.isEncrypted == true) VaultCryptoManager.encryptNoteContent(editorBody) else editorBody
            val draft = (old ?: Note(id = noteId ?: UUID.randomUUID().toString(), title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskId, reminderTimeMillis = editorReminder)).copy(
                title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskId,
                reminderTimeMillis = editorReminder, reminderMode = editorReminderMode,
                isMockCall = editorReminderMode == ReminderManager.MODE_CALL, colorHex = editorColorHex
            )
            mainViewModel.upsertNoteDraft(draft)
            editorIsNew = false
            editorDirty = false
        }
    }
    LaunchedEffect(page, query) {
        if (page == NotesV2Page.SEARCH_RESULTS && query.length >= 2) {
            searchLoading = true
            delay(250)
            searchLoading = false
        }
    }
    LaunchedEffect(page) { mainViewModel.setNoteEditorOpen(page !in setOf(NotesV2Page.GRID, NotesV2Page.LIST)) }
    DisposableEffect(Unit) { onDispose { mainViewModel.setNoteEditorOpen(false) } }
    BackHandler(page != NotesV2Page.GRID && page != NotesV2Page.LIST) {
        page = when (page) {
            NotesV2Page.SEARCH_START, NotesV2Page.SEARCH_RESULTS, NotesV2Page.SELECT -> NotesV2Page.GRID
            NotesV2Page.DETAIL, NotesV2Page.EDITOR, NotesV2Page.LOCKED -> NotesV2Page.GRID
            else -> NotesV2Page.DETAIL
        }
    }

    Box(Modifier.fillMaxSize().background(NotesTokens.Background)) {
        when (page) {
            NotesV2Page.GRID, NotesV2Page.LIST -> NotesHomeV2(
                notes = advancedFilteredNotes,
                favorites = favoriteNotes,
                visible = filtered,
                isGrid = page == NotesV2Page.GRID,
                activeFilter = activeFilter,
                activeFilterCount = panelFilters.size + panelProjectFilters.size,
                query = query,
                onQueryChange = { mainViewModel.setSearchQuery(it) },
                onSearch = { mainViewModel.setSearchQuery(""); page = NotesV2Page.SEARCH_START },
                onFilter = { activeFilter = it; mainViewModel.setNotesQuickFilter(it) },
                onFilterMenu = { showSort = true },
                onOpen = ::openItem,
                onFavorite = ::toggleFavorite,
                onLongPress = { item -> noteId = item.note.id; selectedIds = setOf(item.note.id); page = NotesV2Page.SELECT },
                onCreate = { startEditor() },
                onRecentOpen = { item -> openItem(item) }
            )
            NotesV2Page.SEARCH_START, NotesV2Page.SEARCH_RESULTS -> NotesSearchV2(
                page = page,
                query = query,
                recentSearches = recentSearches,
                notes = notes,
                tasks = allTasks,
                projects = projects,
                results = filtered,
                loading = searchLoading,
                onQuery = { mainViewModel.setSearchQuery(it); page = if (it.isBlank()) NotesV2Page.SEARCH_START else NotesV2Page.SEARCH_RESULTS },
                onSearchSubmit = mainViewModel::addRecentNoteSearch,
                onRecentSearch = { mainViewModel.setSearchQuery(it); page = NotesV2Page.SEARCH_RESULTS },
                onClearRecentSearches = mainViewModel::clearRecentNoteSearches,
                onBack = { mainViewModel.setSearchQuery(""); page = NotesV2Page.GRID },
                onOpen = ::openItem,
                onFilter = { activeFilter = it; mainViewModel.setNotesQuickFilter(it) },
                onProjectOpen = { project ->
                    mainViewModel.setSearchQuery("")
                    activeFilter = "All"
                    mainViewModel.setNotesQuickFilter("All")
                    mainViewModel.setNotesPanelFilters(emptySet())
                    mainViewModel.setNotesPanelProjectFilters(setOf(project.id))
                    page = NotesV2Page.GRID
                }
            )
            NotesV2Page.SELECT -> NotesSelectionV2(
                notes = notes,
                selected = selectedIds,
                onBack = { page = NotesV2Page.GRID; selectedIds = emptySet() },
                onToggle = { id -> selectedIds = if (selectedIds.contains(id)) selectedIds - id else selectedIds + id },
                onSelectAll = { selectedIds = if (selectedIds.size == notes.size) emptySet() else notes.map { it.note.id }.toSet() },
                onFavorite = {
                    val affected = notes.filter { selectedIds.contains(it.note.id) }
                    affected.forEach { mainViewModel.toggleNotePinned(it.note.id, !it.note.isPinned) }
                    scope.launch {
                        if (snackbar.showSnackbar("Updated ${affected.size} favorites", "Undo") == SnackbarResult.ActionPerformed) {
                            affected.forEach { mainViewModel.toggleNotePinned(it.note.id, it.note.isPinned) }
                        }
                    }
                    selectedIds = emptySet(); page = NotesV2Page.GRID
                },
                onMove = { pickerReturnPage = NotesV2Page.SELECT; page = NotesV2Page.PROJECT_PICKER },
                onDuplicate = { notes.filter { selectedIds.contains(it.note.id) }.forEach { item -> mainViewModel.createNote("${item.note.title} copy", if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content, item.note.projectId, item.note.taskId, item.note.colorHex) }; page = NotesV2Page.GRID; selectedIds = emptySet() },
                onDelete = { softDelete(notes.filter { selectedIds.contains(it.note.id) }) },
                onLock = { lockTargetIds = selectedIds; noteId = selectedIds.firstOrNull(); pendingVaultAction = PendingVaultAction.Lock(selectedIds); page = NotesV2Page.LOCK_CONFIRM }
            )
            NotesV2Page.DETAIL -> currentItem?.let { item -> NotesDetailV2(
                item = item,
                content = if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content,
                onBack = { page = NotesV2Page.GRID },
                onEdit = { startEditor(item) },
                onMenu = { page = NotesV2Page.NOTE_MENU },
                onFavorite = { toggleFavorite(item) },
                onCopy = { val text = if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content; clipboard.setText(AnnotatedString("${item.note.title}\n\n$text")); Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show() },
                onShare = { val text = if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content; context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${item.note.title}\n\n$text"), "Share note")) },
                onProject = ::openProjectPicker,
                onTask = ::openTaskPicker,
                onReminder = ::openReminderPicker
            ) } ?: EmptyRoute("Choose a note from the list.", onBack = { page = NotesV2Page.GRID })
        NotesV2Page.EDITOR, NotesV2Page.LOCKED -> NotesEditorV2(
                title = editorTitle,
            isNew = editorIsNew,
                projectLabel = projects.firstOrNull { it.id == (currentNote?.projectId ?: editorProjectId) }?.name,
                taskLabel = allTasks.firstOrNull { it.task.id == (currentNote?.taskId ?: editorTaskId) }?.task?.taskName,
                colorHex = editorColorHex,
                reminderTimeMillis = editorReminder,
                reminderMode = editorReminderMode,
                createdTime = currentNote?.createdTime,
                modifiedTime = currentNote?.lastEditedTime,
                body = editorBody,
                locked = page == NotesV2Page.LOCKED,
                dirty = editorDirty,
                onTitle = { editorTitle = it; editorDirty = true },
                onBody = { editorBody = it; editorDirty = true },
        onColorClick = { showColorPicker = true },
                onBack = { saveEditor() },
                onSave = ::saveEditor,
                onProject = ::openProjectPicker,
                onTask = ::openTaskPicker,
                onReminder = ::openReminderPicker,
                onLock = ::openLockFlow
            )
            NotesV2Page.TASK_PICKER -> NotesPickerV2(
                title = "Link a task", subtitle = "A note links to one task. Pick the task it belongs to.",
                query = pickerQuery, onQuery = { pickerQuery = it }, onClose = { page = pickerReturnPage },
                rows = listOf("No task" to null) + allTasks.filter { pickerQuery.isBlank() || it.task.taskName.contains(pickerQuery, true) }.map { it.task.taskName to it.task.id },
                selected = currentNote?.taskId ?: editorTaskId, onSelect = { id -> editorTaskId = id; currentNote?.let { mainViewModel.updateNote(it.copy(taskId = id)) }; if (pickerReturnPage == NotesV2Page.EDITOR || pickerReturnPage == NotesV2Page.LOCKED) editorDirty = true; pickerQuery = ""; page = pickerReturnPage }
            )
            NotesV2Page.PROJECT_PICKER -> NotesPickerV2(
                title = "Move to project", subtitle = "Move this note, or keep it independent.",
                query = pickerQuery, onQuery = { pickerQuery = it }, onClose = { pickerQuery = ""; page = pickerReturnPage },
                rows = listOf("No project" to null) + projects.filter { pickerQuery.isBlank() || it.name.contains(pickerQuery, true) }.map { it.name to it.id },
                selected = currentNote?.projectId ?: editorProjectId, onSelect = { id ->
                    if (selectedIds.isNotEmpty() && pickerReturnPage == NotesV2Page.SELECT) {
                        val moved = notes.filter { selectedIds.contains(it.note.id) }
                        moved.forEach { mainViewModel.updateNote(it.note.copy(projectId = id)) }
                        scope.launch { if (snackbar.showSnackbar("Moved ${moved.size} notes", "Undo") == SnackbarResult.ActionPerformed) moved.forEach { mainViewModel.updateNote(it.note) } }
                        selectedIds = emptySet(); page = NotesV2Page.GRID
                    } else {
                        editorProjectId = id
                        currentNote?.let { old -> mainViewModel.updateNote(old.copy(projectId = id)); scope.launch { if (snackbar.showSnackbar("Project updated", "Undo") == SnackbarResult.ActionPerformed) mainViewModel.updateNote(old) } }
                        if (pickerReturnPage == NotesV2Page.EDITOR || pickerReturnPage == NotesV2Page.LOCKED) editorDirty = true
                        page = pickerReturnPage
                    }
                    pickerQuery = ""
                }
            )
            NotesV2Page.NOTE_MENU -> NotesManagementV2(
                note = currentNote,
                onClose = { page = NotesV2Page.DETAIL },
                onMove = ::openProjectPicker,
                onLock = ::openLockFlow,
                onDuplicate = { currentNote?.let { mainViewModel.createNote("${it.title} copy", if (it.isEncrypted) VaultCryptoManager.decryptNoteContent(it.content) else it.content, it.projectId, it.taskId, it.colorHex) }; page = NotesV2Page.GRID },
                onDelete = { currentItem?.let { softDelete(listOf(it)) } },
                onDetails = { showNoteDetails = true }
            )
            NotesV2Page.LOCK_CONFIRM -> NotesLockV2(
                onClose = { pendingVaultAction = null; page = if (currentNote == null) NotesV2Page.GRID else NotesV2Page.DETAIL },
                onConfirm = {
                    val ids = lockTargetIds.ifEmpty { setOfNotNull(noteId) }
                    pendingVaultAction = PendingVaultAction.Lock(ids)
                    if (VaultCryptoManager.isVaultPinSet(context)) {
                        finishLock(ids)
                        selectedIds = emptySet()
                        pendingVaultAction = null
                        page = NotesV2Page.GRID
                    } else showSetPin = true
                }
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = NotesTokens.Space82)) { data ->
            val dragOffset = remember(data) { Animatable(0f) }
            val scope = rememberCoroutineScope()
            val screenWidthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
            Snackbar(snackbarData = data, modifier = Modifier
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { dragOffset.snapTo(dragOffset.value + delta) }
                    },
                    onDragStopped = { velocity ->
                        val shouldDismiss = kotlin.math.abs(dragOffset.value) > screenWidthPx * .22f || kotlin.math.abs(velocity) > 1_000f
                        scope.launch {
                            if (shouldDismiss) {
                                val direction = if (dragOffset.value != 0f) kotlin.math.sign(dragOffset.value) else kotlin.math.sign(velocity)
                                dragOffset.animateTo(direction * screenWidthPx, animationSpec = tween(180))
                                data.dismiss()
                            } else {
                                dragOffset.animateTo(0f, animationSpec = tween(180))
                            }
                        }
                    }
                )
            )
        }
    }

    if (showSort) androidx.compose.ui.window.Dialog(onDismissRequest = { showSort = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)), contentAlignment = Alignment.BottomCenter) {
            val scopeName = when (activeFilter) { "Favorites" -> "Favorites"; "Vault" -> "Locked"; "Reminders" -> "Reminders"; else -> "All notes" }
            NotesSheetShell("Filters & sort", "${filtered.size} in $scopeName · ${panelFilters.size + panelProjectFilters.size} filters on", { showSort = false }, scrollable = true) {
                Text("LAYOUT", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space12)).background(NotesTokens.SurfaceRaised).padding(NotesTokens.Space3), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                    listOf("Grid", "List").forEach { layout ->
                        val selected = (layout == "Grid") == (page != NotesV2Page.LIST)
                        Surface(Modifier.weight(1f).height(NotesTokens.Space36).clickable {
                            page = if (layout == "Grid") NotesV2Page.GRID else NotesV2Page.LIST
                            mainViewModel.setNotesLayout(layout.uppercase())
                        }, color = if (selected) NotesTokens.TextPrimary else Color.Transparent, shape = RoundedCornerShape(NotesTokens.Space9)) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (layout == "Grid") Icons.Default.GridView else Icons.Default.ViewList, null, tint = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space13))
                                Spacer(Modifier.width(NotesTokens.Space5))
                                Text(layout, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Text("SORT BY", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                val direction = if (sort == "Updated" || sort == "Created") if (newestFirst) "Newest first" else "Oldest first" else if (newestFirst) "A–Z" else "Z–A"
                Surface(Modifier.fillMaxWidth().height(NotesTokens.Space44).clickable { showSort = false; showSortPicker = true }, color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)) {
                    Row(Modifier.padding(horizontal = NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                        Icon(Icons.Default.Sort, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                        Text(sort, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(direction, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10)
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space16))
                    }
                }
                Text("SHOW", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                listOf(
                    Triple("With reminders", "With reminders", notes.count { it.note.reminderTimeMillis != null }),
                    Triple("No project", "No project", notes.count { it.note.projectId == null }),
                    Triple("Edited this week", "Edited this week", notes.count { noteEditedWithinWeek(it.note.lastEditedTime) }),
                    Triple("Has image", "Has image", notes.count { noteContainsImage(it.note.content) })
                ).chunked(2).forEach { rowFilters ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                        rowFilters.forEach { (label, key, count) ->
                            val selected = key in panelFilters
                            Row(Modifier.weight(1f).heightIn(min = NotesTokens.Space40).clip(RoundedCornerShape(NotesTokens.Space10)).background(NotesTokens.SurfaceRaised).clickable { mainViewModel.setNotesPanelFilters(if (selected) panelFilters - key else panelFilters + key) }.padding(horizontal = NotesTokens.Space8), verticalAlignment = Alignment.CenterVertically) {
                                Surface(Modifier.size(NotesTokens.Space18), shape = RoundedCornerShape(NotesTokens.Space5), color = if (selected) NotesTokens.TextPrimary else Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) NotesTokens.TextPrimary else NotesTokens.TextTertiary)) { Box(contentAlignment = Alignment.Center) { if (selected) Icon(Icons.Default.Check, null, tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space12)) } }
                                Text(label, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type10, modifier = Modifier.padding(start = NotesTokens.Space6).weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(count.toString(), color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9)
                            }
                        }
                        if (rowFilters.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text("PROJECTS", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                val selectedProjectSummary = if (panelProjectFilters.isEmpty()) "Any project" else "${panelProjectFilters.size} selected"
                Surface(Modifier.fillMaxWidth().height(NotesTokens.Space44).clickable { showSort = false; projectSearch = ""; showProjectPicker = true }, color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)) {
                    Row(Modifier.padding(horizontal = NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                        Icon(Icons.Default.Folder, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space15))
                        Text(selectedProjectSummary, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(notes.count { it.note.projectId != null }.toString(), color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space16))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6), verticalAlignment = Alignment.CenterVertically) { OutlinedButton(onClick = { activeFilter = "All"; mainViewModel.setNotesQuickFilter("All"); mainViewModel.setNotesPanelFilters(emptySet()); mainViewModel.setNotesPanelProjectFilters(emptySet()); sort = "Updated"; mainViewModel.setNotesSort("Updated"); newestFirst = true; mainViewModel.setNotesNewestFirst(true) }, modifier = Modifier.weight(1f)) { Text("Reset") }; Button(onClick = { showSort = false }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Show ${filtered.size} notes") } }
            }
        }
    }
    if (showSortPicker) androidx.compose.ui.window.Dialog(onDismissRequest = { showSortPicker = false; showSort = true }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)), contentAlignment = Alignment.BottomCenter) {
            NotesSheetShell("Sort by", "Applies to grid, list and search results", { showSortPicker = false; showSort = true }, scrollable = true) {
                Text("DIRECTION", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                val dateSort = sort == "Updated" || sort == "Created"
                val directionOptions = if (dateSort) listOf("Newest first" to true, "Oldest first" to false) else listOf("A–Z" to true, "Z–A" to false)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space12)).background(NotesTokens.SurfaceRaised).padding(NotesTokens.Space3), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                    directionOptions.forEach { (label, newest) ->
                        val selected = newestFirst == newest
                        Surface(Modifier.weight(1f).height(NotesTokens.Space40).clickable { newestFirst = newest; mainViewModel.setNotesNewestFirst(newest) }, color = if (selected) NotesTokens.TextPrimary else Color.Transparent, shape = RoundedCornerShape(NotesTokens.Space9)) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (newest) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward, null, tint = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space14))
                                Spacer(Modifier.width(NotesTokens.Space5))
                                Text(label, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Text("SORT FIELD", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                val sortOptions = listOf(
                    "Updated" to "Last changed",
                    "Created" to "When the note was written",
                    "Title" to "Alphabetical by title",
                    "Project" to "Group notes by project"
                )
                sortOptions.forEach { (option, hint) ->
                    val selected = sort == option
                    Row(Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space48).clip(RoundedCornerShape(NotesTokens.Space10)).background(if (selected) NotesTokens.SurfaceRaised else Color.Transparent).clickable { sort = option; mainViewModel.setNotesSort(option) }.padding(horizontal = NotesTokens.Space8), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(selected = selected, onClick = { sort = option; mainViewModel.setNotesSort(option) }, colors = RadioButtonDefaults.colors(selectedColor = NotesTokens.TextPrimary, unselectedColor = NotesTokens.TextTertiary))
                        Column(Modifier.padding(start = NotesTokens.Space4)) {
                            Text(option, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold)
                            Text(hint, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tie-break: newest first", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, modifier = Modifier.weight(1f))
                    Button(onClick = { showSortPicker = false; showSort = true }, colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Done") }
                }
            }
        }
    }
    if (showProjectPicker) androidx.compose.ui.window.Dialog(onDismissRequest = { showProjectPicker = false; showSort = true }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().heightIn(max = 820.dp).clip(RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius)).background(NotesTokens.Surface).padding(start = NotesTokens.Space16, end = NotesTokens.Space16, top = NotesTokens.Space8, bottom = NotesTokens.Space16), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space10)) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = NotesTokens.Space4).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Filter by project", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
                        Text("${projects.size} projects · ${panelProjectFilters.size} selected", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type12)
                    }
                    TextButton(onClick = { showProjectPicker = false; showSort = true }) { Text("×", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type20) }
                }
                Surface(Modifier.fillMaxWidth().height(NotesTokens.Space44), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)) {
                    Row(Modifier.padding(start = NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                        BasicTextField(value = projectSearch, onValueChange = { projectSearch = it }, modifier = Modifier.weight(1f).padding(start = NotesTokens.Space8), singleLine = true, cursorBrush = androidx.compose.ui.graphics.SolidColor(NotesTokens.TextPrimary), textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12), decorationBox = { inner -> Box { if (projectSearch.isBlank()) Text("Search ${projects.size} projects", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type12); inner() } })
                        if (projectSearch.isNotBlank()) IconButton(onClick = { projectSearch = "" }) { Icon(Icons.Default.Close, "Clear search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16)) }
                    }
                }
                val matchingProjects = projects.filter { projectSearch.isBlank() || it.name.contains(projectSearch, ignoreCase = true) }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 430.dp).clip(RoundedCornerShape(NotesTokens.Space12)).background(NotesTokens.SurfaceRaised), contentPadding = PaddingValues(horizontal = NotesTokens.Space8, vertical = NotesTokens.Space4)) {
                    if (matchingProjects.isEmpty()) item { Text("No matching projects", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(NotesTokens.Space14)) }
                    items(matchingProjects, key = { it.id }) { project ->
                        val selected = project.id in panelProjectFilters
                        Row(Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space44).clickable { mainViewModel.setNotesPanelProjectFilters(if (selected) panelProjectFilters - project.id else panelProjectFilters + project.id) }.padding(horizontal = NotesTokens.Space4), verticalAlignment = Alignment.CenterVertically) {
                            Surface(Modifier.size(NotesTokens.Space22), shape = RoundedCornerShape(NotesTokens.Space7), color = if (selected) NotesTokens.TextPrimary else Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) NotesTokens.TextPrimary else NotesTokens.TextTertiary)) { Box(contentAlignment = Alignment.Center) { if (selected) Icon(Icons.Default.Check, null, tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space13)) } }
                            Icon(com.example.alivetasks.ui.icons.ProjectIcons.getIcon(project.iconName, project.name, project.description), null, tint = projectFilterTint(project), modifier = Modifier.padding(start = NotesTokens.Space8).size(NotesTokens.Space16))
                            Text(project.name, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(start = NotesTokens.Space8).weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(notes.count { it.note.projectId == project.id }.toString(), color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                    OutlinedButton(onClick = { mainViewModel.setNotesPanelProjectFilters(emptySet()) }, modifier = Modifier.weight(1f)) { Text("Reset") }
                    Button(onClick = { showProjectPicker = false; showSort = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Show ${filtered.size} notes") }
                }
            }
        }
    }
    if (showNoteDetails && currentItem != null) androidx.compose.ui.window.Dialog(onDismissRequest = { showNoteDetails = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        NotesDetailsSheet(currentItem, onClose = { showNoteDetails = false })
    }
    if (showColorPicker) androidx.compose.ui.window.Dialog(onDismissRequest = { showColorPicker = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)), contentAlignment = Alignment.BottomCenter) {
            NotesColorPickerDialog(
                selectedHex = editorColorHex,
                previewTitle = editorTitle,
                previewBody = editorBody,
                onSelect = { editorColorHex = it; editorDirty = true; showColorPicker = false },
                onDismiss = { showColorPicker = false }
            )
        }
    }
    if (showReminderPicker) NoteReminderScheduleDialog(
        reminderMode = editorReminderMode,
        onReminderModeChange = { mode ->
            editorReminderMode = mode
            currentNote?.let { mainViewModel.updateNote(it.copy(reminderMode = mode, isMockCall = mode == ReminderManager.MODE_CALL)) }
            editorDirty = page == NotesV2Page.EDITOR || page == NotesV2Page.LOCKED
        },
        reminderTimeMillis = editorReminder,
        onReminderTimeChange = { time ->
            editorReminder = time
            currentNote?.let { mainViewModel.updateNote(it.copy(reminderTimeMillis = time, reminderMode = editorReminderMode, isMockCall = editorReminderMode == ReminderManager.MODE_CALL)) }
            editorDirty = page == NotesV2Page.EDITOR || page == NotesV2Page.LOCKED
        },
        onDismiss = { showReminderPicker = false }
    )
    if (showSetPin) SetVaultPinDialog(onDismiss = { showSetPin = false; pendingVaultAction = null }, onPinSet = {
        showSetPin = false
        continueAfterVaultPin()
    })
    if (showUnlockPin) {
        val pinPrompt = when (pendingVaultAction) {
            is PendingVaultAction.Unlock -> Triple(
                "Remove note lock",
                "Enter your PIN to turn off PIN protection for this note.",
                "Unlock note"
            )
            is PendingVaultAction.Delete -> Triple(
                "Delete locked note",
                "Enter your PIN to delete this locked note.",
                "Delete note"
            )
            else -> Triple(
                "Open locked note",
                "Enter your PIN to open this note.",
                "Open note"
            )
        }
        UnlockVaultPinDialog(
            title = pinPrompt.first,
            description = pinPrompt.second,
            confirmLabel = pinPrompt.third,
            onDismiss = { showUnlockPin = false; pendingVaultAction = null },
            onUnlocked = {
                showUnlockPin = false
                continueAfterVaultPin()
            }
        )
    }
}

@Composable
private fun BoxScope.NotesHomeV2(
    notes: List<NoteWithRelatedNames>, favorites: List<NoteWithRelatedNames>, visible: List<NoteWithRelatedNames>,
    isGrid: Boolean, activeFilter: String, activeFilterCount: Int, query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit,
    onFilter: (String) -> Unit, onFilterMenu: () -> Unit,
    onOpen: (NoteWithRelatedNames) -> Unit, onFavorite: (NoteWithRelatedNames) -> Unit, onLongPress: (NoteWithRelatedNames) -> Unit, onCreate: () -> Unit, onRecentOpen: (NoteWithRelatedNames) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.PageHorizontal)) {
        Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space10, bottom = NotesTokens.Space10), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Notes", color = NotesTokens.TextPrimary, fontSize = NotesTokens.TitleSize, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.9).sp)
        Text("${notes.size} notes · ${favorites.size} ${if (favorites.size == 1) "favorite" else "favorites"}", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type12)
            }
            Box(Modifier.size(NotesTokens.Space40)) {
                NotesTopIcon(Icons.Default.Tune, "Filters and sort", onFilterMenu, size = NotesTokens.Space40)
                if (activeFilterCount > 0) Surface(Modifier.align(Alignment.TopEnd).offset(x = NotesTokens.Space3, y = (-NotesTokens.Space3)).size(NotesTokens.Space16), color = NotesTokens.HeartActive, shape = CircleShape) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(activeFilterCount.coerceAtMost(9).toString(), color = NotesTokens.Background, fontSize = 8.sp, lineHeight = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
                }
            }
        }
        Surface(Modifier.fillMaxWidth().height(NotesTokens.Space46).clickable(onClick = onSearch), color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space16)) {
            Row(Modifier.padding(horizontal = NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space10)) {
                Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space17))
                Text("Search notes, tasks, links", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type13)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.Mic, "Voice search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
            }
        }
        Spacer(Modifier.height(NotesTokens.Space8))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6), verticalAlignment = Alignment.CenterVertically) {
            Surface(Modifier.weight(1f).height(NotesTokens.Space40), color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space20)) {
                Row(Modifier.fillMaxSize().padding(NotesTokens.Space3), verticalAlignment = Alignment.CenterVertically) {
                    listOf("All", "Favorites", "Locked").forEach { label ->
                        val filter = when (label) { "Locked" -> "Vault"; else -> label }
                        val count = when (filter) { "Favorites" -> favorites.size; "Vault" -> notes.count { it.note.isEncrypted }; else -> notes.size }
                        val selected = activeFilter == filter
                        val icon = when (label) { "Favorites" -> Icons.Default.FavoriteBorder; "Locked" -> Icons.Default.Lock; else -> null }
                        Row(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(NotesTokens.Space17)).background(if (selected) NotesTokens.TextPrimary else Color.Transparent).clickable { onFilter(filter) }.padding(horizontal = NotesTokens.Space5), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            icon?.let { Icon(it, null, tint = if (selected) NotesTokens.Background else NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12)); Spacer(Modifier.width(NotesTokens.Space4)) }
                            Text(label, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            Spacer(Modifier.width(NotesTokens.Space3))
                            Text(count.toString(), color = if (selected) NotesTokens.Background.copy(alpha = .65f) else NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(NotesTokens.Space7))
        if (isGrid) {
            val gridNotes = visible
            if (gridNotes.isEmpty()) NotesEmptyState(notes.isEmpty(), onCreate, Modifier.weight(1f)) else LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(NotesTokens.GridGap), verticalItemSpacing = NotesTokens.GridGap,
                contentPadding = PaddingValues(top = NotesTokens.Space4, bottom = NotesTokens.Space104)
            ) {
                items(gridNotes, key = { it.note.id }) { item -> NotesNoteCard(item, false, { onOpen(item) }, { onLongPress(item) }, { onFavorite(item) }) }
            }
        } else {
            if (visible.isEmpty()) NotesEmptyState(notes.isEmpty(), onCreate, Modifier.weight(1f)) else LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(top = NotesTokens.Space2, bottom = NotesTokens.Space104),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)
            ) {
                items(visible, key = { it.note.id }) { item -> NotesNoteRow(item, false, { onOpen(item) }, { onLongPress(item) }, { onFavorite(item) }) }
            }
        }
    }
}

@Composable
private fun NotesTopIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit, tint: Color = NotesTokens.TextSecondary, size: androidx.compose.ui.unit.Dp = NotesTokens.Space44) {
    Surface(Modifier.size(size).clickable(onClick = onClick), shape = RoundedCornerShape(NotesTokens.Space12), color = NotesTokens.Surface) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, description, tint = tint, modifier = Modifier.size(NotesTokens.Space18)) }
    }
}

@Composable
private fun NotesEmptyState(noNotes: Boolean, onCreate: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
        Text(if (noNotes) "Nothing written yet" else "No notes in this filter", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type16, fontWeight = FontWeight.SemiBold)
        Text(if (noNotes) "Capture a thought before it slips away." else "Try another filter or create a note.", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type12)
        TextButton(onClick = onCreate) { Text("Create a note", color = NotesTokens.TextPrimary) }
    }
}

@Composable
private fun NotesSearchV2(
    page: NotesV2Page,
    query: String,
    recentSearches: List<String>,
    notes: List<NoteWithRelatedNames>,
    tasks: List<TaskWithRelatedNames>,
    projects: List<Project>,
    results: List<NoteWithRelatedNames>,
    loading: Boolean,
    onQuery: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onBack: () -> Unit,
    onOpen: (NoteWithRelatedNames) -> Unit,
    onFilter: (String) -> Unit,
    onProjectOpen: (Project) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    LaunchedEffect(query, page) {
        if (page == NotesV2Page.SEARCH_RESULTS && query.trim().length >= 2) {
            delay(700)
            onSearchSubmit(query)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.PageHorizontal)) {
        Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space12, bottom = NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            Surface(Modifier.weight(1f).height(NotesTokens.Space46), shape = RoundedCornerShape(NotesTokens.Space16), color = NotesTokens.Surface) {
                Row(Modifier.padding(horizontal = NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space17))
                    Spacer(Modifier.width(NotesTokens.Space8))
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(query); keyboardController?.hide() }),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(NotesTokens.TextPrimary),
                        textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type14),
                        decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search notes, tasks, links", color = NotesTokens.TextTertiary); inner() } }
                    )
                    Icon(Icons.Default.Mic, "Voice search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                }
            }
            TextButton(onClick = onBack) { Text("Cancel", color = NotesTokens.TextSecondary) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) { listOf("Everything", "Favorites", "Vault", "This week").forEach { NotesFilterChip(it, 0, it == "Everything", { onFilter(if (it == "Everything") "All" else it) }, it == "Favorites", Modifier.weight(1f), showCount = false) } }
        Spacer(Modifier.height(NotesTokens.Space14))
        if (page == NotesV2Page.SEARCH_START || query.isBlank()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("RECENT", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1, modifier = Modifier.weight(1f))
                if (recentSearches.isNotEmpty()) Text("Clear", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, modifier = Modifier.clickable(onClick = onClearRecentSearches).padding(NotesTokens.Space4))
            }
            if (recentSearches.isEmpty()) Text("No recent searches", color = NotesTokens.TextSecondary, modifier = Modifier.padding(top = NotesTokens.Space12))
            else LazyRow(Modifier.fillMaxWidth().padding(top = NotesTokens.Space6), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                items(recentSearches) { search ->
                    Surface(Modifier.clickable { onRecentSearch(search) }, color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space10)) {
                        Row(Modifier.padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space7), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) {
                            Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12))
                            Text(search, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(NotesTokens.Space22))
            Text("QUICK FILTERS", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1)
            Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space10), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) { listOf("Favorites", "Vault", "Reminders", "This week").forEach { NotesFilterChip(it, 0, false, { onFilter(it) }, it == "Favorites", Modifier.weight(1f), showCount = false) } }
            Spacer(Modifier.height(NotesTokens.Space22))
            Text("SEARCH INSIDE", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1)
            projects.forEach { project ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space10)).clickable { onProjectOpen(project) }.padding(vertical = NotesTokens.Space10, horizontal = NotesTokens.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
                ) {
                    Icon(Icons.Default.Folder, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space14))
                    Text(project.name, color = NotesTokens.TextSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${notes.count { n -> n.note.projectId == project.id }} notes", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9)
                }
            }
        } else {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = NotesTokens.TextPrimary, trackColor = NotesTokens.SurfaceHigh)
            Text("${results.size + tasks.count { it.task.taskName.contains(query, true) } + projects.count { it.name.contains(query, true) }} results", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type12, modifier = Modifier.padding(vertical = NotesTokens.Space10))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                if (results.isNotEmpty()) item { NotesSectionHeader("NOTES", results.size) }
                items(results, key = { "n_${it.note.id}" }) { item -> NotesNoteRow(item, false, { onSearchSubmit(query); onOpen(item) }, {}, {}, Modifier) }
                val taskResults = tasks.filter { it.task.taskName.contains(query, true) }
                if (taskResults.isNotEmpty()) item { NotesSectionHeader("TASKS", taskResults.size) }
                items(taskResults, key = { "t_${it.task.id}" }) { Text("✓  ${it.task.taskName}", color = NotesTokens.TextPrimary, modifier = Modifier.fillMaxWidth().background(NotesTokens.Surface, RoundedCornerShape(NotesTokens.Space15)).padding(NotesTokens.Space14)) }
                val projectResults = projects.filter { it.name.contains(query, true) }
                if (projectResults.isNotEmpty()) item { NotesSectionHeader("PROJECTS", projectResults.size) }
                items(projectResults, key = { "p_${it.id}" }) { project ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space15)).background(NotesTokens.Surface).clickable { onSearchSubmit(query); onProjectOpen(project) }.padding(NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                        Icon(Icons.Default.Folder, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                        Text(project.name, color = NotesTokens.TextPrimary)
                    }
                }
                if (results.isEmpty() && taskResults.isEmpty() && projectResults.isEmpty() && !loading) item { Text("No matches", color = NotesTokens.TextSecondary, modifier = Modifier.padding(NotesTokens.Space16)) }
                item { Text("Titles, bodies, tasks and projects are searched", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type10, modifier = Modifier.padding(NotesTokens.Space8)) }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun NotesDetailV2(item: NoteWithRelatedNames, content: String, onBack: () -> Unit, onEdit: () -> Unit, onMenu: () -> Unit, onFavorite: () -> Unit, onReminder: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit, onProject: () -> Unit, onTask: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.Space20)) {
        Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space10, bottom = NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            NotesTopIcon(Icons.Default.ArrowBack, "Back", onBack, size = NotesTokens.Space36)
            Spacer(Modifier.weight(1f))
            NotesTopIcon(if (item.note.isPinned) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", onFavorite, if (item.note.isPinned) NotesTokens.HeartActive else NotesTokens.HeartInactive, NotesTokens.Space36)
            NotesTopIcon(Icons.Default.MoreVert, "Manage note", onMenu, size = NotesTokens.Space36)
            Surface(Modifier.height(NotesTokens.Space36).clickable(onClick = onEdit), color = NotesTokens.TextPrimary, shape = RoundedCornerShape(NotesTokens.Space12)) { Row(Modifier.padding(horizontal = NotesTokens.Space10), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) { Icon(Icons.Default.Edit, null, tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space13)); Text("Edit", color = NotesTokens.Background, fontSize = NotesTokens.Type12, fontWeight = FontWeight.Bold) } }
        }
        Text(item.note.title.ifBlank { "Untitled" }, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type24, lineHeight = NotesTokens.Type30, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2), modifier = Modifier.fillMaxWidth().padding(top = NotesTokens.Space8, bottom = NotesTokens.Space8)) {
            if (item.projectName != null) NotesMetaChip(item.projectName, onProject, Icons.Default.Folder)
            if (item.taskName != null) NotesMetaChip(item.taskName, onTask, Icons.Default.CheckCircle)
            item.note.reminderTimeMillis?.let { reminder ->
                NotesMetaChip("${reminderModeLabel(item.note.reminderMode)} · ${noteShortDateTime(reminder)}", onReminder, reminderNoteIcon(item.note.reminderMode), trailingArrow = false)
            }
            NotesMetaChip(if (item.note.isEncrypted) "Locked" else "Lock", onMenu, Icons.Default.Lock, trailingArrow = false, selected = item.note.isEncrypted)
        }
        val words = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Created · ${noteShortDateTime(item.note.createdTime)}", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Edited · ${noteEditedTime(item.note.lastEditedTime)}", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("$words words · ${((words + 199) / 200).coerceAtLeast(1)} min read", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type10, modifier = Modifier.padding(top = NotesTokens.Space3))
        HorizontalDivider(Modifier.padding(vertical = NotesTokens.Space14), color = NotesTokens.Hairline)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = NotesTokens.Space12)) {
            item {
                if (content.isBlank()) Text("This note is empty.", color = NotesTokens.DetailBody, fontSize = NotesTokens.Type15, lineHeight = NotesTokens.Type26)
                else Text(noteReadableMarkdown(content), color = NotesTokens.DetailBody, fontSize = NotesTokens.Type15, lineHeight = NotesTokens.Type26)
            }
            if (item.taskName != null) item { Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space14).clip(RoundedCornerShape(NotesTokens.Space12)).background(NotesTokens.Surface).padding(NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) { Icon(Icons.Default.CheckCircle, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space18)); Column(Modifier.weight(1f)) { Text(item.taskName, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold); item.projectName?.let { Text(it, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10) } } } }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = NotesTokens.Space14).clip(RoundedCornerShape(NotesTokens.Space20)).background(NotesTokens.Surface).padding(NotesTokens.Space7), horizontalArrangement = Arrangement.SpaceEvenly) {
            NotesRailAction("Favorite", Icons.Default.FavoriteBorder, onFavorite)
            NotesRailAction("Remind", Icons.Default.Notifications, onReminder)
            NotesRailAction("Copy", Icons.Default.ContentCopy, onCopy)
            NotesRailAction("Share", Icons.Default.Share, onShare)
        }
    }
}

@Composable
private fun NotesMetaChip(
    text: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Lock,
    trailingArrow: Boolean = true,
    selected: Boolean = false,
    interactive: Boolean = true
) {
    val empty = text in setOf("Project", "Link task", "Reminder", "Lock note", "Lock")
    val modifier = Modifier.heightIn(min = NotesTokens.Space44).widthIn(max = 220.dp).then(if (interactive) Modifier.clickable(onClick = onClick) else Modifier)
    Box(modifier, contentAlignment = Alignment.Center) {
        Surface(color = when { selected -> NotesTokens.LockSurface; empty -> NotesTokens.Surface; else -> NotesTokens.WhiteOverlay6 }, shape = RoundedCornerShape(NotesTokens.Space10), border = androidx.compose.foundation.BorderStroke(NotesTokens.Space1, NotesTokens.Hairline)) {
            Row(Modifier.padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space7), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = if (selected) NotesTokens.AccentBlue else if (empty) NotesTokens.TextTertiary else NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space12))
                Text(text, color = if (empty) NotesTokens.TextSecondary else NotesTokens.TextPrimary, fontSize = NotesTokens.Type10_5, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (trailingArrow) Icon(Icons.Default.KeyboardArrowDown, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12))
            }
        }
    }
}

@Composable
private fun NotesDateInfoRow(
    firstIcon: androidx.compose.ui.graphics.vector.ImageVector,
    firstLabel: String,
    firstTime: Long,
    secondIcon: androidx.compose.ui.graphics.vector.ImageVector,
    secondLabel: String,
    secondTime: Long
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
            Icon(firstIcon, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space14))
            Text("$firstLabel · ${noteShortDateTime(firstTime)}", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
            Icon(secondIcon, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space14))
            Text("$secondLabel · ${noteEditedTime(secondTime)}", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun noteDateTime(timeMillis: Long): String = java.text.SimpleDateFormat("MMM d, yyyy · h:mm a", java.util.Locale.getDefault()).format(java.util.Date(timeMillis))
private fun noteShortDateTime(timeMillis: Long): String = java.text.SimpleDateFormat("MMM d · h:mm a", java.util.Locale.getDefault()).format(java.util.Date(timeMillis))
private fun noteEditedWithinWeek(timeMillis: Long): Boolean = timeMillis >= System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
private fun noteContainsImage(content: String): Boolean = Regex("!\\[[^]]*]\\([^)]*\\)").containsMatchIn(content) || content.contains("content://", ignoreCase = true)
private fun projectFilterTint(project: Project): Color = project.colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
    ?: when (project.priority?.uppercase()) {
        "HIGH" -> Color(0xFFFF718A)
        "LOW" -> Color(0xFF72B7E8)
        else -> Color(0xFFE7B857)
    }
private fun matchesNotePanelFilters(item: NoteWithRelatedNames, filters: Set<String>, projectIds: Set<String>): Boolean =
    ("No project" !in filters || item.note.projectId == null) &&
        ("With reminders" !in filters || item.note.reminderTimeMillis != null) &&
        ("Edited this week" !in filters || noteEditedWithinWeek(item.note.lastEditedTime)) &&
        ("Has image" !in filters || noteContainsImage(item.note.content)) &&
        (projectIds.isEmpty() || item.note.projectId in projectIds)
private fun reminderModeLabel(mode: String): String = when (mode) {
    ReminderManager.MODE_CALL -> "Call"
    ReminderManager.MODE_ALARM -> "Alarm"
    else -> "Notification"
}
private fun noteEditedTime(timeMillis: Long): String {
    val ageMillis = (System.currentTimeMillis() - timeMillis).coerceAtLeast(0L)
    return if (ageMillis < 7L * 24 * 60 * 60 * 1000) {
        val minutes = ageMillis / 60_000L
        when {
            minutes < 1 -> "just now"
            minutes < 60 -> "${minutes}m ago"
            minutes < 1440 -> "${minutes / 60}h ago"
            else -> "${minutes / 1440}d ago"
        }
    } else {
        java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(timeMillis))
    }
}

private fun noteReadableMarkdown(source: String): String = source
    .replace(Regex("!\\[([^]]*)]\\((?:content|https?)://[^)]*\\)"), "▧ $1")
    .replace(Regex("!\\[([^]]*)]\\(([^)]*)\\)"), "▧ $1")
    .replace(Regex("\\[([^]]+)]\\(([^)]*)\\)"), "$1")
    .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
    .replace(Regex("(?<!\\*)\\*([^*\\n]+)\\*"), "$1")
    .replace(Regex("(?m)^\\s*[-*]\\s+"), "• ")
    .replace(Regex("(?m)^\\s*\\[(?: |x|X)]\\s*"), "☐ ")

private val NoteMarkdownVisualTransformation = VisualTransformation { source ->
    val raw = source.text
    val output = AnnotatedString.Builder()
    val sourceToOutput = IntArray(raw.length + 1)
    val outputToSource = mutableListOf(0)
    val tokenPattern = Regex("""\*\*(.+?)\*\*|(?<!\*)\*([^*\n]+)\*|!\[([^]]*)]\([^)]*\)|\[([^]]+)]\([^)]*\)|\[(?: |x|X)]""")
    var sourceCursor = 0

    fun appendMapped(start: Int, end: Int, visible: String, style: SpanStyle? = null) {
        val outputStart = output.length
        val sourceLength = end - start
        for (offset in 0..sourceLength) {
            sourceToOutput[start + offset] = outputStart + if (sourceLength == 0) 0 else offset * visible.length / sourceLength
        }
        output.append(visible)
        if (style != null && visible.isNotEmpty()) output.addStyle(style, outputStart, output.length)
        val outputLength = visible.length
        for (offset in 1..outputLength) {
            outputToSource.add(start + if (outputLength == 0) 0 else offset * sourceLength / outputLength)
        }
    }

    tokenPattern.findAll(raw).forEach { match ->
        if (match.range.first < sourceCursor) return@forEach
        if (match.range.first > sourceCursor) appendMapped(sourceCursor, match.range.first, raw.substring(sourceCursor, match.range.first))
        val visible = when {
            match.groups[1] != null -> match.groups[1]!!.value
            match.groups[2] != null -> match.groups[2]!!.value
            match.groups[3] != null -> "Image: ${match.groups[3]!!.value}"
            match.groups[4] != null -> match.groups[4]!!.value
            else -> if (match.value.equals("[x]", true)) "☑" else "☐"
        }
        val style = when {
            match.groups[1] != null -> SpanStyle(fontWeight = FontWeight.Bold)
            match.groups[2] != null -> SpanStyle(fontStyle = FontStyle.Italic)
            match.groups[4] != null -> SpanStyle(color = NotesTokens.AccentBlue, textDecoration = TextDecoration.Underline)
            else -> null
        }
        appendMapped(match.range.first, match.range.last + 1, visible, style)
        sourceCursor = match.range.last + 1
    }
    if (sourceCursor < raw.length) appendMapped(sourceCursor, raw.length, raw.substring(sourceCursor))
    sourceToOutput[raw.length] = output.length
    while (outputToSource.size <= output.length) outputToSource.add(raw.length)

    TransformedText(
        output.toAnnotatedString(),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = sourceToOutput[offset.coerceIn(0, raw.length)].coerceIn(0, output.length)
            override fun transformedToOriginal(offset: Int): Int = outputToSource[offset.coerceIn(0, outputToSource.lastIndex)].coerceIn(0, raw.length)
        }
    )
}

@Composable
private fun NotesRailAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) { Column(Modifier.width(NotesTokens.Space64).heightIn(min = NotesTokens.Space48).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Icon(icon, null, tint = if (label == "Favorite") NotesTokens.HeartActive else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space17)); Text(label, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.SemiBold) } }

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun NotesEditorV2(title: String, isNew: Boolean, projectLabel: String?, taskLabel: String?, colorHex: String?, reminderTimeMillis: Long?, reminderMode: String, createdTime: Long?, modifiedTime: Long?, body: String, locked: Boolean, dirty: Boolean, onTitle: (String) -> Unit, onBody: (String) -> Unit, onColorClick: () -> Unit, onBack: () -> Unit, onSave: () -> Unit, onProject: () -> Unit, onTask: () -> Unit, onReminder: () -> Unit, onLock: () -> Unit) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val bodyFocusRequester = remember { FocusRequester() }
    var restoreEditorAfterImagePicker by remember { mutableStateOf(false) }
    val editorWindow = (LocalView.current.context as? Activity)?.window
    DisposableEffect(editorWindow) {
        val originalSoftInputMode = editorWindow?.attributes?.softInputMode
        if (originalSoftInputMode != null) {
            val mode = (originalSoftInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            editorWindow.setSoftInputMode(mode)
        }
        onDispose { originalSoftInputMode?.let { editorWindow?.setSoftInputMode(it) } }
    }
    var bodyField by remember { mutableStateOf(TextFieldValue(body, selection = TextRange(body.length))) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkLabel by remember { mutableStateOf("") }
    var linkUrl by remember { mutableStateOf("") }
    var linkSelection by remember { mutableStateOf(TextRange.Zero) }
    LaunchedEffect(restoreEditorAfterImagePicker) {
        if (restoreEditorAfterImagePicker) {
            // The document picker closes in a separate activity. Let that window
            // hand focus back before asking Android to reopen the IME.
            delay(250)
            bodyFocusRequester.requestFocus()
            keyboardController?.show()
            restoreEditorAfterImagePicker = false
        }
    }
    LaunchedEffect(body) {
        if (bodyField.text != body) bodyField = TextFieldValue(body, selection = TextRange(body.length))
    }

    fun replaceSelection(prefix: String, suffix: String = "", placeholder: String = "") {
        val text = bodyField.text
        val start = minOf(bodyField.selection.start, bodyField.selection.end).coerceIn(0, text.length)
        val end = maxOf(bodyField.selection.start, bodyField.selection.end).coerceIn(start, text.length)
        val selected = text.substring(start, end)
        val insertion = "$prefix${selected.ifEmpty { placeholder }}$suffix"
        val updated = text.replaceRange(start, end, insertion)
        val selection = if (selected.isEmpty() && placeholder.isNotEmpty()) {
            TextRange(start + prefix.length, start + prefix.length + placeholder.length)
        } else {
            TextRange(start + prefix.length + selected.length)
        }
        bodyField = TextFieldValue(updated, selection = selection)
        onBody(updated)
    }

    fun insertAtCursor(value: String, cursorOffset: Int = value.length) {
        val text = bodyField.text
        val start = minOf(bodyField.selection.start, bodyField.selection.end).coerceIn(0, text.length)
        val end = maxOf(bodyField.selection.start, bodyField.selection.end).coerceIn(start, text.length)
        val updated = text.replaceRange(start, end, value)
        bodyField = TextFieldValue(updated, selection = TextRange(start + cursorOffset))
        onBody(updated)
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            insertAtCursor("![Image]($uri)")
        }
        // Restore the editor on both selection and cancellation so the toolbar
        // stays attached above the keyboard instead of dropping to screen bottom.
        restoreEditorAfterImagePicker = true
    }

    Column(Modifier.fillMaxSize().imePadding().padding(bottom = NotesTokens.Space8).padding(horizontal = NotesTokens.Space20)) {
        Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space8, bottom = NotesTokens.Space10), verticalAlignment = Alignment.CenterVertically) {
            NotesTopIcon(Icons.Default.Close, "Close editor", onBack, size = NotesTokens.Space36)
            Column(Modifier.weight(1f).padding(start = NotesTokens.Space10)) { Text(if (locked) "Locked note" else if (isNew) "New note" else "Editing note", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type14, fontWeight = FontWeight.SemiBold); Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) { if (!dirty) Icon(Icons.Default.CheckCircle, null, tint = NotesTokens.OkGreen, modifier = Modifier.size(NotesTokens.Space10)); Text(if (dirty) "Saving…" else "Saved just now", color = if (dirty) NotesTokens.TextTertiary else NotesTokens.OkGreen, fontSize = NotesTokens.Type10) } }
            Surface(Modifier.height(NotesTokens.Space40).clickable(onClick = onSave), color = NotesTokens.TextPrimary, shape = RoundedCornerShape(NotesTokens.Space12)) { Box(Modifier.padding(horizontal = NotesTokens.Space16).fillMaxHeight(), contentAlignment = Alignment.Center) { Text("Done", color = NotesTokens.Background, fontSize = NotesTokens.Type13, fontWeight = FontWeight.Bold) } }
        }
        if (locked) Surface(Modifier.fillMaxWidth(), color = NotesTokens.LockBanner, shape = RoundedCornerShape(NotesTokens.Space12)) { Row(Modifier.padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space9), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Lock, null, tint = NotesTokens.LockPurple, modifier = Modifier.size(NotesTokens.Space14)); Text("Locked · hidden from search and previews", color = NotesTokens.LockPurple, fontSize = NotesTokens.Type10, modifier = Modifier.padding(start = NotesTokens.Space8).weight(1f)); Text("Unlock", color = NotesTokens.LockPurple, fontSize = NotesTokens.Type10) } }
        BasicTextField(value = title, onValueChange = onTitle, cursorBrush = androidx.compose.ui.graphics.SolidColor(NotesTokens.TextPrimary), textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type25, lineHeight = NotesTokens.Type31, fontWeight = FontWeight.Bold), decorationBox = { inner -> Box(Modifier.fillMaxWidth().padding(top = NotesTokens.Space12, bottom = NotesTokens.Space12)) { if (title.isBlank()) Text("Title", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type25, fontWeight = FontWeight.Bold); inner() } })
        FlowRow(Modifier.fillMaxWidth().padding(bottom = NotesTokens.Space5), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
            NotesMetaChip(projectLabel ?: "Project", onProject, Icons.Default.Folder)
            NotesMetaChip(taskLabel ?: "Link task", onTask, Icons.Default.CheckCircle)
            NotesMetaChip(reminderTimeMillis?.let { "${reminderModeLabel(reminderMode)} · ${noteShortDateTime(it)}" } ?: "Reminder", onReminder, reminderTimeMillis?.let { reminderNoteIcon(reminderMode) } ?: Icons.Default.Notifications, trailingArrow = reminderTimeMillis == null)
            NotesMetaChip(if (locked) "Locked" else "Lock", onLock, Icons.Default.Lock, trailingArrow = false, selected = locked)
            NotesColorPickerRow(colorHex, onColorClick)
        }
        if (createdTime != null && modifiedTime != null) NotesDateInfoRow(Icons.Default.CalendarMonth, "Created", createdTime, Icons.Default.Update, "Edited", modifiedTime)
        HorizontalDivider(color = NotesTokens.Hairline)
        BasicTextField(value = bodyField, onValueChange = { bodyField = it; onBody(it.text) }, modifier = Modifier.fillMaxWidth().weight(1f).padding(top = NotesTokens.Space14).focusRequester(bodyFocusRequester), cursorBrush = androidx.compose.ui.graphics.SolidColor(NotesTokens.TextPrimary), textStyle = LocalTextStyle.current.copy(color = NotesTokens.EditorBody, fontSize = NotesTokens.Type14, lineHeight = NotesTokens.Type23), visualTransformation = NoteMarkdownVisualTransformation, decorationBox = { inner -> Box { if (bodyField.text.isBlank()) Text("Start writing…", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type14); inner() } })
        val editorWordCount = bodyField.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        Row(Modifier.fillMaxWidth().padding(vertical = NotesTokens.Space3), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$editorWordCount words · ${((editorWordCount + 199) / 200).coerceAtLeast(1)} min read", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9)
            Text(if (modifiedTime != null) "Edited · ${noteEditedTime(modifiedTime)}" else "Not saved yet", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space16)).background(NotesTokens.Surface).padding(NotesTokens.Space6), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            listOf(Icons.Default.FormatBold, Icons.Default.FormatItalic, Icons.Default.FormatListBulleted, Icons.Default.Checklist, Icons.Default.Image, Icons.Default.Link).forEachIndexed { index, icon ->
                IconButton(onClick = {
                    when (index) {
                        0 -> replaceSelection("**", "**", "bold")
                        1 -> replaceSelection("*", "*", "italic")
                        2 -> insertAtCursor("• ")
                        3 -> insertAtCursor("[ ] ")
                        4 -> imagePicker.launch(arrayOf("image/*"))
                        else -> {
                            val start = minOf(bodyField.selection.start, bodyField.selection.end).coerceIn(0, bodyField.text.length)
                            val end = maxOf(bodyField.selection.start, bodyField.selection.end).coerceIn(start, bodyField.text.length)
                            linkSelection = TextRange(start, end)
                            linkLabel = bodyField.text.substring(start, end).ifBlank { "Link" }
                            linkUrl = "https://"
                            showLinkDialog = true
                        }
                    }
                }, modifier = Modifier.size(NotesTokens.Space40)) { Icon(icon, listOf("Bold", "Italic", "Bulleted list", "Checklist", "Image link", "Insert link")[index], tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18)) }
            }
        }
    }
    if (showLinkDialog) AlertDialog(
        onDismissRequest = { showLinkDialog = false },
        containerColor = NotesTokens.Surface,
        title = { Text("Add link", color = NotesTokens.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                OutlinedTextField(value = linkLabel, onValueChange = { linkLabel = it }, singleLine = true, label = { Text("Text") })
                OutlinedTextField(value = linkUrl, onValueChange = { linkUrl = it }, singleLine = true, label = { Text("URL") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val source = bodyField.text
                val start = linkSelection.start.coerceIn(0, source.length)
                val end = linkSelection.end.coerceIn(start, source.length)
                val safeLabel = linkLabel.ifBlank { linkUrl }
                val insertion = "[$safeLabel]($linkUrl)"
                val updated = source.replaceRange(start, end, insertion)
                bodyField = TextFieldValue(updated, selection = TextRange(start + insertion.length))
                onBody(updated)
                showLinkDialog = false
            }, enabled = linkUrl.startsWith("http://") || linkUrl.startsWith("https://")) { Text("Add", color = NotesTokens.TextPrimary) }
        },
        dismissButton = { TextButton(onClick = { showLinkDialog = false }) { Text("Cancel", color = NotesTokens.TextSecondary) } }
    )
}

@Composable
private fun NotesColorPickerRow(selectedHex: String?, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = NotesTokens.Space44).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Surface(color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space10), border = androidx.compose.foundation.BorderStroke(NotesTokens.Space1, NotesTokens.WhiteOverlay6)) {
            Row(Modifier.padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space7), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space7)) {
                Box(Modifier.size(NotesTokens.Space16).clip(CircleShape).background(selectedHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: NotesTokens.SurfaceHigh).border(1.dp, NotesTokens.TextFaint, CircleShape))
                Text(if (selectedHex == null) "Choose color" else noteColorLabel(selectedHex), color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type11)
                Icon(Icons.Default.KeyboardArrowDown, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space14))
            }
        }
    }
}

@Composable
private fun NotesDetailsSheet(item: NoteWithRelatedNames, onClose: () -> Unit) {
    val note = item.note
    val words = note.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    Column(Modifier.fillMaxSize().clickable(onClick = onClose), verticalArrangement = Arrangement.Bottom) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius)).background(NotesTokens.Surface).clickable(enabled = false) {}.padding(horizontal = NotesTokens.Space16, vertical = NotesTokens.Space12), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Note details", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type16, fontWeight = FontWeight.Bold); Text("Read-only information about this note", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9) }; NotesTopIcon(Icons.Default.Close, "Close details", onClose) }
            val details = listOf(
                "Created" to noteDateTime(note.createdTime), "Last edited" to noteDateTime(note.lastEditedTime),
                "Length" to "$words words · ${((words + 199) / 200).coerceAtLeast(1)} min read",
                "Size" to "${note.content.toByteArray().size.coerceAtLeast(1)} B",
                "Project" to (item.projectName ?: "None"), "Linked task" to (item.taskName ?: "None"),
                "Reminder" to (note.reminderTimeMillis?.let { noteDateTime(it) } ?: "None"),
                "Color" to (note.colorHex?.let(::noteColorLabel) ?: "Auto"),
                "Lock" to if (note.isEncrypted) "On" else "Off — tap Lock to require your PIN"
            )
            details.forEach { (label, value) -> Row(Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space24), verticalAlignment = Alignment.CenterVertically) { Text(label, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, modifier = Modifier.weight(1f)); Text(value, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type10, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
            Button(onClick = onClose, modifier = Modifier.align(Alignment.End), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Done") }
        }
    }
}

@Composable
private fun NotesColorPickerDialog(selectedHex: String?, previewTitle: String, previewBody: String, onSelect: (String?) -> Unit, onDismiss: () -> Unit) {
    val choices = listOf(
        Triple("Auto", null, null), Triple("Mint", "#8FD3A6", Color(0xFF8FD3A6)), Triple("Sky", "#7FB8E8", Color(0xFF7FB8E8)), Triple("Lavender", "#B69CF0", Color(0xFFB69CF0)),
        Triple("Sand", "#F2C063", Color(0xFFF2C063)), Triple("Rose", "#FF6E8A", Color(0xFFFF6E8A)), Triple("Slate", "#71717C", Color(0xFF71717C)), Triple("Teal", "#6BCFC2", Color(0xFF6BCFC2))
    )
    var draftHex by remember(selectedHex) { mutableStateOf(selectedHex) }
    var customHex by remember(selectedHex) { mutableStateOf(selectedHex?.takeIf { value -> choices.none { it.second?.equals(value, true) == true } } ?: "") }
    NotesSheetShell("Note color", "Tints the card in lists, grid and widgets", onDismiss) {
        val previewTint = draftHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)).copy(alpha = .20f) }.getOrNull() } ?: NotesTokens.SurfaceRaised
        Surface(Modifier.fillMaxWidth(), color = previewTint, shape = RoundedCornerShape(NotesTokens.Space12)) {
            Column(Modifier.padding(NotesTokens.Space12), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                Text(previewTitle.ifBlank { "Untitled" }, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(previewBody.ifBlank { "Start writing…" }, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        choices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                row.forEach { (name, hex, color) ->
                    val selected = draftHex.equals(hex, true)
                    Column(Modifier.weight(1f).heightIn(min = NotesTokens.Space56).clip(RoundedCornerShape(NotesTokens.Space8)).clickable { draftHex = hex; customHex = "" }.padding(vertical = NotesTokens.Space3), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                        Box(Modifier.size(NotesTokens.Space30).clip(CircleShape).background(color ?: NotesTokens.SurfaceHigh).border(if (selected) 2.dp else 1.dp, if (selected) NotesTokens.TextPrimary else NotesTokens.TextFaint, CircleShape), contentAlignment = Alignment.Center) { if (hex == null) Text("∅", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type14) }
                        Text(name, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, maxLines = 1)
                    }
                }
            }
        }
        OutlinedTextField(value = customHex, onValueChange = { customHex = it.take(9); if (it.isNotBlank()) draftHex = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Custom color · #RRGGBB") }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NotesTokens.TextPrimary, unfocusedTextColor = NotesTokens.TextPrimary, focusedBorderColor = NotesTokens.AccentBlue, unfocusedBorderColor = NotesTokens.Hairline, focusedLabelColor = NotesTokens.AccentBlue, unfocusedLabelColor = NotesTokens.TextTertiary))
        val validCustom = customHex.isBlank() || Regex("^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$").matches(customHex)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { draftHex = null; customHex = "" }) { Text("Reset", color = NotesTokens.TextSecondary) }
            Button(onClick = { onSelect(if (customHex.isBlank()) draftHex else customHex.uppercase()) }, enabled = validCustom, colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Apply") }
        }
    }
}

private fun noteColorLabel(hex: String): String = when (hex.uppercase()) {
    "#8FD3A6" -> "Mint"
    "#7FB8E8" -> "Sky"
    "#B69CF0" -> "Lavender"
    "#F2C063" -> "Sand"
    "#FF6E8A" -> "Rose"
    "#71717C" -> "Slate"
    "#6BCFC2" -> "Teal"
    "#3B82F6" -> "Blue"
    "#06B6D4" -> "Cyan"
    "#14B8A6" -> "Teal"
    "#22C55E" -> "Green"
    "#84CC16" -> "Lime"
    "#EAB308" -> "Yellow"
    "#F97316" -> "Orange"
    "#EF4444" -> "Red"
    "#F43F5E" -> "Rose"
    "#EC4899" -> "Pink"
    "#64748B" -> "Slate"
    "#A3A3AE" -> "Silver"
    else -> "Custom color"
}

@Composable
private fun NotesPickerV2(title: String, subtitle: String, query: String, onQuery: (String) -> Unit, onClose: () -> Unit, rows: List<Pair<String, String?>>, selected: String?, onSelect: (String?) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.Space16)) {
        NotesSheetShell(title, subtitle, onClose) {
            if (title == "Link a task") Surface(Modifier.fillMaxWidth(), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)) { BasicTextField(value = query, onValueChange = onQuery, singleLine = true, textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary), decorationBox = { inner -> Box(Modifier.padding(NotesTokens.Space12)) { if (query.isEmpty()) Text("Search tasks in every project", color = NotesTokens.TextTertiary); inner() } }) }
            LazyColumn(Modifier.heightIn(max = NotesTokens.Space500), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) { items(rows) { (label, id) -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space13)).background(if (id == selected) NotesTokens.SurfaceHigh else NotesTokens.Surface).clickable { onSelect(id) }.padding(NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically) { Text(label, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type13, modifier = Modifier.weight(1f)); RadioButton(selected = id == selected, onClick = { onSelect(id) }, colors = RadioButtonDefaults.colors(selectedColor = NotesTokens.TextPrimary, unselectedColor = NotesTokens.TextTertiary)) } } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) { OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Cancel") }; Button(onClick = onClose, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text(if (title == "Link a task") "Link task" else "Move here") } }
        }
    }
}

@Composable
private fun NotesManagementV2(note: Note?, onClose: () -> Unit, onMove: () -> Unit, onLock: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit, onDetails: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        NotesSheetShell(note?.title ?: "Manage note", "Manage this note", onClose) {
            NotesManagementRow("Move to project", note?.projectId ?: "No project", Icons.Default.Folder, onMove)
            NotesManagementRow(if (note?.isEncrypted == true) "Unlock note" else "Lock note", if (note?.isEncrypted == true) "Remove PIN protection" else "Require your PIN to open", Icons.Default.Lock, onLock)
            NotesManagementRow("Duplicate", null, Icons.Default.ContentCopy, onDuplicate)
            NotesManagementRow("Details", "${note?.content?.split(Regex("\\s+")).orEmpty().size ?: 0} words", Icons.Default.Info, onDetails)
            NotesManagementRow("Delete note", "Moves to trash · undo available", Icons.Default.Delete, onDelete, destructive = true)
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.SurfaceRaised, contentColor = NotesTokens.TextPrimary)) { Text("Cancel") }
        }
    }
}

@Composable
private fun NotesManagementRow(title: String, detail: String?, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, destructive: Boolean = false) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space12)).background(if (destructive) NotesTokens.LockBanner else NotesTokens.Surface).clickable(onClick = onClick).padding(NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (destructive) NotesTokens.Destructive else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18).padding(end = NotesTokens.Space4))
        Spacer(Modifier.width(NotesTokens.Space10))
        Column(Modifier.weight(1f)) { Text(title, color = if (destructive) NotesTokens.Destructive else NotesTokens.TextPrimary, fontSize = NotesTokens.Type13, fontWeight = FontWeight.SemiBold); if (detail != null) Text(detail, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10) }
        Text("›", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type20)
    }
}

@Composable
private fun NotesLockV2(onClose: () -> Unit, onConfirm: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        NotesSheetShell("Lock this note", "Require your PIN to open it again", onClose) {
            listOf("Hide it from note previews", "Ask for your PIN when opening", "Unlock it later from the note menu").forEach { Text("•  $it", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type13) }
            Row(horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) { OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Cancel") }; Button(onClick = onConfirm, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Lock note") } }
        }
    }
}

@Composable
private fun NotesSelectionV2(notes: List<NoteWithRelatedNames>, selected: Set<String>, onBack: () -> Unit, onToggle: (String) -> Unit, onSelectAll: () -> Unit, onFavorite: () -> Unit, onMove: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit, onLock: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.Space16)) {
        Row(Modifier.fillMaxWidth().padding(vertical = NotesTokens.Space8), verticalAlignment = Alignment.CenterVertically) { NotesTopIcon(Icons.Default.Close, "Exit selection", onBack); Text("${selected.size} selected", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type18, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = NotesTokens.Space10)); TextButton(onClick = onSelectAll) { Text("Select all", color = NotesTokens.TextSecondary) } }
        Text("Tap notes to add or remove", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(bottom = NotesTokens.Space10))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5), contentPadding = PaddingValues(bottom = NotesTokens.Space8)) { items(notes, key = { it.note.id }) { item -> Row(Modifier.fillMaxWidth().clickable { onToggle(item.note.id) }, verticalAlignment = Alignment.CenterVertically) { val checked = selected.contains(item.note.id); Surface(Modifier.padding(horizontal = NotesTokens.Space8).size(20.dp).clickable { onToggle(item.note.id) }, shape = RoundedCornerShape(6.dp), color = if (checked) NotesTokens.TextPrimary else Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, if (checked) NotesTokens.TextPrimary else NotesTokens.TextTertiary)) { Box(contentAlignment = Alignment.Center) { if (checked) Icon(Icons.Default.Check, null, tint = NotesTokens.Background, modifier = Modifier.size(14.dp)) } }; NotesNoteRow(item, checked, { onToggle(item.note.id) }, { onToggle(item.note.id) }, {}, Modifier.weight(1f)) } } }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space20)).background(NotesTokens.Surface).padding(NotesTokens.Space8), horizontalArrangement = Arrangement.SpaceEvenly) {
            NotesRailAction("Favorite", Icons.Default.Favorite, onFavorite); NotesRailAction("Lock", Icons.Default.Lock, onLock); NotesRailAction("Move", Icons.Default.Sort, onMove); NotesRailAction("Copy", Icons.Default.ContentCopy, onDuplicate); NotesRailAction("Delete", Icons.Default.Delete, onDelete)
        }
    }
}

@Composable
private fun EmptyRoute(message: String, onBack: () -> Unit) { Column(Modifier.fillMaxSize().padding(NotesTokens.Space20), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space12)) { NotesTopIcon(Icons.Default.ArrowBack, "Back", onBack); Text(message, color = NotesTokens.TextSecondary) } }
