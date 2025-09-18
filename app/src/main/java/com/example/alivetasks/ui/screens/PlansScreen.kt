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
import com.example.alivetasks.data.Plan
import com.example.alivetasks.ui.PlanItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    mainViewModel: MainViewModel, 
    plans: List<Plan>,
    onAddPlanClicked: () -> Unit,
    onEditPlanClicked: (Plan) -> Unit // Added to be passed to PlanItem
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPlanClicked,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Filled.Add, "Add new plan")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = if (plans.isNotEmpty()) PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp + 72.dp /* for FAB */) else PaddingValues(0.dp),
            verticalArrangement = if (plans.isNotEmpty()) Arrangement.spacedBy(12.dp) else Arrangement.Center,
            horizontalAlignment = if (plans.isEmpty()) Alignment.CenterHorizontally else Alignment.Start
        ) {
            if (plans.isEmpty()) {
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
                            text = "No plans found. Click the + button to add one!",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(plans, key = { it.id }) { plan ->
                    PlanItem(plan = plan, onClick = { onEditPlanClicked(plan) })
                }
            }
        }
    }
}
