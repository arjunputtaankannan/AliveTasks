package com.example.alivetasks.ui.theme

import androidx.compose.ui.graphics.Color

val PureWhite = Color(0xFFFFFFFF)
val OffWhite = Color(0xFFF5F5F5)
val LightGray = Color(0xFFE0E0E0)
val MediumGray = Color(0xFF9E9E9E)
val DarkGray = Color(0xFF424242)
val PureBlack = Color(0xFF000000)
val OffBlack = Color(0xFF121212)
val Charcoal = Color(0xFF212121)

val TransparentBlack50 = Color(0x80000000)
val ErrorRed = Color(0xFFE57373) // This was from XML, potentially different from Material error
val DimmedGray = Color(0xFF9AA0A6)
val FabBackgroundGray = Color(0xFF585755)
val WidgetBackgroundDark = Color(0xFF232428)
val MenuBackgroundDark = Color(0xFF2C2C2C) // Added for DropdownMenu in dark theme

// New Material Error Colors
val MaterialErrorLight = Color(0xFFB00020)
val MaterialErrorDark = Color(0xFFCF6679)

// Priority Tag Colors
val PriorityShouldDoBackground = Color(0xFFF3DDCB)
val PriorityNiceToDocBackground = Color(0xFF90CAF9)
val PriorityDelegateEliminateBackground = Color(0xFF616161)

val LightPrimary = Charcoal
val LightOnPrimary = PureWhite
val LightSecondary = DarkGray
val LightOnSecondary = PureWhite
val LightTertiary = MediumGray
val LightOnTertiary = PureBlack
val LightBackground = PureWhite
val LightOnBackground = PureBlack
val LightSurfaceVariant = OffWhite
val LightOnSurfaceVariant = PureBlack

val DarkPrimary = LightGray
val DarkOnPrimary = PureBlack
val DarkSecondary = MediumGray
val DarkOnSecondary = PureBlack
val DarkTertiary = DarkGray
val DarkOnTertiary = PureWhite
val DarkBackground = OffBlack
val DarkOnBackground = PureWhite
val DarkSurfaceVariant = Charcoal
val DarkOnSurfaceVariant = PureWhite