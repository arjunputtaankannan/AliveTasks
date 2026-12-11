package com.example.alivetasks.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.example.alivetasks.R
import kotlin.math.min
import kotlin.math.pow

internal fun glassFrost(position: Float): Float = (position / 2f).coerceIn(0f, 1f)
internal fun glassPolish(frost: Float): Float = (1f - frost).pow(1.8f)

// Coordinates are in dp so the bevel has the same depth in the picker and on the launcher.
internal fun glassSurface(context: Context, width: Int, height: Int, position: Float, whiteShade: Boolean, forLauncher: Boolean = false, cornerOverrideDp: Float? = null, balanceReflection: Boolean = false, shortcutRim: Boolean = false): Bitmap {
    val scale = 2
    val bitmap = Bitmap.createBitmap(width * scale, height * scale, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(scale.toFloat(), scale.toFloat())
    val w = width.toFloat()
    val h = height.toFloat()
    val cornerDp = cornerOverrideDp ?: context.resources.getDimension(R.dimen.widget_card_corner_radius) /
        context.resources.displayMetrics.density
    // The launcher view clips the silhouette at device resolution. Keep the
    // bitmap edge just outside that clip so its scaled pixels stay hidden.
    val bitmapCornerDp = if (forLauncher) cornerDp - 4f else cornerDp
    val radius = min(bitmapCornerDp, min(w, h) / 2)
    val frost = glassFrost(position)
    val polish = glassPolish(frost)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

    // A neutral translucent body lets the launcher supply the hue at each pixel.
    // A wallpaper-wide accent would follow the widget even when moved elsewhere.
    if (whiteShade) {
        // Keep the face transmissive. A broad softbox reflection is strongest
        // on the lit side, with a second, weaker reflection across the bevel.
        val softness = (position - 1f).coerceIn(-1f, 1f)
        val transmissionAlpha = (126f + 30f * softness).toInt()
        val glintAlpha = (55f - 31f * softness).toInt()
        fun white(alpha: Int) = Color.argb(alpha, 255, 255, 255)
        paint.shader = LinearGradient(0f, 0f, w * 0.78f, h,
            intArrayOf(white(transmissionAlpha + glintAlpha), white(transmissionAlpha),
                white(transmissionAlpha + glintAlpha / 2), white(transmissionAlpha)),
            floatArrayOf(0f, 0.38f, 0.70f, 1f), Shader.TileMode.CLAMP)
    } else {
        paint.color = Color.argb((94 + 111 * frost).toInt(), 60, 60, 60)
    }
    canvas.drawRoundRect(0f, 0f, w, h, radius, radius, paint)

    // Opposed reflections follow the rounded bevel and die out before reaching
    // the center. Rougher glass spreads a weaker reflection over a wider area.
    val depth = min(radius, if (shortcutRim) 2f else 6f + 5f * frost)
    val steps = (depth * scale).toInt().coerceAtLeast(1)
    paint.color = Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = depth / steps
    val peakLight = if (whiteShade) 156f - 64f * frost else 92f * polish + 16f
    val peakShadow = if (whiteShade) 88f - 32f * frost else 36f * polish + 4f
    // Give each axis equal influence on wide, short controls so the
    // reflection concentrates at opposite corners instead of both short ends.
    val diagonalFactor = 2f * w * h / (w * w + h * h)
    val reflectionX = if (balanceReflection) h * diagonalFactor else w
    val reflectionY = if (balanceReflection) w * diagonalFactor else h
    for (i in 0 until steps) {
        val inset = (i + 0.5f) * paint.strokeWidth
        val distance = inset / depth
        val gloss = (peakLight * (1f - distance).pow(3f)).toInt()
        val shade = (peakShadow * (1f - distance).pow(1.6f)).toInt()
        val light = Color.argb(gloss, 251, 251, 248)
        val dark = Color.argb(shade, 39, 45, 51)
        paint.shader = LinearGradient(0f, 0f, reflectionX, reflectionY,
            intArrayOf(light, Color.TRANSPARENT, dark, light),
            floatArrayOf(0f, 0.39f, 0.69f, 1f), Shader.TileMode.CLAMP)
        val r = (radius - inset).coerceAtLeast(0f)
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, r, r, paint)
    }
    if (shortcutRim) {
        paint.shader = null
        paint.color = Color.argb(42, 255, 255, 255)
        paint.strokeWidth = 0.6f
        val inset = paint.strokeWidth / 2
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius - inset, radius - inset, paint)
    }
    return bitmap
}
