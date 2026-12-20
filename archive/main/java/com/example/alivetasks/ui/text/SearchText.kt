package com.example.alivetasks.ui.text

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** Builds display text with every case-insensitive occurrence of the query highlighted. */
fun highlightSearchMatches(
    text: String,
    query: String,
    highlightBackground: Color,
    highlightForeground: Color
): AnnotatedString {
    val term = query.trim()
    if (term.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val matchStart = text.indexOf(term, startIndex = cursor, ignoreCase = true)
            if (matchStart < 0) break
            append(text.substring(cursor, matchStart))
            val matchEnd = matchStart + term.length
            withStyle(
                SpanStyle(
                    color = highlightForeground,
                    background = highlightBackground,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append(text.substring(matchStart, matchEnd))
            }
            cursor = matchEnd
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
}

/** Keeps a matching phrase visible when the result card can only show a short preview. */
fun searchTextSnippet(text: String, query: String, maxChars: Int = 92): String {
    val source = text.trim().replace(Regex("\\s+"), " ")
    val limit = maxOf(maxChars, query.trim().length + 12)
    if (source.length <= limit || query.isBlank()) return source.take(limit).trimEnd()

    val matchStart = source.indexOf(query.trim(), ignoreCase = true)
    if (matchStart < 0) return source.take(limit).trimEnd() + "…"

    val start = (matchStart - limit / 3).coerceAtLeast(0)
    val end = (start + limit).coerceAtMost(source.length)
    return buildString {
        if (start > 0) append("…")
        append(source.substring(start, end).trim())
        if (end < source.length) append("…")
    }
}
