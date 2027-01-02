package com.example.alivetasks.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val CompactButtonHeight = 40.dp
private val CompactButtonInset = (StandardTouchTarget - CompactButtonHeight) / 2

// Inset the face, leaving Material's full hit area and semantics on the button.
@Composable
internal fun ThreadTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = if (LocalHomeGlass.current) RoundedCornerShape(HomeControlRadius) else ButtonDefaults.textShape,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    primary: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    if (LocalHomeGlass.current) {
        val emphasized = primary && enabled
        // Short dialog actions match Cancel. Longer labels can still grow.
        val bounds = if (LocalInGlassOverlay.current) modifier.widthIn(min = 68.dp) else modifier
        Box(bounds.sizeIn(minHeight = StandardTouchTarget).alpha(if (enabled) 1f else .55f), propagateMinConstraints = true) {
            Box(Modifier.matchParentSize().padding(horizontal = 2.dp, vertical = CompactButtonInset)
                .glassButtonFace(HomeControlRadius, shape, emphasized))
            TextButton(
                onClick, enabled = enabled, shape = shape, contentPadding = contentPadding,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (emphasized) ActionLabel else Accent,
                    disabledContentColor = Muted
                )
            ) {
                // The page sets an explicit text color. Use the button's foreground for its label.
                ProvideTextStyle(TextStyle(color = LocalContentColor.current)) { content() }
            }
        }
    } else {
        TextButton(onClick, modifier, enabled, shape = shape, contentPadding = contentPadding, content = content)
    }
}

@Composable
internal fun ThreadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    if (!LocalHomeGlass.current) {
        IconButton(onClick, modifier, enabled, content = content)
        return
    }
    // Material's circular icon container clips the corners of a square glass face.
    Box(
        modifier.size(StandardTouchTarget).clip(RoundedCornerShape(HomeControlRadius))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        GlassIconFace(enabled, content = content)
    }
}

internal val GlassControlHeight = 36.dp
internal val ControlPillHeight
    @Composable get() = if (LocalHomeGlass.current) GlassControlHeight else 32.dp
internal val GlassIconRadius = 9.dp
internal val GlassIconShape = RoundedCornerShape(GlassIconRadius)

@Composable
internal fun GlassIconFace(enabled: Boolean = true, width: Dp = GlassControlHeight, content: @Composable () -> Unit) {
    if (LocalHomeGlass.current) {
        Box(
            Modifier.sizeIn(maxWidth = width, maxHeight = GlassControlHeight).aspectRatio(width / GlassControlHeight)
                .alpha(if (enabled) 1f else .55f)
                .glassButtonFace(GlassIconRadius, GlassIconShape, emphasized = false),
            contentAlignment = Alignment.Center
        ) { content() }
    } else content()
}

@Composable
internal fun ThreadSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = appSwitchColors()
) {
    if (!LocalHomeGlass.current) {
        Switch(checked, onCheckedChange, modifier = modifier, enabled = enabled, colors = colors)
        return
    }
    Box(
        modifier.sizeIn(minWidth = 52.dp, minHeight = StandardTouchTarget)
            .clip(RoundedCornerShape(HomeControlRadius))
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(52.dp, 28.dp)
                .dayHomeGlass(14.dp, Paper, shape = CircleShape,
                    faceTint = Ink.copy(alpha = if (checked && enabled) .22f else .06f))
                .padding(horizontal = 4.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(Modifier.size(20.dp).glassControlHighlight(enabled, neutral = !checked))
        }
    }
}
