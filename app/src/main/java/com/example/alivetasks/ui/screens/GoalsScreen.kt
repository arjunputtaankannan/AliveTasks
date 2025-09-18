package com.example.alivetasks.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.Goal
import com.example.alivetasks.ui.GoalItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    mainViewModel: MainViewModel, 
    goals: List<Goal>,
    onAddGoalClicked: () -> Unit,
    onEditGoalClicked: (Goal) -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddGoalClicked,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Filled.Add, "Add new goal")
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) { // Match TasksScreen structure
            if (goals.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize() // Match TasksScreen
                        .padding(horizontal = 32.dp, vertical = 64.dp), // Match TasksScreen
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inbox,
                        contentDescription = "No goals", // Consistent
                        modifier = Modifier.size(64.dp), // Consistent
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) // Consistent
                    )
                    Spacer(modifier = Modifier.height(16.dp)) // Consistent
                    Text(
                        text = "No goals found.\nClick the + button to add one!", // Updated text to match TasksScreen style
                        style = MaterialTheme.typography.bodyLarge, // Consistent
                        textAlign = TextAlign.Center, // Consistent
                        color = MaterialTheme.colorScheme.onSurfaceVariant // Consistent
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues( // Match TasksScreen
                        top = 8.dp,
                        bottom = 72.dp, // For FAB consistency
                        start = 16.dp,
                        end = 16.dp
                    )
                    // Removed verticalArrangement and horizontalAlignment to rely on item padding and defaults
                ) {
                    items(goals, key = { it.id }) { goal ->
                        GoalItem(goal = goal, onClick = { onEditGoalClicked(goal) })
                        // GoalItem has Modifier.padding(vertical = 4.dp) on its Card,
                        // resulting in 8dp spacing between items, similar to TaskItem's bottom padding.
                    }
                }
            }
        }
    }
}
