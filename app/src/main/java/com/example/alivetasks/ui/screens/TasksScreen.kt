package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.ui.TaskItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import com.example.alivetasks.DateUtils
import com.example.alivetasks.GroupByOption
import android.util.Log

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TasksScreen(
    mainViewModel: MainViewModel,
    groupedTasks: Map<String, List<TaskWithRelatedNames>>,
    plans: List<PlanWithGoalName>,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTaskClicked: () -> Unit
) {
    val isSyncingTasks = mainViewModel.isSyncingTasks.value
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isSyncingTasks)
    var showFilterSheet by remember { mutableStateOf(false) }
    val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showGroupByMenu by remember { mutableStateOf(false) }
    val currentGroupByOption by mainViewModel.groupByOption.collectAsState()
    val groupByOptions = remember { GroupByOption.entries.toTypedArray() }
    val expandedStateMap = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(showFilterSheet, filterSheetState) {
        if (showFilterSheet) {
            try {
                filterSheetState.show()
            } catch (e: Exception) {
                Log.e("TasksScreen", "Error calling filterSheetState.show()", e)
            }
        } else {
            if (filterSheetState.isVisible) {
                try {
                    filterSheetState.hide()
                } catch (e: Exception) {
                    Log.e("TasksScreen", "Error calling filterSheetState.hide()", e)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tasks") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    SmallFloatingActionButton(
                        onClick = { showGroupByMenu = true },
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Icon(Icons.Filled.MoreVert, "Group By")
                    }
                    DropdownMenu(
                        expanded = showGroupByMenu,
                        onDismissRequest = { showGroupByMenu = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp))
                    ) {
                        groupByOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    mainViewModel.setGroupByOption(option)
                                    showGroupByMenu = false
                                },
                                trailingIcon = if (currentGroupByOption == option) {
                                    {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
                SmallFloatingActionButton(
                    onClick = { showFilterSheet = true },
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Icon(Icons.Filled.FilterList, "Filter Tasks")
                }
                FloatingActionButton(
                    onClick = onAddTaskClicked,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Icon(Icons.Filled.Add, "Add task")
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            SwipeRefresh(
                state = swipeRefreshState,
                onRefresh = { mainViewModel.triggerFullSyncTasks() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (groupedTasks.isEmpty() && !isSyncingTasks) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = "No tasks",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No tasks found.\nPull down to refresh or add a new task.",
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
                        ),
                    ) {
                        groupedTasks.forEach { (groupTitle, tasksInGroup) ->
                            if (tasksInGroup.isNotEmpty()) {
                                if (currentGroupByOption != GroupByOption.NONE) {
                                    expandedStateMap.putIfAbsent(groupTitle, true)
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .padding(vertical = 4.dp) 
                                                .background(
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(99.dp)
                                                )
                                                .clip(RoundedCornerShape(99.dp))
                                                .clickable { expandedStateMap[groupTitle] = !(expandedStateMap[groupTitle] ?: true) }
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = groupTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (currentGroupByOption == GroupByOption.NONE || (expandedStateMap[groupTitle] == true)) {
                                    items(tasksInGroup, key = { it.task.id }) { taskWithNames ->
                                        TaskItem(
                                            task = taskWithNames.task,
                                            planName = taskWithNames.planName,
                                            onTaskStatusChange = onTaskStatusChange,
                                            onEditRequest = { onEditTask(taskWithNames) },
                                        )
                                    }
                                }
                                if (currentGroupByOption != GroupByOption.NONE && groupedTasks.size > 1 && groupTitle != groupedTasks.keys.last()) {
                                    item { Spacer(modifier = Modifier.height(16.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
            dragHandle = null
        ) {
            FilterBottomSheetContent(
                plans = plans,
                currentFilterStartDate = mainViewModel.filterStartDate.collectAsState().value,
                currentFilterEndDate = mainViewModel.filterEndDate.collectAsState().value,
                currentFilterStatus = mainViewModel.filterStatus.collectAsState().value,
                currentFilterPriority = mainViewModel.filterPriority.collectAsState().value,
                currentFilterPlanId = mainViewModel.filterPlanId.collectAsState().value,
                onDismissRequest = { showFilterSheet = false },
                onApplyFilters = {
                    startDate, endDate, status, priority, planId ->
                    mainViewModel.setFilterDateRange(startDate, endDate)
                    mainViewModel.setFilterStatus(status)
                    mainViewModel.setFilterPriority(priority)
                    mainViewModel.setFilterPlanId(planId)
                    showFilterSheet = false
                },
                onClearFilters = {
                    mainViewModel.clearTaskFilters()
                    showFilterSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheetContent(
    plans: List<PlanWithGoalName>,
    currentFilterStartDate: Long?,
    currentFilterEndDate: Long?,
    currentFilterStatus: String?,
    currentFilterPriority: String?,
    currentFilterPlanId: String?,
    onDismissRequest: () -> Unit,
    onApplyFilters: (startDate: Long?, endDate: Long?, status: String?, priority: String?, planId: String?) -> Unit,
    onClearFilters: () -> Unit
) {
    var selectedStartDateMillis by remember { mutableStateOf(currentFilterStartDate) }
    var selectedEndDateMillis by remember { mutableStateOf(currentFilterEndDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var datePickerTargetIsStart by remember { mutableStateOf(true) }

    var status by remember { mutableStateOf(currentFilterStatus ?: "Any") }
    var priority by remember { mutableStateOf(currentFilterPriority ?: "Any") }
    var selectedPlanId by remember { mutableStateOf(currentFilterPlanId ?: "Any") }

    val statusOptions = remember { listOf("Any", "Not started", "In progress", "Done") }
    val priorityOptions = remember { listOf("Any", "Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate", "None") }
    val planOptions = remember(plans) { listOf("Any", "None") + plans.map { it.plan.planName } }
    val planDisplayToIdMap = remember(plans) { mapOf("Any" to "Any", "None" to "None") + plans.associate { it.plan.planName to it.plan.id } }
    val planIdToDisplayMap = remember(plans) { mapOf("Any" to "Any", "None" to "None") + plans.associate { it.plan.id to it.plan.planName } }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)
            .imePadding()
    ) {
        Text(
            "Filter Tasks", 
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 20.dp),
            color = MaterialTheme.colorScheme.onSurface
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false) 
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp) 
        ) {
            Text("Date Range", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            datePickerTargetIsStart = true
                            showDatePicker = true
                        }
                ) {
                    OutlinedTextField(
                        value = DateUtils.formatMillisToDisplayDate(selectedStartDateMillis),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Start Date") },
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            if (selectedStartDateMillis != null) {
                                IconButton(onClick = { selectedStartDateMillis = null }) {
                                    Icon(Icons.Filled.Clear, "Clear Start Date")
                                }
                            }
                        },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            datePickerTargetIsStart = false
                            showDatePicker = true
                        }
                ) {
                    OutlinedTextField(
                        value = DateUtils.formatMillisToDisplayDate(selectedEndDateMillis),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("End Date") },
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            if (selectedEndDateMillis != null) {
                                IconButton(onClick = { selectedEndDateMillis = null }) {
                                    Icon(Icons.Filled.Clear, "Clear End Date")
                                }
                            }
                        },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            if (showDatePicker) {
                val initialSelectedDate = if(datePickerTargetIsStart) selectedStartDateMillis else selectedEndDateMillis
                val datePickerState = rememberDatePickerState(
                    initialSelectedDateMillis = initialSelectedDate ?: DateUtils.getTodayMillis(),
                    yearRange = (2020..2030)
                )
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            val pickedDateMillis = datePickerState.selectedDateMillis
                            if (datePickerTargetIsStart) {
                                selectedStartDateMillis = pickedDateMillis
                            } else {
                                selectedEndDateMillis = pickedDateMillis
                            }
                            showDatePicker = false
                        }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                    },
                    colors = DatePickerDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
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
                            todayDateBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Text("Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FilterDropdown(options = statusOptions, selectedOption = status, onOptionSelected = { status = it })

            Text("Priority", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FilterDropdown(options = priorityOptions, selectedOption = priority, onOptionSelected = { priority = it })

            Text("Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FilterDropdown(
                options = planOptions,
                selectedOption = planIdToDisplayMap[selectedPlanId] ?: "Any",
                onOptionSelected = { selectedPlanId = planDisplayToIdMap[it] ?: "Any" }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onClearFilters, 
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Clear")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)){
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
                        val finalStatus = if (status == "Any") null else status
                        val finalPriority = if (priority == "Any") null else priority
                        val finalPlanId = if (selectedPlanId == "Any") null else if (selectedPlanId == "None") "None" else selectedPlanId
                        
                        onApplyFilters(selectedStartDateMillis, selectedEndDateMillis, finalStatus, finalPriority, finalPlanId)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text("Apply")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDropdown(options: List<String>, selectedOption: String, onOptionSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = null, 
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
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
                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedLabelColor = MaterialTheme.colorScheme.primary, 
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        ExposedDropdownMenu(
            expanded = expanded, 
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)).fillMaxWidth()
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
