package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EmojiIconButton(value: String?, label: String, enabled: Boolean = true, onChange: (String?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    HapticIconButton(enabled = enabled, onClick = {
        keyboard?.hide()
        open = true
    }) {
        val iconModifier = Modifier.semantics { if (value != null) stateDescription = value }
        Box(iconModifier, contentAlignment = Alignment.Center) {
            if (value.isNullOrBlank()) Icon(Icons.Outlined.EmojiEmotions, label, tint = Muted)
            else Box(Modifier.semantics { this.contentDescription = label }) { EmojiIcon(value, Accent, size = 24.dp) }
        }
    }
    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = if (LocalHomeGlass.current) androidx.compose.ui.graphics.Color.Transparent else Paper
        ) {
            Column(Modifier.fillMaxWidth().threadGlassOverlay(24.dp, Paper).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Choose an icon", Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
                    if (value != null) HapticTextButton(onClick = { onChange(null); open = false }) {
                        Text("Remove icon", color = Muted)
                    }
                }
                AndroidView(
                    factory = { context -> EmojiPickerView(context).apply { emojiGridColumns = 8 } },
                    modifier = Modifier.fillMaxWidth().height(280.dp),
                    update = { picker -> picker.setOnEmojiPickedListener {
                        onChange(it.emoji)
                        open = false
                    } }
                )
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        EmojiIconButton(icon, label, enabled, onIconChange)
        Box(Modifier.weight(1f)) { title() }
    }
}
