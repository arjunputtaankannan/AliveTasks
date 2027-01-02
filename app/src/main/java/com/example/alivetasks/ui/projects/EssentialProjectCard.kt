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
    val unit = when {
        milestones.isEmpty() -> "tasks"
        entry.totalTasks == 0 -> "milestones"
        else -> "tasks and milestones"
    }
    val radius = HomeControlRadius
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .clip(RoundedCornerShape(radius))
            .dayHomeGlass(radius, Tile, balanceReflection = true)
            .appHapticClickable(role = Role.Button, onClickLabel = "Open Essential project", onClick = open)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EssentialTaskStar()
                Caption("ESSENTIAL PROJECT")
            }
            if (total > 0) Caption("$done/$total $unit")
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RecordIcon(project.emoji, ModernIcons.Project, project.colorHex)
            Text(project.name, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
                fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ListLinkArrow(Muted)
        }
        next?.let { BodyCaption("Next milestone · ${it.title}") }
        if (total > 0) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))) {
                Meter(done, total, track = Ink.copy(alpha = .16f))
            }
        }
    }
}
