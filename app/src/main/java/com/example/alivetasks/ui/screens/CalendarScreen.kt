package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.screens.tasks.TaskUiPalette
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
import java.util.Locale
import com.example.alivetasks.ui.UiConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    mainViewModel: MainViewModel,
    onAddNewTaskForDate: (LocalDate, String?) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onSwitchToTasksList: (() -> Unit)? = null,
    onSwitchToTasksMatrix: (() -> Unit)? = null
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
    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.getDefault()) }
    val weekRangeFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

    val dateStripDays = remember(today) {
        val start = today.minusDays(14)
        (0..UiConstants.DATE_STRIP_DAYS).map { start.plusDays(it.toLong()) }
    }

    val colors = TaskUiPalette.colors

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
            // Dynamic Navigation Header (Clean 2-Tier Layout: No Overlaps)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                when (viewMode) {
                    CalendarViewMode.AGENDA -> {
                        // Tier 1: Title & View Switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Agenda",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = colors.textPrimary
                            )

                            CalendarViewMenu(
                                currentMode = viewMode,
                                onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                onSwitchToTasksList = onSwitchToTasksList,
                                onSwitchToTasksMatrix = onSwitchToTasksMatrix
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tier 2: Selected Month Capsule & Navigation Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(NotesTokens.Space10),
                                color = colors.cardSurfaceSubtle,
                                border = colors.secondaryPillBorder
                            ) {
                                Text(
                                    text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selectedDate != today) {
                                    Surface(
                                        shape = RoundedCornerShape(NotesTokens.Space10),
                                        color = colors.actionPillBackground,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(NotesTokens.Space10))
                                            .clickable {
                                                mainViewModel.selectCalendarDate(today)
                                            }
                                    ) {
                                        Text(
                                            text = "Today",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.actionPillContent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(colors.cardSurfaceSubtle, RoundedCornerShape(NotesTokens.Space10))
                                        .clip(RoundedCornerShape(NotesTokens.Space10))
                                        .clickable {
                                            mainViewModel.selectCalendarDate(selectedDate.minusWeeks(1))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Previous Week",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(colors.cardSurfaceSubtle, RoundedCornerShape(NotesTokens.Space10))
                                        .clip(RoundedCornerShape(NotesTokens.Space10))
                                        .clickable {
                                            mainViewModel.selectCalendarDate(selectedDate.plusWeeks(1))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Next Week",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    CalendarViewMode.MONTH_GRID -> {
                        // Tier 1: Title & View Switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Calendar",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = colors.textPrimary
                            )

                            CalendarViewMenu(
                                currentMode = viewMode,
                                onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                onSwitchToTasksList = onSwitchToTasksList,
                                onSwitchToTasksMatrix = onSwitchToTasksMatrix
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tier 2: Date Capsule & Navigation Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(NotesTokens.Space10),
                                color = colors.cardSurfaceSubtle,
                                border = colors.secondaryPillBorder
                            ) {
                                Text(
                                    text = currentMonthDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val isCurrentMonth = currentMonthDate.year == today.year && currentMonthDate.month == today.month
                                if (!isCurrentMonth) {
                                    Surface(
                                        shape = RoundedCornerShape(NotesTokens.Space10),
                                        color = colors.actionPillBackground,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(NotesTokens.Space10))
                                            .clickable {
                                                currentMonthDate = today
                                                mainViewModel.selectCalendarDate(today)
                                            }
                                    ) {
                                        Text(
                                            text = "Today",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.actionPillContent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(colors.cardSurfaceSubtle, RoundedCornerShape(NotesTokens.Space10))
                                        .clip(RoundedCornerShape(NotesTokens.Space10))
                                        .clickable {
                                            currentMonthDate = currentMonthDate.minusMonths(1)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Previous Month",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(colors.cardSurfaceSubtle, RoundedCornerShape(NotesTokens.Space10))
                                        .clip(RoundedCornerShape(NotesTokens.Space10))
                                        .clickable {
                                            currentMonthDate = currentMonthDate.plusMonths(1)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Next Month",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    CalendarViewMode.FULL_WEEK -> {
                        val fullWeekMonday = currentWeekDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                        val fullWeekSunday = fullWeekMonday.plusDays(6)
                        val isCurrentWeek = today >= fullWeekMonday && today <= fullWeekSunday

                        // Tier 1: Title & View Switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Week",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = colors.textPrimary
                            )

                            CalendarViewMenu(
                                currentMode = viewMode,
                                onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                onSwitchToTasksList = onSwitchToTasksList,
                                onSwitchToTasksMatrix = onSwitchToTasksMatrix
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tier 2: Week Range Capsule & Navigation Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(NotesTokens.Space10),
                                color = colors.cardSurfaceSubtle,
                                border = colors.secondaryPillBorder
                            ) {
                                Text(
                                    text = "${fullWeekMonday.format(weekRangeFormatter)} – ${fullWeekSunday.format(weekRangeFormatter)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isCurrentWeek) {
                                    Surface(
                                        shape = RoundedCornerShape(NotesTokens.Space10),
                                        color = colors.actionPillBackground,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(NotesTokens.Space10))
                                            .clickable {
                                                currentWeekDate = today
                                                mainViewModel.selectCalendarDate(today)
                                            }
                                    ) {
                                        Text(
                                            text = "This Week",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.actionPillContent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(colors.cardSurfaceSubtle, RoundedCornerShape(NotesTokens.Space10))
                                        .clip(RoundedCornerShape(NotesTokens.Space10))
                                        .clickable { currentWeekDate = currentWeekDate.minusWeeks(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Previous Week",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(colors.cardSurfaceSubtle, RoundedCornerShape(NotesTokens.Space10))
                                        .clip(RoundedCornerShape(NotesTokens.Space10))
                                        .clickable { currentWeekDate = currentWeekDate.plusWeeks(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Next Week",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
                                        .padding(vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Month Overview",
                                        modifier = Modifier.size(20.dp),
                                        tint = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())),
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp,
                                        color = colors.textPrimary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CalendarViewMenu(
                                        currentMode = viewMode,
                                        onSelectMode = { mainViewModel.setCalendarViewMode(it) },
                                        onSwitchToTasksList = onSwitchToTasksList,
                                        onSwitchToTasksMatrix = onSwitchToTasksMatrix
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(NotesTokens.Space10),
                                        color = if (isTimelineSearchVisible) colors.actionPillBackground else colors.circleButtonBackground,
                                        border = if (isTimelineSearchVisible) null else colors.circleButtonBorder,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(NotesTokens.Space10))
                                            .clickable {
                                                isTimelineSearchVisible = !isTimelineSearchVisible
                                                if (!isTimelineSearchVisible) timelineSearchQuery = ""
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Search Tasks",
                                                tint = if (isTimelineSearchVisible) colors.actionPillContent else colors.circleButtonTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isTimelineSearchVisible) {
                                Surface(
                                    shape = RoundedCornerShape(NotesTokens.Space10),
                                    color = colors.secondaryPillBackground,
                                    border = colors.secondaryPillBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TextField(
                                            value = timelineSearchQuery,
                                            onValueChange = { timelineSearchQuery = it },
                                            placeholder = {
                                                Text(
                                                    "Search today's schedule...",
                                                    fontSize = 13.sp,
                                                    color = colors.textMuted
                                                )
                                            },
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = Color.Transparent,
                                                unfocusedContainerColor = Color.Transparent,
                                                focusedIndicatorColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (timelineSearchQuery.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear",
                                                tint = colors.textMuted,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { timelineSearchQuery = "" }
                                            )
                                        }
                                    }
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

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CalendarViewMenu(
    currentMode: CalendarViewMode,
    onSelectMode: (CalendarViewMode) -> Unit,
    onSwitchToTasksList: (() -> Unit)? = null,
    onSwitchToTasksMatrix: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(NotesTokens.Space10)
    Surface(
        modifier = Modifier.size(NotesTokens.Space36).clip(shape).clickable { expanded = true },
        shape = shape,
        color = NotesTokens.Surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, NotesTokens.Hairline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.CalendarMonth, "Choose calendar view", tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18))
        }
    }

    if (expanded) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { expanded = false },
            sheetState = sheetState,
            containerColor = NotesTokens.Surface,
            contentColor = NotesTokens.TextPrimary,
            shape = RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius),
            scrimColor = NotesTokens.Scrim,
            dragHandle = {
                Box(Modifier.padding(top = NotesTokens.Space8, bottom = NotesTokens.Space12).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
            }
        ) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = NotesTokens.SheetHorizontal)
                    .padding(bottom = NotesTokens.Space18),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space6)
            ) {
                Text("Calendar views", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
                Text("Choose how to plan your schedule", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(bottom = NotesTokens.Space5))
                val options = listOf(
                    Triple(CalendarViewMode.AGENDA, "Agenda", ModernIcons.RoundedTasks) to "Review one day's tasks",
                    Triple(CalendarViewMode.TIMELINE, "Day timeline", ModernIcons.Zap) to "See timed tasks hour by hour",
                    Triple(CalendarViewMode.FULL_WEEK, "Full week", ModernIcons.Asterisk) to "Compare all seven days",
                    Triple(CalendarViewMode.MONTH_GRID, "Month", ModernIcons.RoundedCalendar) to "Browse dates and task density"
                )
                options.forEach { (option, subtitle) ->
                    val (mode, title, icon) = option
                    CalendarModeOption(title, subtitle, icon, currentMode == mode) {
                        onSelectMode(mode)
                        scope.launch { sheetState.hide() }.invokeOnCompletion { expanded = false }
                    }
                }
                if (onSwitchToTasksList != null || onSwitchToTasksMatrix != null) {
                    HorizontalDivider(Modifier.padding(vertical = NotesTokens.Space6), color = NotesTokens.Hairline)
                    if (onSwitchToTasksList != null) {
                        CalendarModeOption("Task list", "Return to your task list", ModernIcons.RoundedTasks, false) {
                            onSwitchToTasksList()
                            scope.launch { sheetState.hide() }.invokeOnCompletion { expanded = false }
                        }
                    }
                    if (onSwitchToTasksMatrix != null) {
                        CalendarModeOption("Task matrix", "Group tasks by urgency", ModernIcons.Asterisk, false) {
                            onSwitchToTasksMatrix()
                            scope.launch { sheetState.hide() }.invokeOnCompletion { expanded = false }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarModeOption(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space12))
            .background(if (selected) NotesTokens.SurfaceRaised else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space9),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
    ) {
        Surface(Modifier.size(NotesTokens.Space36), color = NotesTokens.SurfaceHigh, shape = RoundedCornerShape(NotesTokens.Space10)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (selected) NotesTokens.TextPrimary else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18)) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space1)) {
            Text(title, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type13, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
        }
        if (selected) Icon(Icons.Default.Check, "Selected", tint = NotesTokens.TextPrimary, modifier = Modifier.size(NotesTokens.Space18))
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
    val colors = TaskUiPalette.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // TOP: Calendar 7-Day Week Strip (Synced with selectedDate, supports swipe gestures)
        val weekDays = remember(selectedDate) {
            val monday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            (0..6).map { monday.plusDays(it.toLong()) }
        }
        var dragAccumulator by remember { mutableStateOf(0f) }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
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
            shape = RoundedCornerShape(NotesTokens.CardRadius),
            color = colors.cardBackground,
            border = colors.cardBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                weekDays.forEach { date ->
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val hasTasks = datesWithTasks.contains(date.toString())
                    val dayOfWeekName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.actionPillBackground
                                else if (isToday) colors.cardSurfaceSubtle
                                else Color.Transparent
                            )
                            .then(
                                if (isToday && !isSelected) {
                                    Modifier.border(1.dp, colors.actionPillBackground.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                } else Modifier
                            )
                            .clickable { onSelectDate(date) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dayOfWeekName.take(3),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) colors.actionPillContent.copy(alpha = 0.8f)
                            else colors.textMuted
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = date.dayOfMonth.toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.actionPillContent
                            else colors.textPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasTasks) {
                                        if (isSelected) colors.actionPillContent
                                        else colors.actionPillBackground
                                    } else Color.Transparent
                                )
                        )
                    }
                }
            }
        }

        // Sub-header: Tasks for Selected Day
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedDate.format(dayFormatter),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Surface(
                shape = RoundedCornerShape(NotesTokens.Space9),
                color = colors.cardSurfaceSubtle,
                border = colors.secondaryPillBorder
            ) {
                Text(
                    text = "${tasksForDay.size} task${if (tasksForDay.size == 1) "" else "s"}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (tasksForDay.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 110.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(colors.cardSurfaceSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedCalendar,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = colors.textMuted
                        )
                    }
                    Text(
                        text = "No tasks scheduled for this day",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onAddNewTaskForDate(selectedDate) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Sparkle,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = colors.actionPillContent
                            )
                            Text(
                                text = "Schedule a Task",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.actionPillContent
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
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
    val colors = TaskUiPalette.colors
    val fullWeekMonday = remember(currentWeekDate) {
        currentWeekDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val fullWeekDays = remember(fullWeekMonday) {
        (0..6).map { fullWeekMonday.plusDays(it.toLong()) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = NotesTokens.PageHorizontal),
        contentPadding = PaddingValues(top = NotesTokens.Space8, bottom = NotesTokens.Space110),
        verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
    ) {
        items(fullWeekDays) { day ->
            val dayTasks = tasksByDate[day.toString()].orEmpty()
            val isToday = day == today
            val isSelected = day == selectedDate
            val dayName = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()
            val dayFormatted = day.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
            val dayShape = RoundedCornerShape(NotesTokens.CardRadius)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = dayShape,
                color = if (isSelected) NotesTokens.SurfaceRaised else NotesTokens.Surface,
                border = when {
                    isSelected -> BorderStroke(1.dp, NotesTokens.AccentBlue.copy(alpha = .7f))
                    isToday -> BorderStroke(1.dp, NotesTokens.AccentBlue.copy(alpha = .4f))
                    else -> BorderStroke(1.dp, NotesTokens.Hairline)
                }
            ) {
                Column(
                    Modifier.padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space9),
                    verticalArrangement = Arrangement.spacedBy(NotesTokens.Space6)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
                    ) {
                        Surface(
                            onClick = { onSelectDate(day) },
                            shape = RoundedCornerShape(NotesTokens.Space9),
                            color = if (isToday) NotesTokens.AccentBlue else NotesTokens.SurfaceHigh,
                            modifier = Modifier.size(width = 44.dp, height = 38.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(dayName, color = if (isToday) NotesTokens.Background else NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.Bold)
                                Text(day.dayOfMonth.toString(), color = if (isToday) NotesTokens.Background else NotesTokens.TextPrimary, fontSize = NotesTokens.Type14, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space1)) {
                            Text(if (isToday) "Today" else day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()), color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type14, fontWeight = FontWeight.SemiBold)
                            Text(dayFormatted, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10_5)
                        }
                        Surface(color = NotesTokens.SurfaceHigh, shape = RoundedCornerShape(NotesTokens.Space8)) {
                            Text(
                                "${dayTasks.size} task${if (dayTasks.size == 1) "" else "s"}",
                                color = NotesTokens.TextSecondary,
                                fontSize = NotesTokens.Type10,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = NotesTokens.Space8, vertical = NotesTokens.Space5)
                            )
                        }
                        Surface(
                            onClick = { onAddNewTaskForDate(day) },
                            shape = RoundedCornerShape(NotesTokens.Space9),
                            color = NotesTokens.SurfaceHigh,
                            modifier = Modifier.size(NotesTokens.Space32)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(ModernIcons.RoundedPlus, "Add task for ${day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}", tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space16))
                            }
                        }
                    }

                    if (dayTasks.isEmpty()) {
                        Text("No tasks scheduled", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(start = NotesTokens.Space52))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) {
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
    val colors = TaskUiPalette.colors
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
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 96.dp)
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
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMuted,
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
                            .clip(RoundedCornerShape(NotesTokens.Space12))
                            .clickable {
                                onSelectDate(date)
                                onSelectMode(CalendarViewMode.TIMELINE)
                            },
                        shape = RoundedCornerShape(NotesTokens.Space12),
                        color = if (isSelected) colors.cardSurfaceSubtle
                        else if (isToday) colors.cardSurfaceSubtle.copy(alpha = 0.5f)
                        else if (isCurrentMonth) colors.cardBackground
                        else colors.cardBackground.copy(alpha = 0.35f),
                        border = if (isSelected) BorderStroke(1.5.dp, colors.actionPillBackground)
                        else if (isToday) BorderStroke(1.dp, colors.actionPillBackground.copy(alpha = 0.5f))
                        else colors.cardBorder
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
                                // Date number badge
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
                                                .background(colors.actionPillBackground),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.actionPillContent
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrentMonth) colors.textPrimary else colors.textMuted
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
                                                shape = RoundedCornerShape(NotesTokens.Space5),
                                                color = pillColor.copy(alpha = if (isDone) 0.15f else 0.22f),
                                                modifier = Modifier.fillMaxWidth()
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
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                        color = if (isDone) colors.textMuted else colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (overflowCount > 0) {
                                    Text(
                                        text = "+$overflowCount more",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textMuted,
                                        modifier = Modifier.padding(start = 2.dp, top = 1.dp)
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

fun getTaskPriorityColor(priority: String?): Color {
    return when (priority) {
        "High", "Must Do" -> NotesTokens.PriorityHigh
        "Medium", "Should Do" -> NotesTokens.PriorityMedium
        "Low", "Nice to Do" -> NotesTokens.PriorityLow
        else -> NotesTokens.AccentBlue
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
            val localTime = java.time.Instant.ofEpochMilli(item.task.reminderTimeMillis!!)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalTime()
            val h = localTime.hour
            val m = localTime.minute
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
            timed.add(
                TimelineEvent(
                    taskWithProject = item,
                    startHour = startH,
                    endHour = endH,
                    timeLabel = label,
                    displayTitle = if (cleanTitle.isNotBlank()) cleanTitle else name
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
    val colors = TaskUiPalette.colors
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
    val bottomPadding = 120.dp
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
            color = Color.Transparent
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

                    val dateShape = RoundedCornerShape(NotesTokens.Space12)
                    Surface(
                        onClick = { onSelectDate(date) },
                        modifier = Modifier.weight(1f),
                        shape = dateShape,
                        color = if (isSelected) NotesTokens.AccentBlue else if (isCurrentDay) NotesTokens.SurfaceRaised else Color.Transparent,
                        border = when {
                            isSelected -> null
                            isCurrentDay -> BorderStroke(1.dp, NotesTokens.AccentBlue.copy(alpha = .55f))
                            else -> null
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = NotesTokens.Space7),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space4)
                        ) {
                            Text(
                                text = dayLetters[index],
                                fontSize = NotesTokens.Type9,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) NotesTokens.Background else NotesTokens.TextTertiary
                            )
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontSize = NotesTokens.Type13,
                                fontWeight = if (isSelected || isCurrentDay) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) NotesTokens.Background else NotesTokens.TextPrimary
                            )
                            Box(
                                Modifier.size(NotesTokens.Space4).clip(CircleShape).background(
                                    when {
                                        !hasTasks -> Color.Transparent
                                        isSelected -> NotesTokens.Background
                                        else -> NotesTokens.AccentBlue
                                    }
                                )
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = colors.dividerColor
        )

        // ---------------------------------------------------------
        // 2. DAY HEADER (e.g. "Tuesday – 3 Feb 2026")
        // ---------------------------------------------------------
        Text(
            text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE – MMM d, yyyy", Locale.getDefault())),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        HorizontalDivider(
            thickness = 0.5.dp,
            color = colors.dividerColor
        )

        // ---------------------------------------------------------
        // 3. UNTIMED / ALL-DAY TASKS (Stacked as Column matching user UX request)
        // ---------------------------------------------------------
        if (untimedTasks.isNotEmpty()) {
            var isAllDayExpanded by remember { mutableStateOf(true) }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(NotesTokens.CardRadius),
                color = colors.cardBackground,
                border = colors.cardBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header Row with count and collapse/expand arrow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isAllDayExpanded = !isAllDayExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.cardSurfaceSubtle
                            ) {
                                Text(
                                    text = "All-day",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${untimedTasks.size} task${if (untimedTasks.size > 1) "s" else ""}",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }

                        Icon(
                            imageVector = if (isAllDayExpanded) Icons.Default.ArrowDropDown else Icons.Default.ChevronRight,
                            contentDescription = if (isAllDayExpanded) "Collapse" else "Expand",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isAllDayExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            untimedTasks.forEach { item ->
                                TaskCardItem(
                                    taskWithProject = item,
                                    onStatusToggle = onStatusToggle,
                                    onClick = { onEditTask(item) }
                                )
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
                    .padding(start = 20.dp, bottom = 104.dp),
                shape = RoundedCornerShape(NotesTokens.ChipRadius),
                color = colors.cardBackground,
                shadowElevation = 6.dp,
                border = colors.cardBorder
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            }

            // Floating Summary / Status pill at bottom-end (mirrors reference bottom right pill)
            val completedTasks = remember(tasksForDay) { tasksForDay.count { it.task.status == "Done" } }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 104.dp),
                shape = RoundedCornerShape(NotesTokens.ChipRadius),
                color = colors.cardBackground,
                shadowElevation = 6.dp,
                border = colors.cardBorder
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
                        tint = colors.textSecondary
                    )
                    Text(
                        text = if (tasksForDay.isEmpty()) "0 tasks" else "$completedTasks/${tasksForDay.size} done",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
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
    onStatusToggle: (String, Boolean) -> Unit,
    onClick: () -> Unit
) {
    val colors = TaskUiPalette.colors
    val task = event.taskWithProject.task
    val isDone = task.status == "Done"

    val stripeColor = remember(task.priority, isDone) {
        if (isDone) {
            colors.textMuted.copy(alpha = 0.4f)
        } else when {
            task.priority.equals("High", ignoreCase = true) || task.priority.equals("Must Do", ignoreCase = true) -> NotesTokens.PriorityHigh
            task.priority.equals("Medium", ignoreCase = true) || task.priority.equals("Should Do", ignoreCase = true) -> NotesTokens.PriorityMedium
            task.priority.equals("Low", ignoreCase = true) || task.priority.equals("Nice to Do", ignoreCase = true) -> NotesTokens.PriorityLow
            else -> colors.actionPillBackground
        }
    }

    val containerColor = if (isDone) {
        colors.cardSurfaceSubtle.copy(alpha = 0.4f)
    } else {
        colors.cardBackground
    }

    val titleColor = if (isDone) colors.textMuted else colors.textPrimary
    val timeColor = colors.textSecondary

    val durationHours = event.endHour - event.startHour
    val isCompact = durationHours <= 0.65f

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(NotesTokens.CardRadius))
            .clickable { onClick() },
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = containerColor,
        border = colors.cardBorder
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Left Accent Stripe
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.5.dp)
                    .clip(RoundedCornerShape(topStart = NotesTokens.Space9, bottomStart = NotesTokens.Space9))
                    .background(stripeColor)
            )

            if (isCompact) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimelineTaskCheckbox(task.id, isDone, onStatusToggle)
                    Spacer(modifier = Modifier.width(NotesTokens.Space6))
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

                        Spacer(Modifier.width(NotesTokens.Space6))
                        TimelineTaskCheckbox(task.id, isDone, onStatusToggle)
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

@Composable
private fun TimelineTaskCheckbox(taskId: String, isDone: Boolean, onStatusToggle: (String, Boolean) -> Unit) {
    Surface(
        modifier = Modifier.size(NotesTokens.Space18).clip(RoundedCornerShape(NotesTokens.Space7))
            .clickable { onStatusToggle(taskId, !isDone) },
        shape = RoundedCornerShape(NotesTokens.Space7),
        color = if (isDone) NotesTokens.OkGreen else Color.Transparent,
        border = if (isDone) null else BorderStroke(1.dp, NotesTokens.TextFaint)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isDone) Icon(ModernIcons.Check, "Mark incomplete", tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space12))
        }
    }
}
