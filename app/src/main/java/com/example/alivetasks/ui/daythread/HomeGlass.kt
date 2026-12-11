package com.example.alivetasks.ui.daythread

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.BlendMode
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.widget.glassFrost
import com.example.alivetasks.widget.glassPolish
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntOffset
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

internal data class WallpaperImage(val image: ImageBitmap, val frosted: List<ImageBitmap>, val tones: WallpaperTones)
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

internal enum class GlassFinish(
    val label: String,
    val sampleSize: Int,
    val rimWidth: Dp,
    val frostOpacity: Float
) {
    REALISTIC("Realistic", 160, .9.dp, .74f),
    NATURAL("Natural", 78, .8.dp, .86f),
    SOFT("Soft", 36, .7.dp, .94f)
}


internal val LocalGlassFinish = androidx.compose.runtime.compositionLocalOf { GlassFinish.NATURAL.ordinal.toFloat() }

internal val LocalFrostedWallpaper = staticCompositionLocalOf<ImageBitmap?> { null }
internal val LocalOverlayGlassFinish = androidx.compose.runtime.compositionLocalOf { GlassFinish.SOFT.ordinal.toFloat() }
internal val LocalOverlayWallpaperOpacity = androidx.compose.runtime.compositionLocalOf { .10f }
internal val LocalOverlayFrostedWallpaper = staticCompositionLocalOf<ImageBitmap?> { null }

@Composable
internal fun rememberFrostedWallpaper(wallpaper: WallpaperImage?, finish: Float): ImageBitmap? =
    remember(wallpaper, finish) {
        wallpaper?.frosted?.takeIf { it.isNotEmpty() }?.let { levels ->
            val index = finish.toInt()
            val fraction = finish - index
            val lower = levels[index]
            if (fraction == 0f) lower else {
                val output = ImageBitmap(lower.width, lower.height)
                CanvasDrawScope().draw(
                    androidx.compose.ui.unit.Density(1f),
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
                    Canvas(output),
                    androidx.compose.ui.geometry.Size(lower.width.toFloat(), lower.height.toFloat())
                ) {
                    val size = IntSize(lower.width, lower.height)
                    drawImage(lower, dstSize = size, alpha = 1f - fraction)
                    drawImage(levels[index + 1], dstSize = size, alpha = fraction, blendMode = BlendMode.Plus)
                }
                output
            }
        }
    }

internal val LocalGlassBackground = staticCompositionLocalOf { GlassBackground.OCEAN }

private const val WallpaperBaseBrightness = .50f

private val WallpaperBaseFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToScale(WallpaperBaseBrightness, WallpaperBaseBrightness, WallpaperBaseBrightness, 1f)
})

private val GlassSaturation = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.8f) })

internal data class WallpaperPlacement(val origin: Offset, val viewport: IntSize)

internal val LocalWallpaperPlacement =
    staticCompositionLocalOf<androidx.compose.runtime.MutableState<WallpaperPlacement?>?> { null }

private fun Bitmap.frostedWallpaper(target: Int): ImageBitmap {
    // Downsample in stages so bilinear filtering averages the wallpaper before magnifying it.
    var layer = this
    while (maxOf(layer.width, layer.height) > target) {
        val ratio = maxOf(.5f, target.toFloat() / maxOf(layer.width, layer.height))
        val next = Bitmap.createScaledBitmap(
            layer, (layer.width * ratio).toInt().coerceAtLeast(1),
            (layer.height * ratio).toInt().coerceAtLeast(1), true
        )
        if (next === layer) break
        if (layer !== this) layer.recycle()
        layer = next
    }
    return layer.asImageBitmap()
}
// Existing saved zero values map to the minimum visible opacity.
internal const val MinimumWallpaperOpacity = .01f

private fun wallpaperAlpha(opacity: Float): Float = opacity.coerceIn(MinimumWallpaperOpacity, 1f)

internal fun useDarkGlass(image: WallpaperImage?, opacity: Float, fallbackDark: Boolean = true): Boolean {
    val mean = image?.tones?.mean ?: return fallbackDark
    val alpha = wallpaperAlpha(opacity)
    return mean * (WallpaperBaseBrightness + (1f - WallpaperBaseBrightness) * alpha) < .56f
}

internal val LocalHomeGlass = staticCompositionLocalOf { false }

@Composable
internal fun Modifier.dayHomeBackground(wallpaperSelected: Boolean = LocalGlassWallpaper.current != null): Modifier {
    if (!LocalHomeGlass.current) return background(Paper)
    if (wallpaperSelected) return background(Color(0xff27292c))

    val placement = LocalWallpaperPlacement.current
    val positioned = if (placement != null) {
        onGloballyPositioned { placement.value = WallpaperPlacement(it.positionOnScreen(), it.size) }
    } else this
    val preset = LocalGlassBackground.current
    return positioned.drawWithCache {
        val ambient = preset.ambientReflection(Offset.Zero, size)
        onDrawBehind {
            drawRect(preset.brush)
            drawRect(ambient)
        }
    }
}

@Composable
internal fun Modifier.dayHomeGlass(
    radius: Dp,
    fallback: Color,
    balanceReflection: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(radius),
    overlay: Boolean = false
): Modifier {
    if (!LocalHomeGlass.current) return background(fallback, shape)
    val finish = if (overlay) LocalOverlayGlassFinish.current else LocalGlassFinish.current
    val lower = GlassFinish.entries[finish.toInt()]
    val upper = GlassFinish.entries[(lower.ordinal + 1).coerceAtMost(GlassFinish.entries.lastIndex)]
    val fraction = finish - lower.ordinal
    val frost = glassFrost(finish)
    val polish = glassPolish(frost)
    val rimOpacity = .16f + .24f * polish
    val rimWidth = lower.rimWidth + (upper.rimWidth - lower.rimWidth) * fraction
    val frostOpacity = lower.frostOpacity + (upper.frostOpacity - lower.frostOpacity) * fraction
    val glassWallpaper = LocalGlassWallpaper.current
    val wallpaper = if (overlay) LocalOverlayFrostedWallpaper.current else LocalFrostedWallpaper.current
    val opacity = if (overlay) LocalOverlayWallpaperOpacity.current else wallpaperAlpha(LocalWallpaperOpacity.current)
    val dark = com.example.alivetasks.ui.theme.LocalDarkAppearance.current
    val placement = LocalWallpaperPlacement.current
    val original = glassWallpaper?.image
    val preset = LocalGlassBackground.current
    val usePreset = overlay && original == null && opacity > 0f
    var position by remember { mutableStateOf(Offset.Unspecified) }
    val positioned = if ((wallpaper != null || usePreset) && placement != null && opacity > 0f) {
        onGloballyPositioned { position = it.positionOnScreen() }
    } else this
    return positioned.drawWithCache {
        val mask = Path().apply {
            when (val outline = shape.createOutline(size, layoutDirection, this@drawWithCache)) {
                is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(outline.rect)
                is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path)
            }
        }
        val reflection = if (balanceReflection) Offset(size.width * .55f, size.height) else Offset(size.width, size.height)
        val sheen = Brush.linearGradient(
            listOf(Color.White.copy(alpha = .085f), Color.Transparent, Color.White.copy(alpha = .05f)),
            end = reflection
        )
        val rim = Brush.linearGradient(
            listOf(Color.White.copy(alpha = rimOpacity), Color.White.copy(alpha = .08f), Color.White.copy(alpha = rimOpacity * .65f)),
            end = reflection
        )
        val builtInGlass = original == null
        val presetFace = if (builtInGlass) {
            val body = if (dark) .13f + .20f * frost else .24f + .22f * frost
            Brush.linearGradient(
                0f to (if (dark) Color.White else preset.surfaceTint).copy(alpha = if (dark) .13f else body + .21f),
                .46f to preset.surfaceTint.copy(alpha = body),
                1f to preset.surfaceTint.copy(alpha = body + .07f),
                end = reflection
            )
        } else null
        val presetRim = if (builtInGlass) {
            Brush.linearGradient(
                0f to Color.White.copy(alpha = if (dark) .51f - .14f * frost else .92f),
                .43f to Color.White.copy(alpha = if (dark) .12f else .30f),
                .72f to Color(0xff24343d).copy(alpha = if (dark) .22f else .33f),
                1f to Color.White.copy(alpha = if (dark) .33f else .76f),
                end = reflection
            )
        } else null
        val screen = if (usePreset) placement?.value else null
        val panelOrigin = if (usePreset) position else Offset.Unspecified
        val presetOrigin = if (screen != null && panelOrigin.isSpecified && screen.origin.isSpecified && screen.viewport.height > 0) {
            screen.origin - panelOrigin
        } else Offset.Zero
        val presetSize = if (screen != null && screen.viewport.height > 0) {
            androidx.compose.ui.geometry.Size(screen.viewport.width.toFloat(), screen.viewport.height.toFloat())
        } else size
        val presetBackdrop = if (usePreset) preset.alignedBrush(presetOrigin.y, presetSize.height.coerceAtLeast(1f)) else null
        val presetLight = if (usePreset) preset.ambientReflection(presetOrigin, presetSize) else null
        onDrawBehind {
            val backdrop = placement?.value
            val panelOrigin = position
            clipPath(mask) {
                if (overlay) {
                    // Composite the background alone so text behind the overlay stays hidden.
                    drawRect(fallback.copy(alpha = 1f))
                    presetBackdrop?.let { drawRect(it, alpha = opacity) }
                    presetLight?.let { drawRect(it, alpha = opacity) }
                }
                // Popups and bottom sheets use different Compose roots. Use the
                // screen coordinates of the actual wallpaper to keep the crop aligned.
                if (wallpaper != null && original != null && backdrop != null &&
                    panelOrigin.isSpecified && backdrop.origin.isSpecified && opacity > 0f
                ) {
                    val scale = maxOf(
                        backdrop.viewport.width.toFloat() / original.width,
                        backdrop.viewport.height.toFloat() / original.height
                    )
                    val width = (original.width * scale).roundToInt()
                    val height = (original.height * scale).roundToInt()
                    val relative = panelOrigin - backdrop.origin
                    if (width > 0 && height > 0) drawImage(
                        wallpaper,
                        dstOffset = IntOffset(
                            ((backdrop.viewport.width - width) / 2f - relative.x).roundToInt(),
                            ((backdrop.viewport.height - height) / 2f - relative.y).roundToInt()
                        ),
                        dstSize = IntSize(width, height),
                        alpha = opacity * if (overlay) 1f else frostOpacity,
                        colorFilter = GlassSaturation,
                        filterQuality = FilterQuality.Medium
                    )
                }
                val tint = when {
                    original != null && dark -> Color.Black
                    original != null -> Color.White
                    else -> preset.surfaceTint
                }
                if (presetFace != null && presetRim != null) {
                    drawRect(presetFace)
                    drawPath(mask, presetRim, alpha = .30f, style = Stroke(3.dp.toPx()))
                    drawPath(mask, presetRim, style = Stroke(rimWidth.toPx()))
                } else {
                    drawRect(tint.copy(alpha = (if (dark) .28f else .43f) + .24f * frost))
                    drawRect(sheen)
                    drawPath(mask, rim, style = Stroke(rimWidth.toPx()))
                }
            }
        }
    }
}


private data class CachedWallpaper(val uri: String, val aspect: Float, val image: WallpaperImage)

@Volatile
private var cachedWallpaper: CachedWallpaper? = null

@Composable
internal fun rememberWallpaper(uri: String?): WallpaperImage? {
    if (uri == null) return null
    val resolver = LocalContext.current.contentResolver
    val config = LocalConfiguration.current
    val aspect = config.screenWidthDp.coerceAtLeast(1).toFloat() / config.screenHeightDp.coerceAtLeast(1)
    val cached = remember(uri, aspect) {
        cachedWallpaper?.takeIf { it.uri == uri && it.aspect == aspect }
    }
    return androidx.compose.runtime.key(uri, resolver, aspect) {
        val image by androidx.compose.runtime.produceState(cached?.image, uri, resolver, aspect) {
            if (cached != null) return@produceState
            val decoded = withContext(Dispatchers.IO) {
                try {
                    val source = Uri.parse(uri)
                    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source)) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val width = info.size.width
                            val height = info.size.height
                            val largestSide = maxOf(width, height)
                            if (largestSide > 1600) {
                                val scale = 1600f / largestSide
                                decoder.setTargetSize(
                                    (width * scale).roundToInt().coerceAtLeast(1),
                                    (height * scale).roundToInt().coerceAtLeast(1)
                                )
                            }
                        }
                    } else {
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                        options.inSampleSize = (maxOf(options.outWidth, options.outHeight) / 1600).coerceAtLeast(1)
                        options.inJustDecodeBounds = false
                        resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                    }
                    bitmap?.let {
                        it to WallpaperImage(
                            it.asImageBitmap(), emptyList(),
                            sampleWallpaper(it.width, it.height, aspect, it::getPixel)
                        )
                    }
                } catch (_: java.io.IOException) {
                    null
                } catch (_: SecurityException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
            } ?: return@produceState
            val (bitmap, preview) = decoded
            value = preview
            val ready = withContext(Dispatchers.Default) {
                preview.copy(frosted = GlassFinish.entries.map { bitmap.frostedWallpaper(it.sampleSize) })
            }
            cachedWallpaper = CachedWallpaper(uri, aspect, ready)
            value = ready
        }
        image
    }
}

@Composable
internal fun HomeWallpaper(wallpaper: WallpaperImage?, glassHome: Boolean) {
    wallpaper ?: return
    val opacity = wallpaperAlpha(LocalWallpaperOpacity.current)
    val placement = if (glassHome) LocalWallpaperPlacement.current else null
    if (glassHome && opacity < 1f) {
        // Keep the broad colors in their original regions as photo detail fades.
        Image(
            wallpaper.frosted.lastOrNull() ?: wallpaper.image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            colorFilter = WallpaperBaseFilter
        )
    }
    Image(
        wallpaper.image,
        contentDescription = null,
        modifier = Modifier.fillMaxSize().then(if (placement == null) Modifier else Modifier.onGloballyPositioned {
            placement.value = WallpaperPlacement(it.positionOnScreen(), it.size)
        }),
        contentScale = ContentScale.Crop,
        alpha = opacity
    )
    val glassAlpha = (.17f + .20f * wallpaper.tones.spread * opacity) * opacity
    val scrim = when {
        glassHome && !useDarkGlass(wallpaper, opacity) -> Color.White.copy(alpha = glassAlpha)
        glassHome -> Color.Black.copy(alpha = glassAlpha)
        com.example.alivetasks.ui.theme.LocalDarkAppearance.current -> Color.Black.copy(alpha = .64f * opacity)
        else -> Color.Transparent
    }
    if (scrim != Color.Transparent) Box(Modifier.fillMaxSize().background(scrim))
}

@Composable
internal fun Modifier.threadGlassOverlay(
    radius: Dp,
    base: Color,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(radius)
): Modifier {
    if (!LocalHomeGlass.current) return this
    return dayHomeGlass(radius, base, shape = shape, overlay = true)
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
