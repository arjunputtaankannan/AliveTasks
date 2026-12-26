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

    /** Rounded key for Alive Secrets pairs. */
    val RoundedPair: ImageVector by lazy {
        ImageVector.Builder("RoundedPair", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12.2f, 11.8f)
                curveTo(11.3f, 13f, 9.9f, 13.7f, 8.4f, 13.7f)
                curveTo(5.7f, 13.7f, 3.5f, 11.5f, 3.5f, 8.8f)
                curveTo(3.5f, 6.1f, 5.7f, 4f, 8.4f, 4f)
                curveTo(11.1f, 4f, 13.3f, 6.1f, 13.3f, 8.8f)
                curveTo(13.3f, 9.8f, 12.9f, 10.9f, 12.2f, 11.8f)
                lineTo(20f, 19.6f)
                lineTo(17.2f, 19.6f)
                lineTo(17.2f, 17f)
                lineTo(14.6f, 17f)
                lineTo(14.6f, 14.4f)
            }
        }.build()
    }

    /** Rounded folder with a plus for creating a secrets group. */
    val RoundedGroup: ImageVector by lazy {
        ImageVector.Builder("RoundedGroup", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f)
                curveTo(3f, 5.9f, 3.9f, 5f, 5f, 5f)
                lineTo(9f, 5f)
                lineTo(11f, 7f)
                lineTo(19f, 7f)
                curveTo(20.1f, 7f, 21f, 7.9f, 21f, 9f)
                lineTo(21f, 17f)
                curveTo(21f, 18.1f, 20.1f, 19f, 19f, 19f)
                lineTo(5f, 19f)
                curveTo(3.9f, 19f, 3f, 18.1f, 3f, 17f)
                close()
                moveTo(9.5f, 13f)
                lineTo(14.5f, 13f)
                moveTo(12f, 10.5f)
                lineTo(12f, 15.5f)
            }
        }.build()
    }

    /** Rounded open book, drawn with the same quiet outlined weight as the app icons. */
    val RoundedBook: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedBook",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 6.8f)
                curveTo(9.8f, 4.9f, 6.7f, 4.5f, 3.8f, 5.5f)
                curveTo(3.3f, 5.7f, 3f, 6.2f, 3f, 6.7f)
                lineTo(3f, 18.1f)
                curveTo(3f, 18.9f, 3.8f, 19.5f, 4.6f, 19.2f)
                curveTo(7.2f, 18.3f, 10f, 18.7f, 12f, 20.5f)
                curveTo(14f, 18.7f, 16.8f, 18.3f, 19.4f, 19.2f)
                curveTo(20.2f, 19.5f, 21f, 18.9f, 21f, 18.1f)
                lineTo(21f, 6.7f)
                curveTo(21f, 6.2f, 20.7f, 5.7f, 20.2f, 5.5f)
                curveTo(17.3f, 4.5f, 14.2f, 4.9f, 12f, 6.8f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 6.8f)
                lineTo(12f, 20.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 9f); curveTo(7.7f, 8.7f, 9.2f, 9f, 10.3f, 9.7f)
                moveTo(6f, 12f); curveTo(7.7f, 11.7f, 9.2f, 12f, 10.3f, 12.7f)
                moveTo(14f, 9.7f); curveTo(15.3f, 9f, 16.7f, 8.7f, 18f, 9f)
                moveTo(14f, 12.7f); curveTo(15.3f, 12f, 16.7f, 11.7f, 18f, 12f)
            }
        }.build()
    }

    /** Pair of expressive opening quotation marks, matched to the rounded task icons. */
    val RoundedQuote: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedQuote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 7f)
                curveTo(6.4f, 8.6f, 5f, 10.7f, 5f, 13.4f)
                lineTo(5f, 15.5f)
                curveTo(5f, 16.5f, 5.5f, 17f, 6.5f, 17f)
                lineTo(8.5f, 17f)
                curveTo(9.5f, 17f, 10f, 16.5f, 10f, 15.5f)
                lineTo(10f, 13.5f)
                curveTo(10f, 12.5f, 9.5f, 12f, 8.5f, 12f)
                lineTo(5.2f, 12f)
                moveTo(18.5f, 7f)
                curveTo(15.4f, 8.6f, 14f, 10.7f, 14f, 13.4f)
                lineTo(14f, 15.5f)
                curveTo(14f, 16.5f, 14.5f, 17f, 15.5f, 17f)
                lineTo(17.5f, 17f)
                curveTo(18.5f, 17f, 19f, 16.5f, 19f, 15.5f)
                lineTo(19f, 13.5f)
                curveTo(19f, 12.5f, 18.5f, 12f, 17.5f, 12f)
                lineTo(14.2f, 12f)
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

    /** Two-star sparkle mark used by the shared bottom dock assistant button. */
    val Sparkles: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sparkles",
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
                moveTo(9.5f, 3.5f)
                curveTo(10.2f, 8.4f, 11.6f, 9.8f, 16.5f, 10.5f)
                curveTo(11.6f, 11.2f, 10.2f, 12.6f, 9.5f, 17.5f)
                curveTo(8.8f, 12.6f, 7.4f, 11.2f, 2.5f, 10.5f)
                curveTo(7.4f, 9.8f, 8.8f, 8.4f, 9.5f, 3.5f)
                close()
                moveTo(19f, 14f)
                curveTo(19.4f, 16.5f, 20.2f, 17.3f, 22.5f, 17.7f)
                curveTo(20.2f, 18.1f, 19.4f, 18.9f, 19f, 21.5f)
                curveTo(18.6f, 18.9f, 17.8f, 18.1f, 15.5f, 17.7f)
                curveTo(17.8f, 17.3f, 18.6f, 16.5f, 19f, 14f)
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
     * Modern Rounded Settings / Gear Icon
     */
    /**
     * Modern Rounded Settings / Gear Icon (Mathematically symmetric 8-tooth gear)
     */
    val RoundedSettings: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedSettings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Central inner circle opening
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                close()
            }
            // Symmetrical 8-lobe gear teeth with smooth rounded joints
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.66f, 10.64f)
                lineTo(21.02f, 10.17f)
                lineTo(21.02f, 13.83f)
                lineTo(18.66f, 13.36f)
                lineTo(17.67f, 15.75f)
                lineTo(19.67f, 17.08f)
                lineTo(17.08f, 19.67f)
                lineTo(15.75f, 17.67f)
                lineTo(13.36f, 18.66f)
                lineTo(13.83f, 21.02f)
                lineTo(10.17f, 21.02f)
                lineTo(10.64f, 18.66f)
                lineTo(8.25f, 17.67f)
                lineTo(6.92f, 19.67f)
                lineTo(4.33f, 17.08f)
                lineTo(6.33f, 15.75f)
                lineTo(5.34f, 13.36f)
                lineTo(2.98f, 13.83f)
                lineTo(2.98f, 10.17f)
                lineTo(5.34f, 10.64f)
                lineTo(6.33f, 8.25f)
                lineTo(4.33f, 6.92f)
                lineTo(6.92f, 4.33f)
                lineTo(8.25f, 6.33f)
                lineTo(10.64f, 5.34f)
                lineTo(10.17f, 2.98f)
                lineTo(13.83f, 2.98f)
                lineTo(13.36f, 5.34f)
                lineTo(15.75f, 6.33f)
                lineTo(17.08f, 4.33f)
                lineTo(19.67f, 6.92f)
                lineTo(17.67f, 8.25f)
                close()
            }
        }.build()
    }

    /**
     * Precision Focus Target (concentric bullseye + crosshair ticks for Focus Mode)
     */
    val FocusTarget: ImageVector by lazy {
        ImageVector.Builder(
            name = "FocusTarget",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer targeting circle
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.8f)
                curveTo(16.53f, 3.8f, 20.2f, 7.47f, 20.2f, 12f)
                curveTo(20.2f, 16.53f, 16.53f, 20.2f, 12f, 20.2f)
                curveTo(7.47f, 20.2f, 3.8f, 16.53f, 3.8f, 12f)
                curveTo(3.8f, 7.47f, 7.47f, 3.8f, 12f, 3.8f)
                close()
            }
            // Center bullseye focus target
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 0.5f
            ) {
                moveTo(12f, 9.8f)
                curveTo(13.21f, 9.8f, 14.2f, 10.79f, 14.2f, 12f)
                curveTo(14.2f, 13.21f, 13.21f, 14.2f, 12f, 14.2f)
                curveTo(10.79f, 14.2f, 9.8f, 13.21f, 9.8f, 12f)
                curveTo(9.8f, 10.79f, 10.79f, 9.8f, 12f, 9.8f)
                close()
            }
            // Precision crosshair tick marks
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 1.8f); lineTo(12f, 3.5f)
                moveTo(12f, 20.5f); lineTo(12f, 22.2f)
                moveTo(1.8f, 12f); lineTo(3.5f, 12f)
                moveTo(20.5f, 12f); lineTo(22.2f, 12f)
            }
        }.build()
    }

    /**
     * Modern Rounded Fire / Flame Icon (Habit streak)
     */
    val RoundedFlame: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedFlame",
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
                moveTo(12f, 2.5f)
                curveTo(12f, 2.5f, 7f, 7.5f, 7f, 13.5f)
                curveTo(7f, 16.3f, 9.2f, 18.5f, 12f, 18.5f)
                curveTo(14.8f, 18.5f, 17f, 16.3f, 17f, 13.5f)
                curveTo(17f, 11f, 15.5f, 9f, 15.5f, 9f)
                curveTo(15.5f, 9f, 15f, 11.5f, 13.5f, 12.5f)
                curveTo(12f, 13.5f, 11f, 12.5f, 11f, 11f)
                curveTo(11f, 8.5f, 12.5f, 6f, 12f, 2.5f)
                close()
            }
        }.build()
    }

    /**
     * Modern Forward Chevron
     */
    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronRight",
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
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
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

    /**
     * Modern Rounded Back Arrow
     */
    val ArrowLeft: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowLeft",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }.build()
    }

    /**
     * Modern Rounded Padlock (AES Encrypted Vault)
     */
    val Lock: ImageVector by lazy {
        ImageVector.Builder(
            name = "Lock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Shackle
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 10f)
                lineTo(7.5f, 7f)
                curveTo(7.5f, 4.5f, 9.5f, 2.5f, 12f, 2.5f)
                curveTo(14.5f, 2.5f, 16.5f, 4.5f, 16.5f, 7f)
                lineTo(16.5f, 10f)
            }
            // Lock Body
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 10f)
                lineTo(17.5f, 10f)
                curveTo(19f, 10f, 20f, 11f, 20f, 12.5f)
                lineTo(20f, 18.5f)
                curveTo(20f, 20f, 19f, 21f, 17.5f, 21f)
                lineTo(6.5f, 21f)
                curveTo(5f, 21f, 4f, 20f, 4f, 18.5f)
                lineTo(4f, 12.5f)
                curveTo(4f, 11f, 5f, 10f, 6.5f, 10f)
                close()
            }
            // Keyhole
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 14f); lineTo(12f, 17f)
            }
        }.build()
    }

    /**
     * Modern Rounded Open Padlock
     */
    val LockOpen: ImageVector by lazy {
        ImageVector.Builder(
            name = "LockOpen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Open Shackle
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 10f)
                lineTo(7.5f, 6.5f)
                curveTo(7.5f, 4f, 9.5f, 2f, 12f, 2f)
                curveTo(14.5f, 2f, 16.5f, 4f, 16.5f, 6.5f)
                lineTo(16.5f, 7.5f)
            }
            // Lock Body
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 10f)
                lineTo(17.5f, 10f)
                curveTo(19f, 10f, 20f, 11f, 20f, 12.5f)
                lineTo(20f, 18.5f)
                curveTo(20f, 20f, 19f, 21f, 17.5f, 21f)
                lineTo(6.5f, 21f)
                curveTo(5f, 21f, 4f, 20f, 4f, 18.5f)
                lineTo(4f, 12.5f)
                curveTo(4f, 11f, 5f, 10f, 6.5f, 10f)
                close()
            }
            // Keyhole
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 14f); lineTo(12f, 17f)
            }
        }.build()
    }

    /**
     * Modern Speaker Audio Wave (for Note TTS Voice reader)
     */
    val Speaker: ImageVector by lazy {
        ImageVector.Builder(
            name = "Speaker",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Speaker cone
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9f)
                lineTo(8f, 9f)
                lineTo(13.5f, 4.5f)
                lineTo(13.5f, 19.5f)
                lineTo(8f, 15f)
                lineTo(4f, 15f)
                close()
            }
            // Sound wave 1
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(17f, 9f)
                curveTo(18.2f, 10.2f, 18.2f, 13.8f, 17f, 15f)
            }
            // Sound wave 2
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(20f, 6.5f)
                curveTo(22f, 8.5f, 22f, 15.5f, 20f, 17.5f)
            }
        }.build()
    }

    /**
     * Modern Trash / Delete Icon (Refined minimalist design with crisp geometry)
     */
    val Trash: ImageVector by lazy {
        ImageVector.Builder(
            name = "Trash",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Top lid bar
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
            }
            // Lid handle
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 6.5f)
                lineTo(9.5f, 4.2f)
                curveTo(9.5f, 3.8f, 9.8f, 3.5f, 10.2f, 3.5f)
                lineTo(13.8f, 3.5f)
                curveTo(14.2f, 3.5f, 14.5f, 3.8f, 14.5f, 4.2f)
                lineTo(14.5f, 6.5f)
            }
            // Can outline
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 6.5f)
                lineTo(7.4f, 18.2f)
                curveTo(7.5f, 19.5f, 8.6f, 20.5f, 9.9f, 20.5f)
                lineTo(14.1f, 20.5f)
                curveTo(15.4f, 20.5f, 16.5f, 19.5f, 16.6f, 18.2f)
                lineTo(17.5f, 6.5f)
            }
            // Inner ribs
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(10.2f, 10.2f); lineTo(10.2f, 16.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(13.8f, 10.2f); lineTo(13.8f, 16.5f)
            }
        }.build()
    }

    /**
     * Modern Restore / Undo Counter-Clockwise Arrow Icon
     */
    val Restore: ImageVector by lazy {
        ImageVector.Builder(
            name = "Restore",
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
                moveTo(4f, 12f)
                curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
                curveTo(16.4f, 4f, 20f, 7.6f, 20f, 12f)
                curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(9.5f, 20f, 7.3f, 18.8f, 5.8f, 17f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                lineTo(4f, 12f)
                lineTo(9f, 12f)
            }
        }.build()
    }

    /**
     * Modern Share Icon (Upward arrow leaving curved tray)
     */
    val Share: ImageVector by lazy {
        ImageVector.Builder(
            name = "Share",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 13f)
                lineTo(4f, 18f)
                curveTo(4f, 19.5f, 5.2f, 20.5f, 6.7f, 20.5f)
                lineTo(17.3f, 20.5f)
                curveTo(18.8f, 20.5f, 20f, 19.5f, 20f, 18f)
                lineTo(20f, 13f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); lineTo(12f, 15f)
                moveTo(7.5f, 8f); lineTo(12f, 3.5f); lineTo(16.5f, 8f)
            }
        }.build()
    }

    /**
     * Modern Copy Icon (Rounded duplicated cards)
     */
    val Copy: ImageVector by lazy {
        ImageVector.Builder(
            name = "Copy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 4f)
                lineTo(17f, 4f)
                curveTo(18.5f, 4f, 19.5f, 5f, 19.5f, 6.5f)
                lineTo(19.5f, 15f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 8f)
                lineTo(14.5f, 8f)
                curveTo(16f, 8f, 17f, 9f, 17f, 10.5f)
                lineTo(17f, 19.5f)
                curveTo(17f, 21f, 16f, 22f, 14.5f, 22f)
                lineTo(5.5f, 22f)
                curveTo(4f, 22f, 3f, 21f, 3f, 19.5f)
                lineTo(3f, 10.5f)
                curveTo(3f, 9f, 4f, 8f, 5.5f, 8f)
                close()
            }
        }.build()
    }

    /**
     * Modern Clock Icon (Circle with hour & minute hand)
     */
    val Clock: ImageVector by lazy {
        ImageVector.Builder(
            name = "Clock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
                curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
                curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
                curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 7.5f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }.build()
    }

    /**
     * Chevron Left (<)
     */
    val ChevronLeft: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronLeft",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 5.5f)
                lineTo(8.5f, 12f)
                lineTo(15f, 18.5f)
            }
        }.build()
    }

    /**
     * Rounded Repeat / Reschedule Icon
     */
    val RoundedRepeat: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedRepeat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 4f)
                lineTo(20f, 7f)
                lineTo(17f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 11f)
                curveTo(4f, 8.8f, 5.8f, 7f, 8f, 7f)
                lineTo(20f, 7f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 20f)
                lineTo(4f, 17f)
                lineTo(7f, 14f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 13f)
                curveTo(20f, 15.2f, 18.2f, 17f, 16f, 17f)
                lineTo(4f, 17f)
            }
        }.build()
    }

    /**
     * Modern Bell (Notification alert)
     */
    val Bell: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 8f)
                curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f)
                curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f)
                curveTo(6f, 15f, 3.5f, 17f, 3.5f, 17f)
                lineTo(20.5f, 17f)
                curveTo(20.5f, 17f, 18f, 15f, 18f, 8f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10.3f, 20f)
                curveTo(10.7f, 20.9f, 11.5f, 21.5f, 12.5f, 21.5f)
                curveTo(13.5f, 21.5f, 14.3f, 20.9f, 14.7f, 20f)
            }
        }.build()
    }

    /**
     * Modern Phone (Receiver)
     */
    val Phone: ImageVector by lazy {
        ImageVector.Builder(
            name = "Phone",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 4f)
                curveTo(5f, 3.5f, 5.5f, 3f, 6f, 3f)
                lineTo(8.5f, 3f)
                curveTo(9f, 3f, 9.4f, 3.4f, 9.5f, 3.9f)
                lineTo(10.2f, 6.7f)
                curveTo(10.3f, 7.2f, 10.1f, 7.7f, 9.7f, 8f)
                lineTo(8.4f, 9f)
                curveTo(9.5f, 11.4f, 11.6f, 13.5f, 14f, 14.6f)
                lineTo(15f, 13.3f)
                curveTo(15.3f, 12.9f, 15.8f, 12.7f, 16.3f, 12.8f)
                lineTo(19.1f, 13.5f)
                curveTo(19.6f, 13.6f, 20f, 14f, 20f, 14.5f)
                lineTo(20f, 17f)
                curveTo(20f, 17.6f, 19.5f, 18.1f, 18.9f, 18f)
                curveTo(11.2f, 17.5f, 5.5f, 11.8f, 5f, 4.1f)
                curveTo(4.9f, 3.5f, 5f, 4f, 5f, 4f)
                close()
            }
        }.build()
    }

    /**
     * Pushpin / Bookmark Pin
     */
    val Pin: ImageVector by lazy {
        ImageVector.Builder(
            name = "Pin",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 3f)
                lineTo(21f, 8f)
                moveTo(14.5f, 4.5f)
                lineTo(9.5f, 9.5f)
                lineTo(5f, 11f)
                lineTo(13f, 19f)
                lineTo(14.5f, 14.5f)
                lineTo(19.5f, 9.5f)
                moveTo(8f, 16f)
                lineTo(3f, 21f)
            }
        }.build()
    }

    /**
     * Modern Magnifying Glass / Search
     */
    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "Search",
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
                moveTo(18f, 11f)
                curveTo(18f, 14.866f, 14.866f, 18f, 11f, 18f)
                curveTo(7.134f, 18f, 4f, 14.866f, 4f, 11f)
                curveTo(4f, 7.134f, 7.134f, 4f, 11f, 4f)
                curveTo(14.866f, 4f, 18f, 7.134f, 18f, 11f)
                close()
                moveTo(16f, 16f)
                lineTo(21f, 21f)
            }
        }.build()
    }

    /**
     * Modern Cross / Dismiss
     */
    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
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
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    /**
     * Convenience alias for calendar icon
     */
    val Calendar: ImageVector get() = RoundedCalendar
}
