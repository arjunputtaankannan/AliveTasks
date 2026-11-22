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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.TaskWithRelatedNames

internal val Paper = Color(0xffeaeef7)
internal val Ink = Color(0xff192e43)
internal val Accent = Color(0xff455ab3)
internal val Muted = Color(0xff526373)
internal val Tile = Color(0xffdce4ef)

@Composable
internal fun Caption(value: String) = Text(value, color = Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)

@Composable
internal fun Heading(value: String) = Text(value, color = Ink, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-1).sp)

@Composable
internal fun Command(label: String, primary: Boolean = false, action: () -> Unit) {
    Surface(onClick = action, color = if (primary) Ink else Tile, shape = RoundedCornerShape(8.dp)) {
        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (primary) Color.White else Ink, fontSize = 14.sp)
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
        Text(title, fontSize = 19.sp, color = Ink)
        if (detail.isNotBlank()) Caption(detail)
    }
    HorizontalDivider(color = Tile)
}

@Composable
internal fun ThreadRow(item: TaskWithRelatedNames, estimate: Int?, essential: Boolean, noteCount: Int, notes: () -> Unit, open: () -> Unit,
                      project: () -> Unit, focus: () -> Unit, toggle: () -> Unit) {
    val task = item.task
    val done = task.status == "Done"
    val tint = remember(item.projectColor) {
        runCatching { Color(android.graphics.Color.parseColor(item.projectColor)) }.getOrDefault(Accent)
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(18.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Spacer(Modifier.width(2.dp).fillMaxHeight().background(tint))
            Spacer(Modifier.size(12.dp).background(Paper, CircleShape).border(3.dp, tint, CircleShape))
        }
        Column(Modifier.padding(start = 10.dp, bottom = 17.dp).weight(1f)) {
            Text(listOfNotNull(if (essential) "ESSENTIAL" else null, task.startTime ?: "ANYTIME", item.projectName ?: "Personal").joinToString("  ·  "),
                Modifier.clickable(enabled = task.projectId != null, onClick = project).padding(vertical = 5.dp),
                color = Muted, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            Text(task.taskName, Modifier.clickable(onClick = open).padding(vertical = 4.dp),
                color = if (done) Muted else Ink, fontSize = if (essential) 27.sp else 22.sp, lineHeight = 28.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Caption(estimate?.let { "$it min" } ?: "Estimate needed")
                    if (noteCount > 0) Text(if (noteCount == 1) "1 note ↗" else "$noteCount notes ↗",
                        Modifier.clickable(onClick = notes).padding(vertical = 4.dp), color = Accent, fontSize = 13.sp)
                }
                if (!done) TextButton(onClick = focus) { Text("▷ Focus", color = Accent) }
                ThreadIcon(if (done) "Reopen ${task.taskName}" else "Complete ${task.taskName}",
                    if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, toggle)
            }
        }
    }
}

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
    allocations: List<Pair<Int, Color>> = emptyList()
) {
    val slots = ((maxOf(plannedMinutes, capacityMinutes) + 4) / 5).coerceIn(1, 72)
    val allocationEnds = allocations.runningFold(0) { total, allocation -> total + allocation.first }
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
                    allocations.getOrNull(allocationIndex)?.second ?: Accent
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
internal fun ThreadTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Accent, onSurface = Ink,
        surface = Paper, background = Paper, onBackground = Ink, outline = Muted)) {
        CompositionLocalProvider(LocalContentColor provides Ink, content = content)
    }
}
