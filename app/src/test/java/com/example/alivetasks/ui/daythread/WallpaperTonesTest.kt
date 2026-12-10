package com.example.alivetasks.ui.daythread

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperTonesTest {
    @Test fun brightEdgesOutsidePortraitCropAreIgnored() {
        val tones = sampleWallpaper(400, 200, .5f) { x, _ ->
            if (x in 150 until 250) 0xff000000.toInt() else -1
        }
        assertEquals(0f, tones.mean, .001f)
        assertEquals(0f, tones.spread, .001f)
    }

    @Test fun transparentPixelsUseTheBackdropBrightness() {
        val tones = sampleWallpaper(1, 1, 1f) { _, _ -> 0x00ffffff }
        assertEquals(.26f, tones.mean, .001f)
    }

    @Test fun mixedWallpaperGetsMoreContrastProtection() {
        val tones = sampleWallpaper(120, 120, 1f) { _, y ->
            if (y < 60) -1 else 0xff000000.toInt()
        }
        assertEquals(.5f, tones.mean, .001f)
        assertEquals(1f, tones.spread, .001f)
    }
}
