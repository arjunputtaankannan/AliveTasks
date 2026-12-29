package com.example.alivetasks.ui.home.popups
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.compose.ui.graphics.Color
import com.example.alivetasks.ui.theme.ActionNavy
import com.example.alivetasks.ui.theme.LocalAppAppearance
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons

internal val HomePlusSize = 54.dp
internal val HomePlusCornerRadius = 17.dp
private val QuickSearchCornerRadius = 12.dp

internal fun isFloatingNavRoute(route: String) = when (route) {
    "Day thread", "All tasks", "Projects", "Notes", "Habits" -> true
    else -> false
}

internal data class FloatingQuickAddAction(val id: String, val label: String, val icon: ImageVector)

private data class QuickAddMenuItem(val label: String, val icon: ImageVector, val select: () -> Unit)

internal fun Modifier.quickAddInsets(): Modifier = safeDrawingPadding().imePadding().padding(18.dp)

@Composable
internal fun FloatingQuickAdd(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onQuickAdd: (Capture) -> Unit,
    showHabits: Boolean,
    searchMatches: @Composable (String) -> List<ThreadSearchMatch>,
    query: String?,
    onQueryChange: (String?) -> Unit,
    resultsScroll: LazyListState,
    notesLoaded: Boolean,
    onSearchResult: (String) -> Unit,
    modifier: Modifier = Modifier,
    quickActions: List<FloatingQuickAddAction>? = null,
    onQuickAction: (String) -> Unit = {},
    captureOnly: Capture? = null,
    privateSearch: Boolean = false,
    onCopySearchResult: ((String) -> Unit)? = null,
    extraActions: List<FloatingQuickAddAction> = emptyList(),
    reverseActions: Boolean = false
) {
    val searching = query != null
    val term = query.orEmpty()
    var focusSearchOnOpen by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val close = {
        if (searching) keyboard?.hide()
        focusSearchOnOpen = false
        onQueryChange(null)
        onExpandedChange(false)
    }
    BackHandler(expanded, onBack = close)

    val progress by animateFloatAsState(
        if (expanded) 1f else 0f, tween(if (expanded) 280 else 220), label = "Quick add menu"
    )
    val actions = remember(showHabits, quickActions, captureOnly) {
        when {
            quickActions != null -> emptyList()
            captureOnly != null -> listOf(captureOnly)
            else -> Capture.entries.filter { showHabits || it != Capture.HABIT }
        }
    }
    val menuItems = buildList {
        actions.forEach { action ->
            val icon = when (action) {
                Capture.TASK -> ModernIcons.RoundedTasks
                Capture.NOTE -> ModernIcons.RoundedNote
                Capture.PROJECT -> ModernIcons.Project
                Capture.HABIT -> ModernIcons.Ritual
            }
            add(QuickAddMenuItem("Add ${action.type.lowercase()}", icon) { onQuickAdd(action) })
        }
        (quickActions.orEmpty() + extraActions).forEach { action ->
            add(QuickAddMenuItem(action.label, action.icon) { onQuickAction(action.id) })
        }
    }
    val orderedItems = if (reverseActions) menuItems.asReversed() else menuItems
    val matches = if (expanded && searching) searchMatches(term) else emptyList()
    Box(modifier) {
        if (expanded) {
            Box(Modifier.matchParentSize().clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = "Close quick add menu",
                onClick = close
            ))
        }
        BoxWithConstraints(Modifier.fillMaxSize().quickAddInsets()) {
            val panelWidth = maxWidth.coerceAtMost(480.dp)
            val panelLimit = (maxHeight * 0.78f).coerceAtLeast(HomePlusSize)
            val rowSpace = when {
                !searching -> orderedItems.size * 48
                term.isBlank() -> 0
                else -> matches.size.coerceIn(1, 5) * 56
            }
            val panelPadding = 8.dp
            val desiredHeight = HomePlusSize + panelPadding * 2 +
                if (rowSpace == 0) 0.dp else rowSpace.dp + panelPadding
            val panelHeight by animateDpAsState(desiredHeight, tween(180), label = "Quick add content height")
            if (progress > 0f || expanded) {
                val width = lerp(HomePlusSize, panelWidth, progress)
                val height = lerp(HomePlusSize, panelHeight.coerceAtMost(panelLimit), progress)
                val radius = lerp(HomePlusCornerRadius, HomeControlRadius, progress)
                val shape = RoundedCornerShape(radius)
                val glass = LocalHomeGlass.current
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).size(width, height)
                        .threadGlassOverlay(radius, Paper, shape),
                    shape = shape,
                    color = if (glass) Color.Transparent else Paper,
                    shadowElevation = if (glass) 0.dp else 12.dp
                ) {
                    if (expanded && progress > 0.55f) {
                        Column(Modifier.fillMaxSize().padding(panelPadding)) {
                            Box(
                                Modifier.weight(1f).fillMaxWidth()
                                    .padding(bottom = if (rowSpace > 0) panelPadding else 0.dp)
                                    .clipToBounds()
                            ) {
                                if (searching) {
                                    QuickSearchResults(term, matches, notesLoaded, resultsScroll, onCopySearchResult,
                                        clearSearch = { onQueryChange("") }) { destination ->
                                        keyboard?.hide()
                                        onSearchResult(destination)
                                    }
                                } else {
                                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                        orderedItems.forEach { action ->
                                            QuickAddRow(action.label, action.icon) {
                                                close()
                                                action.select()
                                            }
                                        }
                                    }
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(HomePlusSize)
                                .padding(end = HomePlusSize + panelPadding),
                                contentAlignment = Alignment.CenterStart) {
                                QuickSearchField(searching, term, focusSearchOnOpen, privateSearch, onQueryChange = {
                                    resultsScroll.requestScrollToItem(0)
                                    onQueryChange(it)
                                }, activate = {
                                    focusSearchOnOpen = true
                                    resultsScroll.requestScrollToItem(0)
                                    onQueryChange("")
                                })
                            }
                        }
                    }
                }
            }
            val anchor = Modifier.align(Alignment.BottomEnd)
            when {
                expanded -> SolidPlusButton(
                    "Close quick add menu",
                    anchor.padding(end = panelPadding * progress, bottom = panelPadding * progress)
                        .tutorialAnchor(TutorialControl.QuickAdd),
                    icon = ModernIcons.Close,
                    onClick = close
                )
                else -> SolidPlusButton("Open quick add menu", anchor.tutorialAnchor(TutorialControl.QuickAdd) {
                    onExpandedChange(true)
                }) { onExpandedChange(true) }
            }
        }
    }
}

@Composable
internal fun QuickSearchField(
    active: Boolean,
    query: String,
    focusOnStart: Boolean,
    privateSearch: Boolean,
    onQueryChange: (String) -> Unit,
    activate: () -> Unit
) {
    val shape = RoundedCornerShape(QuickSearchCornerRadius)
    val field = Modifier.fillMaxWidth().height(HomePlusSize).clip(shape).background(Tile)
    if (active) {
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = field.focusRequester(focusRequester).semantics { contentDescription = "Search" },
            singleLine = true,
            textStyle = TextStyle(color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = if (privateSearch) {
                KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Search)
            } else KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            decorationBox = { fieldContent ->
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(ModernIcons.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Search", color = Muted, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
                        fieldContent()
                    }
                }
            }
        )
        LaunchedEffect(focusRequester) {
            if (focusOnStart) {
                focusRequester.requestFocus()
                withFrameNanos { }
                keyboard?.show()
            }
        }
    } else {
        Row(
            field.appHapticClickable(role = Role.Button, onClick = activate).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(ModernIcons.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Text("Search", color = Muted, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        }
    }
}

@Composable
private fun BoxScope.QuickSearchResults(
    query: String,
    matches: List<ThreadSearchMatch>,
    notesLoaded: Boolean,
    state: LazyListState,
    onCopy: ((String) -> Unit)?,
    clearSearch: () -> Unit,
    onResult: (String) -> Unit
) {
    if (query.isBlank()) return
    if (matches.isEmpty()) {
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(if (notesLoaded) "No matches" else "Loading notes…", color = Ink,
                    fontFamily = PrimaryFontFamily, fontSize = 14.sp)
                if (notesLoaded) BodyCaption("Try a different search term.")
            }
            if (notesLoaded) HapticIconButton(onClick = clearSearch) {
                Icon(ModernIcons.CircledClose, "Clear search", tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize().clipToBounds(),
        state = state,
        reverseLayout = true,
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom)
    ) {
        items(matches) { match ->
            val icon = when (match.kind) {
                "Task" -> ModernIcons.RoundedTasks
                "Project" -> ModernIcons.Project
                "Project template" -> ModernIcons.ProjectTemplate
                "Note" -> ModernIcons.RoundedNote
                "Note template" -> ModernIcons.NoteTemplate
                "Quote" -> ModernIcons.RoundedQuote
                "Book" -> ModernIcons.RoundedBook
                "Ritual" -> ModernIcons.Ritual
                "Pair", "Vault" -> ModernIcons.RoundedPair
                else -> ModernIcons.RoundedRepeat
            }
            QuickAddRow(
                match.title, icon, detail = match.kind,
                reminderMode = match.reminderMode,
                colorHex = match.colorHex, emoji = match.emoji,
                copy = if (match.copyable && onCopy != null) ({ onCopy(match.destination) }) else null,
                onClick = if (match.kind == "Vault" && onCopy != null) null else ({ onResult(match.destination) })
            )
        }
    }
}

@Composable
internal fun QuickAddRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    detail: String? = null,
    copy: (() -> Unit)? = null,
    reminderMode: String? = null,
    colorHex: String? = null,
    emoji: String? = null,
    onClick: (() -> Unit)?
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(QuickSearchCornerRadius))
            .then(if (detail != null) Modifier.background(Tile) else Modifier)
            .then(if (onClick != null) Modifier.appHapticClickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (detail == "Project" || detail == "Note" || colorHex != null || !emoji.isNullOrBlank()) RecordIcon(emoji, icon, colorHex)
        else Icon(icon, null, tint = Accent, modifier = Modifier.size(21.dp))
        Column(Modifier.weight(1f)) {
            ReminderTitle(label, reminderMode, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, color = Muted, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
        }
        if (copy != null) IconButton(onClick = copy) {
            Icon(ModernIcons.Copy, "Copy secret", tint = Ink, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun SolidPlusButton(
    label: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = HomePlusSize,
    icon: androidx.compose.ui.graphics.vector.ImageVector = ModernIcons.RoundedPlus,
    onClick: () -> Unit
) {
    val glass = LocalHomeGlass.current
    val customPrimary = LocalAppAppearance.current.primaryColor
    val iconTint = if (glass) PrimaryControlTint else if (customPrimary != null) ActionLabel else Color.White
    Surface(
        modifier = modifier.threadGlassOverlay(HomePlusCornerRadius, Paper),
        color = if (glass) Color.Transparent else if (customPrimary != null) ActionFill else ActionNavy,
        shape = RoundedCornerShape(HomePlusCornerRadius)
    ) {
        Box(Modifier.size(size).appHapticClickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = iconTint, modifier = Modifier.size(26.dp))
        }
    }
}
