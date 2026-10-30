package com.example.alivetasks.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Super-clean, rounded outline icons matching modern iOS / Dribbble design aesthetics
 * (stroke width ~1.9dp - 2.2dp, smooth rounded caps & joins, friendly organic curves).
 */
object ModernIcons {

    /**
     * Modern Rounded Pentagon Home (exact match to icon #1 in reference photo!)
     */
    val RoundedHome: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Smooth pitched roof with rounded peak and base
                moveTo(12f, 3.2f)
                curveTo(12.6f, 3.2f, 13.2f, 3.5f, 13.6f, 3.9f)
                lineTo(20.4f, 10.3f)
                curveTo(20.8f, 10.7f, 21f, 11.3f, 21f, 12f)
                lineTo(21f, 18.2f)
                curveTo(21f, 19.8f, 19.8f, 21f, 18.2f, 21f)
                lineTo(5.8f, 21f)
                curveTo(4.2f, 21f, 3f, 19.8f, 3f, 18.2f)
                lineTo(3f, 12f)
                curveTo(3f, 11.3f, 3.2f, 10.7f, 3.6f, 10.3f)
                lineTo(10.4f, 3.9f)
                curveTo(10.8f, 3.5f, 11.4f, 3.2f, 12f, 3.2f)
                close()
            }
        }.build()
    }

    /**
     * Rounded Checklist / Tasks Icon with Checkmark
     */
    val RoundedTasks: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedTasks",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Rounded check badge / card
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 3.5f)
                lineTo(15.5f, 3.5f)
                curveTo(18.5f, 3.5f, 20.5f, 5.5f, 20.5f, 8.5f)
                lineTo(20.5f, 15.5f)
                curveTo(20.5f, 18.5f, 18.5f, 20.5f, 15.5f, 20.5f)
                lineTo(8.5f, 20.5f)
                curveTo(5.5f, 20.5f, 3.5f, 18.5f, 3.5f, 15.5f)
                lineTo(3.5f, 8.5f)
                curveTo(3.5f, 5.5f, 5.5f, 3.5f, 8.5f, 3.5f)
                close()
            }
            // Checkmark inside
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.2f, 12.2f)
                lineTo(10.8f, 14.8f)
                lineTo(15.8f, 9.2f)
            }
        }.build()
    }

    /**
     * Rounded Chat/Message Bubble with interior lines (matches icon #2 in reference photo!)
     */
    val RoundedChat: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedChat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 4f)
                lineTo(16.5f, 4f)
                curveTo(19.2f, 4f, 21f, 5.8f, 21f, 8.5f)
                lineTo(21f, 14f)
                curveTo(21f, 16.8f, 19.2f, 18.5f, 16.5f, 18.5f)
                lineTo(8.2f, 18.5f)
                curveTo(7.8f, 18.5f, 7.4f, 18.7f, 7.1f, 19.0f)
                lineTo(4.4f, 21.3f)
                curveTo(3.9f, 21.7f, 3.2f, 21.3f, 3.2f, 20.6f)
                lineTo(3.2f, 8.5f)
                curveTo(3.2f, 5.8f, 5.0f, 4f, 7.5f, 4f)
                close()
            }
            // 2 text lines inside bubble
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 10f); lineTo(16.2f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 13.8f); lineTo(13.2f, 13.8f)
            }
        }.build()
    }

    /**
     * Rounded Calendar Date Badge (matches the active "Tours" button in reference photo!)
     */
    val RoundedCalendar: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedCalendar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Calendar Body
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 4.5f)
                lineTo(16f, 4.5f)
                curveTo(18.8f, 4.5f, 20.5f, 6.2f, 20.5f, 9f)
                lineTo(20.5f, 16f)
                curveTo(20.5f, 18.8f, 18.8f, 20.5f, 16f, 20.5f)
                lineTo(8f, 20.5f)
                curveTo(5.2f, 20.5f, 3.5f, 18.8f, 3.5f, 16f)
                lineTo(3.5f, 9f)
                curveTo(3.5f, 6.2f, 5.2f, 4.5f, 8f, 4.5f)
                close()
            }
            // Binder loops on top
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 2.5f); lineTo(8f, 5.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(16f, 2.5f); lineTo(16f, 5.5f)
            }
            // Header divider line
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 9.8f); lineTo(20f, 9.8f)
            }
            // Mini schedule dots
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 13.5f); lineTo(8.1f, 13.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 13.5f); lineTo(12.1f, 13.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(16f, 13.5f); lineTo(16.1f, 13.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 17f); lineTo(8.1f, 17f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 17f); lineTo(12.1f, 17f)
            }
        }.build()
    }

    /**
     * Rounded Folder / Projects Hub
     */
    val RoundedFolder: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedFolder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f)
                curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
                lineTo(2f, 7f)
                curveTo(2f, 5.9f, 2.9f, 5f, 4f, 5f)
                lineTo(8.6f, 5f)
                curveTo(9.4f, 5f, 10.1f, 5.4f, 10.6f, 6.1f)
                lineTo(11.8f, 7.9f)
                curveTo(12.3f, 8.6f, 13f, 9f, 13.8f, 9f)
                lineTo(20f, 9f)
                curveTo(21.1f, 9f, 22f, 9.9f, 22f, 11f)
                lineTo(22f, 18f)
                curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
                close()
            }
        }.build()
    }

    /**
     * Rounded Note / Document with folded top corner
     */
    val RoundedNote: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedNote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3.5f)
                lineTo(6.5f, 3.5f)
                curveTo(4.8f, 3.5f, 3.5f, 4.8f, 3.5f, 6.5f)
                lineTo(3.5f, 17.5f)
                curveTo(3.5f, 19.2f, 4.8f, 20.5f, 6.5f, 20.5f)
                lineTo(17.5f, 20.5f)
                curveTo(19.2f, 20.5f, 20.5f, 19.2f, 20.5f, 17.5f)
                lineTo(20.5f, 10f)
                lineTo(14f, 3.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3.5f)
                lineTo(14f, 8.2f)
                curveTo(14f, 9.2f, 14.8f, 10f, 15.8f, 10f)
                lineTo(20.5f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 14f); lineTo(16.2f, 14f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 17.2f); lineTo(13f, 17.2f)
            }
        }.build()
    }

    /**
     * Modern 3 Horizontal Lines (Hamburger/More menu - matches icon #5 in reference photo!)
     */
    val RoundedMenu: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedMenu",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 7f); lineTo(19.5f, 7f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 12f); lineTo(19.5f, 12f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 17f); lineTo(19.5f, 17f)
            }
        }.build()
    }

    /**
     * Rounded Action Plus (+) for the floating Quick Add FAB
     */
    val RoundedPlus: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedPlus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5.5f); lineTo(12f, 18.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
            }
        }.build()
    }

    /**
     * Modern 4-Point Sparkle / AI Star (smart universal creation symbol)
     */
    val Sparkle: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sparkle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                curveTo(12f, 8.2f, 15.8f, 12f, 20.8f, 12f)
                curveTo(15.8f, 12f, 12f, 15.8f, 12f, 20.8f)
                curveTo(12f, 15.8f, 8.2f, 12f, 3.2f, 12f)
                curveTo(8.2f, 12f, 12f, 8.2f, 12f, 3.2f)
                close()
            }
        }.build()
    }

    /**
     * Modern Stylus / Pen Nib (Things 3 / Craft style task & thought creation)
     */
    val PenNib: ImageVector by lazy {
        ImageVector.Builder(
            name = "PenNib",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.8f, 3.8f)
                curveTo(18.6f, 3f, 19.9f, 3f, 20.7f, 3.8f)
                curveTo(21.5f, 4.6f, 21.5f, 5.9f, 20.7f, 6.7f)
                lineTo(8.5f, 18.9f)
                lineTo(3.8f, 20.2f)
                lineTo(5.1f, 15.5f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(14.8f, 6.8f); lineTo(17.7f, 9.7f)
            }
        }.build()
    }

    /**
     * Modern Quick Capture Bolt (Lightning action)
     */
    val Zap: ImageVector by lazy {
        ImageVector.Builder(
            name = "Zap",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 2.8f)
                lineTo(4.5f, 13f)
                lineTo(11.5f, 13f)
                lineTo(10.5f, 21.2f)
                lineTo(19.5f, 11f)
                lineTo(12.5f, 11f)
                close()
            }
        }.build()
    }

    /**
     * Sculpted 6-Point Starburst / Asterisk (Arc Browser / Raycast style)
     */
    val Asterisk: ImageVector by lazy {
        ImageVector.Builder(
            name = "Asterisk",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 4f); lineTo(12f, 20f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.07f, 8f); lineTo(18.93f, 16f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.07f, 16f); lineTo(18.93f, 8f)
            }
        }.build()
    }
}
