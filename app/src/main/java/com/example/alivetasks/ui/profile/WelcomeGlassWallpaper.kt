package com.example.alivetasks.ui.profile

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.content.Context
import android.content.ContentResolver
import androidx.compose.ui.graphics.asImageBitmap
import com.example.alivetasks.R
import com.example.alivetasks.ui.common.GlassFinish
import com.example.alivetasks.ui.common.WallpaperImage
import com.example.alivetasks.ui.common.frostedWallpaper
import com.example.alivetasks.ui.common.sampleWallpaper

internal const val WelcomeGlassOpacity = .70f
internal const val WelcomeOverlayOpacity = .67f
internal val WelcomeGlassFinish = GlassFinish.REALISTIC.ordinal.toFloat()
internal val WelcomeOverlayFinish = GlassFinish.NATURAL.ordinal.toFloat()

internal fun welcomeGlassWallpaperUri(context: Context): String =
    "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/drawable/welcome_glass_sunset"

internal fun welcomeGlassWallpaper(resources: Resources): WallpaperImage {
    val options = BitmapFactory.Options().apply { inSampleSize = 4 }
    val bitmap = BitmapFactory.decodeResource(resources, R.drawable.welcome_glass_sunset, options)
    return WallpaperImage(
        bitmap.asImageBitmap(),
        GlassFinish.entries.map { bitmap.frostedWallpaper(it.sampleSize) },
        sampleWallpaper(bitmap.width, bitmap.height, bitmap.width.toFloat() / bitmap.height, bitmap::getPixel)
    )
}
