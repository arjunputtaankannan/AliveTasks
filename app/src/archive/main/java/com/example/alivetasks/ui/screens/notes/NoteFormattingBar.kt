package com.example.alivetasks.ui.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

object MarkdownFormatter {

    fun toggleWrap(value: TextFieldValue, prefix: String, suffix: String): TextFieldValue {
        val text = value.text
        val sel = value.selection
        val start = sel.min
        val end = sel.max

        return if (start != end) {
            val selected = text.substring(start, end)
            if (selected.startsWith(prefix) && selected.endsWith(suffix) && selected.length >= prefix.length + suffix.length) {
                // Unwrap
                val unwrapped = selected.substring(prefix.length, selected.length - suffix.length)
                val newText = text.substring(0, start) + unwrapped + text.substring(end)
                TextFieldValue(newText, TextRange(start, start + unwrapped.length))
            } else {
                // Wrap
                val wrapped = prefix + selected + suffix
                val newText = text.substring(0, start) + wrapped + text.substring(end)
                TextFieldValue(newText, TextRange(start + prefix.length, end + prefix.length))
            }
        } else {
            // Empty selection: insert wrappers and place cursor inside
            val newText = text.substring(0, start) + prefix + suffix + text.substring(end)
            TextFieldValue(newText, TextRange(start + prefix.length))
        }
    }

    fun toggleLinePrefix(value: TextFieldValue, prefix: String): TextFieldValue {
        val text = value.text
        val sel = value.selection
        val start = sel.min
        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', start).let { if (it == -1) text.length else it }
        val currentLine = text.substring(lineStart, lineEnd)

        return if (currentLine.startsWith(prefix)) {
            // Remove prefix
            val newText = text.substring(0, lineStart) + text.substring(lineStart + prefix.length)
            val newCursor = (start - prefix.length).coerceAtLeast(lineStart).coerceAtMost(newText.length)
            TextFieldValue(newText, TextRange(newCursor))
        } else {
            // Add prefix
            val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
            val newCursor = (start + prefix.length).coerceAtMost(newText.length)
            TextFieldValue(newText, TextRange(newCursor))
        }
    }

    fun insertDivider(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val sel = value.selection
        val start = sel.min
        val end = sel.max
        val divider = if (start > 0 && text[start - 1] != '\n') "\n\n---\n\n" else "\n---\n\n"
        val newText = text.substring(0, start) + divider + text.substring(end)
        val newCursor = start + divider.length
        return TextFieldValue(newText, TextRange(newCursor))
    }
}

@Composable
fun NoteFormattingBar(
    contentValue: TextFieldValue,
    onContentValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardSurfaceSubtle,
        border = colors.cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // H1 (Heading 1)
            FormattingActionPill(
                label = "H1",
                contentDescription = "Heading 1",
                onClick = { onContentValueChange(MarkdownFormatter.toggleLinePrefix(contentValue, "# ")) }
            ) {
                Text(
                    text = "H1",
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp,
                    color = colors.textPrimary
                )
            }

            // H2 (Heading 2)
            FormattingActionPill(
                label = "H2",
                contentDescription = "Heading 2",
                onClick = { onContentValueChange(MarkdownFormatter.toggleLinePrefix(contentValue, "## ")) }
            ) {
                Text(
                    text = "H2",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colors.textPrimary
                )
            }

            // Divider vertical separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(colors.cardBorder.brush)
            )

            // Bold (B)
            FormattingActionPill(
                label = "B",
                contentDescription = "Bold",
                onClick = { onContentValueChange(MarkdownFormatter.toggleWrap(contentValue, "**", "**")) }
            ) {
                Text(
                    text = "B",
                    fontWeight = FontWeight.Black,
                    fontSize = 14.5.sp,
                    color = colors.textPrimary
                )
            }

            // Italic (I)
            FormattingActionPill(
                label = "I",
                contentDescription = "Italic",
                onClick = { onContentValueChange(MarkdownFormatter.toggleWrap(contentValue, "*", "*")) }
            ) {
                Text(
                    text = "I",
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = colors.textPrimary
                )
            }

            // Strikethrough (S)
            FormattingActionPill(
                label = "S",
                contentDescription = "Strikethrough",
                onClick = { onContentValueChange(MarkdownFormatter.toggleWrap(contentValue, "~~", "~~")) }
            ) {
                Text(
                    text = "S",
                    textDecoration = TextDecoration.LineThrough,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = colors.textPrimary
                )
            }

            // Divider vertical separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(colors.cardBorder.brush)
            )

            // Checklist
            FormattingActionPill(
                label = "Checklist",
                contentDescription = "Checklist",
                onClick = { onContentValueChange(MarkdownFormatter.toggleLinePrefix(contentValue, "- [ ] ")) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Transparent)
                            .then(Modifier.clip(RoundedCornerShape(3.dp))),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.2.dp, colors.textPrimary),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ModernIcons.Check,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bullet List
            FormattingActionPill(
                label = "Bullets",
                contentDescription = "Bullet List",
                onClick = { onContentValueChange(MarkdownFormatter.toggleLinePrefix(contentValue, "• ")) }
            ) {
                Text(
                    text = "•—",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = colors.textPrimary
                )
            }

            // Numbered List
            FormattingActionPill(
                label = "Numbers",
                contentDescription = "Numbered List",
                onClick = { onContentValueChange(MarkdownFormatter.toggleLinePrefix(contentValue, "1. ")) }
            ) {
                Text(
                    text = "1.",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colors.textPrimary
                )
            }

            // Divider vertical separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(colors.cardBorder.brush)
            )

            // Quote
            FormattingActionPill(
                label = "Quote",
                contentDescription = "Quote",
                onClick = { onContentValueChange(MarkdownFormatter.toggleLinePrefix(contentValue, "> ")) }
            ) {
                Text(
                    text = "”",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = colors.textPrimary
                )
            }

            // Code
            FormattingActionPill(
                label = "Code",
                contentDescription = "Inline Code",
                onClick = {
                    val selText = if (contentValue.selection.min != contentValue.selection.max) {
                        contentValue.text.substring(contentValue.selection.min, contentValue.selection.max)
                    } else ""
                    if (selText.contains("\n")) {
                        onContentValueChange(MarkdownFormatter.toggleWrap(contentValue, "```\n", "\n```"))
                    } else {
                        onContentValueChange(MarkdownFormatter.toggleWrap(contentValue, "`", "`"))
                    }
                }
            ) {
                Text(
                    text = "</>",
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = colors.textPrimary
                )
            }

            // Horizontal Divider
            FormattingActionPill(
                label = "Divider",
                contentDescription = "Horizontal Rule",
                onClick = { onContentValueChange(MarkdownFormatter.insertDivider(contentValue)) }
            ) {
                Text(
                    text = "——",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun FormattingActionPill(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = colors.secondaryPillBackground,
        border = colors.secondaryPillBorder,
        modifier = Modifier.size(width = 38.dp, height = 34.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
