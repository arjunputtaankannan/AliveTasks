package com.example.alivetasks.ui.screens.projects

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme

private val colorOnTrack = Color(0xFF3B82F6) // Blue as requested
private val colorAtRisk  = Color(0xFFEF4444)
private val colorDone    = Color(0xFF10B981) // Green as requested

private data class HealthCardSpec(
    val id: String,
    val label: String,
    val value: String,
    val icon: ImageVector,
    val accentColor: Color
)

/**
 * Rich, large single-row Project Filter Capsules matching the visual weight of NotesScreen.
 * All 4 filter states (All, On Track, At Risk, Done) fit in a single row with 8.dp spacing
 * and zero horizontal scrolling.
 */
@Composable
fun PortfolioHealthGrid(
    totalCount: Int,
    onTrackCount: Int,
    atRiskCount: Int,
    completedCount: Int,
    activeFilterId: String,
    onFilterSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    fun toggle(id: String) = onFilterSelected(if (activeFilterId == id && id != "all") "all" else id)

    val cards = listOf(
        HealthCardSpec(
            id = "all",
            label = "All",
            value = "$totalCount",
            icon = ModernIcons.RoundedFolder,
            accentColor = colors.textPrimary
        ),
        HealthCardSpec(
            id = "on_track",
            label = "On Track",
            value = "$onTrackCount",
            icon = ModernIcons.Check,
            accentColor = colorOnTrack
        ),
        HealthCardSpec(
            id = "at_risk",
            label = "At Risk",
            value = "$atRiskCount",
            icon = ModernIcons.Sparkle,
            accentColor = if (atRiskCount > 0) colorAtRisk else colors.textSecondary
        ),
        HealthCardSpec(
            id = "completed",
            label = "Done",
            value = "$completedCount",
            icon = ModernIcons.Check,
            accentColor = colorDone
        )
    )

    // Single Row of 4 Rich Equal-Width Cards with generous 8.dp spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cards.forEach { spec ->
            val isSelected = activeFilterId == spec.id
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.04f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
                label = "healthCardScale"
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { toggle(spec.id) },
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) colors.actionPillBackground else colors.cardBackground,
                border = when {
                    isSelected -> null
                    spec.id == "at_risk" && atRiskCount > 0 -> BorderStroke(1.dp, colorAtRisk.copy(alpha = 0.35f))
                    else -> BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.20f))
                },
                shadowElevation = if (colors.isDark || !isSelected) 0.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top: Icon + Label
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.actionPillMutedContent else spec.accentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSelected) colors.actionPillMutedContent else spec.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Large Bold Value Count centered
                    Text(
                        text = spec.value,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = when {
                            isSelected -> colors.actionPillContent
                            spec.id == "at_risk" && atRiskCount > 0 -> colorAtRisk
                            else -> colors.textPrimary
                        },
                        maxLines = 1
                    )

                    // Bottom: Subtle decorative accent bar
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = if (isSelected) colors.actionPillMutedContent.copy(alpha = 0.4f) else spec.accentColor.copy(alpha = 0.25f),
                        modifier = Modifier
                            .width(18.dp)
                            .height(3.dp)
                    ) {}
                }
            }
        }
    }
}
