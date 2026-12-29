package com.example.alivetasks.ui.profile

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.ui.graphics.asImageBitmap
import com.example.alivetasks.ui.common.GlassFinish
import com.example.alivetasks.ui.common.WallpaperImage
import com.example.alivetasks.ui.common.frostedWallpaper
import com.example.alivetasks.ui.common.sampleWallpaper

internal fun welcomeGlassWallpaper(): WallpaperImage {
    val width = 320
    val height = 240
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 260f, 210f, Color.rgb(24, 50, 82), Color.rgb(189, 112, 111), Shader.TileMode.CLAMP
        )
    }
    canvas.drawPaint(paint)
    paint.shader = null
    paint.color = Color.rgb(229, 167, 141)
    canvas.drawCircle(250f, 63f, 24f, paint)

    fun ridge(color: Int, vararg heights: Int) {
        val path = Path().apply {
            moveTo(0f, heights.first().toFloat())
            heights.forEachIndexed { index, y ->
                lineTo(index * width.toFloat() / heights.lastIndex, y.toFloat())
            }
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        paint.color = color
        canvas.drawPath(path, paint)
    }
    ridge(Color.rgb(85, 84, 115), 125, 88, 103, 57, 101, 110, 81, 99, 120)
    ridge(Color.rgb(54, 69, 99), 138, 118, 130, 113, 137, 122, 132, 120, 134)
    ridge(Color.rgb(37, 59, 84), 169, 156, 168, 147, 163, 149, 167, 154, 174)
    ridge(Color.rgb(23, 44, 66), 195, 178, 191, 184, 201, 185, 197, 185, 195)
    return WallpaperImage(
        bitmap.asImageBitmap(),
        GlassFinish.entries.map { bitmap.frostedWallpaper(it.sampleSize) },
        sampleWallpaper(width, height, width.toFloat() / height, bitmap::getPixel)
    )
}
