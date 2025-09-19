package com.example.alivetasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color // Keep this for Pair<Color, Color>
import com.example.alivetasks.ui.theme.*

@Composable
fun getPriorityStyle(priorityName: String): Pair<Color, Color> {
    return when (priorityName) {
        "Must Do" -> Pair(ErrorRed, PureBlack)
        "Should Do" -> Pair(PriorityShouldDoBackground, PureBlack)
        "Nice to Do" -> Pair(PriorityNiceToDocBackground, DarkGray)
        "Delegate" -> Pair(PriorityDelegateEliminateBackground, PureWhite)
        "Eliminate" -> Pair(PriorityDelegateEliminateBackground, PureWhite)
        else -> Pair(PriorityDelegateEliminateBackground, PureWhite) // Default case
    }
}
