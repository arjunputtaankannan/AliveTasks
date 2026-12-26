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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.IconButton
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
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

internal fun Modifier.quickAddInsets(): Modifier = safeDrawingPadding().imePadding().padding(18.dp)

@Composable
internal fun FloatingQuickAdd(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onQuickAdd: (Capture) -> Unit,
    onHomeChoice: ((HomeAddChoice) -> Unit)?,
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
    extraActions: List<FloatingQuickAddAction> = emptyList()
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
    val customActions = quickActions.orEmpty() + extraActions
    val actionCount = actions.size + customActions.size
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
                !searching -> actionCount * 48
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
                val glass = LocalHomeGlass.current
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).size(width, height)
                        .then(if (glass) Modifier.dayHomeGlass(radius, Paper, overlay = true) else Modifier),
                    shape = RoundedCornerShape(radius),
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
                                    QuickSearchResults(term, matches, notesLoaded, resultsScroll, onCopySearchResult) { destination ->
                                        keyboard?.hide()
                                        onSearchResult(destination)
                                    }
                                } else {
                                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                        actions.forEach { action ->
                                            val icon = when (action) {
                                                Capture.TASK -> ModernIcons.RoundedTasks
                                                Capture.NOTE -> ModernIcons.RoundedChat
                                                Capture.PROJECT -> ModernIcons.RoundedFolder
                                                Capture.HABIT -> ModernIcons.RoundedRepeat
                                            }
                                            QuickAddRow("Add ${action.type.lowercase()}", icon) {
                                                close()
                                                onQuickAdd(action)
                                            }
                                        }
                                        customActions.forEach { action ->
                                            QuickAddRow(action.label, action.icon) {
                                                close()
                                                onQuickAction(action.id)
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
                    anchor.padding(end = panelPadding * progress, bottom = panelPadding * progress),
                    icon = Icons.Outlined.Close,
                    onClick = close
                )
                onHomeChoice != null -> HomeRadialAdd(
                    "Open quick add menu", onHomeChoice, anchor, showHabits = showHabits
                ) { onExpandedChange(true) }
                else -> SolidPlusButton("Open quick add menu", anchor) { onExpandedChange(true) }
            }
        }
    }
}

@Composable
private fun QuickSearchField(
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
            textStyle = TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = if (privateSearch) {
                KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Search)
            } else KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            decorationBox = { fieldContent ->
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Search", color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp)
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
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Text("Search", color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp)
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
    onResult: (String) -> Unit
) {
    if (query.isBlank()) return
    if (matches.isEmpty()) {
        Text(
            if (notesLoaded) "No matches" else "Loading notes…",
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
            color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp
        )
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
                "Project" -> ModernIcons.RoundedFolder
                "Note" -> ModernIcons.RoundedChat
                "Quote" -> ModernIcons.RoundedQuote
                "Book" -> ModernIcons.RoundedBook
                "Pair", "Vault" -> ModernIcons.RoundedPair
                else -> ModernIcons.RoundedRepeat
            }
            QuickAddRow(
                match.title, icon, detail = match.kind,
                copy = if (match.copyable && onCopy != null) ({ onCopy(match.destination) }) else null,
                onClick = if (match.kind == "Vault" && onCopy != null) null else ({ onResult(match.destination) })
            )
        }
    }
}

@Composable
private fun QuickAddRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    detail: String? = null,
    copy: (() -> Unit)? = null,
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
        Icon(icon, null, tint = Accent, modifier = Modifier.size(21.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
        }
        if (copy != null) IconButton(onClick = copy) {
            Icon(Icons.Outlined.ContentCopy, "Copy secret", tint = Ink, modifier = Modifier.size(20.dp))
        }
    }
}

internal enum class HomeAddChoice(val label: String, val x: Float, val y: Float) {
    HABIT("Habit", -1f, 0f),
    PROJECT("Project", -0.7071f, -0.7071f),
    NOTE("Note", 0f, -1f);

    val icon: androidx.compose.ui.graphics.vector.ImageVector
        get() = when (this) {
            HABIT -> ModernIcons.RoundedRepeat
            PROJECT -> ModernIcons.RoundedFolder
            NOTE -> ModernIcons.RoundedChat
        }
}

private val HomeAddRadius = 64.dp
private val HomeAddTarget = 42.dp

@Composable
internal fun HomeRadialAdd(
    label: String, onChoose: (HomeAddChoice) -> Unit,
    modifier: Modifier = Modifier, showHabits: Boolean = true, onClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val choices = remember(showHabits) { HomeAddChoice.entries.filter { showHabits || it != HomeAddChoice.HABIT } }
    var highlighted by remember { mutableStateOf<HomeAddChoice?>(null) }
    val choose by rememberUpdatedState(onChoose)
    val tap by rememberUpdatedState(onClick)
    val haptic = rememberAppHapticFeedback()
    val glass = LocalHomeGlass.current
    Box(modifier.size(HomePlusSize)) {
        Surface(
            modifier = Modifier.fillMaxSize()
                .then(if (glass) Modifier.dayHomeGlass(HomePlusCornerRadius, Paper) else Modifier)
                .semantics {
                    role = Role.Button
                    onClick { haptic(); tap(); true }
                    customActions = choices.map { choice ->
                        CustomAccessibilityAction("Add ${choice.label.lowercase()}") { choose(choice); true }
                    }
                }
                .pointerInput(choices) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        var ended = false
                        val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            waitForUpOrCancellation().also { ended = true }
                        }
                        if (ended) {
                            if (up != null) {
                                up.consume()
                                haptic()
                                tap()
                            }
                            return@awaitEachGesture
                        }
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = HomeAddRadius.toPx()
                        expanded = true
                        haptic()
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                val target = choices.firstOrNull { choice ->
                                    (change.position - center - Offset(choice.x * radius, choice.y * radius)).getDistance() <=
                                        HomeAddTarget.toPx() / 2f
                                }
                                change.consume()
                                if (!change.pressed) {
                                    target?.let(choose)
                                    break
                                }
                                if (highlighted != target) {
                                    highlighted = target
                                    if (target != null) haptic()
                                }
                            }
                        } finally {
                            expanded = false
                            highlighted = null
                        }
                    }
                },
            color = if (glass) Color.Transparent else ActionNavy,
            shape = RoundedCornerShape(HomePlusCornerRadius)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, label, tint = if (glass) Ink else Color.White, modifier = Modifier.size(26.dp))
            }
        }
        if (expanded) choices.forEach { choice ->
            val selected = choice == highlighted
            Surface(
                modifier = Modifier.align(Alignment.Center)
                    .offset(HomeAddRadius * choice.x, HomeAddRadius * choice.y).size(HomeAddTarget)
                    .then(if (glass && !selected) Modifier.threadGlassOverlay(13.dp, Paper)
                        else if (selected) Modifier.builtInGlassButtonFace(13.dp) else Modifier),
                shape = RoundedCornerShape(13.dp),
                color = if (selected && glass) glassAwareButtonContainerColor(ActionFill) else overlayContainerColor(ActionFill),
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(choice.icon, "Add ${choice.label.lowercase()}", tint = if (glass && !selected) Ink else ActionLabel,
                        modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}

@Composable
internal fun SolidPlusButton(
    label: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = HomePlusSize,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Add,
    onClick: () -> Unit
) {
    val glass = LocalHomeGlass.current
    Surface(
        modifier = if (glass) modifier.dayHomeGlass(HomePlusCornerRadius, Paper) else modifier,
        color = if (glass) Color.Transparent else ActionNavy,
        shape = RoundedCornerShape(HomePlusCornerRadius)
    ) {
        Box(Modifier.size(size).appHapticClickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = if (glass) Ink else Color.White, modifier = Modifier.size(26.dp))
        }
    }
}
