package com.example.alivetasks.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.alivetasks.data.crypto.VaultCryptoManager
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.text.selection.SelectionContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.outlined.PushPin
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.reminder.ReminderManager
import java.util.Calendar
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.screens.home.ProjectDetailSheet
import com.example.alivetasks.ui.screens.TaskSheetContent
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.theme.AppTheme
import com.example.alivetasks.ui.theme.LocalAppColors
import com.example.alivetasks.ui.theme.blendColors

fun Modifier.simpleVerticalScrollbar(
    state: LazyListState,
    width: androidx.compose.ui.unit.Dp = 3.5.dp,
    color: Color
): Modifier = this.drawWithContent {
    drawContent()
    val firstVisible = state.layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
    val totalItems = state.layoutInfo.totalItemsCount
    val visibleItems = state.layoutInfo.visibleItemsInfo.size
    if (totalItems > 0 && visibleItems < totalItems) {
        val viewHeight = this.size.height
        val barHeight = (viewHeight * visibleItems / totalItems).coerceAtLeast(24.dp.toPx())
        val maxScrollableItems = (totalItems - visibleItems).coerceAtLeast(1)
        val scrollProgress = (firstVisible.toFloat() / maxScrollableItems).coerceIn(0f, 1f)
        val barOffsetY = (viewHeight - barHeight) * scrollProgress
        drawRoundRect(
            color = color,
            topLeft = Offset(this.size.width - width.toPx() - 2.dp.toPx(), barOffsetY),
            size = Size(width.toPx(), barHeight),
            cornerRadius = CornerRadius(width.toPx() / 2, width.toPx() / 2)
        )
    }
}

// Note colors removed — all notes follow the active app theme cleanly

enum class NoteFilterType {
    ALL, PINNED, VAULT, RECENT, PROJECT
}

data class NoteCapsuleItem(
    val id: String,
    val title: String,
    val count: Int,
    val subLabel: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val type: NoteFilterType,
    val projectId: String? = null
)

fun Modifier.dashedBorder(
    width: androidx.compose.ui.unit.Dp,
    color: Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    dashLength: androidx.compose.ui.unit.Dp = 7.dp,
    gapLength: androidx.compose.ui.unit.Dp = 5.dp
): Modifier = this.drawBehind {
    val stroke = Stroke(
        width = width.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(dashLength.toPx(), gapLength.toPx()), 0f
        )
    )
    drawRoundRect(
        color = color,
        style = stroke,
        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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

    var selectedProjectIdFilter by remember { mutableStateOf<String?>(null) }
    var noteToEdit by remember { mutableStateOf<NoteWithRelatedNames?>(null) }
    val uiAnimationsEnabled by mainViewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()
    var showNoteEditor by remember { mutableStateOf(initialAddNote) }
    var isGridView by remember { mutableStateOf(false) }
    val quickAddFocusRequester = remember { FocusRequester() }

    // Sync note editor open state with MainViewModel so floating bottom dock is hidden!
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
            } catch (e: Exception) {}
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

    // If editor is open, render Full Screen Note Editor (NO POPUP!)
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
            // Modern Editorial Header (modeled directly on reference)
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

            // Horizontal Smart Filter Strip (Signature Vertical Capsules with Rich Category & Project Filters)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filterCapsules, key = { it.id }) { item ->
                    val isSelected = activeFilterId == item.id

                    val pillBg = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground
                    val pillBorder = if (isSelected) null else colors.secondaryPillBorder
                    val topTextColor = if (isSelected) colors.actionPillMutedContent else colors.textSecondary
                    val centerNumberColor = if (isSelected) colors.actionPillContent else colors.textPrimary
                    val bottomBadgeBg = if (isSelected) colors.actionPillSubtleBadgeBg else colors.cardSurfaceSubtle
                    val bottomBadgeTextColor = if (isSelected) colors.actionPillSubtleBadgeText else colors.textSecondary

                    val pillScale by animateFloatAsState(
                        targetValue = if (isSelected && uiAnimationsEnabled) 1.05f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 320f),
                        label = "filterPillScale"
                    )

                    Surface(
                        modifier = Modifier
                            .widthIn(min = 78.dp, max = 98.dp)
                            .height(94.dp)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                activeFilterId = if (activeFilterId == item.id && item.id != "all") "all" else item.id
                            },
                        shape = RoundedCornerShape(22.dp),
                        color = pillBg,
                        border = pillBorder,
                        shadowElevation = if (colors.isDark || isSelected) 0.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 9.dp, horizontal = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 26.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.wrapContentSize()
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = topTextColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.5.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        color = topTextColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "${item.count}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                ),
                                color = centerNumberColor
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bottomBadgeBg
                            ) {
                                Text(
                                    text = item.subLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.sp
                                    ),
                                    color = bottomBadgeTextColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Modern Pill Search Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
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
                        imageVector = Icons.Default.Search,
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

            // Notes Content: Empty State, Staggered Grid, or Timeline with dynamic AnimatedContent transition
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
                    // 2-Column Staggered Grid (Fixed: clean, compact, non-wrapping cards!)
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
                                        onClick = { handleNoteClick(noteWithRelated) }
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
                                        onClick = { handleNoteClick(noteWithRelated) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Primary List View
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
                                    onClick = { handleNoteClick(noteWithRelated) }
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

@Composable
fun TimelineNoteRow(
    noteWithRelated: NoteWithRelatedNames,
    onTogglePin: (String, Boolean) -> Unit,
    onClick: () -> Unit
) {
    val note = noteWithRelated.note
    val colors = AppTheme.colors

    val timeLabel = remember(note.lastEditedTime) {
        val now = System.currentTimeMillis()
        val diff = now - note.lastEditedTime
        when {
            diff < 60_000L -> "Just now"
            diff < 3600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L && android.text.format.DateUtils.isToday(note.lastEditedTime) -> {
                val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
                "Today, ${sdf.format(Date(note.lastEditedTime))}"
            }
            else -> {
                val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                sdf.format(Date(note.lastEditedTime))
            }
        }
    }

    val cardBg = remember(note.colorHex, colors) { colors.tintedCardBackground(note.colorHex) }
    val cardBorderStroke = remember(note.colorHex, colors) { colors.tintedCardBorder(note.colorHex) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = cardBorderStroke,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        note.isEncrypted -> Color(0xFF3B82F6).copy(alpha = 0.14f)
                        noteWithRelated.taskName != null -> Color(0xFF10B981).copy(alpha = 0.14f)
                        note.reminderTimeMillis != null -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                        else -> colors.cardSurfaceSubtle
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                note.isEncrypted -> Icons.Default.Lock
                                noteWithRelated.taskName != null -> Icons.Default.Check
                                note.reminderTimeMillis != null -> Icons.Default.Notifications
                                else -> Icons.Default.Description
                            },
                            contentDescription = null,
                            tint = when {
                                note.isEncrypted -> Color(0xFF60A5FA)
                                noteWithRelated.taskName != null -> Color(0xFF34D399)
                                note.reminderTimeMillis != null -> Color(0xFFFBBF24)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (note.title.isBlank()) "Untitled Note" else note.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleText = when {
                        note.isEncrypted -> "Encrypted secure note"
                        noteWithRelated.projectName != null && note.content.isNotBlank() ->
                            "${noteWithRelated.projectName} · ${note.content.replace('\n', ' ')}"
                        noteWithRelated.projectName != null -> noteWithRelated.projectName
                        note.content.isNotBlank() -> note.content.replace('\n', ' ')
                        else -> "Empty note"
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onTogglePin(note.id, !note.isPinned) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (note.isPinned) "Unpin Note" else "Pin Note",
                        tint = if (note.isPinned) Color(0xFFF59E0B) else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (note.isPinned) {
                        val pinColor = if (colors.isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (colors.isDark) Color(0xFF452E1B) else Color(0xFFFEF3C7)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Pin,
                                    contentDescription = null,
                                    tint = pinColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pinned",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = pinColor
                                )
                            }
                        }
                    }

                    if (note.isEncrypted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Vault",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (note.reminderTimeMillis != null) {
                        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(note.reminderTimeMillis!!))
                        val clockColor = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Clock,
                                    contentDescription = null,
                                    tint = clockColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = clockColor
                                )
                            }
                        }
                    }

                    if (noteWithRelated.projectName != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardSurfaceSubtle,
                            border = colors.cardBorder
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.RoundedFolder,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = noteWithRelated.projectName!!,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.5.sp
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp
                        ),
                        color = colors.textMuted
                    )

                    noteWithRelated.projectName?.let { projName ->
                        val initials = projName.take(2).uppercase()
                        Surface(
                            shape = CircleShape,
                            color = colors.cardSurfaceSubtle,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// FULL SCREEN NOTE EDITOR (Apple Notes / Notion Style - NO POPUPS)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenNoteEditor(
    noteToEdit: NoteWithRelatedNames?,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    onSave: (title: String, content: String, projectId: String?, taskId: String?, colorHex: String?, isPinned: Boolean, reminderTimeMillis: Long?, reminderMode: String, isEncrypted: Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler { onBack() }
    val colors = AppTheme.colors
    val context = LocalContext.current
    val projectsWithStats by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val allNotes by mainViewModel.notes.collectAsStateWithLifecycle()
    var selectedProjectForDetails by remember { mutableStateOf<ProjectWithStats?>(null) }
    var selectedTaskForDetails by remember { mutableStateOf<TaskWithRelatedNames?>(null) }
    var isEncrypted by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.isEncrypted ?: false) }
    var title by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.title ?: "") }
    var content by remember(noteToEdit?.note?.id) {
        mutableStateOf(
            if (noteToEdit?.note?.isEncrypted == true) {
                VaultCryptoManager.decryptNoteContent(noteToEdit.note.content)
            } else {
                noteToEdit?.note?.content ?: ""
            }
        )
    }
    var showSetPinDialogInEditor by remember { mutableStateOf(false) }
    var selectedProjectId by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.projectId) }
    var selectedTaskId by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.taskId) }
    var selectedColorHex by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.colorHex) }
    var isPinned by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.isPinned ?: false) }
    var reminderTimeMillis by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit?.note?.reminderTimeMillis) }
    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var reminderMode by remember(noteToEdit?.note?.id) {
        mutableStateOf(noteToEdit?.note?.reminderMode ?: ReminderManager.MODE_NOTIFICATION)
    }
    var showReminderDialog by remember { mutableStateOf(false) }
    var isReadOnly by remember(noteToEdit?.note?.id) { mutableStateOf(noteToEdit != null) }

    val clipboardManager = LocalClipboardManager.current
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            ttsEngine?.stop()
            ttsEngine?.shutdown()
            ttsEngine = null
        }
    }

    var showProjectPickerDialog by remember { mutableStateOf(false) }
    var showTaskPickerDialog by remember { mutableStateOf(false) }

    val tonight8Pm = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
    }

    val selectedColorParsed = remember(selectedColorHex) {
        if (selectedColorHex != null) {
            try {
                Color(android.graphics.Color.parseColor(selectedColorHex))
            } catch (e: Exception) {
                null
            }
        } else null
    }

    if (showReminderDialog) {
        val in5Seconds = remember { System.currentTimeMillis() + 5_000L }
        val in15Minutes = remember { System.currentTimeMillis() + 15 * 60_000L }
        val in1Hour = remember { System.currentTimeMillis() + 60 * 60 * 1000L }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dialogIcon = when (reminderMode) {
                        ReminderManager.MODE_ALARM -> ModernIcons.Clock
                        ReminderManager.MODE_CALL -> ModernIcons.Phone
                        else -> ModernIcons.Bell
                    }
                    Icon(imageVector = dialogIcon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    Text("Note Reminder & Alert", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Alert Type 3-Way Segment Selector
                    Text(
                        text = "ALERT TYPE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val modes = listOf(
                                Triple(ReminderManager.MODE_NOTIFICATION, "Notification", ModernIcons.Bell),
                                Triple(ReminderManager.MODE_ALARM, "Alarm", ModernIcons.Clock),
                                Triple(ReminderManager.MODE_CALL, "Mock Call", ModernIcons.Phone)
                            )

                            modes.forEach { (mode, label, icon) ->
                                val isSelected = reminderMode == mode
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { reminderMode = mode }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 7.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "QUICK PRESETS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val is5sSelected = selectedPreset == "5s" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in5Seconds) < 4_000L)
                        FilterChip(
                            selected = is5sSelected,
                            onClick = {
                                selectedPreset = "5s"
                                reminderTimeMillis = System.currentTimeMillis() + 5_000L
                            },
                            label = { Text("In 5s", fontSize = 11.sp) }
                        )
                        val is15mSelected = selectedPreset == "15m" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in15Minutes) < 60_000L)
                        FilterChip(
                            selected = is15mSelected,
                            onClick = {
                                selectedPreset = "15m"
                                reminderTimeMillis = System.currentTimeMillis() + 15 * 60_000L
                            },
                            label = { Text("15m", fontSize = 11.sp) }
                        )
                        val is1HourSelected = selectedPreset == "1h" || (reminderTimeMillis != null && Math.abs(reminderTimeMillis!! - in1Hour) < 120_000L)
                        FilterChip(
                            selected = is1HourSelected,
                            onClick = {
                                selectedPreset = "1h"
                                reminderTimeMillis = System.currentTimeMillis() + 3600_000L
                            },
                            label = { Text("1h", fontSize = 11.sp) }
                        )
                        val isTonightSelected = selectedPreset == "tonight" || (reminderTimeMillis != null && reminderTimeMillis == tonight8Pm)
                        FilterChip(
                            selected = isTonightSelected,
                            onClick = {
                                selectedPreset = "tonight"
                                reminderTimeMillis = tonight8Pm
                            },
                            label = { Text("Tonight", fontSize = 11.sp) }
                        )
                    }

                    // Pick Custom Time Surface
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val cal = Calendar.getInstance()
                                reminderTimeMillis?.let { cal.timeInMillis = it }
                                android.app.TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        val c = Calendar.getInstance()
                                        c.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                        c.set(Calendar.MINUTE, minute)
                                        c.set(Calendar.SECOND, 0)
                                        if (c.timeInMillis <= System.currentTimeMillis()) {
                                            c.add(Calendar.DAY_OF_YEAR, 1)
                                        }
                                        selectedPreset = "custom"
                                        reminderTimeMillis = c.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    false
                                ).show()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (reminderTimeMillis != null) {
                                    java.text.SimpleDateFormat("EEE, MMM d • h:mm a", java.util.Locale.getDefault())
                                        .format(java.util.Date(reminderTimeMillis!!))
                                } else "Pick custom time...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (reminderTimeMillis != null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            )
                            Icon(
                                imageVector = ModernIcons.Clock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showReminderDialog = false }) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    reminderTimeMillis = null
                    selectedPreset = null
                    showReminderDialog = false
                }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    val isDark = colors.isDark

    // Note card surface & border dynamically tinted via centralized standard design system
    val cardBgColor = remember(selectedColorHex, colors) {
        colors.tintedCardBackground(selectedColorHex)
    }
    val cardBorder = remember(selectedColorHex, colors) {
        colors.tintedCardBorder(selectedColorHex)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    Text(
                        text = "Notes",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(38.dp)
                            .clickable { onBack() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.ArrowLeft,
                                contentDescription = "Back to Notes",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                actions = {
                    if (isReadOnly) {
                        // 1. Voice TTS Audio Listen Button (Theme Circle Button)
                        Surface(
                            shape = CircleShape,
                            color = if (isSpeaking) colors.actionPillBackground else colors.circleButtonBackground,
                            border = if (isSpeaking) null else colors.circleButtonBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable {
                                    if (isSpeaking) {
                                        ttsEngine?.stop()
                                        isSpeaking = false
                                    } else {
                                        val textToSpeak = if (title.isNotBlank()) "$title. $content" else content
                                        if (textToSpeak.isNotBlank()) {
                                            if (ttsEngine == null) {
                                                ttsEngine = TextToSpeech(context) { status ->
                                                    if (status == TextToSpeech.SUCCESS) {
                                                        ttsEngine?.language = Locale.getDefault()
                                                        ttsEngine?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "NOTE_TTS")
                                                        isSpeaking = true
                                                    }
                                                }
                                            } else {
                                                ttsEngine?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "NOTE_TTS")
                                                isSpeaking = true
                                            }
                                            Toast.makeText(context, "Reading note aloud...", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ModernIcons.Speaker,
                                    contentDescription = if (isSpeaking) "Stop Reading" else "Listen to Note",
                                    tint = if (isSpeaking) colors.actionPillContent else colors.circleButtonTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 2. Overflow 3-Dots Menu Button
                        var showMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = colors.circleButtonBackground,
                                border = colors.circleButtonBorder,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { showMoreMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Note Options",
                                        tint = colors.circleButtonTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Unpin Note" else "Pin Note") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = null,
                                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        isPinned = !isPinned
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text(if (isEncrypted) "Unlock (Decrypt Note)" else "Lock Note (Encrypt AES-256)") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isEncrypted) ModernIcons.LockOpen else ModernIcons.Lock,
                                            contentDescription = null,
                                            tint = if (isEncrypted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        if (!isEncrypted) {
                                            if (!VaultCryptoManager.isVaultPinSet(context)) {
                                                showSetPinDialogInEditor = true
                                            } else {
                                                isEncrypted = true
                                                val cipher = VaultCryptoManager.encryptNoteContent(content.trim())
                                                onSave(
                                                    title.trim(),
                                                    cipher,
                                                    selectedProjectId,
                                                    selectedTaskId,
                                                    selectedColorHex,
                                                    isPinned,
                                                    reminderTimeMillis,
                                                    reminderMode,
                                                    true
                                                )
                                                Toast.makeText(context, "Note is now locked & encrypted!", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            isEncrypted = false
                                            onSave(
                                                title.trim(),
                                                content.trim(),
                                                selectedProjectId,
                                                selectedTaskId,
                                                selectedColorHex,
                                                isPinned,
                                                reminderTimeMillis,
                                                reminderMode,
                                                false
                                            )
                                            Toast.makeText(context, "Note lock removed", Toast.LENGTH_SHORT).show()
                                        }
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text(if (reminderTimeMillis != null) "Edit Reminder" else "Set Reminder") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = ModernIcons.RoundedCalendar,
                                            contentDescription = null,
                                            tint = if (reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showReminderDialog = true
                                        showMoreMenu = false
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text("Copy Note") },
                                    leadingIcon = {
                                        Icon(ModernIcons.Copy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        val copyText = if (title.isNotBlank()) "$title\n\n$content" else content
                                        clipboardManager.setText(AnnotatedString(copyText))
                                        Toast.makeText(context, "Note copied to clipboard", Toast.LENGTH_SHORT).show()
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Share Note") },
                                    leadingIcon = {
                                        Icon(ModernIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, title)
                                            putExtra(Intent.EXTRA_TEXT, if (title.isNotBlank()) "$title\n\n$content" else content)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Note via"))
                                        showMoreMenu = false
                                    }
                                )

                                if (noteToEdit != null) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Delete Note", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(ModernIcons.Trash, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onDelete(noteToEdit.note.id)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 3. Edit Capsule Button (Signature High-Contrast Inverted Pill: Black on Light, White on Dark!)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(38.dp)
                                .clickable { isReadOnly = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.PenNib,
                                    contentDescription = null,
                                    tint = colors.actionPillContent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = colors.actionPillContent
                                )
                            }
                        }
                    } else {
                        // Edit Mode Actions: Pin, Overflow More menu, Save
                        Surface(
                            shape = CircleShape,
                            color = if (isPinned) colors.actionPillBackground else colors.circleButtonBackground,
                            border = if (isPinned) null else colors.circleButtonBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { isPinned = !isPinned }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = "Pin Note",
                                    tint = if (isPinned) colors.actionPillContent else colors.circleButtonTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        var showEditMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = colors.circleButtonBackground,
                                border = colors.circleButtonBorder,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { showEditMoreMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Note Options",
                                        tint = colors.circleButtonTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showEditMoreMenu,
                                onDismissRequest = { showEditMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Copy Note") },
                                    leadingIcon = {
                                        Icon(ModernIcons.Copy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        val copyText = if (title.isNotBlank()) "$title\n\n$content" else content
                                        clipboardManager.setText(AnnotatedString(copyText))
                                        Toast.makeText(context, "Note copied to clipboard", Toast.LENGTH_SHORT).show()
                                        showEditMoreMenu = false
                                    }
                                )

                                if (noteToEdit != null) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Delete Note", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(ModernIcons.Trash, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showEditMoreMenu = false
                                            onDelete(noteToEdit.note.id)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Save Capsule Button (Signature High-Contrast Inverted Pill: Black on Light, White on Dark!)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(38.dp)
                                .clickable {
                                    val finalReminderTime = when (selectedPreset) {
                                        "5s" -> System.currentTimeMillis() + 5_000L
                                        "15m" -> System.currentTimeMillis() + 15 * 60_000L
                                        "1h" -> System.currentTimeMillis() + 60 * 60_000L
                                        "tonight" -> tonight8Pm
                                        else -> reminderTimeMillis
                                    }
                                    val finalContent = if (isEncrypted) {
                                        VaultCryptoManager.encryptNoteContent(content.trim())
                                    } else {
                                        content.trim()
                                    }
                                    onSave(
                                        title.trim(),
                                        finalContent,
                                        selectedProjectId,
                                        selectedTaskId,
                                        selectedColorHex,
                                        isPinned,
                                        finalReminderTime,
                                        reminderMode,
                                        isEncrypted
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Check,
                                    contentDescription = null,
                                    tint = colors.actionPillContent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = colors.actionPillContent
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.screenBackground
                )
            )
        },
        containerColor = colors.screenBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBgColor,
                border = cardBorder,
                shadowElevation = if (isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isReadOnly) {
                    // Read-Only Clean Viewing Mode
                    SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            // Active Text-To-Speech Speaking Banner
                            if (isSpeaking) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDark) Color(0xFF32303A) else Color(0xFFF0EBE5),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp)
                                        .clickable {
                                            ttsEngine?.stop()
                                            isSpeaking = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Speaker,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Reading note aloud...",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Stop",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            if (title.isNotBlank()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                )
                            }

                            // Metadata Badges (signature capsules matching bottom bar aesthetic)
                            val wordCount = remember(content) {
                                if (content.isBlank()) 0 else content.trim().split("\\s+".toRegex()).size
                            }
                            val readTimeMin = remember(wordCount) { (wordCount / 180).coerceAtLeast(1) }
                            val selectedProj = projects.find { it.id == selectedProjectId }
                            val selectedTask = allTasks.find { it.task.id == selectedTaskId }

                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 1. Word Count & Read Time Badge (High contrast)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.secondaryPillBackground,
                                    border = colors.secondaryPillBorder
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.Sparkle,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "$wordCount words • ${readTimeMin}m read",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp
                                            ),
                                            color = colors.textPrimary
                                        )
                                    }
                                }

                                // 2. Project Pill (Clickable -> Opens Project Details Tray)
                                if (selectedProj != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.secondaryPillBackground,
                                        border = colors.secondaryPillBorder,
                                        modifier = Modifier.clickable {
                                            selectedProjectForDetails = projectsWithStats.find { it.project.id == selectedProj.id }
                                                ?: ProjectWithStats(
                                                    project = selectedProj,
                                                    totalTasks = allTasks.count { it.task.projectId == selectedProj.id },
                                                    completedTasks = allTasks.count { it.task.projectId == selectedProj.id && it.task.status == UiConstants.TaskStatus.DONE }
                                                )
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = ProjectIcons.getIcon(selectedProj.iconName, selectedProj.name, selectedProj.description),
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = selectedProj.name,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = colors.textPrimary
                                            )
                                        }
                                    }
                                }

                                // 3. Task Pill (Clickable -> Opens Task Details Tray)
                                if (selectedTask != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.secondaryPillBackground,
                                        border = colors.secondaryPillBorder,
                                        modifier = Modifier.clickable {
                                            selectedTaskForDetails = selectedTask
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.RoundedTasks,
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = selectedTask.task.taskName,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // 4. Encrypted Security Badge
                                if (isEncrypted) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFEFF6FF)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFF60A5FA),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Encrypted",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = Color(0xFF60A5FA)
                                            )
                                        }
                                    }
                                }

                                // 5. Reminder Badge (if active)
                                if (reminderTimeMillis != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Clock,
                                                contentDescription = null,
                                                tint = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            val reminderText = run {
                                                val isToday = android.text.format.DateUtils.isToday(reminderTimeMillis!!)
                                                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(reminderTimeMillis!!))
                                                if (isToday) "Today, $timeStr" else {
                                                    val dStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(reminderTimeMillis!!))
                                                    "$dStr, $timeStr"
                                                }
                                            }
                                            Text(
                                                text = reminderText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            )

                            if (content.isNotBlank()) {
                                Text(
                                    text = content,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = 26.sp,
                                        fontSize = 16.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Text(
                                    text = "No additional text content. Tap 'Edit' to add details.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }
                    }
                } else {
                    // Edit Mode Layout inside card
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        if (isEncrypted) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "End-to-End Encrypted (AES-256-GCM) • Private & Secure",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        val selectedProj = projects.find { it.id == selectedProjectId }
                        val selectedTask = allTasks.find { it.task.id == selectedTaskId }
                        val hasReminder = reminderTimeMillis != null

                        // Title Field with Action Icons sticking to the right corner
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            TextField(
                                value = title,
                                onValueChange = { title = it },
                                placeholder = {
                                    Text(
                                        "Title",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textMuted.copy(alpha = 0.45f)
                                        )
                                    )
                                },
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    color = colors.textPrimary
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.actionPillBackground
                                ),
                                modifier = Modifier.weight(1f),
                                singleLine = false,
                                maxLines = 4
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 2.dp)
                            ) {
                                // Reminder Icon Button
                                Surface(
                                    shape = CircleShape,
                                    color = if (hasReminder) {
                                        if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                                    } else colors.secondaryPillBackground,
                                    border = if (hasReminder) null else colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { showReminderDialog = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = ModernIcons.Bell,
                                            contentDescription = if (hasReminder) "Edit Reminder" else "Set Reminder",
                                            modifier = Modifier.size(17.dp),
                                            tint = if (hasReminder) {
                                                if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                                            } else colors.textSecondary
                                        )
                                    }
                                }

                                // Lock Icon Button (sticking to the far right corner)
                                Surface(
                                    shape = CircleShape,
                                    color = if (isEncrypted) {
                                        if (colors.isDark) Color(0xFF1E293B) else Color(0xFFEFF6FF)
                                    } else colors.secondaryPillBackground,
                                    border = if (isEncrypted) null else colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable {
                                            if (!isEncrypted) {
                                                if (!VaultCryptoManager.isVaultPinSet(context)) {
                                                    showSetPinDialogInEditor = true
                                                } else {
                                                    isEncrypted = true
                                                    Toast.makeText(context, "Note will be encrypted on save", Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                isEncrypted = false
                                                Toast.makeText(context, "Encryption turned off", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isEncrypted) ModernIcons.Lock else ModernIcons.LockOpen,
                                            contentDescription = if (isEncrypted) "Encrypted Note" else "Lock Note",
                                            modifier = Modifier.size(17.dp),
                                            tint = if (isEncrypted) Color(0xFF60A5FA) else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Inline Metadata Properties Bar (Projects & Tasks)
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Project Pill
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedProj != null) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                                    border = if (selectedProj != null) colors.cardBorder else colors.secondaryPillBorder,
                                    modifier = Modifier.clickable { showProjectPickerDialog = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.RoundedFolder,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = if (selectedProj != null) colors.textPrimary else colors.textSecondary
                                        )
                                        Text(
                                            text = selectedProj?.name ?: "Add Project",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selectedProj != null) FontWeight.SemiBold else FontWeight.Normal,
                                                fontSize = 11.5.sp
                                            ),
                                            color = if (selectedProj != null) colors.textPrimary else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (selectedProj != null) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear Project",
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clickable { selectedProjectId = null },
                                                tint = colors.textMuted
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Task Pill
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedTask != null) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                                    border = if (selectedTask != null) colors.cardBorder else colors.secondaryPillBorder,
                                    modifier = Modifier.clickable { showTaskPickerDialog = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.RoundedTasks,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = if (selectedTask != null) colors.textPrimary else colors.textSecondary
                                        )
                                        Text(
                                            text = selectedTask?.task?.taskName ?: "Link Task",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selectedTask != null) FontWeight.SemiBold else FontWeight.Normal,
                                                fontSize = 11.5.sp
                                            ),
                                            color = if (selectedTask != null) colors.textPrimary else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (selectedTask != null) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear Task",
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clickable { selectedTaskId = null },
                                                tint = colors.textMuted
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Active Reminder Pill (shown only when a reminder is active)
                            if (hasReminder) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (colors.isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE),
                                        modifier = Modifier.clickable { showReminderDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Clock,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                                            )
                                            val reminderText = run {
                                                val isToday = android.text.format.DateUtils.isToday(reminderTimeMillis!!)
                                                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(reminderTimeMillis!!))
                                                if (isToday) "Today, $timeStr" else {
                                                    val dStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(reminderTimeMillis!!))
                                                    "$dStr, $timeStr"
                                                }
                                            }
                                            Text(
                                                text = reminderText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear Reminder",
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clickable { reminderTimeMillis = null; selectedPreset = null },
                                                tint = colors.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                        )

                        // Content Body Field (Expands to fill all remaining space!)
                        TextField(
                            value = content,
                            onValueChange = { content = it },
                            placeholder = {
                                Text(
                                    "Start typing your note, ideas, meeting summary, or checklist...",
                                    style = MaterialTheme.typography.bodyLarge.copy(color = colors.textMuted.copy(alpha = 0.5f))
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 24.sp,
                                color = colors.textPrimary
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                cursorColor = colors.actionPillBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }

        if (showProjectPickerDialog) {
            var projectSearchQuery by remember { mutableStateOf("") }
            val filteredProjects = remember(projects, projectSearchQuery) {
                if (projectSearchQuery.isBlank()) projects
                else projects.filter {
                    it.name.contains(projectSearchQuery, ignoreCase = true) ||
                    (it.description?.contains(projectSearchQuery, ignoreCase = true) == true)
                }
            }
            val projectListState = rememberLazyListState()

            AlertDialog(
                onDismissRequest = { showProjectPickerDialog = false },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedFolder,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Link Project",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = colors.textPrimary
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (projects.size >= 4) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.secondaryPillBackground,
                                border = colors.secondaryPillBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = colors.textSecondary
                                    )
                                    BasicTextField(
                                        value = projectSearchQuery,
                                        onValueChange = { projectSearchQuery = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                        cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.textPrimary),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { innerTextField ->
                                            if (projectSearchQuery.isEmpty()) {
                                                Text(
                                                    "Search projects...",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textMuted
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            state = projectListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .simpleVerticalScrollbar(
                                    state = projectListState,
                                    color = colors.textSecondary.copy(alpha = 0.4f)
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Modernized Independent Note Card (Replaces "No Project Standalone")
                            item {
                                val isSelected = selectedProjectId == null
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                                    border = if (isSelected) colors.cardBorder else colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedProjectId = null
                                            showProjectPickerDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.Sparkle,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Independent Note",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "General note not linked to any project",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = ModernIcons.Check,
                                                contentDescription = "Selected",
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Project Items
                            items(filteredProjects, key = { it.id }) { proj ->
                                val isSelected = selectedProjectId == proj.id
                                val projTaskCount = allTasks.count { it.task.projectId == proj.id }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                                    border = if (isSelected) null else colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedProjectId = proj.id
                                            showProjectPickerDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = ProjectIcons.getIcon(proj.iconName, proj.name, proj.description),
                                            contentDescription = null,
                                            tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = proj.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (!proj.description.isNullOrBlank()) proj.description else "$projTaskCount tasks",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) colors.actionPillMutedContent else colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = ModernIcons.Check,
                                                contentDescription = "Selected",
                                                tint = colors.actionPillContent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showProjectPickerDialog = false }) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                },
                containerColor = colors.cardBackground,
                shape = RoundedCornerShape(20.dp)
            )
        }

        if (showTaskPickerDialog) {
            var taskSearchQuery by remember { mutableStateOf("") }
            val filteredTasks = remember(allTasks, taskSearchQuery) {
                if (taskSearchQuery.isBlank()) allTasks
                else allTasks.filter {
                    it.task.taskName.contains(taskSearchQuery, ignoreCase = true) ||
                    (it.projectName?.contains(taskSearchQuery, ignoreCase = true) == true)
                }
            }
            val taskListState = rememberLazyListState()

            AlertDialog(
                onDismissRequest = { showTaskPickerDialog = false },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedTasks,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Link Task",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = colors.textPrimary
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (allTasks.size >= 4) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.secondaryPillBackground,
                                border = colors.secondaryPillBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = colors.textSecondary
                                    )
                                    BasicTextField(
                                        value = taskSearchQuery,
                                        onValueChange = { taskSearchQuery = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                        cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.textPrimary),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { innerTextField ->
                                            if (taskSearchQuery.isEmpty()) {
                                                Text(
                                                    "Search tasks...",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textMuted
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            state = taskListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .simpleVerticalScrollbar(
                                    state = taskListState,
                                    color = colors.textSecondary.copy(alpha = 0.4f)
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Modernized Independent Note Card (Replaces "No Task Standalone")
                            item {
                                val isSelected = selectedTaskId == null
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                                    border = if (isSelected) colors.cardBorder else colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedTaskId = null
                                            showTaskPickerDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.RoundedNote,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Standalone Note",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "General note not linked to any task",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = ModernIcons.Check,
                                                contentDescription = "Selected",
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Task Items
                            items(filteredTasks, key = { it.task.id }) { t ->
                                val isSelected = selectedTaskId == t.task.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                                    border = if (isSelected) null else colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedTaskId = t.task.id
                                            showTaskPickerDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.RoundedTasks,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = t.task.taskName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val subtext = if (!t.projectName.isNullOrBlank()) {
                                                "${t.projectName} • ${t.task.dueStartDate ?: "No date"}"
                                            } else {
                                                t.task.dueStartDate ?: "No due date"
                                            }
                                            Text(
                                                text = subtext,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) colors.actionPillMutedContent else colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = ModernIcons.Check,
                                                contentDescription = "Selected",
                                                tint = colors.actionPillContent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showTaskPickerDialog = false }) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                },
                containerColor = colors.cardBackground,
                shape = RoundedCornerShape(20.dp)
            )
        }

        // ── PROJECT DETAIL BOTTOM SHEET ─────────────────────────────────────────
        if (selectedProjectForDetails != null) {
            ProjectDetailSheet(
                projectWithStats = selectedProjectForDetails!!,
                allTasks = allTasks,
                allNotes = allNotes,
                onDismiss = { selectedProjectForDetails = null },
                onTaskStatusChange = { taskId, isDone ->
                    mainViewModel.updateTaskStatus(taskId, isDone)
                },
                onEditTask = { task ->
                    selectedProjectForDetails = null
                    selectedTaskForDetails = task
                },
                onAddTask = {
                    selectedProjectForDetails = null
                },
                onOpenNote = { _ ->
                    selectedProjectForDetails = null
                }
            )
        }

        // ── TASK DETAIL BOTTOM SHEET ────────────────────────────────────────────
        if (selectedTaskForDetails != null) {
            val taskSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { selectedTaskForDetails = null },
                sheetState = taskSheetState,
                modifier = Modifier.statusBarsPadding(),
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                TaskSheetContent(
                    taskToEdit = selectedTaskForDetails,
                    onDismissRequest = { selectedTaskForDetails = null },
                    onSave = { originalTask, name, description, startDate, endDate, projectId, priority, subtasksJson, reminderTimeMillis, reminderMode, startTime, endTime ->
                        if (originalTask != null) {
                            mainViewModel.updateTask(
                                originalTask,
                                name,
                                description,
                                startDate,
                                endDate,
                                projectId,
                                priority,
                                subtasksJson,
                                reminderTimeMillis,
                                reminderMode,
                                startTime,
                                endTime
                            )
                        }
                        selectedTaskForDetails = null
                    },
                    onDelete = { taskId ->
                        mainViewModel.deleteTask(taskId)
                        selectedTaskForDetails = null
                    },
                    projects = projects
                )
            }
        }

        if (showSetPinDialogInEditor) {
            SetVaultPinDialog(
                onDismiss = { showSetPinDialogInEditor = false },
                onPinSet = {
                    showSetPinDialogInEditor = false
                    isEncrypted = true
                    Toast.makeText(context, "Note will be encrypted on save", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}


@Composable
private fun QuickAddNoteInputBar(
    selectedProjectId: String?,
    focusRequester: FocusRequester,
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit,
    onAddNote: (title: String, projectId: String?) -> Unit
) {
    var quickAddNoteText by remember { mutableStateOf("") }

    val submitNote = {
        if (quickAddNoteText.isNotBlank()) {
            onAddNote(quickAddNoteText.trim(), selectedProjectId)
            quickAddNoteText = ""
        }
    }

    LaunchedEffect(quickAddNoteText) {
        onQuickAddStateChanged(quickAddNoteText.isNotBlank(), submitNote)
    }

    DisposableEffect(Unit) {
        onDispose {
            onQuickAddStateChanged(false) {}
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "noteIndicator")
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "noteArrow"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (quickAddNoteText.isNotBlank()) {
            androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = quickAddNoteText,
                    onValueChange = { quickAddNoteText = it },
                    placeholder = {
                        Text(
                            "Quick add note...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.outline)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { submitNote() }
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            AnimatedVisibility(
                visible = quickAddNoteText.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(y = arrowOffset.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Tap (+) below or press Enter to add note",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(y = arrowOffset.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SetVaultPinDialog(
    onDismiss: () -> Unit,
    onPinSet: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Set Vault PIN", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Create a 4-digit PIN to secure and encrypt your private notes with AES-256-GCM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { pin = it; errorText = null } },
                    label = { Text("Enter 4-digit PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { confirmPin = it; errorText = null } },
                    label = { Text("Confirm PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length < 4) {
                        errorText = "PIN must be at least 4 digits"
                    } else if (pin != confirmPin) {
                        errorText = "PINs do not match"
                    } else {
                        VaultCryptoManager.setVaultPin(context, pin)
                        Toast.makeText(context, "Vault PIN created successfully!", Toast.LENGTH_SHORT).show()
                        onPinSet()
                    }
                }
            ) {
                Text("Set PIN & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UnlockVaultPinDialog(
    noteTitle: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Unlock Encrypted Note", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This note \"${if (noteTitle.isBlank()) "Untitled Note" else noteTitle}\" is protected with AES-256-GCM encryption. Enter your Vault PIN to unlock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            pin = it
                            errorText = null
                        }
                    },
                    label = { Text("Vault PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (VaultCryptoManager.verifyVaultPin(context, pin)) {
                        onUnlocked()
                    } else {
                        errorText = "Incorrect Vault PIN. Please try again."
                    }
                }
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
