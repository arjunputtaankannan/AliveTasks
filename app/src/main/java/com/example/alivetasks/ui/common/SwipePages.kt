package com.example.alivetasks.ui.common

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal class SwipePageHandle {
    internal class Binding(
        val state: DraggableState,
        val start: () -> Unit,
        val stop: suspend CoroutineScope.(Float) -> Unit
    )

    var binding by mutableStateOf<Binding?>(null)
        internal set
}

internal fun Modifier.pageSwipe(handle: SwipePageHandle?, orientation: Orientation): Modifier {
    val binding = handle?.binding ?: return this
    return draggable(binding.state, orientation, onDragStarted = { binding.start() }, onDragStopped = binding.stop)
}

/** Keeps the current page in charge of layout and places its neighbor alongside it while dragging. */
@Composable
internal fun <Page : Any> SwipePages(
    page: Page,
    neighbor: (Int) -> Page?,
    onPage: (Page) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    orientation: Orientation = Orientation.Horizontal,
    handle: SwipePageHandle? = null,
    dragOnContent: Boolean = true,
    content: @Composable (page: Page, active: Boolean) -> Unit
) {
    val horizontal = orientation == Orientation.Horizontal
    val currentNeighbor by rememberUpdatedState(neighbor)
    val select by rememberUpdatedState(onPage)
    val haptic = rememberAppHapticFeedback()
    val fastSwipe = with(LocalDensity.current) { 600.dp.toPx() }
    var extent by remember { mutableIntStateOf(0) }
    var offset by remember(page, enabled) { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { delta ->
        if (extent > 0) {
            val next = (offset + delta).coerceIn(-extent.toFloat(), extent.toFloat())
            val step = if (next < 0) 1 else -1
            offset = if (currentNeighbor(step) == null) 0f else next
        }
    }
    val step by remember(page, enabled) {
        derivedStateOf {
            when {
                offset < 0f -> 1
                offset > 0f -> -1
                else -> 0
            }
        }
    }
    val adjacent = if (step == 0) null else neighbor(step)

    val currentPage by rememberUpdatedState(page)
    val currentEnabled by rememberUpdatedState(enabled)
    var generation by remember(page, enabled) { mutableIntStateOf(0) }
    val start = { generation += 1 }
    val stop: suspend CoroutineScope.(Float) -> Unit = { velocity ->
        val settledGeneration = generation
        val direction = if (offset < 0f) 1 else -1
        val fastEnough = abs(velocity) >= fastSwipe && velocity * offset > 0f
        val target = if (offset != 0f && (abs(offset) >= extent * .25f || fastEnough)) {
            currentNeighbor(direction)
        } else null
        val end = if (target == null) 0f else -direction * extent.toFloat()
        animate(offset, end, animationSpec = tween(180)) { value, _ ->
            if (generation == settledGeneration) offset = value
        }
        if (target != null && currentEnabled && currentPage == page && generation == settledGeneration) {
            select(target)
            haptic()
        }
    }
    val latestStop by rememberUpdatedState(stop)
    val latestStart by rememberUpdatedState(start)
    DisposableEffect(handle, drag, enabled) {
        val binding = if (enabled) SwipePageHandle.Binding(drag, { latestStart() },
            { latestStop(it) }) else null
        handle?.binding = binding
        onDispose {
            if (handle != null && handle.binding === binding) handle.binding = null
        }
    }

    Box(
        modifier.clipToBounds()
            .onSizeChanged { extent = if (horizontal) it.width else it.height }
            .draggable(state = drag, orientation = orientation, enabled = enabled && dragOnContent,
                onDragStarted = { start() }, onDragStopped = stop)
    ) {
        listOfNotNull(page, adjacent).forEach { entry ->
            key(entry) {
                val active = entry == page
                val placement = if (active) Modifier.zIndex(1f)
                    else Modifier.matchParentSize().clearAndSetSemantics {}
                Box(placement.graphicsLayer {
                    val position = if (active) offset else offset + step * extent
                    if (horizontal) translationX = position else translationY = position
                }) {
                    content(entry, active)
                }
            }
        }
    }
}
