package com.example.alivetasks.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.PlanWithGoalName // Corrected import
import com.example.alivetasks.data.model.TaskWithRelatedNames // Corrected import

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDialog(
    showBottomSheet: Boolean, // New parameter
    taskToEdit: TaskWithRelatedNames?,
    onDismissRequest: () -> Unit,
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    onDelete: (String) -> Unit,
    plans: List<PlanWithGoalName>,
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
