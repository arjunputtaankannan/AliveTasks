package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items // Import items for LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Delete // Added for delete icon
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.ui.HabitItem // Import HabitItem
import com.example.alivetasks.ui.TaskItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@Composable
fun HomeScreen(
    mainViewModel: MainViewModel,
    habits: List<Habit>,
    tasksDue: List<TaskWithRelatedNames>,
    todayTasks: List<TaskWithRelatedNames>,
    upcomingTasks: List<TaskWithRelatedNames>,
    tasksNoDueDate: List<TaskWithRelatedNames>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onShowTaskBottomSheetChange: (Boolean) -> Unit,
    onMarkHabitStatusChange: (String, Boolean) -> Unit
) {
    var habitsExpanded by remember { mutableStateOf(true) }
    var dueExpanded by remember { mutableStateOf(true) }
    var todayExpanded by remember { mutableStateOf(true) }
    var upcomingExpanded by remember { mutableStateOf(true) }
    var noDueDateExpanded by remember { mutableStateOf(true) }

    var showAddHabitDialog by remember { mutableStateOf(false) }
    var newHabitName by rememberSaveable { mutableStateOf("") }
    var showEditHabitDialog by remember { mutableStateOf(false) }
    var habitToEdit by remember { mutableStateOf<Habit?>(null) }
    var editingHabitName by rememberSaveable { mutableStateOf("") }

    val isSyncingTasks by mainViewModel.isSyncingTasks
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingTasks)
    val tasksDuePresent = tasksDue.isNotEmpty()

    if (showAddHabitDialog) {
        AddHabitDialog(
            habitName = newHabitName,
            onHabitNameChange = { newHabitName = it },
            onDismissRequest = { showAddHabitDialog = false },
            onConfirm = {
                if (newHabitName.isNotBlank()) {
                    mainViewModel.insertHabit(newHabitName)
                    newHabitName = "" 
                }
                showAddHabitDialog = false
            }
        )
    }

    if (showEditHabitDialog && habitToEdit != null) {
        EditHabitDialog(
            habit = habitToEdit!!,
            editedName = editingHabitName,
            onNameChange = { editingHabitName = it },
            onDismissRequest = { 
                showEditHabitDialog = false 
                habitToEdit = null
                editingHabitName = ""
            },
            onConfirm = {
                if (editingHabitName.isNotBlank()) {
                    mainViewModel.updateHabit(habitToEdit!!.copy(name = editingHabitName))
                }
                showEditHabitDialog = false
                habitToEdit = null
                editingHabitName = ""
            },
            onDelete = { 
                mainViewModel.deleteHabit(habitToEdit!!)
                showEditHabitDialog = false
                habitToEdit = null
                editingHabitName = ""
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SwipeRefresh(state = swipeRefreshState, onRefresh = { mainViewModel.triggerIncrementalSyncTasks() }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 72.dp, 
                    start = 16.dp,
                    end = 16.dp
                ),
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) { // Adjusted padding here
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(99.dp)
                                        )
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { habitsExpanded = !habitsExpanded }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Habits",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Habits",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(onClick = { showAddHabitDialog = true }) { 
                                    Icon(
                                        imageVector = Icons.Filled.AddCircleOutline,
                                        contentDescription = "Add Habit",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (habitsExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (habits.isEmpty()) {
                                    Text(
                                        "No habits yet. Tap '+' to add one!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(start = 8.dp, top = 8.dp)
                                    )
                                } else {
                                    habits.forEach { habit -> 
                                        HabitItem(
                                            habit = habit,
                                            onEditHabit = { selectedHabit ->
                                                habitToEdit = selectedHabit
                                                editingHabitName = selectedHabit.name
                                                showEditHabitDialog = true
                                            },
                                            onToggleCompletion = onMarkHabitStatusChange
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (tasksDuePresent) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            border = BorderStroke(0.1.dp, Color(0xFFE57373))
                        ) {
                            Column(modifier = Modifier.padding(all = 16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(99.dp)
                                        )
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { dueExpanded = !dueExpanded }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = "Due Tasks",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Due",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (dueExpanded) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    tasksDue.forEach { taskWithNames ->
                                        TaskItem(
                                            task = taskWithNames.task,
                                            onTaskStatusChange = onTaskStatusChange,
                                            onEditRequest = { onEditTask(taskWithNames) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(all = 16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(99.dp)
                                    )
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { todayExpanded = !todayExpanded }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircleOutline,
                                    contentDescription = "Today's Tasks",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Today's tasks",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (todayExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (todayTasks.isEmpty()) {
                                    Text(
                                        "No tasks scheduled for today!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(start = 8.dp, top = 8.dp)
                                    )
                                } else {
                                    todayTasks.forEach { taskWithNames ->
                                        TaskItem(
                                            task = taskWithNames.task,
                                            onTaskStatusChange = onTaskStatusChange,
                                            onEditRequest = { onEditTask(taskWithNames) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(all = 16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(99.dp)
                                    )
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { upcomingExpanded = !upcomingExpanded }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "Upcoming Tasks",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Upcoming",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (upcomingExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (upcomingTasks.isEmpty()) {
                                    Text(
                                        "No upcoming tasks.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(start = 8.dp, top = 8.dp)
                                    )
                                } else {
                                    upcomingTasks.forEach { taskWithNames ->
                                        TaskItem(
                                            task = taskWithNames.task,
                                            onTaskStatusChange = onTaskStatusChange,
                                            onEditRequest = { onEditTask(taskWithNames) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (tasksNoDueDate.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(all = 16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(99.dp)
                                        )
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { noDueDateExpanded = !noDueDateExpanded }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inbox,
                                        contentDescription = "No Due Date Tasks",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "No Due Date",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (noDueDateExpanded) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    tasksNoDueDate.forEach { taskWithNames ->
                                        TaskItem(
                                            task = taskWithNames.task,
                                            onTaskStatusChange = onTaskStatusChange,
                                            onEditRequest = { onEditTask(taskWithNames) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } 

        FloatingActionButton(
            onClick = { onShowTaskBottomSheetChange(true) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.surface, 
            contentColor = MaterialTheme.colorScheme.onSurface 
        ) {
            Icon(Icons.Filled.Add, "Add new task")
        }
    } 
}

@Composable
fun AddHabitDialog(
    habitName: String,
    onHabitNameChange: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Add New Habit") },
        text = {
            TextField(
                value = habitName,
                onValueChange = onHabitNameChange,
                label = { Text("Habit Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditHabitDialog(
    habit: Habit,
    editedName: String,
    onNameChange: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Edit Habit") },
        text = {
            Column {
                TextField(
                    value = editedName,
                    onValueChange = onNameChange,
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { 
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismissRequest) {
                    Text("Cancel")
                }
            }
        }
    )
}
