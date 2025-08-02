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

@Composable
fun PlansScreen(mainViewModel: MainViewModel, plans: List<PlanWithGoalName>) {
    if (plans.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No plans found.", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { mainViewModel.triggerIncrementalSync(NotionRepository.ENTITY_PLANS) }) {
                Text("Refresh Plans")
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(plans, key = { it.plan.id }) { planWithGoalName -> PlanItem(planWithGoalName) }
        }
    }
}
