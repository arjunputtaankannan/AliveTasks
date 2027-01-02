package com.example.alivetasks.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.alivetasks.ui.theme.GlassBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassLayerTest {
    @Test
    fun glassProgressUsesDistinctOpaqueGreensAtHalfwayOnBothBackgrounds() {
        for (dark in listOf(false, true)) {
            val early = glassProgressGreen(.49f, dark)
            val middle = glassProgressGreen(.5f, dark)
            assertEquals(middle, glassProgressGreen(.99f, dark))
            assertTrue(middle.luminance() < early.luminance())
            assertEquals(1f, early.alpha, 0f)
            assertEquals(1f, middle.alpha, 0f)
        }
    }

    @Test
    fun presetActionsStandOutFromGlassAndKeepLabelsReadable() {
        fun contrast(a: Color, b: Color): Float {
            val first = a.luminance() + .05f
            val second = b.luminance() + .05f
            return maxOf(first, second) / minOf(first, second)
        }
        for (preset in GlassBackground.entries) {
            val tint = preset.actionFill.copy(alpha = GlassActionOpacity)
            val face = tint.compositeOver(preset.swatch)
            assertTrue(preset.label, contrast(face, preset.swatch) >= 3f)
            for (backdrop in listOf(Color.Black, Color.White)) {
                assertTrue(preset.label, contrast(preset.actionLabel, tint.compositeOver(backdrop)) >= 4.5f)
            }
        }
    }

    @Test
    fun finishesChangeFrostReflectionAndWallpaperSampling() {
        val layers = GlassFinish.entries.map { GlassLayer(it.ordinal.toFloat(), .5f) }
        layers.zipWithNext().forEach { (clearer, softer) ->
            assertTrue(clearer.frost < softer.frost)
            assertTrue(clearer.polish > softer.polish)
            assertTrue(clearer.sampleOpacity < softer.sampleOpacity)
        }
        layers.forEachIndexed { index, layer ->
            assertEquals(GlassFinish.entries[index].frostOpacity * .5f, layer.sampleOpacity, .0001f)
        }
    }

    @Test
    fun sliderPositionsInterpolateBetweenAdjacentFinishes() {
        val layer = GlassLayer(1.5f, .4f)
        val midpoint = (GlassFinish.NATURAL.frostOpacity + GlassFinish.SOFT.frostOpacity) / 2f
        assertEquals(midpoint * .4f, layer.sampleOpacity, .0001f)
        assertEquals(.75f, layer.frost, .0001f)
    }

    @Test
    fun zeroPopupOpacitySuppressesPhotoWithoutLosingTheFinish() {
        val popup = GlassLayer(2f, 0f)
        assertEquals(0f, popup.sampleOpacity, 0f)
        assertEquals(1f, popup.frost, 0f)
        assertEquals(0f, popup.polish, 0f)
    }
}
