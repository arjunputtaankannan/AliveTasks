package com.example.alivetasks.ui.projects

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
internal fun EssentialProjectCard(entry: ProjectWithStats, open: () -> Unit) {
    val project = entry.project
    val milestones = entry.milestones
    val next = milestones.filter { it.completedAt == null }.minWithOrNull(milestoneOrder)
    val total = entry.totalTasks + milestones.size
    val done = entry.completedTasks + milestones.count { it.completedAt != null }
    val radius = HomeControlRadius
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .clip(RoundedCornerShape(radius))
            .appHapticClickable(role = Role.Button, onClickLabel = "Open Essential project", onClick = open),
        horizontalArrangement = Arrangement.spacedBy(TaskRailGap)
    ) {
        Box(Modifier.width(TaskRailWidth).padding(top = 6.dp), contentAlignment = Alignment.Center) {
            RecordIcon(project.emoji, ModernIcons.Project, project.colorHex, size = TaskRailWidth)
        }
        Column(
            Modifier.weight(1f).dayHomeGlass(radius, Tile, balanceReflection = true)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Caption("ESSENTIAL PROJECT", Modifier.weight(1f))
                ListLinkArrow(Muted)
            }
            Text(project.name, color = Ink, fontFamily = PrimaryFontFamily,
                fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            next?.let { BodyCaption("Next milestone · ${it.title}") }
            if (total > 0) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(4.dp))) {
                        Meter(done, total, track = Ink.copy(alpha = .16f))
                    }
                    CompletionCount(done, total)
                }
            }
        }
    }
}
