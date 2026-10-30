package com.example.alivetasks.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Modern, linear-style vector icons with precise geometric strokes (24x24 dp viewBox).
 * Inspired by Linear, Things 3, and Lucide.
 */
object ModernIcons {

    /** Modern Layout Grid (Home / Overview) */
    val LayoutGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "LayoutGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Top-left
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 3f)
                lineTo(9f, 3f)
                curveTo(9.55f, 3f, 10f, 3.45f, 10f, 4f)
                lineTo(10f, 9f)
                curveTo(10f, 9.55f, 9.55f, 10f, 9f, 10f)
                lineTo(4f, 10f)
                curveTo(3.45f, 10f, 3f, 9.55f, 3f, 9f)
                lineTo(3f, 4f)
                curveTo(3f, 3.45f, 3.45f, 3f, 4f, 3f)
                close()
            }
            // Top-right
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 3f)
                lineTo(20f, 3f)
                curveTo(20.55f, 3f, 21f, 3.45f, 21f, 4f)
                lineTo(21f, 9f)
                curveTo(21f, 9.55f, 20.55f, 10f, 20f, 10f)
                lineTo(15f, 10f)
                curveTo(14.45f, 10f, 14f, 9.55f, 14f, 9f)
                lineTo(14f, 4f)
                curveTo(14f, 3.45f, 14.45f, 3f, 15f, 3f)
                close()
            }
            // Bottom-right
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 14f)
                lineTo(20f, 14f)
                curveTo(20.55f, 14f, 21f, 14.45f, 21f, 15f)
                lineTo(21f, 20f)
                curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
                lineTo(15f, 21f)
                curveTo(14.45f, 21f, 14f, 20.55f, 14f, 20f)
                lineTo(14f, 15f)
                curveTo(14f, 14.45f, 14.45f, 14f, 15f, 14f)
                close()
            }
            // Bottom-left
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 14f)
                lineTo(9f, 14f)
                curveTo(9.55f, 14f, 10f, 14.45f, 10f, 15f)
                lineTo(10f, 20f)
                curveTo(10f, 20.55f, 9.55f, 21f, 9f, 21f)
                lineTo(4f, 21f)
                curveTo(3.45f, 21f, 3f, 20.55f, 3f, 20f)
                lineTo(3f, 15f)
                curveTo(3f, 14.45f, 3.45f, 14f, 4f, 14f)
                close()
            }
        }.build()
    }

    /** Double Checkmark (Completed Todos / Productive Tasks) */
    val CheckCheck: ImageVector by lazy {
        ImageVector.Builder(
            name = "CheckCheck",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 6f)
                lineTo(7f, 17f)
                lineTo(2f, 12f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 10f)
                lineTo(14.5f, 17.5f)
                lineTo(13f, 16f)
            }
        }.build()
    }

    /** Modern Layers Stack (Projects / Hub) */
    val Layers: ImageVector by lazy {
        ImageVector.Builder(
            name = "Layers",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Top diamond
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.83f, 2.18f)
                curveTo(12.31f, 1.94f, 11.69f, 1.94f, 11.17f, 2.18f)
                lineTo(2.6f, 6.08f)
                curveTo(2.23f, 6.25f, 2.23f, 6.75f, 2.6f, 6.92f)
                lineTo(11.17f, 10.82f)
                curveTo(11.69f, 11.06f, 12.31f, 11.06f, 12.83f, 10.82f)
                lineTo(21.4f, 6.92f)
                curveTo(21.77f, 6.75f, 21.77f, 6.25f, 21.4f, 6.08f)
                close()
            }
            // Middle layer curve
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                curveTo(2.2f, 12.37f, 2.37f, 12.7f, 2.58f, 12.91f)
                lineTo(11.18f, 16.82f)
                curveTo(11.69f, 17.06f, 12.31f, 17.06f, 12.83f, 16.82f)
                lineTo(21.41f, 12.92f)
                curveTo(21.62f, 12.71f, 21.8f, 12.38f, 22f, 12f)
            }
            // Bottom layer curve
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 17f)
                curveTo(2.2f, 17.37f, 2.37f, 17.7f, 2.58f, 17.91f)
                lineTo(11.18f, 21.82f)
                curveTo(11.69f, 22.06f, 12.31f, 22.06f, 12.83f, 21.82f)
                lineTo(21.41f, 17.92f)
                curveTo(21.62f, 17.71f, 21.8f, 17.38f, 22f, 17f)
            }
        }.build()
    }

    /** Linear Notebook with Pen (Notes / Brain Vault) */
    val NotebookPen: ImageVector by lazy {
        ImageVector.Builder(
            name = "NotebookPen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Notebook body
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.4f, 2f)
                lineTo(6f, 2f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                lineTo(4f, 20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                lineTo(18f, 22f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                lineTo(20f, 12.6f)
            }
            // Spine rings
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(2f, 6f); lineTo(5f, 6f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(2f, 10f); lineTo(5f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(2f, 14f); lineTo(5f, 14f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(2f, 18f); lineTo(5f, 18f)
            }
            // Pen angled
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21.38f, 5.63f)
                curveTo(22.2f, 4.81f, 22.2f, 3.47f, 21.38f, 2.64f)
                curveTo(20.55f, 1.82f, 19.21f, 1.82f, 18.39f, 2.64f)
                lineTo(13.38f, 7.65f)
                lineTo(12.54f, 10.52f)
                lineTo(15.41f, 9.68f)
                close()
            }
        }.build()
    }
}
