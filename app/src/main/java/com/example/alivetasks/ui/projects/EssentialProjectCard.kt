package com.example.alivetasks.ui.projects

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons

@Composable
internal fun EssentialProjectCard(
    entry: ProjectWithStats,
    changeDates: suspend (String, String, String) -> Boolean,
    open: () -> Unit
) {
    val project = entry.project
    val milestones = entry.milestones
    val next = milestones.filter { it.completedAt == null }.minWithOrNull(milestoneOrder)
    val total = entry.totalTasks
    val done = entry.completedTasks
    val radius = HomeControlRadius
    val iconSize = 24.dp
    val iconGap = 10.dp
    val contentInset = iconSize + iconGap
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .clip(RoundedCornerShape(radius))
            .dayHomeGlass(radius, Tile, balanceReflection = true)
            .appHapticClickable(role = Role.Button, onClickLabel = "Open Essential project", onClick = open)
            .padding(start = 12.dp, end = 10.dp, bottom = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = contentInset), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Caption("ESSENTIAL PROJECT", Modifier.weight(1f))
            ProjectDateLink(project, changeDates)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(iconGap)) {
            Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                RecordIcon(project.emoji, ModernIcons.Project, project.colorHex, size = iconSize)
            }
            Text(project.name, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
                fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val compact = LocalCompactHome.current
        val details = Modifier.fillMaxWidth().padding(start = contentInset)
        if (compact && next != null && total > 0) {
            Row(details.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NextMilestone(next.title, Modifier.weight(1f))
                ProjectTaskProgress(done, total, Modifier.weight(1f))
            }
        } else {
            next?.let { NextMilestone(it.title, details.padding(top = 2.dp)) }
            if (total > 0) {
                ProjectTaskProgress(done, total, details.padding(top = 4.dp), showLabel = !compact)
            }
        }
    }
}

@Composable
private fun NextMilestone(title: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(ModernIcons.MilestonePin, "Next milestone", Modifier.size(16.dp), tint = Muted)
        Text(title, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp,
            lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProjectTaskProgress(done: Int, total: Int, modifier: Modifier, showLabel: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (showLabel) 10.dp else 6.dp)) {
        Box(Modifier.weight(1f).clip(RoundedCornerShape(4.dp))) {
            Meter(done, total, track = Ink.copy(alpha = .16f))
        }
        CompletionCount(done, total, suffix = when {
            !showLabel -> ""
            total == 1 -> " task"
            else -> " tasks"
        })
    }
}
