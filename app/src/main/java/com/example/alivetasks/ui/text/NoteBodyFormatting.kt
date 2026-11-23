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
internal val NoteImageBlockPattern = Regex("""!\[([^\[\]\n]*)]\(([^()\s]+)\)""")
internal val NoteLinkBlockPattern = Regex("^\\[([^]]+)]\\(([^)]+)\\)")
private val NumberedPrefix = Regex("""^\d+\. """)

internal data class NoteReadingBody(val markdown: String, val hasDamagedFormatting: Boolean)

private val BrokenImageAddress = Regex("""(?i)(?:content://|(?:\w+/)?image%3a)""")
private val OrphanLinkSyntax = Regex("""(?i)^\s*(?:]\((?:url|link)\))+""")
private val EmptyCheckbox = Regex("""^\s*(?:[-•]\s*)?(?:\[\s*]\s*)+\s*$""")
private val PlaceholderTarget = Regex("""(?i)^\s*(?:!\[[^\]]*]|\[[^\]]*])\((?:url|link)\)\s*$""")

// Keep line numbers aligned with storage so a displayed checklist item still updates its source line.
internal fun noteReadingBody(source: String): NoteReadingBody {
    var damaged = false
    var inCode = false
    val markdown = source.lineSequence().joinToString("\n") { line ->
        if (line.trimStart().startsWith("```")) {
            inCode = !inCode
            return@joinToString line
        }
        if (inCode) return@joinToString line
        val validImages = NoteImageBlockPattern.findAll(line).map { it.range }.toList()
        val badImage = Regex("""!\[""").findAll(line).firstOrNull { start -> validImages.none { start.range.first in it } }
        val brokenAddress = BrokenImageAddress.findAll(line).firstOrNull { address -> validImages.none { address.range.first in it } }
        val orphan = OrphanLinkSyntax.find(line)
        when {
            PlaceholderTarget.matches(line) || EmptyCheckbox.matches(line) -> {
                damaged = true
                ""
            }
            badImage != null || brokenAddress != null -> {
                damaged = true
                val start = minOf(badImage?.range?.first ?: line.length, brokenAddress?.range?.first ?: line.length)
                val prefix = line.substring(0, start).trimEnd()
                // Retain intact prose before the malformed attachment. The full source stays available.
                if (prefix.any(Char::isWhitespace) && prefix.count(Char::isLetter) >= 8) prefix else ""
            }
            orphan != null -> {
                damaged = true
                line.substring(orphan.range.last + 1).trimStart()
            }
            else -> line
        }
    }
    return NoteReadingBody(markdown, damaged)
}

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

private val LooseInlineMarkers = Regex("""(?<=\p{L})\*{1,3}|\*{1,3}(?=\p{L})""")
private val InlineEmptyCheckbox = Regex("""\[\s*]""")

private fun appendNoteInline(builder: AnnotatedString.Builder, source: String, accent: Color, inheritedStyle: SpanStyle,
                             hideLooseMarkers: Boolean = false) {
    fun appendStyled(value: String) {
        val text = if (hideLooseMarkers) value.replace(LooseInlineMarkers, "").replace(InlineEmptyCheckbox, "☐") else value
        if (text.isNotEmpty()) { builder.pushStyle(inheritedStyle); builder.append(text); builder.pop() }
    }
    fun appendChild(value: String, style: SpanStyle, clean: Boolean = hideLooseMarkers) {
        appendNoteInline(builder, value, accent, mergeInlineStyle(inheritedStyle, style), clean)
    }
    var cursor = 0
    NoteInlinePattern.findAll(source).forEach { match ->
        if (match.range.first < cursor) return@forEach
        appendStyled(source.substring(cursor, match.range.first))
        when {
            match.groups[1] != null -> appendChild(match.groupValues[1], SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
            match.groups[2] != null -> appendChild(match.groupValues[2], SpanStyle(fontWeight = FontWeight.Bold))
            match.groups[3] != null -> appendChild(match.groupValues[3], SpanStyle(fontStyle = FontStyle.Italic))
            match.groups[4] != null -> appendChild(match.groupValues[4], SpanStyle(textDecoration = TextDecoration.LineThrough))
            match.groups[5] != null -> appendChild(match.groupValues[5], SpanStyle(textDecoration = TextDecoration.Underline))
            match.groups[6] != null -> appendChild(match.groupValues[6], SpanStyle(fontFamily = FontFamily.Monospace,
                background = Color(0x223e5cb8)), clean = false)
            match.groups[7] != null -> appendStyled("▧ ${match.groups[7]!!.value.ifBlank { "Image" }}")
            else -> {
                val url = match.groups[9]?.value.orEmpty()
                val link = url.startsWith("https://", true) || url.startsWith("http://", true)
                builder.pushStringAnnotation("URL", url)
                if (link) builder.pushLink(LinkAnnotation.Url(url))
                appendChild(match.groupValues[8], SpanStyle(color = accent, textDecoration = TextDecoration.Underline))
                if (link) builder.pop()
                builder.pop()
            }
        }
        cursor = match.range.last + 1
    }
    appendStyled(source.substring(cursor))
}

internal fun noteRichText(source: String, accent: Color, hideLooseMarkers: Boolean = false): AnnotatedString = buildAnnotatedString {
    appendNoteInline(this, source, accent, SpanStyle(), hideLooseMarkers)
}
