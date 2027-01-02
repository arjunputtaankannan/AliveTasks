package com.example.alivetasks.ui.common
import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

@Composable
internal fun overlayContainerColor(base: Color) = if (LocalHomeGlass.current) Color.Transparent else base

@Composable
internal fun GlassOverlayContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInGlassOverlay provides true, content = content)
}

@Composable
internal fun ThreadOverlaySurface(
    modifier: Modifier,
    radius: Dp,
    color: Color = Tile,
    shadowElevation: Dp = 0.dp,
    tonalElevation: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.threadGlassOverlay(radius, Paper),
        shape = RoundedCornerShape(radius),
        color = overlayContainerColor(color),
        contentColor = Ink,
        shadowElevation = if (LocalHomeGlass.current) 0.dp else shadowElevation,
        tonalElevation = if (LocalHomeGlass.current) 0.dp else tonalElevation
    ) {
        GlassOverlayContent(content)
    }
}

@Composable
internal fun OverlayTitle(label: String, modifier: Modifier = Modifier) {
    Caption(label.uppercase(), modifier.semantics { heading() }, fontSize = 12.sp, lineHeight = 16.sp)
}

@Composable
internal fun ThreadAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    title: String,
    text: (@Composable () -> Unit)? = null,
    radius: Dp = 28.dp,
    containerColor: Color = Tile,
    textContentColor: Color = Muted,
    tonalElevation: Dp = 0.dp
) {
    GlassOverlayContent {
        AlertDialog(
            onDismissRequest = onDismissRequest, confirmButton = confirmButton, dismissButton = dismissButton,
            title = { OverlayTitle(title) }, text = text, modifier = Modifier.threadGlassOverlay(radius, Paper),
            shape = RoundedCornerShape(radius), containerColor = overlayContainerColor(containerColor),
            textContentColor = textContentColor, tonalElevation = tonalElevation
        )
    }
}

@Composable
internal fun ThreadDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    containerColor: Color = Tile,
    radius: Dp = HomeControlRadius,
    properties: PopupProperties = PopupProperties(focusable = true),
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalHomeGlass.current
    GlassOverlayContent {
        DropdownMenu(
            expanded = expanded, onDismissRequest = onDismissRequest,
            modifier = modifier.threadGlassOverlay(radius, Paper),
            offset = offset,
            shape = RoundedCornerShape(radius), properties = properties,
            containerColor = overlayContainerColor(containerColor),
            tonalElevation = 0.dp,
            shadowElevation = if (glass) 0.dp else MenuDefaults.ShadowElevation,
            content = content
        )
    }
}

@Composable
internal fun ThreadFullscreenOverlay(popup: Boolean = false, content: @Composable () -> Unit) {
    val glass = LocalHomeGlass.current
    val glassPopup = glass && popup
    val background = if (glassPopup) Modifier.threadGlassOverlay(0.dp, Paper) else Modifier.dayHomeBackground()
    Box(Modifier.fillMaxSize().then(background)) {
        if (glass && !glassPopup) HomeWallpaper(LocalGlassWallpaper.current, glassHome = true)
        CompositionLocalProvider(LocalInGlassOverlay provides popup, content = content)
    }
}

@Composable
internal fun SettingsDialog(
    heading: String,
    onDismiss: () -> Unit,
    confirm: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cancel: @Composable () -> Unit = {
        ThreadTextButton(onClick = onDismiss) { Text("Cancel", color = Accent) }
    }
    ThreadAlertDialog(
        onDismissRequest = onDismiss,
        title = heading,
        text = content,
        confirmButton = confirm ?: cancel,
        dismissButton = if (confirm != null) cancel else null,
        radius = 20.dp,
        containerColor = Tile,
        textContentColor = Muted,
        tonalElevation = 0.dp
    )
}

private class CaptureMenuPosition(private val preferAbove: Boolean) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val start = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.left
            else anchorBounds.right - popupContentSize.width
        val above = anchorBounds.top - popupContentSize.height
        val below = anchorBounds.bottom
        val maxTop = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        val top = if (preferAbove || below > maxTop) above else below
        return IntOffset(
            start.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            top.coerceIn(0, maxTop)
        )
    }
}

@Composable
internal fun AboveCaptureMenu(
    dismiss: () -> Unit, modifier: Modifier = Modifier, preferAbove: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Popup(
        popupPositionProvider = remember(preferAbove) { CaptureMenuPosition(preferAbove) },
        onDismissRequest = dismiss,
        properties = PopupProperties(focusable = false)
    ) {
        val radius = 12.dp
        ThreadOverlaySurface(Modifier, radius, shadowElevation = 4.dp) {
            Column(modifier.width(IntrinsicSize.Max).padding(vertical = 8.dp), content = content)
        }
    }
}
