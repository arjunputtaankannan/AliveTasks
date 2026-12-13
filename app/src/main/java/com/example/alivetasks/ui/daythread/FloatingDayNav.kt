package com.example.alivetasks.ui.daythread

import androidx.compose.ui.graphics.Color
import com.example.alivetasks.ui.theme.ActionNavy
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import kotlin.math.abs

internal val HomePlusSize = 54.dp
internal val HomePlusCornerRadius = 17.dp

private enum class DockTab(val label: String, val route: String) {
    HOME("Home", "Day thread"),
    TASKS("Tasks", "All tasks"),
    PROJECTS("Projects", "Projects"),
    NOTES("Notes", "Notes")
}

internal fun isFloatingNavRoute(route: String) = DockTab.entries.any { it.route == route }

@Composable
internal fun FloatingDayNav(
    route: String,
    onSelect: (String) -> Unit,
    onSearch: () -> Unit,
    addLabel: String,
    onHomeChoice: ((HomeAddChoice) -> Unit)? = null,
    showHabits: Boolean = true,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = DockTab.entries
    val active = tabs.indexOfFirst { it.route == route }
    val haptic = rememberAppHapticFeedback()
    val select by rememberUpdatedState(onSelect)
    Row(
        modifier.padding(horizontal = 16.dp).widthIn(max = 380.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.weight(1f).height(HomePlusSize)
                .then(if (LocalHomeGlass.current) Modifier.dayHomeGlass(22.dp, Paper) else Modifier)
                .pointerInput(active) {
                var distance = 0f
                detectHorizontalDragGestures(
                    onDragStart = { distance = 0f },
                    onHorizontalDrag = { _, delta -> distance += delta },
                    onDragEnd = {
                        if (abs(distance) >= 35.dp.toPx()) {
                            val next = (active + if (distance < 0f) 1 else -1).coerceIn(tabs.indices)
                            if (next != active) {
                                haptic()
                                select(tabs[next].route)
                            }
                        }
                    }
                )
            },
            shape = RoundedCornerShape(22.dp),
            color = if (LocalHomeGlass.current) Color.Transparent else Paper,
            shadowElevation = if (LocalHomeGlass.current) 0.dp else 16.dp
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 3.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val glass = LocalHomeGlass.current
                val selectedFill = if (glass) ActionFill else ActionNavy
                val selectedLabel = if (glass) ActionLabel else Color.White
                tabs.forEachIndexed { index, tab ->
                    val selected = index == active
                    val foreground by animateColorAsState(if (selected) selectedLabel else Muted, tween(180), label = "Dock tab tint")
                    val pillAlpha by animateFloatAsState(if (selected) 1f else 0f, tween(180), label = "Dock selection")
                    val capsule = RoundedCornerShape(percent = 50)
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(capsule)
                            .selectable(selected, role = Role.Tab, onClick = {
                                if (!selected) {
                                    haptic()
                                    onSelect(tab.route)
                                }
                            }),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.matchParentSize().graphicsLayer {
                            alpha = pillAlpha
                            scaleX = 0.86f + pillAlpha * 0.14f
                        }.glassAwareButtonBackground(HomePlusCornerRadius, selectedFill, capsule))
                        val icon = when (tab) {
                            DockTab.HOME -> ModernIcons.RoundedHome
                            DockTab.TASKS -> ModernIcons.RoundedTasks
                            DockTab.PROJECTS -> ModernIcons.RoundedFolder
                            DockTab.NOTES -> ModernIcons.RoundedChat
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(icon, null, tint = foreground, modifier = Modifier.size(18.dp))
                            Text(tab.label, color = foreground, fontFamily = ManropeFamily, fontSize = 9.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(percent = 50))
                        .appHapticClickable(role = Role.Button, onClick = onSearch),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
                        Text("Search", color = Muted, fontFamily = ManropeFamily, fontSize = 9.sp,
                            fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
        if (onHomeChoice != null) HomeRadialAdd(addLabel, onHomeChoice, showHabits = showHabits, onClick = onAdd)
        else SolidPlusButton(addLabel, onClick = onAdd)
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
