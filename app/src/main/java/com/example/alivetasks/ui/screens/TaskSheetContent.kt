package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alivetasks.DateUtils
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSheetContent(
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

    val priorityOptions = listOf("Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate", "None")
    var selectedPriority by remember { mutableStateOf(taskToEdit?.task?.priority ?: "None") }
    var isPriorityDropdownExpanded by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp 
    val dialogTitle = if (taskToEdit == null) "Add New Task" else "Edit Task"
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)
            .imePadding()
    ) {
        Text(
            dialogTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 20.dp),
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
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

            if (taskNameError != null) {
                Text(
                    taskNameError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }

            OutlinedTextField(
                value = taskDescription,
                onValueChange = { taskDescription = it },
                label = { Text("Description") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp),
                leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = "Description", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                shape = RoundedCornerShape(12.dp),
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClickableDateDisplay(
                    modifier = Modifier.weight(1f),
                    label = "Start Date",
                    dateMillis = selectedStartDateMillis,
                    onClick = { showStartDatePicker = true },
                    onClearDate = { selectedStartDateMillis = null },
                    icon = Icons.Filled.CalendarToday
                )
                ClickableDateDisplay(
                    modifier = Modifier.weight(1f),
                    label = "End Date",
                    dateMillis = selectedEndDateMillis,
                    onClick = { showEndDatePicker = true },
                    onClearDate = { selectedEndDateMillis = null },
                    icon = Icons.Filled.EditCalendar
                )
            }

            SheetDropdownMenu(
                label = "Plan",
                expanded = isPlanDropdownExpanded,
                onExpandedChange = { isPlanDropdownExpanded = it },
                selectedValue = selectedPlan?.plan?.planName ?: "None",
                options = listOf("None") + plans.map { it.plan.planName },
                onOptionSelected = {
                    if (it == "None") selectedPlan = null
                    else selectedPlan = plans.find { p -> p.plan.planName == it }
                    isPlanDropdownExpanded = false
                },
                leadingIcon = Icons.Filled.PlaylistAddCheck,
                maxDropdownHeight = screenHeight * 0.3f
            )

            SheetDropdownMenu(
                label = "Priority",
                expanded = isPriorityDropdownExpanded,
                onExpandedChange = { isPriorityDropdownExpanded = it },
                selectedValue = selectedPriority,
                options = priorityOptions,
                onOptionSelected = {
                    selectedPriority = it
                    isPriorityDropdownExpanded = false
                },
                leadingIcon = Icons.Filled.Flag,
                maxDropdownHeight = screenHeight * 0.3f
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (taskToEdit != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (taskToEdit != null) {
                OutlinedButton(
                    onClick = { onDelete(taskToEdit.task.id) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete Task")
                    Spacer(Modifier.width(8.dp))
                    Text("Delete")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                     onClick = onDismissRequest,
                     shape = RoundedCornerShape(12.dp),
                     border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                     colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Cancel")
                }
                Button(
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text("Save")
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
                TextButton(
                    onClick = {
                        selectedStartDateMillis = datePickerState.selectedDateMillis
                        showStartDatePicker = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showStartDatePicker = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text("Cancel") }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
            )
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
                    disabledDayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    disabledSelectedDayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                    selectedYearContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    currentYearContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    yearContentColor = MaterialTheme.colorScheme.onSurface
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
                 override fun isSelectableYear(year: Int): Boolean {
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                    return year in (currentYear - 100)..(currentYear + 100)
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedEndDateMillis = datePickerState.selectedDateMillis
                        showEndDatePicker = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEndDatePicker = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text("Cancel") }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
            )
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
                    disabledDayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    disabledSelectedDayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                    selectedYearContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    currentYearContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    yearContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClickableDateDisplay(
    modifier: Modifier = Modifier,
    label: String,
    dateMillis: Long?,
    onClick: () -> Unit,
    onClearDate: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Box(modifier = modifier.clickable(onClick = onClick)) {
        OutlinedTextField(
            value = DateUtils.formatMillisToDisplayDate(dateMillis),
            onValueChange = {}, 
            readOnly = true,
            enabled = false, 
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                if (dateMillis != null) {
                    IconButton(onClick = onClearDate) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear $label", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(), 
            shape = RoundedCornerShape(12.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface, 
                focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                disabledBorderColor = MaterialTheme.colorScheme.outline, 
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant, 
                focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant, 
                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant 
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetDropdownMenu(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    maxDropdownHeight: androidx.compose.ui.unit.Dp
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(leadingIcon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable)
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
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
                focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxDropdownHeight)
                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onOptionSelected(option) },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.onSurface,
                        leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        trailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        )
                )
            }
        }
    }
}
