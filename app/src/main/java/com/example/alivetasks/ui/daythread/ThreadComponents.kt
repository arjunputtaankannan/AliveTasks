package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.R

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

@Composable
internal fun taskRailColor(item: TaskWithRelatedNames): Color {
    val projectColor = item.projectColor?.let { value ->
        runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrNull()
    }
    return projectColor ?: when {
        item.task.projectId == null -> RailPlum
        item.task.priority.equals("high", ignoreCase = true) -> RailRed
        item.task.priority.equals("low", ignoreCase = true) -> RailPlum
        else -> DefaultProjectColor
    }
}

@Composable
internal fun Caption(value: String, modifier: Modifier = Modifier) = Text(value, modifier = modifier, color = Muted, fontSize = 10.sp, lineHeight = 14.sp, fontFamily = PlexMonoFamily)

@Composable
internal fun BodyCaption(value: String, modifier: Modifier = Modifier) = Text(
    value, modifier = modifier, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp, lineHeight = 16.sp
)

@Composable
internal fun Heading(
    value: String,
    maxLines: Int = Int.MAX_VALUE,
    overflow: androidx.compose.ui.text.style.TextOverflow = androidx.compose.ui.text.style.TextOverflow.Clip
) = Text(
    value, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
    fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-1).sp,
    maxLines = maxLines, overflow = overflow
)

@Composable
internal fun ThemedBackButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val radius = 12.dp
    val shape = RoundedCornerShape(radius)
    val background = if (LocalHomeGlass.current) {
        Modifier.clip(shape).dayHomeGlass(radius, Tile, balanceReflection = true)
    } else {
        Modifier.clip(shape).background(Tile)
    }
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .appHapticClickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(background.heightIn(min = 32.dp).padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center) {
            Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
internal fun DayThreadHeading(value: String) = Text(
    value, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
    fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-1).sp
)

@Composable
internal fun Command(label: String, primary: Boolean = false, action: () -> Unit) {
    Surface(
        modifier = Modifier.appHapticClickable(onClick = action),
        color = if (primary) ActionFill else Tile, shape = RoundedCornerShape(8.dp)
    ) {
        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (primary) ActionLabel else Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun CommandStrip(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

@Composable
internal fun Record(title: String, detail: String, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().appHapticClickable(onClick = open).padding(vertical = 8.dp)) {
        Text(title, fontSize = 19.sp, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium)
        if (detail.isNotBlank()) Caption(detail)
    }
    HorizontalDivider(color = Tile)
}

@Composable
internal fun DoneTrailEntry(time: String?, title: String, context: String, open: () -> Unit, undo: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(18.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            val accentColor = Accent
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    accentColor,
                    androidx.compose.ui.geometry.Offset(center.x, 0f),
                    androidx.compose.ui.geometry.Offset(center.x, size.height),
                    2.dp.toPx()
                )
            }
            Spacer(Modifier.size(12.dp).background(Paper, CircleShape).border(3.dp, Accent, CircleShape))
        }
        Column(
            Modifier.weight(1f).padding(start = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Caption(time?.let { "$it · COMPLETED" } ?: "COMPLETED")
            Text(
                title, Modifier.fillMaxWidth().appHapticClickable(onClick = open),
                color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                fontSize = 22.sp, lineHeight = 28.sp
            )
            Text(context, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp, lineHeight = 16.sp)
            Text(
                "Undo completion ↶", Modifier.appHapticClickable(onClick = undo).padding(vertical = 4.dp),
                color = Accent, fontFamily = ManropeFamily, fontSize = 12.sp
            )
        }
    }
}

@Composable
internal fun RailCompletionMark(dotCenterY: androidx.compose.ui.unit.Dp) {
    val ink = Ink
    Canvas(Modifier.fillMaxWidth().height(20.dp).offset(y = dotCenterY - 10.dp)) {
        val mark = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - 3.dp.toPx(), center.y - 1.dp.toPx())
            lineTo(center.x, center.y + 2.dp.toPx())
            lineTo(center.x + 8.dp.toPx(), center.y - 5.dp.toPx())
        }
        drawPath(mark, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        ))
    }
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
    reorder: ((Int) -> Unit)? = null,
    timeLabel: String = parseThreadTime(item.task.startTime)?.formatThreadTime(LocalUse24HourTime.current) ?: "ANYTIME",
    drawRail: Boolean = true,
    railStartsAtDot: Boolean = false,
    focusElapsed: String? = null,
    focusControl: (() -> Unit)? = null,
    focusPaused: Boolean = false,
    pastDone: Boolean? = null,
    titleAction: (@Composable () -> Unit)? = null,
    listLayout: Boolean = false
) {
    val tint = taskRailColor(item)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        if (drawRail) {
            Box(Modifier.width(20.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Canvas(Modifier.fillMaxSize()) {
                    val x = center.x
                    val startY = if (railStartsAtDot) TaskMetadataHeight.toPx() / 2 else 0f
                    drawLine(tint, androidx.compose.ui.geometry.Offset(x, startY), androidx.compose.ui.geometry.Offset(x, size.height), 2.dp.toPx())
                }
                Spacer(Modifier.padding(top = (TaskMetadataHeight - 16.dp) / 2).size(16.dp).background(Paper, CircleShape).border(4.dp, tint, CircleShape))
                if (pastDone == true) RailCompletionMark(dotCenterY = TaskMetadataHeight / 2)
            }
        }
    val taskPanel = if (LocalHomeGlass.current) {
        Modifier.padding(bottom = 4.dp).dayHomeGlass(14.dp, Tile).padding(8.dp)
    } else Modifier
    TaskRowContent(item, estimate, noteCount, notes, open, project, focus, toggle,
            reorder, timeLabel, Modifier.padding(start = if (drawRail) 12.dp else 0.dp, bottom = if (drawRail || titleAction == null) 17.dp else 2.dp).weight(1f).then(taskPanel),
            focusElapsed, focusControl, focusPaused, pastDone, titleAction, listLayout)
    }
}

internal val TaskActionHeight = 26.dp
internal val TaskMetadataHeight = TaskActionHeight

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
    reorder: ((Int) -> Unit)? = null,
    timeLabel: String = parseThreadTime(item.task.startTime)?.formatThreadTime(LocalUse24HourTime.current) ?: "ANYTIME",
    modifier: Modifier = Modifier,
    focusElapsed: String? = null,
    focusControl: (() -> Unit)? = null,
    focusPaused: Boolean = false,
    pastDone: Boolean? = null,
    titleAction: (@Composable () -> Unit)? = null,
    listLayout: Boolean = false
) {
    val task = item.task
    val done = pastDone ?: (task.status == "Done")
    val tint = taskRailColor(item)
    Column(modifier) {
        Row(Modifier.heightIn(min = TaskMetadataHeight), verticalAlignment = Alignment.CenterVertically) {
            if ((!listLayout && timeLabel.isNotBlank()) || focusElapsed != null) {
                Text(
                    if (focusElapsed != null) "IN PROGRESS · ${focusElapsed.substringBefore(" elapsed")}" else timeLabel,
                    Modifier.widthIn(max = if (titleAction == null) 128.dp else 88.dp), color = Muted, fontFamily = PlexMonoFamily,
                    fontSize = 10.sp, maxLines = 1, softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(item.projectName?.uppercase() ?: "PERSONAL",
                    Modifier.weight(1f, fill = false).appHapticClickable(enabled = task.projectId != null, onClick = project),
                    color = if (LocalHomeGlass.current) Ink else tint, fontFamily = PlexMonoFamily, fontSize = 10.sp, maxLines = 1,
                    softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (task.projectId != null && item.projectName != null) {
                    Text("↗", Modifier.appHapticClickable(onClick = project).padding(start = 2.dp),
                        color = if (LocalHomeGlass.current) Ink else tint, fontFamily = PlexMonoFamily, fontSize = 10.sp, maxLines = 1)
                }
            }
            if (reorder != null) {
                val latestReorder = rememberUpdatedState(reorder)
                val dragDistance = remember(task.id) { mutableFloatStateOf(0f) }
                val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
                Box(
                    Modifier.width(44.dp).height(20.dp).draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            var remaining = dragDistance.floatValue + delta
                            while (remaining >= thresholdPx) {
                                latestReorder.value(1)
                                remaining -= thresholdPx
                            }
                            while (remaining <= -thresholdPx) {
                                latestReorder.value(-1)
                                remaining += thresholdPx
                            }
                            dragDistance.floatValue = remaining
                        },
                        onDragStopped = { dragDistance.floatValue = 0f }
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.DragIndicator, contentDescription = "Reorder task", tint = Accent, modifier = Modifier.size(20.dp).rotate(90f))
                }
            }
            if (titleAction != null && !listLayout) {
                Spacer(Modifier.width(4.dp))
                titleAction()
            }
        }
        ItemIconTitle(task.emoji, Modifier.fillMaxWidth().appHapticClickable(onClick = open)) {
            Text(task.taskName, color = if (done) Muted else Ink, fontFamily = ManropeFamily,
                fontWeight = if (LocalHomeGlass.current) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 24.sp, lineHeight = 28.sp, softWrap = true)
        }
        if (listLayout) {
            Spacer(Modifier.height(4.dp))
            if (titleAction != null) titleAction()
            else Text(
                taskScheduleLabel(task, estimate), color = Muted, fontFamily = PlexMonoFamily, fontSize = 11.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(buildString {
                if (!listLayout && titleAction == null && pastDone == null) {
                    append(estimate?.let { "$it min" } ?: "Estimate needed")
                    append(" · ")
                }
                append(if (noteCount > 0) "$noteCount note${if (noteCount == 1) "" else "s"} ↗" else "Add a note ↗")
            }, Modifier.weight(1f).appHapticClickable(onClick = notes)
                .heightIn(min = if (listLayout) LibraryButtonHeight else 0.dp).wrapContentHeight(), color = if (LocalHomeGlass.current) Muted else Accent, fontFamily = ManropeFamily,
                fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (pastDone != null) {
                Box(Modifier.height(44.dp), contentAlignment = Alignment.CenterEnd) {
                    Text(if (done) "Done" else "Open", color = Ink, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                }
            } else {
                if (focusElapsed != null && focusControl != null) Box(
                    Modifier.height(if (listLayout) LibraryButtonHeight else TaskActionHeight).clip(RoundedCornerShape(if (listLayout) 12.dp else 9.dp)).background(Tile).appHapticClickable(onClick = focusControl).padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (focusPaused) "▷ Resume ↗" else "Ⅱ Pause ↗", color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                } else if (!done) Box(
                    Modifier.height(if (listLayout) LibraryButtonHeight else TaskActionHeight).clip(RoundedCornerShape(if (listLayout) 12.dp else 9.dp)).background(Tile).appHapticClickable(onClick = focus).padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▷ Focus", color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                }
                Spacer(Modifier.width(if (listLayout) 6.dp else 4.dp))
                Box(
                    Modifier.size(if (listLayout) LibraryButtonHeight else TaskActionHeight).appHapticClickable(onClick = toggle),
                    contentAlignment = Alignment.Center
                ) {
                    val description = if (done) "Reopen ${task.taskName}" else "Complete ${task.taskName}"
                    TaskCheckboxMark(done, Modifier.semantics { contentDescription = description }, size = 22.dp)
                }
            }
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
    allocations: List<BudgetAllocation> = emptyList(),
    allocationTray: Boolean = false
) {
    val slots = ((maxOf(plannedMinutes, capacityMinutes) + 4) / 5).coerceIn(1, if (allocationTray) Int.MAX_VALUE else 72)
    val hasFocusProgress = allocations.any { it.focusedMinutes > 0 }
    val allocationEnds = allocations.runningFold(0) { total, allocation -> total + allocation.minutes }
    val overCapacity = MaterialTheme.colorScheme.error
    val accentColor = Accent
    val tileColor = if (allocationTray && com.example.alivetasks.ui.theme.LocalDarkAppearance.current) FBorder else Tile
    Canvas(Modifier.fillMaxWidth().height(if (allocationTray) 28.dp else 12.dp)) {
        val gap = minOf(2.dp.toPx(), size.width / slots / 4)
        val width = (size.width - gap * (slots - 1)) / slots
        repeat(slots) { index ->
            val start = index * 5
            val color = when {
                start >= capacityMinutes && start < plannedMinutes -> overCapacity
                start < plannedMinutes && allocations.isNotEmpty() -> {
                    val allocationIndex = allocationEnds.indexOfFirst { start < it }.coerceAtLeast(1) - 1
                    allocations.getOrNull(allocationIndex)?.let { allocation ->
                        val allocationStart = allocationEnds.getOrNull(allocationIndex) ?: 0
                        if (!hasFocusProgress || start < allocationStart + allocation.focusedMinutes) allocation.color
                        else allocation.color.copy(alpha = .34f)
                    } ?: accentColor
                }
                start < plannedMinutes -> accentColor
                else -> tileColor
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
    val glass = LocalHomeGlass.current
    val tint = Accent
    val completedGlass = remember(tint) {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(tint.copy(alpha = .88f), tint.copy(alpha = .62f))
        )
    }
    val pendingGlass = remember(tint) {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(tint.copy(alpha = .20f), tint.copy(alpha = .09f))
        )
    }
    if (total !in 1..24) Meter(done, total)
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { index ->
            val completed = index < done
            val dash = Modifier.weight(1f).height(5.dp)
            Spacer(if (glass) {
                dash.background(if (completed) completedGlass else pendingGlass, CircleShape)
            } else {
                dash.background(if (completed) Accent else Tile, CircleShape)
            })
        }
    }
}


@Composable
internal fun ThreadIcon(label: String, icon: ImageVector, action: () -> Unit) {
    Box(Modifier.size(44.dp).appHapticClickable(onClick = action), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun ThreadIconCompact(label: String, icon: ImageVector, action: () -> Unit) {
    Box(
        Modifier.size(48.dp).appHapticClickable(onClick = action),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(18.dp))
    }
}

internal val LocalThreadFeedback = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun ThreadFeedbackHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { message ->
        val shape = RoundedCornerShape(14.dp)
        val label = message.visuals.actionLabel
        val action: (@Composable () -> Unit)? = label?.let {
            { HapticTextButton(onClick = message::performAction) {
                Text(it, color = Accent, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold)
            } }
        }
        Snackbar(
            modifier = Modifier.threadGlassOverlay(14.dp, Tile).border(1.dp, FBorder, shape),
            shape = shape,
            containerColor = overlayContainerColor(Tile),
            contentColor = Ink,
            action = action
        ) {
            Text(message.visuals.message, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun ThreadTheme(feedback: (String) -> Unit, content: @Composable () -> Unit) {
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
    val scheme = if (com.example.alivetasks.ui.theme.LocalDarkAppearance.current) darkColorScheme(primary = Accent, onPrimary = Paper, surface = Paper, background = Paper, onBackground = Ink, onSurface = Ink, surfaceVariant = Tile, onSurfaceVariant = Muted, outline = Muted, error = RailRed) else lightColorScheme(primary = Accent, onSurface = Ink,
        surface = Paper, background = Paper, onBackground = Ink, outline = Muted)
    val controls = if (LocalHomeGlass.current) scheme.copy(
        primary = Ink, onPrimary = OnFilled, secondary = Ink, onSecondary = OnFilled,
        primaryContainer = Paper, onPrimaryContainer = Ink,
        secondaryContainer = Paper, onSecondaryContainer = Ink
    ) else scheme
    MaterialTheme(colorScheme = controls, typography = typography) {
        CompositionLocalProvider(
            LocalContentColor provides Ink,
            LocalThreadFeedback provides feedback,
            LocalTextStyle provides TextStyle(fontFamily = ManropeFamily, color = Ink, fontSize = 14.sp),
            content = content
        )
    }
}


@Composable
internal fun TaskCheckboxMark(checked: Boolean, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    val shape = RoundedCornerShape(HomePlusCornerRadius * (size / HomePlusSize))
    Box(
        modifier.size(size)
            .background(if (checked) ActionFill else Color.Transparent, shape)
            .then(if (checked) Modifier else Modifier.border(0.5.dp, Muted, shape)),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = checked,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) +
                androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(180), initialScale = .55f),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) +
                androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(160), targetScale = .55f)
        ) {
            CompletionTick(if (checked) ActionLabel else Ink, Modifier.offset(y = (-2).dp))
        }
    }
}

@Composable
internal fun CompletionTick(tint: Color, modifier: Modifier = Modifier) {
    Text("✓", modifier = modifier, color = tint, fontSize = 18.sp, maxLines = 1)
}

@Composable
internal fun compactListDividerColor(): Color =
    if (com.example.alivetasks.ui.theme.LocalDarkAppearance.current) Color.White.copy(alpha = .18f)
    else Color.Black.copy(alpha = .12f)
