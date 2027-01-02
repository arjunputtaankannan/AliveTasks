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

internal val LocalCompletionDays = compositionLocalOf<() -> Set<LocalDate>> { { emptySet() } }

@Composable
internal fun ThemedDatePickerHost(
    completionDays: () -> Set<LocalDate> = LocalCompletionDays.current,
    content: @Composable () -> Unit
) {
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
        LocalCompletionDays provides completionDays,
        LocalThemedDatePicker provides openPicker,
        LocalDateRangePicker provides openRangePicker,
        content = content
    )
    request?.let { active ->
        key(active) {
            val dates = remember { DateDraft(active.initialDate, active.initialEndDate) }
            DateSelectionDialog(dates, rangeEnabled = active.onRangePicked != null,
                markedDays = active.markedDays, dismiss = { request = null },
                confirm = { start, end ->
                    request = null
                    active.onRangePicked?.invoke(start, end) ?: active.onPicked(start)
                })
        }
    }
}

private val DateDigits = DateTimeFormatter.ofPattern("ddMMuuuu")

internal class DateDraft(initial: LocalDate, initialEnd: LocalDate?) {
    var first by mutableStateOf(initial.format(DateDigits))
        private set
    var last by mutableStateOf(initialEnd?.takeUnless { it == initial }?.format(DateDigits).orEmpty())
        private set
    var month by mutableStateOf(YearMonth.from(initial))
    private var awaitingEnd = false

    val start get() = parse(first)
    val end get() = if (last.isEmpty()) start else parse(last)
    val valid get() = start?.let { a -> end?.let { it >= a } } == true

    private fun parse(digits: String) = if (digits.length == 8)
        parseDateEntry(formatDateDigits(digits))?.takeIf { it.year in 1..9999 } else null

    fun edit(input: String, isEnd: Boolean) {
        val digits = input.filter(Char::isDigit).take(8)
        if (isEnd) last = digits else first = digits
        parse(digits)?.let { month = YearMonth.from(it) }
        awaitingEnd = start != null && last.isEmpty()
    }

    fun pick(day: LocalDate, rangeEnabled: Boolean) {
        val anchor = start
        if (rangeEnabled && awaitingEnd && anchor != null) {
            first = minOf(anchor, day).format(DateDigits)
            last = maxOf(anchor, day).takeUnless { anchor == day }?.format(DateDigits).orEmpty()
            awaitingEnd = false
        } else {
            first = day.format(DateDigits)
            last = ""
            awaitingEnd = rangeEnabled
        }
        month = YearMonth.from(day)
    }
}

@Composable
internal fun DateSelectionDialog(
    dates: DateDraft,
    rangeEnabled: Boolean,
    markedDays: Set<LocalDate>,
    dismiss: () -> Unit,
    confirm: (LocalDate, LocalDate) -> Unit,
    canSave: Boolean = true,
    options: @Composable () -> Unit = {}
) {
    val start = dates.start
    val end = dates.end
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ThreadOverlaySurface(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 16.dp), 24.dp) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Caption(if (rangeEnabled) "SELECT A DAY OR RANGE" else "SELECT A DAY",
                    Modifier.padding(vertical = 8.dp), fontSize = 12.sp, lineHeight = 16.sp)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    val dialogFocus = androidx.compose.ui.platform.LocalFocusManager.current
                    SwipePages(dates.month,
                        neighbor = { step -> dates.month.plusYears(step.toLong()).takeIf { it.year in 1..9999 } },
                        onPage = { dates.month = it }, modifier = Modifier.fillMaxWidth(),
                        orientation = androidx.compose.foundation.gestures.Orientation.Vertical
                    ) { yearMonth, activeYear ->
                        SwipePages(yearMonth,
                            neighbor = { step -> yearMonth.plusMonths(step.toLong()).takeIf { it.year in 1..9999 } },
                            onPage = { dates.month = it }, modifier = Modifier.fillMaxWidth(), enabled = activeYear
                        ) { month, _ ->
                            Column {
                                ScheduleRangeCalendar(month, start, end, markedDays = markedDays,
                                    changeMonth = { dates.month = month.plusMonths(it) }) {
                                    dialogFocus.clearFocus()
                                    dates.pick(it, rangeEnabled)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (markedDays.isNotEmpty()) {
                            Box(Modifier.size(5.dp).background(Accent, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            BodyCaption("Completed tasks")
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Set today", Modifier.clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable {
                                dialogFocus.clearFocus()
                                dates.pick(LocalDate.now(), false)
                            }.padding(10.dp), color = Accent, fontSize = 14.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateInput(if (rangeEnabled) "START DATE" else "DATE", dates.first, Modifier.weight(1f),
                            start == null) { dates.edit(it, false) }
                        if (rangeEnabled) DateInput("END DATE", dates.last, Modifier.weight(1f),
                            dates.last.isNotEmpty() && !dates.valid) { dates.edit(it, true) }
                    }
                    if (!dates.valid) Text(
                        if (start != null && end != null) "End date must be on or after the start date."
                        else "Enter a valid date in DD/MM/YYYY format.", color = RailRed, fontSize = 12.sp)
                    options()
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ThreadTextButton(onClick = dismiss) { Text("Cancel", color = Ink) }
                    ThreadTextButton(primary = true, enabled = dates.valid && canSave, onClick = {
                        if (start != null && end != null) confirm(start, end)
                    }) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun DateInput(label: String, value: String, modifier: Modifier, invalid: Boolean, change: (String) -> Unit) {
    OutlinedTextField(value, change, modifier, singleLine = true, shape = RoundedCornerShape(HomeControlRadius),
        label = { Text(label, fontFamily = SecondaryFontFamily, fontSize = 11.sp) },
        placeholder = { Text("DD/MM/YYYY", color = Muted, fontSize = 12.sp) },
        visualTransformation = DateEntryVisualTransformation(),
        isError = invalid && value.length == 8,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            imeAction = androidx.compose.ui.text.input.ImeAction.Done),
        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = SecondaryFontFamily, fontSize = 14.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Ink, unfocusedTextColor = Ink, focusedBorderColor = Accent,
            unfocusedBorderColor = Muted, focusedLabelColor = Accent, unfocusedLabelColor = Muted,
            cursorColor = Accent, errorBorderColor = RailRed))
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
    start: LocalDate?,
    end: LocalDate?,
    markedDays: Set<LocalDate> = emptySet(),
    changeMonth: (Long) -> Unit,
    dateEnabled: (LocalDate) -> Boolean = { true },
    pick: (LocalDate) -> Unit
) {
    val dayDescription = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        ThreadIconButton(enabled = month > YearMonth.of(1, 1), onClick = { changeMonth(-1) }) {
            Icon(ModernIcons.ChevronLeft, "Previous month", tint = Ink)
        }
        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Ink)
        ThreadIconButton(enabled = month < YearMonth.of(9999, 12), onClick = { changeMonth(1) }) {
            Icon(ModernIcons.ChevronRight, "Next month", tint = Ink)
        }
    }
    Row(Modifier.fillMaxWidth()) {
        listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
            Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                Text(label, color = Muted, fontSize = 10.sp)
            }
        }
    }
    CalendarMonthGrid(month, fixedWeeks = 6) { day ->
        if (day == null) {
            Spacer(Modifier.weight(1f).height(40.dp))
        } else {
            val enabled = dateEnabled(day)
            val inRange = enabled && start != null && end != null && day in start..end
            val endpoint = enabled && (day == start || day == end)
            Box(Modifier.weight(1f).height(40.dp).clip(CircleShape)
                .appHapticClickable(enabled = enabled) { pick(day) }
                .semantics {
                    contentDescription = day.format(dayDescription)
                    selected = endpoint || inRange
                }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp).calendarSelection(endpoint, inRange), contentAlignment = Alignment.Center) {
                    Text(day.dayOfMonth.toString(), color = when {
                        !enabled -> Muted.copy(alpha = .45f)
                        endpoint -> DatePickerSelectionLabel
                        else -> Ink
                    }, fontSize = 14.sp)
                    if (day in markedDays) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                        .size(4.dp).background(if (endpoint) DatePickerSelectionLabel else Accent, CircleShape))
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
