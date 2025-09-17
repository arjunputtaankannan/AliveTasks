package com.example.alivetasks.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.example.alivetasks.data.Plan
import com.example.alivetasks.data.Task

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDialog(
    showBottomSheet: Boolean, // New parameter
    taskToEdit: Task?, // Changed type
    onDismissRequest: () -> Unit,
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    onDelete: (String) -> Unit,
    plans: List<Plan>, // Changed type
    isAddTaskFromWidget: Boolean = false
) {
    TaskModalBottomSheet(
        showBottomSheet = showBottomSheet,
        onDismissRequest = onDismissRequest,
        taskToEdit = taskToEdit,
        onSave = onSave,
        onDelete = onDelete,
        plans = plans,
        isAddTaskFromWidget = isAddTaskFromWidget
    )
}
