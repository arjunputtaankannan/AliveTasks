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
        next?.let {
            Row(Modifier.padding(start = contentInset, top = 2.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(ModernIcons.MilestonePin, "Next milestone", Modifier.size(16.dp), tint = Muted)
                Text(it.title, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp,
                    lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (total > 0) {
            Row(Modifier.fillMaxWidth().padding(start = contentInset, top = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(4.dp))) {
                    Meter(done, total, track = Ink.copy(alpha = .16f))
                }
                CompletionCount(done, total, suffix = if (total == 1) " task" else " tasks")
            }
        }
    }
}
