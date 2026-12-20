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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.theme.ActionNavy
import com.example.alivetasks.ui.theme.DarkOnPrimaryContainer
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val LocalCompactHome = compositionLocalOf { false }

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

internal val TaskPriorityOptions = listOf("High", "Medium", "Low", Task.NO_PRIORITY)

internal fun priorityGroupRank(priority: String) = when (priority.lowercase()) {
    "high" -> 0
    "medium" -> 1
    "low" -> 2
    else -> 3
}

internal fun taskPriorityText(priority: String): String =
    if (priority == Task.NO_PRIORITY || priority.isBlank()) Task.NO_PRIORITY else "$priority priority"

@Composable
internal fun taskPriorityColor(priority: String): Color = when (priority.lowercase()) {
    "high" -> RailRed
    "medium" -> if (LocalDarkAppearance.current) Color(0xffe7ba78) else Color(0xff98621e)
    "low" -> RailPlum
    else -> Muted
}

@Composable
internal fun PriorityOptions(selected: String, choose: (String) -> Unit) {
    TaskPriorityOptions.forEach { priority ->
        DropdownMenuItem(
            modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
            text = { Text(taskPriorityText(priority), color = taskPriorityColor(priority), fontFamily = ManropeFamily) },
            trailingIcon = if (selected.equals(priority, true)) ({ CompletionTick(Ink) }) else null,
            onClick = rememberAppHapticAction { choose(priority) }
        )
    }
}

@Composable
internal fun PriorityText(priority: String, compact: Boolean = false) {
    val label = if (!compact) taskPriorityText(priority)
        else priority.takeUnless { it.isBlank() || it.equals(Task.NO_PRIORITY, ignoreCase = true) } ?: "None"
    Text(label.uppercase(), color = taskPriorityColor(priority),
        fontFamily = PlexMonoFamily, fontSize = 10.sp, lineHeight = 16.sp)
}

private val HomePriorityHeight = 32.dp

@Composable
internal fun HomePriorityDropdown(priority: String, onChange: (String) -> Unit) {
    val compact = LocalCompactHome.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.heightIn(min = HomePriorityHeight).clip(RoundedCornerShape(HomeControlRadius))
                .appHapticClickable(role = Role.Button, onClickLabel = "Change priority") { expanded = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PriorityText(priority, compact)
            Icon(Icons.Outlined.ExpandMore, null, tint = taskPriorityColor(priority), modifier = Modifier.size(14.dp))
        }
        if (expanded) {
            ThreadDropdownMenu(true, { expanded = false }, containerColor = Paper, radius = HomeControlRadius) {
                PriorityOptions(priority) { choice ->
                    expanded = false
                    if (!choice.equals(priority, true)) onChange(choice)
                }
            }
        }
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
internal fun ThemedBackButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = Color.Unspecified
) {
    val radius = 12.dp
    val shape = RoundedCornerShape(radius)
    val background = if (LocalHomeGlass.current) {
        Modifier.clip(shape).dayHomeGlass(radius, Tile, balanceReflection = true)
    } else {
        Modifier.clip(shape).background(if (fillColor == Color.Unspecified) Tile else fillColor)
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
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius))
            .builtInGlassButtonFace(HomeControlRadius, emphasized = primary)
            .appHapticClickable(role = Role.Button, onClick = action),
        color = glassAwareButtonContainerColor(if (primary) ActionFill else Tile),
        shape = RoundedCornerShape(HomeControlRadius)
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
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(onClick = open).padding(vertical = 8.dp)) {
        Text(title, fontSize = 19.sp, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium)
        if (detail.isNotBlank()) Caption(detail)
    }
    HorizontalDivider(color = Tile)
}

@Composable
internal fun DoneTrailEntry(
    entry: TaskWithRelatedNames,
    time: String?,
    estimate: Int?,
    hasNote: Boolean,
    open: () -> Unit,
    project: () -> Unit,
    notes: () -> Unit,
    essential: Boolean,
    toggle: () -> Unit
) {
    val task = entry.task
    TrailTaskEntry(task, first = false, open, toggle,
        priority = { PriorityText(task.priority, LocalCompactHome.current) },
        schedule = {
            Spacer(Modifier.weight(1f))
            Caption(listOfNotNull("ESSENTIAL".takeIf { essential }, time, estimate?.let { "${it}m" }).joinToString(" · "))
        },
        actions = { if (!LocalCompactHome.current) TaskLinks(entry, hasNote, project, notes, showAddActions = false) }
    )
}

@Composable
internal fun PastOpenTaskEntry(
    task: Task,
    scheduleLabel: String,
    first: Boolean,
    onPriorityChange: (String) -> Unit,
    open: () -> Unit,
    toggle: () -> Unit,
    editSchedule: () -> Unit,
    actions: @Composable () -> Unit
) {
    TrailTaskEntry(task, first, open, toggle,
        priority = { HomePriorityDropdown(task.priority, onPriorityChange) },
        schedule = {
            Box(
                Modifier.weight(1f).heightIn(min = HomePriorityHeight).clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button, onClickLabel = "Edit schedule", onClick = editSchedule),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(scheduleLabel, color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp,
                    lineHeight = 14.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        },
        actions = actions
    )
}

@Composable
internal fun Modifier.threadItemGlass(): Modifier =
    if (LocalHomeGlass.current) dayHomeGlass(14.dp, Tile, horizontalEdgeHighlights = true).padding(horizontal = 8.dp) else this

@Composable
private fun TrailTaskEntry(
    task: Task,
    first: Boolean,
    open: () -> Unit,
    toggle: () -> Unit,
    priority: @Composable () -> Unit,
    schedule: @Composable RowScope.() -> Unit,
    actions: @Composable () -> Unit
) {
    val compact = LocalCompactHome.current
    val title: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ItemIconTitle(task.emoji, Modifier.weight(1f).heightIn(min = 48.dp)
                .clip(RoundedCornerShape(HomeControlRadius))
                .appHapticClickable(role = Role.Button, onClick = open)) {
                Text(task.taskName, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 19.sp else 22.sp, lineHeight = if (compact) 24.sp else 28.sp)
            }
            TaskCompletionCheckbox(task, onToggle = toggle)
        }
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        TaskRail(taskPriorityColor(task.priority), first, centerY = if (compact) 24.dp else HomePriorityHeight / 2)
        Column(Modifier.weight(1f).padding(start = if (compact) 8.dp else 12.dp, bottom = if (compact) 4.dp else 8.dp)
            .threadItemGlass()) {
            if (compact) title()
            Row(Modifier.fillMaxWidth().heightIn(min = HomePriorityHeight),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                priority()
                schedule()
            }
            if (!compact) title()
            actions()
        }
    }
}

@Composable
private fun TaskLinks(
    entry: TaskWithRelatedNames,
    hasNote: Boolean,
    project: () -> Unit,
    notes: () -> Unit,
    showAddActions: Boolean
) {
    val showProject = showAddActions || (entry.task.projectId != null && !entry.projectName.isNullOrBlank())
    if (!showProject && !hasNote) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (showProject) TaskProjectAction(entry, project)
        }
        // Keep the project column aligned even when a completed task has no note.
        Box(Modifier.width(80.dp), contentAlignment = Alignment.CenterEnd) {
            if (showAddActions || hasNote) TaskActionLink(if (hasNote) "Open note" else "Add a note", onClick = notes)
        }
    }
}

@Composable
private fun TaskProjectAction(entry: TaskWithRelatedNames, onClick: () -> Unit) {
    val name = entry.projectName
    if (entry.task.projectId == null || name.isNullOrBlank()) {
        TaskActionLink("Assign project", onClick = onClick)
        return
    }
    val color = Accent
    Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClickLabel = "Open project", onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Outlined.Folder, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text("$name\u00a0↗", Modifier.weight(1f, fill = false), color = color, fontFamily = ManropeFamily,
            fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
internal fun TaskActionLink(
    label: String,
    primary: Boolean = false,
    tint: Color = Color.Unspecified,
    onClick: () -> Unit
) {
    val color = when {
        tint != Color.Unspecified -> tint
        !primary -> Accent
        LocalDarkAppearance.current -> DarkOnPrimaryContainer
        else -> ActionNavy
    }
    Box(
        Modifier.heightIn(min = if (LocalCompactHome.current) 32.dp else 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text("$label\u00a0↗", color = color, fontFamily = ManropeFamily, fontSize = 12.sp,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal, lineHeight = 16.sp)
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
private fun TaskRail(tint: Color, first: Boolean, checked: Boolean = false, centerY: androidx.compose.ui.unit.Dp = HomePriorityHeight / 2) {
    val diameter = 16.dp
    Box(Modifier.width(20.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val startY = if (first) centerY.toPx() else 0f
            drawLine(tint, androidx.compose.ui.geometry.Offset(center.x, startY),
                androidx.compose.ui.geometry.Offset(center.x, size.height), 2.dp.toPx())
        }
        Spacer(Modifier.padding(top = centerY - diameter / 2).size(diameter)
            .background(Paper, CircleShape).border(diameter / 4, tint, CircleShape))
        if (checked) RailCompletionMark(dotCenterY = centerY)
    }
}

internal val HomeControlRadius = 12.dp
internal val TaskActionHeight = 26.dp

@Composable
internal fun ThreadRow(
    item: TaskWithRelatedNames,
    estimate: Int?,
    hasNote: Boolean,
    onPriorityChange: (String) -> Unit,
    notes: () -> Unit,
    open: () -> Unit,
    project: () -> Unit,
    focus: () -> Unit,
    toggle: () -> Unit,
    railStartsAtDot: Boolean,
    focusElapsed: String?,
    focusPaused: Boolean,
    essential: Boolean,
    scheduleAction: (@Composable () -> Unit)?
) {
    if (LocalCompactHome.current) {
        CompactThreadRow(item.task, estimate, onPriorityChange, open, focus, toggle,
            railStartsAtDot, focusElapsed, focusPaused, essential, scheduleAction)
        return
    }
    val task = item.task
    val done = task.status == "Done"
    val glass = LocalHomeGlass.current
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        TaskRail(taskPriorityColor(task.priority), railStartsAtDot, checked = done)
        Column(Modifier.weight(1f).padding(start = 12.dp, bottom = 8.dp).threadItemGlass()) {
            Row(Modifier.fillMaxWidth().heightIn(min = HomePriorityHeight), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (done) PriorityText(task.priority)
                else HomePriorityDropdown(task.priority, onPriorityChange)
                if (essential) Caption("TODAY\u2019S ESSENTIAL")
                if (focusElapsed != null) {
                    Spacer(Modifier.weight(1f))
                    Caption(if (focusPaused) "PAUSED · $focusElapsed" else "IN PROGRESS · $focusElapsed")
                }
            }
            ItemIconTitle(task.emoji, Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
                .appHapticClickable(role = Role.Button, onClick = open)) {
                Text(task.taskName, color = if (done) Muted else Ink, fontFamily = ManropeFamily,
                    fontWeight = if (glass) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 24.sp, lineHeight = 28.sp)
            }
            var controlsWidth by remember { mutableIntStateOf(0) }
            val density = LocalDensity.current
            val iconOnlyFocus = !done && focusElapsed == null &&
                controlsWidth > 0 && taskFocusLabelCrowdsActions(
                    with(density) { controlsWidth.toDp() } - 20.dp, taskScheduleLabel(task, estimate),
                    hasDate = true, hasScheduleActions = false, unassigned = false
                )
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).onSizeChanged { controlsWidth = it.width },
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(end = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (scheduleAction != null) scheduleAction()
                    else BodyCaption(taskScheduleLabel(task, estimate))
                }
                if (focusElapsed != null) {
                    TaskQueueAction(if (focusPaused) "Resume" else "Pause", onClick = focus)
                } else if (!done) {
                    TaskFocusButton(iconOnly = iconOnlyFocus && !essential, focus = focus,
                        label = if (essential) "Start" else "Focus")
                }
                TaskCompletionCheckbox(task, onToggle = toggle)
            }
            TaskLinks(item, hasNote, project, notes, showAddActions = !done)
        }
    }
}

@Composable
private fun CompactThreadRow(
    task: Task,
    estimate: Int?,
    onPriorityChange: (String) -> Unit,
    open: () -> Unit,
    focus: () -> Unit,
    toggle: () -> Unit,
    first: Boolean,
    focusElapsed: String?,
    focusPaused: Boolean,
    essential: Boolean,
    scheduleAction: (@Composable () -> Unit)?
) {
    val done = task.status == "Done"
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        TaskRail(taskPriorityColor(task.priority), first, checked = done, centerY = 24.dp)
        Column(Modifier.weight(1f).padding(start = 8.dp, bottom = 3.dp).threadItemGlass()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ItemIconTitle(task.emoji, Modifier.weight(1f).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button, onClick = open)) {
                    Column {
                        Text(task.taskName, color = if (done) Muted else Ink, fontFamily = ManropeFamily,
                            fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 24.sp)
                        val detail = listOfNotNull("ESSENTIAL".takeIf { essential }, focusElapsed)
                        if (detail.isNotEmpty()) Caption(detail.joinToString(" · "))
                    }
                }
                TaskCompletionCheckbox(task, onToggle = toggle)
            }
            Row(Modifier.fillMaxWidth().heightIn(min = HomePriorityHeight),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (done) PriorityText(task.priority, compact = true)
                else HomePriorityDropdown(task.priority, onPriorityChange)
                Box(Modifier.weight(1f)) {
                    if (scheduleAction != null) scheduleAction()
                    else BodyCaption(task.scheduleDateTimeLabel(LocalUse24HourTime.current) ?: taskScheduleLabel(task, estimate))
                }
                if (!done) {
                    if (focusElapsed != null) TaskQueueAction(if (focusPaused) "Resume" else "Pause", onClick = focus)
                    else TaskFocusButton(iconOnly = true, focus = focus, label = if (essential) "Start" else "Focus")
                }
            }
        }
    }
}

@Composable
internal fun Meter(done: Int, total: Int, track: Color = Tile) {
    val progress = if (total == 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    val fraction by androidx.compose.animation.core.animateFloatAsState(progress, label = "Day progress")
    Box(Modifier.fillMaxWidth().height(5.dp).background(track)) {
        Spacer(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Accent))
    }
}

@Composable
internal fun CapacityStrip(
    plannedMinutes: Int,
    capacityMinutes: Int,
    completedMinutes: Int,
    allocationTray: Boolean = false
) {
    val span = maxOf(plannedMinutes, capacityMinutes)
    val minutesPerSlot = 5
    val slots = ((span + minutesPerSlot - 1) / minutesPerSlot).coerceAtLeast(1)
    val overCapacity = RailRed
    val completedColor = focusEnergyColor("Light")
    val plannedColor = Accent
    val availableColor = Ink.copy(alpha = .18f)
    Canvas(Modifier.fillMaxWidth().height(if (allocationTray) 28.dp else 6.dp)) {
        val slotWidth = size.width / slots
        val gap = minOf(2.dp.toPx(), maxOf(1f, slotWidth / 4), slotWidth / 2)
        val width = (size.width - gap * (slots - 1)) / slots
        repeat(slots) { index ->
            val start = index * minutesPerSlot
            val color = when {
                start >= capacityMinutes && start < plannedMinutes -> overCapacity
                start < completedMinutes -> completedColor
                start < plannedMinutes -> plannedColor
                else -> availableColor
            }
            val left = index * (width + gap)
            drawRect(color, androidx.compose.ui.geometry.Offset(left, 0f), androidx.compose.ui.geometry.Size(width, size.height))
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
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = action), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun ThreadIconCompact(label: String, icon: ImageVector, action: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = action),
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
        val surface = Modifier.threadGlassOverlay(14.dp, Tile).border(1.dp, FBorder, shape)
        if (action == null) {
            Surface(
                modifier = Modifier.widthIn(max = 320.dp).then(surface),
                shape = shape,
                color = overlayContainerColor(Tile),
                contentColor = Ink
            ) {
                Text(message.visuals.message, Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    fontFamily = ManropeFamily, fontSize = 14.sp)
            }
        } else Snackbar(
            modifier = surface,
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
internal fun TaskCompletionCheckbox(
    task: Task,
    modifier: Modifier = Modifier.size(48.dp),
    markHeight: Dp = 48.dp,
    onToggle: () -> Unit
) {
    val done = task.status == "Done"
    var pending by remember(task.id, done) { mutableStateOf(false) }
    val checked = if (pending) !done else done
    // Scrolling the row off screen during the tick animation must still commit the tap.
    val scope = LocalLifecycleOwner.current.lifecycleScope
    Box(
        modifier.clip(RoundedCornerShape(HomeControlRadius))
            .semantics {
                toggleableState = ToggleableState(checked)
                contentDescription = if (checked) "Reopen ${task.taskName}" else "Complete ${task.taskName}"
            }
            .appHapticClickable(enabled = !pending, role = Role.Checkbox) {
                if (pending) return@appHapticClickable
                pending = true
                scope.launch {
                    delay(220)
                    onToggle()
                    // A successful status update resets pending through the remember key.
                    delay(500)
                    pending = false
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(Modifier.height(markHeight), contentAlignment = Alignment.Center) {
            TaskCheckboxMark(checked, Modifier.clearAndSetSemantics {}, size = 22.dp)
        }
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
