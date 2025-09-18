package com.example.alivetasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun getPriorityStyle(priorityName: String): Pair<Color, Color> {
    return when (priorityName) {
        "Must Do" -> Pair(Color(0xFFE57373), Color.Black)
        "Should Do" -> Pair(Color(0xFFF3DDCB), Color.Black)
        "Nice to Do" -> Pair(Color(0xFF90CAF9), Color.DarkGray)
        "Delegate" -> Pair(Color(0xFF616161), Color.White)
        "Eliminate" -> Pair(Color(0xFF616161), Color.White)
        else -> Pair(Color(0xFF616161), Color.White)
    }
}
