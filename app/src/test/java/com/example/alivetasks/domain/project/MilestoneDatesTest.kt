package com.example.alivetasks.domain.project

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestoneDatesTest {
    private val start = "2028-02-28"
    private val end = "2028-03-01"

    @Test fun rangeIncludesBothEndpointsAndLeapDay() {
        assertTrue(isMilestoneDateValid(start, start, end))
        assertTrue(isMilestoneDateValid("2028-02-29", start, end))
        assertTrue(isMilestoneDateValid(end, start, end))
        assertTrue(isMilestoneDateValid(start, start, start))
        assertFalse(isMilestoneDateValid("2028-02-27", start, end))
        assertFalse(isMilestoneDateValid("2028-03-02", start, end))
    }

    @Test fun openRangesEnforceOnlyTheSpecifiedBound() {
        assertTrue(isMilestoneDateValid("2029-01-01", start, null))
        assertFalse(isMilestoneDateValid("2027-01-01", start, null))
        assertTrue(isMilestoneDateValid("2027-01-01", null, end))
        assertFalse(isMilestoneDateValid("2029-01-01", null, end))
        assertTrue(isMilestoneDateValid(start, null, null))
    }

    @Test fun invalidDatesAndReversedRangesAreRejected() {
        assertFalse(isMilestoneDateValid("2027-02-29", null, null))
        assertFalse(isMilestoneDateValid("", start, end))
        assertFalse(isMilestoneDateValid(start, "invalid", end))
        assertFalse(isMilestoneDateValid(start, null, "invalid"))
        assertFalse(isMilestoneDateValid(start, end, start))
    }

    @Test fun undatedMilestonesAreOptional() {
        assertTrue(isMilestoneDateValid(null, start, end))
        assertTrue(isMilestoneDateValid(null, null, null))
    }
}
