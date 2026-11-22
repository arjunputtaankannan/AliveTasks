package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.theme.AppColors

/** Shared dark palette for task, calendar, and task-edit surfaces. */
internal object TaskUiPalette {
    val colors = AppColors(
        isDark = true,
        screenBackground = NotesTokens.Background,
        cardBackground = NotesTokens.SurfaceRaised,
        cardSurfaceSubtle = NotesTokens.SurfaceHigh,
        cardBorder = BorderStroke(1.dp, NotesTokens.Hairline),
        textPrimary = NotesTokens.TextPrimary,
        textSecondary = NotesTokens.TextSecondary,
        textMuted = NotesTokens.TextTertiary,
        circleButtonBackground = NotesTokens.SurfaceHigh,
        circleButtonBorder = BorderStroke(1.dp, NotesTokens.Hairline),
        circleButtonTint = NotesTokens.TextSecondary,
        actionPillBackground = NotesTokens.AccentBlue,
        actionPillContent = NotesTokens.Background,
        actionPillMutedContent = NotesTokens.Background.copy(alpha = .72f),
        actionPillSubtleBadgeBg = NotesTokens.AccentBlue.copy(alpha = .14f),
        actionPillSubtleBadgeText = NotesTokens.AccentBlue,
        secondaryPillBackground = NotesTokens.SurfaceHigh,
        secondaryPillBorder = BorderStroke(1.dp, NotesTokens.Hairline),
        secondaryPillText = NotesTokens.TextPrimary,
        secondaryPillTextMuted = NotesTokens.TextSecondary,
        dashedBorderColor = NotesTokens.TextFaint,
        dividerColor = NotesTokens.Hairline
    )
}
