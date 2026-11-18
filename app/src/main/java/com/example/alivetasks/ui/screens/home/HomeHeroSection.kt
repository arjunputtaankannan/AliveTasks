package com.example.alivetasks.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.theme.AppTheme

@Composable
fun DailySummaryCard(
    todayCompletedTasks: Int,
    todayTotalTasks: Int,
    habitsDoneToday: Int,
    totalHabits: Int,
    overdueCount: Int,
    bestStreak: Int,
    onNavigateToTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    val totalItems = todayTotalTasks + totalHabits
    val completed = todayCompletedTasks + habitsDoneToday
    val progress = if (totalItems > 0) (completed.toFloat() / totalItems).coerceIn(0f, 1f) else 1f

    val animProg by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "heroProgress"
    )
    val pct = (animProg * 100).toInt()

    val arcFg = colors.actionPillBackground
    val arcTrack = colors.cardSurfaceSubtle

    val (motiveTitle, motiveBody) = when {
        totalItems == 0 -> "Nothing scheduled" to "Enjoy your free time"
        pct == 100 -> "Perfect score!" to "Every task done today"
        pct >= 70 -> "Almost there!" to "Finish strong today"
        pct >= 40 -> "In good flow" to "Making steady progress"
        else -> "Let's get going" to "Your day is waiting"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Top Row: Progress Arc (Left) + Text & Action Pill (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Arc Ring
                Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 9.dp.toPx()
                        val inset = sw / 2f
                        val sz = Size(size.width - sw, size.height - sw)
                        drawArc(arcTrack, -90f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                        if (animProg > 0f) drawArc(arcFg, -90f, 360f * animProg, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$pct%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                letterSpacing = (-1).sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            "done",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = colors.textMuted
                        )
                    }
                }

                // Motivation Text + Action Capsule Button
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        motiveTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.5.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        motiveBody,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigateToTasks() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(ModernIcons.RoundedTasks, null, tint = colors.actionPillContent, modifier = Modifier.size(13.dp))
                            Text(
                                "$todayCompletedTasks/$todayTotalTasks tasks",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.actionPillContent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.dividerColor)
            Spacer(modifier = Modifier.height(14.dp))

            // Bottom 3 Stat Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    modifier = Modifier.weight(1f),
                    label = "Habits",
                    value = "$habitsDoneToday/$totalHabits",
                    icon = ModernIcons.RoundedFlame,
                    iconTint = Color(0xFFF59E0B)
                )
                StatChip(
                    modifier = Modifier.weight(1f),
                    label = "Streak",
                    value = "${bestStreak}d",
                    icon = ModernIcons.Asterisk,
                    iconTint = Color(0xFF10B981)
                )
                StatChip(
                    modifier = Modifier.weight(1f),
                    label = "Overdue",
                    value = if (overdueCount > 0) "$overdueCount" else "0",
                    icon = ModernIcons.Zap,
                    iconTint = if (overdueCount > 0) Color(0xFFEF4444) else colors.textMuted
                )
            }
        }
    }
}
