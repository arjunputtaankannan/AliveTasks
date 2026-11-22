package com.example.alivetasks.ui.screens.projects

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.alivetasks.ui.screens.notes.NotesTokens

/** Matches the soft project-color glow and lets the shared background continue it behind the status bar. */
@Composable
internal fun ProjectAmbientBackground(
    accent: Color,
    content: @Composable BoxScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().background(NotesTokens.Background)) {
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = .20f), accent.copy(alpha = .07f), Color.Transparent),
                    center = Offset(size.width * .28f, -size.height * .04f),
                    radius = size.width * 1.2f
                )
            )
        })
        Box(Modifier.fillMaxSize(), content = content)
    }
}
