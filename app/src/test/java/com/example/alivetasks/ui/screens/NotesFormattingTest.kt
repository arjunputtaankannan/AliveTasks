package com.example.alivetasks.ui.screens

import com.example.alivetasks.ui.text.*

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesFormattingTest {
    @Test fun validLinksNormalizeAndInvalidLinksRemainRepairable() {
        assertEquals("https://example.com/path", noteWebLink("example.com/path"))
        assertEquals("https://example.com/a%28b%29", noteWebLink("https://example.com/a(b)"))
        assertEquals(null, noteWebLink("https://"))
        assertEquals(null, noteWebLink("javascript:alert(1)"))
        assertEquals(null, noteWebLink("https://user@example.com"))
        val source = "Text\n[Home](https://)\n[Missing]()\nexample.com\n"
        val blocks = parseNoteBody(source)
        assertEquals(listOf("https://", "", "example.com"), blocks.filter { it.kind == NoteBodyKind.LINK }.map { it.url })
        assertEquals("Text\n[Home](https://example.com)\n[Missing]()\nexample.com\n",
            replaceNoteBlockTarget(source, blocks[1], "https://example.com"))
    }

    @Test fun replaceOnlyTheSelectedImageTarget() {
        val source = "![One](content://a/1) and ![Two](content://a/2)"
        val images = parseNoteBody(source).filter { it.kind == NoteBodyKind.IMAGE }
        assertEquals(2, images.size)
        assertEquals("![One](content://a/1) and ![Two](content://b/3)",
            replaceNoteBlockTarget(source, images[1], "content://b/3"))
    }
    @Test fun damagedAttachmentsDoNotHideValidMarkdownOrShiftChecklistLines() {
        val body = "Read **this**.\n![bad[nested](url)](url)\ncontent://broken\n- [ ] Keep this\n![Diagram](content://notes/image/1)"
        val reading = noteReadingBody(body)
        assertTrue(reading.hasDamagedFormatting)
        val blocks = parseNoteBody(reading.markdown)
        assertEquals(listOf(NoteBodyKind.PARAGRAPH, NoteBodyKind.CHECKLIST, NoteBodyKind.IMAGE), blocks.map { it.kind })
        assertEquals("Read this.", noteRichText(blocks[0].text, Color.White).text)
        assertEquals(3, blocks[1].line)
        assertEquals("content://notes/image/1", blocks[2].url)
        assertEquals("Micro-animations ☐", noteRichText("*Micro-**animations* [ ]", Color.White, hideLooseMarkers = true).text)
    }
    @Test fun boldItalicAndCombinedStylesToggleWithoutShowingMarkers() {
        var field = toggleWrap(TextFieldValue("release", selection = TextRange(0, 7)), "**", "bold")
        assertEquals("**release**", field.text)
        field = toggleWrap(field, "*", "italic")
        assertEquals("***release***", field.text)
        field = toggleWrap(field, "*", "italic")
        assertEquals("**release**", field.text)
        field = toggleWrap(field, "**", "bold")
        assertEquals("release", field.text)

        val visual = noteMarkdownVisualTransformation(256)
        assertEquals("release", visual.filter(AnnotatedString("***release***")).text.text)
    }

    @Test fun wholeAndMultilineSelectionsToggleExistingStylesOff() {
        val whole = toggleWrap(TextFieldValue("**release**", selection = TextRange(0, 11)), "**", "bold")
        assertEquals("release", whole.text)

        var multiline = toggleWrap(TextFieldValue("one\ntwo", selection = TextRange(0, 7)), "**", "bold")
        assertEquals("**one**\n**two**", multiline.text)
        multiline = toggleWrap(multiline, "**", "bold")
        assertEquals("one\ntwo", multiline.text)

        val combined = toggleWrap(TextFieldValue("*one*\n*two*", selection = TextRange(0, 11)), "**", "bold")
        assertEquals("***one***\n***two***", combined.text)
    }

    @Test fun strikeAndUnderlineToggleOffForWholeSelections() {
        var strike = toggleDelimitedStyle(TextFieldValue("phrase", selection = TextRange(0, 6)), "~~", "~~", "strike")
        assertEquals("~~phrase~~", strike.text)
        strike = toggleDelimitedStyle(TextFieldValue(strike.text, selection = TextRange(0, strike.text.length)), "~~", "~~", "strike")
        assertEquals("phrase", strike.text)

        var underline = toggleDelimitedStyle(TextFieldValue("phrase", selection = TextRange(0, 6)), "<u>", "</u>", "underline")
        assertEquals("<u>phrase</u>", underline.text)
        underline = toggleDelimitedStyle(TextFieldValue(underline.text, selection = TextRange(0, underline.text.length)), "<u>", "</u>", "underline")
        assertEquals("phrase", underline.text)
    }

    @Test fun everyInlineStyleOrderRendersCombinedInEditorAndReadMode() {
        val styles = listOf<(TextFieldValue) -> TextFieldValue>(
            { toggleWrap(it, "**", "bold") },
            { toggleWrap(it, "*", "italic") },
            { toggleDelimitedStyle(it, "<u>", "</u>", "underline") },
            { toggleDelimitedStyle(it, "~~", "~~", "strike") },
            { toggleDelimitedStyle(it, "`", "`", "code") }
        )
        val visual = noteMarkdownVisualTransformation(256)

        var permutationsChecked = 0
        fun checkOrder(order: List<Int>) {
            var field = TextFieldValue("mixed", selection = TextRange(0, 5))
            order.forEach { field = styles[it](field) }
            assertEquals("editor order $order", "mixed", visual.filter(AnnotatedString(field.text)).text.text)
            val read = noteRichText(field.text, Color.White)
            assertEquals("read order $order", "mixed", read.text)
            val style = read.spanStyles.firstOrNull { it.start == 0 && it.end == read.length }?.item
            assertTrue("style order $order", style != null)
            val applied = order.toSet()
            assertEquals(if (0 in applied) FontWeight.Bold else null, style?.fontWeight)
            assertEquals(if (1 in applied) FontStyle.Italic else null, style?.fontStyle)
            val decoration = when {
                2 in applied && 3 in applied -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                2 in applied -> TextDecoration.Underline
                3 in applied -> TextDecoration.LineThrough
                else -> null
            }
            assertEquals(decoration, style?.textDecoration)
            assertEquals(if (4 in applied) FontFamily.Monospace else null, style?.fontFamily)
            permutationsChecked++
        }
        fun permute(prefix: List<Int>, remaining: List<Int>) {
            if (prefix.isNotEmpty()) checkOrder(prefix)
            remaining.forEach { next -> permute(prefix + next, remaining - next) }
        }
        permute(emptyList(), styles.indices.toList())
        assertEquals(325, permutationsChecked)
    }

    @Test fun slashOptionsInsertExpectedInlineAndBlockSyntax() {
        fun slash(action: SlashAction) = applySlashAction(TextFieldValue("/", selection = TextRange(1)), action)
        assertEquals("**bold**", slash(SlashAction.BOLD).text)
        assertEquals("*italic*", slash(SlashAction.ITALIC).text)
        assertEquals("<u>underline</u>", slash(SlashAction.UNDERLINE).text)
        assertEquals("~~strikethrough~~", slash(SlashAction.STRIKETHROUGH).text)
        assertEquals("`code`", slash(SlashAction.INLINE_CODE).text)
        assertEquals("", slash(SlashAction.TEXT).text)
        assertEquals("", slash(SlashAction.IMAGE).text)
        assertEquals("", slash(SlashAction.LINK).text)
        assertEquals("# ", slash(SlashAction.H1).text)
        assertEquals("## ", slash(SlashAction.H2).text)
        assertEquals("- ", slash(SlashAction.BULLET).text)
        assertEquals("- [ ] ", slash(SlashAction.CHECK).text)
        assertEquals("> ", slash(SlashAction.QUOTE).text)
        assertEquals("---\n", slash(SlashAction.DIVIDER).text)
        assertEquals("```\n\n```\n", slash(SlashAction.CODE).text)

        val visual = noteMarkdownVisualTransformation(24)
        assertEquals("▎ Quote", visual.filter(AnnotatedString("> **Quote**")).text.text)
        assertEquals("```\n**literal**\n```", visual.filter(AnnotatedString("```\n**literal**\n```" )).text.text)

        val quoted = slash(SlashAction.QUOTE)
        val quoteText = quoted.text.replaceRange(quoted.selection.start, quoted.selection.end, "Quote **bold**")
        val quoteBlock = parseNoteBody(quoteText).single()
        assertEquals(NoteBodyKind.QUOTE, quoteBlock.kind)
        assertEquals("Quote **bold**", quoteBlock.text)
        assertEquals("Quote bold", noteRichText(quoteBlock.text, Color.White).text)

        val code = slash(SlashAction.CODE)
        val codeText = code.text.replaceRange(code.selection.start, code.selection.end, "val answer = 42")
        val codeBlock = parseNoteBody(codeText).single()
        assertEquals(NoteBodyKind.CODE, codeBlock.kind)
        assertEquals("val answer = 42", codeBlock.text)

        val imageMarkdown = "![Diagram](content://notes/image/1)"
        val imageBlock = parseNoteBody(imageMarkdown).single()
        assertEquals(NoteBodyKind.IMAGE, imageBlock.kind)
        assertEquals("▧ Diagram", noteRichText(imageMarkdown, Color.White).text)

        val link = noteRichText("[Project guide](https://example.com/guide)", Color.Cyan)
        assertEquals("Project guide", link.text)
        assertEquals("https://example.com/guide", link.getStringAnnotations("URL", 0, link.length).single().item)
    }

    @Test fun slashCommandsWorkAfterTextAndAfterExitingInlineFormattingWithSpace() {
        val command = TextFieldValue("Keep this /bold", selection = TextRange("Keep this /bold".length))
        assertEquals("bold", slashQueryOf(command))
        val bold = applySlashAction(command, SlashAction.BOLD)
        assertEquals("Keep this **bold**", bold.text)

        val replacement = bold.text.replaceRange(bold.selection.start, bold.selection.end, "draft")
        val caretBeforeClosing = TextRange(bold.selection.start + "draft".length)
        val beforeSpace = TextFieldValue(replacement, caretBeforeClosing)
        val afterSpace = TextFieldValue(replacement.replaceRange(caretBeforeClosing.start, caretBeforeClosing.start, " "), TextRange(caretBeforeClosing.start + 1))
        val exitedBold = moveTrailingSpaceOutsideInlineFormat(beforeSpace, afterSpace)
        assertEquals("Keep this **draft** ", exitedBold.text)
        assertEquals(exitedBold.text.length, exitedBold.selection.start)

        val typedItalicCommand = TextFieldValue(exitedBold.text + "/italic", TextRange(exitedBold.text.length + "/italic".length))
        assertEquals("italic", slashQueryOf(typedItalicCommand))
        val combined = applySlashAction(typedItalicCommand, SlashAction.ITALIC)
        assertEquals("Keep this **draft** *italic*", combined.text)
        assertEquals("Keep this draft italic", noteMarkdownVisualTransformation(256).filter(AnnotatedString(combined.text)).text.text)
    }

    @Test fun clipboardCopyAndPastePreserveOrRemoveInlineFormattingAsRequested() {
        val markdown = "**bold** *italic* <u>underlined</u> ~~struck~~ `code`"
        val copied = noteRichText(markdown, Color.White)
        assertEquals("bold italic underlined struck code", copied.text)
        assertEquals(markdown, markdownFromStyledClipboard(copied))

        val combined = noteRichText("***bold italic***", Color.White)
        assertEquals("***bold italic***", markdownFromStyledClipboard(combined))

        assertEquals("bold and italic\nplain", cleanPlainPaste("**bold** and *italic*\r\nplain"))
    }

    @Test fun doubleTapWordSelectionFindsTheWordAndIgnoresPunctuation() {
        assertEquals(TextRange(6, 11), wordRangeAt("Draft tasks, then ship", 8))
        assertEquals(TextRange(0, 5), wordRangeAt("Draft tasks, then ship", 5))
        assertEquals(TextRange(6, 11), wordRangeAt("Draft tasks, then ship", 11))
        assertEquals(TextRange(12, 12), wordRangeAt("Draft tasks, then ship", 12))
        assertEquals(TextRange.Zero, wordRangeAt("", 0))
    }
}
