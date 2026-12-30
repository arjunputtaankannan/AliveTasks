package com.example.alivetasks.ui.notes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.text.NoteEditorColors
import com.example.alivetasks.ui.text.SlashAction
import com.example.alivetasks.ui.text.applySlashAction
import com.example.alivetasks.ui.text.continueNoteList
import com.example.alivetasks.ui.text.moveTrailingSpaceOutsideInlineFormat
import com.example.alivetasks.ui.text.noteMarkdownVisualTransformation
import com.example.alivetasks.ui.text.slashQueryOf

@Composable
internal fun NoteBodyEditor(
    body: TextFieldValue,
    onChange: (TextFieldValue) -> Unit,
    preview: Boolean,
    enabled: Boolean,
    insertLink: () -> Unit,
    insertImage: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    placeholder: String = "Add details",
    parentScrolls: Boolean = false,
    onFocusChange: (Boolean) -> Unit = {},
    error: String? = null
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (preview) {
            Column(if (parentScrolls) Modifier else Modifier.verticalScroll(rememberScrollState())) {
                NoteBlocks(body.text)
            }
        } else {
            val colors = NoteEditorColors(Accent, Muted, Tile)
            val formatting = remember(colors) { noteMarkdownVisualTransformation(24, colors) }
            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
            val updateText: (TextFieldValue) -> Unit = {
                onChange(continueNoteList(body, moveTrailingSpaceOutsideInlineFormat(body, it)))
            }
            // A scrollable parent measures children without a height limit, so size the field from its content there.
            val editorSize = if (parentScrolls) Modifier else Modifier.weight(1f, fill = false)
            Box(Modifier.fillMaxWidth().then(editorSize).protectTextDrag()) {
                androidx.compose.foundation.text.BasicTextField(body, updateText,
                    Modifier.fillMaxWidth().then(fieldModifier).onFocusChanged { onFocusChange(it.isFocused) }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown || !body.selection.collapsed ||
                                event.isShiftPressed || event.isAltPressed || event.isCtrlPressed ||
                                event.isMetaPressed || !enabled) return@onPreviewKeyEvent false
                            val down = event.key == Key.DirectionDown
                            if (!down && event.key != Key.DirectionUp) return@onPreviewKeyEvent false
                            val lines = layout ?: return@onPreviewKeyEvent false
                            val visible = formatting.filter(body.annotatedString)
                            if (lines.layoutInput.text.text != visible.text.text) return@onPreviewKeyEvent false
                            // Arrow keys move through displayed lines, not hidden URLs and markup.
                            val caret = visible.offsetMapping.originalToTransformed(body.selection.start)
                            val target = lines.getLineForOffset(caret) + if (down) 1 else -1
                            val next = when {
                                target < 0 -> 0
                                target >= lines.lineCount -> visible.text.length
                                else -> lines.getOffsetForPosition(Offset(lines.getCursorRect(caret).left,
                                    (lines.getLineTop(target) + lines.getLineBottom(target)) / 2f))
                            }
                            onChange(body.copy(selection = TextRange(visible.offsetMapping.transformedToOriginal(next)),
                                composition = null))
                            true
                        },
                    onTextLayout = { layout = it },
                    enabled = enabled, minLines = 3, visualTransformation = formatting,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = PrimaryFontFamily,
                        fontSize = 15.sp, lineHeight = 22.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Accent),
                    decorationBox = { input ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 8.dp)) {
                            if (body.text.isEmpty()) BodyCaption(placeholder)
                            input()
                        }
                    })
            }
            if (enabled) slashQueryOf(body)?.let { query ->
                val options = SlashAction.entries.filter {
                    (it != SlashAction.IMAGE || insertImage != null) &&
                        it.name.replace('_', ' ').contains(query, ignoreCase = true)
                }
                if (options.isNotEmpty()) CommandStrip {
                    options.forEach { action ->
                        Command(action.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercaseChar)) {
                            onChange(applySlashAction(body, action))
                            when (action) {
                                SlashAction.LINK -> insertLink()
                                SlashAction.IMAGE -> insertImage?.invoke()
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
        error?.let { Text(it, color = RailRed) }
    }
}
