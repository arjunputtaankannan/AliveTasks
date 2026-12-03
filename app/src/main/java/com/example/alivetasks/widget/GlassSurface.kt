package com.example.alivetasks.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.min
import kotlin.math.pow

// Coordinates are in dp so the bevel has the same depth in the picker and on the launcher.
internal fun glassSurface(width: Int, height: Int, position: Float): Bitmap {
    val scale = 2f
    val bitmap = Bitmap.createBitmap(width * 2, height * 2, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(scale, scale)
    val w = width.toFloat()
    val h = height.toFloat()
    val radius = min(22f, min(w, h) / 2)
    val frost = (position / 2f).coerceIn(0f, 1f)
    val polish = (1f - frost).pow(1.8f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

    // A neutral translucent body lets the launcher supply the hue at each pixel.
    // A wallpaper-wide accent would follow the widget even when moved elsewhere.
    val opacity = (94 + 111 * frost).toInt()
    paint.color = Color.argb(opacity, 60, 60, 60)
    canvas.drawRoundRect(0f, 0f, w, h, radius, radius, paint)

    // Opposed reflections follow the rounded bevel and die out before reaching
    // the center. Rougher glass spreads a weaker reflection over a wider area.
    val depth = min(radius, 6f + 5f * frost)
    val steps = (depth * scale).toInt().coerceAtLeast(1)
    paint.color = Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = depth / steps
    for (i in 0 until steps) {
        val inset = (i + 0.5f) * paint.strokeWidth
        val distance = inset / depth
        val gloss = ((92f * polish + 16f) * (1f - distance).pow(3f)).toInt()
        val shade = ((36f * polish + 4f) * (1f - distance).pow(1.6f)).toInt()
        val light = Color.argb(gloss, 251, 251, 248)
        val dark = Color.argb(shade, 39, 45, 51)
        paint.shader = LinearGradient(0f, 0f, w, h,
            intArrayOf(light, Color.TRANSPARENT, dark, light),
            floatArrayOf(0f, 0.39f, 0.69f, 1f), Shader.TileMode.CLAMP)
        val r = (radius - inset).coerceAtLeast(0f)
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, r, r, paint)
    }
    return bitmap
}
