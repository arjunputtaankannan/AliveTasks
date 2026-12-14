package com.example.alivetasks.ui.text

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

// Selection edits and caret mapping adapted from the archived note editor.
internal data class NoteEditorColors(
    val accent: Color = Color.Unspecified,
    val muted: Color = Color.Unspecified,
    val surface: Color = Color.Transparent
)

private val NoteMarkdownImageContentPattern = Regex("!\\[([^]]*)]\\((?:content|https?)://[^)]*\\)")
private val NoteMarkdownImagePattern = Regex("!\\[([^]]*)]\\(([^)]*)\\)")
private val NoteMarkdownLinkPattern = Regex("\\[([^]]+)]\\(([^)]*)\\)")
private val NoteMarkdownBoldItalicPattern = Regex("\\*\\*\\*(.+?)\\*\\*\\*")
private val NoteMarkdownBoldPattern = Regex("\\*\\*(.+?)\\*\\*")
private val NoteMarkdownStrikePattern = Regex("~~(.+?)~~")
private val NoteMarkdownUnderlinePattern = Regex("<u>(.+?)</u>")
private val NoteMarkdownInlineCodePattern = Regex("`([^`\\n]+)`")
private val NoteMarkdownItalicPattern = Regex("(?<!\\*)\\*(.+?)(?<!\\*)\\*(?!\\*)")
private val NoteMarkdownBulletPattern = Regex("(?m)^\\s*[-*]\\s+")
private val NoteMarkdownCheckboxPattern = Regex("(?m)^\\s*\\[(?: |x|X)]\\s*")

private val NoteChecklistPreviewPattern = Regex("""(?m)^[ \t]*(?:[-*•][ \t]+)?\[( |x|X)](?:[ \t]|$)""")
private val NoteBlockPreviewPattern = Regex("""(?m)^(?:#{1,3} |> )""")
private val NoteDividerPreviewPattern = Regex("""(?m)^-{3,}[ \t]*$""")
private val NoteFencePreviewPattern = Regex("""(?m)^[ \t]*```.*$""")

private fun noteReadableMarkdown(source: String): String = source
    .replace(NoteFencePreviewPattern, "")
    .replace(NoteDividerPreviewPattern, "")
    .replace(NoteBlockPreviewPattern, "")
    .replace(NoteMarkdownImageContentPattern, "▧ $1")
    .replace(NoteMarkdownImagePattern, "▧ $1")
    .replace(NoteMarkdownLinkPattern, "$1")
    .replace(NoteMarkdownBoldItalicPattern, "$1")
    .replace(NoteMarkdownBoldPattern, "$1")
    .replace(NoteMarkdownItalicPattern, "$1")
    .replace(NoteMarkdownStrikePattern, "$1")
    .replace(NoteMarkdownUnderlinePattern, "$1")
    .replace(NoteMarkdownInlineCodePattern, "$1")
    .replace(NoteChecklistPreviewPattern) { if (it.groupValues[1] == " ") "☐ " else "☑ " }
    .replace(NoteMarkdownBulletPattern, "• ")
    .replace(NoteMarkdownCheckboxPattern, "☐ ")


// ---- 1. shared patterns + line helpers ---------------------------------------------
// Canonical stored formats:  "- item"   "- [ ] item"   "- [x] item"   **bold**   *italic*
// Legacy "• item" and "[ ] item" (what the old toolbar inserted) are still read and normalised on toggle.

private val BulletPrefix = Regex("""^(\s*)(?:- |• )""")
private val QuotePrefix = Regex("""^> """)

private enum class LineKind { NONE, BULLET, CHECK }

/** Returns the list kind of [line] and the length of its prefix (indent included). */
private fun lineKind(line: String): Pair<LineKind, Int> {
    ChecklistPrefix.find(line)?.let { return LineKind.CHECK to (it.range.last + 1) }
    BulletPrefix.find(line)?.let { return LineKind.BULLET to (it.range.last + 1) }
    return LineKind.NONE to 0
}

private fun blockPrefixLen(line: String): Int {
    val (kind, prefix) = lineKind(line)
    if (kind != LineKind.NONE) return prefix
    HeadingPrefix.find(line)?.let { return it.range.last + 1 }
    QuotePrefix.find(line)?.let { return it.range.last + 1 }
    return 0
}

private fun fenceRanges(text: String): List<Pair<Int, Int>> {
    val result = mutableListOf<Pair<Int, Int>>()
    var open = -1
    var pos = 0
    while (true) {
        val newline = text.indexOf('\n', pos)
        val end = if (newline < 0) text.length else newline
        if (text.substring(pos, end).trimStart().startsWith("```")) {
            if (open < 0) open = pos else { result += open to end; open = -1 }
        }
        if (newline < 0) break
        pos = newline + 1
    }
    if (open >= 0) result += open to text.length
    return result
}

private fun isInFence(text: String, offset: Int): Boolean = fenceRanges(text).any { offset >= it.first && offset <= it.second }

private val NoteEditorTokenPattern = Regex(
    """^([ \t]*)(?:- )?\[( |x|X)](?: |$)|^[ \t]*[-•] |\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|(?<!\*)\*(.+?)(?<!\*)\*(?!\*)|~~(.+?)~~|<u>(.+?)</u>|`([^`\n]+)`|!\[([^]]*)]\([^)]*\)|\[([^]]+)]\([^)]*\)|^(#{1,3}) |^(>) |^(---)[ \t]*$""",
    RegexOption.MULTILINE
)
// groups: 1 indent, 2 check char, 3 bold+italic, 4 bold, 5 italic, 6 strike, 7 underline, 8 inline code, 9 image alt, 10 link, 11 heading, 12 quote, 13 divider

// groups: 1 bold+italic, 2 bold, 3 italic, 4 strike, 5 underline, 6 inline code, 7 image alt, 8 link text, 9 url

// ---- 2. visual transformation (editor) ---------------------------------------------
// Fix: the old version mapped offsets proportionally, so the caret could land inside hidden "**"/URL
// text. Now: bold/italic/link content maps 1:1, markers collapse to the nearest edge, and atomic
// tokens (list prefix, checkbox, image) snap to their start/end. List prefixes now render too.

internal fun noteMarkdownVisualTransformation(dividerLength: Int, colors: NoteEditorColors = NoteEditorColors()): VisualTransformation = VisualTransformation { source ->
    val raw = source.text
    val out = AnnotatedString.Builder()
    val s2o = IntArray(raw.length + 1)
    val o2s = ArrayList<Int>(raw.length + 1).apply { add(0) }
    val lineStyles = mutableListOf<Triple<Int, Int, SpanStyle>>()

    fun styled(base: Int, style: SpanStyle?) {
        if (style != null && out.length > base) out.addStyle(style, base, out.length)
    }
    fun identity(start: Int, end: Int, inheritedStyle: SpanStyle? = null) {
        if (end <= start) return
        val base = out.length
        for (i in 0..(end - start)) s2o[start + i] = base + i
        out.append(raw.substring(start, end))
        styled(base, inheritedStyle)
        for (i in 1..(end - start)) o2s.add(start + i)
    }
    fun atomic(start: Int, end: Int, visible: String, style: SpanStyle?, inheritedStyle: SpanStyle = SpanStyle()) {
        val base = out.length
        s2o[start] = base
        for (i in (start + 1)..end) s2o[i] = base + visible.length
        out.append(visible)
        styled(base, if (style == null) inheritedStyle else mergeInlineStyle(inheritedStyle, style))
        for (k in 1..visible.length) o2s.add(if (k * 2 < visible.length) start else end)
    }

    lateinit var tokenize: (Int, Int, SpanStyle) -> Unit
    fun wrappedNested(start: Int, end: Int, prefix: Int, suffix: Int, style: SpanStyle, inheritedStyle: SpanStyle) {
        val base = out.length
        val contentStart = start + prefix
        val contentEnd = end - suffix
        for (i in start..contentStart) s2o[i] = base
        tokenize(contentStart, contentEnd, mergeInlineStyle(inheritedStyle, style))
        val visibleEnd = out.length
        for (i in contentEnd..end) s2o[i] = visibleEnd
        if (o2s.isNotEmpty()) o2s[o2s.lastIndex] = end
    }

    fun lineEnd(from: Int): Int = raw.indexOf('\n', from).let { if (it < 0) raw.length else it }
    tokenize = fun(regionStart: Int, regionEnd: Int, inheritedStyle: SpanStyle) {
        if (regionEnd <= regionStart) return
        val region = raw.substring(regionStart, regionEnd)
        var cursor = regionStart
        NoteEditorTokenPattern.findAll(region).forEach { m ->
            val start = regionStart + m.range.first
            val end = regionStart + m.range.last + 1
            if (start < cursor) return@forEach
            identity(cursor, start, inheritedStyle)
            when {
                m.groups[2] != null -> {
                    val checked = m.groups[2]!!.value != " "
                    atomic(start, end, m.groups[1]!!.value + if (checked) "☑ " else "☐ ",
                        SpanStyle(color = if (checked) colors.accent else colors.muted), inheritedStyle)
                }
                m.groups[3] != null -> wrappedNested(start, end, 3, 3, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), inheritedStyle)
                m.groups[4] != null -> wrappedNested(start, end, 2, 2, SpanStyle(fontWeight = FontWeight.Bold), inheritedStyle)
                m.groups[5] != null -> wrappedNested(start, end, 1, 1, SpanStyle(fontStyle = FontStyle.Italic), inheritedStyle)
                m.groups[6] != null -> wrappedNested(start, end, 2, 2, SpanStyle(textDecoration = TextDecoration.LineThrough), inheritedStyle)
                m.groups[7] != null -> wrappedNested(start, end, 3, 4, SpanStyle(textDecoration = TextDecoration.Underline), inheritedStyle)
                m.groups[8] != null -> wrappedNested(start, end, 1, 1, SpanStyle(fontFamily = FontFamily.Monospace, background = colors.surface), inheritedStyle)
                m.groups[9] != null -> atomic(start, end, "▧ ${m.groups[9]!!.value.ifBlank { "Image" }}", SpanStyle(color = colors.accent), inheritedStyle)
                m.groups[10] != null -> {
                    val label = m.groups[10]!!.value
                    wrappedNested(start, end, 1, end - start - 1 - label.length,
                        SpanStyle(color = colors.accent, textDecoration = TextDecoration.Underline), inheritedStyle)
                }
                m.groups[11] != null -> {
                    val contentStart = end
                    for (i in start..end) s2o[i] = out.length
                    o2s[o2s.lastIndex] = end
                    val size = when (m.groups[11]!!.value.length) { 1 -> 21.sp; 2 -> 18.sp; else -> 16.5.sp }
                    lineStyles += Triple(contentStart, lineEnd(contentStart), mergeInlineStyle(inheritedStyle, SpanStyle(fontSize = size, fontWeight = FontWeight.Bold)))
                }
                m.groups[12] != null -> {
                    atomic(start, end, "▎ ", SpanStyle(color = colors.muted), inheritedStyle)
                    lineStyles += Triple(end, lineEnd(end), mergeInlineStyle(inheritedStyle, SpanStyle(fontStyle = FontStyle.Italic, color = colors.muted)))
                }
                m.groups[13] != null -> atomic(start, end, "─".repeat(dividerLength), SpanStyle(color = colors.muted), inheritedStyle)
                else -> atomic(start, end, m.value.takeWhile { it == ' ' || it == '\t' } + "• ", null, inheritedStyle)
            }
            cursor = end
        }
        identity(cursor, regionEnd, inheritedStyle)
    }

    var cursor = 0
    fenceRanges(raw).forEach { (fenceStart, fenceEnd) ->
        tokenize(cursor, fenceStart, SpanStyle())
        val base = out.length
        identity(fenceStart, fenceEnd)
        if (out.length > base) out.addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = colors.surface), base, out.length)
        cursor = fenceEnd
    }
    tokenize(cursor, raw.length, SpanStyle())
    lineStyles.forEach { (start, end, style) ->
        val transformedStart = s2o[start].coerceIn(0, out.length)
        val transformedEnd = s2o[end].coerceIn(0, out.length)
        if (transformedEnd > transformedStart) out.addStyle(style, transformedStart, transformedEnd)
    }

    TransformedText(
        out.toAnnotatedString(),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = s2o[offset.coerceIn(0, raw.length)].coerceIn(0, out.length)
            override fun transformedToOriginal(offset: Int): Int = o2s[offset.coerceIn(0, o2s.lastIndex)].coerceIn(0, raw.length)
        }
    )
}

// ---- 3. text-edit logic (pure functions) -------------------------------------------

/** Bold/italic. Toggles off when already wrapped, wraps each line separately for multi-line selections. */
internal fun toggleWrap(v: TextFieldValue, marker: String, placeholder: String): TextFieldValue {
    val text = v.text
    val s = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val e = maxOf(v.selection.start, v.selection.end).coerceIn(s, text.length)
    val bold = marker == "**"

    fun nextMarkerCount(current: Int): Int = if (bold) when (current) {
        1 -> 3 // italic -> bold + italic
        2 -> 0 // bold -> plain
        3 -> 1 // bold + italic -> italic
        else -> 2
    } else when (current) {
        1 -> 0 // italic -> plain
        2 -> 3 // bold -> bold + italic
        3 -> 2 // bold + italic -> bold
        else -> 1
    }

    fun formattedRange(replaceStart: Int, replaceEnd: Int, contentStart: Int, contentEnd: Int, target: Int): TextFieldValue {
        val content = text.substring(contentStart, contentEnd)
        val updated = text.substring(0, replaceStart) + "*".repeat(target) + content + "*".repeat(target) + text.substring(replaceEnd)
        val selectedStart = replaceStart + target
        return TextFieldValue(updated, TextRange(selectedStart, selectedStart + content.length))
    }

    // A collapsed caret inside existing Markdown toggles the mark around that word. Otherwise
    // create a selected placeholder so typing replaces the label while retaining the markers.
    if (s == e) {
        val match = NoteInlinePattern.findAll(text).firstOrNull { candidate ->
            val isFormat = candidate.groups[1] != null || candidate.groups[2] != null || candidate.groups[3] != null
            isFormat && s in candidate.range.first..candidate.range.last
        }
        if (match != null) {
            val current = when {
                match.groups[1] != null -> 3
                match.groups[2] != null -> 2
                else -> 1
            }
            val prefix = current
            val contentStart = match.range.first + prefix
            val contentEnd = match.range.last + 1 - prefix
            val target = nextMarkerCount(current)
            val updated = text.substring(0, match.range.first) + "*".repeat(target) +
                text.substring(contentStart, contentEnd) + "*".repeat(target) + text.substring(match.range.last + 1)
            val relativeCaret = (s - contentStart).coerceIn(0, contentEnd - contentStart)
            return TextFieldValue(updated, TextRange(match.range.first + target + relativeCaret))
        }
        val inner = placeholder
        return TextFieldValue(text.replaceRange(s, e, marker + inner + marker), TextRange(s + marker.length, s + marker.length + inner.length))
    }

    val selected = text.substring(s, e)
    if (selected.contains('\n')) {
        val updatedLines = selected.split('\n').map { line ->
            if (line.isBlank()) line else {
                val leading = line.takeWhile { it == '*' }.length
                val trailing = line.takeLastWhile { it == '*' }.length
                val current = if (leading == trailing && leading in 1..3 && line.length >= leading * 2) leading else 0
                val content = if (current == 0) line else line.substring(current, line.length - current)
                val target = nextMarkerCount(current)
                "*".repeat(target) + content + "*".repeat(target)
            }
        }.joinToString("\n")
        return TextFieldValue(text.replaceRange(s, e, updatedLines), TextRange(s, s + updatedLines.length))
    }

    // A selection made over already-rendered formatted text can include its hidden markers.
    // Handle that as well as selections whose markers sit just outside the selected range.
    val selectedLeading = selected.takeWhile { it == '*' }.length
    val selectedTrailing = selected.takeLastWhile { it == '*' }.length
    val selectedIsWrapped = selectedLeading == selectedTrailing && selectedLeading in 1..3 && selected.length >= selectedLeading * 2
    val leadingStars = text.substring(0, s).takeLastWhile { it == '*' }.length
    val trailingStars = text.substring(e).takeWhile { it == '*' }.length
    val current = when {
        selectedIsWrapped -> selectedLeading
        leadingStars == trailingStars && leadingStars in 1..3 -> leadingStars
        else -> 0
    }
    val target = nextMarkerCount(current)
    val replaceStart = if (selectedIsWrapped) s else s - current
    val replaceEnd = if (selectedIsWrapped) e else e + current
    val contentStart = if (selectedIsWrapped) s + current else s
    val contentEnd = if (selectedIsWrapped) e - current else e
    return formattedRange(replaceStart, replaceEnd, contentStart, contentEnd, target)
}

internal fun toggleDelimitedStyle(v: TextFieldValue, opening: String, closing: String, placeholder: String): TextFieldValue {
    val text = v.text
    val start = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val end = maxOf(v.selection.start, v.selection.end).coerceIn(start, text.length)
    if (start == end) {
        val insert = opening + placeholder + closing
        return TextFieldValue(text.replaceRange(start, end, insert), TextRange(start + opening.length, start + opening.length + placeholder.length))
    }
    val selected = text.substring(start, end)
    if (selected.contains('\n')) {
        val formatted = selected.split('\n').joinToString("\n") { line ->
            if (line.isBlank()) line else if (line.length >= opening.length + closing.length &&
                line.startsWith(opening) && line.endsWith(closing)) {
                line.substring(opening.length, line.length - closing.length)
            } else opening + line + closing
        }
        return TextFieldValue(text.replaceRange(start, end, formatted), TextRange(start, start + formatted.length))
    }
    if (selected.length >= opening.length + closing.length && selected.startsWith(opening) && selected.endsWith(closing)) {
        val unwrapped = selected.substring(opening.length, selected.length - closing.length)
        return TextFieldValue(text.replaceRange(start, end, unwrapped), TextRange(start, start + unwrapped.length))
    }
    val alreadyWrapped = start >= opening.length && text.substring(start - opening.length, start) == opening && text.startsWith(closing, end)
    if (alreadyWrapped) {
        val updated = text.removeRange(end, end + closing.length).removeRange(start - opening.length, start)
        val newStart = start - opening.length
        return TextFieldValue(updated, TextRange(newStart, newStart + selected.length))
    }
    val wrapped = opening + selected + closing
    return TextFieldValue(text.replaceRange(start, end, wrapped), TextRange(start + opening.length, start + opening.length + selected.length))
}

/** Bullet / checklist toolbar buttons: act on every line touched by the selection, toggle off if all already have [kind]. */
private fun applyLinePrefix(v: TextFieldValue, kind: LineKind): TextFieldValue {
    val text = v.text
    val selStart = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val selEnd = maxOf(v.selection.start, v.selection.end).coerceIn(selStart, text.length)
    val effEnd = if (selEnd > selStart && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val blockStart = text.lastIndexOf('\n', selStart - 1).let { if (it < 0) 0 else it + 1 }
    val blockEnd = text.indexOf('\n', effEnd).let { if (it < 0) text.length else it }
    val lines = text.substring(blockStart, blockEnd).split('\n')
    val allHave = lines.all { lineKind(it).first == kind }
    val newPrefix = if (kind == LineKind.CHECK) "- [ ] " else "- "

    val out = StringBuilder()
    var oldPos = blockStart
    var newSelStart = -1
    var newSelEnd = -1
    lines.forEachIndexed { i, line ->
        val (k, plen) = lineKind(line)
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val oldPrefixEnd = if (k == LineKind.NONE) indent.length else plen
        val body = line.substring(oldPrefixEnd)
        val prefixText = if (allHave) indent else indent + newPrefix
        val newLineStart = out.length
        out.append(prefixText).append(body)
        fun map(o: Int): Int {
            val rel = o - oldPos
            return newLineStart + if (rel <= oldPrefixEnd) prefixText.length else rel - oldPrefixEnd + prefixText.length
        }
        if (newSelStart < 0 && selStart in oldPos..(oldPos + line.length)) newSelStart = map(selStart)
        if (newSelEnd < 0 && selEnd in oldPos..(oldPos + line.length)) newSelEnd = map(selEnd)
        if (i < lines.lastIndex) out.append('\n')
        oldPos += line.length + 1
    }
    if (newSelStart < 0) newSelStart = out.length
    if (newSelEnd < 0) newSelEnd = out.length
    val updated = text.substring(0, blockStart) + out + text.substring(blockEnd)
    return TextFieldValue(updated, TextRange(blockStart + newSelStart, blockStart + newSelEnd))
}

private fun applyBlockPrefix(v: TextFieldValue, newPrefix: String?): TextFieldValue {
    val text = v.text
    val selStart = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val selEnd = maxOf(v.selection.start, v.selection.end).coerceIn(selStart, text.length)
    val effectiveEnd = if (selEnd > selStart && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val blockStart = text.lastIndexOf('\n', selStart - 1).let { if (it < 0) 0 else it + 1 }
    val blockEnd = text.indexOf('\n', effectiveEnd).let { if (it < 0) text.length else it }
    val lines = text.substring(blockStart, blockEnd).split('\n')
    val keepIndent = newPrefix?.startsWith("- ") == true
    fun has(line: String) = when (newPrefix) {
        null -> false
        "- [ ] " -> lineKind(line).first == LineKind.CHECK
        "- " -> lineKind(line).first == LineKind.BULLET
        else -> line.startsWith(newPrefix)
    }
    val removePrefix = lines.all(::has)
    val output = StringBuilder()
    var oldPosition = blockStart
    var newSelectionStart = -1
    var newSelectionEnd = -1
    lines.forEachIndexed { index, line ->
        val oldPrefixLength = blockPrefixLen(line)
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val newLinePrefix = if (removePrefix) {
            if (keepIndent) indent else ""
        } else {
            (if (keepIndent) indent else "") + (newPrefix ?: "")
        }
        val content = line.substring(oldPrefixLength)
        val newLineStart = output.length
        output.append(newLinePrefix).append(content)
        fun map(offset: Int): Int {
            val relative = offset - oldPosition
            return newLineStart + if (relative <= oldPrefixLength) newLinePrefix.length else relative - oldPrefixLength + newLinePrefix.length
        }
        if (newSelectionStart < 0 && selStart in oldPosition..(oldPosition + line.length)) newSelectionStart = map(selStart)
        if (newSelectionEnd < 0 && selEnd in oldPosition..(oldPosition + line.length)) newSelectionEnd = map(selEnd)
        if (index < lines.lastIndex) output.append('\n')
        oldPosition += line.length + 1
    }
    if (newSelectionStart < 0) newSelectionStart = output.length
    if (newSelectionEnd < 0) newSelectionEnd = output.length
    val updated = text.substring(0, blockStart) + output + text.substring(blockEnd)
    return TextFieldValue(updated, TextRange(blockStart + newSelectionStart, blockStart + newSelectionEnd))
}

private fun insertBlock(v: TextFieldValue, block: String, caretInBlock: Int = block.length + 1): TextFieldValue {
    val text = v.text
    val caret = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', caret).let { if (it < 0) text.length else it }
    val blank = text.substring(lineStart, lineEnd).isBlank()
    val replaceStart = if (blank) lineStart else lineEnd
    val before = if (blank) "" else "\n"
    val after = if (lineEnd >= text.length) "\n" else ""
    val updated = text.substring(0, replaceStart) + before + block + after + text.substring(lineEnd)
    return TextFieldValue(updated, TextRange((replaceStart + before.length + caretInBlock).coerceIn(0, updated.length)))
}

private fun startSlash(v: TextFieldValue): TextFieldValue {
    val text = v.text
    val caret = minOf(v.selection.start, v.selection.end).coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', caret).let { if (it < 0) text.length else it }
    val blank = text.substring(lineStart, lineEnd).isBlank()
    val position = if (blank) caret else lineEnd
    val insertion = if (blank) "/" else "\n/"
    return TextFieldValue(text.substring(0, position) + insertion + text.substring(position), TextRange(position + insertion.length))
}

private fun isPlainEnter(old: TextFieldValue, new: TextFieldValue): Boolean {
    if (!new.selection.collapsed) return false
    val caret = new.selection.start
    return new.text.length == old.text.length + 1 && caret > 0 && new.text[caret - 1] == '\n' &&
        old.text == new.text.removeRange(caret - 1, caret)
}

internal fun moveTrailingSpaceOutsideInlineFormat(previous: TextFieldValue, edited: TextFieldValue): TextFieldValue {
    if (!edited.selection.collapsed || !previous.selection.collapsed || edited.text.length != previous.text.length + 1) return edited
    val at = previous.selection.start
    if (edited.selection.start != at + 1 || at >= previous.text.length) return edited
    val separator = edited.text[at]
    if (separator != ' ' && separator != '\n') return edited
    if (previous.text[at] !in "*~<`" || previous.text != edited.text.removeRange(at, at + 1)) return edited

    // Only cross hidden closing delimiters. An opening marker or a literal
    // character inside a fenced code block must stay on its original side.
    val mapping = noteMarkdownVisualTransformation(24).filter(AnnotatedString(previous.text)).offsetMapping
    val after = mapping.transformedToOriginal(mapping.originalToTransformed(at))
    if (after <= at) return edited
    val text = previous.text.replaceRange(after, after, separator.toString())
    return TextFieldValue(text, TextRange(after + 1))
}

/** Enter on a list line continues the list; Enter on an empty item ends it. Backspace right after a prefix removes the whole prefix. */

internal enum class SlashAction { TEXT, BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, INLINE_CODE, H1, H2, BULLET, CHECK, QUOTE, CODE, DIVIDER, IMAGE, LINK }

private data class SlashToken(val start: Int, val end: Int, val query: String)

private fun slashTokenOf(value: TextFieldValue): SlashToken? {
    if (!value.selection.collapsed) return null
    val text = value.text
    val caret = value.selection.start.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', caret - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', caret).let { if (it < 0) text.length else it }
    if (caret != lineEnd) return null
    if (isInFence(text, lineStart)) return null
    val slash = text.lastIndexOf('/', caret - 1)
    if (slash < lineStart) return null
    if (slash > lineStart && !text[slash - 1].isWhitespace()) return null
    val query = text.substring(slash + 1, caret)
    if (query.any(Char::isWhitespace)) return null
    return SlashToken(slash, caret, query)
}

internal fun slashQueryOf(value: TextFieldValue): String? = slashTokenOf(value)?.query

internal fun removeSlashToken(value: TextFieldValue): TextFieldValue {
    val token = slashTokenOf(value) ?: return value
    return TextFieldValue(value.text.removeRange(token.start, token.end), TextRange(token.start))
}

internal fun applySlashAction(value: TextFieldValue, action: SlashAction): TextFieldValue {
    val cleared = removeSlashToken(value)
    return when (action) {
        SlashAction.TEXT, SlashAction.IMAGE, SlashAction.LINK -> cleared
        SlashAction.BOLD -> toggleWrap(cleared, "**", "bold")
        SlashAction.ITALIC -> toggleWrap(cleared, "*", "italic")
        SlashAction.UNDERLINE -> toggleDelimitedStyle(cleared, "<u>", "</u>", "underline")
        SlashAction.STRIKETHROUGH -> toggleDelimitedStyle(cleared, "~~", "~~", "strikethrough")
        SlashAction.INLINE_CODE -> toggleDelimitedStyle(cleared, "`", "`", "code")
        SlashAction.H1 -> applyBlockPrefix(cleared, "# ")
        SlashAction.H2 -> applyBlockPrefix(cleared, "## ")
        SlashAction.BULLET -> applyBlockPrefix(cleared, "- ")
        SlashAction.CHECK -> applyBlockPrefix(cleared, "- [ ] ")
        SlashAction.QUOTE -> applyBlockPrefix(cleared, "> ")
        SlashAction.CODE -> insertBlock(cleared, "```\n\n```", caretInBlock = 4)
        SlashAction.DIVIDER -> insertBlock(cleared, "---")
    }
}


// ---- 4. read mode ------------------------------------------------------------------
// Fixes: bold/italic were stripped, "[ ] x" never became a checklist, inline links weren't tappable,
// drop-cap state was written during composition, checklist items couldn't be toggled.

private data class ClipboardInlineStyle(val bold: Boolean, val italic: Boolean, val underline: Boolean, val strike: Boolean, val code: Boolean)

internal fun markdownFromStyledClipboard(value: AnnotatedString): String {
    fun styleAt(index: Int): ClipboardInlineStyle {
        val styles = value.spanStyles.filter { index >= it.start && index < it.end }.map { it.item }
        val decorations = styles.mapNotNull { it.textDecoration }
        return ClipboardInlineStyle(
            bold = styles.any { (it.fontWeight?.weight ?: 0) >= FontWeight.SemiBold.weight },
            italic = styles.any { it.fontStyle == FontStyle.Italic },
            underline = decorations.any { it.contains(TextDecoration.Underline) },
            strike = decorations.any { it.contains(TextDecoration.LineThrough) },
            code = styles.any { it.fontFamily == FontFamily.Monospace }
        )
    }

    fun open(style: ClipboardInlineStyle): List<String> = buildList {
        if (style.code) add("`")
        if (style.strike) add("~~")
        if (style.underline) add("<u>")
        if (style.italic) add("*")
        if (style.bold) add("**")
    }

    val output = StringBuilder()
    var lineStart = 0
    while (lineStart < value.length) {
        val newline = value.text.indexOf('\n', lineStart).let { if (it < 0) value.length else it }
        var cursor = lineStart
        while (cursor < newline) {
            val active = styleAt(cursor)
            var end = cursor + 1
            while (end < newline && styleAt(end) == active) end++
            val markers = open(active)
            output.append(markers.joinToString(separator = ""))
                .append(value.text.substring(cursor, end))
                .append(markers.asReversed().joinToString(separator = "") { marker ->
                    when (marker) { "<u>" -> "</u>"; else -> marker }
                })
            cursor = end
        }
        if (newline < value.length) output.append('\n')
        lineStart = newline + 1
    }
    return output.toString()
}

internal fun cleanPlainPaste(value: String): String = noteReadableMarkdown(value)
    .replace("\r\n", "\n")
    .filter { it == '\n' || it == '\t' || !it.isISOControl() }

internal fun wordRangeAt(text: String, offset: Int): TextRange {
    if (text.isEmpty()) return TextRange.Zero
    var index = offset.coerceIn(0, text.length - 1)
    fun isWordCharacter(char: Char) = char.isLetterOrDigit() || char == '_'
    if (!isWordCharacter(text[index])) {
        if (index > 0 && isWordCharacter(text[index - 1])) index-- else return TextRange(offset.coerceIn(0, text.length))
    }
    var start = index
    var end = index + 1
    while (start > 0 && isWordCharacter(text[start - 1])) start--
    while (end < text.length && isWordCharacter(text[end])) end++
    return TextRange(start, end)
}
