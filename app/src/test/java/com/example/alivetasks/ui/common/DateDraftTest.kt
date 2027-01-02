package com.example.alivetasks.ui.common

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class DateDraftTest {
    private val day = LocalDate.of(2028, 2, 29)

    @Test fun manualRangeKeepsBothFieldsAndCanReturnToOneDay() {
        val draft = DateDraft(day, null)
        draft.edit("01032028", true)
        draft.edit("28022028", false)
        assertEquals(day.minusDays(1), draft.start)
        assertEquals(day.plusDays(1), draft.end)
        assertTrue(draft.valid)
        draft.edit("", true)
        assertEquals(draft.start, draft.end)
    }

    @Test fun blocksPartialInvalidAndReversedRanges() {
        val draft = DateDraft(day, null)
        for (input in listOf("0103", "30022028", "28022028", "01010000")) {
            draft.edit(input, true)
            assertFalse(draft.valid)
        }
        draft.edit("01032028", true)
        assertEquals(YearMonth.of(2028, 3), draft.month)
        draft.edit("", false)
        assertFalse(draft.valid)
    }

    @Test fun calendarSortsEndpointsAndTodayResetsAnUnfinishedRange() {
        val draft = DateDraft(day, null)
        draft.pick(day.plusDays(1), true)
        draft.pick(day, true)
        assertEquals("29022028", draft.first)
        assertEquals("01032028", draft.last)
        draft.pick(day.minusDays(2), true)
        draft.pick(day, false)
        assertEquals(day, draft.start)
        assertEquals("", draft.last)
        assertEquals(day, draft.end)
    }
}
