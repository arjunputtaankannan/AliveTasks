package com.example.alivetasks.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Centralized UI constants for AliveTasks.
 * Prevents magic numbers, hardcoded strings, and disjointed styling across screens.
 */
object UiConstants {
    // Task Status Constants
    object TaskStatus {
        const val NOT_STARTED = "Not started"
        const val IN_PROGRESS = "In progress"
        const val DONE = "Done"
    }

    // Task Priorities
    object Priority {
        const val HIGH = "High"
        const val MEDIUM = "Medium"
        const val LOW = "Low"
    }

    // Common Spacing & Dimensions
    object Spacing {
        val extraSmall = 4.dp
        val small = 8.dp
        val medium = 12.dp
        val large = 16.dp
        val extraLarge = 24.dp
        val screenPadding = 16.dp
    }

    // Common Element Sizes
    object Size {
        val iconSmall = 16.dp
        val iconMedium = 20.dp
        val iconLarge = 24.dp
        val actionButton = 42.dp
        val fabSize = 56.dp
    }

    // Semantic / Status Colors
    object SemanticColors {
        val Success = Color(0xFF10B981)
        val Warning = Color(0xFFF59E0B)
        val Danger = Color(0xFFEF4444)
        val Info = Color(0xFF3B82F6)
        val StreakFire = Color(0xFFFF6D00)
        val BacklogGray = Color(0xFF64748B)
    }

    // Date / Calendar Constants
    const val DATE_STRIP_DAYS = 42
    const val ISO_DATE_PATTERN = "yyyy-MM-dd"
}
