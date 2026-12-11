package com.example.alivetasks.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal enum class GlassBackground(
    val label: String,
    top: Color,
    val swatch: Color,
    lower: Color,
    bottom: Color,
    val surfaceTint: Color
) {
    OCEAN("Ocean", Color(0xff202d52), Color(0xff465976), Color(0xff355665), Color(0xff202939), Color(0xff101c30)),
    SLATE("Slate", Color(0xff23272c), Color(0xff4b535b), Color(0xff394148), Color(0xff22262a), Color(0xff181c20)),
    FOREST("Forest", Color(0xff1a2c28), Color(0xff3e564b), Color(0xff34473d), Color(0xff1e2c24), Color(0xff14231c)),
    DUNE("Dune", Color(0xff302720), Color(0xff5c4b3c), Color(0xff4c3d32), Color(0xff2b2420), Color(0xff261c15)),
    PLUM("Plum", Color(0xff2b2330), Color(0xff574260), Color(0xff473751), Color(0xff29212f), Color(0xff211725)),
    CLAY("Clay", Color(0xff352420), Color(0xff69483f), Color(0xff523831), Color(0xff2d211f), Color(0xff291b17)),
    OLIVE("Olive", Color(0xff2b2c1f), Color(0xff55583d), Color(0xff444830), Color(0xff25281d), Color(0xff202217));

    private val colorStops = arrayOf(0f to top, .42f to swatch, .72f to lower, 1f to bottom)
    val brush = Brush.verticalGradient(*colorStops)

    fun alignedBrush(top: Float, height: Float): Brush =
        Brush.verticalGradient(*colorStops, startY = top, endY = top + height)

    companion object {
        fun fromKey(key: String?): GlassBackground = entries.firstOrNull { it.name == key } ?: OCEAN
    }
}
