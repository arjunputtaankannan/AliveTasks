package com.example.alivetasks.ui.navigation

import com.example.alivetasks.ui.icons.ModernIcons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.HomePlusCornerRadius
import com.example.alivetasks.ui.home.popups.HomePlusSize
import com.example.alivetasks.ui.home.popups.quickAddInsets
import kotlinx.coroutines.flow.collect

internal class FloatingViewTab(
    val id: String,
    val label: String,
    val icon: @Composable (Color, Boolean) -> Unit
) {
    constructor(id: String, label: String, icon: ImageVector, selectedIcon: ImageVector) : this(id, label, { tint, active ->
        Icon(if (active) selectedIcon else icon, contentDescription = null, tint = tint,
            modifier = Modifier.size(if (active) 24.dp else 20.dp))
    })
}

/** Floating pill from the original bottom dock, paired with the separate quick-add button. */
@Composable
internal fun FloatingViewDock(
    tabs: List<FloatingViewTab>,
    selectedId: String,
    scrollState: LazyListState,
    swipeHandle: SwipePageHandle? = null,
    modifier: Modifier = Modifier,
    showActiveMarker: Boolean = false,
    choose: (String) -> Unit
) {
    if (tabs.size < 2) return
    val scrolled by remember(scrollState) {
        derivedStateOf { scrollState.canScrollBackward }
    }
    var expandedByTap by remember(scrollState, selectedId) { mutableStateOf(false) }
    val collapsed = scrolled && !expandedByTap
    val selectedIndex = tabs.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val activeTab = tabs[selectedIndex]
    val swipe = Modifier.pageSwipe(swipeHandle, Orientation.Horizontal)
    val feedback = rememberAppHapticFeedback()
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(scrollState, selectedId) {
        snapshotFlow { scrollState.isScrollInProgress }.collect { scrolling ->
            if (scrolling) expandedByTap = false
        }
    }
    var repeatTap by remember { mutableIntStateOf(0) }
    val iconMotion = remember { Animatable(0f) }
    LaunchedEffect(selectedId, repeatTap) {
        iconMotion.snapTo(1f)
        iconMotion.animateTo(0f, spring(dampingRatio = .48f, stiffness = 380f))
    }
    val iconBounce = Modifier.graphicsLayer {
        translationY = -5.dp.toPx() * iconMotion.value
        scaleX = 1f + .14f * iconMotion.value
        scaleY = scaleX
    }
    BoxWithConstraints(
        modifier.fillMaxSize().quickAddInsets().padding(end = HomePlusSize + 10.dp)
    ) {
        val width = maxWidth
        val slots = ((width - 12.dp) / 48.dp).toInt().coerceAtLeast(2)
        val hasMore = tabs.size > slots
        val visibleCount = if (hasMore) slots - 1 else tabs.size
        val visible = tabs.take(visibleCount)
        val overflow = tabs.drop(visibleCount)
        val overflowActive = hasMore && selectedIndex >= visibleCount
        val dockWidth by animateDpAsState(
            if (collapsed) HomePlusSize else width,
            tween(200), label = "View dock width"
        )
        val radius by animateDpAsState(
            if (collapsed) HomePlusCornerRadius else HomeControlRadius,
            tween(200),
            label = "View dock corners"
        )
        val shape = RoundedCornerShape(radius)
        val glass = LocalHomeGlass.current
        val selectedTint = PrimaryControlTint
        Surface(
            modifier = Modifier.align(Alignment.BottomStart)
                .width(dockWidth)
                .height(HomePlusSize)
                .tutorialAnchor(TutorialControl.Views)
                .threadGlassOverlay(radius, Paper, shape)
                .then(swipe),
            shape = shape,
            color = if (glass) Color.Transparent else Paper,
            shadowElevation = if (glass) 0.dp else 8.dp
        ) {
            @Composable
            fun OverflowMenu() {
                ThreadDropdownMenu(menuOpen, { menuOpen = false }, Paper, 16.dp) {
                    overflow.forEach { tab ->
                        DropdownMenuItem(
                            text = { Text(tab.label, color = Ink, fontFamily = PrimaryFontFamily) },
                            leadingIcon = { tab.icon(if (tab.id == selectedId) selectedTint else Ink, tab.id == selectedId) },
                            trailingIcon = if (tab.id == selectedId) ({ CompletionTick(selectedTint) }) else null,
                            onClick = rememberAppHapticAction {
                                menuOpen = false
                                if (tab.id != selectedId) choose(tab.id)
                            }
                        )
                    }
                }
            }
            @Composable
            fun ActiveMarker(active: Boolean) {
                if (showActiveMarker) Box(
                    Modifier.padding(top = 2.dp).size(width = 14.dp, height = 2.dp)
                        .background(if (active) selectedTint else Color.Transparent, RoundedCornerShape(1.dp))
                )
            }
            if (collapsed) {
                Column(
                    Modifier.fillMaxSize().semantics { contentDescription = activeTab.label }
                        .appHapticClickable(
                            role = Role.Button,
                            onClickLabel = "Expand tabs"
                        ) {
                            expandedByTap = true
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(iconBounce) { activeTab.icon(selectedTint, true) }
                    Text(
                        activeTab.label, Modifier.padding(horizontal = 4.dp),
                        color = selectedTint, fontFamily = PrimaryFontFamily, fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold, lineHeight = 12.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ActiveMarker(true)
                }
            } else Row(
                Modifier.selectableGroup().padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                visible.forEach { tab ->
                    key(tab.id) {
                        val active = tab.id == selectedId
                        val tint = if (active) selectedTint else Ink.copy(alpha = .68f)
                        val tabShape = RoundedCornerShape(HomeControlRadius)
                        Column(
                            Modifier.weight(1f).fillMaxHeight()
                                .clip(tabShape)
                                .semantics { contentDescription = tab.label }
                                .selectable(selected = active, role = Role.Tab) {
                                    feedback()
                                    if (active) repeatTap++ else choose(tab.id)
                                }
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(if (active) iconBounce else Modifier) { tab.icon(tint, active) }
                            Text(tab.label, color = tint, fontFamily = PrimaryFontFamily, fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                lineHeight = 12.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            ActiveMarker(active)
                        }
                    }
                }
                if (hasMore) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        (if (showActiveMarker) Modifier.fillMaxWidth().height(48.dp) else Modifier.size(48.dp))
                            .clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(onClickLabel = "More views", role = Role.Button) { menuOpen = true }
                            .padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (overflowActive) {
                            Box(iconBounce) { activeTab.icon(selectedTint, true) }
                            Text(activeTab.label, color = selectedTint, fontFamily = PrimaryFontFamily, fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold, lineHeight = 12.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            ActiveMarker(true)
                        } else {
                            Icon(ModernIcons.More, "More views", tint = Ink, modifier = Modifier.size(20.dp))
                            Text("More", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 10.sp,
                                lineHeight = 12.sp, maxLines = 1)
                            ActiveMarker(false)
                        }
                    }
                    OverflowMenu()
                }
            }
        }
    }
}
