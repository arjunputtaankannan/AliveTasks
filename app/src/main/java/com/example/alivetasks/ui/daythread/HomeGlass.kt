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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.example.alivetasks.widget.glassSurface
import kotlin.math.roundToInt

internal val LocalHomeGlass = staticCompositionLocalOf { false }

@Composable
internal fun Modifier.dayHomeBackground(): Modifier {
    if (!LocalHomeGlass.current) return background(Paper)
    return background(Brush.verticalGradient(listOf(Color(0xffedf4fa), Color(0xffcadbea))))
}

@Composable
internal fun Modifier.dayHomeGlass(radius: Dp, fallback: Color, balanceReflection: Boolean = false): Modifier {
    if (!LocalHomeGlass.current) return background(fallback, RoundedCornerShape(radius))
    val context = LocalContext.current
    return drawWithCache {
        val width = size.width.toDp().value.roundToInt().coerceAtLeast(1)
        val height = size.height.toDp().value.roundToInt().coerceAtLeast(1)
        val surface = glassSurface(
            context, width, height, position = 0f, whiteShade = false,
            cornerOverrideDp = radius.value, balanceReflection = balanceReflection
        ).asImageBitmap()
        val destination = IntSize(size.width.roundToInt(), size.height.roundToInt())
        onDrawBehind { drawImage(surface, dstSize = destination) }
    }
}


@Composable
internal fun HomeWallpaper(uri: String?, glassHome: Boolean, darkAppearance: Boolean) {
    if (uri == null) return
    val resolver = LocalContext.current.contentResolver
    val image by androidx.compose.runtime.produceState<ImageBitmap?>(null, uri, resolver) {
        value = null
        value = withContext(Dispatchers.IO) {
            try {
                val source = Uri.parse(uri)
                if (Build.VERSION.SDK_INT >= 28) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source)) { decoder, info, _ ->
                        val largestSide = maxOf(info.size.width, info.size.height)
                        decoder.setTargetSampleSize((largestSide / 1600).coerceAtLeast(1))
                    }.asImageBitmap()
                } else {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                    options.inSampleSize = (maxOf(options.outWidth, options.outHeight) / 1600).coerceAtLeast(1)
                    options.inJustDecodeBounds = false
                    resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options)?.asImageBitmap() }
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
    image?.let {
        Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val scrim = when {
            glassHome -> Color.Black.copy(alpha = .23f)
            darkAppearance -> Color.Black.copy(alpha = .64f)
            else -> Color.White.copy(alpha = .65f)
        }
        Box(Modifier.fillMaxSize().background(scrim))
    }
}
