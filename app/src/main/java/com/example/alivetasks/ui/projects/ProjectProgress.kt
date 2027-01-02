package com.example.alivetasks.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.BodyCaption
import com.example.alivetasks.ui.common.CompletionCount
import com.example.alivetasks.ui.common.CompletionProgressRing
import com.example.alivetasks.ui.common.Ink
import com.example.alivetasks.ui.common.Meter
import com.example.alivetasks.data.model.ProjectMilestone

internal val milestoneOrder = compareBy<ProjectMilestone>({ it.position }, { it.plannedAt }, { it.title }, { it.id })

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ProjectProgress(
    completedTasks: Int,
    totalTasks: Int,
    completedMilestones: Int,
    totalMilestones: Int,
    showRings: Boolean = false
) {
    if (totalTasks <= 0 && totalMilestones <= 0) {
        BodyCaption("Add tasks or milestones to track progress.")
        return
    }
    if (showRings) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (totalTasks > 0) CompletionProgressRing("Tasks", completedTasks, totalTasks)
            if (totalMilestones > 0) CompletionProgressRing("Milestones", completedMilestones, totalMilestones)
        }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (totalTasks > 0) {
            ProjectProgressMetric("Tasks", completedTasks, totalTasks, Modifier.weight(1f))
        }
        if (totalMilestones > 0) {
            ProjectProgressMetric("Milestones", completedMilestones, totalMilestones, Modifier.weight(1f))
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ProjectProgressMetric(label: String, completed: Int, total: Int, modifier: Modifier) {
    val done = completed.coerceIn(0, total)
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BodyCaption(label, Modifier.align(Alignment.CenterVertically))
            CompletionCount(done, total, Modifier.align(Alignment.CenterVertically))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))) {
            Meter(done, total, track = Ink.copy(alpha = .16f))
        }
    }
}
