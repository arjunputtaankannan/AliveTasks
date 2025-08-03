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
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.ui.PlanItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@Composable
fun PlansScreen(
    mainViewModel: MainViewModel,
    plans: List<PlanWithGoalName>
) {
    val isSyncingPlans = mainViewModel.isSyncingPlans.value
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingPlans)

    SwipeRefresh(
        state = swipeRefreshState,
        onRefresh = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS) }
    ) {
        if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No plans found.",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS)
                        }
                    ) {
                        Text("Refresh Plans")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(plans, key = { it.plan.id }) { planWithGoalName ->
                    PlanItem(planWithGoalName)
                }
            }
        }
    }
}
