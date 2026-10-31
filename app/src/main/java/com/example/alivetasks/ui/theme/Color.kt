package com.example.alivetasks.ui.theme

import androidx.compose.ui.graphics.Color

// Modern Indigo & Violet Accents
val PrimaryIndigo = Color(0xFF4F46E5)      // Modern Indigo (Light)
val PrimaryIndigoDark = Color(0xFF818CF8)  // Bright Indigo (Dark)

val SecondaryEmerald = Color(0xFF059669)   // Fresh Emerald
val SecondaryEmeraldDark = Color(0xFF34D399)

val TertiaryAmber = Color(0xFFD97706)      // Warm Amber
val TertiaryAmberDark = Color(0xFFFBBF24)

// Light Theme Neutrals (Warm Oatmeal & Crisp White matching reference design)
val LightBackground = Color(0xFFEDE8E2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE4DFD7)
val LightOnBackground = Color(0xFF19181B)
val LightOnSurface = Color(0xFF19181B)
val LightOnSurfaceVariant = Color(0xFF6B6870)
val LightOutline = Color(0xFFD4CFC7)
val LightPrimaryContainer = Color(0xFFEEF2FF)
val LightOnPrimaryContainer = Color(0xFF3730A3)

// Dark Theme Neutrals (Matching reference design #1F1E23)
val DarkBackground = Color(0xFF1F1E23)
val DarkSurface = Color(0xFF28272D)
val DarkSurfaceVariant = Color(0xFF323139)
val DarkOnBackground = Color(0xFFF3F3F5)
val DarkOnSurface = Color(0xFFF3F3F5)
val DarkOnSurfaceVariant = Color(0xFFA1A0A9)
val DarkOutline = Color(0xFF45444E)
val DarkPrimaryContainer = Color(0xFF2B4779)
val DarkOnPrimaryContainer = Color(0xFFDCE6FF)

fun blendColors(base: Color, tint: Color, ratio: Float): Color {
    val r = base.red + (tint.red - base.red) * ratio
    val g = base.green + (tint.green - base.green) * ratio
    val b = base.blue + (tint.blue - base.blue) * ratio
    return Color(red = r.coerceIn(0f, 1f), green = g.coerceIn(0f, 1f), blue = b.coerceIn(0f, 1f), alpha = 1f)
}
