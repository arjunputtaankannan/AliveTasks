package com.example.alivetasks.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.CalendarViewMode
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    mainViewModel: MainViewModel,
    onAddNewTaskForDate: (LocalDate) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    val selectedDate by mainViewModel.selectedCalendarDate.collectAsStateWithLifecycle()
    val viewMode by mainViewModel.calendarViewMode.collectAsStateWithLifecycle()
    val datesWithTasks by mainViewModel.datesWithTasks.collectAsStateWithLifecycle()
    val tasksForDay by mainViewModel.tasksForSelectedCalendarDate.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()

    val today = remember { LocalDate.now() }
    var currentMonthDate by remember { mutableStateOf(selectedDate) }
    var currentWeekDate by remember { mutableStateOf(selectedDate) }

    LaunchedEffect(viewMode) {
        if (viewMode == CalendarViewMode.AGENDA) {
            mainViewModel.selectCalendarDate(today)
            currentMonthDate = today
        }
    }

    // Map tasks by date string (YYYY-MM-DD)
    val tasksByDate = remember(allTasks) {
        allTasks.filter { !it.task.dueStartDate.isNullOrBlank() }
            .groupBy { it.task.dueStartDate!! }
    }

    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()) }
    val weekRangeFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    val dateStripDays = remember(today) {
        val start = today.minusDays(14)
        (0..42).map { start.plusDays(it.toLong()) }
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Dynamic Navigation Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {

                    // Dynamic Navigation Header
                    when (viewMode) {
                        CalendarViewMode.AGENDA, CalendarViewMode.MONTH_GRID -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentMonthDate.format(monthFormatter),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selectedDate != today || currentMonthDate.month != today.month) {
                                        OutlinedButton(
                                            onClick = {
                                                mainViewModel.selectCalendarDate(today)
                                                currentMonthDate = today
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Today", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            val newDate = currentMonthDate.minusMonths(1)
                                            currentMonthDate = newDate
                                            mainViewModel.selectCalendarDate(newDate)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
                                    }

                                    IconButton(
                                        onClick = {
                                            val newDate = currentMonthDate.plusMonths(1)
                                            currentMonthDate = newDate
                                            mainViewModel.selectCalendarDate(newDate)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
                                    }

                                    CalendarViewMenu(
                                        currentMode = viewMode,
                                        onSelectMode = { mainViewModel.setCalendarViewMode(it) }
                                    )
                                }
                            }
                        }

                        CalendarViewMode.FULL_WEEK -> {
                            val fullWeekMonday = currentWeekDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                            val fullWeekSunday = fullWeekMonday.plusDays(6)
                            val isCurrentWeek = today >= fullWeekMonday && today <= fullWeekSunday

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${fullWeekMonday.format(weekRangeFormatter)} – ${fullWeekSunday.format(weekRangeFormatter)}, ${fullWeekSunday.year}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Full week (7 days) overview",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!isCurrentWeek) {
                                        OutlinedButton(
                                            onClick = {
                                                currentWeekDate = today
                                                mainViewModel.selectCalendarDate(today)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("This Week", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    IconButton(
                                        onClick = { currentWeekDate = currentWeekDate.minusWeeks(1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Week")
                                    }

                                    IconButton(
                                        onClick = { currentWeekDate = currentWeekDate.plusWeeks(1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Week")
                                    }

                                    CalendarViewMenu(
                                        currentMode = viewMode,
                                        onSelectMode = { mainViewModel.setCalendarViewMode(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Body Content based on View Mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (viewMode) {
                    CalendarViewMode.AGENDA -> {
                        AgendaContentView(
                            selectedDate = selectedDate,
                            tasksForDay = tasksForDay,
                            dayFormatter = dayFormatter,
                            dateStripDays = dateStripDays,
                            datesWithTasks = datesWithTasks,
                            today = today,
                            onSelectDate = { date ->
                                mainViewModel.selectCalendarDate(date)
                                currentMonthDate = date
                            },
                            onAddNewTaskForDate = onAddNewTaskForDate,
                            onStatusToggle = { id, isDone -> mainViewModel.updateTaskStatus(id, isDone) },
                            onEditTask = onEditTask
                        )
                    }

                    CalendarViewMode.FULL_WEEK -> {
                        FullWeekContentView(
                            currentWeekDate = currentWeekDate,
                            selectedDate = selectedDate,
                            tasksByDate = tasksByDate,
                            today = today,
                            dayFormatter = dayFormatter,
                            onSelectDate = { date -> mainViewModel.selectCalendarDate(date) },
                            onAddNewTaskForDate = onAddNewTaskForDate,
                            onStatusToggle = { id, isDone -> mainViewModel.updateTaskStatus(id, isDone) },
                            onEditTask = onEditTask
                        )
                    }

                    CalendarViewMode.MONTH_GRID -> {
                        MonthGridContentView(
                            currentMonthDate = currentMonthDate,
                            selectedDate = selectedDate,
                            today = today,
                            tasksByDate = tasksByDate,
                            dayFormatter = dayFormatter,
                            onSelectDate = { date -> mainViewModel.selectCalendarDate(date) },
                            onAddNewTaskForDate = onAddNewTaskForDate,
                            onStatusToggle = { id, isDone -> mainViewModel.updateTaskStatus(id, isDone) },
                            onEditTask = onEditTask
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarViewMenu(
    currentMode: CalendarViewMode,
    onSelectMode: (CalendarViewMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Switch Calendar View",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Agenda View") },
                leadingIcon = {
                    Icon(
                        Icons.Default.CalendarViewDay,
                        contentDescription = null,
                        tint = if (currentMode == CalendarViewMode.AGENDA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == CalendarViewMode.AGENDA) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(CalendarViewMode.AGENDA)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Full Week (7 Days)") },
                leadingIcon = {
                    Icon(
                        Icons.Default.CalendarViewWeek,
                        contentDescription = null,
                        tint = if (currentMode == CalendarViewMode.FULL_WEEK) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == CalendarViewMode.FULL_WEEK) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(CalendarViewMode.FULL_WEEK)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = { Text("Month Grid") },
                leadingIcon = {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = if (currentMode == CalendarViewMode.MONTH_GRID) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == CalendarViewMode.MONTH_GRID) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(CalendarViewMode.MONTH_GRID)
                    expanded = false
                }
            )
        }
    }
}

// -------------------------------------------------------------
// 1. AGENDA VIEW (Tasks on Top, Date Strip Below)
// -------------------------------------------------------------
@Composable
private fun AgendaContentView(
    selectedDate: LocalDate,
    tasksForDay: List<TaskWithRelatedNames>,
    dayFormatter: DateTimeFormatter,
    dateStripDays: List<LocalDate>,
    datesWithTasks: Set<String>,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onAddNewTaskForDate: (LocalDate) -> Unit,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // TOP: Tasks for Selected Day
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedDate.format(dayFormatter),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "${tasksForDay.size} items",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (tasksForDay.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )
                    Text(
                        text = "No tasks scheduled for this day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Button(
                        onClick = { onAddNewTaskForDate(selectedDate) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule a Task")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasksForDay, key = { it.task.id }) { item ->
                    TeamsEventCard(
                        taskWithProject = item,
                        onStatusToggle = onStatusToggle,
                        onClick = { onEditTask(item) }
                    )
                }
            }
        }

        // BELOW: Calendar Date Strip (Appears below tasks)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ) {
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()

            LaunchedEffect(Unit) {
                val idx = dateStripDays.indexOf(today)
                if (idx >= 0) {
                    listState.scrollToItem((idx - 2).coerceAtLeast(0))
                }
            }

            LaunchedEffect(selectedDate) {
                val idx = dateStripDays.indexOf(selectedDate)
                if (idx >= 0) {
                    listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
                }
            }

            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dateStripDays) { date ->
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val hasTasks = datesWithTasks.contains(date.toString())
                    val dayOfWeekName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()

                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectDate(date) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dayOfWeekName.take(3),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.outline
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasTasks) {
                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primary
                                    } else Color.Transparent
                                )
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 2. FULL WEEK VIEW (7 Days: Mon to Sun - Tasks Top, Calendar Below)
// -------------------------------------------------------------
@Composable
private fun FullWeekContentView(
    currentWeekDate: LocalDate,
    selectedDate: LocalDate,
    tasksByDate: Map<String, List<TaskWithRelatedNames>>,
    today: LocalDate,
    dayFormatter: DateTimeFormatter,
    onSelectDate: (LocalDate) -> Unit,
    onAddNewTaskForDate: (LocalDate) -> Unit,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    val fullWeekMonday = remember(currentWeekDate) {
        currentWeekDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val fullWeekDays = remember(fullWeekMonday) {
        (0..6).map { fullWeekMonday.plusDays(it.toLong()) }
    }
    val selectedDayTasks = tasksByDate[selectedDate.toString()] ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(fullWeekDays) { day ->
            val dayTasks = tasksByDate[day.toString()] ?: emptyList()
            val isToday = day == today
            val dayName = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
            val dayFormatted = day.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                border = if (isToday) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else null
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Day Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dayFormatted,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                            if (isToday) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "TODAY",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${dayTasks.size} tasks",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            IconButton(
                                onClick = { onAddNewTaskForDate(day) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add task for $dayName",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tasks inside this day's card
                    if (dayTasks.isEmpty()) {
                        Text(
                            text = "No work tasks scheduled",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dayTasks.forEach { taskItem ->
                                TeamsEventCard(
                                    taskWithProject = taskItem,
                                    onStatusToggle = onStatusToggle,
                                    onClick = { onEditTask(taskItem) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. MONTH GRID VIEW (Tasks Top, Month Grid Below)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthGridContentView(
    currentMonthDate: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    tasksByDate: Map<String, List<TaskWithRelatedNames>>,
    dayFormatter: DateTimeFormatter,
    onSelectDate: (LocalDate) -> Unit,
    onAddNewTaskForDate: (LocalDate) -> Unit,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    val firstDayOfMonth = remember(currentMonthDate) { currentMonthDate.withDayOfMonth(1) }
    val daysInMonth = remember(firstDayOfMonth) { firstDayOfMonth.lengthOfMonth() }
    val startDayOfWeek = remember(firstDayOfMonth) { firstDayOfMonth.dayOfWeek.value } // 1 = Monday, 7 = Sunday
    val leadingEmptyDays = startDayOfWeek - 1

    val totalCells = remember(leadingEmptyDays, daysInMonth) {
        val count = leadingEmptyDays + daysInMonth
        if (count > 35) 42 else 35
    }

    val gridDates = remember(firstDayOfMonth, leadingEmptyDays, totalCells) {
        val start = firstDayOfMonth.minusDays(leadingEmptyDays.toLong())
        (0 until totalCells).map { start.plusDays(it.toLong()) }
    }

    val weekRows = remember(gridDates) { gridDates.chunked(7) }
    var selectedDayForBottomSheet by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        // Weekday Column Headers (Mon to Sun)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { dayLabel ->
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Full-screen 7-Column Month Grid (each week row fills equal weight of remaining height)
        weekRows.forEach { weekRow ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 1.5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                weekRow.forEach { date ->
                    val isCurrentMonth = date.month == currentMonthDate.month
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val dayTasks = tasksByDate[date.toString()] ?: emptyList()

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectDate(date)
                                selectedDayForBottomSheet = date
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
                        else if (isCurrentMonth) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.10f),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        else if (isToday) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                        else androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            val availableHeightVal = (maxHeight.value - 24f).coerceAtLeast(0f)
                            val chipHeightVal = 12.5f
                            val moreLabelHeightVal = 12f

                            val (visibleTasks, overflowCount) = remember(dayTasks, availableHeightVal) {
                                val totalNeeded = dayTasks.size * chipHeightVal
                                if (totalNeeded <= availableHeightVal) {
                                    Pair(dayTasks, 0)
                                } else {
                                    val maxChipsWithMore = ((availableHeightVal - moreLabelHeightVal) / chipHeightVal).toInt().coerceAtLeast(1)
                                    val countToShow = minOf(dayTasks.size, maxChipsWithMore)
                                    Pair(dayTasks.take(countToShow), dayTasks.size - countToShow)
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.Start
                            ) {
                                // Date number badge (Google Calendar style)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp, vertical = 1.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isToday) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 10.sp
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else if (!isCurrentMonth) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (dayTasks.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(getTaskPriorityColor(dayTasks[0].task.priority))
                                        )
                                    }
                                }

                                // Notion / Google Calendar mini task chips
                                if (visibleTasks.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                                    ) {
                                        visibleTasks.forEach { item ->
                                            val task = item.task
                                            val isDone = task.status == "Done"
                                            val pillColor = if (isDone) Color.Gray else getTaskPriorityColor(task.priority)

                                            Surface(
                                                shape = RoundedCornerShape(3.dp),
                                                color = pillColor.copy(alpha = if (isDone) 0.15f else 0.22f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onEditTask(item) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(pillColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = task.taskName,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                                        ),
                                                        color = if (isDone) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        if (overflowCount > 0) {
                                            Text(
                                                text = "+$overflowCount more",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(start = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet on Day Cell Tap
    selectedDayForBottomSheet?.let { date ->
        val tasksForSelectedDate = tasksByDate[date.toString()] ?: emptyList()
        ModalBottomSheet(
            onDismissRequest = { selectedDayForBottomSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = date.format(dayFormatter),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${tasksForSelectedDate.size} scheduled items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Button(
                        onClick = {
                            selectedDayForBottomSheet = null
                            onAddNewTaskForDate(date)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Task")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (tasksForSelectedDate.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tasks for this day",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tasksForSelectedDate, key = { it.task.id }) { item ->
                            TeamsEventCard(
                                taskWithProject = item,
                                onStatusToggle = onStatusToggle,
                                onClick = {
                                    selectedDayForBottomSheet = null
                                    onEditTask(item)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Microsoft Teams Style Event / Task Card with colored left border
// -------------------------------------------------------------
@Composable
fun TeamsEventCard(
    taskWithProject: TaskWithRelatedNames,
    onStatusToggle: (taskId: String, isDone: Boolean) -> Unit,
    onClick: () -> Unit
) {
    val task = taskWithProject.task
    val isDone = task.status == "Done"
    val primaryColor = MaterialTheme.colorScheme.primary

    val stripeColor = remember(taskWithProject.projectColor, task.priority, primaryColor) {
        if (!taskWithProject.projectColor.isNullOrBlank()) {
            try { Color(android.graphics.Color.parseColor(taskWithProject.projectColor)) }
            catch (e: Exception) { primaryColor }
        } else {
            when (task.priority) {
                "High" -> Color(0xFFEF4444)
                "Medium" -> Color(0xFFF59E0B)
                "Low" -> Color(0xFF10B981)
                else -> primaryColor
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Microsoft Teams Signature Left Color Accent Stripe
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(5.dp)
                    .background(if (isDone) Color.Gray.copy(alpha = 0.4f) else stripeColor)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onStatusToggle(task.id, !isDone) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.taskName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!task.taskDescription.isNullOrBlank()) {
                        Text(
                            text = task.taskDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        taskWithProject.projectName?.let { projName ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = stripeColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "📁 $projName",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = stripeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (task.totalSubtasksCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = stripeColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "☑ ${task.completedSubtasksCount}/${task.totalSubtasksCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = stripeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = stripeColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = task.priority,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = stripeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun getTaskPriorityColor(priority: String?): Color {
    return when (priority) {
        "High" -> Color(0xFFEF4444)
        "Medium" -> Color(0xFFF59E0B)
        "Low" -> Color(0xFF10B981)
        else -> Color(0xFF3B82F6)
    }
}
