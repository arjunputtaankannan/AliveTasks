package com.example.alivetasks.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// -------------------------------------------------------------
// CENTRALIZED APP THEME DESIGN SYSTEM (Semantic Standard Tokens)
// -------------------------------------------------------------
data class AppColors(
    val isDark: Boolean,

    // Canvas & Card Surfaces
    val screenBackground: Color,
    val cardBackground: Color,
    val cardSurfaceSubtle: Color,
    val cardBorder: BorderStroke,

    // Typography
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,

    // Tool Circular Buttons (Back, Speaker, Pin, Overflow)
    val circleButtonBackground: Color,
    val circleButtonBorder: BorderStroke,
    val circleButtonTint: Color,

    // Signature Action Capsule (Edit, Save, Active Nav Tabs, Action icon buttons)
    // Inverted high-contrast pill: Black in Light theme, White in Dark theme
    val actionPillBackground: Color,
    val actionPillContent: Color,
    val actionPillMutedContent: Color,
    val actionPillSubtleBadgeBg: Color,
    val actionPillSubtleBadgeText: Color,

    // Secondary Pill & Surface (Unselected Day Pills, Month Capsule, Search Bar, Project Chips)
    val secondaryPillBackground: Color,
    val secondaryPillBorder: BorderStroke,
    val secondaryPillText: Color,
    val secondaryPillTextMuted: Color,

    // Dashed Open Slot Border
    val dashedBorderColor: Color,

    // Subtle Section Dividers
    val dividerColor: Color
) {
    fun tintedCardBackground(hex: String?): Color = cardBackground

    fun tintedCardBorder(hex: String?): BorderStroke = cardBorder
}

val LightAppColors = AppColors(
    isDark = false,
    screenBackground = LightBackground, // Modern Clean Neutral #F8F9FA
    cardBackground = LightSurface,       // Crisp Pure White #FFFFFF
    cardSurfaceSubtle = Color(0xFFF1F3F5),
    cardBorder = BorderStroke(1.dp, Color(0xFFE5E7EB)),
    textPrimary = LightOnBackground,     // Dark Charcoal #19181B
    textSecondary = LightOnSurfaceVariant, // Muted #5F6368
    textMuted = Color(0xFF8E8B92),
    circleButtonBackground = Color.White,
    circleButtonBorder = BorderStroke(1.dp, Color(0xFFE5E7EB)),
    circleButtonTint = ActionNavy,
    actionPillBackground = ActionNavy,
    actionPillContent = Color.White,
    actionPillMutedContent = Color.White.copy(alpha = 0.70f),
    actionPillSubtleBadgeBg = Color.White.copy(alpha = 0.18f),
    actionPillSubtleBadgeText = Color.White,
    secondaryPillBackground = Color.White,
    secondaryPillBorder = BorderStroke(1.dp, Color(0xFFE5E7EB)),
    secondaryPillText = Color(0xFF19181B),
    secondaryPillTextMuted = Color(0xFF5F6368),
    dashedBorderColor = Color.Black.copy(alpha = 0.14f),
    dividerColor = Color(0xFFE5E7EB)
)

val DarkAppColors = AppColors(
    isDark = true,
    screenBackground = DarkBackground,
    cardBackground = DarkSurface,
    cardSurfaceSubtle = DarkSurfaceVariant,
    cardBorder = BorderStroke(1.dp, Color(0xFF26262E)),
    textPrimary = DarkOnBackground,
    textSecondary = DarkOnSurfaceVariant,
    textMuted = Color(0xFF71717C),
    circleButtonBackground = DarkSurface,
    circleButtonBorder = BorderStroke(1.dp, Color(0xFF26262E)),
    circleButtonTint = Color.White,
    actionPillBackground = DarkActionSlate,
    actionPillContent = DarkOnSurface,
    actionPillMutedContent = Color(0xFFDADEE4),
    actionPillSubtleBadgeBg = Color(0xFF151418).copy(alpha = 0.12f),
    actionPillSubtleBadgeText = Color(0xFF151418),
    secondaryPillBackground = DarkSurface,
    secondaryPillBorder = BorderStroke(1.dp, Color(0xFF26262E)),
    secondaryPillText = Color(0xFFF3F3F5),
    secondaryPillTextMuted = Color(0xFFA1A0A9),
    dashedBorderColor = Color.White.copy(alpha = 0.22f),
    dividerColor = Color(0xFF26262E)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

object AppTheme {
    val colors: AppColors
        @Composable
        get() = LocalAppColors.current
}

fun buildAppColorScheme(isDark: Boolean): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = DarkActionSlate,
            onPrimary = DarkOnSurface,
            primaryContainer = Color(0xFF383742),
            onPrimaryContainer = Color.White,
            secondary = Color(0xFFA1A0A9),
            onSecondary = Color(0xFF19181B),
            secondaryContainer = Color(0xFF28272D),
            onSecondaryContainer = Color(0xFFF3F3F5),
            tertiary = Color(0xFFE5E7EB),
            onTertiary = Color(0xFF19181B),
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = Color.White.copy(alpha = 0.15f),
            error = Color(0xFFF87171),
            onError = Color.Black
        )
    } else {
        lightColorScheme(
            primary = ActionNavy,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF3EFEA),
            onPrimaryContainer = Color(0xFF19181B),
            secondary = Color(0xFF6B6870),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEFECE6),
            onSecondaryContainer = Color(0xFF19181B),
            tertiary = Color(0xFF374151),
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = Color(0xFFF3EFEA),
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = Color.Black.copy(alpha = 0.15f),
            error = Color(0xFFDC2626),
            onError = Color.White
        )
    }
}

internal val LocalDarkAppearance = staticCompositionLocalOf { false }

enum class ThemePreference(val value: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    GLASS("Glass")
}

@Composable
fun AliveTasksTheme(
    themePreferenceString: String = ThemePreference.SYSTEM.value,
    content: @Composable () -> Unit
) {
    val themePreference = ThemePreference.entries.find { it.value == themePreferenceString } ?: ThemePreference.SYSTEM

    val darkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM, ThemePreference.GLASS -> isSystemInDarkTheme()
    }

    val colorScheme = buildAppColorScheme(darkTheme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Draw the page and any overlay behind the status bar in the same frame.
            window.statusBarColor = Color.Transparent.toArgb()
            // Keep the system navigation strip on its original dark surface. The app's
            // shared Notes surface changed, but that should not recolor the device bar.
            window.navigationBarColor = (if (darkTheme) Color(0xFF28272D) else colorScheme.surface).toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    CompositionLocalProvider(
        LocalDarkAppearance provides darkTheme,
        LocalAppColors provides appColors
    ) {
        AppAppearanceProvider {
            MaterialTheme(
                colorScheme = colorScheme.withAppearanceColors(),
                typography = if (LocalAppAppearance.current.primaryFont == AppFont.MANROPE.name) Typography
                    else Typography.withFontFamily(LocalPrimaryFontFamily.current),
                content = content
            )
        }
    }
}
