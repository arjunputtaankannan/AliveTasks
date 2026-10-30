package com.example.alivetasks.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle // Icon for done
import androidx.compose.material.icons.filled.RadioButtonUnchecked // Icon for not done
import androidx.compose.material.icons.filled.Star // For streak
import androidx.compose.material.icons.filled.WorkspacePremium // For max streak
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Habit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

// Helper function to get current date as YYYY-MM-DD string
private fun getCurrentDateString(): String {
    return synchronized(dateFormat) { dateFormat.format(Date()) }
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
                horizontalArrangement = Arrangement.SpaceBetween // To push streak info to the end
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f, fill = false) // Allow name to take space but not push streak away
                )
                Spacer(modifier = Modifier.width(8.dp)) // Spacer between name and streak info
                Row(verticalAlignment = Alignment.CenterVertically) { // Row for streak and max streak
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
                    Spacer(modifier = Modifier.width(8.dp)) // Adjusted spacer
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
