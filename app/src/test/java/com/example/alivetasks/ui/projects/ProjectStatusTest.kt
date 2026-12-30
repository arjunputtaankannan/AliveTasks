package com.example.alivetasks.ui.projects

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectStatusTest {
    private val project = Project(name = "Launch")
    private val open = ProjectMilestone(projectId = project.id, title = "Publish")
    private val done = open.copy(completedAt = 1L)

    @Test fun targetDateChangesDoNotMoveStepsAheadOfTheirPrerequisites() {
        val first = open.copy(id = "a", position = 0, plannedAt = "2027-01-02")
        val next = open.copy(id = "b", position = 1, plannedAt = "2026-12-30")
        val unscheduled = open.copy(id = "c", position = 2)
        assertEquals(listOf(first, next, unscheduled), listOf(unscheduled, next, first).sortedWith(milestoneOrder))
    }

    @Test fun legacyStepsWithEqualPositionsAndTitlesHaveStableOrder() {
        val a = open.copy(id = "a")
        val b = open.copy(id = "b")
        assertEquals(listOf(a, b), listOf(b, a).sortedWith(milestoneOrder))
    }

    @Test fun milestoneOnlyProjectsCanFinishAndReopen() {
        val empty = ProjectWithStats(project)
        assertEquals("Active", empty.collectionStatus())
        assertEquals("Done", empty.copy(milestones = listOf(done)).collectionStatus())
        assertEquals("Active", empty.copy(milestones = listOf(open)).collectionStatus())
    }

    @Test fun mixedProjectsNeedAllTasksAndMilestones() {
        val tasksDone = ProjectWithStats(project, totalTasks = 2, completedTasks = 2)
        assertEquals("Done", tasksDone.collectionStatus())
        assertEquals("Active", tasksDone.copy(milestones = listOf(open)).collectionStatus())
        val complete = tasksDone.copy(milestones = listOf(done))
        assertEquals("Done", complete.collectionStatus())
        assertEquals("Active", complete.copy(completedTasks = 1).collectionStatus())
        assertEquals("Archived", complete.copy(project = project.copy(archivedAt = 1L)).collectionStatus())
    }
}
