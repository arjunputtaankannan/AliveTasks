package com.example.alivetasks.ui.daythread

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.example.alivetasks.widget.glassSurface
import kotlin.math.roundToInt

internal data class WallpaperImage(val image: ImageBitmap, val tones: WallpaperTones)
internal data class WallpaperTones(val mean: Float, val spread: Float)

internal fun sampleWallpaper(width: Int, height: Int, aspect: Float, pixelAt: (Int, Int) -> Int): WallpaperTones {
    // ContentScale.Crop displays the centered rectangle with the viewport aspect ratio.
    val cropWidth = minOf(width.toFloat(), height * aspect)
    val cropHeight = minOf(height.toFloat(), width / aspect)
    val left = (width - cropWidth) / 2
    val top = (height - cropHeight) / 2
    val samples = FloatArray(144) { index ->
        val x = (left + (index % 12 + .5f) * cropWidth / 12).toInt().coerceIn(0, width - 1)
        val y = (top + (index / 12 + .5f) * cropHeight / 12).toInt().coerceIn(0, height - 1)
        val argb = pixelAt(x, y)
        val alpha = (argb ushr 24) / 255f
        val brightness = (.2126f * ((argb ushr 16) and 255) + .7152f * ((argb ushr 8) and 255) +
            .0722f * (argb and 255)) / 255f
        .26f + (brightness - .26f) * alpha
    }
    samples.sort()
    // Ignore isolated specks when estimating how much contrast protection the image needs.
    return WallpaperTones(samples.average().toFloat(), samples[129] - samples[14])
}
internal val LocalGlassWallpaper = staticCompositionLocalOf<WallpaperImage?> { null }
internal val LocalWallpaperOpacity = androidx.compose.runtime.compositionLocalOf { 1f }

// The fallback is smoked glass, with a broad reflection across the middle.
internal fun useDarkGlass(image: WallpaperImage?, opacity: Float): Boolean =
    .26f + ((image?.tones?.mean ?: .26f) - .26f) * opacity < .56f
internal val LocalHomeGlass = staticCompositionLocalOf { false }

@Composable
internal fun Modifier.dayHomeBackground(): Modifier {
    if (!LocalHomeGlass.current) return background(Paper)
    return background(Brush.linearGradient(listOf(Color(0xff242e32), Color(0xff526367), Color(0xff303c40), Color(0xff192023))))
}

@Composable
internal fun Modifier.dayHomeGlass(radius: Dp, fallback: Color, balanceReflection: Boolean = false): Modifier {
    if (!LocalHomeGlass.current) return background(fallback, RoundedCornerShape(radius))
    val context = LocalContext.current
    val whiteShade = !com.example.alivetasks.ui.theme.LocalDarkAppearance.current
    return drawWithCache {
        val width = size.width.toDp().value.roundToInt().coerceAtLeast(1)
        val height = size.height.toDp().value.roundToInt().coerceAtLeast(1)
        val surface = glassSurface(
            context, width, height, position = 0f, whiteShade = whiteShade,
            cornerOverrideDp = radius.value, balanceReflection = balanceReflection
        ).asImageBitmap()
        val destination = IntSize(size.width.roundToInt(), size.height.roundToInt())
        onDrawBehind { drawImage(surface, dstSize = destination) }
    }
}


@Composable
internal fun rememberWallpaper(uri: String?): WallpaperImage? {
    if (uri == null) return null
    val resolver = LocalContext.current.contentResolver
    val config = LocalConfiguration.current
    val aspect = config.screenWidthDp.coerceAtLeast(1).toFloat() / config.screenHeightDp.coerceAtLeast(1)
    val image by androidx.compose.runtime.produceState<WallpaperImage?>(null, uri, resolver, aspect) {
        value = null
        value = withContext(Dispatchers.IO) {
            try {
                val source = Uri.parse(uri)
                val bitmap = if (Build.VERSION.SDK_INT >= 28) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source)) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val largestSide = maxOf(info.size.width, info.size.height)
                        decoder.setTargetSampleSize((largestSide / 1600).coerceAtLeast(1))
                    }
                } else {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                    options.inSampleSize = (maxOf(options.outWidth, options.outHeight) / 1600).coerceAtLeast(1)
                    options.inJustDecodeBounds = false
                    resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                }
                bitmap?.let {
                    WallpaperImage(it.asImageBitmap(), sampleWallpaper(it.width, it.height, aspect, it::getPixel))
                }
            } catch (_: java.io.IOException) {
                null
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
    return image
}

@Composable
internal fun HomeWallpaper(wallpaper: WallpaperImage?, glassHome: Boolean, darkAppearance: Boolean) {
    wallpaper ?: return
    val opacity = LocalWallpaperOpacity.current
    Image(wallpaper.image, contentDescription = null, modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop, alpha = opacity)
    val glassAlpha = (.23f + .20f * wallpaper.tones.spread * opacity) * opacity
    val scrim = when {
        glassHome && !useDarkGlass(wallpaper, opacity) -> Color.White.copy(alpha = glassAlpha)
        glassHome -> Color.Black.copy(alpha = glassAlpha)
        darkAppearance -> Color.Black.copy(alpha = .64f * opacity)
        else -> Color.White.copy(alpha = .65f * opacity)
    }
    Box(Modifier.fillMaxSize().background(scrim))
}

@Composable
internal fun Modifier.threadGlassOverlay(radius: Dp, base: Color): Modifier {
    if (!LocalHomeGlass.current) return this
    return background(base.copy(alpha = .78f), RoundedCornerShape(radius))
        .dayHomeGlass(radius, base)
}

@Composable
internal fun ThreadGlassPanel(
    radius: Dp,
    modifier: Modifier = Modifier,
    color: Color = Tile,
    content: @Composable () -> Unit
) {
    val glass = LocalHomeGlass.current
    androidx.compose.material3.Surface(
        modifier = if (glass) modifier.dayHomeGlass(radius, color) else modifier,
        shape = RoundedCornerShape(radius),
        color = if (glass) Color.Transparent else color,
        content = content
    )
}
