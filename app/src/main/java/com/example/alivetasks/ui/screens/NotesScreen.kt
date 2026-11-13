package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.notes.*
import com.example.alivetasks.ui.theme.AppTheme
import kotlinx.coroutines.delay

@Composable
fun NotesScreen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean = false,
    onClearInitialAddNote: () -> Unit = {},
    autoFocusQuickAdd: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val searchQuery by mainViewModel.noteSearchQuery.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()

    var noteToEdit by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    val uiAnimationsEnabled by mainViewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()
    var showNoteEditor by remember { mutableStateOf(initialAddNote) }
    var isGridView by remember { mutableStateOf(false) }
    val quickAddFocusRequester = remember { FocusRequester() }

    // Sync note editor open state with MainViewModel so floating bottom dock is hidden
    LaunchedEffect(showNoteEditor) {
        mainViewModel.setNoteEditorOpen(showNoteEditor)
    }

    DisposableEffect(Unit) {
        onDispose {
            mainViewModel.setNoteEditorOpen(false)
        }
    }

    var unlockedNoteIds by remember { mutableStateOf(setOf<String>()) }
    var noteToUnlock by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    var showUnlockPinDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    val handleNoteClick = { noteWithRelated: NoteWithRelatedNames ->
        if (noteWithRelated.note.isEncrypted && !unlockedNoteIds.contains(noteWithRelated.note.id)) {
            noteToUnlock = noteWithRelated
            if (!VaultCryptoManager.isVaultPinSet(context)) {
                showSetPinDialog = true
            } else {
                showUnlockPinDialog = true
            }
        } else {
            noteToEdit = noteWithRelated
            showNoteEditor = true
        }
    }

    LaunchedEffect(autoFocusQuickAdd) {
        if (autoFocusQuickAdd) {
            delay(150)
            try {
                quickAddFocusRequester.requestFocus()
            } catch (_: Exception) {}
            onAutoFocusHandled()
        }
    }

    LaunchedEffect(initialAddNote) {
        if (initialAddNote) {
            noteToEdit = null
            showNoteEditor = true
            onClearInitialAddNote()
        }
    }

    var activeFilterId by remember { mutableStateOf("all") }

    val filterCapsules = remember(notes, projects) {
        val list = mutableListOf<NoteCapsuleItem>()
        list.add(
            NoteCapsuleItem(
                id = "all",
                title = "All",
                count = notes.size,
                subLabel = "Total",
                icon = ModernIcons.RoundedNote,
                type = NoteFilterType.ALL
            )
        )
        val pinnedCount = notes.count { it.note.isPinned }
        list.add(
            NoteCapsuleItem(
                id = "pinned",
                title = "Pinned",
                count = pinnedCount,
                subLabel = "Starred",
                icon = ModernIcons.Pin,
                type = NoteFilterType.PINNED
            )
        )
        val vaultCount = notes.count { it.note.isEncrypted }
        list.add(
            NoteCapsuleItem(
                id = "vault",
                title = "Vault",
                count = vaultCount,
                subLabel = "Secure",
                icon = ModernIcons.Lock,
                type = NoteFilterType.VAULT
            )
        )
        val sevenDaysAgo = System.currentTimeMillis() - (7 * 86_400_000L)
        val recentCount = notes.count { it.note.lastEditedTime >= sevenDaysAgo }
        list.add(
            NoteCapsuleItem(
                id = "recent",
                title = "Recent",
                count = recentCount,
                subLabel = "7 Days",
                icon = ModernIcons.Clock,
                type = NoteFilterType.RECENT
            )
        )
        projects.forEach { proj ->
            val pCount = notes.count { it.note.projectId == proj.id }
            if (pCount > 0) {
                list.add(
                    NoteCapsuleItem(
                        id = "project_${proj.id}",
                        title = proj.name,
                        count = pCount,
                        subLabel = "Project",
                        icon = ProjectIcons.getIcon(proj.iconName, proj.name, proj.description),
                        type = NoteFilterType.PROJECT,
                        projectId = proj.id
                    )
                )
            }
        }
        list
    }

    val filteredNotes = remember(notes, activeFilterId, searchQuery) {
        var result = when {
            activeFilterId == "pinned" -> notes.filter { it.note.isPinned }
            activeFilterId == "vault" -> notes.filter { it.note.isEncrypted }
            activeFilterId == "recent" -> {
                val sevenDaysAgo = System.currentTimeMillis() - (7 * 86_400_000L)
                notes.filter { it.note.lastEditedTime >= sevenDaysAgo }
            }
            activeFilterId.startsWith("project_") -> {
                val pId = activeFilterId.removePrefix("project_")
                notes.filter { it.note.projectId == pId }
            }
            else -> notes
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            result = result.filter {
                it.note.title.lowercase().contains(q) || it.note.content.lowercase().contains(q) ||
                        it.projectName?.lowercase()?.contains(q) == true
            }
        }
        result
    }

    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.note.isPinned } }
    val unpinnedNotes = remember(filteredNotes) { filteredNotes.filter { !it.note.isPinned } }

    if (showNoteEditor) {
        FullScreenNoteEditor(
            noteToEdit = noteToEdit,
            projects = projects,
            allTasks = allTasks,
            mainViewModel = mainViewModel,
            onBack = { showNoteEditor = false },
            onSave = { title, content, projId, taskId, colorHex, isPinned, reminderTimeMillis, reminderMode, isEncrypted ->
                if (noteToEdit == null) {
                    mainViewModel.createNote(title, content, projId, taskId, colorHex, reminderTimeMillis, reminderMode, isEncrypted)
                } else {
                    mainViewModel.updateNote(
                        noteToEdit!!.note.copy(
                            title = title,
                            content = content,
                            projectId = projId,
                            taskId = taskId,
                            colorHex = colorHex,
                            isPinned = isPinned,
                            reminderTimeMillis = reminderTimeMillis,
                            reminderMode = reminderMode,
                            isEncrypted = isEncrypted
                        )
                    )
                }
                showNoteEditor = false
            },
            onDelete = { noteId ->
                mainViewModel.deleteNote(noteId)
                showNoteEditor = false
            }
        )
    } else {
        val colors = AppTheme.colors

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Notes",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colors.textPrimary
                )

                // Grid vs Timeline Toggle Button
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder,
                    modifier = Modifier
                        .size(38.dp)
                        .clickable { isGridView = !isGridView }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isGridView) Icons.Filled.ViewList else Icons.Filled.GridView,
                            contentDescription = "Toggle Grid or Timeline View",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Horizontal Capsules Bar
            NotesCapsulesBar(
                filterCapsules = filterCapsules,
                activeFilterId = activeFilterId,
                uiAnimationsEnabled = uiAnimationsEnabled,
                onFilterSelected = { activeFilterId = it }
            )

            // Search Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shadowElevation = if (colors.isDark) 0.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.Search,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search thoughts, ideas, links...",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = colors.textMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { mainViewModel.setSearchQuery(it) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary,
                                fontSize = 13.5.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { mainViewModel.setSearchQuery("") },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Notes Content: Empty State, Staggered Grid, or Timeline
            AnimatedContent(
                targetState = isGridView,
                transitionSpec = {
                    if (uiAnimationsEnabled) {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 1.02f, animationSpec = tween(180)))
                    } else {
                        EnterTransition.None.togetherWith(ExitTransition.None)
                    }
                },
                label = "notesViewModeSwitch",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { targetIsGrid ->
                if (filteredNotes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 48.dp, bottom = 110.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No notes match '$searchQuery'" else "No notes found",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap the + button to capture a thought",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                } else if (targetIsGrid) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp
                    ) {
                        if (pinnedNotes.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Text(
                                    text = "PINNED (${pinnedNotes.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(pinnedNotes, key = { it.note.id }) { noteWithRelated ->
                                Box(modifier = if (uiAnimationsEnabled) Modifier.animateItem() else Modifier) {
                                    NoteCardItem(
                                        noteWithRelated = noteWithRelated,
                                        onTogglePin = { id, pinned -> mainViewModel.toggleNotePinned(id, pinned) },
                                        onClick = { handleNoteClick(noteWithRelated) },
                                        onDelete = { mainViewModel.deleteNote(noteWithRelated.note.id) }
                                    )
                                }
                            }
                        }

                        if (unpinnedNotes.isNotEmpty()) {
                            if (pinnedNotes.isNotEmpty()) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    Text(
                                        text = "ALL NOTES (${unpinnedNotes.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        ),
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                }
                            }
                            items(unpinnedNotes, key = { it.note.id }) { noteWithRelated ->
                                Box(modifier = if (uiAnimationsEnabled) Modifier.animateItem() else Modifier) {
                                    NoteCardItem(
                                        noteWithRelated = noteWithRelated,
                                        onTogglePin = { id, pinned -> mainViewModel.toggleNotePinned(id, pinned) },
                                        onClick = { handleNoteClick(noteWithRelated) },
                                        onDelete = { mainViewModel.deleteNote(noteWithRelated.note.id) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredNotes, key = { it.note.id }) { noteWithRelated ->
                            Box(modifier = if (uiAnimationsEnabled) Modifier.animateItem() else Modifier) {
                                TimelineNoteRow(
                                    noteWithRelated = noteWithRelated,
                                    onTogglePin = { id, pinned -> mainViewModel.toggleNotePinned(id, pinned) },
                                    onClick = { handleNoteClick(noteWithRelated) },
                                    onDelete = { mainViewModel.deleteNote(noteWithRelated.note.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSetPinDialog) {
            SetVaultPinDialog(
                onDismiss = {
                    showSetPinDialog = false
                    noteToUnlock = null
                },
                onPinSet = {
                    showSetPinDialog = false
                    noteToUnlock?.let {
                        unlockedNoteIds = unlockedNoteIds + it.note.id
                        noteToEdit = it
                        showNoteEditor = true
                        noteToUnlock = null
                    }
                }
            )
        }

        if (showUnlockPinDialog && noteToUnlock != null) {
            UnlockVaultPinDialog(
                noteTitle = noteToUnlock!!.note.title,
                onDismiss = {
                    showUnlockPinDialog = false
                    noteToUnlock = null
                },
                onUnlocked = {
                    unlockedNoteIds = unlockedNoteIds + noteToUnlock!!.note.id
                    noteToEdit = noteToUnlock
                    showNoteEditor = true
                    showUnlockPinDialog = false
                    noteToUnlock = null
                }
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Backward Compatibility Delegates for External Callers in other packages/screens
// -----------------------------------------------------------------------------
@Composable
fun FullScreenNoteEditor(
    noteToEdit: NoteWithRelatedNames?,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    onSave: (title: String, content: String, projectId: String?, taskId: String?, colorHex: String?, isPinned: Boolean, reminderTimeMillis: Long?, reminderMode: String, isEncrypted: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    presetTitle: String? = null,
    presetContent: String? = null
) = com.example.alivetasks.ui.screens.notes.FullScreenNoteEditor(
    noteToEdit = noteToEdit,
    projects = projects,
    allTasks = allTasks,
    mainViewModel = mainViewModel,
    onBack = onBack,
    onSave = onSave,
    onDelete = onDelete,
    presetTitle = presetTitle,
    presetContent = presetContent
)
