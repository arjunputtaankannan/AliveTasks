package com.example.alivetasks.ui.home

import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalDensity
import com.example.alivetasks.data.model.*
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.*

@Composable
internal fun FocusDeck(
    item: TaskWithRelatedNames, timer: ThreadTimer, now: Long, estimate: Int?, layout: String,
    noteLabel: String, projectLabel: String, modifier: Modifier = Modifier,
    details: () -> Unit, openNotes: () -> Unit, openProject: () -> Unit,
    endFocus: () -> Unit, collapseFocus: (() -> Unit)?, back: () -> Unit
) {
    val circle = layout == "D1_D2"
    val active = timer.taskId == item.task.id
    var minutes by rememberSaveable(item.task.id) { mutableIntStateOf(energyMinutes(timer.energy)) }
    var custom by rememberSaveable(item.task.id) { mutableStateOf<String?>(null) }
    val left = if (active) timer.left(now) else minutes * 60_000L
    val elapsed = if (active) timer.elapsed(now) else 0L
    val paused = active && timer.deadline == 0L
    val status = when {
        item.task.status == "Done" -> "TASK COMPLETE"
        !active -> "SUGGESTED SESSION"
        elapsed > timer.duration -> "+${focusTime(elapsed - timer.duration)} OVERTIME"
        paused -> "${focusTime(elapsed)} ELAPSED · PAUSED"
        else -> "${focusTime(elapsed)} ELAPSED"
    }
    val selectEnergy: (String) -> Unit = { energy ->
        timer.selectEnergy(energy)
        minutes = energyMinutes(energy)
    }
    custom?.let { input ->
        val validMinutes = input.toIntOrNull()?.takeIf { it in 1..720 }
        ThreadAlertDialog(
            onDismissRequest = { custom = null },
            title = { Text("Custom focus time", color = Ink) },
            text = {
                OutlinedTextField(
                    input, { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text("Minutes (1–720)") }, singleLine = true,
                    shape = FocusControlShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(
                    enabled = validMinutes != null,
                    shape = FocusControlShape,
                    onClick = rememberAppHapticAction {
                        validMinutes?.let { minutes = it }
                        custom = null
                    }
                ) { Text("Apply", color = if (validMinutes != null) Ink else Muted) }
            },
            dismissButton = {
                TextButton(shape = FocusControlShape, onClick = rememberAppHapticAction { custom = null }) {
                    Text("Cancel", color = Ink)
                }
            },
            containerColor = Paper
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val preferredDialWidth = minOf(maxWidth, if (circle) 270.dp else 300.dp)
        val canFitPage = maxHeight >= 600.dp && LocalDensity.current.fontScale < 1.3f
        Column(
            if (canFitPage) Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                ThemedBackButton("← BACK", back)
                if (active && collapseFocus != null) {
                    ThreadIconCompact("Collapse Focus to picture-in-picture", Icons.Outlined.PictureInPictureAlt, collapseFocus)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FocusText(
                    if (active) "Stay with one thing." else "Find your focus.",
                    size = if (active) 33 else 37,
                    weight = FontWeight.Medium
                )
                FocusText(
                    if (active) "Your place is saved if you step away." else "How much attention can you give?",
                    size = 14, color = Muted
                )
            }
            val dialModifier = Modifier.fillMaxWidth().then(
                if (canFitPage) Modifier.weight(1f)
                else Modifier.height(if (circle) preferredDialWidth else preferredDialWidth * (220f / 300f))
            )
            BoxWithConstraints(dialModifier, contentAlignment = Alignment.Center) {
                val plannedMinutes = if (active) (timer.duration / 60_000L).toInt() else minutes
                val progress = if (active && timer.duration > 0L) {
                    (elapsed.toFloat() / timer.duration).coerceIn(0f, 1f)
                } else null
                val dialWidth = minOf(preferredDialWidth, if (circle) maxHeight else maxHeight * (300f / 220f))
                if (maxHeight >= 104.dp) {
                    FocusDial(circle, progress, timer.energy, plannedMinutes, focusTime(left + 999), status, dialWidth)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FocusText(focusTime(left + 999), 32, weight = FontWeight.Medium)
                        Caption(status)
                    }
                }
            }
            if (!active) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusPresets(timer.energy, selectEnergy)
                    FocusDuration(minutes) { custom = minutes.toString() }
                    HorizontalDivider(thickness = with(LocalDensity.current) { 1.toDp() }, color = compactListDividerColor())
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clip(FocusControlShape).appHapticClickable(role = Role.Button, onClick = details)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FocusText("YOUR TASK ↗", 11, Accent)
                    FocusText(item.task.taskName, 28, weight = FontWeight.Medium, maxLines = if (canFitPage) 2 else Int.MAX_VALUE)
                    item.task.scheduleDateTimeLabel(LocalUse24HourTime.current)?.let { schedule ->
                        FocusText(schedule, 13, Muted)
                    }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusSecondary(noteLabel, Modifier.weight(1f).fillMaxHeight(), opensScreen = true,
                        icon = ModernIcons.RoundedNote, action = openNotes)
                    FocusSecondary(projectLabel, Modifier.weight(1f).fillMaxHeight(), opensScreen = true,
                        icon = ModernIcons.RoundedFolder, action = openProject)
                }
                estimate?.let { target ->
                    val spent = timer.focusedMillis(item.task.id, now)
                    if (spent > 0) {
                        val difference = target * 60_000L - spent
                        val delta = (abs(difference) + 59_999L) / 60_000L
                        val summary = if (difference < 0) "$delta min over estimate" else "$delta min remaining"
                        FocusText("$target min estimate · $summary", 12, Muted)
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    item.task.status == "Done" -> FocusSecondary("Open completed task", icon = ModernIcons.RoundedTasks, action = details)
                    active -> {
                        FocusPrimary(if (paused) "Resume session" else "Pause session",
                            if (paused) ModernIcons.FocusPlay else ModernIcons.FocusPause) {
                            if (paused) timer.resume() else timer.pause()
                        }
                        FocusText(
                            if (circle) "Your timer continues if you leave this screen.\nFinishing focus does not mark the task done."
                            else "${timer.duration / 60_000L}-minute session · ${timer.energy} energy\nTask completion remains a separate choice.",
                            12, Muted
                        )
                        FocusSecondary(
                            label = "End session",
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            icon = ModernIcons.FocusStop,
                            action = endFocus
                        )
                    }
                    timer.taskId == null -> {
                        FocusPrimary("Start focus", ModernIcons.FocusPlay) {
                            timer.start(item.task.id, minutes, timer.energy)
                        }
                        FocusText(
                            if (circle) "One task at a time. Completion stays your choice."
                            else "Energy suggests a duration. Your task and daily budget stay the same.",
                            12, Muted
                        )
                    }
                    else -> {
                        FocusText("Another task has the active session.", 13, Muted)
                        FocusSecondary("End current session", icon = ModernIcons.FocusStop, action = endFocus)
                    }
                }
            }
        }
    }
}

internal data class FocusTimeReview(val measured: Long, val previous: Long, val planned: Long, val after: (Long) -> Unit)

@Composable
internal fun FocusTimeReviewDialog(review: FocusTimeReview, dismiss: () -> Unit, save: (Long) -> Unit) {
    val recordedMinutes = roundedFocusMinutes(review.measured)
    var input by rememberSaveable(review.measured) { mutableStateOf(recordedMinutes.toString()) }
    val minutes = input.toIntOrNull()?.takeIf { it in 1..maxOf(1440, recordedMinutes) }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Confirm focus time") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val planned = review.planned.takeIf { it > 0L }?.let { "${roundedFocusMinutes(it)} min planned · " }.orEmpty()
                BodyCaption("${planned}${focusTime(review.measured)} focused. Adjust the time if needed.")
                if (review.previous > 0) BodyCaption("${focusTime(review.previous)} already recorded from earlier sessions.")
                OutlinedTextField(input, { input = it.filter(Char::isDigit).take(7) },
                    label = { Text("Minutes for this session") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(enabled = minutes != null, onClick = rememberAppHapticAction {
                minutes?.let { save(if (it == recordedMinutes) review.measured else it * 60_000L) }
            }) { Text("Record time") }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } }
    )
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
private fun FocusText(
    value: String, size: Int, color: Color = Ink, weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val family = if (android.os.Build.VERSION.SDK_INT >= 26) remember(weight) {
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font(
                resId = com.example.alivetasks.R.font.manrope_variable,
                weight = weight,
                variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                    androidx.compose.ui.text.font.FontVariation.weight(weight.weight)
                )
            )
        )
    } else ManropeFamily
    Text(value, modifier, color = color, fontFamily = family, fontWeight = weight,
        fontSize = size.sp, lineHeight = (size * 1.25f).sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun FocusPrimary(label: String, icon: ImageVector, action: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(FocusControlShape)
            .builtInGlassButtonFace(FocusControlRadius, FocusControlShape)
            .appHapticClickable(role = Role.Button, onClick = action),
        color = glassAwareButtonContainerColor(ActionFill), shape = FocusControlShape
    ) {
        Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = ActionLabel, modifier = Modifier.size(16.dp))
                FocusText(label, 14, ActionLabel, FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FocusSecondary(
    label: String,
    modifier: Modifier = Modifier,
    opensScreen: Boolean = false,
    icon: ImageVector? = null,
    action: () -> Unit
) {
    ThreadGlassPanel(
        FocusControlRadius,
        modifier = modifier.heightIn(min = 48.dp).clip(FocusControlShape)
            .appHapticClickable(role = Role.Button, onClick = action),
        horizontalEdgeHighlights = true
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                icon?.let { Icon(it, null, tint = Ink, modifier = Modifier.size(16.dp)) }
                FocusText(label, 13, modifier = Modifier.weight(1f, fill = false), maxLines = if (opensScreen) 2 else Int.MAX_VALUE)
                if (opensScreen) {
                    Icon(Icons.Outlined.ArrowOutward, null, tint = Ink, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun FocusDial(
    circle: Boolean, progress: Float?, energy: String, plannedMinutes: Int,
    time: String, status: String, width: Dp
) {
    val accent = Accent
    val faint = Muted.copy(alpha = .30f)
    val spent = if (LocalDarkAppearance.current) Color(0xff84909d) else Color(0xff8b97a3)
    val marker = Ink
    val markerOutline = Paper
    val light = focusEnergyColor("Light")
    val deep = focusEnergyColor("Deep")
    val selectedDot = when (energy) { "Light" -> 6; "Deep" -> 24; else -> 12 }
    val selectedCount = selectedDot + 1
    val lightDots = if (plannedMinutes <= 10) selectedCount else {
        (selectedCount * 10f / plannedMinutes).roundToInt()
            .coerceIn(1, selectedCount - if (plannedMinutes > 20) 2 else 1)
    }
    val lightAndSteadyDots = if (plannedMinutes <= 20) selectedCount else {
        (selectedCount * 20f / plannedMinutes).roundToInt().coerceIn(lightDots + 1, selectedCount - 1)
    }
    val minutes = plannedMinutes.coerceAtLeast(1)
    val bands = listOf(
        minOf(minutes, 10) to light,
        (minutes - 10).coerceIn(0, 10) to accent,
        (minutes - 20).coerceAtLeast(0) to deep
    )
    val elapsedMinutes = (progress ?: 0f) * minutes
    var elapsedArcDots = 0f
    val arcColors = if (circle) emptyList() else buildList {
        val dotCounts = listOf(lightDots, lightAndSteadyDots - lightDots, selectedCount - lightAndSteadyDots)
        var bandStart = 0
        bands.forEachIndexed { index, (bandMinutes, color) ->
            val count = dotCounts[index]
            if (count > 0) {
                val elapsedDots = ((elapsedMinutes - bandStart) / bandMinutes).coerceIn(0f, 1f) * count
                elapsedArcDots += elapsedDots
                repeat(count) { dot ->
                    add(lerp(color, spent, (elapsedDots - dot).coerceIn(0f, 1f)))
                }
            }
            bandStart += bandMinutes
        }
    }
    // Match the coordinates in the design export and scale the whole dial on narrower displays.
    val scale = width.value / if (circle) 270f else 300f
    Box(Modifier.width(width).height(if (circle) width else (220 * scale).dp)) {
        Canvas(Modifier.matchParentSize()) {
            if (circle) {
                val stroke = Stroke(2.5.dp.toPx())
                var bandStart = 0
                var pointer: Offset? = null
                bands.forEachIndexed { index, (duration, color) ->
                    if (duration == 0) return@forEachIndexed
                    val radius = size.width * (192f + 34f * index) / 540f
                    val bandEnd = bandStart + duration
                    val fraction = ((elapsedMinutes - bandStart) / duration).coerceIn(0f, 1f)
                    if (fraction == 0f) {
                        drawCircle(color, radius, style = stroke)
                    } else if (fraction < 1f) {
                        drawArc(
                            color = color, startAngle = -90f + 360f * fraction,
                            sweepAngle = 360f * (1f - fraction), useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f), style = stroke
                        )
                    }
                    if (progress != null && elapsedMinutes >= bandStart && elapsedMinutes < bandEnd) {
                        val angle = -Math.PI / 2 + 2 * Math.PI * fraction
                        pointer = Offset(
                            center.x + radius * cos(angle).toFloat(),
                            center.y + radius * sin(angle).toFloat()
                        )
                    }
                    bandStart = bandEnd
                }
                pointer?.let { position ->
                    drawCircle(markerOutline, 6.dp.toPx(), position)
                    drawCircle(marker, 4.5.dp.toPx(), position)
                }
            } else {
                val unit = size.width / 300f
                for (dot in 0..24) {
                    val angle = Math.PI * (1 + dot / 24.0)
                    drawCircle(
                        arcColors.getOrElse(dot) { faint },
                        (if (progress == null && dot == selectedDot) 5.5f else 2.5f) * unit,
                        Offset((150f + 124f * cos(angle).toFloat()) * unit, (143f + 124f * sin(angle).toFloat()) * unit)
                    )
                }
                if (progress != null) {
                    // The lead dot tracks the same transition as the fading dots.
                    val positionIndex = (elapsedArcDots - .5f).coerceIn(0f, selectedDot.toFloat())
                    val angle = Math.PI * (1 + positionIndex / 24.0)
                    val position = Offset(
                        (150f + 124f * cos(angle).toFloat()) * unit,
                        (143f + 124f * sin(angle).toFloat()) * unit
                    )
                    drawCircle(markerOutline, 7f * unit, position)
                    drawCircle(marker, 5f * unit, position)
                }
            }
        }
        Column(
            if (circle) Modifier.align(Alignment.Center) else Modifier.align(Alignment.TopCenter).padding(top = (83 * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!circle) {
                val energyColor = focusEnergyColor(energy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(focusEnergyIcon(energy), contentDescription = null, tint = energyColor, modifier = Modifier.size(13.dp))
                    FocusText(energy.uppercase(), 10, energyColor)
                }
            }
            FocusText(time, (46 * scale.coerceAtLeast(.64f)).roundToInt(), weight = FontWeight.Medium)
            Text(status, color = Muted, fontFamily = PlexMonoFamily, fontSize = 9.sp)
        }
        if (!circle) {
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = (14 * scale).dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("LIGHT", color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp)
                Text("DEEP", color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp)
            }
        }
    }
}

private fun focusTime(millis: Long): String = "%02d:%02d".format(millis / 60_000L, millis / 1000L % 60L)
private fun energyMinutes(value: String) = when (value) { "Light" -> 10; "Deep" -> 45; else -> 20 }

private fun focusEnergyIcon(energy: String) = when (energy) {
    "Light" -> Icons.Outlined.Eco
    "Deep" -> ModernIcons.RoundedFlame
    else -> Icons.Outlined.Waves
}

@Composable
private fun FocusPresets(selected: String, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Light", "Steady", "Deep").forEach { label ->
            val isSelected = selected == label
            val energyColor = focusEnergyColor(label)
            val usePresetTint = useBuiltInGlassButtons
            val selectedTint = if (usePresetTint) ActionLabel else OnFilled
            Surface(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(FocusControlShape)
                    .builtInGlassButtonFace(FocusControlRadius, FocusControlShape, emphasized = isSelected)
                    .semantics { this.selected = isSelected }
                    .appHapticClickable(role = Role.Button) { choose(label) },
                color = glassAwareButtonContainerColor(if (isSelected) energyColor else Tile), shape = FocusControlShape
            ) {
                Row(
                    Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(focusEnergyIcon(label), contentDescription = null,
                        tint = if (isSelected) selectedTint else energyColor, modifier = Modifier.size(15.dp))
                    FocusText(label, 12,
                        if (isSelected) selectedTint else Ink)
                }
            }
        }
    }
}

@Composable
private fun FocusDuration(minutes: Int, edit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FocusText("Session duration",
            12, Muted, modifier = Modifier.weight(1f))
        ThreadGlassPanel(
            FocusControlRadius,
            modifier = Modifier.heightIn(min = 48.dp).clip(FocusControlShape)
                .appHapticClickable(onClickLabel = "Custom focus minutes", role = Role.Button, onClick = edit),
            horizontalEdgeHighlights = true
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusText("$minutes min", 13, Ink)
                Icon(ModernIcons.ChevronDown, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
            }
        }
    }
}
