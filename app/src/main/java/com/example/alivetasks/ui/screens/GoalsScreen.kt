package com.example.alivetasks.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.ui.GoalItem
// import com.google.accompanist.swiperefresh.SwipeRefresh // Removed
// import com.google.accompanist.swiperefresh.rememberSwipeRefreshState // Removed

@Composable
fun GoalsScreen(
    mainViewModel: MainViewModel, // mainViewModel might be unused now, consider removing if not needed for other purposes
    goals: List<Goal>
) {
    // val isSyncingGoals = mainViewModel.isSyncingGoals.value // Removed
    // val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingGoals) // Removed

    // SwipeRefresh removed
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = if (goals.isNotEmpty()) PaddingValues(horizontal = 16.dp, vertical = 12.dp) else PaddingValues(0.dp),
        verticalArrangement = if (goals.isNotEmpty()) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        horizontalAlignment = if (goals.isEmpty()) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (goals.isEmpty()) { // Simplified condition as isSyncingGoals is removed
            item {
                Column(
                    modifier = Modifier
                        .fillParentMaxSize()
                        .padding(horizontal = 32.dp, vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inbox,
                        contentDescription = "No goals",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No goals found.\nAdd goals to see them here.", // Updated text
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                GoalItem(goal)
            }
        }
    }
}
