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
import com.example.alivetasks.data.model.PlanWithGoalName // Corrected import
import com.example.alivetasks.ui.PlanItem
// SwipeRefresh imports removed

@Composable
fun PlansScreen(
    mainViewModel: MainViewModel, // mainViewModel is kept if other local data-related states are needed in the future
    plans: List<PlanWithGoalName>
) {
    // SwipeRefresh related states and logic removed

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = if (plans.isNotEmpty()) PaddingValues(horizontal = 16.dp, vertical = 12.dp) else PaddingValues(0.dp),
        verticalArrangement = if (plans.isNotEmpty()) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        horizontalAlignment = if (plans.isEmpty()) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (plans.isEmpty()) { // Simplified condition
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
                        contentDescription = "No plans",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No plans found.", // Updated text
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(plans, key = { it.plan.id }) { planWithGoalName ->
                PlanItem(planWithGoalName)
            }
        }
    }
}
