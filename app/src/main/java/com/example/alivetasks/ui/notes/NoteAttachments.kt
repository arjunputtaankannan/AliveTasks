package com.example.alivetasks.ui.notes
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alivetasks.ui.text.noteWebLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun openNoteAddress(context: Context, address: String): Boolean =
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) }.isSuccess

@Composable
internal fun NoteAttachment(label: String, source: String?, onReplace: (() -> Unit)?, onOpenLink: (String) -> Unit) {
    val context = LocalContext.current
    val webAddress = noteWebLink(source)
    val uri = remember(source) { source?.let(Uri::parse)?.takeIf { it.scheme == "content" } }
    val load by key(uri) { produceState<ImageLoad>(ImageLoad.Loading) {
        value = if (uri == null) ImageLoad.Unavailable else withContext(Dispatchers.IO) {
            try {
                readNoteImage(context, uri, 1024)?.let { ImageLoad.Ready(it) } ?: ImageLoad.Unavailable
            } catch (_: SecurityException) {
                ImageLoad.PermissionDenied
            } catch (_: java.io.IOException) {
                ImageLoad.Unavailable
            } catch (_: IllegalArgumentException) {
                ImageLoad.Unavailable
            }
        }
    } }
    var showViewer by remember(source) { mutableStateOf(false) }
    var showMissing by remember(source) { mutableStateOf(false) }
    val loaded = (load as? ImageLoad.Ready)?.image
    val description = when {
        webAddress != null -> "Open image link"
        loaded != null -> "View image"
        load == ImageLoad.Loading -> "Loading image…"
        load == ImageLoad.PermissionDenied -> "Image access denied"
        else -> "Image unavailable"
    }
    Surface(
        modifier = Modifier.fillMaxWidth().appHapticClickable(
            enabled = webAddress != null || load != ImageLoad.Loading,
            onClickLabel = description,
            role = Role.Button
        ) {
            when {
                webAddress != null -> onOpenLink(webAddress)
                loaded != null -> showViewer = true
                else -> showMissing = true
            }
        },
        color = Tile, shape = RoundedCornerShape(10.dp)
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (webAddress == null && load == ImageLoad.Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (loaded != null) Image(loaded, null, Modifier.fillMaxWidth().heightIn(max = 250.dp), contentScale = ContentScale.Fit)
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(ModernIcons.Image, null, tint = Accent, modifier = Modifier.size(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(label, color = Ink, fontSize = 14.sp, fontFamily = PrimaryFontFamily)
                    Text(description, color = Muted, fontSize = 12.sp, fontFamily = PrimaryFontFamily)
                }
                ListLinkArrow(Accent)
            }
        }
    }
    if (showViewer && loaded != null && uri != null) {
        val full by produceState(loaded, uri) {
            val larger = withContext(Dispatchers.IO) {
                runCatching { readNoteImage(context, uri, 2000) }.getOrNull()
            }
            if (larger != null) value = larger
        }
        NoteImageViewer(label, full) { showViewer = false }
    }
    if (showMissing) ThreadAlertDialog(
        onDismissRequest = { showMissing = false }, containerColor = Paper, title = { Text("Image unavailable") },
        text = {
            val reason = if (load == ImageLoad.PermissionDenied) "Android no longer grants access to this image."
            else "The image may have been moved, deleted, or could not be read."
            Text(reason + if (onReplace != null) " Choose Replace image to select it again or attach another file." else " Close this message to return to the note.")
        },
        confirmButton = {
            if (onReplace == null) TextButton(onClick = { showMissing = false }) { Text("Close") }
            else TextButton(onClick = { showMissing = false; onReplace() }) { Text("Replace image") }
        },
        dismissButton = if (onReplace == null) null else {
            { TextButton(onClick = { showMissing = false }) { Text("Cancel") } }
        }
    )
}

private sealed interface ImageLoad {
    data object Loading : ImageLoad
    data object Unavailable : ImageLoad
    data object PermissionDenied : ImageLoad
    data class Ready(val image: ImageBitmap) : ImageLoad
}

private fun readNoteImage(context: Context, uri: Uri, maxEdge: Int): ImageBitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxEdge) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options)?.asImageBitmap() }
}

@Composable
private fun NoteImageViewer(label: String, image: ImageBitmap, close: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val gestures = rememberTransformableState { zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 5f)
        offset = if (scale > 1f) offset + pan else Offset.Zero
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ThreadFullscreenOverlay(popup = true) {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), color = Ink)
                    TextButton(onClick = close) { Text("Close image") }
                }
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().transformable(gestures),
                    contentAlignment = Alignment.Center) {
                    Image(image, label, Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }, contentScale = ContentScale.Fit)
                }
            }
        }
    }
}
