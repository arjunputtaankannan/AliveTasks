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
    screenBackground = LightBackground, // Warm Oatmeal #EDE8E2
    cardBackground = LightSurface,       // Crisp White #FFFFFF
    cardSurfaceSubtle = Color(0xFFF3EFEA),
    cardBorder = BorderStroke(1.dp, Color.Black.copy(alpha = 0.07f)),
    textPrimary = LightOnBackground,     // Dark Charcoal #19181B
    textSecondary = LightOnSurfaceVariant, // Muted #6B6870
    textMuted = Color(0xFF8E8B92),
    circleButtonBackground = Color.White,
    circleButtonBorder = BorderStroke(1.dp, Color.Black.copy(alpha = 0.08f)),
    circleButtonTint = Color(0xFF19191C),
    actionPillBackground = Color(0xFF19191C), // Signature dark charcoal capsule in Light theme
    actionPillContent = Color.White,
    actionPillMutedContent = Color.White.copy(alpha = 0.70f),
    actionPillSubtleBadgeBg = Color.White.copy(alpha = 0.18f),
    actionPillSubtleBadgeText = Color.White,
    secondaryPillBackground = Color.White,
    secondaryPillBorder = BorderStroke(1.dp, Color.Black.copy(alpha = 0.07f)),
    secondaryPillText = Color(0xFF19181B),
    secondaryPillTextMuted = Color(0xFF6B6870),
    dashedBorderColor = Color.Black.copy(alpha = 0.18f),
    dividerColor = Color.Black.copy(alpha = 0.08f)
)

val DarkAppColors = AppColors(
    isDark = true,
    screenBackground = DarkBackground,  // Deep Slate #1F1E23
    cardBackground = DarkSurface,       // Dark Slate #28272D
    cardSurfaceSubtle = Color(0xFF383742),
    cardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    textPrimary = DarkOnBackground,     // Crisp Light #F3F3F5
    textSecondary = DarkOnSurfaceVariant, // Muted Slate #A1A0A9
    textMuted = Color(0xFF76757F),
    circleButtonBackground = Color(0xFF28272D),
    circleButtonBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    circleButtonTint = Color.White,
    actionPillBackground = Color.White, // Signature pure white capsule in Dark theme
    actionPillContent = Color(0xFF19191C), // Inverted dark charcoal on white capsule
    actionPillMutedContent = Color(0xFF5A5862),
    actionPillSubtleBadgeBg = Color(0xFF151418).copy(alpha = 0.12f),
    actionPillSubtleBadgeText = Color(0xFF151418),
    secondaryPillBackground = Color(0xFF28272D),
    secondaryPillBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    secondaryPillText = Color(0xFFF3F3F5),
    secondaryPillTextMuted = Color(0xFFA1A0A9),
    dashedBorderColor = Color.White.copy(alpha = 0.22f),
    dividerColor = Color.White.copy(alpha = 0.08f)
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
            primary = Color.White,
            onPrimary = Color(0xFF19191C),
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
            surfaceVariant = Color(0xFF383742),
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = Color.White.copy(alpha = 0.15f),
            error = Color(0xFFF87171),
            onError = Color.Black
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF19191C),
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

enum class ThemePreference(val value: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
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
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = buildAppColorScheme(darkTheme)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
