package com.example.alivetasks.ui.notes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.alivetasks.ui.text.continueNoteList
import com.example.alivetasks.ui.text.parseNoteBody
import com.example.alivetasks.ui.text.toggleNotePrefix
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteFormattingTest {
    @Test fun collectionPreviewUsesTwoReadableBlocksAndSkipsAttachments() {
        val blocks = parseNoteBody("---\n![image](content://photo)\n*<u>**first *part***</u>*\n- [ ] second\nthird")
        assertEquals("first part second", noteCollectionPreview(blocks))
    }

    @Test fun collectionPreviewPreservesFencedCode() {
        val blocks = parseNoteBody("```\n**literal**\n```")
        assertEquals("**literal**", noteCollectionPreview(blocks))
    }

    @Test fun togglingABlockPreservesCaretAndIndent() {
        val plain = TextFieldValue("  item", TextRange(4))
        val bullet = toggleNotePrefix(plain, "- ")
        assertEquals("  - item", bullet.text)
        assertEquals(6, bullet.selection.start)
        assertEquals(plain, toggleNotePrefix(bullet, "- "))
    }

    @Test fun convertingMultipleLinesKeepsCheckedItemsAndTheUnselectedLine() {
        val input = "- [x] done\n2. next\nuntouched"
        val backwards = TextFieldValue(input, TextRange(input.indexOf("untouched"), 0))
        val checklist = toggleNotePrefix(backwards, "- [ ] ")
        assertEquals("- [x] done\n- [ ] next\nuntouched", checklist.text)
        assertEquals("1. done\n2. next\nuntouched", toggleNotePrefix(checklist, "1. ").text)
    }

    @Test fun enterContinuesListsAndExitsAnEmptyItem() {
        assertEquals("9. step\n10. ", enter("9. step"))
        assertEquals("- [x] done\n- [ ] ", enter("- [x] done"))
        assertEquals("one\n", enter("one\n- [ ] "))
        assertEquals("- \n- later", enter("- later", 2))
    }

    @Test fun enterLeavesFencedCodeAndOverflowingNumbersAlone() {
        val code = "```\n- code"
        val large = "9223372036854775807. item"
        assertEquals("$code\n", enter(code))
        assertEquals("$large\n", enter(large))
    }

    private fun enter(text: String, at: Int = text.length): String {
        val before = TextFieldValue(text, TextRange(at))
        val after = TextFieldValue(text.replaceRange(at, at, "\n"), TextRange(at + 1))
        return continueNoteList(before, after).text
    }
}
