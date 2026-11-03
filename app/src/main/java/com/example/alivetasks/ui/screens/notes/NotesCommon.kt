package com.example.alivetasks.ui.screens.notes

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class NoteFilterType {
    ALL, PINNED, VAULT, RECENT, PROJECT
}

data class NoteCapsuleItem(
    val id: String,
    val title: String,
    val count: Int,
    val subLabel: String,
    val icon: ImageVector,
    val type: NoteFilterType,
    val projectId: String? = null
)

fun Modifier.simpleVerticalScrollbar(
    state: LazyListState,
    width: Dp = 3.5.dp,
    color: Color
): Modifier = this.drawWithContent {
    drawContent()
    val firstVisible = state.layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
    val totalItems = state.layoutInfo.totalItemsCount
    val visibleItems = state.layoutInfo.visibleItemsInfo.size
    if (totalItems > 0 && visibleItems < totalItems) {
        val viewHeight = this.size.height
        val barHeight = (viewHeight * visibleItems / totalItems).coerceAtLeast(24.dp.toPx())
        val maxScrollableItems = (totalItems - visibleItems).coerceAtLeast(1)
        val scrollProgress = (firstVisible.toFloat() / maxScrollableItems).coerceIn(0f, 1f)
        val barOffsetY = (viewHeight - barHeight) * scrollProgress
        drawRoundRect(
            color = color,
            topLeft = Offset(this.size.width - width.toPx() - 2.dp.toPx(), barOffsetY),
            size = Size(width.toPx(), barHeight),
            cornerRadius = CornerRadius(width.toPx() / 2, width.toPx() / 2)
        )
    }
}

fun Modifier.dashedBorder(
    width: Dp,
    color: Color,
    cornerRadius: Dp,
    dashLength: Dp = 7.dp,
    gapLength: Dp = 5.dp
): Modifier = this.drawBehind {
    val stroke = Stroke(
        width = width.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(dashLength.toPx(), gapLength.toPx()), 0f
        )
    )
    drawRoundRect(
        color = color,
        style = stroke,
        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    )
}
