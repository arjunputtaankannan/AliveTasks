package com.example.alivetasks.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons

private fun ProjectMilestone.actionLabel(index: Int, next: Int): String = when {
    completedAt != null -> "Reopen $title"
    index == next -> "Complete $title"
    else -> "$title, finish step ${next + 1} first"
}

@Composable
internal fun ProjectMilestoneTrail(
    milestones: List<ProjectMilestone>,
    enabled: Boolean,
    openFull: () -> Unit,
    toggle: (ProjectMilestone) -> Unit
) {
    if (milestones.isEmpty()) return
    val next = milestones.indexOfFirst { it.completedAt == null }
    val completedColor = readableAccent(ActionFill, Tile.compositeOver(Paper), minimumContrast = 3f)
    val connector = completedColor.copy(alpha = .45f)
    DetailCard(topPadding = 0.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(ModernIcons.MilestonePin, null, Modifier.size(16.dp), tint = Muted)
            Caption("MILESTONES", Modifier.weight(1f).padding(start = 6.dp))
            Row(
                Modifier.heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button, onClickLabel = "View all milestones", onClick = openFull)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BodyCaption("Full view")
                ListLinkArrow(Muted)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stepWidth = (maxWidth / milestones.size).coerceIn(116.dp, 160.dp)
            LazyRow(Modifier.fillMaxWidth()) {
                itemsIndexed(milestones, key = { _, item -> item.id }) { index, milestone ->
                    val done = milestone.completedAt != null
                    val upcoming = index == next
                    val incoming = when {
                        index == 0 -> Color.Transparent
                        milestones[index - 1].completedAt != null -> completedColor
                        else -> connector
                    }
                    val outgoing = when {
                        index == milestones.lastIndex -> Color.Transparent
                        done -> completedColor
                        else -> connector
                    }
                    Column(Modifier.width(stepWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.weight(1f).height(2.dp).background(incoming))
                                Spacer(Modifier.width(32.dp))
                                Spacer(Modifier.weight(1f).height(2.dp).background(outgoing))
                            }
                            HapticIconButton(
                                showGlassFace = false,
                                enabled = enabled && (done || upcoming),
                                modifier = Modifier.size(48.dp).semantics {
                                    contentDescription = milestone.actionLabel(index, next)
                                    toggleableState = ToggleableState(done)
                                },
                                onClick = { toggle(milestone) }
                            ) {
                                if (done) {
                                    TaskCheckboxMark(checked = true, size = 32.dp, shape = CircleShape)
                                } else if (upcoming) {
                                    Icon(ModernIcons.MilestonePin, null, Modifier.size(32.dp), tint = completedColor)
                                } else {
                                    Box(
                                        Modifier.size(32.dp).border(2.dp, connector, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(ModernIcons.Lock, null, Modifier.size(16.dp), tint = Muted)
                                    }
                                }
                            }
                        }
                        Text(
                            milestone.title, Modifier.padding(horizontal = 4.dp),
                            color = if (done || upcoming) Ink else Muted,
                            fontFamily = PrimaryFontFamily, fontSize = 13.sp, lineHeight = 17.sp,
                            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        milestone.plannedAt?.let { Caption(milestoneDateLabel(it)) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MilestoneRailEntry(
    steps: List<ProjectMilestone>,
    index: Int,
    next: Int,
    editable: Boolean,
    toggle: () -> Unit,
    edit: () -> Unit,
    schedule: @Composable RowScope.() -> Unit,
    options: @Composable () -> Unit
) {
    val step = steps[index]
    val done = step.completedAt != null
    val upcoming = index == next
    val active = readableAccent(ActionFill, Paper, minimumContrast = 3f)
    val idle = active.copy(alpha = .45f)
    val previousDone = steps.getOrNull(index - 1)?.completedAt != null
    val status = when {
        done -> "COMPLETE"
        upcoming -> "NEXT"
        else -> "WAITING"
    }
    Box(Modifier.fillMaxWidth()) {
        // Match the measured height of each entry so wrapped titles keep the rail connected.
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier.width(24.dp).fillMaxHeight().drawBehind {
                    val y = 24.dp.toPx()
                    val radius = if (upcoming) 11.dp.toPx() else 8.dp.toPx()
                    val stroke = 2.dp.toPx()
                    if (index > 0) drawLine(if (previousDone) active else idle,
                        Offset(center.x, 0f), Offset(center.x, y - radius), stroke)
                    if (index < steps.lastIndex) drawLine(if (done) active else idle,
                        Offset(center.x, y + radius), Offset(center.x, size.height), stroke)
                },
                contentAlignment = Alignment.TopCenter
            ) {
                if (upcoming) {
                    Icon(ModernIcons.MilestonePin, null, Modifier.padding(top = 12.dp).size(24.dp), tint = active)
                } else {
                    val dot = Modifier.padding(top = 16.dp).size(16.dp)
                    Spacer(if (done) dot.background(active, CircleShape) else dot.border(3.dp, idle, CircleShape))
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 34.dp, bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Caption("STEP ${index + 1}  ·  $status", Modifier.weight(1f),
                    color = if (upcoming) readableAccent(active, Paper) else Muted)
                schedule()
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HomeControlRadius))
                    .then(if (editable) Modifier.appHapticClickable(
                        role = Role.Button, onClickLabel = "Edit milestone", onClick = edit
                    ) else Modifier), contentAlignment = Alignment.CenterStart) {
                    Text(step.title, color = Ink, fontFamily = PrimaryFontFamily,
                        fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp)
                }
                if (editable) {
                    options()
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                            .semantics {
                                toggleableState = ToggleableState(done)
                                contentDescription = step.actionLabel(index, next)
                            }
                            .appHapticClickable(enabled = done || upcoming, role = Role.Checkbox, onClick = toggle),
                        contentAlignment = Alignment.Center
                    ) {
                        if (done || upcoming) TaskCheckboxMark(done, Modifier.clearAndSetSemantics {}, size = 22.dp)
                        else Icon(ModernIcons.Lock, null, Modifier.size(18.dp), tint = Muted)
                    }
                }
            }
        }
    }
}
