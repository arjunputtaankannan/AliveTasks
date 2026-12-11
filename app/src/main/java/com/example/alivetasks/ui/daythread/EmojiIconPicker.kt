package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.emoji2.emojipicker.EmojiPickerView

@Composable
internal fun EmojiIcon(emoji: String, tint: Color, size: Dp = 20.dp) {
    val grayscale = remember { Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) } }
    Box(Modifier.size(size).drawWithContent {
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(Offset.Zero, this.size), grayscale)
        try { drawContent() } finally { canvas.restore() }
    }, contentAlignment = Alignment.Center) {
        Text(emoji, color = tint, fontSize = (size.value * 0.75f).sp, lineHeight = size.value.sp,
            maxLines = 1, softWrap = false)
    }
}

@Composable
private fun EmojiIconButton(value: String?, label: String, enabled: Boolean, onChange: (String?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    HapticIconButton(enabled = enabled, onClick = {
        keyboard?.hide()
        open = true
    }) {
        Box(Modifier.semantics {
            contentDescription = label
            if (value != null) stateDescription = value
        }) {
            if (value.isNullOrBlank()) Icon(Icons.Outlined.EmojiEmotions, null, tint = Muted)
            else EmojiIcon(value, Accent, size = 24.dp)
        }
    }
    if (open) {
        Dialog(
            onDismissRequest = { open = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
                val gridHeight = minOf(280.dp, maxHeight * .55f)
                Spacer(Modifier.matchParentSize().clickable { open = false })
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().threadGlassOverlay(0.dp, Paper),
                    color = overlayContainerColor(Tile),
                    contentColor = Ink
                ) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Choose an icon", Modifier.weight(1f), fontFamily = ManropeFamily)
                            if (value != null) {
                                HapticTextButton(onClick = { onChange(null); open = false }) {
                                    Text("Remove", color = Muted)
                                }
                            }
                            HapticTextButton(onClick = { open = false }) { Text("Close", color = Accent) }
                        }
                        AndroidView(
                            factory = { context -> EmojiPickerView(context).apply { emojiGridColumns = 8 } },
                            modifier = Modifier.fillMaxWidth().height(gridHeight),
                            update = { picker ->
                                picker.setOnEmojiPickedListener {
                                    onChange(it.emoji)
                                    open = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ItemIconTitle(emoji: String?, modifier: Modifier = Modifier, title: @Composable () -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!emoji.isNullOrBlank()) EmojiIcon(emoji, Accent, size = 26.dp)
        Box(Modifier.weight(1f, fill = false)) { title() }
    }
}

@Composable
internal fun IconTitleRow(
    icon: String?,
    label: String,
    enabled: Boolean = true,
    onIconChange: (String?) -> Unit,
    title: @Composable () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EmojiIconButton(icon, label, enabled, onIconChange)
        Box(Modifier.weight(1f, fill = false)) { title() }
    }
}
