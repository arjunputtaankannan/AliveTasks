package com.example.alivetasks.ui.common

import com.example.alivetasks.ui.icons.ModernIcons

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.LocalTime
import java.time.YearMonth

private data class DatePickerRequest(
    val initialDate: LocalDate,
    val onPicked: (LocalDate) -> Unit,
    val markedDays: Set<LocalDate> = emptySet(),
    val initialEndDate: LocalDate? = null,
    val onRangePicked: ((LocalDate, LocalDate) -> Unit)? = null
)

internal val LocalThemedDatePicker = staticCompositionLocalOf<(LocalDate, (LocalDate) -> Unit) -> Unit> { { _, _ -> } }

internal val LocalDateRangePicker =
    staticCompositionLocalOf<(LocalDate, LocalDate?, Set<LocalDate>, (LocalDate, LocalDate) -> Unit) -> Unit> {
        { _, _, _, _ -> }
    }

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
internal fun ThemedDatePickerHost(content: @Composable () -> Unit) {
    var request by remember { mutableStateOf<DatePickerRequest?>(null) }
    val openPicker = remember {
        { date: LocalDate, onPicked: (LocalDate) -> Unit ->
            request = DatePickerRequest(date, onPicked)
        }
    }
    val openRangePicker = remember {
        { initialStart: LocalDate, initialEnd: LocalDate?, markedDays: Set<LocalDate>, onPicked: (LocalDate, LocalDate) -> Unit ->
            request = DatePickerRequest(initialStart, {}, markedDays, initialEndDate = initialEnd, onRangePicked = onPicked)
        }
    }
    CompositionLocalProvider(
        LocalThemedDatePicker provides openPicker,
        LocalDateRangePicker provides openRangePicker,
        content = content
    )
    request?.let { active ->
        key(active) {
            var selectedDate by remember(active.initialDate) { mutableStateOf(active.initialDate) }
            var endDate by remember { mutableStateOf(active.initialEndDate) }
            var awaitingEnd by remember { mutableStateOf(false) }
            val rangeEnabled = active.onRangePicked != null
            val rangeStart = minOf(selectedDate, endDate ?: selectedDate)
            val rangeEnd = maxOf(selectedDate, endDate ?: selectedDate)
            var visibleMonth by remember(active.initialDate) { mutableStateOf(YearMonth.from(active.initialDate)) }
            var dateEntry by remember(active.initialDate) {
                mutableStateOf(active.initialDate.format(DateTimeFormatter.ofPattern("ddMMuuuu")))
            }
            fun pickDay(date: LocalDate) {
                if (rangeEnabled && awaitingEnd) {
                    endDate = date
                    awaitingEnd = false
                } else {
                    selectedDate = date
                    endDate = null
                    awaitingEnd = rangeEnabled
                }
                dateEntry = selectedDate.format(DateTimeFormatter.ofPattern("ddMMuuuu"))
            }
            val formattedDateEntry = remember(dateEntry) { formatDateDigits(dateEntry) }
            val parsedEntry = remember(formattedDateEntry) { parseDateEntry(formattedDateEntry) }
            val dateEntryInvalid = dateEntry.length == 8 && parsedEntry == null
            val canConfirm = dateEntry.isEmpty() || parsedEntry != null
            Dialog(
                onDismissRequest = { request = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                ThreadOverlaySurface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), 24.dp) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                            Text(if (rangeEnabled) "SELECT DATE RANGE" else "SELECT DATE",
                                color = Muted, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (rangeStart != rangeEnd) "${shortDate(rangeStart.toString())} – ${shortDate(rangeEnd.toString())}"
                                else selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale.getDefault())),
                                color = Ink, fontFamily = PrimaryFontFamily, fontSize = 20.sp, maxLines = 1
                            )
                            if (rangeEnabled) {
                                Text(
                                    if (awaitingEnd) "Choose an end date or tap Done for one day."
                                    else "Choose one day or tap two dates for a range.",
                                    color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            SwipePages(visibleMonth,
                                neighbor = { step -> visibleMonth.plusYears(step.toLong()).takeIf { it.year in 1..9999 } },
                                onPage = { visibleMonth = it },
                                modifier = Modifier.fillMaxWidth(),
                                orientation = androidx.compose.foundation.gestures.Orientation.Vertical
                            ) { yearMonth, activeYear ->
                                SwipePages(yearMonth,
                                    neighbor = { step -> yearMonth.plusMonths(step.toLong()).takeIf { it.year in 1..9999 } },
                                    onPage = { visibleMonth = it },
                                    modifier = Modifier.fillMaxWidth(), enabled = activeYear
                                ) { month, _ ->
                                    Column(Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${month.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())} ${month.year}",
                                                Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily, fontSize = 17.sp
                                            )
                                            HapticIconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }, modifier = Modifier.size(44.dp)) {
                                                Icon(ModernIcons.ChevronLeft, "Previous month", tint = Muted)
                                            }
                                            HapticIconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }, modifier = Modifier.size(44.dp)) {
                                                Icon(ModernIcons.ChevronRight, "Next month", tint = Muted)
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(Modifier.fillMaxWidth()) {
                                            listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                                                Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                                                    Text(label, color = Muted, fontFamily = SecondaryFontFamily, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                        CalendarMonthGrid(month, weekSpacing = 4.dp, fixedWeeks = 6) { date ->
                                            val isSelected = date == rangeStart || date == rangeEnd
                                            val inRange = date != null && date > rangeStart && date < rangeEnd
                                            Box(
                                                Modifier.weight(1f).height(44.dp).clip(CircleShape)
                                                    .calendarSelection(isSelected, inRange)
                                                    .then(if (date != null) Modifier.appHapticClickable {
                                                        pickDay(date)
                                                    } else Modifier),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (date != null) Text(
                                                    date.dayOfMonth.toString(), color = if (isSelected) DatePickerSelectionLabel else Ink,
                                                    fontFamily = PrimaryFontFamily, fontSize = 15.sp
                                                )
                                                if (date in active.markedDays) {
                                                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                                                        .size(5.dp).background(if (isSelected) DatePickerSelectionLabel else Accent, CircleShape))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (active.markedDays.isNotEmpty()) {
                                Text("•  Completed tasks", Modifier.padding(top = 4.dp),
                                    color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = dateEntry,
                                onValueChange = { input ->
                                    val digits = input.filter(Char::isDigit).take(8)
                                    dateEntry = digits
                                    parseDateEntry(formatDateDigits(digits))?.let { enteredDate ->
                                        selectedDate = enteredDate
                                        endDate = null
                                        awaitingEnd = rangeEnabled
                                        visibleMonth = YearMonth.from(enteredDate)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                singleLine = true,
                                label = { Text("CUSTOM DATE · DD/MM/YYYY", fontFamily = SecondaryFontFamily, fontSize = 11.sp) },
                                placeholder = { Text("DD/MM/YYYY", fontFamily = SecondaryFontFamily) },
                                visualTransformation = DateEntryVisualTransformation(),
                                isError = dateEntryInvalid,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = Ink, fontFamily = SecondaryFontFamily, fontSize = 16.sp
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
                                    else -> YearMonth.of(year, month).let {
                                        "${it.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())} $year has ${it.lengthOfMonth()} days."
                                    }
                                }
                                Text(error, color = RailRed, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(16.dp))
                            val today = LocalDate.now()
                            listOf(
                                listOf("TODAY" to today, "YESTERDAY" to today.minusDays(1)),
                                listOf("TOMORROW" to today.plusDays(1), "NEXT WEEK" to today.plusWeeks(1))
                            ).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { (label, date) ->
                                        val activeQuickChoice = selectedDate == date
                                        Box(
                                            Modifier.weight(1f).height(CompactButtonHeight).clip(RoundedCornerShape(HomeControlRadius))
                                                .glassAwareButtonBackground(HomeControlRadius, if (activeQuickChoice) ActionFill else Tile, emphasized = activeQuickChoice)
                                                .appHapticClickable {
                                                    pickDay(date)
                                                    visibleMonth = YearMonth.from(date)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                label, color = if (activeQuickChoice) DatePickerSelectionLabel else Accent,
                                                fontFamily = SecondaryFontFamily, fontSize = 11.sp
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
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically
                        ) {
                            HapticTextButton(onClick = { request = null }) {
                                Text("CANCEL", color = Muted, fontFamily = SecondaryFontFamily)
                            }
                            HapticTextButton(primary = true, enabled = canConfirm, onClick = {
                                request = null
                                if (active.onRangePicked != null) active.onRangePicked(rangeStart, rangeEnd)
                                else active.onPicked(parsedEntry ?: selectedDate)
                            }) {
                                Text("DONE", color = when {
                                    !canConfirm -> Muted.copy(alpha = .55f)
                                    LocalHomeGlass.current -> ActionLabel
                                    else -> Accent
                                }, fontFamily = SecondaryFontFamily)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalendarMonthGrid(
    month: YearMonth,
    weekSpacing: Dp = 0.dp,
    fixedWeeks: Int? = null,
    dayContent: @Composable RowScope.(LocalDate?) -> Unit
) {
    val leading = month.atDay(1).dayOfWeek.value % 7
    val dayCount = month.lengthOfMonth()
    repeat(fixedWeeks ?: (leading + dayCount + 6) / 7) { week ->
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { weekday ->
                val number = week * 7 + weekday - leading + 1
                dayContent(number.takeIf { it in 1..dayCount }?.let(month::atDay))
            }
        }
        if (weekSpacing > 0.dp) Spacer(Modifier.height(weekSpacing))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleTimePicker(
    field: String,
    initial: LocalTime,
    use24HourTime: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit
) {
    val picker = rememberTimePickerState(initial.hour, initial.minute, is24Hour = use24HourTime)
    ThreadAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$field time") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TimePicker(
                    picker,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Paper,
                        selectorColor = ActionFill,
                        clockDialSelectedContentColor = ActionLabel,
                        clockDialUnselectedContentColor = Ink,
                        timeSelectorSelectedContainerColor = ActionFill,
                        timeSelectorSelectedContentColor = ActionLabel,
                        timeSelectorUnselectedContainerColor = Paper,
                        timeSelectorUnselectedContentColor = Ink,
                        periodSelectorSelectedContainerColor = Accent.copy(alpha = .16f),
                        periodSelectorSelectedContentColor = Ink,
                        periodSelectorUnselectedContainerColor = Paper,
                        periodSelectorUnselectedContentColor = Ink,
                        periodSelectorBorderColor = FBorder
                    )
                )
            }
        },
        confirmButton = {
            ThreadTextButton(primary = true, onClick = { onConfirm(LocalTime.of(picker.hour, picker.minute)) }) { Text("Set time") }
        },
        dismissButton = { ThreadTextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Tile,
        titleContentColor = Ink,
        textContentColor = Muted,
        tonalElevation = 0.dp
    )
}

@Composable
internal fun ScheduleRangeCalendar(
    month: YearMonth,
    start: LocalDate,
    end: LocalDate,
    changeMonth: (Long) -> Unit,
    dateEnabled: (LocalDate) -> Boolean = { true },
    pick: (LocalDate) -> Unit
) {
    val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM")
    val dayDescription = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        ThreadIconButton(onClick = { changeMonth(-1) }) {
            Icon(ModernIcons.ChevronLeft, "Previous month", tint = Ink)
        }
        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Ink)
        ThreadIconButton(onClick = { changeMonth(1) }) {
            Icon(ModernIcons.ChevronRight, "Next month", tint = Ink)
        }
    }
    Text(
        if (start == end) start.format(dayFormat) else "${start.format(dayFormat)} → ${end.format(dayFormat)}",
        color = Accent, fontSize = 12.sp
    )
    Row(Modifier.fillMaxWidth()) {
        listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
            Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                Text(label, color = Muted, fontSize = 10.sp)
            }
        }
    }
    CalendarMonthGrid(month, fixedWeeks = 6) { day ->
        if (day == null) {
            Spacer(Modifier.weight(1f).height(33.dp))
        } else {
            val enabled = dateEnabled(day)
            val inRange = enabled && day in start..end
            val endpoint = enabled && (day == start || day == end)
            Box(Modifier.weight(1f).height(33.dp)
                .appHapticClickable(enabled = enabled) { pick(day) }
                .semantics {
                    contentDescription = day.format(dayDescription)
                    selected = inRange
                }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(28.dp).calendarSelection(endpoint, inRange), contentAlignment = Alignment.Center) {
                    Text(day.dayOfMonth.toString(), color = when {
                        !enabled -> Muted.copy(alpha = .45f)
                        endpoint -> ActionLabel
                        else -> Ink
                    }, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
internal fun Modifier.calendarSelection(selected: Boolean, inRange: Boolean = false): Modifier = when {
    selected -> glassAwareButtonBackground(22.dp, ActionFill, CircleShape)
    inRange -> background(ActionFill.copy(alpha = .18f), CircleShape)
    else -> this
}
