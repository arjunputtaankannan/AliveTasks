package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

@Composable
internal fun overlayContainerColor(base: Color) = if (LocalHomeGlass.current) Color.Transparent else base

@Composable
internal fun ThreadAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    radius: Dp = 28.dp,
    containerColor: Color = AlertDialogDefaults.containerColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation
) {
    AlertDialog(
        onDismissRequest = onDismissRequest, confirmButton = confirmButton, dismissButton = dismissButton,
        title = title, text = text, modifier = Modifier.threadGlassOverlay(radius, Paper),
        shape = RoundedCornerShape(radius), containerColor = overlayContainerColor(containerColor),
        titleContentColor = titleContentColor, textContentColor = textContentColor, tonalElevation = tonalElevation
    )
}

@Composable
internal fun ThreadDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    containerColor: Color = MenuDefaults.containerColor,
    radius: Dp = 4.dp,
    properties: PopupProperties = PopupProperties(focusable = true),
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalHomeGlass.current
    DropdownMenu(
        expanded = expanded, onDismissRequest = onDismissRequest,
        modifier = modifier.threadGlassOverlay(radius, Paper),
        offset = offset,
        shape = RoundedCornerShape(radius), properties = properties,
        containerColor = overlayContainerColor(containerColor),
        tonalElevation = if (glass) 0.dp else MenuDefaults.TonalElevation,
        shadowElevation = if (glass) 0.dp else MenuDefaults.ShadowElevation,
        content = content
    )
}

@Composable
internal fun ThreadFullscreenOverlay(popup: Boolean = false, content: @Composable () -> Unit) {
    val glass = LocalHomeGlass.current
    val glassPopup = glass && popup
    val background = if (glassPopup) Modifier.threadGlassOverlay(0.dp, Paper) else Modifier.dayHomeBackground()
    Box(Modifier.fillMaxSize().then(background)) {
        if (glass && !glassPopup) HomeWallpaper(LocalGlassWallpaper.current, glassHome = true)
        content()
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
        TextButton(onClick = onDismiss) { Text("Cancel", color = Accent) }
    }
    ThreadAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(heading, fontFamily = ManropeFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) },
        text = content,
        confirmButton = confirm ?: cancel,
        dismissButton = if (confirm != null) cancel else null,
        radius = 20.dp,
        containerColor = Tile,
        titleContentColor = Ink,
        textContentColor = Muted,
        tonalElevation = 0.dp
    )
}
