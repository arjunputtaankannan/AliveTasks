package com.example.alivetasks.ui.common
import com.example.alivetasks.reminder.titleReminderMode

import com.example.alivetasks.ui.icons.ModernIcons

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo

import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.alivetasks.ui.theme.LocalPrimaryFontFamily
import com.example.alivetasks.ui.theme.LocalSecondaryFontFamily
import com.example.alivetasks.ui.theme.AppFont
import com.example.alivetasks.ui.theme.LocalAppAppearance
import com.example.alivetasks.ui.theme.withAppearanceColors
import com.example.alivetasks.ui.theme.withFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.theme.ActionNavy
import com.example.alivetasks.ui.theme.DarkOnPrimaryContainer
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val LocalCompactHome = compositionLocalOf { false }
private val TaskRailWidth = 20.dp
private val TaskRailGap: Dp
    @Composable get() = if (LocalCompactHome.current) 8.dp else 12.dp
internal val TaskFocusIconSize = 20.dp
private val TaskListMarkSize = 22.dp
internal val TasksActionVerticalPadding = 8.dp

internal val PrimaryFontFamily: FontFamily
    @Composable get() = LocalPrimaryFontFamily.current

internal val SecondaryFontFamily: FontFamily
    @Composable get() = LocalSecondaryFontFamily.current

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
internal fun weightedPrimaryFont(weight: FontWeight): FontFamily =
    if (LocalAppAppearance.current.primaryFont == AppFont.MANROPE.name && android.os.Build.VERSION.SDK_INT >= 26) {
        remember(weight) {
            FontFamily(androidx.compose.ui.text.font.Font(
                com.example.alivetasks.R.font.manrope_variable, weight = weight,
                variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                    androidx.compose.ui.text.font.FontVariation.weight(weight.weight)
                )
            ))
        }
    } else PrimaryFontFamily

internal val TaskPriorityOptions = TaskPriority.entries.map { it.label }

internal fun priorityGroupRank(priority: String) = TaskPriority.from(priority).ordinal

internal fun taskPriorityText(priority: String): String = TaskPriority.from(priority).label

@Composable
internal fun taskPriorityColor(priority: String): Color {
    val value = TaskPriority.from(priority)
    return Color(com.example.alivetasks.ui.theme.TaskPriorityColors.argb(
        androidx.compose.ui.platform.LocalContext.current, value, LocalDarkAppearance.current))
}

@Composable
internal fun PriorityOptions(selected: String, choose: (String) -> Unit) {
    TaskPriorityOptions.forEach { priority ->
        val tint = taskPriorityColor(priority)
        DropdownMenuItem(
            modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
            leadingIcon = { Icon(ModernIcons.Flag, null, tint = tint, modifier = Modifier.size(18.dp)) },
            text = { Text(taskPriorityText(priority), color = tint, fontFamily = PrimaryFontFamily) },
            trailingIcon = if (taskPriorityText(selected) == priority) ({ CompletionTick(Ink) }) else null,
            onClick = rememberAppHapticAction { choose(priority) }
        )
    }
}

@Composable
internal fun PriorityText(priority: String, todayEssential: Boolean = false) {
    val label = if (todayEssential && TaskPriority.from(priority) == TaskPriority.Essential) "Today’s Essential"
        else taskPriorityText(priority)
    Text(label.uppercase(), color = taskPriorityColor(priority),
        fontFamily = SecondaryFontFamily, fontSize = 10.sp, lineHeight = 16.sp)
}

@Composable
private fun essentialMarkerColor(): Color = taskPriorityColor(TaskPriority.Essential.label)

@Composable
internal fun EssentialTaskStar(todayEssential: Boolean = false, completed: Boolean = false) {
    EssentialStarGraphic(completed, essentialMarkerColor(),
        if (todayEssential) "Today’s Essential" else "Essential", 14.dp)
}

private const val EssentialStarOuterRatio = .46f
private const val EssentialStarInnerRatio = .46f
private const val EssentialStarStrokeRatio = .145f

@Composable
private fun EssentialStarGraphic(completed: Boolean, tint: Color, description: String, size: Dp) {
    Canvas(Modifier.size(size).semantics { contentDescription = description }) {
        val outer = minOf(this.size.width, this.size.height) * EssentialStarOuterRatio
        val inner = outer * EssentialStarInnerRatio
        val centerX = this.size.width / 2f
        val centerY = this.size.height / 2f
        val path = Path()
        repeat(10) { index ->
            val radius = if (index % 2 == 0) outer else inner
            val angle = Math.toRadians(-90.0 + index * 36.0)
            val point = Offset(centerX + radius * kotlin.math.cos(angle).toFloat(),
                centerY + radius * kotlin.math.sin(angle).toFloat())
            if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        if (completed) drawPath(path, tint)
        else drawPath(path, tint, style = Stroke(width = minOf(this.size.width, this.size.height) * EssentialStarStrokeRatio,
            join = StrokeJoin.Round))
    }
}

private val HomePriorityHeight = 32.dp
internal val StandardTouchTarget = 48.dp

@Composable
internal fun HomePriorityDropdown(
    priority: String,
    todayEssential: Boolean = false,
    detailHeader: Boolean = false,
    onChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val openPriority = { expanded = true }
    val priorityShape = RoundedCornerShape(HomeControlRadius)
    Box {
        Row(
            Modifier.heightIn(min = HomePriorityHeight)
                .clip(priorityShape)
                .appHapticClickable(role = Role.Button, onClickLabel = "Change priority", onClick = openPriority),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
        ) {
            PriorityText(priority, todayEssential = todayEssential)
            Icon(ModernIcons.ChevronDown, null, tint = taskPriorityColor(priority), modifier = Modifier.size(14.dp))
        }
        if (expanded) {
            // Material tries the start edge first. Anchor detail menus at the chevron
            // so the menu opens inward even when the priority label is long.
            val anchor = if (detailHeader) Modifier.wrapContentWidth(Alignment.End).width(1.dp) else Modifier
            Box(Modifier.matchParentSize().then(anchor)) {
                ThreadDropdownMenu(true, { expanded = false }, containerColor = Paper, radius = HomeControlRadius) {
                    PriorityOptions(priority) { choice ->
                        expanded = false
                        if (!choice.equals(priority, true)) onChange(choice)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Caption(
    value: String, modifier: Modifier = Modifier, color: Color = Muted,
    fontSize: androidx.compose.ui.unit.TextUnit = 10.sp, lineHeight: androidx.compose.ui.unit.TextUnit = 14.sp
) = Text(value, modifier = modifier, color = color, fontSize = fontSize, lineHeight = lineHeight,
    fontFamily = SecondaryFontFamily)

@Composable
internal fun BodyCaption(value: String, modifier: Modifier = Modifier) = Text(
    value, modifier = modifier, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp, lineHeight = 16.sp
)

@Composable
internal fun Heading(
    value: String,
    maxLines: Int = Int.MAX_VALUE,
    overflow: androidx.compose.ui.text.style.TextOverflow = androidx.compose.ui.text.style.TextOverflow.Clip
) = Text(
    value, color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
    fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-1).sp,
    maxLines = maxLines, overflow = overflow
)

internal val BackButtonMinWidth = 76.dp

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
        modifier.sizeIn(minWidth = StandardTouchTarget, minHeight = StandardTouchTarget)
            .clip(shape)
            .appHapticClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(background.sizeIn(minWidth = BackButtonMinWidth, minHeight = ControlPillHeight).padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center) {
            Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
internal fun DayThreadHeading(value: String) = DayThreadHeading(androidx.compose.ui.text.AnnotatedString(value))

@Composable
internal fun DayThreadHeading(
    value: androidx.compose.ui.text.AnnotatedString,
    inlineContent: Map<String, androidx.compose.foundation.text.InlineTextContent> = emptyMap()
) = Text(
    value, inlineContent = inlineContent, color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
    fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-1).sp
)

@Composable
internal fun Command(label: String, primary: Boolean = false, icon: ImageVector? = null, action: () -> Unit) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius))
            .glassButtonFace(HomeControlRadius, emphasized = primary)
            .appHapticClickable(role = Role.Button, onClick = action),
        color = glassAwareButtonContainerColor(if (primary) ActionFill else Tile),
        shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tint = if (primary) ActionLabel else Ink
            icon?.let { Icon(it, null, tint = tint, modifier = Modifier.size(16.dp)) }
            Text(label, color = tint, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun CommandStrip(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

@Composable
internal fun Record(title: String, detail: String, reminderMode: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null, emoji: String? = null,
    colorHex: String? = null, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(onClick = open).padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecordIcon(emoji, icon, colorHex)
            Column(Modifier.weight(1f)) {
                ReminderTitle(title, reminderMode, fontSize = 19.sp, color = Ink, fontFamily = PrimaryFontFamily,
                    fontWeight = FontWeight.Medium)
                if (detail.isNotBlank()) Caption(detail)
            }
        }
    }
    HorizontalDivider(color = Tile)
}

@Composable
internal fun DoneTrailEntry(
    entry: TaskWithRelatedNames,
    time: String?,
    estimate: Int?,
    linkedNotes: List<NoteWithRelatedNames>,
    focusedMinutes: Int?,
    nextTask: Task?,
    completedProgress: Float,
    completionStart: Float?,
    open: () -> Unit,
    project: () -> Unit,
    notes: () -> Unit,
    todayEssential: Boolean = false,
    projectEmoji: String? = null,
    toggle: () -> Unit
) {
    val task = entry.task
    TrailTaskEntry(task, open, toggle, nextTask = nextTask, todayEssential = todayEssential,
        completionStart = completionStart, completedProgress = completedProgress,
        priority = { PriorityText(task.priority, todayEssential = todayEssential) },
        schedule = {
            Spacer(Modifier.weight(1f))
            val duration = focusedMinutes?.let { "${it}m focused" } ?: estimate?.let { "${it}m" }
            Caption(listOfNotNull(time, duration).joinToString(" · "))
        },
        actions = { if (!LocalCompactHome.current) TaskLinks(entry, linkedNotes, project, notes, showAddActions = false, projectEmoji = projectEmoji) }
    )
}

@Composable
internal fun PastOpenTaskEntry(
    task: Task,
    scheduleLabel: String,
    onPriorityChange: (String) -> Unit,
    open: () -> Unit,
    toggle: () -> Unit,
    editSchedule: () -> Unit,
    actions: @Composable () -> Unit
) {
    TrailTaskEntry(task, open, toggle,
        priority = { HomePriorityDropdown(task.priority, onChange = onPriorityChange) },
        schedule = {
            TrailScheduleLink(scheduleLabel, editSchedule)
        },
        actions = actions
    )
}

@Composable
internal fun RowScope.TrailScheduleLink(label: String, editSchedule: () -> Unit, icon: ImageVector? = null) {
    Box(
        Modifier.weight(1f).heightIn(min = HomePriorityHeight).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClickLabel = "Edit schedule", onClick = editSchedule),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            icon?.let { Icon(it, null, tint = Accent, modifier = Modifier.size(14.dp)) }
            Text(label, Modifier.weight(1f, fill = false), color = Accent, fontFamily = SecondaryFontFamily,
                fontSize = 10.sp, lineHeight = 14.sp, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            ListLinkArrow(Accent)
        }
    }
}

@Composable
internal fun Modifier.threadItemGlass(): Modifier =
    if (LocalHomeGlass.current) dayHomeGlass(14.dp, Tile).padding(horizontal = 8.dp) else this

@Composable
internal fun TrailTaskEntry(
    task: Task,
    open: () -> Unit,
    toggle: () -> Unit,
    priority: @Composable () -> Unit,
    schedule: @Composable RowScope.() -> Unit,
    focusAction: @Composable () -> Unit = {},
    nextTask: Task? = null,
    focusProgress: Float? = null,
    focusPaused: Boolean = false,
    completionStart: Float? = null,
    completedProgress: Float = 1f,
    completionAction: @Composable () -> Unit = { TaskCompletionCheckbox(task, onToggle = toggle) },
    todayEssential: Boolean = false,
    titleTrailing: @Composable () -> Unit = {},
    titleEnabled: Boolean = true,
    rowBottomPadding: Dp? = null,
    actions: @Composable () -> Unit
) {
    val compact = LocalCompactHome.current
    val title: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HomeControlRadius))
                    .then(if (titleEnabled) Modifier.appHapticClickable(role = Role.Button, onClick = open) else Modifier),
                contentAlignment = Alignment.CenterStart
            ) {
                ReminderTitle(task.taskName, task.titleReminderMode(),
                    color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 19.sp else 22.sp, lineHeight = if (compact) 24.sp else 28.sp,
                    leadingEmoji = task.emoji)
            }
            titleTrailing()
            focusAction()
            completionAction()
        }
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        TaskRail(task, nextTask, todayEssential = todayEssential,
            focusProgress = focusProgress, focusPaused = focusPaused, completionStart = completionStart,
            completedProgress = completedProgress)
        Column(Modifier.weight(1f).padding(start = TaskRailGap,
            bottom = rowBottomPadding ?: if (compact) 4.dp else 8.dp)
            .threadItemGlass()) {
            Row(Modifier.fillMaxWidth().heightIn(min = HomePriorityHeight),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                priority()
                schedule()
            }
            title()
            actions()
        }
    }
}

@Composable
private fun TaskLinks(
    entry: TaskWithRelatedNames,
    linkedNotes: List<NoteWithRelatedNames>,
    project: () -> Unit,
    notes: () -> Unit,
    showAddActions: Boolean,
    projectEmoji: String?
) {
    val showProject = showAddActions || (entry.task.projectId != null && !entry.projectName.isNullOrBlank())
    if (!showProject && linkedNotes.isEmpty()) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showProject) {
            Box(Modifier.weight(1f)) {
                TaskProjectAction(entry, projectEmoji, project)
            }
        }
        if (linkedNotes.isNotEmpty()) {
            Box(Modifier.weight(1f)) {
                val note = linkedNotes.singleOrNull()?.note
                val label = when {
                    note == null -> "${linkedNotes.size} notes"
                    note.isEncrypted -> "Locked note"
                    else -> note.title.ifBlank { "Untitled note" }
                }
                val unlocked = note?.takeUnless { it.isEncrypted }
                TaskRecordLink(label, if (note?.isEncrypted == true) ModernIcons.Lock else ModernIcons.RoundedNote,
                    unlocked?.emoji, unlocked?.colorHex, "Open note", notes)
            }
        } else if (showAddActions) {
            Box(Modifier.widthIn(max = 104.dp)) {
                TaskRecordLink("Add a note", ModernIcons.RoundedNote, null, null, "Add a note", notes)
            }
        }
    }
}

@Composable
private fun TaskProjectAction(entry: TaskWithRelatedNames, emoji: String?, onClick: () -> Unit) {
    val name = entry.projectName
    if (entry.task.projectId == null || name.isNullOrBlank()) {
        TaskRecordLink("Assign project", ModernIcons.Project, null, null, "Assign project", onClick)
        return
    }
    TaskRecordLink(name, ModernIcons.Project, emoji, entry.projectColor, "Open project", onClick)
}

@Composable
internal fun TaskRecordLink(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, emoji: String?,
    colorHex: String?, actionLabel: String, onClick: () -> Unit, compact: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (compact) 40.dp else 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClickLabel = actionLabel, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RecordIcon(emoji, icon, colorHex, size = 15.dp)
        val arrowTint = supportingAccent()
        val title = buildAnnotatedString {
            append(label)
            withStyle(SpanStyle(color = arrowTint)) { append("\u00a0↗") }
        }
        Text(title, Modifier.weight(1f, fill = false), color = Ink, fontFamily = PrimaryFontFamily,
            fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ListLinkArrow(tint: Color, contentDescription: String? = null) {
    Text(
        "\u2197",
        modifier = Modifier.clearAndSetSemantics {
            if (contentDescription != null) this.contentDescription = contentDescription
        },
        color = tint,
        fontFamily = PrimaryFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
}

@Composable
internal fun TaskActionLink(
    label: String,
    primary: Boolean = false,
    tint: Color = Color.Unspecified,
    dense: Boolean = false,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: @Composable () -> Unit = {},
    onClick: () -> Unit
) {
    val color = when {
        tint != Color.Unspecified -> tint
        !primary -> Accent
        LocalAppAppearance.current.primaryColor != null -> readableAccent(ActionFill, Paper)
        LocalDarkAppearance.current -> DarkOnPrimaryContainer
        else -> ActionNavy
    }
    Row(
        modifier.heightIn(min = if (dense || LocalCompactHome.current) 32.dp else 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon?.let { Icon(it, null, tint = color, modifier = Modifier.size(14.dp)) }
        leading()
        Text("$label\u00a0↗", color = color, fontFamily = PrimaryFontFamily, fontSize = 12.sp,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal, lineHeight = 16.sp)
    }
}

private enum class TaskRailMarker(
    val diameter: Dp,
    val topRatio: Float,
    val bottomRatio: Float
) {
    DOT(16.dp, .5f, .5f),
    OUTLINE_STAR(
        16.dp,
        EssentialStarOuterRatio + EssentialStarStrokeRatio / 2f,
        EssentialStarOuterRatio * EssentialStarInnerRatio + EssentialStarStrokeRatio / 2f
    ),
    FILLED_STAR(20.dp, EssentialStarOuterRatio, EssentialStarOuterRatio * EssentialStarInnerRatio);

    fun incomingJoinPx(density: Density, centerY: Dp): Float = with(density) {
        // The filled tip has no outline, so a one-pixel join can land on its transparent fringe.
        val overlap = if (this@TaskRailMarker == FILLED_STAR) 2.dp.toPx().coerceAtLeast(1f) else 1f
        (centerY - diameter / 2).roundToPx() + diameter.roundToPx() * (.5f - topRatio) + overlap
    }

    fun bottomEdgePx(density: Density, centerY: Dp): Float = with(density) {
        (centerY - diameter / 2).roundToPx() + diameter.roundToPx() * (.5f + bottomRatio)
    }

    companion object {
        fun forTask(task: Task): TaskRailMarker = when {
            TaskPriority.from(task.priority) != TaskPriority.Essential -> DOT
            task.status == "Done" -> FILLED_STAR
            else -> OUTLINE_STAR
        }
    }
}

@Composable
private fun TaskRail(
    task: Task,
    nextTask: Task?,
    todayEssential: Boolean,
    focusProgress: Float?,
    focusPaused: Boolean,
    completionStart: Float?,
    completedProgress: Float
) {
    val completed = task.status == "Done"
    val centerY = HomePriorityHeight / 2
    val marker = TaskRailMarker.forTask(task)
    val tint = if (marker == TaskRailMarker.DOT) taskPriorityColor(task.priority) else essentialMarkerColor()
    val nextMarker = nextTask?.let { TaskRailMarker.forTask(it) }
    // Join across the antialiased edge without entering the hollow marker.
    val edgeJoinPx = 1f
    val completion = remember(completionStart, completedProgress) { Animatable(completionStart ?: completedProgress) }
    LaunchedEffect(completionStart, completedProgress) {
        if (completionStart != null) completion.animateTo(completedProgress, tween(500))
    }
    Box(Modifier.width(TaskRailWidth).fillMaxHeight().then(if (focusProgress == null) Modifier else Modifier.semantics {
        contentDescription = if (focusPaused) "Recorded Focus progress" else "Focus in progress"
        progressBarRangeInfo = ProgressBarRangeInfo(focusProgress, 0f..1f)
    }), contentAlignment = Alignment.TopCenter) {
        if (focusProgress == null && nextMarker != null) {
            Canvas(Modifier.fillMaxSize()) {
                val start = Offset(center.x, marker.bottomEdgePx(this, centerY) - edgeJoinPx)
                val endY = size.height + nextMarker.incomingJoinPx(this, centerY)
                if (completedProgress < 1f) {
                    drawLine(tint.copy(alpha = .22f), start, Offset(center.x, endY), 2.dp.toPx())
                }
                val progressY = start.y + (endY - start.y) * completion.value
                drawLine(tint, start, Offset(center.x, progressY), 2.dp.toPx())
            }
        }
        if (focusProgress != null) {
            val progress by animateFloatAsState(focusProgress, tween(450), label = "Focus time")
            val pulse = if (focusPaused) null else rememberInfiniteTransition(label = "Focus rail").animateFloat(
                initialValue = .25f, targetValue = .75f,
                animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "Focus pulse"
            )
            Canvas(Modifier.fillMaxSize()) {
                val start = Offset(center.x, marker.bottomEdgePx(this, centerY) - edgeJoinPx)
                val endY = nextMarker?.let { size.height + it.incomingJoinPx(this, centerY) }
                    ?: (size.height - 5.dp.toPx())
                val tip = Offset(center.x, start.y + (endY - start.y) * progress)
                // Clip the caps and pulse at the marker joins.
                clipRect(top = start.y, bottom = endY) {
                    drawLine(tint.copy(alpha = .22f), start, Offset(center.x, endY), 2.dp.toPx(), StrokeCap.Round)
                    drawLine(tint, start, tip, 3.dp.toPx(), StrokeCap.Round)
                    pulse?.let { drawCircle(tint.copy(alpha = it.value), 5.dp.toPx(), tip) }
                    drawCircle(tint, 2.dp.toPx(), tip)
                }
            }
        }
        val markerTop = centerY - marker.diameter / 2
        if (marker != TaskRailMarker.DOT) {
            Box(Modifier.padding(top = markerTop)) {
                EssentialStarGraphic(completed, tint,
                    if (todayEssential) "Today’s Essential" else "Essential", marker.diameter)
            }
        } else {
            val dot = Modifier.padding(top = markerTop).size(marker.diameter)
            Spacer(if (completed) dot.background(tint, CircleShape)
                else dot.border(marker.diameter / 4, tint, CircleShape))
        }
    }
}

internal val HomeControlRadius = 12.dp
internal val TaskActionHeight = 26.dp

@Composable
internal fun ThreadRow(
    item: TaskWithRelatedNames,
    scheduleLabel: String,
    linkedNotes: List<NoteWithRelatedNames>,
    onPriorityChange: (String) -> Unit,
    notes: () -> Unit,
    open: () -> Unit,
    project: () -> Unit,
    focus: () -> Unit,
    toggle: () -> Unit,
    nextTask: Task?,
    focusElapsed: String?,
    focusSummary: String?,
    focusProgress: Float?,
    focusPaused: Boolean,
    essential: Boolean,
    editSchedule: () -> Unit,
    projectEmoji: String? = null
) {
    val task = item.task
    val done = task.status == "Done"
    TrailTaskEntry(
        task, open, toggle, nextTask = nextTask,
        focusProgress = focusProgress, focusPaused = focusPaused,
        priority = {
            if (done) PriorityText(task.priority, todayEssential = essential)
            else HomePriorityDropdown(task.priority, todayEssential = essential, onChange = onPriorityChange)
        },
        schedule = {
            if (done) Caption(scheduleLabel, Modifier.weight(1f))
            else TrailScheduleLink(scheduleLabel, editSchedule)
        },
        focusAction = {
            if (!done) {
                if (focusElapsed != null) {
                    val action = if (focusPaused) "Resume" else "Focus"
                    TaskQueueAction("$action · $focusElapsed", onClick = focus)
                } else {
                    TaskFocusButton(iconOnly = true, taskList = true, focus = focus, label = if (essential) "Start" else "Focus")
                }
            }
        },
        todayEssential = essential,
        actions = {
            if (focusSummary != null) Caption(focusSummary)
            if (!LocalCompactHome.current) TaskLinks(item, linkedNotes, project, notes, showAddActions = !done, projectEmoji = projectEmoji)
        }
    )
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
        GlassIconFace { Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
internal fun ThreadIconCompact(label: String, icon: ImageVector, action: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = action),
        contentAlignment = Alignment.Center
    ) {
        GlassIconFace { Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(18.dp)) }
    }
}

internal val LocalThreadFeedback = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun ThreadFeedbackHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { message ->
        val shape = RoundedCornerShape(14.dp)
        val label = message.visuals.actionLabel
        val action: (@Composable () -> Unit)? = label?.let {
            {
                GlassOverlayContent {
                    HapticTextButton(onClick = message::performAction) {
                        Text(it, color = Accent, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        val surface = if (LocalHomeGlass.current) Modifier.threadGlassOverlay(14.dp, Tile)
            else Modifier.border(1.dp, FBorder, shape)
        if (action == null) {
            Surface(
                modifier = Modifier.widthIn(max = 320.dp).then(surface),
                shape = shape,
                color = overlayContainerColor(Tile),
                contentColor = Ink
            ) {
                Text(message.visuals.message, Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    fontFamily = PrimaryFontFamily, fontSize = 14.sp)
            }
        } else Snackbar(
            modifier = surface,
            shape = shape,
            containerColor = overlayContainerColor(Tile),
            contentColor = Ink,
            action = action
        ) {
            Text(message.visuals.message, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun ThreadTheme(feedback: (String) -> Unit, content: @Composable () -> Unit) {
    val typography = Typography().withFontFamily(PrimaryFontFamily)
    val scheme = if (LocalDarkAppearance.current) darkColorScheme(primary = Accent, onPrimary = Paper, surface = Paper, background = Paper, onBackground = Ink, onSurface = Ink, surfaceVariant = Tile, onSurfaceVariant = Muted, outline = Muted, error = RailRed) else lightColorScheme(primary = Accent, onSurface = Ink,
        surface = Paper, background = Paper, onBackground = Ink, outline = Muted)
    val controls = if (LocalHomeGlass.current) scheme.copy(
        primary = Ink, onPrimary = OnFilled, secondary = Ink, onSecondary = OnFilled,
        primaryContainer = Paper, onPrimaryContainer = Ink,
        secondaryContainer = Paper, onSecondaryContainer = Ink
    ) else scheme
    MaterialTheme(colorScheme = controls.withAppearanceColors(), typography = typography) {
        CompositionLocalProvider(
            LocalContentColor provides Ink,
            LocalThreadFeedback provides feedback,
            LocalTextStyle provides TextStyle(fontFamily = PrimaryFontFamily, color = Ink, fontSize = 14.sp),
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
            TaskCheckboxMark(checked, Modifier.clearAndSetSemantics {}, size = TaskListMarkSize)
        }
    }
}

@Composable
internal fun TaskCheckboxMark(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(size * 0.315f)
) {
    Box(
        modifier.size(size)
            .then(if (checked) Modifier.background(ActionFill, shape)
                else Modifier.border(0.5.dp, Muted, shape)),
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
    if (LocalDarkAppearance.current) Color.White.copy(alpha = .18f)
    else Color.Black.copy(alpha = .12f)


@Composable
internal fun TaskFocusButton(iconOnly: Boolean, label: String = "Focus", taskList: Boolean = false, focus: () -> Unit) {
    val radius = if (taskList) TaskListMarkSize * .315f else HomeControlRadius
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(radius))
            .appHapticClickable(role = Role.Button, onClick = focus),
        contentAlignment = Alignment.Center
    ) {
        if (taskList) {
            val face = if (iconOnly) Modifier.size(TaskListMarkSize) else Modifier.heightIn(min = TaskListMarkSize)
            Row(face.glassAwareButtonBackground(radius, Tile, emphasized = false),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                TaskFocusPlayIcon(if (iconOnly) Modifier.semantics { contentDescription = label } else Modifier)
                if (!iconOnly) Text(label, Modifier.padding(end = 6.dp), color = Ink,
                    fontFamily = PrimaryFontFamily, fontSize = 11.sp)
            }
        } else if (iconOnly && LocalHomeGlass.current) {
            GlassIconFace { TaskFocusPlayIcon(Modifier.semantics { contentDescription = label }) }
        } else ThreadGlassPanel(radius) {
            Row(
                Modifier.heightIn(min = ControlPillHeight).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaskFocusPlayIcon(
                    modifier = if (iconOnly) Modifier.semantics { contentDescription = label } else Modifier
                )
                if (!iconOnly) Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun TaskFocusPlayIcon(modifier: Modifier = Modifier) {
    val tint = Ink
    Canvas(modifier.size(TaskFocusIconSize)) {
        val triangle = Path().apply {
            moveTo(size.width * .3f, size.height * .3f)
            quadraticTo(size.width * .3f, size.height * .2f, size.width * .4f, size.height * .264f)
            lineTo(size.width * .69f, size.height * .449f)
            quadraticTo(size.width * .77f, size.height * .5f, size.width * .69f, size.height * .551f)
            lineTo(size.width * .4f, size.height * .736f)
            quadraticTo(size.width * .3f, size.height * .8f, size.width * .3f, size.height * .7f)
            close()
        }
        drawPath(triangle, tint, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}


@Composable
internal fun TaskQueueAction(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (primary) {
            Box(Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill)
                .heightIn(min = ControlPillHeight).padding(horizontal = 8.dp, vertical = TasksActionVerticalPadding),
                contentAlignment = Alignment.Center) {
                Text(label, color = ActionLabel, fontFamily = PrimaryFontFamily, fontSize = 11.sp)
            }
        } else {
            ThreadGlassPanel(HomeControlRadius) {
                Row(
                    Modifier.heightIn(min = ControlPillHeight).padding(horizontal = 8.dp, vertical = TasksActionVerticalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 11.sp)
                    ListLinkArrow(Ink)
                }
            }
        }
    }
}

