package com.example.alivetasks.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons

@Composable
internal fun ProjectMilestoneTrail(
    milestones: List<ProjectMilestone>,
    enabled: Boolean,
    toggle: (ProjectMilestone) -> Unit
) {
    if (milestones.isEmpty()) return
    val next = milestones.indexOfFirst { it.completedAt == null }
    val connector = Muted.copy(alpha = .32f)
    val completedColor = Accent
    DetailCard {
        Caption("MILESTONES")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stepWidth = (maxWidth / milestones.size).coerceIn(72.dp, 120.dp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                milestones.forEachIndexed { index, milestone ->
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
                    val action = if (done) "Reopen ${milestone.title}" else "Complete ${milestone.title}"
                    Column(
                        Modifier.width(stepWidth)
                            .clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(enabled = enabled, role = Role.Button, onClickLabel = action) {
                                toggle(milestone)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.weight(1f).height(2.dp).background(incoming))
                                Spacer(Modifier.width(32.dp))
                                Spacer(Modifier.weight(1f).height(2.dp).background(outgoing))
                            }
                            if (done) {
                                TaskCheckboxMark(checked = true, size = 32.dp)
                            } else {
                                Box(
                                    Modifier.size(32.dp)
                                        .border(2.dp, if (upcoming) completedColor else connector, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (upcoming) {
                                        Icon(ModernIcons.PauseFilled, null, Modifier.size(20.dp), tint = completedColor)
                                    } else {
                                        Box(Modifier.size(width = 8.dp, height = 2.dp).background(Muted, CircleShape))
                                    }
                                }
                            }
                        }
                        Text(
                            milestone.title, Modifier.padding(horizontal = 4.dp),
                            color = if (done || upcoming) Ink else Muted,
                            fontFamily = PrimaryFontFamily, fontSize = 13.sp, lineHeight = 17.sp,
                            textAlign = TextAlign.Center
                        )
                        milestone.plannedAt?.let { Caption(shortDate(it)) }
                    }
                }
            }
        }
    }
}
