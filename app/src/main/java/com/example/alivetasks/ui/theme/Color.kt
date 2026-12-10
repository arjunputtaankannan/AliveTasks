package com.example.alivetasks.ui.theme

import androidx.compose.ui.graphics.Color

val DarkActionSlate = Color(0xFF394758)
val ActionNavy = Color(0xFF192D45)

// Modern Indigo & Violet Accents
val PrimaryIndigo = Color(0xFF4F46E5)      // Modern Indigo (Light)
val PrimaryIndigoDark = Color(0xFF818CF8)  // Bright Indigo (Dark)

val SecondaryEmerald = Color(0xFF059669)   // Fresh Emerald
val SecondaryEmeraldDark = Color(0xFF34D399)

val TertiaryAmber = Color(0xFFD97706)      // Warm Amber
val TertiaryAmberDark = Color(0xFFFBBF24)

// Light Theme Neutrals (Crisp Modern Clean White / Slate matching standard Material 3 / iOS clean look)
val LightBackground = Color(0xFFF8F9FA)      // Clean modern light background
val LightSurface = Color(0xFFFFFFFF)         // Pure white cards
val LightSurfaceVariant = Color(0xFFF1F3F5)  // Clean subtle secondary container
val LightOnBackground = Color(0xFF19181B)
val LightOnSurface = Color(0xFF19181B)
val LightOnSurfaceVariant = Color(0xFF5F6368)
val LightOutline = Color(0xFFE2E4E8)
val LightPrimaryContainer = Color(0xFFEEF2FF)
val LightOnPrimaryContainer = Color(0xFF3730A3)

// Dark Theme Neutrals aligned with the Notes and Projects surfaces.
val DarkBackground = Color(0xFF121417)
val DarkSurface = Color(0xFF1C1F24)
val DarkSurfaceVariant = Color(0xFF262A31)
val DarkOnBackground = Color(0xFFE6E8EB)
val DarkOnSurface = Color(0xFFE6E8EB)
val DarkOnSurfaceVariant = Color(0xFFA0A6AE)
val DarkOutline = Color(0xFF26262E)
val DarkPrimaryContainer = Color(0xFF2B4779)
val DarkOnPrimaryContainer = Color(0xFFDCE6FF)

fun blendColors(base: Color, tint: Color, ratio: Float): Color {
    val r = base.red + (tint.red - base.red) * ratio
    val g = base.green + (tint.green - base.green) * ratio
    val b = base.blue + (tint.blue - base.blue) * ratio
    return Color(red = r.coerceIn(0f, 1f), green = g.coerceIn(0f, 1f), blue = b.coerceIn(0f, 1f), alpha = 1f)
}
