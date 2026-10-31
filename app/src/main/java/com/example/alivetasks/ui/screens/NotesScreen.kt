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
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.theme.blendColors

val NOTE_COLORS = listOf(
    Pair("Default", null),
    Pair("Yellow", "#FEF08A"),
    Pair("Mint", "#BBF7D0"),
    Pair("Sky", "#BAE6FD"),
    Pair("Lavender", "#E9D5FF"),
    Pair("Peach", "#FED7AA"),
    Pair("Coral", "#FECDD3")
)

data class DayPillItem(
    val id: String,
    val dayName: String,
    val dayNumber: String,
    val subLabel: String,
    val startMillis: Long?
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

    var selectedDayStartMillis by remember { mutableStateOf<Long?>(null) }
    val currentMonthYear = remember {
        SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date())
    }

    val weekDays = remember(notes) {
        val list = mutableListOf<DayPillItem>()
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        // All pill
        list.add(
            DayPillItem(
                id = "all",
                dayName = "All",
                dayNumber = "${notes.size}",
                subLabel = if (notes.size == 1) "1 note" else "${notes.size} notes",
                startMillis = null
            )
        )

        for (i in 0 until 7) {
            val startMillis = cal.timeInMillis
            val endMillis = startMillis + 86_400_000L - 1L
            val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
            val dayNumber = SimpleDateFormat("d", Locale.getDefault()).format(cal.time)
            val count = notes.count { it.note.lastEditedTime in startMillis..endMillis }
            val countLabel = if (count == 1) "1 note" else "$count notes"

            list.add(
                DayPillItem(
                    id = "day_$i",
                    dayName = dayName,
                    dayNumber = dayNumber,
                    subLabel = countLabel,
                    startMillis = startMillis
                )
            )
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    val filteredNotes = remember(notes, selectedProjectIdFilter, selectedDayStartMillis, searchQuery) {
        var result = notes
        if (selectedProjectIdFilter != null) {
            result = result.filter { it.note.projectId == selectedProjectIdFilter }
        }
        if (selectedDayStartMillis != null) {
            val endOfDay = selectedDayStartMillis!! + 86_400_000L - 1L
            result = result.filter { it.note.lastEditedTime in selectedDayStartMillis!!..endOfDay }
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
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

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
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Month / Date Capsule Chip (like "Sep 2026" in reference)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isDark) Color(0xFF26252C) else Color.White,
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .height(38.dp)
                            .clickable {
                                selectedDayStartMillis = null // Reset day filter to All
                                selectedProjectIdFilter = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedCalendar,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = currentMonthYear,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Grid vs Timeline Toggle Button (Solid rounded button like reference!)
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = if (isDark) Color(0xFF383742) else Color(0xFF1B1A1F),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { isGridView = !isGridView }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGridView) Icons.Filled.ViewList else Icons.Filled.GridView,
                                contentDescription = "Toggle Grid or Timeline View",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Horizontal Week Strip (Signature Vertical Capsules from reference)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(weekDays, key = { it.id }) { item ->
                    val isSelected = (item.startMillis == null && selectedDayStartMillis == null) ||
                            (item.startMillis != null && item.startMillis == selectedDayStartMillis)

                    val pillBg = if (isSelected) {
                        if (isDark) Color(0xFFF3F3F5) else Color(0xFF1B1A1F)
                    } else {
                        if (isDark) Color(0xFF26252C) else Color.White
                    }

                    val pillBorder = if (isSelected) null else {
                        BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                    }

                    val topTextColor = if (isSelected) {
                        if (isDark) Color(0xFF5A5862) else Color.White.copy(alpha = 0.70f)
                    } else {
                        MaterialTheme.colorScheme.outline
                    }

                    val centerNumberColor = if (isSelected) {
                        if (isDark) Color(0xFF151418) else Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    val bottomBadgeBg = if (isSelected) {
                        if (isDark) Color(0xFF151418).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.18f)
                    } else {
                        Color.Transparent
                    }

                    val bottomBadgeTextColor = if (isSelected) {
                        if (isDark) Color(0xFF151418) else Color.White
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                    }

                    val pillScale by animateFloatAsState(
                        targetValue = if (isSelected && uiAnimationsEnabled) 1.05f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 320f),
                        label = "weekPillScale"
                    )

                    Surface(
                        modifier = Modifier
                            .width(58.dp)
                            .height(84.dp)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                selectedDayStartMillis = if (item.startMillis == null || selectedDayStartMillis == item.startMillis) {
                                    null
                                } else {
                                    item.startMillis
                                }
                            },
                        shape = RoundedCornerShape(22.dp),
                        color = pillBg,
                        border = pillBorder,
                        shadowElevation = if (isDark || isSelected) 0.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.dayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = topTextColor
                            )

                            Text(
                                text = item.dayNumber,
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
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 9.sp
                                    ),
                                    color = bottomBadgeTextColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                color = if (isDark) Color(0xFF26252C) else Color.White,
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)),
                shadowElevation = if (isDark) 0.dp else 1.dp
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
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search thoughts, ideas, links...",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { mainViewModel.setSearchQuery(it) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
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
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Project Filter Chips Row (if projects exist)
            if (projects.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val isSelected = selectedProjectIdFilter == null
                        val chipBg = if (isSelected) {
                            if (isDark) Color.White else Color(0xFF1B1A1F)
                        } else {
                            if (isDark) Color(0xFF26252C) else Color.White
                        }
                        val chipTextColor = if (isSelected) {
                            if (isDark) Color(0xFF151418) else Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = chipBg,
                            border = if (isSelected) null else BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                            modifier = Modifier
                                .height(32.dp)
                                .clickable { selectedProjectIdFilter = null }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "All Projects",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = chipTextColor
                                )
                            }
                        }
                    }
                    items(projects, key = { it.id }) { proj ->
                        val isSelected = selectedProjectIdFilter == proj.id
                        val chipBg = if (isSelected) {
                            if (isDark) Color.White else Color(0xFF1B1A1F)
                        } else {
                            if (isDark) Color(0xFF26252C) else Color.White
                        }
                        val chipTextColor = if (isSelected) {
                            if (isDark) Color(0xFF151418) else Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val count = notes.count { it.note.projectId == proj.id }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = chipBg,
                            border = if (isSelected) null else BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                            modifier = Modifier
                                .height(32.dp)
                                .clickable {
                                    selectedProjectIdFilter = if (selectedProjectIdFilter == proj.id) null else proj.id
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "📁 ${proj.name} ($count)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = chipTextColor
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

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
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            DashedOpenSlotCard(
                                onClick = {
                                    noteToEdit = null
                                    showNoteEditor = true
                                }
                            )
                        }
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) "No notes match '$searchQuery'" else "No notes for this date",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap the open slot or ✨ button to capture a thought",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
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
                        item(span = StaggeredGridItemSpan.FullLine) {
                            DashedOpenSlotCard(
                                showGutter = false,
                                onClick = {
                                    noteToEdit = null
                                    showNoteEditor = true
                                }
                            )
                        }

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
                    // Primary Timeline View (Matching user's reference mockup!)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            DashedOpenSlotCard(
                                onClick = {
                                    noteToEdit = null
                                    showNoteEditor = true
                                }
                            )
                        }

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
fun DashedOpenSlotCard(
    modifier: Modifier = Modifier,
    showGutter: Boolean = true,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showGutter) {
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .padding(end = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.40f)
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .dashedBorder(
                    width = 1.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.18f),
                    cornerRadius = 20.dp,
                    dashLength = 7.dp,
                    gapLength = 5.dp
                )
                .clip(RoundedCornerShape(20.dp))
                .clickable { onClick() },
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Open slot, tap to write a note",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp
                    ),
                    color = MaterialTheme.colorScheme.outline
                )
            }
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
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val timeLabel = remember(note.lastEditedTime) {
        val now = System.currentTimeMillis()
        val diff = now - note.lastEditedTime
        when {
            diff < 60_000L -> "NOW"
            diff < 86_400_000L && android.text.format.DateUtils.isToday(note.lastEditedTime) -> {
                val sdf = SimpleDateFormat("h:mm\na", Locale.getDefault())
                sdf.format(Date(note.lastEditedTime))
            }
            else -> {
                val sdf = SimpleDateFormat("MMM d\nh:mm a", Locale.getDefault())
                sdf.format(Date(note.lastEditedTime))
            }
        }
    }

    val noteColorParsed = remember(note.colorHex) {
        if (note.colorHex != null) {
            try { Color(android.graphics.Color.parseColor(note.colorHex)) } catch (e: Exception) { null }
        } else null
    }

    val cardBg = remember(noteColorParsed, isDark) {
        if (noteColorParsed != null) {
            if (isDark) {
                blendColors(Color(0xFF26252C), noteColorParsed, 0.16f)
            } else {
                blendColors(Color.White, noteColorParsed, 0.38f)
            }
        } else {
            if (isDark) Color(0xFF26252C) else Color(0xFFFFFFFF)
        }
    }

    val cardBorder = remember(noteColorParsed, isDark) {
        if (noteColorParsed != null) {
            noteColorParsed.copy(alpha = if (isDark) 0.38f else 0.50f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .padding(top = 13.dp, end = 6.dp)
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    lineHeight = 13.sp
                ),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
            )
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .clickable { onClick() },
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            shadowElevation = if (isDark) 0.dp else 1.5.dp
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
                            else -> if (isDark) Color(0xFF35343D) else Color(0xFFF1EDE8)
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
                            color = MaterialTheme.colorScheme.onSurface,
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
                            color = MaterialTheme.colorScheme.outline,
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
                            tint = if (note.isPinned) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0xFF452E1B) else Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = "📌 Pinned",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (note.isEncrypted) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFF1E293B)
                            ) {
                                Text(
                                    text = "🔒 Vault",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (note.reminderTimeMillis != null) {
                            val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(note.reminderTimeMillis!!))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0xFF1E3A5F) else Color(0xFFE0F2FE)
                            ) {
                                Text(
                                    text = "⏰ $timeStr",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (isDark) Color(0xFF93C5FD) else Color(0xFF0369A1),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (noteWithRelated.projectName != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            ) {
                                Text(
                                    text = "📁 ${noteWithRelated.projectName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    noteWithRelated.projectName?.let { projName ->
                        val initials = projName.take(2).uppercase()
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF383742) else Color(0xFFE8E4DF),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    onBack: () -> Unit,
    onSave: (title: String, content: String, projectId: String?, taskId: String?, colorHex: String?, isPinned: Boolean, reminderTimeMillis: Long?, reminderMode: String, isEncrypted: Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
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

    var isProjectDropdownExpanded by remember { mutableStateOf(false) }
    var isTaskDropdownExpanded by remember { mutableStateOf(false) }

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
                        ReminderManager.MODE_ALARM -> "⏰"
                        ReminderManager.MODE_CALL -> "📞"
                        else -> "🔔"
                    }
                    Text(dialogIcon, fontSize = 20.sp)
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
                                Triple(ReminderManager.MODE_NOTIFICATION, "Notification", "🔔"),
                                Triple(ReminderManager.MODE_ALARM, "Alarm", "⏰"),
                                Triple(ReminderManager.MODE_CALL, "Mock Call", "📞")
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
                                        Text(icon, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.width(3.dp))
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
                        text = when (reminderMode) {
                            ReminderManager.MODE_ALARM -> "⏰ Rings continuous loud alarm clock with full-screen dismiss controls"
                            ReminderManager.MODE_CALL -> "📞 Simulates incoming call and reads note aloud with voice TTS"
                            else -> "🔔 High-priority push notification in notification shade with quick actions"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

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
                            label = { Text("⚡ In 5s", fontSize = 11.sp) }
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
                            Text("⏰", fontSize = 16.sp)
                        }
                    }

                    // Instant Test Button matching selected mode
                    val noteTitle = if (title.isNotBlank()) title.trim() else "Quick Note Preview"
                    val noteDesc = content.ifBlank { "This note has no text content." }
                    val noteProj = projects.find { it.id == selectedProjectId }?.name

                    OutlinedButton(
                        onClick = {
                            when (reminderMode) {
                                ReminderManager.MODE_ALARM -> {
                                    ReminderManager.launchAlarmImmediately(
                                        context = context,
                                        id = noteToEdit?.note?.id ?: "note_test_${System.currentTimeMillis()}",
                                        title = noteTitle,
                                        description = noteDesc,
                                        type = "NOTE",
                                        projectName = noteProj
                                    )
                                }
                                ReminderManager.MODE_CALL -> {
                                    ReminderManager.launchMockCallImmediately(
                                        context = context,
                                        id = noteToEdit?.note?.id ?: "note_test_${System.currentTimeMillis()}",
                                        title = noteTitle,
                                        description = noteDesc,
                                        type = "NOTE",
                                        projectName = noteProj
                                    )
                                }
                                else -> {
                                    ReminderManager.showNotificationImmediately(
                                        context = context,
                                        id = noteToEdit?.note?.id ?: "note_test_${System.currentTimeMillis()}",
                                        title = noteTitle,
                                        description = noteDesc,
                                        type = "NOTE",
                                        projectName = noteProj
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        val (btnIcon, btnText) = when (reminderMode) {
                            ReminderManager.MODE_ALARM -> "⏰" to "Test Alarm Clock Now"
                            ReminderManager.MODE_CALL -> "📞" to "Test Mock Call Now (Voice Reads Note)"
                            else -> "🔔" to "Test Push Notification Now"
                        }
                        Text(btnIcon, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(btnText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // Scaffold and TopAppBar canvas ALWAYS match the system app canvas (warm oatmeal in light, deep slate in dark)
    val canvasBgColor = if (isDark) Color(0xFF1F1E23) else Color(0xFFEDE8E2)

    // Note card surface: soft elegant pastel wash in Light mode, deep atmospheric tint in Dark mode
    val cardBgColor = remember(selectedColorParsed, isDark) {
        if (selectedColorParsed != null) {
            if (isDark) {
                blendColors(Color(0xFF28272D), selectedColorParsed, 0.16f)
            } else {
                blendColors(Color.White, selectedColorParsed, 0.38f)
            }
        } else {
            if (isDark) Color(0xFF28272D) else Color.White
        }
    }

    // Card border: subtly tinted with selected color or crisp neutral outline
    val cardBorder = remember(selectedColorParsed, isDark) {
        if (selectedColorParsed != null) {
            BorderStroke(1.2.dp, selectedColorParsed.copy(alpha = if (isDark) 0.38f else 0.50f))
        } else {
            BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f))
        }
    }

    // Unified Top Bar Secondary Buttons (Back, Audio, Pin, More)
    val circleBtnBg = if (isDark) Color(0xFF28272D) else Color.White
    val circleBtnBorder = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f))
    val circleBtnTint = if (isDark) Color.White else Color(0xFF19191C)

    // Primary Action Capsule Buttons (Edit in Read Mode, Save in Edit Mode)
    // Dark Charcoal capsule in Light Mode (matching reference design), elevated slate in Dark Mode
    val actionCapsuleBg = if (isDark) Color(0xFF383742) else Color(0xFF19191C)
    val actionCapsuleBorder = if (isDark) BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)) else null
    val actionCapsuleContentColor = Color.White

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    if (isReadOnly) {
                        val selectedProj = projects.find { it.id == selectedProjectId }
                        Column {
                            Text(
                                text = selectedProj?.name ?: "Personal Note",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val dateDisplay = remember(noteToEdit) {
                                val ts = noteToEdit?.note?.createdTime ?: System.currentTimeMillis()
                                SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ts))
                            }
                            Text(
                                text = dateDisplay,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = if (noteToEdit == null) "New Note" else "Edit Note",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    Surface(
                        shape = CircleShape,
                        color = circleBtnBg,
                        border = circleBtnBorder,
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(38.dp)
                            .clickable { onBack() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.ArrowLeft,
                                contentDescription = "Back to Notes",
                                tint = circleBtnTint,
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
                            color = if (isSpeaking) MaterialTheme.colorScheme.primary else circleBtnBg,
                            border = if (isSpeaking) null else circleBtnBorder,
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
                                    tint = if (isSpeaking) Color.White else circleBtnTint,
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
                                color = circleBtnBg,
                                border = circleBtnBorder,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { showMoreMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Note Options",
                                        tint = circleBtnTint,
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

                        // 3. Edit Capsule Button (Rightmost anchor, matching Save Capsule in Edit Mode)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = actionCapsuleBg,
                            border = actionCapsuleBorder,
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
                                    tint = actionCapsuleContentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = actionCapsuleContentColor
                                )
                            }
                        }
                    } else {
                        // Edit Mode Actions: Pin, Overflow More menu, Save
                        Surface(
                            shape = CircleShape,
                            color = if (isPinned) MaterialTheme.colorScheme.primary else circleBtnBg,
                            border = if (isPinned) null else circleBtnBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { isPinned = !isPinned }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = "Pin Note",
                                    tint = if (isPinned) Color.White else circleBtnTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        var showEditMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = circleBtnBg,
                                border = circleBtnBorder,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { showEditMoreMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Note Options",
                                        tint = circleBtnTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showEditMoreMenu,
                                onDismissRequest = { showEditMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isEncrypted) "Remove Lock" else "Encrypt & Lock") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isEncrypted) ModernIcons.LockOpen else ModernIcons.Lock,
                                            contentDescription = null,
                                            tint = if (isEncrypted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        if (!isEncrypted) {
                                            if (!VaultCryptoManager.isVaultPinSet(context)) {
                                                showSetPinDialogInEditor = true
                                            } else {
                                                isEncrypted = true
                                                Toast.makeText(context, "Note will be encrypted with AES-256 on save", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            isEncrypted = false
                                            Toast.makeText(context, "Encryption turned off", Toast.LENGTH_SHORT).show()
                                        }
                                        showEditMoreMenu = false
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

                        // Save Capsule Button (Rightmost anchor, matching Edit Capsule)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = actionCapsuleBg,
                            border = actionCapsuleBorder,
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
                                    tint = actionCapsuleContentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = actionCapsuleContentColor
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = canvasBgColor
                )
            )
        },
        containerColor = canvasBgColor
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

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.Sparkle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "$wordCount words • ${readTimeMin}m read",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }

                                if (selectedProj != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.RoundedFolder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = selectedProj.name,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                if (selectedTask != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.RoundedTasks,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = selectedTask.task.taskName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (isEncrypted) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Encrypted",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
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

                        // Title Field
                        TextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = {
                                Text(
                                    "Title",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    )
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Content Body Field
                        TextField(
                            value = content,
                            onValueChange = { content = it },
                            placeholder = {
                                Text(
                                    "Start typing your note, ideas, meeting summary, or checklist...",
                                    style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 24.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                        // Bottom Properties Dock
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Color Droplet Palette
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Color",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.width(4.dp))

                                NOTE_COLORS.forEach { (name, hex) ->
                                    val isSelected = selectedColorHex == hex
                                    val dropletColor = remember(hex, isDark) {
                                        if (hex != null) {
                                            try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.LightGray }
                                        } else {
                                            if (isDark) Color(0xFF383742) else Color(0xFFEFECE6)
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(dropletColor)
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) {
                                                    if (isDark) Color.White else Color(0xFF19191C)
                                                } else {
                                                    if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.12f)
                                                },
                                                shape = CircleShape
                                            )
                                            .clickable { selectedColorHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = ModernIcons.Check,
                                                contentDescription = "$name selected",
                                                tint = if (hex == null && isDark) Color.White else Color(0xFF19191C),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Links to Project and Task Chips Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Link Project
                                val selectedProj = projects.find { it.id == selectedProjectId }
                                ExposedDropdownMenuBox(
                                    expanded = isProjectDropdownExpanded,
                                    onExpandedChange = { isProjectDropdownExpanded = !isProjectDropdownExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA),
                                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .clickable { isProjectDropdownExpanded = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = ModernIcons.RoundedFolder,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = selectedProj?.name ?: "Link Project",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isProjectDropdownExpanded)
                                        }
                                    }

                                    ExposedDropdownMenu(
                                        expanded = isProjectDropdownExpanded,
                                        onDismissRequest = { isProjectDropdownExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("No Project (Standalone)") },
                                            onClick = {
                                                selectedProjectId = null
                                                isProjectDropdownExpanded = false
                                            }
                                        )
                                        projects.forEach { proj ->
                                            DropdownMenuItem(
                                                text = { Text(proj.name) },
                                                onClick = {
                                                    selectedProjectId = proj.id
                                                    isProjectDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Link Task
                                val selectedTask = allTasks.find { it.task.id == selectedTaskId }
                                ExposedDropdownMenuBox(
                                    expanded = isTaskDropdownExpanded,
                                    onExpandedChange = { isTaskDropdownExpanded = !isTaskDropdownExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA),
                                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .clickable { isTaskDropdownExpanded = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = ModernIcons.RoundedTasks,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                                Text(
                                                    text = selectedTask?.task?.taskName ?: "Link Task",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isTaskDropdownExpanded)
                                        }
                                    }

                                    ExposedDropdownMenu(
                                        expanded = isTaskDropdownExpanded,
                                        onDismissRequest = { isTaskDropdownExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("No Task (Standalone)") },
                                            onClick = {
                                                selectedTaskId = null
                                                isTaskDropdownExpanded = false
                                            }
                                        )
                                        allTasks.forEach { t ->
                                            DropdownMenuItem(
                                                text = { Text(t.task.taskName) },
                                                onClick = {
                                                    selectedTaskId = t.task.id
                                                    isTaskDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Lock & Encrypt Toggle Card (Modern Discovery)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isEncrypted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else if (isDark) Color(0xFF383742) else Color(0xFFF3EFEA),
                                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isEncrypted) ModernIcons.Lock else ModernIcons.LockOpen,
                                            contentDescription = null,
                                            tint = if (isEncrypted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = if (isEncrypted) "Lock Enabled (AES-256-GCM)" else "Encrypt & Lock Note",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isEncrypted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (isEncrypted) "Protected with hardware-backed key & vault PIN" else "Protect passwords or confidential details",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = isEncrypted,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                if (!VaultCryptoManager.isVaultPinSet(context)) {
                                                    showSetPinDialogInEditor = true
                                                } else {
                                                    isEncrypted = true
                                                }
                                            } else {
                                                isEncrypted = false
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                                            uncheckedThumbColor = if (isDark) Color(0xFFA1A0A9) else Color(0xFF6B6870),
                                            uncheckedTrackColor = if (isDark) Color(0xFF26252C) else Color(0xFFE4DFD7)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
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
