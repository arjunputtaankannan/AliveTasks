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
internal fun EssentialProjectCard(
    entry: ProjectWithStats,
    changeDates: suspend (String, String, String) -> Boolean,
    open: () -> Unit
) {
    val project = entry.project
    val milestones = entry.milestones
    val next = milestones.filter { it.completedAt == null }.minWithOrNull(milestoneOrder)
    val total = entry.totalTasks + milestones.size
    val done = entry.completedTasks + milestones.count { it.completedAt != null }
    val radius = HomeControlRadius
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .clip(RoundedCornerShape(radius))
            .dayHomeGlass(radius, Tile, balanceReflection = true)
            .appHapticClickable(role = Role.Button, onClickLabel = "Open Essential project", onClick = open)
            .padding(start = 12.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.padding(top = 6.dp).size(32.dp), contentAlignment = Alignment.Center) {
            RecordIcon(project.emoji, ModernIcons.Project, project.colorHex, size = 32.dp)
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Caption("ESSENTIAL PROJECT", Modifier.weight(1f))
                ProjectDateLink(project, changeDates)
            }
            Text(project.name, color = Ink, fontFamily = PrimaryFontFamily,
                fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            next?.let { BodyCaption("Next milestone · ${it.title}", Modifier.padding(top = 4.dp)) }
            if (total > 0) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically,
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
