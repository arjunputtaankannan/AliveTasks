package com.example.alivetasks.ui.text

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

internal enum class NoteBodyKind { PARAGRAPH, HEADING, CHECKLIST, BULLET, NUMBERED, QUOTE, DIVIDER, CODE, IMAGE, LINK }
internal data class NoteBodyBlock(val kind: NoteBodyKind, val text: String, val url: String? = null, val checked: Boolean = false, val line: Int = -1, val level: Int = 0)

internal val ChecklistPrefix = Regex("""^(\s*)(?:- )?\[( |x|X)](?: |$)""")
internal val HeadingPrefix = Regex("""^(#{1,3}) """)
internal val NoteInlinePattern = Regex("""\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|(?<!\*)\*(.+?)(?<!\*)\*(?!\*)|~~(.+?)~~|<u>(.+?)</u>|`([^`\n]+)`|!\[([^]]*)]\([^)]*\)|\[([^]]+)]\(([^)]*)\)""")
internal val NoteImageBlockPattern = Regex("!\\[([^]]*)]\\(([^)]+)\\)")
internal val NoteLinkBlockPattern = Regex("^\\[([^]]+)]\\(([^)]+)\\)")
private val NumberedPrefix = Regex("""^\d+\. """)

internal fun parseNoteBody(content: String): List<NoteBodyBlock> = buildList {
    var inFence = false
    val code = StringBuilder()
    content.lineSequence().forEachIndexed { index, rawLine ->
        val line = rawLine.trim()
        if (line.startsWith("```")) {
            if (inFence) {
                add(NoteBodyBlock(NoteBodyKind.CODE, code.toString().trimEnd('\n')))
                code.clear()
                inFence = false
            } else inFence = true
            return@forEachIndexed
        }
        if (inFence) { code.append(rawLine).append('\n'); return@forEachIndexed }
        if (line.isBlank()) return@forEachIndexed
        val check = ChecklistPrefix.find(line)
        val heading = HeadingPrefix.find(line)
        when {
            check != null -> add(NoteBodyBlock(NoteBodyKind.CHECKLIST, line.substring(check.range.last + 1).trim(), checked = check.groupValues[2] != " ", line = index))
            heading != null -> add(NoteBodyBlock(NoteBodyKind.HEADING, line.substring(heading.range.last + 1).trim(), level = heading.groupValues[1].length))
            line.matches(Regex("^-{3,}$")) -> add(NoteBodyBlock(NoteBodyKind.DIVIDER, ""))
            line.startsWith("> ") -> add(NoteBodyBlock(NoteBodyKind.QUOTE, line.removePrefix("> ").trim()))
            line.startsWith("• ") || (line.startsWith("- ") && !line.startsWith("---")) -> add(NoteBodyBlock(NoteBodyKind.BULLET, line.removePrefix("• ").removePrefix("- ").trim()))
            NumberedPrefix.containsMatchIn(line) -> add(NoteBodyBlock(NoteBodyKind.NUMBERED, line))
            else -> {
                val image = NoteImageBlockPattern.find(line)
                val link = NoteLinkBlockPattern.matchEntire(line)
                when {
                    image != null -> {
                        val before = line.substring(0, image.range.first).trim()
                        val after = line.substring(image.range.last + 1).trim()
                        if (before.isNotBlank()) add(NoteBodyBlock(NoteBodyKind.PARAGRAPH, before))
                        add(NoteBodyBlock(NoteBodyKind.IMAGE, image.groupValues[1].ifBlank { "Image" }, image.groupValues[2]))
                        if (after.isNotBlank()) add(NoteBodyBlock(NoteBodyKind.PARAGRAPH, after))
                    }
                    link != null -> add(NoteBodyBlock(NoteBodyKind.LINK, link.groupValues[1], link.groupValues[2]))
                    else -> add(NoteBodyBlock(NoteBodyKind.PARAGRAPH, line))
                }
            }
        }
    }
    if (inFence) add(NoteBodyBlock(NoteBodyKind.CODE, code.toString().trimEnd('\n')))
}

internal fun mergeInlineStyle(parent: SpanStyle, child: SpanStyle): SpanStyle {
    val decorations = listOfNotNull(parent.textDecoration, child.textDecoration)
    return parent.merge(child).copy(textDecoration = when (decorations.size) {
        0 -> null
        1 -> decorations.single()
        else -> TextDecoration.combine(decorations)
    })
}

private fun appendNoteInline(builder: AnnotatedString.Builder, source: String, accent: Color, inheritedStyle: SpanStyle) {
    fun appendStyled(value: String) {
        if (value.isNotEmpty()) { builder.pushStyle(inheritedStyle); builder.append(value); builder.pop() }
    }
    var cursor = 0
    NoteInlinePattern.findAll(source).forEach { match ->
        if (match.range.first < cursor) return@forEach
        appendStyled(source.substring(cursor, match.range.first))
        when {
            match.groups[1] != null -> appendNoteInline(builder, match.groups[1]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)))
            match.groups[2] != null -> appendNoteInline(builder, match.groups[2]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(fontWeight = FontWeight.Bold)))
            match.groups[3] != null -> appendNoteInline(builder, match.groups[3]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(fontStyle = FontStyle.Italic)))
            match.groups[4] != null -> appendNoteInline(builder, match.groups[4]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(textDecoration = TextDecoration.LineThrough)))
            match.groups[5] != null -> appendNoteInline(builder, match.groups[5]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(textDecoration = TextDecoration.Underline)))
            match.groups[6] != null -> appendNoteInline(builder, match.groups[6]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x223e5cb8))))
            match.groups[7] != null -> appendStyled("▧ ${match.groups[7]!!.value.ifBlank { "Image" }}")
            else -> {
                val url = match.groups[9]?.value.orEmpty()
                val link = url.startsWith("https://", true) || url.startsWith("http://", true)
                builder.pushStringAnnotation("URL", url)
                if (link) builder.pushLink(LinkAnnotation.Url(url))
                appendNoteInline(builder, match.groups[8]!!.value, accent, mergeInlineStyle(inheritedStyle, SpanStyle(color = accent, textDecoration = TextDecoration.Underline)))
                if (link) builder.pop()
                builder.pop()
            }
        }
        cursor = match.range.last + 1
    }
    appendStyled(source.substring(cursor))
}

internal fun noteRichText(source: String, accent: Color): AnnotatedString = buildAnnotatedString {
    appendNoteInline(this, source, accent, SpanStyle())
}
