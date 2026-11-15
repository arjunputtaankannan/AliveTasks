package com.example.alivetasks.ui.screens

import android.content.Intent
import android.app.Activity
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.StrikethroughS
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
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
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.screens.notes.NoteReminderScheduleDialog
import com.example.alivetasks.ui.screens.notes.*
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import org.json.JSONArray
import kotlin.math.roundToInt

private enum class NotesPage(val label: String) {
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

private class NotesDisplayKey(
    val source: List<NoteWithRelatedNames>,
    val panelFilters: Set<String>,
    val projectFilters: Set<String>,
    val activeFilter: String,
    val query: String,
    val sort: String,
    val newestFirst: Boolean,
    val page: NotesPage,
    val unlockedIds: Set<String>
) {
    fun matches(other: NotesDisplayKey): Boolean = source === other.source &&
        panelFilters == other.panelFilters && projectFilters == other.projectFilters &&
        activeFilter == other.activeFilter && query == other.query && sort == other.sort &&
        newestFirst == other.newestFirst && page == other.page && unlockedIds == other.unlockedIds

    override fun equals(other: Any?): Boolean = other is NotesDisplayKey && matches(other)

    override fun hashCode(): Int = listOf(
        System.identityHashCode(source), panelFilters, projectFilters, activeFilter, query,
        sort, newestFirst, page, unlockedIds
    ).hashCode()
}

private data class NotesDisplayState(
    val key: NotesDisplayKey? = null,
    val panelNotes: List<NoteWithRelatedNames> = emptyList(),
    val visibleNotes: List<NoteWithRelatedNames> = emptyList()
)

private val NoteImageMarkdownPattern = Regex("!\\[[^]]*]\\([^)]*\\)")
private val NoteWordBoundaryPattern = Regex("\\s+")
private val NoteCustomColorPattern = Regex("^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$")
private val NoteMarkdownImageContentPattern = Regex("!\\[([^]]*)]\\((?:content|https?)://[^)]*\\)")
private val NoteMarkdownImagePattern = Regex("!\\[([^]]*)]\\(([^)]*)\\)")
private val NoteMarkdownLinkPattern = Regex("\\[([^]]+)]\\(([^)]*)\\)")
private val NoteMarkdownBoldItalicPattern = Regex("\\*\\*\\*(.+?)\\*\\*\\*")
private val NoteMarkdownBoldPattern = Regex("\\*\\*(.+?)\\*\\*")
private val NoteMarkdownStrikePattern = Regex("~~(.+?)~~")
private val NoteMarkdownUnderlinePattern = Regex("<u>(.+?)</u>")
private val NoteMarkdownInlineCodePattern = Regex("`([^`\\n]+)`")
private val NoteMarkdownItalicPattern = Regex("(?<!\\*)\\*(.+?)(?<!\\*)\\*(?!\\*)")
private val NoteMarkdownBulletPattern = Regex("(?m)^\\s*[-*]\\s+")
private val NoteMarkdownCheckboxPattern = Regex("(?m)^\\s*\\[(?: |x|X)]\\s*")
private val NoteMarkdownTokenPattern = Regex("""\*\*(.+?)\*\*|(?<!\*)\*([^*\n]+)\*|!\[([^]]*)]\([^)]*\)|\[([^]]+)]\([^)]*\)|\[(?: |x|X)]""")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NotesTabScreen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean = false,
    initialProjectId: String? = null,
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
        NotesTabContent(mainViewModel, projects, allTasks, initialAddNote, initialProjectId, onClearInitialAddNote, autoFocusQuickAdd, onAutoFocusHandled, onQuickAddStateChanged)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NotesTabContent(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean,
    initialProjectId: String?,
    onClearInitialAddNote: () -> Unit,
    autoFocusQuickAdd: Boolean,
    onAutoFocusHandled: () -> Unit,
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val notesFeed by mainViewModel.notesFeed.collectAsStateWithLifecycle()
    val notes = notesFeed.notes
    val notesLoaded = notesFeed.loaded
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
    var page by remember { mutableStateOf(if (savedLayout == "LIST") NotesPage.LIST else NotesPage.GRID) }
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
    var pendingVaultAction by remember { mutableStateOf<PendingVaultAction?>(null) }
    var pickerQuery by remember { mutableStateOf("") }
    var editorTitle by remember { mutableStateOf("") }
    var editorBody by remember { mutableStateOf("") }
    var editorDirty by remember { mutableStateOf(false) }
    var editorIsNew by remember { mutableStateOf(false) }
    var editorHasSavedChanges by remember { mutableStateOf(false) }
    var editorProjectId by remember { mutableStateOf<String?>(null) }
    var editorColorHex by remember { mutableStateOf<String?>(null) }
    var editorTaskIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editorReminder by remember { mutableStateOf<Long?>(null) }
    var editorReminderMode by remember { mutableStateOf(ReminderManager.MODE_NOTIFICATION) }
    var pickerReturnPage by remember { mutableStateOf(NotesPage.DETAIL) }
    var searchLoading by remember { mutableStateOf(false) }
    var selectedTaskDetails by remember { mutableStateOf<TaskWithRelatedNames?>(null) }
    var selectedProjectDetails by remember { mutableStateOf<ProjectWithStats?>(null) }
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()

    // Avoid allocating a full index on every Notes entry; resolve one note only when opened.
    val currentItem = remember(notes, noteId) { noteId?.let { id -> notes.firstOrNull { it.note.id == id } } }
    val currentNote = currentItem?.note
    val statusBarNoteHex = when (page) {
        NotesPage.DETAIL -> currentNote?.colorHex
        NotesPage.EDITOR, NotesPage.LOCKED -> editorColorHex
        else -> null
    }
    val noteGradientVisible = page == NotesPage.DETAIL || page == NotesPage.EDITOR || page == NotesPage.LOCKED
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            window.statusBarColor = if (noteGradientVisible) Color.Transparent.toArgb() else NotesTokens.Background.toArgb()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) window.isStatusBarContrastEnforced = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    val displayKey = NotesDisplayKey(
        notes, panelFilters, panelProjectFilters, activeFilter, query, sort, newestFirst, page, unlockedIds
    )
    val displayState by produceState(initialValue = NotesDisplayState(), displayKey) {
        val calculated = withContext(Dispatchers.Default) {
            val panelNotes = notes.filter { matchesNotePanelFilters(it, panelFilters, panelProjectFilters) }
            var visible = panelNotes.filter { item ->
                (activeFilter != "Favorites" || item.note.isPinned) &&
                    ((activeFilter != "Vault" && activeFilter != "Locked") || item.note.isEncrypted) &&
                    (activeFilter != "Reminders" || item.note.reminderTimeMillis != null)
            }
            val q = query.trim()
            if (q.length >= 2 && page == NotesPage.SEARCH_RESULTS) visible = visible.filter {
                (!it.note.isEncrypted || unlockedIds.contains(it.note.id)) &&
                    (it.note.title.contains(q, true) || it.note.content.contains(q, true) || it.projectName?.contains(q, true) == true)
            }
            // Keep favorites grouped first to match Room's initial query order.
            val pinned = visible.filter { it.note.isPinned }
            val unpinned = visible.filterNot { it.note.isPinned }
            fun sortGroup(group: List<NoteWithRelatedNames>) = when (sort) {
                "Created" -> if (newestFirst) group.sortedByDescending { it.note.createdTime } else group.sortedBy { it.note.createdTime }
                "Title" -> if (newestFirst) group.sortedBy { it.note.title.lowercase() } else group.sortedByDescending { it.note.title.lowercase() }
                "Project" -> if (newestFirst) group.sortedBy { it.projectName.orEmpty().lowercase() } else group.sortedByDescending { it.projectName.orEmpty().lowercase() }
                else -> if (newestFirst) group.sortedByDescending { it.note.lastEditedTime } else group.sortedBy { it.note.lastEditedTime }
            }
            NotesDisplayState(displayKey, panelNotes, sortGroup(pinned) + sortGroup(unpinned))
        }
        value = calculated
    }
    val displayReady = displayState.key?.matches(displayKey) == true
    val advancedFilteredNotes = if (displayReady) displayState.panelNotes else emptyList()
    val favoriteNotes = remember(advancedFilteredNotes) { advancedFilteredNotes.filter { it.note.isPinned } }
    val filtered = if (displayReady) displayState.visibleNotes else emptyList()

    fun openItem(item: NoteWithRelatedNames) {
        noteId = item.note.id
        if (item.note.isEncrypted && !unlockedIds.contains(item.note.id)) {
            pendingVaultAction = PendingVaultAction.Open(item.note.id)
            if (VaultCryptoManager.isVaultPinSet(context)) showUnlockPin = true else showSetPin = true
        } else page = NotesPage.DETAIL
    }
    fun openProjectPicker() { pickerReturnPage = page; page = NotesPage.PROJECT_PICKER }
    fun openTaskPicker() { if (page == NotesPage.DETAIL) editorTaskIds = currentNote?.linkedTaskIds().orEmpty().toSet(); pickerQuery = ""; pickerReturnPage = page; page = NotesPage.TASK_PICKER }
    fun openReminderPicker() {
        editorReminder = currentNote?.reminderTimeMillis ?: editorReminder
        editorReminderMode = currentNote?.reminderMode ?: editorReminderMode
        showReminderPicker = true
    }
    fun persistEditorDraft() {
        val id = noteId ?: UUID.randomUUID().toString().also { noteId = it }
        val old = notes.firstOrNull { it.note.id == id }?.note
        val stored = if (old?.isEncrypted == true) VaultCryptoManager.encryptNoteContent(editorBody) else editorBody
        val draft = (old ?: Note(id = id, title = editorTitle, content = stored, projectId = editorProjectId, taskId = editorTaskIds.firstOrNull(), reminderTimeMillis = editorReminder)).copy(
            title = editorTitle,
            content = stored,
            projectId = editorProjectId,
            taskId = editorTaskIds.firstOrNull(),
            taskIdsJson = editorTaskIds.takeIf { it.isNotEmpty() }?.let(::taskIdsToJson),
            reminderTimeMillis = editorReminder,
            reminderMode = editorReminderMode,
            isMockCall = editorReminderMode == ReminderManager.MODE_CALL,
            colorHex = editorColorHex
        )
        mainViewModel.upsertNoteDraft(draft)
        editorIsNew = false
        editorDirty = false
        editorHasSavedChanges = true
    }
    fun openLockFlow() {
        if ((page == NotesPage.EDITOR || page == NotesPage.LOCKED) && (editorDirty || editorIsNew)) {
            persistEditorDraft()
            page = NotesPage.GRID
        }
        val noteToChange = currentNote
        if (noteToChange?.isEncrypted == true) {
            pendingVaultAction = PendingVaultAction.Unlock(noteToChange.id)
            if (VaultCryptoManager.isVaultPinSet(context)) showUnlockPin = true else showSetPin = true
            return
        }
        lockTargetIds = if (selectedIds.isNotEmpty()) selectedIds else setOfNotNull(noteId)
        pendingVaultAction = PendingVaultAction.Lock(lockTargetIds)
        page = NotesPage.LOCK_CONFIRM
    }
    fun startEditor(item: NoteWithRelatedNames? = null, presetProjectId: String? = null) {
        noteId = item?.note?.id ?: UUID.randomUUID().toString()
        editorIsNew = item == null
        editorHasSavedChanges = false
        editorProjectId = item?.note?.projectId ?: presetProjectId
        editorColorHex = item?.note?.colorHex
        editorTaskIds = item?.note?.linkedTaskIds().orEmpty().toSet()
        editorReminder = item?.note?.reminderTimeMillis
        editorReminderMode = item?.note?.reminderMode ?: ReminderManager.MODE_NOTIFICATION
        editorTitle = item?.note?.title.orEmpty()
        editorBody = when {
            item == null -> ""
            item.note.isEncrypted -> VaultCryptoManager.decryptNoteContent(item.note.content)
            else -> item.note.content
        }
        editorDirty = false
        page = if (item?.note?.isEncrypted == true) NotesPage.LOCKED else NotesPage.EDITOR
    }
    fun saveEditor() {
        persistEditorDraft()
        page = NotesPage.DETAIL
    }
    fun closeEditor() {
        if (editorIsNew) {
            editorDirty = false
            page = NotesPage.GRID
        } else {
            if (editorDirty) persistEditorDraft()
            page = NotesPage.DETAIL
        }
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
        page = NotesPage.GRID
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
        page = NotesPage.DETAIL
        scope.launch { snackbar.showSnackbar("Note unlocked", duration = SnackbarDuration.Short) }
    }
    fun continueAfterVaultPin() {
        val action = pendingVaultAction
        pendingVaultAction = null
        when (action) {
            is PendingVaultAction.Open -> {
                unlockedIds = unlockedIds + action.noteId
                noteId = action.noteId
                page = NotesPage.DETAIL
            }
            is PendingVaultAction.Unlock -> unlockNotePermanently(action.noteId)
            is PendingVaultAction.Lock -> {
                finishLock(action.noteIds)
                selectedIds = emptySet()
                page = NotesPage.GRID
            }
            is PendingVaultAction.Delete -> finishDelete(action.notes)
            null -> Unit
        }
    }

    LaunchedEffect(initialAddNote, initialProjectId) {
        if (initialAddNote) { startEditor(presetProjectId = initialProjectId); onClearInitialAddNote() }
    }
    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) { startEditor(); onAutoFocusHandled() }
    }
    LaunchedEffect(page, editorTitle, editorBody, editorProjectId, editorTaskIds, editorReminder, editorReminderMode, editorColorHex, editorDirty, editorIsNew, noteId) {
        if ((page == NotesPage.EDITOR || page == NotesPage.LOCKED) && editorDirty && !editorIsNew) {
            delay(600)
            persistEditorDraft()
        }
    }
    LaunchedEffect(page, query) {
        if (page == NotesPage.SEARCH_RESULTS && query.length >= 2) {
            searchLoading = true
            delay(250)
            searchLoading = false
        }
    }
    LaunchedEffect(page) { mainViewModel.setTabFullscreenOpen(page !in setOf(NotesPage.GRID, NotesPage.LIST)) }
    DisposableEffect(Unit) { onDispose { mainViewModel.setTabFullscreenOpen(false) } }
    BackHandler(page != NotesPage.GRID && page != NotesPage.LIST && selectedTaskDetails == null && selectedProjectDetails == null) {
        when (page) {
            NotesPage.TASK_PICKER, NotesPage.PROJECT_PICKER -> page = pickerReturnPage
            NotesPage.SEARCH_START, NotesPage.SEARCH_RESULTS, NotesPage.SELECT, NotesPage.DETAIL -> page = NotesPage.GRID
            NotesPage.EDITOR, NotesPage.LOCKED -> closeEditor()
            else -> page = NotesPage.DETAIL
        }
    }

    val density = LocalDensity.current
    val statusBarResourceId = remember(context) { context.resources.getIdentifier("status_bar_height", "dimen", "android") }
    val statusBarInsetPx = remember(context, statusBarResourceId) {
        if (statusBarResourceId != 0) context.resources.getDimensionPixelSize(statusBarResourceId).toFloat() else 0f
    }
    val navigationInsetPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val configuration = LocalConfiguration.current
    val statusBarHeight = with(density) { statusBarInsetPx.toDp() }
    val gradientContentHeightPx = with(density) {
        (configuration.screenHeightDp.dp.toPx() - statusBarInsetPx - navigationInsetPx).coerceAtLeast(0f)
    }
    Box(Modifier.fillMaxSize().background(NotesTokens.Background)) {
        if (noteGradientVisible && statusBarHeight > 0.dp) {
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = -statusBarHeight).fillMaxWidth().height(statusBarHeight)
                    .drawBehind {
                        drawRect(NotesTokens.Background)
                        val noteAccent = noteAccentColor(statusBarNoteHex)
                        val isReadMode = page == NotesPage.DETAIL
                        drawRect(
                            Brush.radialGradient(
                                colors = if (isReadMode) {
                                    listOf(noteAccent.copy(alpha = .20f), noteAccent.copy(alpha = .07f), Color.Transparent)
                                } else {
                                    listOf(noteAccent.copy(alpha = .18f), Color.Transparent)
                                },
                                center = Offset(size.width * if (isReadMode) .28f else .3f, statusBarInsetPx - gradientContentHeightPx * if (isReadMode) .04f else .05f),
                                radius = size.width * 1.2f
                            )
                        )
                    }
            )
        }
        when (page) {
            NotesPage.GRID, NotesPage.LIST -> NotesHome(
                notes = advancedFilteredNotes,
                previews = notesFeed.previews,
                favorites = favoriteNotes,
                visible = filtered,
                isGrid = page == NotesPage.GRID,
                activeFilter = activeFilter,
                activeFilterCount = panelFilters.size + panelProjectFilters.size,
                query = query,
                // Keep the placeholder visible until both the database feed and the
                // background filter/sort pass are ready. Otherwise the empty state can
                // flash between skeletons and the first visible cards.
                isLoading = !notesLoaded || !displayReady,
                onQueryChange = { mainViewModel.setSearchQuery(it) },
                onSearch = { mainViewModel.setSearchQuery(""); page = NotesPage.SEARCH_START },
                onFilter = { activeFilter = it; mainViewModel.setNotesQuickFilter(it) },
                onFilterMenu = { showSort = true },
                onOpen = ::openItem,
                onFavorite = ::toggleFavorite,
                onLongPress = { item -> noteId = item.note.id; selectedIds = setOf(item.note.id); page = NotesPage.SELECT },
                onCreate = { startEditor() },
                onRecentOpen = { item -> openItem(item) }
            )
            NotesPage.SEARCH_START, NotesPage.SEARCH_RESULTS -> NotesSearch(
                page = page,
                query = query,
                recentSearches = recentSearches,
                notes = notes,
                tasks = allTasks,
                projects = projects,
                results = filtered,
                loading = searchLoading,
                onQuery = { mainViewModel.setSearchQuery(it); page = if (it.isBlank()) NotesPage.SEARCH_START else NotesPage.SEARCH_RESULTS },
                onSearchSubmit = mainViewModel::addRecentNoteSearch,
                onRecentSearch = { mainViewModel.setSearchQuery(it); page = NotesPage.SEARCH_RESULTS },
                onClearRecentSearches = mainViewModel::clearRecentNoteSearches,
                onBack = { mainViewModel.setSearchQuery(""); page = NotesPage.GRID },
                onOpen = ::openItem,
                onFilter = { activeFilter = it; mainViewModel.setNotesQuickFilter(it) },
                onProjectOpen = { project ->
                    mainViewModel.setSearchQuery("")
                    activeFilter = "All"
                    mainViewModel.setNotesQuickFilter("All")
                    mainViewModel.setNotesPanelFilters(emptySet())
                    mainViewModel.setNotesPanelProjectFilters(setOf(project.id))
                    page = NotesPage.GRID
                }
            )
            NotesPage.SELECT -> NotesSelection(
                notes = notes,
                selected = selectedIds,
                onBack = { page = NotesPage.GRID; selectedIds = emptySet() },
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
                    selectedIds = emptySet(); page = NotesPage.GRID
                },
                onMove = { pickerReturnPage = NotesPage.SELECT; page = NotesPage.PROJECT_PICKER },
                onDuplicate = { notes.filter { selectedIds.contains(it.note.id) }.forEach { item -> mainViewModel.createNote("${item.note.title} copy", if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content, item.note.projectId, item.note.taskId, item.note.colorHex) }; page = NotesPage.GRID; selectedIds = emptySet() },
                onDelete = { softDelete(notes.filter { selectedIds.contains(it.note.id) }) },
                onLock = { lockTargetIds = selectedIds; noteId = selectedIds.firstOrNull(); pendingVaultAction = PendingVaultAction.Lock(selectedIds); page = NotesPage.LOCK_CONFIRM }
            )
            NotesPage.DETAIL -> currentItem?.let { item ->
                val detailContent = if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content
                NotesDetail(
                item = item,
                linkedTasks = item.note.linkedTaskIds().mapNotNull { taskId -> allTasks.firstOrNull { it.task.id == taskId } },
                project = projects.firstOrNull { it.id == item.note.projectId },
                content = detailContent,
                accent = noteAccentColor(item.note.colorHex),
                onBack = { page = NotesPage.GRID },
                onEdit = { startEditor(item) },
                onMenu = { page = NotesPage.NOTE_MENU },
                onFavorite = { toggleFavorite(item) },
                onReminder = ::openReminderPicker,
                onLock = ::openLockFlow,
                onOpenTask = { selectedTaskDetails = it },
                onToggleTask = { task -> mainViewModel.updateTaskStatus(task.task.id, !task.task.status.equals("Done", true)) },
                onOpenProject = { project -> selectedProjectDetails = projectsWithStats.firstOrNull { it.project.id == project.id } },
                onToggleChecklist = { line ->
                    val note = item.note
                    val updated = toggleChecklistLine(detailContent, line)
                    if (updated != detailContent) {
                        mainViewModel.updateNote(note.copy(content = if (note.isEncrypted) VaultCryptoManager.encryptNoteContent(updated) else updated))
                    }
                }
            ) } ?: EmptyRoute("Choose a note from the list.", onBack = { page = NotesPage.GRID })
        NotesPage.EDITOR, NotesPage.LOCKED -> NotesEditor(
            title = editorTitle,
            isNew = editorIsNew,
                projectLabel = projects.firstOrNull { it.id == (currentNote?.projectId ?: editorProjectId) }?.name,
                taskLabel = editorTaskIds.mapNotNull { taskId -> allTasks.firstOrNull { it.task.id == taskId }?.task?.taskName }.let { names -> when { names.isEmpty() -> null; names.size == 1 -> names.first(); else -> "${names.first()} +${names.size - 1}" } },
                colorHex = editorColorHex,
            accent = noteAccentColor(editorColorHex),
                reminderTimeMillis = editorReminder,
                reminderMode = editorReminderMode,
                body = editorBody,
                locked = page == NotesPage.LOCKED,
                dirty = editorDirty,
                hasSavedChanges = editorHasSavedChanges,
                onTitle = { editorTitle = it; editorDirty = true },
                onBody = { editorBody = it; editorDirty = true },
            onColorClick = { showColorPicker = true },
            onReminder = ::openReminderPicker,
                onBack = ::closeEditor,
                onSave = ::saveEditor,
                onProject = ::openProjectPicker,
                onTask = ::openTaskPicker,
                onLock = ::openLockFlow
            )
            NotesPage.TASK_PICKER -> NotesPicker(
                title = "Link tasks", subtitle = "Select multiple tasks to link to this note.",
                query = pickerQuery, onQuery = { pickerQuery = it }, onClose = { page = pickerReturnPage },
                rows = listOf("No task" to null) + allTasks.filter { pickerQuery.isBlank() || it.task.taskName.contains(pickerQuery, true) }.map { it.task.taskName to it.task.id },
                selectedIds = editorTaskIds, projects = projects, tasks = allTasks, onSelect = { ids -> editorTaskIds = ids; currentNote?.let { mainViewModel.updateNote(it.copy(taskId = ids.firstOrNull(), taskIdsJson = ids.takeIf { it.isNotEmpty() }?.let(::taskIdsToJson))) }; if (pickerReturnPage == NotesPage.EDITOR || pickerReturnPage == NotesPage.LOCKED) editorDirty = true; pickerQuery = ""; page = pickerReturnPage }
            )
            NotesPage.PROJECT_PICKER -> NotesPicker(
                title = "Move to project", subtitle = "Move this note, or keep it independent.",
                query = pickerQuery, onQuery = { pickerQuery = it }, onClose = { pickerQuery = ""; page = pickerReturnPage },
                rows = listOf("No project" to null) + projects.filter { pickerQuery.isBlank() || it.name.contains(pickerQuery, true) }.map { it.name to it.id },
                selectedIds = setOfNotNull(currentNote?.projectId ?: editorProjectId), projects = projects, tasks = allTasks, onSelect = { ids ->
                    val id = ids.firstOrNull()
                    if (selectedIds.isNotEmpty() && pickerReturnPage == NotesPage.SELECT) {
                        val moved = notes.filter { selectedIds.contains(it.note.id) }
                        moved.forEach { mainViewModel.updateNote(it.note.copy(projectId = id)) }
                        scope.launch { if (snackbar.showSnackbar("Moved ${moved.size} notes", "Undo") == SnackbarResult.ActionPerformed) moved.forEach { mainViewModel.updateNote(it.note) } }
                        selectedIds = emptySet(); page = NotesPage.GRID
                    } else {
                        editorProjectId = id
                        currentNote?.let { old -> mainViewModel.updateNote(old.copy(projectId = id)); scope.launch { if (snackbar.showSnackbar("Project updated", "Undo") == SnackbarResult.ActionPerformed) mainViewModel.updateNote(old) } }
                        if (pickerReturnPage == NotesPage.EDITOR || pickerReturnPage == NotesPage.LOCKED) editorDirty = true
                        page = pickerReturnPage
                    }
                    pickerQuery = ""
                }
            )
            NotesPage.NOTE_MENU -> NotesManagement(
                note = currentNote,
                onClose = { page = NotesPage.DETAIL },
                onLock = ::openLockFlow,
                onDuplicate = { currentNote?.let { mainViewModel.createNote("${it.title} copy", if (it.isEncrypted) VaultCryptoManager.decryptNoteContent(it.content) else it.content, it.projectId, it.taskId, it.colorHex) }; page = NotesPage.GRID },
                onDelete = { currentItem?.let { softDelete(listOf(it)) } },
                onDetails = { showNoteDetails = true },
                onCopy = { currentItem?.let { clipboard.setText(AnnotatedString(if (it.note.isEncrypted) VaultCryptoManager.decryptNoteContent(it.note.content) else it.note.content)) }; page = NotesPage.DETAIL },
                onShare = { currentItem?.let { item ->
                    val text = "${item.note.title}\n\n${if (item.note.isEncrypted) VaultCryptoManager.decryptNoteContent(item.note.content) else item.note.content}"
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share note"))
                }; page = NotesPage.DETAIL }
            )
            NotesPage.LOCK_CONFIRM -> NotesLock(
                onClose = { pendingVaultAction = null; page = if (currentNote == null) NotesPage.GRID else NotesPage.DETAIL },
                onConfirm = {
                    val ids = lockTargetIds.ifEmpty { setOfNotNull(noteId) }
                    pendingVaultAction = PendingVaultAction.Lock(ids)
                    if (VaultCryptoManager.isVaultPinSet(context)) {
                        finishLock(ids)
                        selectedIds = emptySet()
                        pendingVaultAction = null
                        page = NotesPage.GRID
                    } else showSetPin = true
                }
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = NotesTokens.Space82)) { data ->
            val dragOffset = remember(data) { Animatable(0f) }
            val scope = rememberCoroutineScope()
            val screenWidthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
            LaunchedEffect(data) {
                delay(3_000)
                data.dismiss()
            }
            Snackbar(
                snackbarData = data,
                modifier = Modifier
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
                    ),
                shape = RoundedCornerShape(NotesTokens.Space14),
                containerColor = NotesTokens.SurfaceRaised,
                contentColor = NotesTokens.TextPrimary,
                actionColor = NotesTokens.AccentBlue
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
                        val selected = (layout == "Grid") == (page != NotesPage.LIST)
                        Surface(Modifier.weight(1f).height(NotesTokens.Space36).clickable {
                            page = if (layout == "Grid") NotesPage.GRID else NotesPage.LIST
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
    selectedProjectDetails?.let { projectWithStats ->
        ProjectDetailSheet(
            projectWithStats = projectWithStats,
            allTasks = allTasks,
            allNotes = notes,
            mainViewModel = mainViewModel,
            onDismiss = { selectedProjectDetails = null },
            onTaskStatusChange = mainViewModel::updateTaskStatus,
            onEditTask = { selectedProjectDetails = null; selectedTaskDetails = it },
            onAddTask = { selectedProjectDetails = null },
            onOpenNote = { selectedProjectDetails = null }
        )
    }
    selectedTaskDetails?.let { taskWithNames ->
        val taskSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTaskDetails = null },
            sheetState = taskSheetState,
            modifier = Modifier.statusBarsPadding(),
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            TaskSheetContent(
                taskToEdit = taskWithNames,
                onDismissRequest = { selectedTaskDetails = null },
                onSave = { original, name, description, startDate, endDate, projectId, priority, subtasksJson, reminderTime, reminderMode, startTime, endTime, recurrenceRule ->
                    if (original != null) mainViewModel.updateTask(
                        taskToUpdate = original,
                        newName = name,
                        newDescription = description,
                        newStartDate = startDate,
                        newEndDate = endDate,
                        newProjectId = projectId,
                        newPriority = priority,
                        newSubtasksJson = subtasksJson,
                        reminderTimeMillis = reminderTime,
                        reminderMode = reminderMode,
                        startTime = startTime,
                        endTime = endTime,
                        newRecurrenceRule = recurrenceRule
                    )
                    selectedTaskDetails = null
                },
                onDelete = { taskId -> mainViewModel.deleteTask(taskId); selectedTaskDetails = null },
                projects = projects
            )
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
            editorDirty = page == NotesPage.EDITOR || page == NotesPage.LOCKED
        },
        reminderTimeMillis = editorReminder,
        onReminderTimeChange = { time ->
            editorReminder = time
            currentNote?.let { mainViewModel.updateNote(it.copy(reminderTimeMillis = time, reminderMode = editorReminderMode, isMockCall = editorReminderMode == ReminderManager.MODE_CALL)) }
            editorDirty = page == NotesPage.EDITOR || page == NotesPage.LOCKED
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
private fun BoxScope.NotesHome(
    notes: List<NoteWithRelatedNames>, previews: Map<String, String>, favorites: List<NoteWithRelatedNames>, visible: List<NoteWithRelatedNames>,
    isGrid: Boolean, activeFilter: String, activeFilterCount: Int, query: String, isLoading: Boolean, onQueryChange: (String) -> Unit, onSearch: () -> Unit,
    onFilter: (String) -> Unit, onFilterMenu: () -> Unit,
    onOpen: (NoteWithRelatedNames) -> Unit, onFavorite: (NoteWithRelatedNames) -> Unit, onLongPress: (NoteWithRelatedNames) -> Unit, onCreate: () -> Unit, onRecentOpen: (NoteWithRelatedNames) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.PageHorizontal)) {
        Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space10, bottom = NotesTokens.Space10), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Notes", color = NotesTokens.TextPrimary, fontSize = NotesTokens.TitleSize, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.9).sp)
                Text(
                    if (isLoading) "Loading notes…" else "${notes.size} notes · ${favorites.size} ${if (favorites.size == 1) "favorite" else "favorites"}",
                    color = NotesTokens.TextTertiary,
                    fontSize = NotesTokens.Type12
                )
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
                            Text(if (isLoading) "—" else count.toString(), color = if (selected) NotesTokens.Background.copy(alpha = .65f) else NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(NotesTokens.Space7))
        if (isLoading) {
            if (isGrid) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(NotesTokens.GridGap),
                    verticalItemSpacing = NotesTokens.GridGap,
                    contentPadding = PaddingValues(top = NotesTokens.Space4, bottom = NotesTokens.Space104)
                ) {
                    items(6, key = { "notes_loading_$it" }) { index ->
                        NotesLoadingCard(Modifier.fillMaxWidth().height(if (index % 2 == 0) 132.dp else 156.dp))
                    }
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(top = NotesTokens.Space2, bottom = NotesTokens.Space104),
                    verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)
                ) {
                    items(6, key = { "notes_loading_$it" }) {
                        NotesLoadingCard(Modifier.fillMaxWidth().height(82.dp))
                    }
                }
            }
        } else if (isGrid) {
            val gridNotes = visible
            if (gridNotes.isEmpty()) NotesEmptyState(notes.isEmpty(), onCreate, Modifier.weight(1f)) else LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(NotesTokens.GridGap), verticalItemSpacing = NotesTokens.GridGap,
                contentPadding = PaddingValues(top = NotesTokens.Space4, bottom = NotesTokens.Space104)
            ) {
                items(gridNotes, key = { it.note.id }, contentType = { "note-card" }) { item ->
                    NotesNoteCard(
                        item, false, { onOpen(item) }, { onLongPress(item) }, { onFavorite(item) },
                        previewText = previews[item.note.id]
                    )
                }
            }
        } else {
            if (visible.isEmpty()) NotesEmptyState(notes.isEmpty(), onCreate, Modifier.weight(1f)) else LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(top = NotesTokens.Space2, bottom = NotesTokens.Space104),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)
            ) {
                items(visible, key = { it.note.id }, contentType = { "note-row" }) { item ->
                    NotesNoteRow(
                        item, false, { onOpen(item) }, { onLongPress(item) }, { onFavorite(item) },
                        previewText = previews[item.note.id]
                    )
                }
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
private fun NotesSearch(
    page: NotesPage,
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
        if (page == NotesPage.SEARCH_RESULTS && query.trim().length >= 2) {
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
        if (page == NotesPage.SEARCH_START || query.isBlank()) {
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
private fun NotesDetail(
    item: NoteWithRelatedNames,
    linkedTasks: List<TaskWithRelatedNames>,
    project: Project?,
    content: String,
    accent: Color,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMenu: () -> Unit,
    onFavorite: () -> Unit,
    onReminder: () -> Unit,
    onLock: () -> Unit,
    onOpenTask: (TaskWithRelatedNames) -> Unit,
    onToggleTask: (TaskWithRelatedNames) -> Unit,
    onOpenProject: (Project) -> Unit,
    onToggleChecklist: (Int) -> Unit
) {
    val scrollState = rememberScrollState()
    val words = remember(content) { content.trim().split(NoteWordBoundaryPattern).count { it.isNotBlank() } }
    val title = item.note.title.ifBlank { "Untitled" }
    val titleParts = title.trim().split(NoteWordBoundaryPattern)
    val titleWithAccent = remember(title, accent) {
        buildAnnotatedString {
            val finalWord = titleParts.lastOrNull().orEmpty()
            val prefix = title.removeSuffix(finalWord)
            append(prefix)
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.ExtraBold)) { append(finalWord) }
        }
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = .20f), accent.copy(alpha = .07f), Color.Transparent),
                    center = Offset(size.width * .28f, -size.height * .04f),
                    radius = size.width * 1.2f
                )
            )
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = NotesTokens.PageHorizontal, vertical = NotesTokens.Space6),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)
            ) {
                NotesTopIcon(Icons.Default.ArrowBack, "Back to notes", onBack)
                Spacer(Modifier.weight(1f))
                NotesTopIcon(
                    reminderNoteIcon(item.note.reminderMode),
                    if (item.note.reminderTimeMillis == null) "Set reminder" else "Change reminder",
                    onReminder,
                    if (item.note.reminderTimeMillis == null) NotesTokens.TextSecondary else accent
                )
                NotesTopIcon(if (item.note.isEncrypted) Icons.Default.Lock else Icons.Default.LockOpen, if (item.note.isEncrypted) "Unlock note" else "Lock note", onLock, if (item.note.isEncrypted) NotesTokens.AccentBlue else NotesTokens.TextSecondary)
                NotesTopIcon(if (item.note.isPinned) Icons.Default.Favorite else Icons.Default.FavoriteBorder, if (item.note.isPinned) "Remove favorite" else "Add favorite", onFavorite, if (item.note.isPinned) NotesTokens.HeartActive else NotesTokens.HeartInactive)
                NotesTopIcon(Icons.Default.Edit, "Edit note", onEdit)
                NotesTopIcon(Icons.Default.MoreVert, "Note options", onMenu)
            }

            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = NotesTokens.PageHorizontal).padding(top = NotesTokens.Space10)) {
                    item.projectName?.takeIf(String::isNotBlank)?.let { projectName ->
                        Text(projectName.uppercase(), color = accent, fontSize = NotesTokens.Type10_5, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, modifier = if (project != null) Modifier.clickable { onOpenProject(project) } else Modifier)
                        Spacer(Modifier.height(NotesTokens.Space6))
                    }
                    Text(titleWithAccent, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type30, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.8).sp)
                    Text(
                        "${noteMonthDay(item.note.createdTime)} · $words ${if (words == 1) "word" else "words"} · ${((words + 199) / 200).coerceAtLeast(1)} min read" +
                            if (item.note.reminderTimeMillis == null) " · Edited ${noteEditedTime(item.note.lastEditedTime)}" else "",
                        color = NotesTokens.TextTertiary,
                        fontSize = NotesTokens.Type12,
                        modifier = Modifier.padding(top = NotesTokens.Space6)
                    )
                }

                Column(
                    Modifier.fillMaxWidth().padding(horizontal = NotesTokens.PageHorizontal),
                    verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        item.note.reminderTimeMillis?.let { reminder ->
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                                Icon(reminderNoteIcon(item.note.reminderMode), null, tint = accent, modifier = Modifier.size(NotesTokens.Space14))
                                Text("${noteMonthDay(reminder)} · ${noteClockTime(reminder)}", color = accent, fontSize = NotesTokens.Type11_5, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } ?: Spacer(Modifier.weight(1f))
                        if (item.note.reminderTimeMillis != null) {
                            Text("Edited ${noteEditedTime(item.note.lastEditedTime)}", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, maxLines = 1)
                        }
                    }
                    val doneCount = linkedTasks.count { it.task.status.equals("Done", true) }
                    var linkedTasksExpanded by remember(item.note.id) { mutableStateOf(true) }
                    var showAllLinkedTasks by remember(item.note.id) { mutableStateOf(false) }
                    if (linkedTasks.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().clickable { linkedTasksExpanded = !linkedTasksExpanded }.padding(vertical = NotesTokens.Space3),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("LINKED TASKS", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10_5, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            Spacer(Modifier.weight(1f))
                            Text("$doneCount of ${linkedTasks.size} done", color = accent, fontSize = NotesTokens.Type10_5, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.KeyboardArrowDown, null, tint = NotesTokens.TextTertiary, modifier = Modifier.padding(start = NotesTokens.Space4).size(NotesTokens.Space15).graphicsLayer(rotationZ = if (linkedTasksExpanded) 180f else 0f))
                        }
                    }
                    if (linkedTasksExpanded && linkedTasks.isNotEmpty()) {
                        val shownTasks = if (showAllLinkedTasks) linkedTasks else linkedTasks.take(3)
                        Column(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                            shownTasks.forEach { linkedTask ->
                                val task = linkedTask.task
                                val completed = task.status.equals("Done", true)
                                val priorityColor = when (task.priority.lowercase()) {
                                    "high", "must do" -> Color(0xFFEF6B72)
                                    "low", "nice to do" -> NotesTokens.OkGreen
                                    else -> NotesTokens.SearchMatch
                                }
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space48).clickable { onOpenTask(linkedTask) },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
                                ) {
                                    Surface(
                                        Modifier.size(NotesTokens.Space36).clickable { onToggleTask(linkedTask) },
                                        color = NotesTokens.SurfaceRaised,
                                        shape = RoundedCornerShape(NotesTokens.Space10)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                if (completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                if (completed) "Mark incomplete" else "Mark complete",
                                                tint = if (completed) NotesTokens.OkGreen else NotesTokens.AccentBlue,
                                                modifier = Modifier.size(NotesTokens.Space20)
                                            )
                                        }
                                    }
                                    Box(Modifier.width(3.dp).height(22.dp).clip(CircleShape).background(priorityColor))
                                    Text(task.taskName, color = if (completed) NotesTokens.TextTertiary else NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(taskDueLabel(task.dueStartDate), color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10_5, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (linkedTasksExpanded && linkedTasks.size > 3) {
                        Row(
                            Modifier.clickable { showAllLinkedTasks = !showAllLinkedTasks }.padding(start = NotesTokens.Space30, top = NotesTokens.Space2, bottom = NotesTokens.Space2),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, null, tint = accent, modifier = Modifier.size(NotesTokens.Space16).graphicsLayer(rotationZ = if (showAllLinkedTasks) 180f else 0f))
                            Text(
                                if (showAllLinkedTasks) "Show less" else "Show ${linkedTasks.size - 3} more tasks",
                                color = accent,
                                fontSize = NotesTokens.Type10_5,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().padding(horizontal = NotesTokens.PageHorizontal).height(1.dp).background(Brush.horizontalGradient(listOf(accent.copy(alpha = .72f), accent.copy(alpha = .22f), NotesTokens.Hairline))))

                NoteReadBody(content = content, accent = accent, modifier = Modifier.fillMaxWidth().padding(horizontal = NotesTokens.PageHorizontal), onToggleChecklist = onToggleChecklist)

                Spacer(Modifier.height(NotesTokens.Space64))
            }
        }

    }
}

private fun noteAccentColor(noteColorHex: String?): Color {
    val parsed = noteColorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
    if (parsed != null) {
        return when {
            parsed.luminance() < .22f -> NotesTokens.AccentBlue
            parsed.luminance() > .9f -> NotesTokens.TextPrimary
            else -> parsed
        }
    }
    return NotesTokens.TextPrimary
}

private fun parseNoteColor(hex: String): Color? =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()

private fun taskDueLabel(date: String?): String {
    if (date.isNullOrBlank()) return ""
    return runCatching {
        val due = java.time.LocalDate.parse(date.take(10))
        val today = java.time.LocalDate.now()
        when (due) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> due.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", java.util.Locale.getDefault()))
        }
    }.getOrDefault(date.take(10))
}

private fun Note.linkedTaskIds(): List<String> {
    val stored = taskIdsJson?.let { json ->
        runCatching {
            JSONArray(json).let { array ->
                (0 until array.length()).mapNotNull { index -> array.optString(index).takeIf(String::isNotBlank) }
            }
        }.getOrNull()
    }.orEmpty()
    return stored.ifEmpty { listOfNotNull(taskId) }.distinct()
}

private fun taskIdsToJson(ids: Set<String>): String = JSONArray().apply { ids.forEach { put(it) } }.toString()

private fun pickerDateLabel(date: String?): String? {
    if (date.isNullOrBlank()) return null
    val isoDate = date.take(10)
    return runCatching {
        java.time.LocalDate.parse(isoDate).format(java.time.format.DateTimeFormatter.ofPattern("MMM d", java.util.Locale.getDefault()))
    }.getOrDefault(date)
}

private fun noteMonthDay(timeMillis: Long): String =
    java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(timeMillis))

private fun noteClockTime(timeMillis: Long): String =
    java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(timeMillis))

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
private fun noteContainsImage(content: String): Boolean = NoteImageMarkdownPattern.containsMatchIn(content) || content.contains("content://", ignoreCase = true)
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

private val NoteChecklistPreviewPattern = Regex("""(?m)^[ \t]*(?:[-*•][ \t]+)?\[( |x|X)](?:[ \t]|$)""")
private val NoteBlockPreviewPattern = Regex("""(?m)^(?:#{1,3} |> )""")
private val NoteDividerPreviewPattern = Regex("""(?m)^-{3,}[ \t]*$""")
private val NoteFencePreviewPattern = Regex("""(?m)^[ \t]*```.*$""")

@Suppress("DEPRECATION")
private val NotesEditorTextToolbar = object : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun showMenu(
        rect: androidx.compose.ui.geometry.Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit
    override fun hide() = Unit
}

private fun noteReadableMarkdown(source: String): String = source
    .replace(NoteFencePreviewPattern, "")
    .replace(NoteDividerPreviewPattern, "")
    .replace(NoteBlockPreviewPattern, "")
    .replace(NoteMarkdownImageContentPattern, "▧ $1")
    .replace(NoteMarkdownImagePattern, "▧ $1")
    .replace(NoteMarkdownLinkPattern, "$1")
    .replace(NoteMarkdownBoldItalicPattern, "$1")
    .replace(NoteMarkdownBoldPattern, "$1")
    .replace(NoteMarkdownItalicPattern, "$1")
    .replace(NoteMarkdownStrikePattern, "$1")
    .replace(NoteMarkdownUnderlinePattern, "$1")
    .replace(NoteMarkdownInlineCodePattern, "$1")
    .replace(NoteChecklistPreviewPattern) { if (it.groupValues[1] == " ") "☐ " else "☑ " }
    .replace(NoteMarkdownBulletPattern, "• ")
    .replace(NoteMarkdownCheckboxPattern, "☐ ")


// ---- 1. shared patterns + line helpers ---------------------------------------------
// Canonical stored formats:  "- item"   "- [ ] item"   "- [x] item"   **bold**   *italic*
// Legacy "• item" and "[ ] item" (what the old toolbar inserted) are still read and normalised on toggle.

private val ChecklistPrefix = Regex("""^(\s*)(?:- )?\[( |x|X)](?: |$)""")
private val BulletPrefix = Regex("""^(\s*)(?:- |• )""")
private val HeadingPrefix = Regex("""^(#{1,3}) """)
private val QuotePrefix = Regex("""^> """)

private enum class LineKind { NONE, BULLET, CHECK }

/** Returns the list kind of [line] and the length of its prefix (indent included). */
private fun lineKind(line: String): Pair<LineKind, Int> {
    ChecklistPrefix.find(line)?.let { return LineKind.CHECK to (it.range.last + 1) }
    BulletPrefix.find(line)?.let { return LineKind.BULLET to (it.range.last + 1) }
    return LineKind.NONE to 0
}

private fun blockPrefixLen(line: String): Int {
    val (kind, prefix) = lineKind(line)
    if (kind != LineKind.NONE) return prefix
    HeadingPrefix.find(line)?.let { return it.range.last + 1 }
    QuotePrefix.find(line)?.let { return it.range.last + 1 }
    return 0
}

private fun fenceRanges(text: String): List<Pair<Int, Int>> {
    val result = mutableListOf<Pair<Int, Int>>()
    var open = -1
    var pos = 0
    while (true) {
        val newline = text.indexOf('\n', pos)
        val end = if (newline < 0) text.length else newline
        if (text.substring(pos, end).trimStart().startsWith("```")) {
            if (open < 0) open = pos else { result += open to end; open = -1 }
        }
        if (newline < 0) break
        pos = newline + 1
    }
    if (open >= 0) result += open to text.length
    return result
}

private fun isInFence(text: String, offset: Int): Boolean = fenceRanges(text).any { offset >= it.first && offset <= it.second }

private val NoteEditorTokenPattern = Regex(
    """^([ \t]*)(?:- )?\[( |x|X)](?: |$)|^[ \t]*[-•] |\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|(?<!\*)\*(.+?)(?<!\*)\*(?!\*)|~~(.+?)~~|<u>(.+?)</u>|`([^`\n]+)`|!\[([^]]*)]\([^)]*\)|\[([^]]+)]\([^)]*\)|^(#{1,3}) |^(>) |^(---)[ \t]*$""",
    RegexOption.MULTILINE
)
// groups: 1 indent, 2 check char, 3 bold+italic, 4 bold, 5 italic, 6 strike, 7 underline, 8 inline code, 9 image alt, 10 link, 11 heading, 12 quote, 13 divider

private val NoteInlinePattern = Regex("""\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|(?<!\*)\*(.+?)(?<!\*)\*(?!\*)|~~(.+?)~~|<u>(.+?)</u>|`([^`\n]+)`|!\[([^]]*)]\([^)]*\)|\[([^]]+)]\(([^)]*)\)""")
// groups: 1 bold+italic, 2 bold, 3 italic, 4 strike, 5 underline, 6 inline code, 7 image alt, 8 link text, 9 url

// ---- 2. visual transformation (editor) ---------------------------------------------
// Fix: the old version mapped offsets proportionally, so the caret could land inside hidden "**"/URL
// text. Now: bold/italic/link content maps 1:1, markers collapse to the nearest edge, and atomic
// tokens (list prefix, checkbox, image) snap to their start/end. List prefixes now render too.

internal fun noteMarkdownVisualTransformation(dividerLength: Int): VisualTransformation = VisualTransformation { source ->
    val raw = source.text
    val out = AnnotatedString.Builder()
    val s2o = IntArray(raw.length + 1)
    val o2s = ArrayList<Int>(raw.length + 1).apply { add(0) }
    val lineStyles = mutableListOf<Triple<Int, Int, SpanStyle>>()

    fun styled(base: Int, style: SpanStyle?) {
        if (style != null && out.length > base) out.addStyle(style, base, out.length)
    }
    fun identity(start: Int, end: Int, inheritedStyle: SpanStyle? = null) {
        if (end <= start) return
        val base = out.length
        for (i in 0..(end - start)) s2o[start + i] = base + i
        out.append(raw.substring(start, end))
        styled(base, inheritedStyle)
        for (i in 1..(end - start)) o2s.add(start + i)
    }
    fun atomic(start: Int, end: Int, visible: String, style: SpanStyle?, inheritedStyle: SpanStyle = SpanStyle()) {
        val base = out.length
        s2o[start] = base
        for (i in (start + 1)..end) s2o[i] = base + visible.length
        out.append(visible)
        styled(base, if (style == null) inheritedStyle else mergeInlineStyle(inheritedStyle, style))
        for (k in 1..visible.length) o2s.add(if (k * 2 < visible.length) start else end)
    }

    lateinit var tokenize: (Int, Int, SpanStyle) -> Unit
    fun wrappedNested(start: Int, end: Int, prefix: Int, suffix: Int, style: SpanStyle, inheritedStyle: SpanStyle) {
        val base = out.length
        val contentStart = start + prefix
        val contentEnd = end - suffix
        for (i in start..contentStart) s2o[i] = base
        tokenize(contentStart, contentEnd, mergeInlineStyle(inheritedStyle, style))
        val visibleEnd = out.length
        for (i in contentEnd..end) s2o[i] = visibleEnd
        if (o2s.isNotEmpty()) o2s[o2s.lastIndex] = end
    }

    fun lineEnd(from: Int): Int = raw.indexOf('\n', from).let { if (it < 0) raw.length else it }
    tokenize = fun(regionStart: Int, regionEnd: Int, inheritedStyle: SpanStyle) {
        if (regionEnd <= regionStart) return
        val region = raw.substring(regionStart, regionEnd)
        var cursor = regionStart
        NoteEditorTokenPattern.findAll(region).forEach { m ->
            val start = regionStart + m.range.first
            val end = regionStart + m.range.last + 1
            if (start < cursor) return@forEach
            identity(cursor, start, inheritedStyle)
            when {
                m.groups[2] != null -> {
                    val checked = m.groups[2]!!.value != " "
                    atomic(start, end, m.groups[1]!!.value + if (checked) "☑ " else "☐ ",
                        SpanStyle(color = if (checked) NotesTokens.OkGreen else NotesTokens.TextSecondary), inheritedStyle)
                }
                m.groups[3] != null -> wrappedNested(start, end, 3, 3, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), inheritedStyle)
                m.groups[4] != null -> wrappedNested(start, end, 2, 2, SpanStyle(fontWeight = FontWeight.Bold), inheritedStyle)
                m.groups[5] != null -> wrappedNested(start, end, 1, 1, SpanStyle(fontStyle = FontStyle.Italic), inheritedStyle)
                m.groups[6] != null -> wrappedNested(start, end, 2, 2, SpanStyle(textDecoration = TextDecoration.LineThrough), inheritedStyle)
                m.groups[7] != null -> wrappedNested(start, end, 3, 4, SpanStyle(textDecoration = TextDecoration.Underline), inheritedStyle)
                m.groups[8] != null -> wrappedNested(start, end, 1, 1, SpanStyle(fontFamily = FontFamily.Monospace, background = NotesTokens.SurfaceRaised), inheritedStyle)
                m.groups[9] != null -> atomic(start, end, "▧ ${m.groups[9]!!.value.ifBlank { "Image" }}", SpanStyle(color = NotesTokens.AccentBlue), inheritedStyle)
                m.groups[10] != null -> {
                    val label = m.groups[10]!!.value
                    wrappedNested(start, end, 1, end - start - 1 - label.length,
                        SpanStyle(color = NotesTokens.AccentBlue, textDecoration = TextDecoration.Underline), inheritedStyle)
                }
                m.groups[11] != null -> {
                    val contentStart = end
                    for (i in start..end) s2o[i] = out.length
                    o2s[o2s.lastIndex] = end
                    val size = when (m.groups[11]!!.value.length) { 1 -> 21.sp; 2 -> 18.sp; else -> 16.5.sp }
                    lineStyles += Triple(contentStart, lineEnd(contentStart), mergeInlineStyle(inheritedStyle, SpanStyle(fontSize = size, fontWeight = FontWeight.Bold)))
                }
                m.groups[12] != null -> {
                    atomic(start, end, "▎ ", SpanStyle(color = NotesTokens.TextTertiary), inheritedStyle)
                    lineStyles += Triple(end, lineEnd(end), mergeInlineStyle(inheritedStyle, SpanStyle(fontStyle = FontStyle.Italic, color = NotesTokens.TextSecondary)))
                }
                m.groups[13] != null -> atomic(start, end, "─".repeat(dividerLength), SpanStyle(color = NotesTokens.TextFaint), inheritedStyle)
                else -> atomic(start, end, m.value.takeWhile { it == ' ' || it == '\t' } + "• ", null, inheritedStyle)
            }
            cursor = end
        }
        identity(cursor, regionEnd, inheritedStyle)
    }

    var cursor = 0
    fenceRanges(raw).forEach { (fenceStart, fenceEnd) ->
        tokenize(cursor, fenceStart, SpanStyle())
        val base = out.length
        identity(fenceStart, fenceEnd)
        if (out.length > base) out.addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = NotesTokens.SurfaceRaised), base, out.length)
        cursor = fenceEnd
    }
    tokenize(cursor, raw.length, SpanStyle())
    lineStyles.forEach { (start, end, style) ->
        val transformedStart = s2o[start].coerceIn(0, out.length)
        val transformedEnd = s2o[end].coerceIn(0, out.length)
        if (transformedEnd > transformedStart) out.addStyle(style, transformedStart, transformedEnd)
    }

    TransformedText(
        out.toAnnotatedString(),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = s2o[offset.coerceIn(0, raw.length)].coerceIn(0, out.length)
            override fun transformedToOriginal(offset: Int): Int = o2s[offset.coerceIn(0, o2s.lastIndex)].coerceIn(0, raw.length)
        }
    )
}

// ---- 3. text-edit logic (pure functions) -------------------------------------------

/** Bold/italic. Toggles off when already wrapped, wraps each line separately for multi-line selections. */
internal fun toggleWrap(v: TextFieldValue, marker: String, placeholder: String): TextFieldValue {
    val text = v.text
    val s = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val e = maxOf(v.selection.start, v.selection.end).coerceIn(s, text.length)
    val bold = marker == "**"

    fun nextMarkerCount(current: Int): Int = if (bold) when (current) {
        1 -> 3 // italic -> bold + italic
        2 -> 0 // bold -> plain
        3 -> 1 // bold + italic -> italic
        else -> 2
    } else when (current) {
        1 -> 0 // italic -> plain
        2 -> 3 // bold -> bold + italic
        3 -> 2 // bold + italic -> bold
        else -> 1
    }

    fun formattedRange(replaceStart: Int, replaceEnd: Int, contentStart: Int, contentEnd: Int, target: Int): TextFieldValue {
        val content = text.substring(contentStart, contentEnd)
        val updated = text.substring(0, replaceStart) + "*".repeat(target) + content + "*".repeat(target) + text.substring(replaceEnd)
        val selectedStart = replaceStart + target
        return TextFieldValue(updated, TextRange(selectedStart, selectedStart + content.length))
    }

    // A collapsed caret inside existing Markdown toggles the mark around that word. Otherwise
    // create a selected placeholder so typing replaces the label while retaining the markers.
    if (s == e) {
        val match = NoteInlinePattern.findAll(text).firstOrNull { candidate ->
            val isFormat = candidate.groups[1] != null || candidate.groups[2] != null || candidate.groups[3] != null
            isFormat && s in candidate.range.first..candidate.range.last
        }
        if (match != null) {
            val current = when {
                match.groups[1] != null -> 3
                match.groups[2] != null -> 2
                else -> 1
            }
            val prefix = current
            val contentStart = match.range.first + prefix
            val contentEnd = match.range.last + 1 - prefix
            val target = nextMarkerCount(current)
            val updated = text.substring(0, match.range.first) + "*".repeat(target) +
                text.substring(contentStart, contentEnd) + "*".repeat(target) + text.substring(match.range.last + 1)
            val relativeCaret = (s - contentStart).coerceIn(0, contentEnd - contentStart)
            return TextFieldValue(updated, TextRange(match.range.first + target + relativeCaret))
        }
        val inner = placeholder
        return TextFieldValue(text.replaceRange(s, e, marker + inner + marker), TextRange(s + marker.length, s + marker.length + inner.length))
    }

    val selected = text.substring(s, e)
    if (selected.contains('\n')) {
        val updatedLines = selected.split('\n').map { line ->
            if (line.isBlank()) line else {
                val leading = line.takeWhile { it == '*' }.length
                val trailing = line.takeLastWhile { it == '*' }.length
                val current = if (leading == trailing && leading in 1..3 && line.length >= leading * 2) leading else 0
                val content = if (current == 0) line else line.substring(current, line.length - current)
                val target = nextMarkerCount(current)
                "*".repeat(target) + content + "*".repeat(target)
            }
        }.joinToString("\n")
        return TextFieldValue(text.replaceRange(s, e, updatedLines), TextRange(s, s + updatedLines.length))
    }

    // A selection made over already-rendered formatted text can include its hidden markers.
    // Handle that as well as selections whose markers sit just outside the selected range.
    val selectedLeading = selected.takeWhile { it == '*' }.length
    val selectedTrailing = selected.takeLastWhile { it == '*' }.length
    val selectedIsWrapped = selectedLeading == selectedTrailing && selectedLeading in 1..3 && selected.length >= selectedLeading * 2
    val leadingStars = text.substring(0, s).takeLastWhile { it == '*' }.length
    val trailingStars = text.substring(e).takeWhile { it == '*' }.length
    val current = when {
        selectedIsWrapped -> selectedLeading
        leadingStars == trailingStars && leadingStars in 1..3 -> leadingStars
        else -> 0
    }
    val target = nextMarkerCount(current)
    val replaceStart = if (selectedIsWrapped) s else s - current
    val replaceEnd = if (selectedIsWrapped) e else e + current
    val contentStart = if (selectedIsWrapped) s + current else s
    val contentEnd = if (selectedIsWrapped) e - current else e
    return formattedRange(replaceStart, replaceEnd, contentStart, contentEnd, target)
}

internal fun toggleDelimitedStyle(v: TextFieldValue, opening: String, closing: String, placeholder: String): TextFieldValue {
    val text = v.text
    val start = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val end = maxOf(v.selection.start, v.selection.end).coerceIn(start, text.length)
    if (start == end) {
        val insert = opening + placeholder + closing
        return TextFieldValue(text.replaceRange(start, end, insert), TextRange(start + opening.length, start + opening.length + placeholder.length))
    }
    val selected = text.substring(start, end)
    if (selected.contains('\n')) {
        val formatted = selected.split('\n').joinToString("\n") { line ->
            if (line.isBlank()) line else if (line.length >= opening.length + closing.length &&
                line.startsWith(opening) && line.endsWith(closing)) {
                line.substring(opening.length, line.length - closing.length)
            } else opening + line + closing
        }
        return TextFieldValue(text.replaceRange(start, end, formatted), TextRange(start, start + formatted.length))
    }
    if (selected.length >= opening.length + closing.length && selected.startsWith(opening) && selected.endsWith(closing)) {
        val unwrapped = selected.substring(opening.length, selected.length - closing.length)
        return TextFieldValue(text.replaceRange(start, end, unwrapped), TextRange(start, start + unwrapped.length))
    }
    val alreadyWrapped = start >= opening.length && text.substring(start - opening.length, start) == opening && text.startsWith(closing, end)
    if (alreadyWrapped) {
        val updated = text.removeRange(end, end + closing.length).removeRange(start - opening.length, start)
        val newStart = start - opening.length
        return TextFieldValue(updated, TextRange(newStart, newStart + selected.length))
    }
    val wrapped = opening + selected + closing
    return TextFieldValue(text.replaceRange(start, end, wrapped), TextRange(start + opening.length, start + opening.length + selected.length))
}

/** Bullet / checklist toolbar buttons: act on every line touched by the selection, toggle off if all already have [kind]. */
private fun applyLinePrefix(v: TextFieldValue, kind: LineKind): TextFieldValue {
    val text = v.text
    val selStart = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val selEnd = maxOf(v.selection.start, v.selection.end).coerceIn(selStart, text.length)
    val effEnd = if (selEnd > selStart && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val blockStart = text.lastIndexOf('\n', selStart - 1).let { if (it < 0) 0 else it + 1 }
    val blockEnd = text.indexOf('\n', effEnd).let { if (it < 0) text.length else it }
    val lines = text.substring(blockStart, blockEnd).split('\n')
    val allHave = lines.all { lineKind(it).first == kind }
    val newPrefix = if (kind == LineKind.CHECK) "- [ ] " else "- "

    val out = StringBuilder()
    var oldPos = blockStart
    var newSelStart = -1
    var newSelEnd = -1
    lines.forEachIndexed { i, line ->
        val (k, plen) = lineKind(line)
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val oldPrefixEnd = if (k == LineKind.NONE) indent.length else plen
        val body = line.substring(oldPrefixEnd)
        val prefixText = if (allHave) indent else indent + newPrefix
        val newLineStart = out.length
        out.append(prefixText).append(body)
        fun map(o: Int): Int {
            val rel = o - oldPos
            return newLineStart + if (rel <= oldPrefixEnd) prefixText.length else rel - oldPrefixEnd + prefixText.length
        }
        if (newSelStart < 0 && selStart in oldPos..(oldPos + line.length)) newSelStart = map(selStart)
        if (newSelEnd < 0 && selEnd in oldPos..(oldPos + line.length)) newSelEnd = map(selEnd)
        if (i < lines.lastIndex) out.append('\n')
        oldPos += line.length + 1
    }
    if (newSelStart < 0) newSelStart = out.length
    if (newSelEnd < 0) newSelEnd = out.length
    val updated = text.substring(0, blockStart) + out + text.substring(blockEnd)
    return TextFieldValue(updated, TextRange(blockStart + newSelStart, blockStart + newSelEnd))
}

private fun applyBlockPrefix(v: TextFieldValue, newPrefix: String?): TextFieldValue {
    val text = v.text
    val selStart = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val selEnd = maxOf(v.selection.start, v.selection.end).coerceIn(selStart, text.length)
    val effectiveEnd = if (selEnd > selStart && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val blockStart = text.lastIndexOf('\n', selStart - 1).let { if (it < 0) 0 else it + 1 }
    val blockEnd = text.indexOf('\n', effectiveEnd).let { if (it < 0) text.length else it }
    val lines = text.substring(blockStart, blockEnd).split('\n')
    val keepIndent = newPrefix?.startsWith("- ") == true
    fun has(line: String) = when (newPrefix) {
        null -> false
        "- [ ] " -> lineKind(line).first == LineKind.CHECK
        "- " -> lineKind(line).first == LineKind.BULLET
        else -> line.startsWith(newPrefix)
    }
    val removePrefix = lines.all(::has)
    val output = StringBuilder()
    var oldPosition = blockStart
    var newSelectionStart = -1
    var newSelectionEnd = -1
    lines.forEachIndexed { index, line ->
        val oldPrefixLength = blockPrefixLen(line)
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val newLinePrefix = if (removePrefix) {
            if (keepIndent) indent else ""
        } else {
            (if (keepIndent) indent else "") + (newPrefix ?: "")
        }
        val content = line.substring(oldPrefixLength)
        val newLineStart = output.length
        output.append(newLinePrefix).append(content)
        fun map(offset: Int): Int {
            val relative = offset - oldPosition
            return newLineStart + if (relative <= oldPrefixLength) newLinePrefix.length else relative - oldPrefixLength + newLinePrefix.length
        }
        if (newSelectionStart < 0 && selStart in oldPosition..(oldPosition + line.length)) newSelectionStart = map(selStart)
        if (newSelectionEnd < 0 && selEnd in oldPosition..(oldPosition + line.length)) newSelectionEnd = map(selEnd)
        if (index < lines.lastIndex) output.append('\n')
        oldPosition += line.length + 1
    }
    if (newSelectionStart < 0) newSelectionStart = output.length
    if (newSelectionEnd < 0) newSelectionEnd = output.length
    val updated = text.substring(0, blockStart) + output + text.substring(blockEnd)
    return TextFieldValue(updated, TextRange(blockStart + newSelectionStart, blockStart + newSelectionEnd))
}

private fun insertBlock(v: TextFieldValue, block: String, caretInBlock: Int = block.length + 1): TextFieldValue {
    val text = v.text
    val caret = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', caret).let { if (it < 0) text.length else it }
    val blank = text.substring(lineStart, lineEnd).isBlank()
    val replaceStart = if (blank) lineStart else lineEnd
    val before = if (blank) "" else "\n"
    val after = if (lineEnd >= text.length) "\n" else ""
    val updated = text.substring(0, replaceStart) + before + block + after + text.substring(lineEnd)
    return TextFieldValue(updated, TextRange((replaceStart + before.length + caretInBlock).coerceIn(0, updated.length)))
}

private fun startSlash(v: TextFieldValue): TextFieldValue {
    val text = v.text
    val caret = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', caret).let { if (it < 0) text.length else it }
    val blank = text.substring(lineStart, lineEnd).isBlank()
    val position = if (blank) caret else lineEnd
    val insertion = if (blank) "/" else "\n/"
    return TextFieldValue(text.substring(0, position) + insertion + text.substring(position), TextRange(position + insertion.length))
}

private fun isPlainEnter(old: TextFieldValue, new: TextFieldValue): Boolean {
    if (!new.selection.collapsed) return false
    val caret = new.selection.start
    return new.text.length == old.text.length + 1 && caret > 0 && new.text[caret - 1] == '\n' &&
        old.text == new.text.removeRange(caret - 1, caret)
}

internal fun moveTrailingSpaceOutsideInlineFormat(previous: TextFieldValue, edited: TextFieldValue): TextFieldValue {
    if (!edited.selection.collapsed) return edited
    val caret = edited.selection.start
    if (caret <= 0 || edited.text[caret - 1] != ' ' ||
        previous.text != edited.text.removeRange(caret - 1, caret)) return edited
    val closing = listOf("***", "**", "~~", "</u>", "`", "*")
        .firstOrNull { edited.text.startsWith(it, caret) } ?: return edited
    val beforeSpace = edited.text.substring(0, caret - 1)
    val afterClosing = edited.text.substring(caret + closing.length)
    val updated = beforeSpace + closing + " " + afterClosing
    return TextFieldValue(updated, TextRange(beforeSpace.length + closing.length + 1))
}

/** Enter on a list line continues the list; Enter on an empty item ends it. Backspace right after a prefix removes the whole prefix. */
private fun processListEdit(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
    if (!new.selection.collapsed) return new
    val caret = new.selection.start
    if (isPlainEnter(old, new)) {
        val lineStart = new.text.lastIndexOf('\n', caret - 2).let { if (it < 0) 0 else it + 1 }
        if (isInFence(new.text, lineStart)) return new
        val line = new.text.substring(lineStart, caret - 1)
        val (kind, plen) = lineKind(line)
        val quote = if (kind == LineKind.NONE) QuotePrefix.find(line) else null
        if (kind == LineKind.NONE && quote == null) return new
        val prefixLength = quote?.let { it.range.last + 1 } ?: plen
        if (line.substring(prefixLength).isBlank()) {
            return TextFieldValue(new.text.removeRange(lineStart, caret), TextRange(lineStart))
        }
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val insertion = when {
            quote != null -> "> "
            kind == LineKind.CHECK -> indent + "- [ ] "
            else -> indent + "- "
        }
        return TextFieldValue(new.text.substring(0, caret) + insertion + new.text.substring(caret), TextRange(caret + insertion.length))
    }
    // Backspace over the trailing space of a list prefix
    if (new.text.length == old.text.length - 1 && old.selection.collapsed && old.selection.start == caret + 1 &&
        old.text.removeRange(caret, caret + 1) == new.text && old.text[caret] == ' '
    ) {
        val lineStart = old.text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
        if (isInFence(old.text, lineStart)) return new
        val lineEnd = old.text.indexOf('\n', lineStart).let { if (it < 0) old.text.length else it }
        val (kind, plen) = lineKind(old.text.substring(lineStart, lineEnd))
        if (kind != LineKind.NONE && lineStart + plen == caret + 1) {
            return TextFieldValue(old.text.removeRange(lineStart, lineStart + plen), TextRange(lineStart))
        }
    }
    return new
}

/** Flip "- [ ]" <-> "- [x]" on one line (also normalises legacy "[ ]"). Returns null when the line isn't a checklist item. */
private fun toggledChecklistPrefix(line: String): Pair<Int, String>? {
    val m = ChecklistPrefix.find(line) ?: return null
    val checked = m.groupValues[2] != " "
    return (m.range.last + 1) to (m.groupValues[1] + if (checked) "- [ ] " else "- [x] ")
}

/** Used by read mode: toggle the checklist item on [lineIndex] of the stored content. */
private fun toggleChecklistLine(content: String, lineIndex: Int): String {
    val lines = content.lines().toMutableList()
    if (lineIndex !in lines.indices) return content
    val (oldLen, newPrefix) = toggledChecklistPrefix(lines[lineIndex]) ?: return content
    lines[lineIndex] = newPrefix + lines[lineIndex].substring(oldLen)
    return lines.joinToString("\n")
}

/** Tap on a ☐/☑ glyph in the editor. Returns the updated field, or null when the tap wasn't on a checkbox. */
private fun checklistToggleAt(field: TextFieldValue, layout: TextLayoutResult, pos: Offset, slopPx: Float, dividerLength: Int): TextFieldValue? {
    val text = field.text
    if (text.isEmpty() || pos.y < 0f || pos.y > layout.size.height) return null
    val mapping = noteMarkdownVisualTransformation(dividerLength).filter(AnnotatedString(text)).offsetMapping
    val visualLine = layout.getLineForVerticalPosition(pos.y)
    val lineStartOut = layout.getLineStart(visualLine)
    val srcLineStart = mapping.transformedToOriginal(lineStartOut)
    if (srcLineStart > 0 && text[srcLineStart - 1] != '\n') return null // wrapped continuation line
    val lineEnd = text.indexOf('\n', srcLineStart).let { if (it < 0) text.length else it }
    val line = text.substring(srcLineStart, lineEnd)
    val m = ChecklistPrefix.find(line) ?: return null
    val glyphIndex = lineStartOut + m.groupValues[1].length
    if (glyphIndex >= layout.layoutInput.text.length) return null
    val box = layout.getBoundingBox(glyphIndex)
    if (pos.x < box.left - slopPx || pos.x > box.right + slopPx) return null
    val (oldLen, newPrefix) = toggledChecklistPrefix(line) ?: return null
    val delta = newPrefix.length - oldLen
    val prefixEnd = srcLineStart + oldLen
    fun shift(o: Int) = if (o >= prefixEnd) o + delta else minOf(o, srcLineStart + newPrefix.length)
    return TextFieldValue(
        text.replaceRange(srcLineStart, prefixEnd, newPrefix),
        TextRange(shift(field.selection.start), shift(field.selection.end))
    )
}

internal enum class SlashAction { TEXT, BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, INLINE_CODE, H1, H2, BULLET, CHECK, QUOTE, CODE, DIVIDER, IMAGE, LINK }

private data class SlashItem(
    val action: SlashAction,
    val label: String,
    val hint: String,
    val keywords: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val SlashItems = listOf(
    SlashItem(SlashAction.TEXT, "Text", "Plain paragraph", "paragraph plain normal", Icons.Default.TextFields),
    SlashItem(SlashAction.BOLD, "Bold", "Emphasize text", "strong format", Icons.Default.FormatBold),
    SlashItem(SlashAction.ITALIC, "Italic", "Emphasize text", "emphasis format", Icons.Default.FormatItalic),
    SlashItem(SlashAction.UNDERLINE, "Underline", "Underline selected text", "underline format", Icons.Default.FormatUnderlined),
    SlashItem(SlashAction.STRIKETHROUGH, "Strikethrough", "Cross out selected text", "strike format", Icons.Default.StrikethroughS),
    SlashItem(SlashAction.INLINE_CODE, "Inline code", "Format as code", "inline code monospace", Icons.Default.Code),
    SlashItem(SlashAction.H1, "Heading 1", "Large section title", "h1 title big", Icons.Default.Title),
    SlashItem(SlashAction.H2, "Heading 2", "Medium section title", "h2 subtitle", Icons.Default.Title),
    SlashItem(SlashAction.BULLET, "Bullet list", "Simple list", "ul unordered dash", Icons.Default.FormatListBulleted),
    SlashItem(SlashAction.CHECK, "Checklist", "Track tasks", "todo task checkbox", Icons.Default.Checklist),
    SlashItem(SlashAction.QUOTE, "Quote", "Highlight a quote", "blockquote cite", Icons.Default.FormatQuote),
    SlashItem(SlashAction.CODE, "Code block", "Monospace snippet", "snippet pre fence", Icons.Default.Code),
    SlashItem(SlashAction.DIVIDER, "Divider", "Visual separator", "line rule hr separator", Icons.Default.HorizontalRule),
    SlashItem(SlashAction.IMAGE, "Image", "Insert from your device", "photo picture", Icons.Default.Image),
    SlashItem(SlashAction.LINK, "Link", "Add a web link", "url href", Icons.Default.Link)
)

private fun filterSlashItems(query: String): List<SlashItem> =
    if (query.isBlank()) SlashItems else SlashItems.filter { it.label.contains(query, true) || it.keywords.contains(query, true) }

private data class SlashToken(val start: Int, val end: Int, val query: String)

private fun slashTokenOf(value: TextFieldValue): SlashToken? {
    if (!value.selection.collapsed) return null
    val text = value.text
    val caret = value.selection.start.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', caret).let { if (it < 0) text.length else it }
    if (caret != lineEnd) return null
    if (isInFence(text, lineStart)) return null
    val slash = text.lastIndexOf('/', caret - 1)
    if (slash < lineStart) return null
    if (slash > lineStart && !text[slash - 1].isWhitespace()) return null
    val query = text.substring(slash + 1, caret)
    if (query.any(Char::isWhitespace)) return null
    return SlashToken(slash, caret, query)
}

internal fun slashQueryOf(value: TextFieldValue): String? = slashTokenOf(value)?.query

internal fun removeSlashToken(value: TextFieldValue): TextFieldValue {
    val token = slashTokenOf(value) ?: return value
    return TextFieldValue(value.text.removeRange(token.start, token.end), TextRange(token.start))
}

internal fun applySlashAction(value: TextFieldValue, action: SlashAction): TextFieldValue {
    val cleared = removeSlashToken(value)
    return when (action) {
        SlashAction.TEXT, SlashAction.IMAGE, SlashAction.LINK -> cleared
        SlashAction.BOLD -> toggleWrap(cleared, "**", "bold")
        SlashAction.ITALIC -> toggleWrap(cleared, "*", "italic")
        SlashAction.UNDERLINE -> toggleDelimitedStyle(cleared, "<u>", "</u>", "underline")
        SlashAction.STRIKETHROUGH -> toggleDelimitedStyle(cleared, "~~", "~~", "strikethrough")
        SlashAction.INLINE_CODE -> toggleDelimitedStyle(cleared, "`", "`", "code")
        SlashAction.H1 -> applyBlockPrefix(cleared, "# ")
        SlashAction.H2 -> applyBlockPrefix(cleared, "## ")
        SlashAction.BULLET -> applyBlockPrefix(cleared, "- ")
        SlashAction.CHECK -> applyBlockPrefix(cleared, "- [ ] ")
        SlashAction.QUOTE -> applyBlockPrefix(cleared, "> ")
        SlashAction.CODE -> insertBlock(cleared, "```\n\n```", caretInBlock = 4)
        SlashAction.DIVIDER -> insertBlock(cleared, "---")
    }
}

private val NoteImageBlockPattern = Regex("!\\[([^]]*)]\\(([^)]+)\\)")
private val NoteLinkBlockPattern = Regex("^\\[([^]]+)]\\(([^)]+)\\)")

// ---- 4. read mode ------------------------------------------------------------------
// Fixes: bold/italic were stripped, "[ ] x" never became a checklist, inline links weren't tappable,
// drop-cap state was written during composition, checklist items couldn't be toggled.

internal enum class NoteBodyKind { PARAGRAPH, HEADING, CHECKLIST, BULLET, QUOTE, DIVIDER, CODE, IMAGE, LINK }
internal data class NoteBodyBlock(val kind: NoteBodyKind, val text: String, val url: String? = null, val checked: Boolean = false, val line: Int = -1, val level: Int = 0)

internal fun parseNoteBody(content: String): List<NoteBodyBlock> = buildList {
    var inFence = false
    val code = StringBuilder()
    content.lineSequence().forEachIndexed { index, rawLine ->
        val line = rawLine.trim()
        if (line.startsWith("```")) {
            if (inFence) {
                add(NoteBodyBlock(NoteBodyKind.CODE, code.toString().trimEnd('\n')))
                code.clear()
                inFence = false
            } else inFence = true
            return@forEachIndexed
        }
        if (inFence) { code.append(rawLine).append('\n'); return@forEachIndexed }
        if (line.isBlank()) return@forEachIndexed
        val check = ChecklistPrefix.find(line)
        val heading = HeadingPrefix.find(line)
        when {
            check != null -> add(NoteBodyBlock(NoteBodyKind.CHECKLIST, line.substring(check.range.last + 1).trim(), checked = check.groupValues[2] != " ", line = index))
            heading != null -> add(NoteBodyBlock(NoteBodyKind.HEADING, line.substring(heading.range.last + 1).trim(), level = heading.groupValues[1].length))
            line.matches(Regex("^-{3,}$")) -> add(NoteBodyBlock(NoteBodyKind.DIVIDER, ""))
            line.startsWith("> ") -> add(NoteBodyBlock(NoteBodyKind.QUOTE, line.removePrefix("> ").trim()))
            line.startsWith("• ") || (line.startsWith("- ") && !line.startsWith("---")) -> add(NoteBodyBlock(NoteBodyKind.BULLET, line.removePrefix("• ").removePrefix("- ").trim()))
            else -> {
                val image = NoteImageBlockPattern.find(line)
                val link = NoteLinkBlockPattern.matchEntire(line)
                when {
                    image != null -> {
                        val before = line.substring(0, image.range.first).trim()
                        val after = line.substring(image.range.last + 1).trim()
                        if (before.isNotBlank()) add(NoteBodyBlock(NoteBodyKind.PARAGRAPH, before))
                        add(NoteBodyBlock(NoteBodyKind.IMAGE, image.groupValues[1].ifBlank { "Image" }, image.groupValues[2]))
                        if (after.isNotBlank()) add(NoteBodyBlock(NoteBodyKind.PARAGRAPH, after))
                    }
                    link != null -> add(NoteBodyBlock(NoteBodyKind.LINK, link.groupValues[1], link.groupValues[2]))
                    else -> add(NoteBodyBlock(NoteBodyKind.PARAGRAPH, line))
                }
            }
        }
    }
    if (inFence) add(NoteBodyBlock(NoteBodyKind.CODE, code.toString().trimEnd('\n')))
}

private fun mergeInlineStyle(parent: SpanStyle, child: SpanStyle): SpanStyle {
    val decorations = listOfNotNull(parent.textDecoration, child.textDecoration)
    return parent.merge(child).copy(
        textDecoration = when (decorations.size) {
            0 -> null
            1 -> decorations.single()
            else -> TextDecoration.combine(decorations)
        }
    )
}

private fun appendNoteInline(builder: AnnotatedString.Builder, source: String, accent: Color, inheritedStyle: SpanStyle) {
    fun appendStyled(value: String) {
        if (value.isNotEmpty()) {
            builder.pushStyle(inheritedStyle)
            builder.append(value)
            builder.pop()
        }
    }

    var cursor = 0
    NoteInlinePattern.findAll(source).forEach { m ->
        if (m.range.first < cursor) return@forEach
        appendStyled(source.substring(cursor, m.range.first))
        when {
            m.groups[1] != null -> appendNoteInline(builder, m.groups[1]!!.value, accent,
                mergeInlineStyle(inheritedStyle, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)))
            m.groups[2] != null -> appendNoteInline(builder, m.groups[2]!!.value, accent,
                mergeInlineStyle(inheritedStyle, SpanStyle(fontWeight = FontWeight.Bold)))
            m.groups[3] != null -> appendNoteInline(builder, m.groups[3]!!.value, accent,
                mergeInlineStyle(inheritedStyle, SpanStyle(fontStyle = FontStyle.Italic)))
            m.groups[4] != null -> appendNoteInline(builder, m.groups[4]!!.value, accent,
                mergeInlineStyle(inheritedStyle, SpanStyle(textDecoration = TextDecoration.LineThrough)))
            m.groups[5] != null -> appendNoteInline(builder, m.groups[5]!!.value, accent,
                mergeInlineStyle(inheritedStyle, SpanStyle(textDecoration = TextDecoration.Underline)))
            m.groups[6] != null -> appendNoteInline(builder, m.groups[6]!!.value, accent,
                mergeInlineStyle(inheritedStyle, SpanStyle(fontFamily = FontFamily.Monospace, background = NotesTokens.SurfaceRaised)))
            m.groups[7] != null -> appendStyled("▧ ${m.groups[7]!!.value.ifBlank { "Image" }}")
            else -> {
                builder.pushStringAnnotation("URL", m.groups[9]?.value.orEmpty())
                appendNoteInline(builder, m.groups[8]!!.value, accent,
                    mergeInlineStyle(inheritedStyle, SpanStyle(color = accent, textDecoration = TextDecoration.Underline)))
                builder.pop()
            }
        }
        cursor = m.range.last + 1
    }
    appendStyled(source.substring(cursor))
}

internal fun noteRichText(source: String, accent: Color): AnnotatedString = buildAnnotatedString {
    appendNoteInline(this, source, accent, SpanStyle())
}

private data class ClipboardInlineStyle(val bold: Boolean, val italic: Boolean, val underline: Boolean, val strike: Boolean, val code: Boolean)

internal fun markdownFromStyledClipboard(value: AnnotatedString): String {
    fun styleAt(index: Int): ClipboardInlineStyle {
        val styles = value.spanStyles.filter { index >= it.start && index < it.end }.map { it.item }
        val decorations = styles.mapNotNull { it.textDecoration }
        return ClipboardInlineStyle(
            bold = styles.any { (it.fontWeight?.weight ?: 0) >= FontWeight.SemiBold.weight },
            italic = styles.any { it.fontStyle == FontStyle.Italic },
            underline = decorations.any { it.contains(TextDecoration.Underline) },
            strike = decorations.any { it.contains(TextDecoration.LineThrough) },
            code = styles.any { it.fontFamily == FontFamily.Monospace }
        )
    }

    fun open(style: ClipboardInlineStyle): List<String> = buildList {
        if (style.code) add("`")
        if (style.strike) add("~~")
        if (style.underline) add("<u>")
        if (style.italic) add("*")
        if (style.bold) add("**")
    }

    val output = StringBuilder()
    var lineStart = 0
    while (lineStart < value.length) {
        val newline = value.text.indexOf('\n', lineStart).let { if (it < 0) value.length else it }
        var cursor = lineStart
        while (cursor < newline) {
            val active = styleAt(cursor)
            var end = cursor + 1
            while (end < newline && styleAt(end) == active) end++
            val markers = open(active)
            output.append(markers.joinToString(separator = ""))
                .append(value.text.substring(cursor, end))
                .append(markers.asReversed().joinToString(separator = "") { marker ->
                    when (marker) { "<u>" -> "</u>"; else -> marker }
                })
            cursor = end
        }
        if (newline < value.length) output.append('\n')
        lineStart = newline + 1
    }
    return output.toString()
}

internal fun cleanPlainPaste(value: String): String = noteReadableMarkdown(value)
    .replace("\r\n", "\n")
    .filter { it == '\n' || it == '\t' || !it.isISOControl() }

internal fun wordRangeAt(text: String, offset: Int): TextRange {
    if (text.isEmpty()) return TextRange.Zero
    var index = offset.coerceIn(0, text.length - 1)
    fun isWordCharacter(char: Char) = char.isLetterOrDigit() || char == '_'
    if (!isWordCharacter(text[index])) {
        if (index > 0 && isWordCharacter(text[index - 1])) index-- else return TextRange(offset.coerceIn(0, text.length))
    }
    var start = index
    var end = index + 1
    while (start > 0 && isWordCharacter(text[start - 1])) start--
    while (end < text.length && isWordCharacter(text[end])) end++
    return TextRange(start, end)
}

@Composable
private fun NoteRichText(
    text: AnnotatedString, color: Color, fontSize: TextUnit, lineHeight: TextUnit,
    modifier: Modifier = Modifier, fontWeight: FontWeight? = null, textDecoration: TextDecoration? = null
) {
    val context = LocalContext.current
    val hasLinks = remember(text) { text.getStringAnnotations("URL", 0, text.length).isNotEmpty() }
    if (!hasLinks) {
        Text(text, modifier = modifier, color = color, fontSize = fontSize, lineHeight = lineHeight, fontWeight = fontWeight, textDecoration = textDecoration)
    } else {
        ClickableText(
            text, modifier = modifier,
            style = TextStyle(color = color, fontSize = fontSize, lineHeight = lineHeight, fontWeight = fontWeight, textDecoration = textDecoration),
            onClick = { offset ->
                text.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it.item))) }
                }
            }
        )
    }
}

@Composable
private fun NoteReadBody(content: String, accent: Color, modifier: Modifier = Modifier, onToggleChecklist: (Int) -> Unit = {}) {
    val context = LocalContext.current
    val blocks = remember(content) { parseNoteBody(content) }
    val dropCapIndex = remember(blocks) { blocks.indexOfFirst { it.kind == NoteBodyKind.PARAGRAPH && it.text.isNotBlank() } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space12)) {
        if (blocks.isEmpty()) {
            Text("This note is empty.", color = NotesTokens.DetailBody, fontSize = NotesTokens.Type15, lineHeight = 26.sp)
        } else blocks.forEachIndexed { index, block ->
            when (block.kind) {
                NoteBodyKind.PARAGRAPH -> {
                    val rich = noteRichText(block.text, accent)
                    if (index == dropCapIndex && rich.text.isNotBlank()) {
                        val capLen = rich.text.offsetByCodePoints(0, 1)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8), verticalAlignment = Alignment.Top) {
                            Text(rich.text.substring(0, capLen).uppercase(), color = accent, fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.ExtraBold)
                            NoteRichText(rich.subSequence(capLen, rich.length), NotesTokens.DetailBody, 15.5.sp, 27.sp, Modifier.padding(top = NotesTokens.Space3))
                        }
                    } else {
                        NoteRichText(rich, NotesTokens.DetailBody, 15.5.sp, 27.sp)
                    }
                }
                NoteBodyKind.HEADING -> NoteRichText(
                    noteRichText(block.text, accent), NotesTokens.TextPrimary,
                    when (block.level) { 1 -> 24.sp; 2 -> 20.sp; else -> 17.sp },
                    when (block.level) { 1 -> 30.sp; 2 -> 26.sp; else -> 24.sp },
                    Modifier.padding(top = NotesTokens.Space4), fontWeight = FontWeight.Bold
                )
                NoteBodyKind.DIVIDER -> Box(Modifier.fillMaxWidth().padding(vertical = NotesTokens.Space4).height(1.dp).background(NotesTokens.Hairline))
                NoteBodyKind.CODE -> Surface(Modifier.fillMaxWidth(), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space10)) {
                    Text(block.text.ifEmpty { " " }, color = NotesTokens.DetailBody, fontSize = 13.5.sp, lineHeight = 20.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(NotesTokens.Space12))
                }
                NoteBodyKind.CHECKLIST -> Row(Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space36), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        Modifier.size(NotesTokens.Space20).clickable { onToggleChecklist(block.line) },
                        shape = CircleShape, color = if (block.checked) accent else Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.5.dp, accent)
                    ) {
                        if (block.checked) Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, "Mark incomplete", tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space12)) }
                    }
                    NoteRichText(
                        noteRichText(block.text, accent), if (block.checked) NotesTokens.TextTertiary else NotesTokens.DetailBody,
                        NotesTokens.Type15, 26.sp, Modifier.weight(1f),
                        textDecoration = if (block.checked) TextDecoration.LineThrough else null
                    )
                }
                NoteBodyKind.BULLET -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8), verticalAlignment = Alignment.Top) {
                    Text("—", color = accent, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
                    NoteRichText(noteRichText(block.text, accent), NotesTokens.DetailBody, NotesTokens.Type15, 26.sp, Modifier.weight(1f))
                }
                NoteBodyKind.QUOTE -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space12), verticalAlignment = Alignment.Top) {
                    Box(Modifier.width(2.dp).heightIn(min = NotesTokens.Space36).background(accent, RoundedCornerShape(2.dp)))
                    NoteRichText(noteRichText(block.text, accent), NotesTokens.TextPrimary, NotesTokens.Type15, 25.sp, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                }
                // IMAGE and LINK blocks: unchanged from the current file
                NoteBodyKind.IMAGE -> {
                    val uri = block.url?.let { Uri.parse(it) }
                    Surface(
                        Modifier.fillMaxWidth().height(140.dp).clickable {
                            uri?.let { imageUri ->
                                runCatching {
                                    val viewImage = Intent(Intent.ACTION_VIEW).setDataAndType(imageUri, "image/*")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    context.startActivity(Intent.createChooser(viewImage, "Open image"))
                                }.onFailure {
                                    Toast.makeText(context, "No app can open this image", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        color = NotesTokens.SurfaceHigh, shape = RoundedCornerShape(NotesTokens.CardRadius),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NotesTokens.WhiteOverlay6)
                    ) {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(accent.copy(alpha = .16f), NotesTokens.SurfaceHigh))), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                                Icon(Icons.Default.Image, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space20))
                                val filename = uri?.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: block.text
                                Text("$filename · tap to open", color = accent, fontSize = NotesTokens.Type11_5, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                NoteBodyKind.LINK -> {
                    val uri = block.url?.let { Uri.parse(it) }
                    Surface(
                        Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space56).clickable { uri?.let { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, it)) } } },
                        color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space13)
                    ) {
                        Row(Modifier.padding(NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)) {
                            Icon(Icons.Default.Link, null, tint = accent, modifier = Modifier.size(NotesTokens.Space18))
                            Column(Modifier.weight(1f)) {
                                Text(block.text, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(uri?.host.orEmpty(), color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.ArrowBack, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space14).graphicsLayer { rotationZ = 180f })
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun NotesRailAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) { Column(Modifier.width(NotesTokens.Space64).heightIn(min = NotesTokens.Space48).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Icon(icon, null, tint = if (label == "Favorite") NotesTokens.HeartActive else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space17)); Text(label, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.SemiBold) } }

@Composable
private fun EditorRelationChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier.heightIn(min = 36.dp).clickable(onClick = onClick),
        color = tint.copy(alpha = .055f),
        shape = RoundedCornerShape(NotesTokens.Space10),
        border = androidx.compose.foundation.BorderStroke(.75.dp, tint.copy(alpha = .17f))
    ) {
        Row(
            Modifier.padding(horizontal = NotesTokens.Space8, vertical = NotesTokens.Space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(NotesTokens.Space15))
            Text(label, color = if (label == "Project" || label == "Link task") NotesTokens.TextTertiary else NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowDown, null, tint = tint.copy(alpha = .8f), modifier = Modifier.size(NotesTokens.Space16))
        }
    }
}

@Composable
private fun NotesColorPickerButton(colorHex: String?, onClick: () -> Unit) {
    val swatch = colorHex?.let(::parseNoteColor) ?: NotesTokens.SurfaceHigh
    Surface(
        Modifier.size(NotesTokens.Space44).clickable(onClick = onClick),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(NotesTokens.Space12),
        border = androidx.compose.foundation.BorderStroke(1.dp, NotesTokens.WhiteOverlay6)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(NotesTokens.Space20).clip(CircleShape).background(swatch).border(1.dp, NotesTokens.TextFaint.copy(alpha = .55f), CircleShape))
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun NotesEditor(title: String, isNew: Boolean, projectLabel: String?, taskLabel: String?, colorHex: String?, accent: Color, reminderTimeMillis: Long?, reminderMode: String, body: String, locked: Boolean, dirty: Boolean, hasSavedChanges: Boolean, onTitle: (String) -> Unit, onBody: (String) -> Unit, onColorClick: () -> Unit, onReminder: () -> Unit, onBack: () -> Unit, onSave: () -> Unit, onProject: () -> Unit, onTask: () -> Unit, onLock: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val editorScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val textMeasurer = rememberTextMeasurer()
    val dividerGlyphWidthPx = textMeasurer.measure("─", style = LocalTextStyle.current.copy(fontSize = 15.5.sp)).size.width.coerceAtLeast(1)
    val dividerAvailableWidthPx = with(density) {
        (configuration.screenWidthDp.dp - NotesTokens.PageHorizontal - NotesTokens.PageHorizontal).toPx()
    }
    val dividerLength = (dividerAvailableWidthPx / dividerGlyphWidthPx).toInt().coerceIn(4, 256)
    val markdownVisualTransformation = remember(dividerLength) { noteMarkdownVisualTransformation(dividerLength) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val bodyFocusRequester = remember { FocusRequester() }
    var restoreEditorFocus by remember { mutableStateOf(false) }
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
    var bodyLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var showClipboardToolbar by remember { mutableStateOf(false) }
    var toolbarSelection by remember { mutableStateOf<TextRange?>(null) }
    var clipboardToolbarAnchor by remember { mutableStateOf(Offset.Zero) }
    var fixedSelectionActions by remember { mutableStateOf(false) }
    var pendingImageSelection by remember { mutableStateOf<TextRange?>(null) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkLabel by remember { mutableStateOf("") }
    var linkUrl by remember { mutableStateOf("") }
    var linkSelection by remember { mutableStateOf(TextRange.Zero) }
    val bodyScroll = rememberScrollState()
    val slashQuery = remember(bodyField.text, bodyField.selection) { slashQueryOf(bodyField) }
    val slashItems = remember(slashQuery) { slashQuery?.let(::filterSlashItems).orEmpty() }

    LaunchedEffect(restoreEditorFocus) {
        if (restoreEditorFocus) {
            // Picker/dialog windows hand focus back asynchronously; wait before reopening the IME.
            delay(250)
            runCatching { bodyFocusRequester.requestFocus() }
            keyboardController?.show()
            restoreEditorFocus = false
        }
    }
    LaunchedEffect(body) {
        if (bodyField.text != body) bodyField = TextFieldValue(body, selection = TextRange(body.length))
    }

    // Single choke point for every edit: selection-only changes don't mark the note dirty.
    fun commit(value: TextFieldValue, refocus: Boolean = false) {
        val changed = value.text != bodyField.text
        bodyField = value
        if (changed) onBody(value.text)
        if (refocus) { runCatching { bodyFocusRequester.requestFocus() }; keyboardController?.show() }
    }

    fun insertImage(uri: Uri) {
        val t = bodyField.text
        val sel = pendingImageSelection ?: bodyField.selection
        val s = minOf(sel.start, sel.end).coerceIn(0, t.length)
        val e = maxOf(sel.start, sel.end).coerceIn(s, t.length)
        val before = if (s > 0 && t[s - 1] != '\n') "\n" else ""
        val after = if (e < t.length && t[e] == '\n') "" else "\n"
        val insertion = "$before![Image]($uri)$after"
        commit(TextFieldValue(t.replaceRange(s, e, insertion), TextRange(s + insertion.length)))
        pendingImageSelection = null
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            insertImage(uri)
        }
        pendingImageSelection = null
        restoreEditorFocus = true // on selection AND cancellation
    }

    fun openLinkDialog(selection: TextRange, label: String) {
        linkSelection = selection
        linkLabel = label
        linkUrl = "https://"
        showLinkDialog = true
    }

    fun onSlashSelect(action: SlashAction) {
        when (action) {
            SlashAction.IMAGE -> {
                val cleared = removeSlashToken(bodyField)
                commit(cleared)
                pendingImageSelection = cleared.selection
                imagePicker.launch(arrayOf("image/*"))
            }
            SlashAction.LINK -> {
                val cleared = removeSlashToken(bodyField)
                commit(cleared)
                openLinkDialog(cleared.selection, "Link")
            }
            else -> commit(applySlashAction(bodyField, action), refocus = true)
        }
    }

    fun onToolbar(index: Int) {
        when (index) {
            0 -> commit(applyLinePrefix(bodyField, LineKind.BULLET), refocus = true)
            1 -> commit(applyLinePrefix(bodyField, LineKind.CHECK), refocus = true)
            2 -> { pendingImageSelection = bodyField.selection; imagePicker.launch(arrayOf("image/*")) }
            3 -> {
                val start = minOf(bodyField.selection.start, bodyField.selection.end).coerceIn(0, bodyField.text.length)
                val end = maxOf(bodyField.selection.start, bodyField.selection.end).coerceIn(start, bodyField.text.length)
                openLinkDialog(TextRange(start, end), bodyField.text.substring(start, end).ifBlank { "Link" })
            }
            4 -> commit(toggleDelimitedStyle(bodyField, "`", "`", "code"), refocus = true)
            else -> commit(startSlash(bodyField), refocus = true)
        }
    }

    fun onSelectionFormat(action: String) {
        val selected = toolbarSelection ?: bodyField.selection
        val selectedField = bodyField.copy(selection = selected)
        val updated = when (action) {
            "bold" -> toggleWrap(selectedField, "**", "bold")
            "italic" -> toggleWrap(selectedField, "*", "italic")
            "underline" -> toggleDelimitedStyle(selectedField, "<u>", "</u>", "underline")
            else -> toggleDelimitedStyle(selectedField, "~~", "~~", "strikethrough")
        }
        toolbarSelection = null
        showClipboardToolbar = false
        commit(updated, refocus = true)
    }

    fun selectedRange(): TextRange {
        val selection = toolbarSelection ?: bodyField.selection
        val start = minOf(selection.start, selection.end).coerceIn(0, bodyField.text.length)
        val end = maxOf(selection.start, selection.end).coerceIn(start, bodyField.text.length)
        return TextRange(start, end)
    }

    fun selectAllBody() {
        val selectedText = bodyField.text
        val selected = TextRange(0, selectedText.length)
        toolbarSelection = selected
        fixedSelectionActions = true
        commit(bodyField.copy(selection = selected))
        keyboardController?.hide()
        clipboardToolbarAnchor = Offset.Zero
        showClipboardToolbar = selectedText.isNotEmpty()
        editorScope.launch {
            bodyScroll.animateScrollTo(0)
            withFrameNanos { }
            if (bodyField.text == selectedText) bodyField = bodyField.copy(selection = selected)
        }
    }

    fun copySelectedBody() {
        val range = selectedRange()
        if (range.start < range.end) {
            clipboard.setText(noteRichText(bodyField.text.substring(range.start, range.end), accent))
        }
    }

    fun pasteBody(asPlainText: Boolean) {
        val copied = clipboard.getText() ?: return
        showClipboardToolbar = false
        val range = selectedRange()
        val insertion = if (asPlainText) cleanPlainPaste(copied.text) else markdownFromStyledClipboard(copied)
        val updated = bodyField.text.replaceRange(range.start, range.end, insertion)
        commit(TextFieldValue(updated, TextRange(range.start + insertion.length)), refocus = true)
    }

    val onBodyTap = rememberUpdatedState<(Offset) -> Unit> { pos ->
        fixedSelectionActions = false
        toolbarSelection = null
        val layout = bodyLayout
        if (layout != null) checklistToggleAt(bodyField, layout, pos, with(density) { 14.dp.toPx() }, dividerLength)?.let { commit(it) }
    }
    val onBodyLongPress = rememberUpdatedState<(Offset) -> Unit> { position ->
        fixedSelectionActions = false
        clipboardToolbarAnchor = position
        val currentField = bodyField
        if (currentField.selection.start == currentField.selection.end) {
            val transformedOffset = bodyLayout?.getOffsetForPosition(position) ?: currentField.text.length
            val currentMapping = markdownVisualTransformation.filter(AnnotatedString(currentField.text)).offsetMapping
            val originalOffset = currentMapping.transformedToOriginal(transformedOffset).coerceIn(0, currentField.text.length)
            toolbarSelection = null
            bodyField = currentField.copy(selection = TextRange(originalOffset))
            showClipboardToolbar = true
        } else {
            toolbarSelection = null
            showClipboardToolbar = false
        }
    }
    val onBodyDoubleTap = rememberUpdatedState<(Offset) -> Unit> { position ->
        fixedSelectionActions = false
        val currentField = bodyField
        val layout = bodyLayout ?: return@rememberUpdatedState
        val transformed = markdownVisualTransformation.filter(AnnotatedString(currentField.text))
        val visibleRange = wordRangeAt(transformed.text.text, layout.getOffsetForPosition(position))
        if (visibleRange.start < visibleRange.end) {
            val mapping = transformed.offsetMapping
            val start = mapping.transformedToOriginal(visibleRange.start).coerceIn(0, currentField.text.length)
            val end = mapping.transformedToOriginal(visibleRange.end).coerceIn(start, currentField.text.length)
            val range = TextRange(start, end)
            editorScope.launch {
                // The BasicTextField processes the same tap on the Main pass. Apply our
                // word selection on the next frame so that its caret update cannot win.
                withFrameNanos { }
                if (bodyField.text == currentField.text) {
                    toolbarSelection = range
                    bodyField = bodyField.copy(selection = range)
                    showClipboardToolbar = start < end
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(accent.copy(alpha = .18f), Color.Transparent), center = Offset(size.width * .3f, -size.height * .05f), radius = size.width * 1.2f))
            }
            .imePadding().padding(bottom = NotesTokens.Space8).padding(horizontal = NotesTokens.PageHorizontal)
    ) {
        // ---- header (unchanged) ----
        Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space8, bottom = NotesTokens.Space10), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            NotesTopIcon(Icons.Default.Close, "Close editor", onBack, size = NotesTokens.Space36)
            Column(Modifier.weight(1f).padding(start = NotesTokens.Space2)) {
                Text(if (isNew) "New note" else "Editing note", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type14, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
                    if (!isNew && !dirty && hasSavedChanges) Icon(Icons.Default.CheckCircle, null, tint = NotesTokens.OkGreen, modifier = Modifier.size(NotesTokens.Space10))
                    val saveState = when {
                        locked -> "Saved · locked"
                        isNew && dirty -> "Unsaved changes"
                        isNew -> "Not saved yet"
                        dirty -> "Saving…"
                        hasSavedChanges -> "Saved just now"
                        else -> "No changes yet"
                    }
                    Text(saveState, color = if (!hasSavedChanges || isNew || dirty) NotesTokens.TextTertiary else NotesTokens.OkGreen, fontSize = NotesTokens.Type10)
                }
            }
            NotesTopIcon(reminderNoteIcon(reminderMode), if (reminderTimeMillis == null) "Set reminder" else "Edit reminder", onReminder, if (reminderTimeMillis == null) NotesTokens.TextSecondary else accent, NotesTokens.Space44)
            NotesColorPickerButton(colorHex, onColorClick)
            NotesTopIcon(if (locked) Icons.Default.Lock else Icons.Default.LockOpen, if (locked) "Unlock note" else "Lock note", onLock, if (locked) NotesTokens.AccentBlue else NotesTokens.TextSecondary, NotesTokens.Space44)
            Surface(
                Modifier.size(NotesTokens.Space44).clickable(onClick = onSave),
                color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space12),
                border = androidx.compose.foundation.BorderStroke(1.dp, NotesTokens.WhiteOverlay6)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Default.Save, "Save note", tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18)) }
            }
        }
        if (locked) Surface(Modifier.fillMaxWidth(), color = NotesTokens.LockBanner, shape = RoundedCornerShape(NotesTokens.Space10)) {
            Row(Modifier.padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space7), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                Icon(Icons.Default.Lock, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space13))
                Text("Locked · hidden from search and previews", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, modifier = Modifier.weight(1f))
                Text("Unlock", color = NotesTokens.AccentBlue, fontSize = NotesTokens.Type10, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onLock).padding(NotesTokens.Space4))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            EditorRelationChip(projectLabel ?: "Project", Icons.Default.Folder, accent, Modifier.weight(1f), onProject)
            EditorRelationChip(taskLabel ?: "Link task", Icons.Default.CheckCircle, accent, Modifier.weight(1f), onTask)
        }
        Spacer(Modifier.height(NotesTokens.Space8))
        // ---- toolbar (now docked above the keyboard) ----
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space18)).background(accent.copy(alpha = .055f)).border(.75.dp, accent.copy(alpha = .17f), RoundedCornerShape(NotesTokens.Space18)).padding(vertical = NotesTokens.Space4, horizontal = NotesTokens.Space6), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            val toolbar = listOf(
                Icons.Default.FormatListBulleted to "Bulleted list", Icons.Default.Checklist to "Checklist",
                Icons.Default.Image to "Insert image", Icons.Default.Link to "Insert link",
                Icons.Default.Code to "Inline code",
                Icons.Default.Add to "Insert block (/)"
            )
            toolbar.forEachIndexed { index, (icon, label) ->
                IconButton(onClick = { onToolbar(index) }, modifier = Modifier.size(NotesTokens.Space36)) {
                    Icon(icon, label, tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18))
                }
            }
        }

        Spacer(Modifier.height(NotesTokens.Space8))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(accent.copy(alpha = .6f), NotesTokens.Hairline))))
        Spacer(Modifier.height(NotesTokens.Space8))

        // ---- title (unchanged) ----
        BasicTextField(
            value = title,
            onValueChange = onTitle,
            cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
            textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type25, lineHeight = NotesTokens.Type31, fontWeight = FontWeight.Bold),
            decorationBox = { inner -> Box(Modifier.fillMaxWidth().padding(top = NotesTokens.Space8, bottom = NotesTokens.Space8)) { if (title.isBlank()) Text("Title", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type25, fontWeight = FontWeight.Bold); inner() } }
        )

        val activeToolbarSelection = toolbarSelection ?: bodyField.selection
        val hasActiveSelection = activeToolbarSelection.start != activeToolbarSelection.end
        if (fixedSelectionActions && (hasActiveSelection || showClipboardToolbar)) {
            Surface(
                Modifier.align(Alignment.CenterHorizontally)
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .padding(bottom = NotesTokens.Space8),
                color = NotesTokens.SurfaceRaised,
                shape = RoundedCornerShape(NotesTokens.Space12),
                shadowElevation = 4.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = .3f))
            ) {
                Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(
                        Triple(Icons.Default.FormatBold, "Bold", "bold"),
                        Triple(Icons.Default.FormatItalic, "Italic", "italic"),
                        Triple(Icons.Default.FormatUnderlined, "Underline", "underline"),
                        Triple(Icons.Default.StrikethroughS, "Strikethrough", "strike")
                    ).forEach { (icon, label, action) ->
                        IconButton(onClick = { onSelectionFormat(action) }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Icon(icon, label, tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                    IconButton(onClick = ::selectAllBody, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Icon(Icons.Default.SelectAll, "Select all", tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(enabled = hasActiveSelection, onClick = ::copySelectedBody, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Icon(Icons.Default.ContentCopy, "Copy", tint = if (hasActiveSelection) NotesTokens.TextPrimary else NotesTokens.TextFaint, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { pasteBody(asPlainText = false) }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Icon(Icons.Default.ContentPaste, "Paste", tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { pasteBody(asPlainText = true) }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Icon(Icons.Default.TextFields, "Paste as plain text", tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // ---- body ----
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(bodyScroll).padding(top = NotesTokens.Space12)) {
            BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 240.dp)) {
                val activeSelection = toolbarSelection ?: bodyField.selection
                val hasSelection = activeSelection.start != activeSelection.end
                val transformed = remember(bodyField.text, markdownVisualTransformation) {
                    markdownVisualTransformation.filter(AnnotatedString(bodyField.text))
                }
                val offsetMapping = transformed.offsetMapping
                val selectionAnchor = if (hasSelection && bodyLayout != null && bodyField.text.isNotEmpty()) {
                    val start = minOf(activeSelection.start, activeSelection.end).coerceIn(0, bodyField.text.length)
                    val end = maxOf(activeSelection.start, activeSelection.end).coerceIn(1, bodyField.text.length)
                    runCatching {
                        val first = bodyLayout!!.getBoundingBox(offsetMapping.originalToTransformed(start))
                        val last = bodyLayout!!.getBoundingBox(offsetMapping.originalToTransformed(end - 1))
                        Triple((first.left + first.right) / 2f, first.top, maxOf(first.bottom, last.bottom))
                    }.getOrNull()
                } else null
                CompositionLocalProvider(LocalTextToolbar provides NotesEditorTextToolbar) {
                    BasicTextField(
                        value = bodyField,
                        onValueChange = { newValue ->
                            val adjustedValue = moveTrailingSpaceOutsideInlineFormat(bodyField, newValue)
                            if (slashItems.isNotEmpty() && isPlainEnter(bodyField, adjustedValue)) {
                                onSlashSelect(slashItems.first().action)
                            } else if (adjustedValue.text != bodyField.text) {
                                showClipboardToolbar = false
                                toolbarSelection = null
                                fixedSelectionActions = false
                                commit(processListEdit(bodyField, adjustedValue))
                            } else if (fixedSelectionActions && toolbarSelection != null) {
                                // BasicTextField may report its old caret after Select All
                                // (for example when the IME is dismissed). Keep the range
                                // owned by our fixed selection toolbar instead of collapsing it.
                                bodyField = bodyField.copy(selection = toolbarSelection!!)
                            } else {
                                commit(processListEdit(bodyField, adjustedValue))
                            }
                        },
                        onTextLayout = { bodyLayout = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).focusRequester(bodyFocusRequester)
                            .pointerInput(Unit) {
                                // Observe-only (Initial pass, nothing consumed) so caret placement still works.
                                var previousTapAt = 0L
                                var previousTapPosition: Offset? = null
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    var releasedAt: Offset? = null
                                    var movedBeyondSlop = false
                                    val heldForLongPress = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                releasedAt = change?.position
                                                return@withTimeoutOrNull false
                                            }
                                            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                                movedBeyondSlop = true
                                                return@withTimeoutOrNull false
                                            }
                                        }
                                        @Suppress("UNREACHABLE_CODE")
                                        true
                                    } ?: true
                                    if (heldForLongPress) {
                                        onBodyLongPress.value(down.position)
                                    } else if (!movedBeyondSlop && releasedAt != null &&
                                        (releasedAt!! - down.position).getDistance() < viewConfiguration.touchSlop) {
                                        val tapTime = down.uptimeMillis
                                        val previousPosition = previousTapPosition
                                        val isDoubleTap = previousTapAt > 0L &&
                                            tapTime - previousTapAt <= viewConfiguration.doubleTapTimeoutMillis &&
                                            previousPosition != null &&
                                            (down.position - previousPosition).getDistance() <= viewConfiguration.touchSlop * 2
                                        if (isDoubleTap) {
                                            onBodyDoubleTap.value(down.position)
                                            previousTapAt = 0L
                                            previousTapPosition = null
                                        } else {
                                            showClipboardToolbar = false
                                            toolbarSelection = null
                                            onBodyTap.value(down.position)
                                            previousTapAt = tapTime
                                            previousTapPosition = down.position
                                        }
                                    } else if (movedBeyondSlop) {
                                        fixedSelectionActions = false
                                        toolbarSelection = null
                                    }
                                }
                            },
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                        textStyle = LocalTextStyle.current.copy(color = NotesTokens.EditorBody, fontSize = 15.5.sp, lineHeight = 26.sp),
                        visualTransformation = markdownVisualTransformation,
                        decorationBox = { inner -> Box { if (bodyField.text.isBlank()) Text("Start writing… or type / for blocks", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type14); inner() } }
                    )
                }
                if (!fixedSelectionActions && (hasSelection || showClipboardToolbar)) {
                    val showFormattingActions = hasSelection
                    val actionCount = if (showFormattingActions) 8 else 4
                    val widthPx = with(density) { (actionCount * 40).dp.roundToPx() }
                    val parentWidthPx = with(density) { maxWidth.roundToPx() }
                    val anchorX = selectionAnchor?.first ?: clipboardToolbarAnchor.x
                    val anchorTop = selectionAnchor?.second ?: clipboardToolbarAnchor.y
                    val anchorBottom = selectionAnchor?.third ?: clipboardToolbarAnchor.y
                    val barHeightPx = with(density) { 40.dp.toPx() }
                    val gapPx = with(density) { 8.dp.toPx() }
                    val x = (anchorX - widthPx / 2f).toInt().coerceIn(0, (parentWidthPx - widthPx).coerceAtLeast(0))
                    val preferredY = anchorTop - barHeightPx - gapPx
                    val y = if (preferredY >= 0f) preferredY.toInt() else (anchorBottom + gapPx).toInt()
                    Surface(
                        Modifier.offset { IntOffset(x, y) }.zIndex(2f),
                        color = NotesTokens.SurfaceRaised,
                        shape = RoundedCornerShape(NotesTokens.Space12),
                        shadowElevation = 8.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = .3f))
                    ) {
                        Row(Modifier.widthIn(max = (actionCount * 40).dp).fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (showFormattingActions) {
                                listOf(
                                    Triple(Icons.Default.FormatBold, "Bold", "bold"),
                                    Triple(Icons.Default.FormatItalic, "Italic", "italic"),
                                    Triple(Icons.Default.FormatUnderlined, "Underline", "underline"),
                                    Triple(Icons.Default.StrikethroughS, "Strikethrough", "strike")
                                ).forEach { (icon, label, action) ->
                                    IconButton(onClick = { onSelectionFormat(action) }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        Icon(icon, label, tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                            IconButton(onClick = ::selectAllBody, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Icon(Icons.Default.SelectAll, "Select all", tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                            }
                            IconButton(enabled = hasSelection, onClick = ::copySelectedBody, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Icon(Icons.Default.ContentCopy, "Copy", tint = if (hasSelection) NotesTokens.TextPrimary else NotesTokens.TextFaint, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { pasteBody(asPlainText = false) }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Icon(Icons.Default.ContentPaste, "Paste", tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { pasteBody(asPlainText = true) }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Icon(Icons.Default.TextFields, "Paste as plain text", tint = NotesTokens.TextPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
        val editorWordCount = bodyField.text.trim().split(NoteWordBoundaryPattern).count { it.isNotBlank() }
        Text("$editorWordCount words · ${((editorWordCount + 199) / 200).coerceAtLeast(1)} min read · ${if (isNew) "not saved" else "autosaves"}", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type10, modifier = Modifier.padding(vertical = NotesTokens.Space4))

        if (slashItems.isNotEmpty()) {
            Surface(
                Modifier.fillMaxWidth().padding(bottom = NotesTokens.Space6),
                color = NotesTokens.SurfaceRaised,
                shape = RoundedCornerShape(NotesTokens.Space14),
                border = androidx.compose.foundation.BorderStroke(1.dp, NotesTokens.Hairline)
            ) {
                LazyColumn(Modifier.heightIn(max = 200.dp), contentPadding = PaddingValues(NotesTokens.Space4)) {
                    items(slashItems, key = { it.action }) { item ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space44)
                                .clip(RoundedCornerShape(NotesTokens.Space10))
                                .clickable { onSlashSelect(item.action) }
                                .padding(horizontal = NotesTokens.Space8),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
                        ) {
                            Surface(Modifier.size(NotesTokens.Space36), color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space10)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(item.icon, null, tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(item.label, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold)
                                Text(item.hint, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
                            }
                        }
                    }
                }
            }
        }

    }

    if (showLinkDialog) AlertDialog(
        onDismissRequest = { showLinkDialog = false; restoreEditorFocus = true },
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
                val rawUrl = linkUrl.trim()
                val url = (if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://") || rawUrl.startsWith("mailto:")) rawUrl else "https://$rawUrl")
                    .replace(")", "%29").replace(" ", "%20")
                val label = linkLabel.trim().ifBlank { rawUrl }.replace("[", "").replace("]", "")
                val source = bodyField.text
                val start = linkSelection.start.coerceIn(0, source.length)
                val end = linkSelection.end.coerceIn(start, source.length)
                val insertion = "[$label]($url)"
                commit(TextFieldValue(source.replaceRange(start, end, insertion), TextRange(start + insertion.length)))
                showLinkDialog = false
                restoreEditorFocus = true
            }, enabled = linkUrl.isNotBlank() && linkUrl.trim() != "https://") { Text("Add", color = NotesTokens.TextPrimary) }
        },
        dismissButton = { TextButton(onClick = { showLinkDialog = false; restoreEditorFocus = true }) { Text("Cancel", color = NotesTokens.TextSecondary) } }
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
    val words = note.content.trim().split(NoteWordBoundaryPattern).count { it.isNotBlank() }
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
                    Column(Modifier.weight(1f).heightIn(min = NotesTokens.Space56).clip(RoundedCornerShape(NotesTokens.Space8)).clickable { onSelect(hex) }.padding(vertical = NotesTokens.Space3), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                        Box(Modifier.size(NotesTokens.Space30).clip(CircleShape).background(color ?: NotesTokens.SurfaceHigh).border(if (selected) 2.dp else 1.dp, if (selected) NotesTokens.TextPrimary else NotesTokens.TextFaint, CircleShape), contentAlignment = Alignment.Center) { if (hex == null) Text("∅", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type14) }
                        Text(name, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, maxLines = 1)
                    }
                }
            }
        }
        OutlinedTextField(value = customHex, onValueChange = { customHex = it.take(9); if (it.isNotBlank()) draftHex = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Custom color · #RRGGBB") }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NotesTokens.TextPrimary, unfocusedTextColor = NotesTokens.TextPrimary, focusedBorderColor = NotesTokens.AccentBlue, unfocusedBorderColor = NotesTokens.Hairline, focusedLabelColor = NotesTokens.AccentBlue, unfocusedLabelColor = NotesTokens.TextTertiary))
        val validCustom = customHex.isBlank() || NoteCustomColorPattern.matches(customHex)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onSelect(null) }) { Text("Reset", color = NotesTokens.TextSecondary) }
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
private fun NotesPicker(title: String, subtitle: String, query: String, onQuery: (String) -> Unit, onClose: () -> Unit, rows: List<Pair<String, String?>>, selectedIds: Set<String>, projects: List<Project>, tasks: List<TaskWithRelatedNames>, onSelect: (Set<String>) -> Unit) {
    var draftSelection by remember(title, selectedIds) { mutableStateOf(selectedIds) }
    val isTaskPicker = title == "Link tasks"
    val filteredRows = rows.filter { query.isBlank() || it.first.contains(query, ignoreCase = true) }
    val displayedRows = filteredRows
    val itemCount = (rows.size - if (isTaskPicker) 1 else 0).coerceAtLeast(0)
    Box(Modifier.fillMaxSize().background(NotesTokens.Scrim), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().heightIn(max = 820.dp).clip(RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius)).background(NotesTokens.Surface).padding(start = NotesTokens.Space16, end = NotesTokens.Space16, top = NotesTokens.Space8, bottom = NotesTokens.Space16), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space10)) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = NotesTokens.Space4).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isTaskPicker) "Link tasks" else "Choose project", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
                    Text("$itemCount ${if (isTaskPicker) "tasks" else "projects"} · ${if (draftSelection.isEmpty()) "none selected" else "${draftSelection.size} selected"}", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type12)
                }
                TextButton(onClick = onClose) { Text("×", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type20) }
            }
            Surface(Modifier.fillMaxWidth().height(NotesTokens.Space44), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)) {
                Row(Modifier.padding(start = NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                    BasicTextField(value = query, onValueChange = onQuery, modifier = Modifier.weight(1f).padding(start = NotesTokens.Space8), singleLine = true, cursorBrush = androidx.compose.ui.graphics.SolidColor(NotesTokens.TextPrimary), textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12), decorationBox = { inner -> Box { if (query.isBlank()) Text("Search $itemCount ${if (isTaskPicker) "tasks" else "projects"}", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type12); inner() } })
                    if (query.isNotBlank()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Default.Close, "Clear search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16)) }
                }
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 430.dp).clip(RoundedCornerShape(NotesTokens.Space12)).background(NotesTokens.SurfaceRaised), contentPadding = PaddingValues(horizontal = NotesTokens.Space8, vertical = NotesTokens.Space4)) {
                if (displayedRows.isEmpty()) item { Text("No matches", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(NotesTokens.Space14)) }
                items(displayedRows, key = { "${it.second ?: "none"}_${it.first}" }) { (label, id) ->
                    val isSelected = if (id == null) draftSelection.isEmpty() else id in draftSelection
                    val project = projects.firstOrNull { it.id == id }
                    val task = tasks.firstOrNull { it.task.id == id }
                    val rowIcon = project?.let { com.example.alivetasks.ui.icons.ProjectIcons.getIcon(it.iconName, it.name, it.description) } ?: if (isTaskPicker) Icons.Default.CheckCircle else Icons.Default.Folder
                    val rowTint = project?.let(::projectFilterTint) ?: task?.projectColor?.let(::parseNoteColor) ?: NotesTokens.AccentBlue
                    Row(Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space44).clickable {
                        draftSelection = when {
                            id == null -> emptySet()
                            isTaskPicker -> if (id in draftSelection) draftSelection - id else draftSelection + id
                            else -> setOf(id)
                        }
                    }.padding(horizontal = NotesTokens.Space4), verticalAlignment = Alignment.CenterVertically) {
                        Surface(Modifier.size(NotesTokens.Space22), shape = RoundedCornerShape(NotesTokens.Space7), color = if (isSelected) NotesTokens.TextPrimary else Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) NotesTokens.TextPrimary else NotesTokens.TextTertiary)) { Box(contentAlignment = Alignment.Center) { if (isSelected) Icon(Icons.Default.Check, null, tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space13)) } }
                        Icon(rowIcon, null, tint = rowTint, modifier = Modifier.padding(start = NotesTokens.Space8).size(NotesTokens.Space16))
                        Column(Modifier.padding(start = NotesTokens.Space8).weight(1f)) {
                            Text(label, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type11, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val details = when {
                                task != null -> listOfNotNull(
                                    task.task.priority.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                                    (pickerDateLabel(task.task.dueStartDate ?: task.task.dueEndDate)?.let { "Due $it" } ?: "Created ${noteMonthDay(task.task.createdTime)}"),
                                    task.projectName?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                project != null -> listOfNotNull(
                                    project.priority?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                                    project.formatSchedule() ?: "Created ${noteMonthDay(project.createdTime)}"
                                ).joinToString(" · ")
                                else -> null
                            }
                            details?.let { Text(it, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                OutlinedButton(onClick = { draftSelection = emptySet(); onSelect(emptySet()) }, modifier = Modifier.weight(1f)) { Text("Clear") }
                Button(onClick = { onSelect(draftSelection) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text(if (isTaskPicker) "Link ${draftSelection.size} tasks" else "Use project") }
            }
        }
    }
}

@Composable
private fun NotesManagement(note: Note?, onClose: () -> Unit, onLock: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit, onDetails: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        NotesSheetShell(note?.title ?: "Manage note", "Manage this note", onClose, scrollable = true) {
            NotesMenuSectionTitle("ORGANISE")
            NotesManagementRow(if (note?.isEncrypted == true) "Unlock note" else "Lock note", if (note?.isEncrypted == true) "Unlock with your PIN" else "Require your PIN to open", if (note?.isEncrypted == true) Icons.Default.Lock else Icons.Default.LockOpen, onLock)
            NotesManagementRow("Duplicate", null, Icons.Default.ContentCopy, onDuplicate)
            NotesManagementRow("Details", "${note?.content?.split(NoteWordBoundaryPattern).orEmpty().size ?: 0} words · ${note?.let { noteEditedTime(it.lastEditedTime) }.orEmpty()}", Icons.Default.Info, onDetails)
            NotesMenuSectionTitle("SHARE")
            NotesManagementRow("Copy text", null, Icons.Default.ContentCopy, onCopy)
            NotesManagementRow("Share", null, Icons.Default.Share, onShare)
            NotesMenuSectionTitle("DANGER")
            NotesManagementRow("Delete note", "Moves to trash · undo available", Icons.Default.Delete, onDelete, destructive = true)
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space48), shape = RoundedCornerShape(NotesTokens.Space14), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.SurfaceRaised, contentColor = NotesTokens.TextSecondary)) { Text("Cancel", fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun NotesMenuSectionTitle(title: String) {
    Text(title, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, modifier = Modifier.fillMaxWidth().padding(start = NotesTokens.Space3, top = NotesTokens.Space4))
}

@Composable
private fun NotesManagementRow(title: String, detail: String?, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, destructive: Boolean = false) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (detail == null) NotesTokens.Space48 else NotesTokens.Space56).clip(RoundedCornerShape(NotesTokens.Space12)).clickable(onClick = onClick).padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space5), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(NotesTokens.Space36).clip(RoundedCornerShape(NotesTokens.Space10)).background(if (destructive) NotesTokens.Destructive.copy(alpha = .13f) else NotesTokens.SurfaceRaised), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (destructive) NotesTokens.Destructive else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18))
        }
        Spacer(Modifier.width(NotesTokens.Space10))
        Column(Modifier.weight(1f)) { Text(title, color = if (destructive) NotesTokens.Destructive else NotesTokens.TextPrimary, fontSize = NotesTokens.Type13, fontWeight = FontWeight.Medium); if (detail != null) Text(detail, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        if (!destructive && detail == null) Text("›", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type20)
    }
}

@Composable
private fun NotesLock(onClose: () -> Unit, onConfirm: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        NotesSheetShell("Lock this note", "Require your PIN to open it again", onClose) {
            listOf("Hide it from note previews", "Ask for your PIN when opening", "Unlock it later from the note menu").forEach { Text("•  $it", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type13) }
            Row(horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) { OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Cancel") }; Button(onClick = onConfirm, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Lock note") } }
        }
    }
}

@Composable
private fun NotesSelection(notes: List<NoteWithRelatedNames>, selected: Set<String>, onBack: () -> Unit, onToggle: (String) -> Unit, onSelectAll: () -> Unit, onFavorite: () -> Unit, onMove: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit, onLock: () -> Unit) {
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
