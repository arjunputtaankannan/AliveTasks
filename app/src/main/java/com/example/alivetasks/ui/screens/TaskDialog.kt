package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.alivetasks.DateUtils
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDialog(
    taskToEdit: TaskWithRelatedNames?,
    onDismissRequest: () -> Unit,
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    onDelete: (String) -> Unit, 
    plans: List<PlanWithGoalName>,
    isAddTaskFromWidget: Boolean = false
) {
    var taskName by remember { mutableStateOf(taskToEdit?.task?.taskName ?: "") }
    var taskDescription by remember { mutableStateOf(taskToEdit?.task?.taskDescription ?: "") }
    var taskNameError by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var selectedStartDateMillis by remember {
        mutableStateOf(
            if (taskToEdit == null && isAddTaskFromWidget) {
                DateUtils.getTodayMillis()
            } else {
                DateUtils.parseUTCStringToMillis(taskToEdit?.task?.dueStartDate)
            }
        )
    }

    var showEndDatePicker by remember { mutableStateOf(false) }
    var selectedEndDateMillis by remember { 
        mutableStateOf(
            if (taskToEdit == null && isAddTaskFromWidget) {
                null 
            } else {
                DateUtils.parseUTCStringToMillis(taskToEdit?.task?.dueEndDate)
            }
        )
    }

    var isPlanDropdownExpanded by remember { mutableStateOf(false) }
    var selectedPlan by remember {
        mutableStateOf(
            if (taskToEdit?.task?.planId != null) {
                plans.find { it.plan.id == taskToEdit.task.planId }
            } else {
                null
            }
        )
    }

    val priorityOptions = listOf("Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate")
    var selectedPriority by remember { mutableStateOf(taskToEdit?.task?.priority ?: "None") }
    var isPriorityDropdownExpanded by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val dialogTitle = if (taskToEdit == null) "Add Task" else "Edit Task"

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(0.dp),
            shape = RoundedCornerShape(25.dp),
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(dialogTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = taskName,
                        onValueChange = {
                            taskName = it
                            taskNameError = null
                        },
                        label = { Text("Task Name") },
                        singleLine = true,
                        isError = taskNameError != null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            errorBorderColor = MaterialTheme.colorScheme.error,
                            errorLabelColor = MaterialTheme.colorScheme.error,
                            errorCursorColor = MaterialTheme.colorScheme.error
                        )
                    )

                    if (taskNameError != null) {
                        Text(
                            taskNameError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = taskDescription,
                        onValueChange = { taskDescription = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showStartDatePicker = true },
                                shape = RoundedCornerShape(8.dp),
                                tonalElevation = 0.dp, 
                                color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatMillisToDisplayDate(selectedStartDateMillis),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selectedStartDateMillis != null) {
                                        IconButton(
                                            onClick = { selectedStartDateMillis = null },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear Start Date", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("End Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showEndDatePicker = true },
                                shape = RoundedCornerShape(8.dp),
                                tonalElevation = 0.dp, 
                                color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatMillisToDisplayDate(selectedEndDateMillis),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selectedEndDateMillis != null) {
                                        IconButton(
                                            onClick = { selectedEndDateMillis = null },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear End Date", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showStartDatePicker) {
                        val datePickerState = rememberDatePickerState(
                            initialSelectedDateMillis = selectedStartDateMillis ?: DateUtils.getTodayMillis(),
                            selectableDates = object : SelectableDates {}
                        )
                        DatePickerDialog(
                            onDismissRequest = { showStartDatePicker = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    selectedStartDateMillis = datePickerState.selectedDateMillis
                                    showStartDatePicker = false
                                }) {
                                    Text("OK")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showStartDatePicker = false }) {
                                    Text("Cancel")
                                }
                            },
                            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)) 
                        ) {
                            DatePicker(
                                state = datePickerState,
                                colors = DatePickerDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    dayContentColor = MaterialTheme.colorScheme.onSurface,
                                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                                    todayContentColor = MaterialTheme.colorScheme.primary,
                                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                                    dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }

                    if (showEndDatePicker) {
                        val datePickerState = rememberDatePickerState(
                            initialSelectedDateMillis = selectedEndDateMillis ?: selectedStartDateMillis ?: DateUtils.getTodayMillis(),
                            selectableDates = object : SelectableDates {
                                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                                    return selectedStartDateMillis == null || utcTimeMillis >= selectedStartDateMillis!!
                                }
                            }
                        )
                        DatePickerDialog(
                            onDismissRequest = { showEndDatePicker = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    selectedEndDateMillis = datePickerState.selectedDateMillis
                                    showEndDatePicker = false
                                }) {
                                    Text("OK")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showEndDatePicker = false }) {
                                    Text("Cancel")
                                }
                            },
                            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)) 
                        ) {
                            DatePicker(
                                state = datePickerState,
                                colors = DatePickerDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    dayContentColor = MaterialTheme.colorScheme.onSurface,
                                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                                    todayContentColor = MaterialTheme.colorScheme.primary,
                                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                                    dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }

                    Text("Plan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    ExposedDropdownMenuBox(
                        expanded = isPlanDropdownExpanded,
                        onExpandedChange = { isPlanDropdownExpanded = !isPlanDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedPlan?.plan?.planName ?: "None",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isPlanDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                        ExposedDropdownMenu(
                            expanded = isPlanDropdownExpanded,
                            onDismissRequest = { isPlanDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = screenHeight * 0.35f)
                                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)) 
                        ) {
                            DropdownMenuItem(
                                text = { Text("None", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = {
                                    selectedPlan = null
                                    isPlanDropdownExpanded = false
                                }
                            )

                            plans.forEach { planWithGoalName ->
                                DropdownMenuItem(
                                    text = { Text(planWithGoalName.plan.planName, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        selectedPlan = planWithGoalName
                                        isPlanDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Priority", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ExposedDropdownMenuBox(
                        expanded = isPriorityDropdownExpanded,
                        onExpandedChange = { isPriorityDropdownExpanded = !isPriorityDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedPriority,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isPriorityDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), 
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = isPriorityDropdownExpanded,
                            onDismissRequest = { isPriorityDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)) 
                        ) {
                            priorityOptions.forEach { priority ->
                                DropdownMenuItem(
                                    text = { Text(priority, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        selectedPriority = priority
                                        isPriorityDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween, 
                    verticalAlignment = Alignment.CenterVertically 
                ) {
                    if (taskToEdit != null) {
                        TextButton(
                            onClick = { 
                                onDelete(taskToEdit.task.id)
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Delete")
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    
                    Row {
                        TextButton(
                            onClick = onDismissRequest,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                if (taskName.isBlank()) {
                                    taskNameError = "Task name cannot be empty"
                                } else {
                                    taskNameError = null
                                    val startDateString = DateUtils.formatMillisToUTCString(selectedStartDateMillis)
                                    val endDateString = DateUtils.formatMillisToUTCString(selectedEndDateMillis)
                                    val finalDescription = if (taskDescription.isBlank()) null else taskDescription.trim()
                                    val finalPriority = if (selectedPriority == "None") null else selectedPriority
                                    onSave(taskToEdit?.task, taskName.trim(), finalDescription, startDateString, endDateString, selectedPlan?.plan?.id, finalPriority)
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}
