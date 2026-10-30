package com.example.alivetasks.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import com.example.alivetasks.ui.TaskCardItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.example.alivetasks.CalendarViewMode
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.Locale
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    mainViewModel: MainViewModel,
    onAddNewTaskForDate: (LocalDate, String?) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onSwitchToTasksList: (() -> Unit)? = null
) {
    val selectedDate by mainViewModel.selectedCalendarDate.collectAsStateWithLifecycle()
    val viewMode by mainViewModel.calendarViewMode.collectAsStateWithLifecycle()
    val datesWithTasks by mainViewModel.datesWithTasks.collectAsStateWithLifecycle()
    val tasksForDay by mainViewModel.tasksForSelectedCalendarDate.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()

    val today = remember { LocalDate.now() }
    var currentMonthDate by remember { mutableStateOf(selectedDate) }
    var currentWeekDate by remember { mutableStateOf(selectedDate) }
    var timelineSearchQuery by remember { mutableStateOf("") }
    var isTimelineSearchVisible by remember { mutableStateOf(false) }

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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (viewMode == CalendarViewMode.MONTH_GRID) "Calendar" else "Agenda",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = currentMonthDate.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selectedDate != today || currentMonthDate.month != today.month) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    mainViewModel.selectCalendarDate(today)
                                                    currentMonthDate = today
                                                }
                                        ) {
                                            Text(
                                                text = "Today",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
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
                                        onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                        onSwitchToTasksList = onSwitchToTasksList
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Week",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = "${fullWeekMonday.format(weekRangeFormatter)} – ${fullWeekSunday.format(weekRangeFormatter)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!isCurrentWeek) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    currentWeekDate = today
                                                    mainViewModel.selectCalendarDate(today)
                                                }
                                        ) {
                                            Text(
                                                text = "This Week",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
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
                                        onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                        onSwitchToTasksList = onSwitchToTasksList
                                    )
                                }
                            }
                        }

                        CalendarViewMode.TIMELINE -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                mainViewModel.setCalendarViewMode(CalendarViewMode.MONTH_GRID)
                                            }
                                            .padding(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = "Month Overview",
                                            modifier = Modifier.size(22.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CalendarViewMenu(
                                            currentMode = viewMode,
                                            onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                            onSwitchToTasksList = onSwitchToTasksList
                                        )

                                        IconButton(
                                            onClick = {
                                                isTimelineSearchVisible = !isTimelineSearchVisible
                                                if (!isTimelineSearchVisible) timelineSearchQuery = ""
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Search Tasks",
                                                tint = if (isTimelineSearchVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                if (isTimelineSearchVisible) {
                                    OutlinedTextField(
                                        value = timelineSearchQuery,
                                        onValueChange = { timelineSearchQuery = it },
                                        placeholder = { Text("Search today's schedule...", fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        trailingIcon = {
                                            if (timelineSearchQuery.isNotEmpty()) {
                                                IconButton(onClick = { timelineSearchQuery = "" }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        shape = RoundedCornerShape(12.dp)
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
                            onAddNewTaskForDate = { date -> onAddNewTaskForDate(date, null) },
                            onStatusToggle = { id, isDone -> mainViewModel.updateTaskStatus(id, isDone) },
                            onEditTask = onEditTask,
                            onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                            onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) }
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
                            onAddNewTaskForDate = { date -> onAddNewTaskForDate(date, null) },
                            onStatusToggle = { id, isDone -> mainViewModel.updateTaskStatus(id, isDone) },
                            onEditTask = onEditTask,
                            onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                            onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) }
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
                            onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                            onAddNewTaskForDate = { date -> onAddNewTaskForDate(date, null) },
                            onStatusToggle = { id, isDone -> mainViewModel.updateTaskStatus(id, isDone) },
                            onEditTask = onEditTask
                        )
                    }

                    CalendarViewMode.TIMELINE -> {
                        TimelineContentView(
                            selectedDate = selectedDate,
                            tasksForDay = tasksForDay,
                            datesWithTasks = datesWithTasks,
                            today = today,
                            searchQuery = timelineSearchQuery,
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
    onSelectMode: (CalendarViewMode) -> Unit,
    onSwitchToTasksList: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = when (currentMode) {
                        CalendarViewMode.MONTH_GRID -> Icons.Default.CalendarMonth
                        CalendarViewMode.AGENDA -> Icons.Default.CalendarViewDay
                        CalendarViewMode.TIMELINE -> Icons.Default.Schedule
                        CalendarViewMode.FULL_WEEK -> Icons.Default.CalendarViewWeek
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when (currentMode) {
                        CalendarViewMode.MONTH_GRID -> "Month"
                        CalendarViewMode.AGENDA -> "Agenda"
                        CalendarViewMode.TIMELINE -> "Timeline"
                        CalendarViewMode.FULL_WEEK -> "Week"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Switch Calendar View",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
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
                text = { Text("Timeline Schedule") },
                leadingIcon = {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (currentMode == CalendarViewMode.TIMELINE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (currentMode == CalendarViewMode.TIMELINE) {
                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                } else null,
                onClick = {
                    onSelectMode(CalendarViewMode.TIMELINE)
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

            if (onSwitchToTasksList != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                DropdownMenuItem(
                    text = { Text("Task List View") },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = {
                        onSwitchToTasksList()
                        expanded = false
                    }
                )
            }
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
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit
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
                    TaskCardItem(
                        taskWithProject = item,
                        onStatusToggle = onStatusToggle,
                        onClick = { onEditTask(item) },
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask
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
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit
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
                                TaskCardItem(
                                    taskWithProject = taskItem,
                                    onStatusToggle = onStatusToggle,
                                    onClick = { onEditTask(taskItem) },
                                    onStartFocus = onStartFocus,
                                    onToggleSubtask = onToggleSubtask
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
    onSelectMode: (CalendarViewMode) -> Unit,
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
                                onSelectMode(CalendarViewMode.TIMELINE)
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

// -------------------------------------------------------------
// 4. TIMELINE SCHEDULE VIEW (Hourly Day Planner with Time Blocks)
// -------------------------------------------------------------

data class TimelineEvent(
    val taskWithProject: TaskWithRelatedNames,
    val startHour: Float,
    val endHour: Float,
    val timeLabel: String,
    val displayTitle: String,
    val colorIndex: Int
)

private data class TimelineCardPalette(
    val stripeColor: Color,
    val lightBg: Color,
    val darkBg: Color,
    val textLightColor: Color
)

private val TIMELINE_COLOR_PALETTES = listOf(
    // 0: Soft Pink / Rose (FREE TIME: Get Ready)
    TimelineCardPalette(
        stripeColor = Color(0xFFF43F5E),
        lightBg = Color(0xFFFFF1F2),
        darkBg = Color(0xFF38141C),
        textLightColor = Color(0xFFBE123C)
    ),
    // 1: Mint / Emerald (WORKOUT)
    TimelineCardPalette(
        stripeColor = Color(0xFF0D9488),
        lightBg = Color(0xFFF0FDFA),
        darkBg = Color(0xFF0A2B25),
        textLightColor = Color(0xFF0F766E)
    ),
    // 2: Warm Tan / Amber (DAY PREP / COOK)
    TimelineCardPalette(
        stripeColor = Color(0xFFB45309),
        lightBg = Color(0xFFFEF3C7),
        darkBg = Color(0xFF38230B),
        textLightColor = Color(0xFF92400E)
    ),
    // 3: Soft Blue (ORGANISE / BOOK ADMIN)
    TimelineCardPalette(
        stripeColor = Color(0xFF2563EB),
        lightBg = Color(0xFFEFF6FF),
        darkBg = Color(0xFF132242),
        textLightColor = Color(0xFF1D4ED8)
    ),
    // 4: Coral / Rose (ERRANDS)
    TimelineCardPalette(
        stripeColor = Color(0xFFE11D48),
        lightBg = Color(0xFFFFF1F2),
        darkBg = Color(0xFF3D131D),
        textLightColor = Color(0xFFBE123C)
    ),
    // 5: Violet / Purple (BLOCK: Edit 2 Videos)
    TimelineCardPalette(
        stripeColor = Color(0xFF7C3AED),
        lightBg = Color(0xFFF5F3FF),
        darkBg = Color(0xFF261642),
        textLightColor = Color(0xFF6D28D9)
    ),
    // 6: Amber / Brown (COOK: Dinner)
    TimelineCardPalette(
        stripeColor = Color(0xFFD97706),
        lightBg = Color(0xFFFEF3C7),
        darkBg = Color(0xFF3B2508),
        textLightColor = Color(0xFFB45309)
    ),
    // 7: Indigo
    TimelineCardPalette(
        stripeColor = Color(0xFF4F46E5),
        lightBg = Color(0xFFEEF2FF),
        darkBg = Color(0xFF1A1B40),
        textLightColor = Color(0xFF3730A3)
    )
)

private fun parseTimelineEvents(tasks: List<TaskWithRelatedNames>): Pair<List<TimelineEvent>, List<TaskWithRelatedNames>> {
    val timed = mutableListOf<TimelineEvent>()
    val untimed = mutableListOf<TaskWithRelatedNames>()

    // Regex for 24h range: "09:15-11:15", "09.15 – 11.15", or "14:00-15.30" (supports both ':' and '.')
    val range24Regex = Regex("""\b(\d{1,2})[:.](\d{2})\s*(?:-|–|to)\s*(\d{1,2})[:.](\d{2})\b""")
    // Regex for 12h range: "9:15am-11:15am", "9.15am - 11.15am", or "12pm - 1.15pm"
    val range12Regex = Regex("""\b(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)\s*(?:-|–|to)\s*(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)
    // Regex for single time: "at 9am", "at 14:00", "9:30am", "15.30"
    val singleTimeRegex = Regex("""\bat\s+(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)\b|\b(\d{1,2})[:.](\d{2})\b""", RegexOption.IGNORE_CASE)

    for (item in tasks) {
        val name = item.task.taskName
        val desc = item.task.taskDescription ?: ""
        val textToSearch = "$name $desc"

        val match24 = range24Regex.find(textToSearch)
        val match12 = range12Regex.find(textToSearch)
        val matchSingle = singleTimeRegex.find(textToSearch)

        var startH: Float? = null
        var endH: Float? = null
        var label: String? = null
        var cleanTitle = name

        // Priority 1: Explicit startTime and endTime set on the task
        if (!item.task.startTime.isNullOrBlank()) {
            val sParts = item.task.startTime.split(":")
            val h1 = sParts.getOrNull(0)?.toIntOrNull() ?: 9
            val m1 = sParts.getOrNull(1)?.toIntOrNull() ?: 0
            startH = (h1 + m1 / 60f).coerceIn(0f, 23.9f)

            if (!item.task.endTime.isNullOrBlank()) {
                val eParts = item.task.endTime.split(":")
                val h2 = eParts.getOrNull(0)?.toIntOrNull() ?: (h1 + 1)
                val m2 = eParts.getOrNull(1)?.toIntOrNull() ?: 0
                val computedEnd = h2 + m2 / 60f
                endH = if (computedEnd > startH) computedEnd.coerceAtMost(24f) else (startH + 1f).coerceAtMost(24f)
                label = "%02d:%02d–%02d:%02d".format(h1, m1, h2, m2)
            } else {
                endH = (startH + 1f).coerceAtMost(24f)
                val h2 = (h1 + 1).coerceAtMost(23)
                label = "%02d:%02d–%02d:%02d".format(h1, m1, h2, m1)
            }
        } else if (match24 != null) {
            val h1 = match24.groupValues[1].toIntOrNull() ?: 9
            val m1 = match24.groupValues[2].toIntOrNull() ?: 0
            val h2 = match24.groupValues[3].toIntOrNull() ?: (h1 + 1)
            val m2 = match24.groupValues[4].toIntOrNull() ?: 0

            startH = (h1 + m1 / 60f).coerceIn(0f, 23.9f)
            val computedEnd = h2 + m2 / 60f
            endH = if (computedEnd > startH) computedEnd.coerceAtMost(24f) else (startH + 1f).coerceAtMost(24f)
            label = "%02d:%02d–%02d:%02d".format(h1, m1, h2, m2)
            if (name.contains(match24.value)) {
                cleanTitle = name.replace(match24.value, "").trim(' ', '-', '–', ':')
            }
        } else if (match12 != null) {
            val h1Raw = match12.groupValues[1].toIntOrNull() ?: 9
            val m1Raw = match12.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: 0
            val ampm1 = match12.groupValues[3].lowercase(Locale.getDefault())

            val h2Raw = match12.groupValues[4].toIntOrNull() ?: 10
            val m2Raw = match12.groupValues[5].ifEmpty { "0" }.toIntOrNull() ?: 0
            val ampm2 = match12.groupValues[6].lowercase(Locale.getDefault())

            var h1 = h1Raw % 12
            if (ampm1 == "pm") h1 += 12
            var h2 = h2Raw % 12
            if (ampm2 == "pm") h2 += 12

            startH = (h1 + m1Raw / 60f).coerceIn(0f, 23.9f)
            val computedEnd = h2 + m2Raw / 60f
            endH = if (computedEnd > startH) computedEnd.coerceAtMost(24f) else (startH + 1f).coerceAtMost(24f)
            label = "%02d:%02d–%02d:%02d".format(h1, m1Raw, h2, m2Raw)
            if (name.contains(match12.value)) {
                cleanTitle = name.replace(match12.value, "").trim(' ', '-', '–', ':')
            }
        } else if (item.task.reminderTimeMillis != null) {
            val cal = Calendar.getInstance().apply { timeInMillis = item.task.reminderTimeMillis!! }
            val h = cal.get(Calendar.HOUR_OF_DAY)
            val m = cal.get(Calendar.MINUTE)
            startH = (h + m / 60f).coerceIn(0f, 23.9f)
            endH = (startH + 1f).coerceAtMost(24f)
            val endHInt = (h + 1).coerceAtMost(23)
            label = "%02d:%02d–%02d:%02d".format(h, m, endHInt, m)
        } else if (matchSingle != null) {
            if (matchSingle.groupValues[1].isNotEmpty()) {
                val hRaw = matchSingle.groupValues[1].toIntOrNull() ?: 9
                val mRaw = matchSingle.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: 0
                val ampm = matchSingle.groupValues[3].lowercase(Locale.getDefault())
                var h = hRaw % 12
                if (ampm == "pm") h += 12
                startH = (h + mRaw / 60f).coerceIn(0f, 23.9f)
                endH = (startH + 1f).coerceAtMost(24f)
                label = "%02d:%02d–%02d:%02d".format(h, mRaw, (h + 1).coerceAtMost(23), mRaw)
            } else if (matchSingle.groupValues[4].isNotEmpty()) {
                val h = matchSingle.groupValues[4].toIntOrNull() ?: 9
                val m = matchSingle.groupValues[5].toIntOrNull() ?: 0
                startH = (h + m / 60f).coerceIn(0f, 23.9f)
                endH = (startH + 1f).coerceAtMost(24f)
                label = "%02d:%02d–%02d:%02d".format(h, m, (h + 1).coerceAtMost(23), m)
            }
        }

        if (startH != null && endH != null && label != null) {
            val lowerName = name.lowercase()
            val colorIdx = when {
                lowerName.contains("free time") || lowerName.contains("chill") || lowerName.contains("relax") || lowerName.contains("break") -> 0
                lowerName.contains("workout") || lowerName.contains("run") || lowerName.contains("gym") || lowerName.contains("walk") || lowerName.contains("exercise") -> 1
                lowerName.contains("day prep") || lowerName.contains("prep") || lowerName.contains("cook") || lowerName.contains("lunch") || lowerName.contains("dinner") || lowerName.contains("breakfast") -> 2
                lowerName.contains("organise") || lowerName.contains("organize") || lowerName.contains("admin") || lowerName.contains("book") || lowerName.contains("email") -> 3
                lowerName.contains("errand") || lowerName.contains("shop") || lowerName.contains("store") || lowerName.contains("garage") || lowerName.contains("post office") -> 4
                lowerName.contains("block") || lowerName.contains("video") || lowerName.contains("code") || lowerName.contains("dev") || lowerName.contains("sprint") || lowerName.contains("planning") -> 5
                else -> item.task.id.hashCode().absoluteValue % TIMELINE_COLOR_PALETTES.size
            }
            timed.add(
                TimelineEvent(
                    taskWithProject = item,
                    startHour = startH,
                    endHour = endH,
                    timeLabel = label,
                    displayTitle = if (cleanTitle.isNotBlank()) cleanTitle else name,
                    colorIndex = colorIdx
                )
            )
        } else {
            untimed.add(item)
        }
    }

    return Pair(timed, untimed)
}

private fun layoutTimelineEvents(events: List<TimelineEvent>): Map<String, Pair<Int, Int>> {
    val sorted = events.sortedBy { it.startHour }
    val result = mutableMapOf<String, Pair<Int, Int>>()
    val clusters = mutableListOf<MutableList<TimelineEvent>>()

    for (ev in sorted) {
        val cluster = clusters.find { group ->
            group.any { other -> ev.startHour < other.endHour && ev.endHour > other.startHour }
        }
        if (cluster != null) {
            cluster.add(ev)
        } else {
            clusters.add(mutableListOf(ev))
        }
    }

    for (cluster in clusters) {
        val cols = mutableListOf<MutableList<TimelineEvent>>()
        for (ev in cluster) {
            var placed = false
            for (col in cols) {
                if (col.none { other -> ev.startHour < other.endHour && ev.endHour > other.startHour }) {
                    col.add(ev)
                    placed = true
                    break
                }
            }
            if (!placed) {
                cols.add(mutableListOf(ev))
            }
        }
        val totalCols = cols.size
        for (colIdx in cols.indices) {
            for (ev in cols[colIdx]) {
                result[ev.taskWithProject.task.id] = Pair(colIdx, totalCols)
            }
        }
    }
    return result
}

@Composable
private fun TimelineContentView(
    selectedDate: LocalDate,
    tasksForDay: List<TaskWithRelatedNames>,
    datesWithTasks: Set<String>,
    today: LocalDate,
    searchQuery: String = "",
    onSelectDate: (LocalDate) -> Unit,
    onAddNewTaskForDate: (LocalDate, String?) -> Unit,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit
) {
    val filteredTasksForDay = remember(tasksForDay, searchQuery) {
        if (searchQuery.isBlank()) tasksForDay
        else tasksForDay.filter {
            it.task.taskName.contains(searchQuery, ignoreCase = true) ||
            (it.task.taskDescription?.contains(searchQuery, ignoreCase = true) == true)
        }
    }
    val (timedEvents, untimedTasks) = remember(filteredTasksForDay) {
        parseTimelineEvents(filteredTasksForDay)
    }

    val startOfWeek = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDays = remember(startOfWeek) {
        (0..6).map { startOfWeek.plusDays(it.toLong()) }
    }
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    val hourHeight = 68.dp
    val topPadding = 16.dp
    val bottomPadding = 48.dp
    val totalTimelineHeight = topPadding + hourHeight * 24 + bottomPadding
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    // Auto-scroll on date change or first load once measured
    LaunchedEffect(selectedDate, scrollState.maxValue) {
        if (scrollState.maxValue > 0) {
            val targetHour = if (selectedDate == today) {
                (LocalTime.now().hour - 1).coerceAtLeast(0)
            } else {
                timedEvents.minOfOrNull { it.startHour.toInt() }?.minus(1)?.coerceAtLeast(0) ?: 8
            }
            with(density) {
                val targetPx = ((topPadding + hourHeight * targetHour).toPx()).toInt().coerceAtMost(scrollState.maxValue)
                scrollState.animateScrollTo(targetPx)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // ---------------------------------------------------------
        // 1. TOP WEEK DATE STRIP (M T W T F S S with circle selection)
        // ---------------------------------------------------------
        var dragAccumulator by remember { mutableStateOf(0f) }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(selectedDate) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccumulator < -40f) {
                                onSelectDate(selectedDate.plusWeeks(1))
                            } else if (dragAccumulator > 40f) {
                                onSelectDate(selectedDate.minusWeeks(1))
                            }
                            dragAccumulator = 0f
                        },
                        onDragCancel = {
                            dragAccumulator = 0f
                        }
                    )
                },
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                weekDays.forEachIndexed { index, date ->
                    val isSelected = date == selectedDate
                    val isCurrentDay = date == today
                    val hasTasks = datesWithTasks.contains(date.toString())
                    val isDark = isSystemInDarkTheme()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDate(date) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = dayLetters[index],
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = if (isSelected) {
                                if (isDark) Color.White else Color(0xFF18181B)
                            } else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.background(
                                            if (isDark) Color.White else Color(0xFF18181B),
                                            CircleShape
                                        )
                                    } else if (isCurrentDay) {
                                        Modifier.border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected || isCurrentDay) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp
                                ),
                                color = if (isSelected) {
                                    if (isDark) Color(0xFF18181B) else Color.White
                                } else if (isCurrentDay) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        // ---------------------------------------------------------
        // 2. DAY HEADER (e.g. "Tuesday – 3 Feb 2026")
        // ---------------------------------------------------------
        Text(
            text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE – d MMM yyyy", Locale.getDefault())),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        )

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        // ---------------------------------------------------------
        // 3. UNTIMED / ALL-DAY TASKS (Strip above timeline if any)
        // ---------------------------------------------------------
        if (untimedTasks.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All-day (${untimedTasks.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(untimedTasks, key = { it.task.id }) { item ->
                            val isDone = item.task.status == "Done"
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDone) MaterialTheme.colorScheme.outlineVariant
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.clickable { onEditTask(item) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    IconButton(
                                        onClick = { onStatusToggle(item.task.id, !isDone) },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = item.task.taskName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------------------------------------------------------
        // 4. 24-HOUR TIMELINE GRID & TIME-BLOCKED CARDS
        // ---------------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                // Left Column: 24h Time Axis (00:00 to 24:00) with labels vertically centered on hour lines
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(totalTimelineHeight)
                ) {
                    for (hour in 0..24) {
                        Text(
                            text = "%02d:00".format(hour % 24),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 14.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = topPadding + hourHeight * hour - 7.dp)
                                .padding(end = 6.dp)
                        )
                    }
                }

                // Seamless transition into Canvas (no harsh vertical divider)

                // Right Area: Event Canvas with Grid Lines and Time-Blocked Cards
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(totalTimelineHeight)
                        .padding(end = 8.dp)
                ) {
                    val canvasWidth = maxWidth

                    // Hourly Horizontal Guidelines (Clean single-line per hour, matching reference design)
                    for (hour in 0..24) {
                        val yOffset = topPadding + hourHeight * hour
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = yOffset),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }

                    // Clickable empty hour slots to add a task with preset hour
                    for (hour in 0..23) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = topPadding + hourHeight * hour)
                                .height(hourHeight)
                                .clickable {
                                    onAddNewTaskForDate(selectedDate, "%02d:00".format(hour))
                                }
                        )
                    }

                    // Overlapping Layout mapping
                    val layoutColumns = remember(timedEvents) { layoutTimelineEvents(timedEvents) }
                    val isDark = isSystemInDarkTheme()

                    // Render Timed Event Cards
                    timedEvents.forEach { event ->
                        val (colIdx, totalCols) = layoutColumns[event.taskWithProject.task.id] ?: Pair(0, 1)
                        val topOffset = topPadding + hourHeight * event.startHour
                        val durationHours = (event.endHour - event.startHour).coerceAtLeast(0.35f)
                        val cardHeight = (hourHeight * durationHours - 1.5.dp).coerceAtLeast(20.dp)

                        val colWidth = canvasWidth / totalCols
                        val leftOffset = colWidth * colIdx

                        TimelineEventCard(
                            event = event,
                            modifier = Modifier
                                .offset(x = leftOffset, y = topOffset)
                                .width(colWidth)
                                .height(cardHeight)
                                .padding(horizontal = 2.dp),
                            isDark = isDark,
                            onStatusToggle = onStatusToggle,
                            onClick = { onEditTask(event.taskWithProject) }
                        )
                    }

                    // Live Real-Time Crimson Line & Dot (if viewing today)
                    if (selectedDate == today) {
                        val now = LocalTime.now()
                        val currentHourFloat = now.hour + now.minute / 60f + now.second / 3600f
                        val redYOffset = topPadding + hourHeight * currentHourFloat

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = redYOffset - 1.dp)
                                .height(1.8.dp)
                                .background(Color(0xFFEF4444))
                        )

                        Box(
                            modifier = Modifier
                                .offset(x = (-3.5).dp, y = redYOffset - 3.5.dp)
                                .size(7.dp)
                                .background(Color(0xFFEF4444), CircleShape)
                        )
                    }
                }
            }

            // Floating "Today" pill button at bottom-start (Above bottom navigation bar)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 92.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .clickable {
                            onSelectDate(today)
                            coroutineScope.launch {
                                with(density) {
                                    val targetHour = (LocalTime.now().hour - 1).coerceAtLeast(0)
                                    val targetPx = ((topPadding + hourHeight * targetHour).toPx()).toInt().coerceAtMost(scrollState.maxValue)
                                    scrollState.animateScrollTo(targetPx)
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Floating Summary / Status pill at bottom-end (mirrors reference bottom right pill)
            val completedTasks = remember(tasksForDay) { tasksForDay.count { it.task.status == "Done" } }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 92.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Day status",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (tasksForDay.isEmpty()) "0 tasks" else "$completedTasks/${tasksForDay.size} done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineEventCard(
    event: TimelineEvent,
    modifier: Modifier = Modifier,
    isDark: Boolean,
    onStatusToggle: (String, Boolean) -> Unit,
    onClick: () -> Unit
) {
    val task = event.taskWithProject.task
    val isDone = task.status == "Done"
    val projectColorHex = event.taskWithProject.projectColor

    val paletteItem = TIMELINE_COLOR_PALETTES[event.colorIndex % TIMELINE_COLOR_PALETTES.size]

    val stripeColor = remember(projectColorHex, paletteItem) {
        if (!projectColorHex.isNullOrBlank()) {
            try { Color(android.graphics.Color.parseColor(projectColorHex)) }
            catch (e: Exception) { paletteItem.stripeColor }
        } else {
            paletteItem.stripeColor
        }
    }

    val containerColor = if (isDone) {
        if (isDark) Color(0xFF202127) else Color(0xFFF1F5F9)
    } else {
        if (isDark) paletteItem.darkBg else paletteItem.lightBg
    }

    val titleColor = if (isDone) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.95f) else paletteItem.textLightColor
    }

    val timeColor = if (isDone) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.65f) else paletteItem.textLightColor.copy(alpha = 0.85f)
    }

    val durationHours = event.endHour - event.startHour
    val isCompact = durationHours <= 0.65f

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            if (isDark) stripeColor.copy(alpha = 0.35f) else stripeColor.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Thick Left Vertical Accent Stripe (Signature Calendar Timeline Style)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.5.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .background(if (isDone) Color.Gray.copy(alpha = 0.4f) else stripeColor)
            )

            if (isCompact) {
                // Single-line compact layout for short events (<= 35 mins)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.displayTitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = event.timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = timeColor,
                        maxLines = 1
                    )
                }
            } else {
                // Multi-line layout matching the reference cards (Title & Time grouped at top)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.Top
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = event.displayTitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.15.sp,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = titleColor,
                            maxLines = if (durationHours > 1.2f) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Time Range & Clock
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(10.5.dp),
                            tint = timeColor
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = event.timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = timeColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
