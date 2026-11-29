package com.example.alivetasks.ui.daythread

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
    addLabel: String,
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
            modifier = Modifier.weight(1f).height(64.dp).pointerInput(active) {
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
            color = Paper,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, FBorder)
        ) {
            Row(
                Modifier.fillMaxSize().padding(6.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == active
                    val foreground by animateColorAsState(if (selected) OnFilled else Muted, tween(180), label = "Dock tab tint")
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
                        }.background(Ink, capsule))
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
            }
        }
        SolidPlusButton(addLabel, roundedSquare = route == "Day thread" || route == "All tasks", onClick = onAdd)
    }
}

@Composable
internal fun SolidPlusButton(
    label: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 54.dp,
    roundedSquare: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Add,
    onClick: () -> Unit
) {
    Surface(modifier = modifier, color = Ink, shape = if (roundedSquare) RoundedCornerShape(17.dp) else CircleShape) {
        Box(Modifier.size(size).appHapticClickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = OnFilled, modifier = Modifier.size(26.dp))
        }
    }
}
