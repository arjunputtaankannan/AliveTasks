package com.example.alivetasks.ui.navigation
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

private const val DrawerPreviewShrink = 0.18f

@Composable
internal fun LibraryDrawerLayout(
    screen: String,
    open: Boolean,
    dismiss: () -> Unit,
    onCardTap: () -> Unit,
    drawer: @Composable (close: () -> Unit) -> Unit,
    handleBack: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val target = if (open) 1f else 0f
    val progress = animateFloatAsState(
        target, tween(if (open) 310 else 240, easing = LinearOutSlowInEasing),
        label = "Library drawer"
    )
    val drawerVisible by remember(progress, open) { derivedStateOf { open || progress.value > 0f } }
    val glass = LocalHomeGlass.current
    // Render the two glass surfaces separately from the moving clip and shadow.
    // Release the offscreen buffers at rest and remove both layers when closed.
    val glassSurface = if (glass && drawerVisible) {
        val moving by remember(progress, target) { derivedStateOf { progress.value != target } }
        Modifier.graphicsLayer {
            compositingStrategy = if (moving) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
    } else Modifier
    val drawerBackground = if (glass) Color.Transparent else Accent.copy(alpha = 0.08f).compositeOver(Tile)
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(drawerBackground)) {
        val drawerWidth = maxWidth * 0.66f
        val drawerTopInset = maxHeight * (DrawerPreviewShrink / 2f)
        Box(Modifier.fillMaxSize()) {
            val wallpaper = LocalGlassWallpaper.current
            val drawerPlacement = remember(wallpaper) { mutableStateOf<WallpaperPlacement?>(null) }
            CompositionLocalProvider(LocalWallpaperPlacement provides drawerPlacement) {
                if (glass) {
                    Box(
                        Modifier.matchParentSize()
                            .drawWithContent { if (drawerVisible) drawContent() }
                            .then(glassSurface)
                            .dayHomeBackground(wallpaperSelected = LocalGlassWallpaperSelected.current)
                    ) {
                        HomeWallpaper(wallpaper, glassHome = true)
                        Box(
                            Modifier.matchParentSize()
                                .dayHomeGlass(0.dp, Paper, shape = RectangleShape)
                        )
                    }
                }
                // The drawer and card take taps first. The exposed space around the card also dismisses it.
                if (drawerVisible) Box(Modifier.matchParentSize().clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = "Close Library",
                    onClick = onCardTap
                ).clearAndSetSemantics {})
                Box(
                    Modifier.width(drawerWidth).fillMaxHeight()
                        // Premeasure the rows offscreen while keeping the wallpaper at its final position.
                        .layout { measurable, constraints ->
                            val rows = measurable.measure(constraints)
                            layout(rows.width, rows.height) {
                                rows.place(if (drawerVisible) 0 else -rows.width, 0)
                            }
                        }
                        .then(if (open) Modifier else Modifier.clearAndSetSemantics {})
                ) {
                    Box(Modifier.fillMaxSize()
                        .windowInsetsPadding(WindowInsets(top = drawerTopInset))) {
                        drawer(dismiss)
                    }
                }
            }
        }
        val preview = if (!drawerVisible) Modifier else Modifier.graphicsLayer {
            val fraction = progress.value
            val scale = 1f - DrawerPreviewShrink * fraction
            // Keep the left edge at the drawer seam and bring the right edge toward the camera.
            transformOrigin = TransformOrigin(0f, 0.5f)
            translationX = drawerWidth.toPx() * fraction
            scaleX = scale
            scaleY = scale
            rotationY = -16f * fraction
            cameraDistance = (size.width * 2.4f).coerceAtLeast(1f)
            shape = RoundedCornerShape(40.dp * fraction)
            shadowElevation = 16.dp.toPx() * fraction
            clip = fraction > 0f
        }
        // Keep drawer progress across routes but give each screen a fresh content layer.
        key(screen) {
            Box(Modifier.fillMaxSize().then(preview).then(glassSurface).background(Paper)) {
                Box(Modifier.matchParentSize().then(
                    if (open) Modifier.clearAndSetSemantics {} else Modifier
                ), content = content)
                if (drawerVisible) {
                    Box(Modifier.matchParentSize().clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = "Close Library",
                        onClick = onCardTap
                    ))
                }
            }
        }
    }
    BackHandler(open && handleBack, onBack = dismiss)
}
