package com.example.alivetasks.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.GoalItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@Composable
fun GoalsScreen(
    mainViewModel: MainViewModel,
    goals: List<Goal>
) {
    val isSyncingGoals = mainViewModel.isSyncingGoals.value
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingGoals)

    SwipeRefresh(
        state = swipeRefreshState,
        onRefresh = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_GOALS) }
    ) {
        if (goals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No goals found.",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_GOALS)
                    }) {
                        Text("Refresh Goals")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(goals, key = { it.id }) { goal ->
                    GoalItem(goal)
                }
            }
        }
    }
}
