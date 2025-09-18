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
        topBar = {
            TopAppBar(
                title = { Text("Goals") },
                windowInsets = WindowInsets(0,0,0,0), // Consistent with TasksScreen
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                )
            )
        },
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
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) { 
            if (goals.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize() 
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
                        text = "No goals found.\nClick the + button to add one!", 
                        style = MaterialTheme.typography.bodyLarge, 
                        textAlign = TextAlign.Center, 
                        color = MaterialTheme.colorScheme.onSurfaceVariant 
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues( 
                        top = 8.dp,
                        bottom = 72.dp, 
                        start = 16.dp,
                        end = 16.dp
                    )
                ) {
                    items(goals, key = { it.id }) { goal ->
                        GoalItem(goal = goal, onClick = { onEditGoalClicked(goal) })
                    }
                }
            }
        }
    }
}
