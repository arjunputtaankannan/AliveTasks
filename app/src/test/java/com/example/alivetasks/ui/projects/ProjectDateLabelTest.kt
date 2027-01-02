package com.example.alivetasks.ui.projects

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.common.shortDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectDateLabelTest {
    private val project = Project(name = "Launch")
    private val start = "2027-03-01"
    private val end = "2027-03-09"

    @Test fun missingAndSingleDatesDoNotAddSeparators() {
        assertEquals("", project.shortDateRange())
        assertEquals(shortDate(start), project.copy(startDate = start).shortDateRange())
        assertEquals(shortDate(end), project.copy(endDate = end).shortDateRange())
        assertEquals(shortDate(start), project.copy(startDate = start, endDate = start).shortDateRange())
    }

    @Test fun rangeIncludesBothDates() {
        assertEquals("${shortDate(start)} – ${shortDate(end)}", project.copy(startDate = start, endDate = end).shortDateRange())
    }
}
