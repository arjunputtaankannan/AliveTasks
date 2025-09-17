package com.example.alivetasks.ui.screens

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.alivetasks.data.Plan
import com.example.alivetasks.data.Task

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskModalBottomSheet(
    showBottomSheet: Boolean,
    onDismissRequest: () -> Unit,
    taskToEdit: Task?, // Changed type
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    onDelete: (String) -> Unit,
    plans: List<Plan>, // Changed type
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
