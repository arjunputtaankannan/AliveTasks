package com.example.alivetasks.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme // Added import
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.alivetasks.DateUtils
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.Goal
import com.example.alivetasks.data.Plan
import com.example.alivetasks.getPriorityStyle
import com.example.alivetasks.ui.theme.Charcoal // Added import
import com.example.alivetasks.ui.theme.LightGray // Added import
import com.example.alivetasks.ui.theme.MenuBackgroundDark // Added import
import com.example.alivetasks.ui.theme.OffWhite // Added import
import java.util.Calendar

@Composable
fun PlanItem(plan: Plan, onClick: (Plan) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(plan) }
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            val itemName = plan.planName
            val priorityValue = plan.priority?.takeIf { it.isNotBlank() && it != "None" }

            val annotatedTitleString = buildAnnotatedString {
                append(itemName)
                priorityValue?.let {
                    append("  ")
                    appendInlineContent("priorityTag", "[$it]")
                }
            }
            val inlineContent = mutableMapOf<String, InlineTextContent>()
            priorityValue?.let { prioVal ->
                val (backgroundColor, textColor) = getPriorityStyle(prioVal) // Now uses imported getPriorityStyle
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
                text = annotatedTitleString,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                inlineContent = inlineContent
            )
            plan.description?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            plan.goalName?.takeIf { it.isNotBlank() }?.let { goalName ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Goal: $goalName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    mainViewModel: MainViewModel, 
    plans: List<Plan>,
    onAddPlanClicked: () -> Unit,
    onEditPlanClicked: (Plan) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Plans") },
                windowInsets = WindowInsets(0,0,0,0), // Consistent with TasksScreen
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPlanClicked,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Filled.Add, "Add new plan")
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) { 
            if (plans.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize() 
                        .padding(horizontal = 32.dp, vertical = 64.dp), 
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inbox,
                        contentDescription = "No plans", 
                        modifier = Modifier.size(64.dp), 
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) 
                    )
                    Spacer(modifier = Modifier.height(16.dp)) 
                    Text(
                        text = "No plans found.\nClick the + button to add one!", 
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
                    )
                ) {
                    items(plans, key = { it.id }) { plan ->
                        PlanItem(plan = plan, onClick = { onEditPlanClicked(plan) })
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanSheetContent(
    planToEdit: Plan?,
    onDismissRequest: () -> Unit,
    onSave: (originalPlan: Plan?, name: String, description: String?, startDate: String?, endDate: String?, priority: String?, goalId: String?) -> Unit,
    onDelete: (String) -> Unit,
    goals: List<Goal>
) {
    var planName by remember { mutableStateOf(planToEdit?.planName ?: "") }
    var planDescription by remember { mutableStateOf(planToEdit?.description ?: "") }
    var planNameError by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var selectedStartDateMillis by remember {
        mutableStateOf(DateUtils.parseUTCStringToMillis(planToEdit?.startDate))
    }

    var showEndDatePicker by remember { mutableStateOf(false) }
    var selectedEndDateMillis by remember {
        mutableStateOf(DateUtils.parseUTCStringToMillis(planToEdit?.endDate))
    }

    var isGoalDropdownExpanded by remember { mutableStateOf(false) }
    var selectedGoal by remember {
        mutableStateOf(
            if (planToEdit?.goalId != null) {
                goals.find { it.id == planToEdit.goalId }
            } else {
                null
            }
        )
    }

    val priorityOptions = listOf("Must Do", "Should Do", "Nice to Do", "Delegate", "Eliminate", "None")
    var selectedPriority by remember { mutableStateOf(planToEdit?.priority ?: "None") }
    var isPriorityDropdownExpanded by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val dialogTitle = if (planToEdit == null) "Add New Plan" else "Edit Plan"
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
                value = planName,
                onValueChange = {
                    planName = it
                    planNameError = null
                },
                label = { Text("Plan Name") },
                singleLine = true,
                isError = planNameError != null,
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

            if (planNameError != null) {
                Text(
                    planNameError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }

            OutlinedTextField(
                value = planDescription,
                onValueChange = { planDescription = it },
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
                label = "Goal",
                expanded = isGoalDropdownExpanded,
                onExpandedChange = { isGoalDropdownExpanded = it },
                selectedValue = selectedGoal?.goalName ?: "None",
                options = listOf("None") + goals.map { it.goalName },
                onOptionSelected = {
                    if (it == "None") selectedGoal = null
                    else selectedGoal = goals.find { g -> g.goalName == it }
                    isGoalDropdownExpanded = false
                },
                leadingIcon = Icons.Filled.TrackChanges, // Consistent with Goal icon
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
            horizontalArrangement = if (planToEdit != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (planToEdit != null) {
                OutlinedButton(
                    onClick = { onDelete(planToEdit.id) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete Plan")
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
                        if (planName.isBlank()) {
                            planNameError = "Plan name cannot be empty"
                        } else {
                            planNameError = null
                            val startDateString = DateUtils.formatMillisToUTCString(selectedStartDateMillis)
                            val endDateString = DateUtils.formatMillisToUTCString(selectedEndDateMillis)
                            val finalDescription = if (planDescription.isBlank()) null else planDescription.trim()
                            val finalPriority = if (selectedPriority == "None") null else selectedPriority
                            onSave(planToEdit, planName.trim(), finalDescription, startDateString, endDateString, finalPriority, selectedGoal?.id)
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
                containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite, // Updated
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite, // Updated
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
                containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite, // Updated
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = if (isSystemInDarkTheme()) Charcoal else OffWhite, // Updated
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
                .background(if (isSystemInDarkTheme()) MenuBackgroundDark else LightGray) // Updated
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