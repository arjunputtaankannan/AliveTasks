package com.example.alivetasks.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme // Added import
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.Task
import com.example.alivetasks.DateUtils
import com.example.alivetasks.GroupByOption
import android.util.Log
import com.example.alivetasks.data.Plan
import com.example.alivetasks.getPriorityStyle
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.example.alivetasks.ui.theme.Charcoal // Added import
import com.example.alivetasks.ui.theme.LightGray // Added import
import com.example.alivetasks.ui.theme.MenuBackgroundDark // Added import
import com.example.alivetasks.ui.theme.OffWhite // Added import
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TasksScreen(
    mainViewModel: MainViewModel,
    groupedTasks: Map<String, List<Task>>,
    plans: List<Plan>, // This 'plans' is for FilterBottomSheetContent
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (Task) -> Unit,
    onAddTaskClicked: () -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showGroupByMenu by remember { mutableStateOf(false) }
    val currentGroupByOption by mainViewModel.groupByOption.collectAsState()
    val groupByOptions = remember { GroupByOption.entries.toTypedArray() }
    val expandedStateMap = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(showFilterSheet, filterSheetState) {
        if (showFilterSheet) {
            try { filterSheetState.show() } catch (e: Exception) { Log.e("TasksScreen", "Error calling filterSheetState.show()", e) }
        } else {
            if (filterSheetState.isVisible) {
                try { filterSheetState.hide() } catch (e: Exception) { Log.e("TasksScreen", "Error calling filterSheetState.hide()", e) }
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
                        modifier = Modifier
                            .background(if (isSystemInDarkTheme()) MenuBackgroundDark else LightGray) // Updated
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        groupByOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    mainViewModel.setGroupByOption(option)
                                    showGroupByMenu = false
                                },
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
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
            if (groupedTasks.isEmpty()) {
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
                        text = "No tasks found.\nAdd a new task or adjust your filters.",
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
                                items(tasksInGroup, key = { it.id }) { task ->
                                    TaskItem(
                                        task = task,
                                        onTaskStatusChange = onTaskStatusChange,
                                        onEditRequest = { onEditTask(task) }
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

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite, // Updated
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
    plans: List<Plan>,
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

    val statusOptions = remember { listOf("Any", "To-Do", "In Progress", "Done") }
    val priorityOptions = remember { listOf("Any", "Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate", "None") }
    val planOptions = remember(plans) { listOf("Any", "None") + plans.map { it.planName } }
    val planDisplayToIdMap = remember(plans) { mapOf("Any" to "Any", "None" to "None") + plans.associate { it.planName to it.id } }
    val planIdToDisplayMap = remember(plans) { mapOf("Any" to "Any", "None" to "None") + plans.associate { it.id to it.planName } }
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

            FilterDropdown(label = "Status", options = statusOptions, selectedOption = status, onOptionSelected = { status = it })
            FilterDropdown(label = "Priority", options = priorityOptions, selectedOption = priority, onOptionSelected = { priority = it })
            FilterDropdown(
                label = "Plan",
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
fun FilterDropdown(label: String, options: List<String>, selectedOption: String, onOptionSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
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
            modifier = Modifier
                .background(if (isSystemInDarkTheme()) MenuBackgroundDark else LightGray) // CORRECTED HERE
                .exposedDropdownSize(true)
                .clip(RoundedCornerShape(12.dp))
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
fun TaskItem(
    task: Task,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditRequest: () -> Unit
) {
    val isDone = task.status == "Done"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clickable { onEditRequest() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconToggleButton(
                    checked = isDone,
                    onCheckedChange = { onTaskStatusChange(task.id, it) }
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (isDone) "Mark as not done" else "Mark as done",
                        tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))

                val taskName = task.taskName
                val priorityValue = task.priority?.takeIf { it.isNotBlank() && it != "None" }

                val annotatedString = buildAnnotatedString {
                    append(taskName)
                    priorityValue?.let {
                        append("  ")
                        appendInlineContent("priorityTag", "[$it]")
                    }
                }

                val inlineContent = mutableMapOf<String, InlineTextContent>()
                priorityValue?.let { prioVal ->
                    val (backgroundColor, textColor) = getPriorityStyle(prioVal)
                    val tagStyle = MaterialTheme.typography.bodySmall
                    val density = LocalDensity.current

                    val horizontalPaddingDp = 6.dp
                    val verticalPaddingDp = 2.dp
                    
                    val tagFontSizeInDp = with(density) { tagStyle.fontSize.toDp() }
                    val placeholderHeightDp = tagFontSizeInDp + (verticalPaddingDp * 4)
                    val placeholderHeightSp = with(density) { placeholderHeightDp.toSp() }
                    val estimatedTextWidthDp = tagFontSizeInDp * prioVal.length * 0.7f
                    val placeholderWidthDp = estimatedTextWidthDp + (horizontalPaddingDp * 3)
                    val placeholderWidthSp = with(density) { placeholderWidthDp.toSp() }

                    inlineContent["priorityTag"] = InlineTextContent(
                        placeholder = Placeholder(
                            width = placeholderWidthSp,
                            height = placeholderHeightSp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                        )
                    ) {
                        Text(
                            text = prioVal,
                            style = tagStyle,
                            color = textColor,
                            modifier = Modifier
                                .background(
                                    color = backgroundColor,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = horizontalPaddingDp, vertical = verticalPaddingDp)
                        )
                    }
                }

                Text(
                    text = annotatedString,
                    style = MaterialTheme.typography.titleMedium,
                    inlineContent = inlineContent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSheetContent(
    taskToEdit: Task?,
    onDismissRequest: () -> Unit,
    onSave: (originalTask: Task?, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) -> Unit,
    onDelete: (String) -> Unit,
    plans: List<Plan>,
    isAddTaskFromWidget: Boolean = false
) {
    var taskName by remember { mutableStateOf(taskToEdit?.taskName ?: "") }
    var taskDescription by remember { mutableStateOf(taskToEdit?.taskDescription ?: "") }
    var taskNameError by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var selectedStartDateMillis by remember {
        mutableStateOf(
            if (taskToEdit == null && isAddTaskFromWidget) {
                DateUtils.getTodayMillis()
            } else {
                DateUtils.parseUTCStringToMillis(taskToEdit?.dueStartDate)
            }
        )
    }

    var showEndDatePicker by remember { mutableStateOf(false) }
    var selectedEndDateMillis by remember {
        mutableStateOf(
            if (taskToEdit == null && isAddTaskFromWidget) {
                null
            } else {
                DateUtils.parseUTCStringToMillis(taskToEdit?.dueEndDate)
            }
        )
    }

    var isPlanDropdownExpanded by remember { mutableStateOf(false) }
    var selectedPlan by remember {
        mutableStateOf(
            if (taskToEdit?.planId != null) {
                plans.find { it.id == taskToEdit.planId }
            } else {
                null
            }
        )
    }

    val priorityOptions = listOf("Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate", "None")
    var selectedPriority by remember { mutableStateOf(taskToEdit?.priority ?: "None") }
    var isPriorityDropdownExpanded by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val dialogTitle = if (taskToEdit == null) "Add New Task" else "Edit Task"
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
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
                .weight(1f, fill = false)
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
                    .fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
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
                    onClearDate = { selectedStartDateMillis = null }
                )
                ClickableDateDisplay(
                    modifier = Modifier.weight(1f),
                    label = "End Date",
                    dateMillis = selectedEndDateMillis,
                    onClick = { showEndDatePicker = true },
                    onClearDate = { selectedEndDateMillis = null }
                )
            }

            SheetDropdownMenu(
                label = "Plan",
                expanded = isPlanDropdownExpanded,
                onExpandedChange = { isPlanDropdownExpanded = it },
                selectedValue = selectedPlan?.planName ?: "None", // Changed access
                options = listOf("None") + plans.map { it.planName }, // Changed access
                onOptionSelected = {
                    if (it == "None") selectedPlan = null
                    else selectedPlan = plans.find { p -> p.planName == it } // Changed access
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
                    onClick = { onDelete(taskToEdit.id) }, // Changed access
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
                            onSave(taskToEdit, taskName.trim(), finalDescription, startDateString, endDateString, selectedPlan?.id, finalPriority) // Changed originalTask and selectedPlan access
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
    onClearDate: () -> Unit
) {
    Box(modifier = modifier.clickable(onClick = onClick)) {
        OutlinedTextField(
            value = DateUtils.formatMillisToDisplayDate(dateMillis),
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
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
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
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
    leadingIcon: ImageVector,
    maxDropdownHeight: Dp
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = { },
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
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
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
                .exposedDropdownSize(true)
                .heightIn(max = maxDropdownHeight)
                .background(if (isSystemInDarkTheme()) MenuBackgroundDark else LightGray) // CORRECTED HERE
                .clip(RoundedCornerShape(12.dp)),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onOptionSelected(option) },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)),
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
