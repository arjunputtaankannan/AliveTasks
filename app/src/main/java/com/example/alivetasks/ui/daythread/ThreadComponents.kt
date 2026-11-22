package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.R

internal val Paper = Color(0xffeaeef7)
internal val Ink = Color(0xff192e43)
internal val Accent = Color(0xff455ab3)
internal val Muted = Color(0xff526373)
internal val Tile = Color(0xffdce4ef)
private val RailRed = Color(0xffa64d3f)
private val RailPlum = Color(0xff70658b)
internal val ManropeFamily = FontFamily(
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W200),
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W300),
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W400),
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W500),
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W600),
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W700),
    androidx.compose.ui.text.font.Font(R.font.manrope_variable, FontWeight.W800)
)
internal val PlexMonoFamily = FontFamily(androidx.compose.ui.text.font.Font(R.font.ibm_plex_mono_regular))

private fun taskRailColor(item: TaskWithRelatedNames): Color {
    val projectColor = item.projectColor?.let { value ->
        runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrNull()
    }
    return projectColor ?: when {
        item.task.projectId == null -> RailPlum
        item.task.priority.equals("high", ignoreCase = true) -> RailRed
        item.task.priority.equals("low", ignoreCase = true) -> RailPlum
        else -> Accent
    }
}

@Composable
internal fun Caption(value: String, modifier: Modifier = Modifier) = Text(value, modifier = modifier, color = Muted, fontSize = 10.sp, lineHeight = 14.sp, fontFamily = PlexMonoFamily)

@Composable
internal fun BodyCaption(value: String, modifier: Modifier = Modifier) = Text(
    value, modifier = modifier, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp, lineHeight = 16.sp
)

@Composable
internal fun Heading(value: String) = Text(value, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-1).sp)

@Composable
internal fun Command(label: String, primary: Boolean = false, action: () -> Unit) {
    Surface(onClick = action, color = if (primary) Ink else Tile, shape = RoundedCornerShape(8.dp)) {
        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (primary) Color.White else Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun CommandStrip(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
internal fun Record(title: String, detail: String, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = open).padding(vertical = 12.dp)) {
        Text(title, fontSize = 19.sp, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium)
        if (detail.isNotBlank()) Caption(detail)
    }
    HorizontalDivider(color = Tile)
}

@Composable
internal fun ThreadRow(
    item: TaskWithRelatedNames,
    estimate: Int?,
    noteCount: Int,
    notes: () -> Unit,
    open: () -> Unit,
    project: () -> Unit,
    focus: () -> Unit,
    toggle: () -> Unit,
    reorderLabel: String? = null,
    reorder: () -> Unit = {},
    timeLabel: String = item.task.startTime ?: "ANYTIME",
    drawRail: Boolean = true
) {
    val tint = remember(item.projectColor, item.task.projectId, item.task.priority) { taskRailColor(item) }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        if (drawRail) {
            Box(Modifier.width(20.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Canvas(Modifier.fillMaxSize()) {
                    val x = center.x
                    drawLine(tint, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 3.dp.toPx())
                }
                Spacer(Modifier.size(16.dp).background(Paper, CircleShape).border(4.dp, tint, CircleShape))
            }
        }
    TaskRowContent(item, estimate, noteCount, notes, open, project, focus, toggle,
            reorderLabel, reorder, timeLabel, Modifier.padding(start = if (drawRail) 8.dp else 0.dp, bottom = 17.dp).weight(1f))
    }
}

@Composable
internal fun TaskRowContent(
    item: TaskWithRelatedNames,
    estimate: Int?,
    noteCount: Int,
    notes: () -> Unit,
    open: () -> Unit,
    project: () -> Unit,
    focus: () -> Unit,
    toggle: () -> Unit,
    reorderLabel: String? = null,
    reorder: () -> Unit = {},
    timeLabel: String = item.task.startTime ?: "ANYTIME",
    modifier: Modifier = Modifier
) {
    val task = item.task
    val done = task.status == "Done"
    val tint = remember(item.projectColor, item.task.projectId, item.task.priority) { taskRailColor(item) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(timeLabel, color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.width(7.dp))
            Text(item.projectName?.uppercase() ?: "PERSONAL",
                Modifier.weight(1f).clickable(enabled = task.projectId != null, onClick = project),
                color = tint, fontFamily = PlexMonoFamily, fontSize = 10.sp, maxLines = 1)
            if (reorderLabel != null) {
                TextButton(onClick = reorder, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) {
                    Text(reorderLabel, color = Accent, fontFamily = PlexMonoFamily, fontSize = 13.sp)
                }
            }
        }
        Text(task.taskName, Modifier.fillMaxWidth().clickable(onClick = open).padding(vertical = 3.dp),
            color = if (done) Muted else Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
            fontSize = 19.sp, lineHeight = 23.sp, softWrap = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(buildString {
                append(estimate?.let { "$it min" } ?: "Estimate needed")
                if (noteCount > 0) append(" · $noteCount note${if (noteCount == 1) "" else "s"} ↗")
            }, Modifier.weight(1f).clickable(onClick = notes), color = Muted, fontFamily = ManropeFamily,
                fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (!done) TextButton(onClick = focus, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) {
                Text("▷ Focus", color = Accent, fontFamily = PlexMonoFamily, fontSize = 10.sp)
            }
            ThreadIcon(if (done) "Reopen ${task.taskName}" else "Complete ${task.taskName}",
                if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, toggle)
        }
    }
}

internal data class BudgetAllocation(val minutes: Int, val color: Color, val focusedMinutes: Int = 0)

@Composable
internal fun Meter(done: Int, total: Int) {
    val progress = if (total == 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    val fraction by androidx.compose.animation.core.animateFloatAsState(progress, label = "Day progress")
    Box(Modifier.fillMaxWidth().height(5.dp).background(Tile)) {
        Spacer(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Accent))
    }
}

@Composable
internal fun CapacityStrip(
    plannedMinutes: Int,
    capacityMinutes: Int,
    allocations: List<BudgetAllocation> = emptyList()
) {
    val slots = ((maxOf(plannedMinutes, capacityMinutes) + 4) / 5).coerceIn(1, 72)
    val allocationEnds = allocations.runningFold(0) { total, allocation -> total + allocation.minutes }
    val overCapacity = MaterialTheme.colorScheme.error
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val gap = 2.dp.toPx()
        val width = (size.width - gap * (slots - 1)) / slots
        repeat(slots) { index ->
            val start = index * 5
            val color = when {
                start >= capacityMinutes && start < plannedMinutes -> overCapacity
                start < plannedMinutes && allocations.isNotEmpty() -> {
                    val allocationIndex = allocationEnds.indexOfFirst { start < it }.coerceAtLeast(1) - 1
                    allocations.getOrNull(allocationIndex)?.let { allocation ->
                        val allocationStart = allocationEnds.getOrNull(allocationIndex) ?: 0
                        if (start < allocationStart + allocation.focusedMinutes) allocation.color
                        else allocation.color.copy(alpha = .34f)
                    } ?: Accent
                }
                start < plannedMinutes -> Accent
                else -> Tile
            }
            val left = index * (width + gap)
            drawRect(color, androidx.compose.ui.geometry.Offset(left, 0f), androidx.compose.ui.geometry.Size(width, size.height))
        }
        if (capacityMinutes > 0 && capacityMinutes < maxOf(plannedMinutes, capacityMinutes)) {
            val boundary = (capacityMinutes / 5).coerceIn(0, slots)
            val x = boundary * (width + gap) - gap / 2
            drawRect(overCapacity, androidx.compose.ui.geometry.Offset(x.coerceAtLeast(0f), 0f),
                androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height))
        }
    }
}

@Composable
internal fun DayProgress(done: Int, total: Int) {
    if (total !in 1..24) Meter(done, total)
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { index ->
            Spacer(Modifier.weight(1f).height(5.dp).background(if (index < done) Accent else Tile, CircleShape))
        }
    }
}

@Composable
internal fun ThreadIcon(label: String, icon: ImageVector, action: () -> Unit) {
    IconButton(onClick = action) { Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(20.dp)) }
}

@Composable
internal fun ThreadIconCompact(label: String, icon: ImageVector, action: () -> Unit) {
    Box(
        Modifier.size(28.dp).clickable(onClick = action),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun ThreadTheme(content: @Composable () -> Unit) {
    val defaults = Typography()
    val typography = defaults.copy(
        displayLarge = defaults.displayLarge.copy(fontFamily = ManropeFamily),
        displayMedium = defaults.displayMedium.copy(fontFamily = ManropeFamily),
        displaySmall = defaults.displaySmall.copy(fontFamily = ManropeFamily),
        headlineLarge = defaults.headlineLarge.copy(fontFamily = ManropeFamily),
        headlineMedium = defaults.headlineMedium.copy(fontFamily = ManropeFamily),
        headlineSmall = defaults.headlineSmall.copy(fontFamily = ManropeFamily),
        titleLarge = defaults.titleLarge.copy(fontFamily = ManropeFamily),
        titleMedium = defaults.titleMedium.copy(fontFamily = ManropeFamily),
        titleSmall = defaults.titleSmall.copy(fontFamily = ManropeFamily),
        bodyLarge = defaults.bodyLarge.copy(fontFamily = ManropeFamily),
        bodyMedium = defaults.bodyMedium.copy(fontFamily = ManropeFamily),
        bodySmall = defaults.bodySmall.copy(fontFamily = ManropeFamily),
        labelLarge = defaults.labelLarge.copy(fontFamily = ManropeFamily),
        labelMedium = defaults.labelMedium.copy(fontFamily = ManropeFamily),
        labelSmall = defaults.labelSmall.copy(fontFamily = ManropeFamily)
    )
    MaterialTheme(colorScheme = lightColorScheme(primary = Accent, onSurface = Ink,
        surface = Paper, background = Paper, onBackground = Ink, outline = Muted), typography = typography) {
        CompositionLocalProvider(
            LocalContentColor provides Ink,
            LocalTextStyle provides TextStyle(fontFamily = ManropeFamily, color = Ink, fontSize = 14.sp),
            content = content
        )
    }
}
