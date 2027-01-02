package com.example.alivetasks.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal enum class GlassBackground(
    val label: String,
    top: Color,
    val swatch: Color,
    lower: Color,
    bottom: Color,
    val surfaceTint: Color,
    val actionFill: Color,
    val dark: Boolean = true
) {
    OCEAN("Ocean", Color(0xff202d52), Color(0xff465976), Color(0xff355665), Color(0xff202939), Color(0xff101c30), Color(0xffb9d9fa)),
    SLATE("Slate", Color(0xff23272c), Color(0xff4b535b), Color(0xff394148), Color(0xff22262a), Color(0xff181c20), Color(0xffcedce8)),
    FOREST("Forest", Color(0xff1a2c28), Color(0xff3e564b), Color(0xff34473d), Color(0xff1e2c24), Color(0xff14231c), Color(0xffafe2c7)),
    DUNE("Dune", Color(0xff302720), Color(0xff5c4b3c), Color(0xff4c3d32), Color(0xff2b2420), Color(0xff261c15), Color(0xfff1d2ad)),
    PLUM("Plum", Color(0xff2b2330), Color(0xff574260), Color(0xff473751), Color(0xff29212f), Color(0xff211725), Color(0xffe2c9f4)),
    CLAY("Clay", Color(0xff352420), Color(0xff69483f), Color(0xff523831), Color(0xff2d211f), Color(0xff291b17), Color(0xfff6c5b1)),
    OLIVE("Olive", Color(0xff2b2c1f), Color(0xff55583d), Color(0xff444830), Color(0xff25281d), Color(0xff202217), Color(0xffdce5ab)),
    MIDNIGHT("Midnight", Color(0xff151922), Color(0xff313747), Color(0xff282d3b), Color(0xff181c25), Color(0xff141822), Color(0xffc0cbf4)),
    PORCELAIN("Porcelain", Color(0xffe9eff5), Color(0xffb8c9d8), Color(0xffdce7ef), Color(0xffa5b9cc), Color(0xffbdcddd), Color(0xff273f5c), dark = false),
    LINEN("Linen", Color(0xfff4ebdc), Color(0xffd5bea1), Color(0xffebdcc8), Color(0xffc2a88b), Color(0xffd8c3a9), Color(0xff563b24), dark = false),
    SEA_GLASS("Sea Glass", Color(0xffe6f3ed), Color(0xffa9cdc3), Color(0xffd2e9df), Color(0xff94bdb2), Color(0xffb5d6cc), Color(0xff134a41), dark = false);

    // Use a light accent on dark glass and a deep accent on light glass.
    val actionLabel = if (dark) Color(0xff111923) else Color.White

    private val colorStops = if (dark) {
        arrayOf(0f to top, .42f to swatch, .72f to lower, 1f to bottom)
    } else {
        arrayOf(0f to swatch, .29f to top, .53f to swatch, .64f to lower, 1f to bottom)
    }
    val brush = Brush.verticalGradient(*colorStops)

    fun alignedBrush(top: Float, height: Float): Brush =
        Brush.verticalGradient(*colorStops, startY = top, endY = top + height)

    fun ambientReflection(origin: Offset, size: Size): Brush {
        val light = if (dark) lerp(swatch, Color.White, .26f) else Color.White
        return Brush.radialGradient(
            0f to light.copy(alpha = if (dark) .42f else .50f),
            .50f to light.copy(alpha = if (dark) .17f else .19f),
            1f to light.copy(alpha = 0f),
            center = origin + Offset(size.width * .18f, size.height * .24f),
            radius = maxOf(size.width, size.height * .64f).coerceAtLeast(1f)
        )
    }

    companion object {
        fun fromKey(key: String?): GlassBackground = entries.firstOrNull { it.name == key } ?: OCEAN
    }
}
