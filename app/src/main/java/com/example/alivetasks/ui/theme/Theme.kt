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
    fun tintedCardBackground(hex: String?): Color {
        if (hex == null) return cardBackground
        return try {
            val parsed = Color(android.graphics.Color.parseColor(hex))
            if (isDark) {
                blendColors(cardBackground, parsed, 0.16f)
            } else {
                blendColors(Color.White, parsed, 0.38f)
            }
        } catch (e: Exception) {
            cardBackground
        }
    }

    fun tintedCardBorder(hex: String?): BorderStroke {
        if (hex == null) return cardBorder
        return try {
            val parsed = Color(android.graphics.Color.parseColor(hex))
            BorderStroke(1.2.dp, parsed.copy(alpha = if (isDark) 0.38f else 0.50f))
        } catch (e: Exception) {
            cardBorder
        }
    }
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

fun buildDynamicColorScheme(accentHex: String, isDark: Boolean): ColorScheme {
    val primaryColor = try {
        Color(android.graphics.Color.parseColor(accentHex))
    } catch (e: Exception) {
        if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    }

    return if (isDark) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.25f),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = Color(0xFF34D399),
            onSecondary = Color(0xFF064E3B),
            secondaryContainer = Color(0xFF065F46),
            onSecondaryContainer = Color(0xFFA7F3D0),
            tertiary = Color(0xFFFBBF24),
            onTertiary = Color(0xFF78350F),
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
            error = Color(0xFFF87171),
            onError = Color.Black
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.12f),
            onPrimaryContainer = primaryColor,
            secondary = Color(0xFF059669),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFD1FAE5),
            onSecondaryContainer = Color(0xFF065F46),
            tertiary = Color(0xFFD97706),
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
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
    accentColorHex: String = "#2563EB",
    content: @Composable () -> Unit
) {
    val themePreference = ThemePreference.entries.find { it.value == themePreferenceString } ?: ThemePreference.SYSTEM

    val darkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = buildDynamicColorScheme(accentColorHex, darkTheme)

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
