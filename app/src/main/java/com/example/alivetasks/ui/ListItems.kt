package com.example.alivetasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName

@Composable
fun getPriorityStyle(priorityName: String): Pair<Color, Color> {
    return when (priorityName) {
        "Must Do" -> Pair(Color(0xFFE57373), Color.Black)       // Lighter Red, Black text
        "Should Do" -> Pair(Color(0xFFF3DDCB), Color.Black)     // Lighter Orange, Black text
        "Nice to Do" -> Pair(Color(0xFF90CAF9), Color.DarkGray)    // Lighter Blue, Black text
        "Delegate" -> Pair(Color(0xFF616161), Color.White)      // Lighter Gray, Black text
        "Eliminate" -> Pair(Color(0xFF616161), Color.White)     // Lighter Gray, Black text
        else -> Pair(Color(0xFF616161), Color.White)            // Lighter Gray, Black text (Default)
    }
}

@Composable
fun TaskItem(
    task: Task,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditRequest: () -> Unit
) {
    val isDone = task.status == "Done"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clickable { onEditRequest() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)) { // Keeping existing padding from user's last version
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically 
            ) {
                IconToggleButton(
                    checked = isDone,
                    onCheckedChange = { onTaskStatusChange(task.id, it) }
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (isDone) "Mark as not done" else "Mark as done",
                        tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))

                val taskName = task.taskName
                val priorityValue = task.priority?.takeIf { it != "None" }

                val annotatedString = buildAnnotatedString {
                    append(taskName)
                    priorityValue?.let {
                        append(" ") 
                        appendInlineContent("priorityTag", "[$it]")
                    }
                }

                val inlineContent = mutableMapOf<String, InlineTextContent>()
                priorityValue?.let { prioVal ->
                    val (backgroundColor, textColor) = getPriorityStyle(prioVal)
                    val tagStyle = MaterialTheme.typography.bodySmall
                    val density = LocalDensity.current

                    val horizontalPaddingDp = 6.dp
                    val verticalPaddingDp = 2.dp
                    
                    val tagFontSizeInDp = with(density) { tagStyle.fontSize.toDp() }

                    // Calculate placeholder height 
                    val placeholderHeightDp = tagFontSizeInDp + (verticalPaddingDp * 4) // Adjusted calculation based on previous iterations
                    val placeholderHeightSp = with(density) { placeholderHeightDp.toSp() }

                    // Calculate placeholder width (heuristic)
                    val estimatedTextWidthDp = tagFontSizeInDp * prioVal.length * 0.7f 
                    val placeholderWidthDp = estimatedTextWidthDp + (horizontalPaddingDp * 3) // Adjusted calculation
                    val placeholderWidthSp = with(density) { placeholderWidthDp.toSp() }

                    inlineContent["priorityTag"] = InlineTextContent(
                        placeholder = Placeholder(
                            width = placeholderWidthSp,
                            height = placeholderHeightSp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter // Kept from user's last version
                        )
                    ) {
                        Text(
                            text = prioVal,
                            style = tagStyle,
                            color = textColor,
                            modifier = Modifier
                                .background(
                                    color = backgroundColor,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = horizontalPaddingDp, vertical = verticalPaddingDp)
                        )
                    }
                }

                Text(
                    text = annotatedString,
                    style = MaterialTheme.typography.titleMedium,
                    inlineContent = inlineContent
                )
            }
        }
    }
}

@Composable
fun GoalItem(goal: Goal) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                goal.goalName,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun PlanItem(planWithGoalName: PlanWithGoalName) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                planWithGoalName.plan.planName,
                style = MaterialTheme.typography.titleMedium
            )
            planWithGoalName.goalName?.let {
                Text(
                    "Goal: $it",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
