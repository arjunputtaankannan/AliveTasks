package com.example.alivetasks.ui.screens

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.PlanWithGoalName // Corrected import
import com.example.alivetasks.data.model.TaskWithRelatedNames // Corrected import

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskModalBottomSheet(
    showBottomSheet: Boolean,
    onDismissRequest: () -> Unit,
    taskToEdit: TaskWithRelatedNames?,
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    onDelete: (String) -> Unit,
    plans: List<PlanWithGoalName>,
    isAddTaskFromWidget: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
        ) {
            TaskSheetContent(
                taskToEdit = taskToEdit,
                onDismissRequest = onDismissRequest, 
                onSave = onSave,
                onDelete = onDelete,
                plans = plans,
                isAddTaskFromWidget = isAddTaskFromWidget
            )
        }
    }
}
