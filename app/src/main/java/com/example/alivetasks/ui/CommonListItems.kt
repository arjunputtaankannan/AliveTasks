package com.example.alivetasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked // Already in ListItems
import androidx.compose.material.icons.filled.Star // For HabitItem
import androidx.compose.material.icons.filled.WorkspacePremium // For HabitItem
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp // For HabitItem
import com.example.alivetasks.data.Task
import com.example.alivetasks.data.Goal // Added for GoalItem
import com.example.alivetasks.data.Plan // Added for PlanItem
import com.example.alivetasks.data.Habit // Added for HabitItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- Existing content from ListItems.kt ---
@Composable
fun getPriorityStyle(priorityName: String): Pair<Color, Color> {
    return when (priorityName) {
        "Must Do" -> Pair(Color(0xFFE57373), Color.Black)
        "Should Do" -> Pair(Color(0xFFF3DDCB), Color.Black)
        "Nice to Do" -> Pair(Color(0xFF90CAF9), Color.DarkGray)
        "Delegate" -> Pair(Color(0xFF616161), Color.White)
        "Eliminate" -> Pair(Color(0xFF616161), Color.White)
        else -> Pair(Color(0xFF616161), Color.White)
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
    ) {
        Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)) {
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
                        append("  ")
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
                    val placeholderHeightDp = tagFontSizeInDp + (verticalPaddingDp * 4)
                    val placeholderHeightSp = with(density) { placeholderHeightDp.toSp() }
                    val estimatedTextWidthDp = tagFontSizeInDp * prioVal.length * 0.7f
                    val placeholderWidthDp = estimatedTextWidthDp + (horizontalPaddingDp * 3)
                    val placeholderWidthSp = with(density) { placeholderWidthDp.toSp() }

                    inlineContent["priorityTag"] = InlineTextContent(
                        placeholder = Placeholder(
                            width = placeholderWidthSp,
                            height = placeholderHeightSp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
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
fun PlanItem(plan: Plan) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                plan.planName,
                style = MaterialTheme.typography.titleMedium
            )
            plan.goalName?.let {
                Text(
                    "Goal: $it",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}


// Helper function to get current date as YYYY-MM-DD string
private fun getCurrentDateString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

// Helper to determine if the habit was completed today
private fun isHabitDoneToday(habit: Habit): Boolean {
    return habit.lastCompletionDate == getCurrentDateString()
}

@Composable
fun HabitItem(
    habit: Habit,
    onEditHabit: (Habit) -> Unit,
    onToggleCompletion: (habitId: String, isDone: Boolean) -> Unit
) {
    val doneToday = isHabitDoneToday(habit)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onEditHabit(habit) },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onToggleCompletion(habit.id, !doneToday) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (doneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (doneToday) "Mark as not done" else "Mark as done",
                    tint = if (doneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = "Current Streak",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${habit.streak}",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.WorkspacePremium,
                        contentDescription = "Max Streak",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${habit.maximumStreak}",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
