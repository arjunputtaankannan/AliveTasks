package com.example.alivetasks.ui.common
import com.example.alivetasks.ui.common.*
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.BlendMode
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.widget.glassFrost
import com.example.alivetasks.widget.glassPolish
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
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
internal val LocalGlassWallpaperSelected = staticCompositionLocalOf { false }

internal enum class GlassFinish(
    val label: String,
    val sampleSize: Int,
    val frostOpacity: Float
) {
    REALISTIC("Realistic", 160, .74f),
    NATURAL("Natural", 78, .86f),
    SOFT("Soft", 36, .94f)
}

internal data class GlassLayer(val finish: Float, val opacity: Float, val wallpaper: ImageBitmap? = null) {
    val frost = glassFrost(finish)
    val polish = glassPolish(frost)

    // Interpolate once per layer, including the in-between positions of the Settings slider.
    val sampleOpacity: Float = run {
        val lower = GlassFinish.entries[finish.toInt()]
        val upper = GlassFinish.entries[(lower.ordinal + 1).coerceAtMost(GlassFinish.entries.lastIndex)]
        val fraction = finish - lower.ordinal
        opacity * (lower.frostOpacity + (upper.frostOpacity - lower.frostOpacity) * fraction)
    }
}

private val LocalPageGlass = compositionLocalOf { GlassLayer(GlassFinish.NATURAL.ordinal.toFloat(), 1f) }
private val LocalOverlayGlass = compositionLocalOf { GlassLayer(GlassFinish.SOFT.ordinal.toFloat(), .10f) }
internal val LocalInGlassOverlay = compositionLocalOf { false }

// Keep the backdrop, sampling coordinates and both finishes together at every app entry point.
@Composable
internal fun GlassAppearance(
    enabled: Boolean,
    background: GlassBackground,
    wallpaper: WallpaperImage?,
    wallpaperSelected: Boolean,
    finish: Float,
    opacity: Float,
    overlayFinish: Float,
    overlayOpacity: Float,
    content: @Composable () -> Unit
) {
    val image = wallpaper.takeIf { enabled }
    val placement = remember(image) { mutableStateOf<WallpaperPlacement?>(null) }
    val dark = if (enabled) useDarkGlass(image, opacity, wallpaperSelected || background.dark)
        else LocalDarkAppearance.current
    CompositionLocalProvider(
        LocalHomeGlass provides enabled,
        LocalDarkAppearance provides dark,
        LocalGlassBackground provides background,
        LocalGlassWallpaper provides wallpaper,
        LocalGlassWallpaperSelected provides wallpaperSelected,
        LocalWallpaperPlacement provides placement,
        LocalPageGlass provides GlassLayer(finish, wallpaperAlpha(opacity), rememberFrostedWallpaper(image, finish)),
        LocalOverlayGlass provides GlassLayer(overlayFinish, overlayOpacity,
            rememberFrostedWallpaper(image.takeIf { overlayOpacity > 0f }, overlayFinish)),
        content = content
    )
}

@Composable
private fun rememberFrostedWallpaper(wallpaper: WallpaperImage?, finish: Float): ImageBitmap? =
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

internal fun Bitmap.frostedWallpaper(target: Int): ImageBitmap {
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
internal fun Modifier.trackWallpaperPlacement(): Modifier {
    val placement = LocalWallpaperPlacement.current ?: return this
    return onGloballyPositioned { placement.value = WallpaperPlacement(it.positionOnScreen(), it.size) }
}

@Composable
internal fun Modifier.dayHomeBackground(wallpaperSelected: Boolean = LocalGlassWallpaper.current != null): Modifier {
    if (!LocalHomeGlass.current) return background(Paper)
    if (wallpaperSelected) return background(Color(0xff27292c))

    val preset = LocalGlassBackground.current
    return trackWallpaperPlacement().drawWithCache {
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
    overlay: Boolean = false,
    faceTint: Color? = null
): Modifier {
    if (!LocalHomeGlass.current) return background(fallback, shape)
    // Only the overlay itself masks the page. Children share its finish and opacity, including zero.
    val layer = if (overlay || LocalInGlassOverlay.current) LocalOverlayGlass.current else LocalPageGlass.current
    val frost = layer.frost
    val polish = layer.polish
    val glassWallpaper = LocalGlassWallpaper.current
    val wallpaper = layer.wallpaper
    val opacity = layer.opacity
    val dark = LocalDarkAppearance.current
    val placement = LocalWallpaperPlacement.current
    val original = glassWallpaper?.image
    val preset = LocalGlassBackground.current
    val usePreset = overlay && original == null && opacity > 0f
    var position by remember { mutableStateOf(Offset.Unspecified) }
    val positioned = if ((wallpaper != null || usePreset) && placement != null && opacity > 0f) {
        onGloballyPositioned { position = it.positionOnScreen() }
    } else this
    return positioned.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this@drawWithCache)
        val mask = Path().apply {
            when (outline) {
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
            }
        }

        // An inset follows the original corner curves, including trays with square lower corners.
        fun insetMask(inset: Float): Path? {
            if (outline !is Outline.Rounded) return null
            val bounds = outline.roundRect
            fun CornerRadius.inset() = CornerRadius((x - inset).coerceAtLeast(0f), (y - inset).coerceAtLeast(0f))
            return Path().apply {
                addRoundRect(RoundRect(
                    bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset,
                    bounds.topLeftCornerRadius.inset(), bounds.topRightCornerRadius.inset(),
                    bounds.bottomRightCornerRadius.inset(), bounds.bottomLeftCornerRadius.inset()
                ))
            }
        }
        // Keep the edge fixed while the finish changes the glass face and backdrop.
        val bevelWidth = minOf(radius.toPx() * .32f, size.minDimension * .07f, 3.8.dp.toPx())
        val bevelAlpha = .90f
        val bevelSteps = 8
        val bevelStepWidth = bevelWidth / bevelSteps
        val bevelPaths = if (bevelWidth > 0f && outline is Outline.Rounded) {
            List(bevelSteps) { index -> insetMask((index + .5f) * bevelStepWidth) }
        } else emptyList()
        val reflection = if (balanceReflection) Offset(size.width * .55f, size.height) else Offset(size.width, size.height)
        val compactness = 1f - ((size.minDimension - 48.dp.toPx()) / 144.dp.toPx()).coerceIn(0f, 1f)
        // Slightly magnify the aligned backdrop on smaller glass controls.
        val lensScale = 1f + .06f * polish * compactness * if (overlay) .5f else 1f
        val reflectionRadius = maxOf(size.width * .60f, size.height * .38f).coerceAtLeast(1f)
        val reflectionStrength = (.023f + .115f * polish) * (.52f + .48f * compactness)
        val upperReflection = Brush.radialGradient(
            0f to Color.White.copy(alpha = reflectionStrength),
            .43f to Color.White.copy(alpha = reflectionStrength * .36f),
            1f to Color.White.copy(alpha = 0f),
            center = Offset(size.width * .19f, -size.height * .05f),
            radius = reflectionRadius
        )
        val lowerReflection = Brush.radialGradient(
            0f to Color.White.copy(alpha = reflectionStrength * .53f),
            .52f to Color.White.copy(alpha = reflectionStrength * .16f),
            1f to Color.White.copy(alpha = 0f),
            center = Offset(size.width * .84f, size.height * 1.05f),
            radius = reflectionRadius * .90f
        )
        val depth = Brush.verticalGradient(
            .55f to Color.Transparent,
            1f to Color(0xff19242c).copy(alpha = if (dark) .075f else .095f),
            endY = size.height.coerceAtLeast(1f)
        )
        val lightPreset = original == null && !preset.dark
        val edgeLight = if (lightPreset) Color.White
            else if (original == null) androidx.compose.ui.graphics.lerp(preset.swatch, Color.White, .72f)
            else if (dark) Color(0xffe5eef1) else Color.White
        val highlight = if (lightPreset) .95f else if (dark) .45f else .66f
        val bevelLight = Brush.verticalGradient(
            0f to edgeLight.copy(alpha = highlight),
            .12f to edgeLight.copy(alpha = highlight * .24f),
            .26f to edgeLight.copy(alpha = 0f),
            .74f to edgeLight.copy(alpha = 0f),
            .90f to edgeLight.copy(alpha = highlight * .20f),
            1f to edgeLight.copy(alpha = highlight * .78f),
            endY = size.height
        )
        val lightEdgeShade = if (lightPreset) Brush.verticalGradient(
            0f to Color.Transparent,
            .30f to Color.Transparent,
            .78f to Color(0xff18272d).copy(alpha = .10f),
            1f to Color(0xff18272d).copy(alpha = .24f),
            endY = size.height
        ) else null
        val lightEdgeWidth = 1.5.dp.toPx()
        val lightEdgePath = lightEdgeShade?.let { insetMask(lightEdgeWidth) }
        val builtInGlass = original == null
        val presetFace = if (builtInGlass) {
            val body = if (dark) .13f + .20f * frost else .06f + .16f * frost
            Brush.linearGradient(
                0f to Color.White
                    .copy(alpha = if (dark) .045f + .10f * polish else .08f + .12f * polish),
                .46f to preset.surfaceTint.copy(alpha = body),
                1f to preset.surfaceTint.copy(alpha = body + if (dark) .07f else .03f),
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
        val lensCenter = Offset(size.width / 2f, size.height / 2f)
        val refractedOrigin = lensCenter + (presetOrigin - lensCenter) * lensScale
        val refractedSize = androidx.compose.ui.geometry.Size(presetSize.width * lensScale, presetSize.height * lensScale)
        val presetBackdrop = if (usePreset) preset.alignedBrush(refractedOrigin.y, refractedSize.height.coerceAtLeast(1f)) else null
        val presetLight = if (usePreset) preset.ambientReflection(refractedOrigin, refractedSize) else null
        fun DrawScope.drawWallpaperSample(magnification: Float, alpha: Float) {
            // Preset controls have no photo to sample. Avoid subscribing them to
            // position changes as the screen moves into the Library preview.
            if (wallpaper == null || original == null || alpha <= 0f) return
            val backdrop = placement?.value ?: return
            val panel = position
            if (!panel.isSpecified || !backdrop.origin.isSpecified) return

            val scale = maxOf(
                backdrop.viewport.width.toFloat() / original.width,
                backdrop.viewport.height.toFloat() / original.height
            )
            val width = original.width * scale
            val height = original.height * scale
            if (width <= 0f || height <= 0f) return
            val relative = panel - backdrop.origin
            val aligned = Offset(
                (backdrop.viewport.width - width) / 2f - relative.x,
                (backdrop.viewport.height - height) / 2f - relative.y
            )
            val origin = lensCenter + (aligned - lensCenter) * magnification
            drawImage(
                wallpaper,
                dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
                dstSize = IntSize((width * magnification).roundToInt(), (height * magnification).roundToInt()),
                alpha = alpha, colorFilter = GlassSaturation, filterQuality = FilterQuality.Medium
            )
        }
        onDrawBehind {
            clipPath(mask) {
                if (overlay) {
                    // Composite the background alone so text behind the overlay stays hidden.
                    drawRect(fallback.copy(alpha = 1f))
                    presetBackdrop?.let { drawRect(it, alpha = opacity) }
                    presetLight?.let { drawRect(it, alpha = opacity) }
                }
                drawWallpaperSample(lensScale, if (overlay) opacity else layer.sampleOpacity)
                val tint = when {
                    original != null && dark -> Color.Black
                    original != null -> Color.White
                    else -> preset.surfaceTint
                }
                if (presetFace != null) {
                    drawRect(presetFace)
                } else {
                    drawRect(tint.copy(alpha = (if (dark) .28f else .43f) + .24f * frost))
                }
                faceTint?.let { drawRect(it) }
                drawRect(depth)
                drawRect(upperReflection)
                drawRect(lowerReflection)
                if (lightEdgeShade != null && lightEdgePath != null) {
                    drawPath(lightEdgePath, lightEdgeShade, style = Stroke(lightEdgeWidth))
                }
                bevelPaths.forEachIndexed { index, edge ->
                    if (edge != null) {
                        val falloff = 1f - index.toFloat() / bevelSteps
                        drawPath(
                            edge, bevelLight,
                            alpha = falloff * falloff * bevelAlpha,
                            style = Stroke(bevelStepWidth * 1.30f)
                        )
                    }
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
    val opacity = LocalPageGlass.current.opacity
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
        modifier = Modifier.fillMaxSize().then(if (glassHome) Modifier.trackWallpaperPlacement() else Modifier),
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
    tint: Color? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalHomeGlass.current
    androidx.compose.material3.Surface(
        modifier = if (glass) modifier.dayHomeGlass(radius, color, faceTint = tint?.copy(alpha = .35f)) else modifier,
        shape = RoundedCornerShape(radius),
        color = if (glass) Color.Transparent else tint ?: color,
        content = content
    )
}

@Composable
internal fun Modifier.glassButtonFace(
    radius: Dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(radius),
    emphasized: Boolean = true
): Modifier {
    if (!LocalHomeGlass.current) return this
    val face = dayHomeGlass(radius, Paper, shape = shape)
    // Tint the complete face so bright reflections don't outline a filled action.
    return if (emphasized) face.background(ActionFill.copy(alpha = GlassActionOpacity), shape) else face
}

internal const val GlassActionOpacity = .92f

@Composable
internal fun Modifier.glassAwareButtonBackground(
    radius: Dp,
    fallback: Color,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(radius),
    emphasized: Boolean = true
): Modifier = if (LocalHomeGlass.current) glassButtonFace(radius, shape, emphasized)
    else background(fallback, shape)

@Composable
internal fun glassAwareButtonContainerColor(fallback: Color): Color =
    if (LocalHomeGlass.current) Color.Transparent else fallback

@Composable
internal fun Modifier.glassControlHighlight(enabled: Boolean = true, neutral: Boolean = false): Modifier {
    val whiteThumb = neutral || LocalGlassWallpaperSelected.current
    val customPrimary = com.example.alivetasks.ui.theme.LocalAppAppearance.current.primaryColor.takeUnless { neutral }
    val swatch = customPrimary ?: if (whiteThumb) Color.White else LocalGlassBackground.current.actionFill
    val shade = if (whiteThumb && customPrimary == null) Color(0xffc9c9c9) else swatch
    val tint = androidx.compose.ui.graphics.lerp(swatch, Color.White, .48f)
    val opacity = if (enabled) .96f else .52f
    val finish = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .82f),
        .24f to tint.copy(alpha = opacity),
        .76f to shade.copy(alpha = opacity),
        1f to Color.White.copy(alpha = .48f)
    )
    return background(swatch.copy(alpha = opacity), CircleShape).background(finish, CircleShape)
}
