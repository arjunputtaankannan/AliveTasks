package com.example.alivetasks.ui.screens.projects

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.theme.AppTheme

@Composable
fun ProjectsCapsulesBar(
    filterCapsules: List<ProjectCapsuleItem>,
    activeFilterId: String,
    uiAnimationsEnabled: Boolean,
    onFilterSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(filterCapsules, key = { it.id }) { item ->
            val isSelected = activeFilterId == item.id

            val pillBg = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground
            val pillBorder = if (isSelected) null else colors.secondaryPillBorder
            val topTextColor = if (isSelected) colors.actionPillMutedContent else colors.textSecondary
            val centerNumberColor = if (isSelected) colors.actionPillContent else colors.textPrimary
            val bottomBadgeBg = if (isSelected) colors.actionPillSubtleBadgeBg else colors.cardSurfaceSubtle
            val bottomBadgeTextColor = if (isSelected) colors.actionPillSubtleBadgeText else colors.textSecondary

            val pillScale by animateFloatAsState(
                targetValue = if (isSelected && uiAnimationsEnabled) 1.05f else 1.0f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = 320f),
                label = "projectFilterPillScale"
            )

            Surface(
                modifier = Modifier
                    .widthIn(min = 78.dp, max = 98.dp)
                    .height(94.dp)
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        val newId = if (activeFilterId == item.id && item.id != "all") "all" else item.id
                        onFilterSelected(newId)
                    },
                shape = RoundedCornerShape(22.dp),
                color = pillBg,
                border = pillBorder,
                shadowElevation = if (colors.isDark || isSelected) 0.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 9.dp, horizontal = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.wrapContentSize()
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = topTextColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.5.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    textAlign = TextAlign.Center
                                ),
                                color = topTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = "${item.count}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = centerNumberColor
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = bottomBadgeBg
                    ) {
                        Text(
                            text = item.subLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp
                            ),
                            color = bottomBadgeTextColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
