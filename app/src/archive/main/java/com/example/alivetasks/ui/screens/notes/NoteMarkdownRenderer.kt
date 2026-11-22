package com.example.alivetasks.ui.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

@Composable
fun NoteMarkdownRenderer(
    content: String,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val lines = content.lines()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        var inCodeBlock = false
        val codeBlockBuffer = StringBuilder()

        for (line in lines) {
            val trimmed = line.trim()

            // Code block toggle (```)
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    // Render accumulated code block
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = codeBlockBuffer.toString().trimEnd(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    codeBlockBuffer.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                continue
            }

            if (inCodeBlock) {
                codeBlockBuffer.append(line).append("\n")
                continue
            }

            // Horizontal Divider (---)
            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = colors.dividerColor
                )
                continue
            }

            // Header 1 (# ...)
            if (trimmed.startsWith("# ")) {
                val headerText = trimmed.removePrefix("# ").trim()
                Text(
                    text = renderInlineMarkdown(headerText, colors.textPrimary),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        lineHeight = 28.sp
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                )
                continue
            }

            // Header 2 (## ...)
            if (trimmed.startsWith("## ")) {
                val headerText = trimmed.removePrefix("## ").trim()
                Text(
                    text = renderInlineMarkdown(headerText, colors.textPrimary),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                )
                continue
            }

            // Header 3 (### ...)
            if (trimmed.startsWith("### ")) {
                val headerText = trimmed.removePrefix("### ").trim()
                Text(
                    text = renderInlineMarkdown(headerText, colors.textPrimary),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 6.dp)
                )
                continue
            }

            // Blockquote (> ...)
            if (trimmed.startsWith("> ")) {
                val quoteText = trimmed.removePrefix("> ").trim()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(24.dp)
                            .background(colors.actionPillBackground, RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = renderInlineMarkdown(quoteText, colors.textSecondary),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontStyle = FontStyle.Italic,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        color = colors.textSecondary
                    )
                }
                continue
            }

            // Checklist item (- [ ] or - [x])
            if (trimmed.startsWith("- [ ]") || trimmed.startsWith("- [x]") || trimmed.startsWith("- [X]")) {
                val isChecked = trimmed.startsWith("- [x]", ignoreCase = true)
                val itemText = trimmed.substring(5).trim()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isChecked) colors.actionPillBackground else Color.Transparent,
                        border = if (isChecked) null else BorderStroke(1.5.dp, colors.textMuted),
                        modifier = Modifier.size(17.dp)
                    ) {
                        if (isChecked) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ModernIcons.Check,
                                    contentDescription = null,
                                    tint = colors.actionPillContent,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = renderInlineMarkdown(itemText, if (isChecked) colors.textMuted else colors.textPrimary),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isChecked) colors.textMuted else colors.textPrimary
                    )
                }
                continue
            }

            // Bullet list item (• ... or - ...)
            if (trimmed.startsWith("• ") || (trimmed.startsWith("- ") && !trimmed.startsWith("---"))) {
                val itemText = if (trimmed.startsWith("• ")) trimmed.removePrefix("• ").trim() else trimmed.removePrefix("- ").trim()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = colors.actionPillBackground
                    )
                    Text(
                        text = renderInlineMarkdown(itemText, colors.textPrimary),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 23.sp
                        ),
                        color = colors.textPrimary
                    )
                }
                continue
            }

            // Numbered list item (e.g. 1. ...)
            val numberedMatch = Regex("^(\\d+)\\.\\s+(.*)$").find(trimmed)
            if (numberedMatch != null) {
                val num = numberedMatch.groupValues[1]
                val itemText = numberedMatch.groupValues[2]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$num.",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.actionPillBackground,
                        modifier = Modifier.widthIn(min = 18.dp)
                    )
                    Text(
                        text = renderInlineMarkdown(itemText, colors.textPrimary),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 23.sp
                        ),
                        color = colors.textPrimary
                    )
                }
                continue
            }

            // Blank line
            if (trimmed.isEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                continue
            }

            // Standard paragraph with inline formatting
            Text(
                text = renderInlineMarkdown(line, colors.textPrimary),
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 25.sp,
                    fontSize = 15.5.sp
                ),
                color = colors.textPrimary
            )
        }
    }
}

/**
 * Parses inline markdown: **bold**, *italic*, ~~strikethrough~~, and `code`.
 */
private fun renderInlineMarkdown(rawText: String, defaultColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        val len = rawText.length

        while (idx < len) {
            // Bold: **text**
            if (idx + 1 < len && rawText[idx] == '*' && rawText[idx + 1] == '*') {
                val closing = rawText.indexOf("**", idx + 2)
                if (closing != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = defaultColor)) {
                        append(rawText.substring(idx + 2, closing))
                    }
                    idx = closing + 2
                    continue
                }
            }

            // Strikethrough: ~~text~~
            if (idx + 1 < len && rawText[idx] == '~' && rawText[idx + 1] == '~') {
                val closing = rawText.indexOf("~~", idx + 2)
                if (closing != -1) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = defaultColor)) {
                        append(rawText.substring(idx + 2, closing))
                    }
                    idx = closing + 2
                    continue
                }
            }

            // Italic: *text*
            if (rawText[idx] == '*') {
                val closing = rawText.indexOf('*', idx + 1)
                if (closing != -1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = defaultColor)) {
                        append(rawText.substring(idx + 1, closing))
                    }
                    idx = closing + 1
                    continue
                }
            }

            // Inline Code: `text`
            if (rawText[idx] == '`') {
                val closing = rawText.indexOf('`', idx + 1)
                if (closing != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            background = Color(0x1F808080)
                        )
                    ) {
                        append(" ${rawText.substring(idx + 1, closing)} ")
                    }
                    idx = closing + 1
                    continue
                }
            }

            append(rawText[idx])
            idx++
        }
    }
}
