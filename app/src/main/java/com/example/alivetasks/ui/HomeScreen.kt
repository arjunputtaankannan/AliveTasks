package com.example.alivetasks.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField // Changed import
import androidx.compose.material3.OutlinedTextFieldDefaults // Added import
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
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
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.Habit
import com.example.alivetasks.data.Task
import com.example.alivetasks.ui.theme.Charcoal
import com.example.alivetasks.ui.theme.OffWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    mainViewModel: MainViewModel,
    habits: List<Habit>,
    tasksDue: List<Task>,
    todayTasks: List<Task>,
    upcomingTasks: List<Task>,
    tasksNoDueDate: List<Task>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (Task) -> Unit,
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
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) { 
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
                        border = BorderStroke(0.1.dp, MaterialTheme.colorScheme.error)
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
                                tasksDue.forEach { task ->
                                    TaskItem(
                                        task = task,
                                        onTaskStatusChange = onTaskStatusChange,
                                        onEditRequest = { onEditTask(task) }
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
                                todayTasks.forEach { task ->
                                    TaskItem(
                                        task = task,
                                        onTaskStatusChange = onTaskStatusChange,
                                        onEditRequest = { onEditTask(task) }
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
                                upcomingTasks.forEach { task ->
                                    TaskItem(
                                        task = task,
                                        onTaskStatusChange = onTaskStatusChange,
                                        onEditRequest = { onEditTask(task) }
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
                                tasksNoDueDate.forEach { task ->
                                    TaskItem(
                                        task = task,
                                        onTaskStatusChange = onTaskStatusChange,
                                        onEditRequest = { onEditTask(task) }
                                    )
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
            OutlinedTextField(
                value = habitName,
                onValueChange = onHabitNameChange,
                label = { Text("Habit Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    errorBorderColor = MaterialTheme.colorScheme.error,
                    errorLabelColor = MaterialTheme.colorScheme.error,
                    errorCursorColor = MaterialTheme.colorScheme.error,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    errorContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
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
        },
        containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite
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
                OutlinedTextField(
                    value = editedName,
                    onValueChange = onNameChange,
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        errorBorderColor = MaterialTheme.colorScheme.error,
                        errorLabelColor = MaterialTheme.colorScheme.error,
                        errorCursorColor = MaterialTheme.colorScheme.error,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                        errorContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                    )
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
        },
        containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite
    )
}

private fun getCurrentDateString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                    Spacer(modifier = Modifier.width(8.dp))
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
