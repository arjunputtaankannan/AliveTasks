package com.example.alivetasks.ui.common

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.ui.theme.ActionNavy
import com.example.alivetasks.ui.theme.DarkActionSlate
import com.example.alivetasks.ui.theme.DarkBackground
import com.example.alivetasks.ui.theme.DarkSurface
import com.example.alivetasks.ui.theme.DarkOnSurface
import com.example.alivetasks.ui.theme.DarkOnSurfaceVariant
import com.example.alivetasks.ui.theme.LightBackground
import com.example.alivetasks.ui.theme.LightSurface
import com.example.alivetasks.ui.theme.LocalAppAppearance
import com.example.alivetasks.ui.theme.onAppColor

internal val Paper: Color
    @Composable get() = if (LocalDarkAppearance.current) {
        if (LocalHomeGlass.current) Color(0xff111923) else DarkBackground
    } else if (LocalHomeGlass.current) Color(0xffeaf0f5) else LightBackground

internal val Ink: Color
    @Composable get() = if (LocalDarkAppearance.current) {
        if (LocalHomeGlass.current) Color(0xffe5edf6) else DarkOnSurface
    } else ActionNavy

internal val Accent: Color
    @Composable get() = supportingAccent(
        Paper, if (LocalHomeGlass.current || !LocalDarkAppearance.current) Ink else Color(0xffe6e8eb)
    )

@Composable
internal fun supportingAccent(surface: Color = Paper, default: Color = Ink): Color =
    LocalAppAppearance.current.secondaryColor?.let { readableAccent(it, surface.compositeOver(Paper)) } ?: default

@Composable
internal fun secondaryValueFill(surface: Color = Tile): Color? {
    val strength = if (LocalDarkAppearance.current || LocalHomeGlass.current) .22f else .10f
    return LocalAppAppearance.current.secondaryColor?.copy(alpha = strength)?.compositeOver(surface.compositeOver(Paper))
}

internal val PrimaryControlTint: Color
    @Composable get() = LocalAppAppearance.current.primaryColor?.let { readableAccent(it, Paper) } ?: Ink

internal fun readableAccent(color: Color, background: Color, minimumContrast: Float = 4.5f): Color {
    val backgroundLuminance = background.luminance() + .05f
    fun contrast(value: Color): Float {
        val luminance = value.luminance() + .05f
        return maxOf(luminance, backgroundLuminance) / minOf(luminance, backgroundLuminance)
    }
    if (contrast(color) >= minimumContrast) return color
    val target = onAppColor(background)
    var low = 0f
    var high = 1f
    repeat(8) {
        val midpoint = (low + high) / 2f
        if (contrast(lerp(color, target, midpoint)) >= minimumContrast) high = midpoint else low = midpoint
    }
    return lerp(color, target, high)
}

internal val DefaultProjectColor: Color
    @Composable get() = if (LocalHomeGlass.current) Ink else if (LocalDarkAppearance.current) Color(0xffaab7d2) else Color(0xff425bc1)

internal val Muted: Color
    @Composable get() = when {
        LocalHomeGlass.current && LocalDarkAppearance.current -> Color(0xffedf3f8)
        LocalHomeGlass.current -> Color(0xff40556a)
        LocalDarkAppearance.current -> DarkOnSurfaceVariant
        else -> Color(0xff596e84)
    }

internal val Tile: Color
    @Composable get() = when {
        LocalHomeGlass.current && LocalDarkAppearance.current -> Color.Black.copy(alpha = .27f)
        LocalHomeGlass.current -> Color.White.copy(alpha = .54f)
        LocalDarkAppearance.current -> DarkSurface
        else -> LightSurface
    }

internal val RailRed: Color
    @Composable get() = if (LocalDarkAppearance.current) Color(0xffffab99) else Color(0xffa64d3f)

internal val RailPlum: Color
    @Composable get() = if (LocalDarkAppearance.current) Color(0xffc7b5df) else Color(0xff70658b)

internal val FBorder: Color
    @Composable get() = if (LocalDarkAppearance.current) Color(0xff405268) else Color(0xffcad5e0)

internal val FocusedInputBorder: Color
    @Composable get() = if (LocalHomeGlass.current) Accent.copy(alpha = .48f) else Accent

internal val DateInputBorder: Color
    @Composable get() = when {
        LocalHomeGlass.current -> Ink.copy(alpha = .22f)
        LocalDarkAppearance.current -> Muted
        else -> FBorder
    }

internal val IdleRail: Color
    @Composable get() = if (LocalDarkAppearance.current) Color(0xff536476) else Color(0xffbdc9d5)

internal val OnFilled: Color
    @Composable get() = if (LocalDarkAppearance.current) Color(0xff111923) else Color(0xffffffff)

internal val ActionFill: Color
    @Composable get() = LocalAppAppearance.current.primaryColor?.let { color ->
        if (LocalDarkAppearance.current || LocalHomeGlass.current) readableAccent(color, Paper, minimumContrast = 3f)
        else color
    } ?: when {
        LocalHomeGlass.current && LocalGlassWallpaperSelected.current -> Color(0xffe5edf6)
        LocalHomeGlass.current -> LocalGlassBackground.current.actionFill
        LocalDarkAppearance.current -> DarkActionSlate
        else -> Ink
    }

internal val ActionLabel: Color
    @Composable get() = if (LocalAppAppearance.current.primaryColor != null) onAppColor(ActionFill) else when {
        LocalHomeGlass.current && LocalGlassWallpaperSelected.current -> Color(0xff111923)
        LocalHomeGlass.current -> LocalGlassBackground.current.actionLabel
        LocalDarkAppearance.current -> DarkOnSurface
        else -> OnFilled
    }

internal val DatePickerSelectionLabel: Color
    @Composable get() = if (LocalAppAppearance.current.primaryColor != null || LocalHomeGlass.current ||
        LocalDarkAppearance.current) ActionLabel else Paper

@Composable
internal fun focusEnergyColor(energy: String): Color {
    val dark = LocalDarkAppearance.current
    return when (energy) {
        "Light" -> if (dark) Color(0xff80d3c1) else Color(0xff25816f)
        "Deep" -> if (dark) Color(0xffffa479) else Color(0xffb94216)
        else -> Accent
    }
}

@Composable
internal fun appSwitchColors(checked: SwitchColors = SwitchDefaults.colors()): SwitchColors {
    val dark = LocalDarkAppearance.current
    val track = if (dark) Color(0xff373737) else Color(0xffe5e5e5)
    val thumb = if (dark) Color(0xffd4d4d4) else Color(0xff686868)
    val border = if (dark) Color(0xff737373) else Color(0xff969696)
    val custom = ActionFill.takeIf { LocalAppAppearance.current.primaryColor != null }
    return checked.copy(
        checkedThumbColor = custom?.let(::onAppColor) ?: checked.checkedThumbColor,
        checkedTrackColor = custom ?: checked.checkedTrackColor,
        checkedBorderColor = custom ?: checked.checkedBorderColor,
        uncheckedThumbColor = thumb,
        uncheckedTrackColor = track,
        uncheckedBorderColor = border,
        disabledUncheckedThumbColor = thumb.copy(alpha = .48f),
        disabledUncheckedTrackColor = track.copy(alpha = .6f),
        disabledUncheckedBorderColor = border.copy(alpha = .4f)
    )
}
