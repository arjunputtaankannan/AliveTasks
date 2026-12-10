package com.example.alivetasks.ui.daythread

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.DayThreadIncomingShare
import com.example.alivetasks.data.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private data class DatePickerRequest(val initialDate: LocalDate, val onPicked: (LocalDate) -> Unit, val markedDays: Set<LocalDate> = emptySet(), val onCancel: () -> Unit = {})

internal val LocalThemedDatePicker = staticCompositionLocalOf<(LocalDate, (LocalDate) -> Unit) -> Unit> { { _, _ -> } }

internal val LocalScheduleDatePicker =
    staticCompositionLocalOf<(LocalDate, (LocalDate) -> Unit, () -> Unit) -> Unit> { { _, _, _ -> } }

private val LocalDoneTrailDatePicker =
    staticCompositionLocalOf<(LocalDate, Set<LocalDate>, (LocalDate) -> Unit) -> Unit> { { _, _, _ -> } }

private val DateEntryFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
    .withResolverStyle(java.time.format.ResolverStyle.STRICT)

internal fun formatDateDigits(digits: String): String = buildString {
    digits.forEachIndexed { index, digit ->
        append(digit)
        if ((index == 1 && digits.length >= 2) || (index == 3 && digits.length >= 4)) append('/')
    }
}

internal fun parseDateEntry(value: String): LocalDate? =
    runCatching { LocalDate.parse(value, DateEntryFormatter) }.getOrNull()

internal class DateEntryVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = (
                offset + (if (digits.length >= 2 && offset >= 2) 1 else 0) +
                    (if (digits.length >= 4 && offset >= 4) 1 else 0)
                ).coerceAtMost(formatDateDigits(digits).length)

            override fun transformedToOriginal(offset: Int): Int {
                val daySlash = if (digits.length >= 2 && offset >= 3) 1 else 0
                val monthSlash = if (digits.length >= 4 && offset >= 6) 1 else 0
                return (offset - daySlash - monthSlash).coerceIn(0, digits.length)
            }
        }
        return TransformedText(AnnotatedString(formatDateDigits(digits)), mapping)
    }
}

@Composable
internal fun Modifier.calendarSwipes(navigate: (vertical: Boolean, step: Long) -> Boolean): Modifier {
    val currentNavigate by rememberUpdatedState(navigate)
    val feedback = rememberAppHapticFeedback()
    return pointerInput(feedback) {
        val threshold = 48.dp.toPx()
        var drag = androidx.compose.ui.geometry.Offset.Zero
        detectDragGestures(
            onDragStart = { drag = androidx.compose.ui.geometry.Offset.Zero },
            onDrag = { change, delta -> change.consume(); drag += delta },
            onDragEnd = {
                val vertical = kotlin.math.abs(drag.y) >= kotlin.math.abs(drag.x)
                val distance = if (vertical) drag.y else drag.x
                if (kotlin.math.abs(distance) >= threshold && currentNavigate(vertical, if (distance < 0) 1 else -1)) feedback()
            }
        )
    }
}

@Composable
private fun Modifier.dayThreadSwipes(onStep: (Long) -> Unit): Modifier {
    val step by rememberUpdatedState(onStep)
    val feedback by rememberUpdatedState(rememberAppHapticFeedback())
    return pointerInput(Unit) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onHorizontalDrag = { _, delta -> distance += delta },
            onDragEnd = {
                if (kotlin.math.abs(distance) >= 48.dp.toPx()) {
                    step(if (distance < 0) 1L else -1L)
                    feedback()
                }
            }
        )
    }
}

@Composable
internal fun ThemedDatePickerHost(content: @Composable () -> Unit) {
    var request by remember { mutableStateOf<DatePickerRequest?>(null) }
    val openPicker = remember {
        { date: LocalDate, onPicked: (LocalDate) -> Unit ->
            request = DatePickerRequest(date, onPicked)
        }
    }
    val openDoneTrailPicker = remember {
        { date: LocalDate, markedDays: Set<LocalDate>, onPicked: (LocalDate) -> Unit ->
            request = DatePickerRequest(date, onPicked, markedDays)
        }
    }
    CompositionLocalProvider(
        LocalThemedDatePicker provides openPicker,
        LocalScheduleDatePicker provides { date, picked, cancel ->
            request = DatePickerRequest(date, picked, onCancel = cancel)
        },
        LocalDoneTrailDatePicker provides openDoneTrailPicker,
        content = content
    )
    request?.let { active ->
        key(active.initialDate) {
            var selectedDate by remember(active.initialDate) { mutableStateOf(active.initialDate) }
            var visibleMonth by remember(active.initialDate) { mutableStateOf(java.time.YearMonth.from(active.initialDate)) }
            var dateEntry by remember(active.initialDate) {
                mutableStateOf(active.initialDate.format(DateTimeFormatter.ofPattern("ddMMuuuu")))
            }
            val formattedDateEntry = remember(dateEntry) { formatDateDigits(dateEntry) }
            val parsedEntry = remember(formattedDateEntry) { parseDateEntry(formattedDateEntry) }
            val dateEntryInvalid = dateEntry.length == 8 && parsedEntry == null
            val canConfirm = dateEntry.isEmpty() || parsedEntry != null
            val firstDayOffset = visibleMonth.atDay(1).dayOfWeek.value % 7
            val dayCount = visibleMonth.lengthOfMonth()
            val weekCount = (firstDayOffset + dayCount + 6) / 7
            Dialog(
                onDismissRequest = { request = null; active.onCancel() },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).threadGlassOverlay(24.dp, Paper),
                    shape = RoundedCornerShape(24.dp), color = overlayContainerColor(Tile), tonalElevation = 0.dp
                ) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp)) {
                            Text("SELECT DATE", color = Muted, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale.getDefault())),
                                color = Ink, fontFamily = ManropeFamily, fontSize = 20.sp, maxLines = 1
                            )
                            Spacer(Modifier.height(12.dp))
                            Column(
                                Modifier.fillMaxWidth().calendarSwipes { vertical, step ->
                                    visibleMonth = if (vertical) visibleMonth.plusYears(step) else visibleMonth.plusMonths(step)
                                    true
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${visibleMonth.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())} ${visibleMonth.year}",
                                        Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 17.sp
                                    )
                                    HapticIconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Outlined.ChevronLeft, "Previous month", tint = Muted)
                                    }
                                    HapticIconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Outlined.ChevronRight, "Next month", tint = Muted)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(Modifier.fillMaxWidth()) {
                                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                                        Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                                            Text(label, color = Muted, fontFamily = PlexMonoFamily, fontSize = 12.sp)
                                        }
                                    }
                                }
                                repeat(weekCount) { week ->
                                    Row(Modifier.fillMaxWidth()) {
                                        repeat(7) { weekday ->
                                            val number = week * 7 + weekday - firstDayOffset + 1
                                            val date = number.takeIf { it in 1..dayCount }?.let(visibleMonth::atDay)
                                            val isSelected = date == selectedDate
                                            Box(
                                                Modifier.weight(1f).height(44.dp).clip(CircleShape)
                                                    .background(if (isSelected) ActionFill else Color.Transparent)
                                                    .then(if (date != null) Modifier.appHapticClickable {
                                                        selectedDate = date
                                                        dateEntry = date.format(DateTimeFormatter.ofPattern("ddMMuuuu"))
                                                    } else Modifier),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (date != null) Text(
                                                    number.toString(), color = if (isSelected) DatePickerSelectionLabel else Ink,
                                                    fontFamily = ManropeFamily, fontSize = 15.sp
                                                )
                                                if (date in active.markedDays) {
                                                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                                                        .size(5.dp).background(if (isSelected) DatePickerSelectionLabel else Accent, CircleShape))
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                            }
                            if (active.markedDays.isNotEmpty()) {
                                Text("•  Completed tasks", Modifier.padding(top = 4.dp),
                                    color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = dateEntry,
                                onValueChange = { input ->
                                    val digits = input.filter(Char::isDigit).take(8)
                                    dateEntry = digits
                                    parseDateEntry(formatDateDigits(digits))?.let { enteredDate ->
                                        selectedDate = enteredDate
                                        visibleMonth = java.time.YearMonth.from(enteredDate)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                singleLine = true,
                                label = { Text("CUSTOM DATE · DD/MM/YYYY", fontFamily = PlexMonoFamily, fontSize = 11.sp) },
                                placeholder = { Text("DD/MM/YYYY", fontFamily = PlexMonoFamily) },
                                visualTransformation = DateEntryVisualTransformation(),
                                isError = dateEntryInvalid,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = Ink, fontFamily = PlexMonoFamily, fontSize = 16.sp
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Ink, unfocusedTextColor = Ink,
                                    focusedBorderColor = Accent, unfocusedBorderColor = Muted,
                                    focusedLabelColor = Accent, unfocusedLabelColor = Muted,
                                    cursorColor = Accent, errorBorderColor = RailRed
                                )
                            )
                            if (dateEntryInvalid) {
                                val day = dateEntry.take(2).toInt()
                                val month = dateEntry.substring(2, 4).toInt()
                                val year = dateEntry.takeLast(4).toInt()
                                val error = when {
                                    year == 0 -> "Enter a year between 0001 and 9999."
                                    month !in 1..12 -> "Enter a month from 01 to 12."
                                    day == 0 -> "Enter a day starting at 01."
                                    else -> java.time.YearMonth.of(year, month).let {
                                        "${it.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())} $year has ${it.lengthOfMonth()} days."
                                    }
                                }
                                Text(error, color = RailRed, fontFamily = ManropeFamily, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(14.dp))
                            val today = LocalDate.now()
                            listOf(
                                listOf("TODAY" to today, "YESTERDAY" to today.minusDays(1)),
                                listOf("TOMORROW" to today.plusDays(1), "NEXT WEEK" to today.plusWeeks(1))
                            ).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    row.forEach { (label, date) ->
                                        val activeQuickChoice = selectedDate == date
                                        Box(
                                            Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(16.dp))
                                                .background(if (activeQuickChoice) ActionFill else Tile)
                                                .appHapticClickable {
                                                    selectedDate = date
                                                    visibleMonth = java.time.YearMonth.from(date)
                                                    dateEntry = date.format(DateTimeFormatter.ofPattern("ddMMuuuu"))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                label, color = if (activeQuickChoice) DatePickerSelectionLabel else Accent,
                                                fontFamily = PlexMonoFamily, fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                        if (!LocalHomeGlass.current) HorizontalDivider(color = FBorder)
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (LocalHomeGlass.current) Tile else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically
                        ) {
                            HapticTextButton(onClick = { request = null; active.onCancel() }) {
                                Text("CANCEL", color = Muted, fontFamily = PlexMonoFamily)
                            }
                            HapticTextButton(enabled = canConfirm, onClick = {
                                request = null
                                active.onPicked(parsedEntry ?: selectedDate)
                            }) { Text("DONE", color = if (canConfirm) Accent else Muted.copy(alpha = .55f), fontFamily = PlexMonoFamily) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun DayThreadScreen(
    mainViewModel: MainViewModel,
    externalAction: String? = null,
    onExternalActionHandled: () -> Unit = {},
    incomingShare: DayThreadIncomingShare? = null,
    onIncomingShareHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val performHaptic = rememberAppHapticFeedback()
    val prefs = remember { context.getSharedPreferences("day_thread", Context.MODE_PRIVATE) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDayText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDay = remember(selectedDayText) { LocalDate.parse(selectedDayText) }
    val timer = remember { ThreadTimer(prefs) }
    val noteAccess = remember { NoteAccess() }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, timer) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) timer.markForPickup()
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) noteAccess.clear()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer.deadline) {
        while (true) {
            now = System.currentTimeMillis()
            today = LocalDate.now()
            delay(if (timer.deadline > 0) 500L else 30000L)
        }
    }
    LaunchedEffect(today) { mainViewModel.loadInitialData() }
    val plan = remember(selectedDay) { DayPlan(prefs, selectedDay) }
    val taskFeed by mainViewModel.dayTaskFeed.collectAsStateWithLifecycle()
    val tasks = (taskFeed as? MainViewModel.DayTaskFeed.Ready)?.tasks.orEmpty()
    val backlog by mainViewModel.tasksNoDueDate.collectAsStateWithLifecycle()
    val overdueCandidates by mainViewModel.overdueTasks.collectAsStateWithLifecycle()
    val allHabits by mainViewModel.habits.collectAsStateWithLifecycle()
    val habits = allHabits.filter { it.archivedAt == null }
    val deletedTasks by mainViewModel.deletedTasks.collectAsStateWithLifecycle()
    val deletedNotes by mainViewModel.deletedNotes.collectAsStateWithLifecycle()
    val projects by mainViewModel.projectsWithStats.collectAsStateWithLifecycle()
    val archived by mainViewModel.archivedProjectsWithStats.collectAsStateWithLifecycle()
    val notes by mainViewModel.notesFeed.collectAsStateWithLifecycle()
    val dayRows = remember(tasks, selectedDay, plan.order) {
        val dayText = selectedDay.toString()
        val ranks = plan.order.withIndex().associate { it.value to it.index }
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate ?: start
            !start.isNullOrBlank() && start <= dayText && !end.isNullOrBlank() && dayText <= end
        }.sortedWith(compareBy({ ranks[it.task.id] ?: Int.MAX_VALUE }, { it.task.startTime ?: "24:00" }))
    }
    val pending = dayRows.filter { it.task.status != "Done" }
    val overdue = overdueCandidates.filter { (it.task.dueEndDate ?: it.task.dueStartDate.orEmpty()) < today.toString() }
    val waiting = backlog.filter { it.task.status != "Done" }
    val completed = remember(tasks, dayRows, selectedDay) {
        val scheduled = dayRows.mapTo(mutableSetOf()) { it.task.id }
        tasks.filter { item ->
            if (item.task.status != "Done") false
            else (item.task.completedAt ?: plan.completedAt(item.task.id).takeIf { it > 0 })?.let { completedAt ->
                java.time.Instant.ofEpochMilli(completedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == selectedDay
            } ?: (item.task.id in scheduled)
        }.sortedBy { it.task.completedAt ?: plan.completedAt(it.task.id) }
    }
    var timelineMode by rememberSaveable { mutableStateOf(prefs.getBoolean("timelineMode", false)) }
    var timelineExpanded by rememberSaveable { mutableStateOf(true) }
    var stack by rememberSaveable {
        mutableStateOf(
            if (externalAction == com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT) {
                arrayListOf("Day thread", "Secret vault")
            } else arrayListOf("Day thread")
        )
    }
    var libraryPanelOpen by rememberSaveable { mutableStateOf(false) }
    var libraryTapCount by remember { mutableIntStateOf(0) }
    var lastLibraryTap by remember { mutableLongStateOf(0L) }
    var libraryTriggerTopPx by remember { mutableFloatStateOf(0f) }
    val screen = stack.last()
    val wallpaper by mainViewModel.homeWallpaper.collectAsStateWithLifecycle()
    val systemDarkAppearance = com.example.alivetasks.ui.theme.LocalDarkAppearance.current
    val kind = screen.substringBefore("/")
    val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val glassTheme = themePreference == com.example.alivetasks.ui.theme.ThemePreference.GLASS.value
    val opacity by mainViewModel.wallpaperOpacity.collectAsStateWithLifecycle()
    val image = rememberWallpaper(wallpaper.takeIf { glassTheme || kind == "Day thread" })
    val glassOverWallpaper = glassTheme && useDarkGlass(image, opacity)
    val pageDarkAppearance = glassOverWallpaper || (systemDarkAppearance && !glassTheme)
    if (glassTheme) {
        val view = androidx.compose.ui.platform.LocalView.current
        val window = (context as android.app.Activity).window
        DisposableEffect(window, view, systemDarkAppearance) {
            val bars = androidx.core.view.WindowCompat.getInsetsController(window, view)
            onDispose { bars.isAppearanceLightStatusBars = !systemDarkAppearance }
        }
        LaunchedEffect(window, view, glassOverWallpaper) {
            androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !glassOverWallpaper
        }
    }
    val id = screen.substringAfter("/", "")
    LaunchedEffect(kind, id) {
        if (kind !in setOf("Note", "Edit note") || noteAccess.unlockedId != id) noteAccess.clear()
    }
    var creationTray by rememberSaveable { mutableStateOf<String?>(null) }
    val visit: (String) -> Unit = { destination ->
        libraryPanelOpen = false
        libraryTapCount = 0
        when {
            destination.startsWith("Timeline/") -> {
                selectedDayText = destination.substringAfter("Timeline/")
                stack = arrayListOf("Day thread")
            }
            destination == "Create project" || destination == "Create note" ||
                destination.startsWith("Create project note/") -> creationTray = destination
            destination.startsWith("Focus/") -> stack = ArrayList(stack + "Energy/${destination.substringAfter("Focus/")}")
            destination != screen -> stack = ArrayList(stack + destination)
        }
    }
    val toggleLibrary: () -> Unit = {
        val tappedAt = android.os.SystemClock.elapsedRealtime()
        libraryTapCount = if (tappedAt - lastLibraryTap <= 420L) libraryTapCount + 1 else 1
        lastLibraryTap = tappedAt
        if (libraryTapCount >= 3) visit("Secret vault")
        else libraryPanelOpen = !libraryPanelOpen
    }
    val back: () -> Unit = { if (stack.size > 1) stack = ArrayList(stack.dropLast(1)) }
    var sheet by rememberSaveable { mutableStateOf("") }
    var addingHabit by rememberSaveable { mutableStateOf(false) }
    var quickCapture by rememberSaveable { mutableStateOf(false) }
    var shortcutQuickAdd by rememberSaveable { mutableStateOf(false) }
    var habitAwaitingHistoryConfirmation by remember { mutableStateOf<Habit?>(null) }
    var shareAwaitingConfirmation by remember { mutableStateOf<DayThreadIncomingShare?>(null) }
    LaunchedEffect(externalAction, tasks) {
        when (externalAction) {
            com.example.alivetasks.widget.TaskWidgetProvider.ACTION_ADD_TASK,
            "com.example.alivetasks.ACTION_ADD_TASK" -> quickCapture = true
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_NOTE,
            "com.example.alivetasks.ACTION_ADD_NOTE" -> visit("Create note")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_PROJECT -> visit("Create project")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_ADD_HABIT -> addingHabit = true
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_NOTE -> visit("Notes")
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT -> {
                libraryPanelOpen = false
                libraryTapCount = 0
                creationTray = null
                sheet = ""
                addingHabit = false
                quickCapture = false
                shortcutQuickAdd = false
                stack = arrayListOf("Day thread", "Secret vault")
            }
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_QUICK_ADD -> {
                libraryPanelOpen = false
                shortcutQuickAdd = true
            }
            com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_START_FOCUS ->
                tasks.firstOrNull { it.task.status != "Done" }?.let { visit("Focus/${it.task.id}") }
            else -> {
                val notePrefix = "${com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_NOTE}/"
                val itemPrefix = "${com.example.alivetasks.widget.HomeScreenShortcuts.ACTION_OPEN_ITEM}/"
                when {
                    externalAction?.startsWith(notePrefix) == true -> visit("Note/${externalAction.removePrefix(notePrefix)}")
                    externalAction?.startsWith(itemPrefix) == true -> {
                        val target = externalAction.removePrefix(itemPrefix)
                        val id = target.substringAfter('/')
                        val route = when (target.substringBefore('/')) {
                            "TASK" -> "Task"
                            "PROJECT" -> "Project"
                            "HABIT" -> "Habits"
                            else -> "Note"
                        }
                        visit("$route/$id")
                    }
                }
            }
        }
        if (externalAction != null) onExternalActionHandled()
    }
    LaunchedEffect(incomingShare) {
        if (incomingShare != null) {
            shareAwaitingConfirmation = incomingShare
            onIncomingShareHandled()
        }
    }
    val openQuickCapture: () -> Unit = {
        quickCapture = true
    }
    val chooseHomeAdd: (HomeAddChoice) -> Unit = { choice ->
        when (choice) {
            HomeAddChoice.HABIT -> addingHabit = true
            HomeAddChoice.PROJECT -> visit("Create project")
            HomeAddChoice.NOTE -> visit("Create note")
        }
    }
    BackHandler(stack.size > 1 && sheet.isEmpty(), back)
    val dayState = rememberLazyListState()
    val toggle: (Habit) -> Unit = { habit ->
        if (selectedDay <= today) {
            val checked = selectedDay.toString() in plan.history(habit)
            if (selectedDay < today) habitAwaitingHistoryConfirmation = habit
            else {
                plan.record(habit, !checked)
                mainViewModel.updateHabitCompletionStatus(habit.id, !checked)
            }
        }
    }
    val feedbackHost = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()
    val showFeedback: (String) -> Unit = { message ->
        feedbackScope.launch {
            // Leave an actionable Undo visible while an informational message waits its turn.
            if (feedbackHost.currentSnackbarData?.visuals?.actionLabel == null) {
                feedbackHost.currentSnackbarData?.dismiss()
            }
            feedbackHost.showSnackbar(message)
        }
    }
    val undoContext = remember(kind, selectedDay) { Any() }
    val activeUndoContext by rememberUpdatedState(undoContext)
    DisposableEffect(undoContext) {
        onDispose {
            feedbackHost.currentSnackbarData?.let { if (it.visuals.actionLabel != null) it.dismiss() }
        }
    }
    val complete: (TaskWithRelatedNames) -> Unit = { entry ->
        val task = entry.task
        val markingDone = task.status != "Done"
        if (timer.taskId == task.id) timer.end()
        if (kind == "Day thread" && markingDone) {
            mainViewModel.completeTaskWithUndo(task.id) { receipt ->
                plan.recordCompletion(task.id, true)
                if (activeUndoContext === undoContext) feedbackScope.launch {
                    feedbackHost.currentSnackbarData?.dismiss()
                    val result = feedbackHost.showSnackbar(
                        message = "Task completed",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        mainViewModel.undoTaskCompletion(receipt) { restored ->
                            if (restored) plan.recordCompletion(task.id, false)
                            else if (activeUndoContext === undoContext) showFeedback("Task changed. Couldn’t undo.")
                        }
                    }
                }
            }
        } else {
            plan.recordCompletion(task.id, markingDone)
            mainViewModel.updateTaskStatus(task.id, markingDone)
        }
    }
    val taskNotes = remember(notes.notes) {
        notes.notes.flatMap { item -> item.note.links().map { taskId -> taskId to item } }
            .groupBy({ it.first }, { it.second })
    }
    val row: @Composable (TaskWithRelatedNames) -> Unit = { item ->
        val linked = taskNotes[item.task.id].orEmpty()
        val focused = timer.taskId == item.task.id
        val elapsed = timer.elapsed(now)
        ThreadRow(item, plan.estimateOrNull(item.task.id), linked.size,
            { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${item.task.id}") },
            { visit("Task/${item.task.id}") }, { visit("Project/${item.task.projectId}") },
            { visit("Energy/${item.task.id}") }, { complete(item) },
            railStartsAtDot = pending.firstOrNull()?.task?.id == item.task.id,
            focusElapsed = if (focused) "%02d:%02d elapsed".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L) else null,
            focusControl = if (focused) ({ visit("Energy/${item.task.id}") }) else null,
            focusPaused = focused && timer.deadline == 0L)
    }
    val item = tasks.find { it.task.id == id }
    val state = rememberSaveableStateHolder()
    CompositionLocalProvider(
        LocalHomeGlass provides glassTheme,
        LocalGlassWallpaper provides image,
        LocalWallpaperOpacity provides opacity,
        com.example.alivetasks.ui.theme.LocalDarkAppearance provides pageDarkAppearance
    ) {
    ThreadTheme(feedback = showFeedback) {
        ThemedDatePickerHost {
        val drag = remember(selectedDay, timelineMode, timelineExpanded) { DayTaskDrag() }
        val floatingNavEnabled by mainViewModel.floatingNavEnabled.collectAsStateWithLifecycle()
        val hasDock = floatingNavEnabled && isFloatingNavRoute(kind)
        val showDock = hasDock && !libraryPanelOpen && drag.active == null && !quickCapture && sheet.isEmpty()
        val bottomAction = when (kind) {
            "All tasks" -> "Add task"
            "Projects" -> "Add project"
            "Notes" -> "Add note"
            "Habits" -> "Add habit"
            else -> null
        }
        val showCaptureButton = kind == "Day thread" && !selectedDay.isBefore(today)
        Box(Modifier.fillMaxSize().dayHomeBackground()) {
        if (glassTheme || kind == "Day thread") HomeWallpaper(image, glassTheme, systemDarkAppearance)
        state.SaveableStateProvider(screen) {
            val openDatePicker = LocalThemedDatePicker.current
            val openDoneTrailDatePicker = LocalDoneTrailDatePicker.current
            val filters = rememberSaveable(saver = CollectionFilter.saver) { CollectionFilter() }
            val scroll = if (kind == "Day thread") dayState else rememberLazyListState()
            val noteEditor = kind in setOf("Edit note", "Create note", "Create project note")
            var queueQuery by rememberSaveable { mutableStateOf("") }
            var queueSort by rememberSaveable { mutableStateOf(QueueSort.Oldest) }
            var queueProject by rememberSaveable { mutableStateOf<String?>(null) }
            var queuePriority by rememberSaveable { mutableStateOf<String?>(null) }
            val pendingIds = pending.map { it.task.id }
            val pendingById = pending.associateBy { it.task.id }
            val displayedPending = drag.previewOrder?.mapNotNull(pendingById::get) ?: pending
            fun previewTaskOrder(task: Task, point: Offset) {
                if (timelineMode || drag.inbox.contains(point)) return
                val ids = drag.previewOrder ?: pendingIds
                val from = ids.indexOf(task.id)
                if (from < 0) return
                val target = drag.tasks.entries.firstOrNull { (id, bounds) ->
                    id != task.id && bounds.contains(point) && bounds.height > 0f
                } ?: return
                val to = ids.indexOf(target.key)
                if (to < 0 || (to > from && point.y < target.value.center.y) ||
                    (to < from && point.y > target.value.center.y)) return
                val previousSwap = drag.lastSwapY
                if (previousSwap != null && kotlin.math.abs(point.y - previousSwap) < 12f) return
                drag.lastSwapY = point.y
                drag.previewOrder = ids.toMutableList().apply { add(to, removeAt(from)) }
            }
            val density = LocalDensity.current
            LaunchedEffect(drag.active?.id) {
                while (drag.active != null) {
                    val y = drag.point.y
                    val viewport = drag.viewport
                    if (!drag.inbox.contains(drag.point) && viewport.height > 0f) {
                        val edge = with(density) { 64.dp.toPx() }
                        val step = with(density) { 11.dp.toPx() }
                        when {
                            y < viewport.top + edge -> scroll.scrollBy(-step)
                            y > viewport.bottom - edge -> scroll.scrollBy(step)
                        }
                    }
                    delay(16)
                }
            }
            fun schedule(task: Task, minute: Int, duration: Int) {
                val minutes = duration.coerceIn(MinTaskDuration, 1439)
                val startMinute = minute.coerceIn(0, 1439 - minutes)
                val start = LocalTime.ofSecondOfDay(startMinute * 60L)
                val end = LocalTime.ofSecondOfDay((startMinute + minutes) * 60L)
                mainViewModel.setDayThreadSchedule(task.id, selectedDay.toString(), start.toString(), end.toString()) { saved ->
                    if (saved) {
                        plan.allocate(task.id, minutes)
                        showFeedback("Scheduled ${start}–${end}")
                    } else showFeedback("Couldn’t update the task time")
                }
            }
            fun dropTask(task: Task, point: Offset) {
                when {
                    drag.inbox.contains(point) -> {
                        mainViewModel.setDayThreadSchedule(task.id, null, null, null) { saved ->
                            showFeedback(if (saved) "Moved to Inbox" else "Couldn’t move task to Inbox")
                        }
                    }
                    timelineMode -> {
                        val duration = taskDuration(task, plan.estimate(task.id)).coerceAtLeast(MinTaskDuration)
                        val minute = drag.timelineMinute(point, duration)
                        if (minute != null) {
                            schedule(task, minute, duration)
                        } else if (drag.tasks.entries.any { it.key in drag.anytime && it.value.contains(point) }) {
                            mainViewModel.setDayThreadSchedule(task.id, selectedDay.toString(), null, null) { saved ->
                                showFeedback(if (saved) "Moved to Anytime" else "Couldn’t move task")
                            }
                        }
                    }
                    else -> {
                        val order = drag.previewOrder
                        if (order != null && order.toSet() == pendingIds.toSet() && order != pendingIds) {
                            plan.prioritize(order)
                            performHaptic()
                        }
                    }
                }
            }
            val dateSwipe = if (kind == "Day thread") Modifier.dayThreadSwipes { step ->
                selectedDayText = selectedDay.plusDays(step).toString()
            } else Modifier
            if (kind == "Secret vault") SecretVaultScreen(back) else Box(Modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .onGloballyPositioned { drag.viewport = it.boundsInRoot() }
                    .then(dateSwipe)
                    .then(if (noteEditor || kind.startsWith("Create") || kind == "Edit task" || kind == "Edit project" || kind == "Waiting room" || kind == "Overdue") Modifier.imePadding() else Modifier),
                    state = scroll,
                    contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 14.dp,
                        bottom = when {
                            hasDock && feedbackHost.currentSnackbarData != null -> 160.dp
                            hasDock || bottomAction != null -> 96.dp
                            showCaptureButton && feedbackHost.currentSnackbarData != null -> 172.dp
                            showCaptureButton -> 100.dp
                            feedbackHost.currentSnackbarData != null -> 80.dp
                            else -> 14.dp
                        }),
                    verticalArrangement = Arrangement.spacedBy(if (kind == "Day thread") 0.dp else 10.dp)) {
                    if (kind !in setOf("Day thread", "Done Trail", "Library", "Settings", "All tasks", "Habits", "Projects", "Notes", "Project", "Task", "Note", "Focus", "Energy", "Edit note", "Create note", "Create project note")) {
                        item {
                            ThemedBackButton(
                                "←  ${stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/")}",
                                back
                            )
                        }
                    }
                    when (kind) {
                        "Day thread" -> {
                            when (taskFeed) {
                                MainViewModel.DayTaskFeed.Loading -> {
                                    item {
                                        DayThreadHeading("Day thread")
                                        Spacer(Modifier.height(16.dp))
                                        LinearProgressIndicator(Modifier.fillMaxWidth())
                                        BodyCaption("Loading your tasks…", Modifier.padding(top = 8.dp))
                                    }
                                    return@LazyColumn
                                }
                                MainViewModel.DayTaskFeed.Failed -> {
                                    item {
                                        DayThreadHeading("Couldn’t load tasks")
                                        BodyCaption("Try reading your saved tasks again.", Modifier.padding(vertical = 12.dp))
                                        Command("Try again", primary = true, action = mainViewModel::retryTaskRead)
                                    }
                                    return@LazyColumn
                                }
                                is MainViewModel.DayTaskFeed.Ready -> Unit
                            }
                            val isPast = selectedDay < today
                            val historicalIds = if (isPast) completed.mapTo(hashSetOf()) { it.task.id } else emptySet()
                            val historicalRows = if (isPast) {
                                val end = selectedDay.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                                val scheduled = dayRows.filter {
                                    it.task.status != "Done" || it.task.id in historicalIds ||
                                        (it.task.completedAt ?: plan.completedAt(it.task.id)) >= end
                                }
                                (scheduled + completed).distinctBy { it.task.id }
                            } else emptyList()
                            val done = if (isPast) historicalIds.size else dayRows.size - pending.size
                            val total = if (isPast) historicalRows.size else dayRows.size
                            val trailCount = completed.size
                            val allComplete = !isPast && dayRows.isNotEmpty() && pending.isEmpty()
                            val active = tasks.find { it.task.id == timer.taskId && it.task.status != "Done" }
                            val heading = when {
                                allComplete -> "You did enough."
                                isPast -> if (selectedDay.dayOfWeek.value >= 6) "Recovery day" else "Day thread"
                                active != null && timer.needsPickup -> "Pick up where you left off."
                                dayRows.isNotEmpty() && pending.isNotEmpty() && done.toFloat() / dayRows.size >= .75f -> "Finish the day."
                                active != null -> "In your flow."
                                selectedDay.dayOfWeek.value >= 6 -> "Recovery day"
                                else -> "Day thread"
                            }
                            item {
                                Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val headerRadius = 12.dp
                                    val headerChipShape = RoundedCornerShape(headerRadius)
                                    Row(
                                        Modifier.clip(headerChipShape).dayHomeGlass(headerRadius, Tile, balanceReflection = true)
                                            .appHapticClickable { openDatePicker(selectedDay) { selectedDayText = it.toString() } }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(selectedDay.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")).uppercase(),
                                            color = Muted, fontFamily = PlexMonoFamily, fontSize = 11.sp, maxLines = 1)
                                        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    LibraryTrigger(
                                        onClick = null,
                                        modifier = Modifier.onGloballyPositioned {
                                            libraryTriggerTopPx = it.positionInRoot().y
                                        }
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) { DayThreadHeading(heading) }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Heading("$done/$total")
                                        Caption("DONE")
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                DayProgress(done, total)
                                if (allComplete) {
                                    Spacer(Modifier.height(18.dp))
                                    Caption("ALL PLANNED TASKS COMPLETE")
                                    Spacer(Modifier.height(14.dp))
                                    Text("Your day’s work is done.\nMake a little room for yourself.",
                                        color = Ink, fontFamily = ManropeFamily, fontSize = 22.sp, lineHeight = 29.sp)
                                    Spacer(Modifier.height(12.dp))
                                    BodyCaption("No need to fill the space with another task.")
                                    Spacer(Modifier.height(20.dp))
                                    Text("Look at tomorrow →", Modifier.appHapticClickable { visit("Timeline/${selectedDay.plusDays(1)}") },
                                        color = Accent, fontFamily = ManropeFamily, fontSize = 14.sp)
                                    Spacer(Modifier.height(18.dp))
                                    Text("View $trailCount completed ${if (trailCount == 1) "task" else "tasks"} ↗",
                                        Modifier.appHapticClickable { visit("Done Trail") }, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                                } else {
                                    Spacer(Modifier.height(7.dp))
                                    Text(
                                        if (selectedDay.dayOfWeek.value >= 6) "Rest is part of making progress." else "A little progress, every day.",
                                        color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    if (isPast) PastRitualRows(habits, plan, { visit("Habits") }, toggle)
                                    else RitualCards(habits, selectedDay, plan, { visit("Habits") }, mainViewModel::updateHabit, toggle)
                                }
                            }
                            val toolbar: @Composable () -> Unit = {
                                Column(Modifier.fillMaxWidth().background(if (glassTheme) Color.Transparent else Paper)) {
                                    val showPlan = !isPast && !allComplete
                                    val toolbarPadding = if (showPlan) 14.dp else 6.dp
                                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = toolbarPadding)) {
                                        val buttonSize = if (maxWidth < 320.dp) 34.dp else 42.dp
                                        val toolbarHeight = 38.dp
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            if (showPlan) {
                                                Box(
                                                    Modifier.height(toolbarHeight).clip(RoundedCornerShape(12.dp))
                                                        .dayHomeGlass(12.dp, Tile, balanceReflection = true).appHapticClickable { sheet = "Budget" }
                                                        .padding(horizontal = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text("Plan day ↗", color = Ink, fontFamily = ManropeFamily,
                                                            fontSize = 11.sp, maxLines = 1)
                                                        val estimated = dayRows.mapNotNull { plan.estimateFor(it.task) }
                                                        if (estimated.isNotEmpty()) {
                                                            Text("${estimated.sum()}/${plan.capacity} estimated", color = Muted,
                                                                fontSize = 8.sp, maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Row(
                                                Modifier.height(toolbarHeight).clip(RoundedCornerShape(12.dp))
                                                    .dayHomeGlass(12.dp, Tile, balanceReflection = true).padding(horizontal = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (showPlan) {
                                                    DayToolbarAction("Overdue", Icons.Outlined.Schedule, buttonSize,
                                                        count = overdue.size, countColor = RailRed, pulse = overdue.isNotEmpty()) { visit("Overdue") }
                                                    DayToolbarAction("Inbox", Icons.Outlined.Inbox, buttonSize,
                                                        count = waiting.size) { visit("Waiting room") }
                                                }
                                                DayToolbarAction("Search", Icons.Outlined.Search, buttonSize) { visit("Search") }
                                                if (timelineMode) DayToolbarAction(
                                                    if (timelineExpanded) "Collapse timeline" else "Expand timeline",
                                                    if (timelineExpanded) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
                                                    buttonSize
                                                ) { timelineExpanded = !timelineExpanded }
                                                DayToolbarAction(
                                                    if (timelineMode) "Switch to list" else "Switch to calendar timeline",
                                                    if (timelineMode) Icons.AutoMirrored.Outlined.FormatListBulleted else Icons.Outlined.CalendarMonth,
                                                    buttonSize
                                                ) {
                                                    timelineMode = !timelineMode
                                                    prefs.edit().putBoolean("timelineMode", timelineMode).apply()
                                                }
                                            }
                                        }
                                    }
                                    if (showPlan) {
                                        val overBy = dayRows.sumOf { plan.estimateFor(it.task) ?: 0 } - plan.capacity
                                        if (overBy > 0) {
                                            Text("${overBy}m over budget",
                                                Modifier.appHapticClickable { sheet = "Budget" }.padding(top = 4.dp),
                                                color = RailRed, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                            if (glassTheme) item { toolbar() }
                            else stickyHeader { toolbar() }
                            if (!isPast && !allComplete && done > 0 && pending.size == 1) item { Caption("ONE TASK LEFT") }
                            val taskRow: @Composable (TaskWithRelatedNames, String, Boolean, Boolean) -> Unit = { entry, timeLabel, drawRail, first ->
                                val linked = taskNotes[entry.task.id].orEmpty()
                                val focused = !isPast && timer.taskId == entry.task.id
                                val elapsed = timer.elapsed(now)
                                ThreadRow(entry, plan.estimateOrNull(entry.task.id), linked.size,
                                    { if (linked.size == 1) visit("Note/${linked.first().note.id}") else visit("Task/${entry.task.id}") },
                                    { visit("Task/${entry.task.id}") }, { entry.task.projectId?.let { visit("Project/$it") } },
                                    { visit("Energy/${entry.task.id}") }, { complete(entry) },
                                    timeLabel = timeLabel, drawRail = drawRail,
                                    focusElapsed = if (focused) "%02d:%02d elapsed".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L) else null,
                                    focusControl = if (focused) ({ visit("Energy/${entry.task.id}") }) else null,
                                    focusPaused = focused && timer.deadline == 0L,
                                    railStartsAtDot = first,
                                    pastDone = if (isPast) entry.task.id in historicalIds else null,
                                    titleAction = if (!isPast && entry.task.status != "Done") {
                                        {
                                            val task = entry.task
                                            val estimate = plan.estimateFor(task)
                                            if (timelineMode) {
                                                TaskDurationHandle(task, estimate, showSchedule = false) { _, duration ->
                                                    plan.allocate(task.id, duration)
                                                }
                                            } else {
                                                ListScheduleButton(task, selectedDay, estimate) { date, endDate, start, end, repeat ->
                                                    mainViewModel.setDayThreadSchedule(task.id, date.toString(),
                                                        start?.toString(), end?.toString(), endDate.toString(), repeat) { saved ->
                                                        if (saved) {
                                                            if (start != null && end != null && date == endDate) {
                                                                val targetPlan = if (date == selectedDay) plan else DayPlan(prefs, date)
                                                                targetPlan.allocate(task.id, java.time.Duration.between(start, end).toMinutes().toInt())
                                                            } else if (estimate != null && date != selectedDay) {
                                                                DayPlan(prefs, date).allocate(task.id, estimate)
                                                            }
                                                            showFeedback("Schedule updated")
                                                        } else showFeedback("Couldn’t update the task time")
                                                    }
                                                }
                                            }
                                        }
                                    } else null,
                                    listLayout = !timelineMode)
                            }
                            if (isPast && historicalRows.isEmpty()) item {
                                BodyCaption(
                                    "No tasks were scheduled or completed on this date.",
                                    Modifier.padding(vertical = 12.dp)
                                )
                            }
                            if (timelineMode) item {
                                FixedDayTimeline(
                                    tasks = if (isPast) historicalRows else dayRows,
                                    expanded = timelineExpanded,
                                    day = selectedDay,
                                    dayStartHour = prefs.getInt(CalendarStartHourKey, 0),
                                    dayEndHour = prefs.getInt(CalendarEndHourKey, 24),
                                    editable = !isPast,
                                    drag = drag,
                                    estimate = { plan.estimate(it) },
                                    onOpen = { visit("Task/${it.id}") },
                                    onComplete = complete,
                                    onDrop = ::dropTask,
                                    onCreate = { name, range, emoji, result ->
                                        mainViewModel.createTask(
                                            name = name, description = null, startDate = selectedDay.toString(),
                                            endDate = null, projectId = null, priority = null,
                                            startTime = formatCalendarMinute(range.first, true), endTime = formatCalendarMinute(range.last, true),
                                            emoji = emoji
                                        ) { saved ->
                                            if (saved) showFeedback("Scheduled task added")
                                            result(saved)
                                        }
                                    }
                                ) { entry, first ->
                                    val task = entry.task
                                    if (isPast || task.status == "Done") taskRow(entry, "", true, first)
                                    else key(task.id) {
                                        DraggableDayTask(task, drag, anytime = true, drop = ::dropTask) {
                                            taskRow(entry, "", true, first)
                                        }
                                    }
                                }
                            } else if (isPast) {
                                itemsIndexed(historicalRows, key = { _, entry -> entry.task.id }) { index, entry ->
                                    taskRow(entry, parseThreadTime(entry.task.startTime)?.formatThreadTime(LocalUse24HourTime.current) ?: "ANYTIME", true, index == 0)
                                }
                            } else if (pending.isNotEmpty()) {
                                itemsIndexed(displayedPending, key = { _, entry -> entry.task.id }) { _, entry ->
                                    Box(Modifier.animateItem()) {
                                        DraggableDayTask(entry.task, drag, anytime = false, drop = ::dropTask,
                                            move = ::previewTaskOrder) {
                                            taskRow(entry, parseThreadTime(entry.task.startTime)?.formatThreadTime(LocalUse24HourTime.current) ?: "ANYTIME", true,
                                                displayedPending.firstOrNull()?.task?.id == entry.task.id)
                                        }
                                    }
                                }
                            }
                            if (selectedDay >= today && pending.isEmpty() && !allComplete) item {
                                Heading(if (selectedDay == today) "No tasks planned today" else "No tasks planned for this date")
                                BodyCaption("Capture a task now or schedule one from the Inbox.", Modifier.padding(vertical = 8.dp))
                                CommandStrip {
                                    if (selectedDay != today) Command("Plan a task", primary = true) { visit("Create dated task/$selectedDay") }
                                    Command("Inbox") { visit("Waiting room") }
                                }
                            }
                            if (!isPast && trailCount > 0 && !allComplete) item {
                                Record(
                                    "✓  $trailCount completed ${if (trailCount == 1) "task" else "tasks"}",
                                    "Open Done Trail ↗"
                                ) { visit("Done Trail") }
                            }
                        }
                        "Focus", "Energy" -> item {
                            if (item != null) FocusDeck(
                                item, timer, now, plan.estimateOrNull(id), mainViewModel.focusLayoutPreference.collectAsStateWithLifecycle().value,
                                taskNotes[item.task.id].orEmpty(), Modifier.fillParentMaxHeight(),
                                details = { visit("Task/$id") }, openNote = { visit("Note/$it") },
                                chooseLayout = mainViewModel::updateFocusLayoutPreference, back = back
                            ) else {
                                ThemedBackButton("← BACK", back)
                                Caption("Task unavailable")
                            }
                        }
                        "Waiting room", "Overdue" -> {
                            taskQueue(kind == "Overdue", if (kind == "Overdue") overdue else waiting,
                                queueQuery, { queueQuery = it }, queueSort, { queueSort = it }, queueProject, { queueProject = it },
                                queuePriority, { queuePriority = it }, plan::estimateOrNull, visit, today) { entry, date ->
                                val task = entry.task
                                val span = runCatching {
                                    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(task.dueStartDate), LocalDate.parse(task.dueEndDate))
                                }.getOrNull()
                                mainViewModel.rescheduleTask(task.id, date.toString(), span?.let { date.plusDays(it).toString() })
                            }
                        }
                        "Done Trail" -> {
                            val markedDays = tasks.mapNotNullTo(mutableSetOf()) { entry ->
                                val task = entry.task
                                if (task.status != "Done") return@mapNotNullTo null
                                (task.completedAt ?: plan.completedAt(task.id))?.let {
                                    java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                } ?: task.dueStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            }
                            if (completed.isNotEmpty()) markedDays.add(selectedDay)
                            val rows = completed
                            item {
                                Column(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ThemedBackButton("← FINISH THE DAY", back)
                                        val dateLabel = selectedDay.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
                                        Row(
                                            Modifier.clip(RoundedCornerShape(12.dp)).background(Tile)
                                                .appHapticClickable {
                                                    openDoneTrailDatePicker(selectedDay, markedDays) { selectedDayText = it.toString() }
                                                }.padding(horizontal = 10.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(dateLabel, color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp)
                                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null,
                                                modifier = Modifier.size(14.dp), tint = Ink)
                                        }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    DayThreadHeading("Done Trail")
                                    Spacer(Modifier.height(4.dp))
                                    val countLabel = when (rows.size) {
                                        0 -> "No tasks completed on this date."
                                        1 -> "1 task completed."
                                        else -> "${rows.size} tasks completed."
                                    }
                                    Text(countLabel, color = Ink, fontFamily = ManropeFamily, fontSize = 18.sp, lineHeight = 24.sp)
                                    if (rows.isNotEmpty()) {
                                        Text("Small steps, now behind you.", color = Muted,
                                            fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 20.sp)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                            if (rows.isNotEmpty()) item {
                                HorizontalDivider(color = Muted.copy(alpha = 0.28f))
                                Spacer(Modifier.height(10.dp))
                                val use24HourTime = LocalUse24HourTime.current
                                Column {
                                    rows.forEach { completedTask ->
                                        val at = completedTask.task.completedAt?.let { millis ->
                                            java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
                                                .toLocalTime().formatThreadTime(use24HourTime)
                                        } ?: "COMPLETED"
                                        val noteCount = taskNotes[completedTask.task.id]?.size ?: 0
                                        val details = buildString {
                                            append(completedTask.projectName ?: "Personal")
                                            plan.estimateOrNull(completedTask.task.id)?.let { append(" · ${it}m") }
                                            if (noteCount > 0) append(" · $noteCount note${if (noteCount == 1) "" else "s"} ↗")
                                        }
                                        DoneTrailEntry(
                                            at, completedTask.task.taskName, details,
                                            { visit("Task/${completedTask.task.id}") },
                                            { complete(completedTask) }
                                        )
                                    }
                                }
                            }
                        }
                        else -> threadLibrary(kind, id, filters, selectedDay, tasks, deletedTasks, projects + archived, notes, deletedNotes, allHabits, plan, timer, visit,
                            row, toggle, complete,
                            if (stack.getOrNull(stack.lastIndex - 1)?.substringBefore("/") == "Library") "← LIBRARY" else "← DAY THREAD",
                            mainViewModel, back, noteAccess)
                    }
                }
                if (!hasDock && bottomAction != null) {
                    SolidPlusButton(bottomAction, roundedSquare = kind == "All tasks",
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 18.dp, bottom = if (feedbackHost.currentSnackbarData != null) 88.dp else 18.dp)) {
                        when (kind) {
                            "All tasks" -> quickCapture = true
                            "Projects" -> visit("Create project")
                            "Notes" -> visit("Create note")
                            "Habits" -> addingHabit = true
                        }
                    }
                }
                if (!hasDock && showCaptureButton && !libraryPanelOpen && drag.active == null) {
                    HomeRadialAdd("Quick capture", chooseHomeAdd,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                            .padding(end = 18.dp, bottom = if (feedbackHost.currentSnackbarData != null) 88.dp else 18.dp),
                        onClick = openQuickCapture)
                }
                if (kind == "Day thread") {
                    LibraryPanelOverlay(
                        visible = libraryPanelOpen && libraryTriggerTopPx > 0f,
                        showTrigger = scroll.firstVisibleItemIndex == 0 && libraryTriggerTopPx > 0f,
                        taskCount = tasks.size,
                        habitCount = habits.size,
                        projectCount = projects.size + archived.size,
                        noteCount = notes.notes.size,
                        triggerTop = with(LocalDensity.current) { libraryTriggerTopPx.toDp() },
                        dismiss = { libraryPanelOpen = false; libraryTapCount = 0 },
                        toggle = toggleLibrary,
                        navigate = visit
                    )
                }
                TaskDragOverlay(drag, Modifier.matchParentSize(), showCard = !timelineMode)
                ThreadFeedbackHost(
                    state = feedbackHost,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = if (showDock) 86.dp else 12.dp)
                )
            }
        }
        if (showDock) {
            FloatingDayNav(
                route = kind,
                onSelect = { destination ->
                    libraryPanelOpen = false
                    stack = if (destination == "Day thread") arrayListOf("Day thread")
                        else arrayListOf("Day thread", destination)
                },
                addLabel = when (kind) {
                    "Projects" -> "New project"
                    "Notes" -> "New note"
                    "All tasks" -> "New task"
                    else -> "Quick capture"
                },
                onHomeChoice = chooseHomeAdd.takeIf { kind == "Day thread" },
                onAdd = {
                    when (kind) {
                        "Projects" -> visit("Create project")
                        "Notes" -> visit("Create note")
                        else -> openQuickCapture()
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp)
            )
        }
        }
        }
        creationTray?.let { destination ->
            if (destination == "Create project") {
                ProjectCaptureSheet(mainViewModel, tasks, dismiss = { creationTray = null })
            } else {
                NoteDraftScreen(null, "", destination.substringAfter("/", "").ifBlank { null },
                    projects, tasks, mainViewModel, back = { creationTray = null }, captureTray = true)
            }
        }
        if (shortcutQuickAdd) {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            CreationTray(state, dismiss = { shortcutQuickAdd = false }) {
                Heading("Quick Add")
                Spacer(Modifier.height(8.dp))
                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.entries.forEach { capture ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).appHapticClickable {
                            shortcutQuickAdd = false
                            when (capture) {
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.TASK -> quickCapture = true
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.NOTE -> visit("Create note")
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.PROJECT -> visit("Create project")
                                com.example.alivetasks.widget.HomeScreenShortcuts.Capture.HABIT -> addingHabit = true
                            }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(androidx.compose.ui.res.painterResource(capture.itemIcon), null, tint = Accent)
                        Text(androidx.compose.ui.res.stringResource(capture.label), color = Ink)
                    }
                }
            }
        }
        if (addingHabit) AddHabitSheet(onDismiss = { addingHabit = false }) { name, icon ->
            mainViewModel.insertHabit(name, icon)
            addingHabit = false
        }
        if (sheet.isNotEmpty()) PlanningSheet(
            dayRows, plan,
            focusedMinutes = { (timer.focusedMillis(it, now) / 60_000L).toInt() },
            move = { visit("Schedule/${it.task.id}") },
            dismiss = { sheet = "" }
        )
        if (quickCapture) {
            TaskCaptureSheet(
                selectedDay = selectedDay,
                projects = projects,
                notes = notes.notes,
                viewModel = mainViewModel,
                onSaved = { scheduled ->
                    quickCapture = false
                    showFeedback(if (scheduled) "Scheduled task saved" else "Task saved to Inbox")
                },
                dismiss = { quickCapture = false }
            )
        }
        habitAwaitingHistoryConfirmation?.takeUnless { kind == "Secret vault" }?.let { habit ->
            val checked = selectedDay.toString() in plan.history(habit)
            ThreadAlertDialog(
                onDismissRequest = { habitAwaitingHistoryConfirmation = null },
                title = { Text("Edit past check-in?") },
                text = { Text("Change ${habit.name} for ${selectedDay.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}?") },
                confirmButton = {
                    HapticTextButton(onClick = {
                        val revised = plan.reviseHistory(habit, selectedDay)
                        mainViewModel.updateHabit(revised)
                        habitAwaitingHistoryConfirmation = null
                    }) { Text(if (checked) "Undo check-in" else "Mark complete") }
                },
                dismissButton = { HapticTextButton(onClick = { habitAwaitingHistoryConfirmation = null }) { Text("Cancel") } }
            )
        }
        shareAwaitingConfirmation?.takeUnless { kind == "Secret vault" }?.let { share ->
            ThreadAlertDialog(
                onDismissRequest = { shareAwaitingConfirmation = null },
                title = { Text(share.title.orEmpty().ifBlank { "Save shared text?" }) },
                text = { Text(share.text) },
                confirmButton = {
                    HapticTextButton(onClick = {
                        mainViewModel.createNote(share.title.orEmpty().ifBlank { "Shared note" }, share.text)
                        shareAwaitingConfirmation = null
                    }) { Text("Save as note") }
                },
                dismissButton = { HapticTextButton(onClick = { shareAwaitingConfirmation = null }) { Text("Cancel") } }
            )
        }
    }
    }
}

@Composable
private fun LibraryPanelOverlay(
    visible: Boolean,
    showTrigger: Boolean,
    taskCount: Int,
    habitCount: Int,
    projectCount: Int,
    noteCount: Int,
    triggerTop: Dp,
    dismiss: () -> Unit,
    toggle: () -> Unit,
    navigate: (String) -> Unit
) {
    BackHandler(visible, onBack = dismiss)
    AnimatedVisibility(visible, enter = EnterTransition.None, exit = ExitTransition.None) {
        val progress by transition.animateFloat(
            transitionSpec = {
                tween(
                    durationMillis = if (targetState == EnterExitState.Visible) 190 else 150,
                    easing = LinearOutSlowInEasing
                )
            },
            label = "Library panel"
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.matchParentSize()
                    .drawBehind { drawRect(Color.Black, alpha = 0.24f * progress) }
                    .clickable(interactionSource = null, indication = null, onClick = dismiss)
            )
            LibraryQuickPanel(
                taskCount = taskCount,
                habitCount = habitCount,
                projectCount = projectCount,
                noteCount = noteCount,
                progress = { progress },
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(top = (triggerTop - 16.dp).coerceAtLeast(0.dp), end = 8.dp),
                open = { if (visible) navigate(it) }
            )
        }
    }
    if (showTrigger || visible) {
        Box(Modifier.fillMaxSize()) {
            LibraryTrigger(
                onClick = toggle,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = triggerTop, end = 26.dp)
            )
        }
    }
}




@Composable
private fun DayToolbarAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    width: Dp,
    count: Int? = null,
    countColor: Color = Accent,
    pulse: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier.width(width).fillMaxHeight().clip(RoundedCornerShape(9.dp))
            .appHapticClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val pulseModifier = if (pulse) {
            val scale by rememberInfiniteTransition(label = "Overdue pulse")
                .animateFloat(1f, 1.18f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "Overdue badge and icon")
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
        } else Modifier
        Icon(icon, if (count == null) label else "$label, $count tasks",
            tint = if (count == null) Ink else countColor, modifier = Modifier.size(19.dp).then(pulseModifier))
        if (count != null && count > 0) {
            Text(
                if (count > 99) "99+" else count.toString(),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 2.dp)
                    .then(pulseModifier).background(Paper, CircleShape).padding(horizontal = 3.dp)
                    .clearAndSetSemantics {},
                color = countColor,
                fontSize = 9.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
