package com.example.alivetasks.ui.navigation

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*

internal enum class TutorialControl { Library, Date, QuickAdd, Filters, Views, HabitWeek, Theme }

private data class TutorialStep(
    val id: String, val page: ThreadDestination, val control: TutorialControl,
    val title: String, val instruction: String
)

private val publicSteps = listOf(
    TutorialStep("library", ThreadDestination.HOME, TutorialControl.Library,
        "Find your pages", "Tap Library to open the drawer. Tap outside it to return to Home."),
    TutorialStep("dates", ThreadDestination.HOME, TutorialControl.Date,
        "Plan a day or a range", "Tap the date. Pick one day or tap two dates to see the tasks in that range."),
    TutorialStep("quick-add", ThreadDestination.HOME, TutorialControl.QuickAdd,
        "Add or search from Home", "Tap + to see what you can add. The search field here searches across the app."),
    TutorialStep("tasks", ThreadDestination.TASKS, TutorialControl.Views,
        "Switch task views", "Tap a tab or swipe across the list. Use Today for today’s tasks or Inbox for unscheduled tasks."),
    TutorialStep("projects", ThreadDestination.PROJECTS, TutorialControl.Filters,
        "Organize your projects", "Open Sort & filter to change the view or save it. Tap a project to see its tasks and milestones."),
    TutorialStep("notes", ThreadDestination.NOTES, TutorialControl.QuickAdd,
        "Capture a note", "Tap + and choose Add note. In the editor you can choose a note type, pick a color, or link a project."),
    TutorialStep("habits", ThreadDestination.HABITS, TutorialControl.HabitWeek,
        "Review a habit week", "Tap the week to jump to another week, or swipe across the page to move one week at a time."),
    TutorialStep("quotes", ThreadDestination.QUOTES, TutorialControl.Views,
        "Browse quotes and books", "Use the bottom tabs to switch between Quotes and Books. The + menu follows the tab you’re on."),
    TutorialStep("settings", ThreadDestination.SETTINGS, TutorialControl.Theme,
        "Make the app yours", "Choose a theme in Appearance. Scroll down to set your launch page or manage project and note templates.")
)

private val secretsStep = TutorialStep("secrets", ThreadDestination.SECRET_VAULT, TutorialControl.QuickAdd,
    "Organize Alive Secrets", "Tap + to see the options for a new pair or group. Search here stays within Alive Secrets.")

private data class TutorialTarget(val owner: Any, val bounds: Rect, val tryAction: (() -> Unit)?)
private val LocalTutorialBounds = compositionLocalOf<MutableMap<TutorialControl, TutorialTarget>?> { null }

@Composable
internal fun Modifier.tutorialAnchor(control: TutorialControl, tryAction: (() -> Unit)? = null): Modifier {
    val anchors = LocalTutorialBounds.current ?: return this
    val owner = remember(anchors, control) { Any() }
    val currentAction by rememberUpdatedState(tryAction)
    val action = remember(owner, tryAction != null) {
        if (tryAction == null) null else ({ currentAction?.invoke(); Unit })
    }
    DisposableEffect(owner) {
        onDispose { if (anchors[control]?.owner == owner) anchors.remove(control) }
    }
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        if (bounds.width > 0f && bounds.height > 0f) anchors[control] = TutorialTarget(owner, bounds, action)
        else if (anchors[control]?.owner == owner) anchors.remove(control)
    }
}

@Composable
internal fun AppTutorialHost(
    routes: ThreadRouteStack,
    changeRoutes: (ThreadRouteStack) -> Unit,
    habitsEnabled: Boolean,
    ordinaryLaunch: Boolean,
    canStart: Boolean,
    replayRequested: Boolean,
    consumeReplay: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("app_tutorial", Context.MODE_PRIVATE) }
    val freshInstall = remember(context) {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }
            .getOrNull()?.let { it.firstInstallTime == it.lastUpdateTime } == true
    }
    val steps = remember(habitsEnabled) { publicSteps.filter { habitsEnabled || it.page != ThreadDestination.HABITS } }
    val destination = routes.current.destination
    val page = if (destination == ThreadDestination.BOOKS) ThreadDestination.QUOTES else destination
    val anchors = remember(routes.encoded) { mutableStateMapOf<TutorialControl, TutorialTarget>() }
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    var practicing by rememberSaveable { mutableStateOf(false) }
    var returnRoutes by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    var startupHandled by rememberSaveable { mutableStateOf(false) }
    var suppressPage by rememberSaveable { mutableStateOf<String?>(null) }
    val startup = returnRoutes != null
    val active = (steps + secretsStep).firstOrNull { it.id == activeId }
    val canGuideSecrets = page != ThreadDestination.SECRET_VAULT || anchors.containsKey(TutorialControl.QuickAdd)

    fun goTo(step: TutorialStep) {
        activeId = step.id
        practicing = false
        if (page == step.page) {
            changeRoutes(routes)
            return
        }
        changeRoutes(if (step.page == ThreadDestination.HOME) ThreadRouteStack.home()
            else ThreadRouteStack.of(ThreadRoute.of(ThreadDestination.HOME), ThreadRoute.of(step.page)))
    }
    fun markSeen(page: ThreadDestination) { prefs.edit().putBoolean("seen_${page.name}", true).apply() }
    fun finish(skip: Boolean) {
        if (startup) {
            if (!skip) active?.let { markSeen(it.page) }
            prefs.edit().putBoolean("welcome_finished", true).apply()
            returnRoutes?.map(ThreadRoute::parse)?.takeIf { it.isNotEmpty() }?.let {
                if (skip) suppressPage = if (it.last().destination == ThreadDestination.BOOKS) ThreadDestination.QUOTES.name
                    else it.last().destination?.name
                changeRoutes(ThreadRouteStack.of(*it.toTypedArray()))
            }
        } else active?.let { markSeen(it.page) }
        activeId = null
        practicing = false
        returnRoutes = null
    }

    LaunchedEffect(page, activeId, canStart, canGuideSecrets, ordinaryLaunch, habitsEnabled, replayRequested) {
        if (!canStart || !canGuideSecrets) return@LaunchedEffect
        if (activeId != null && active == null) {
            finish(skip = true)
            return@LaunchedEffect
        }
        if (activeId != null) return@LaunchedEffect
        if (replayRequested) {
            consumeReplay()
            startupHandled = true
            suppressPage = null
            returnRoutes = ArrayList(routes.entries.map { it.encoded })
            goTo(steps.first())
            return@LaunchedEffect
        }
        if (suppressPage != null) {
            if (suppressPage == page?.name) return@LaunchedEffect
            suppressPage = null
        }
        if (!startupHandled) {
            startupHandled = true
            if (ordinaryLaunch && freshInstall && !prefs.getBoolean("welcome_finished", false)) {
                returnRoutes = ArrayList(routes.entries.map { it.encoded })
                goTo(steps.first())
                return@LaunchedEffect
            }
        }
        if (page == null || prefs.getBoolean("seen_${page.name}", false)) return@LaunchedEffect
        val first = if (page == ThreadDestination.SECRET_VAULT) secretsStep else steps.firstOrNull { it.page == page }
        activeId = first?.id
    }

    val visible = active != null && (practicing || page == active.page) && canGuideSecrets
    val modal = visible && !practicing
    val awaitingPageGuide = page != null && !prefs.getBoolean("seen_${page.name}", false) &&
        (page == ThreadDestination.SECRET_VAULT || steps.any { it.page == page })
    CompositionLocalProvider(LocalTutorialBounds provides anchors.takeIf { active != null || awaitingPageGuide }) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().then(if (modal) Modifier.clearAndSetSemantics {} else Modifier)) { content() }
            if (visible && active != null) {
                val sequence = if (startup) steps else (steps + secretsStep).filter { it.page == active.page }
                val index = sequence.indexOf(active)
                val target = anchors[active.control]
                BackHandler(enabled = modal) { finish(skip = true) }
                TutorialOverlay(
                    step = active, bounds = target?.bounds,
                    index = index, total = sequence.size, practicing = practicing,
                    practice = {
                        practicing = true
                        target?.tryAction?.invoke()
                    },
                    returnToGuide = {
                        goTo(active)
                    },
                    previous = { sequence.getOrNull(index - 1)?.let(::goTo) },
                    next = {
                        val next = sequence.getOrNull(index + 1)
                        if (next == null) finish(skip = false)
                        else {
                            if (next.page != active.page) markSeen(active.page)
                            goTo(next)
                        }
                    },
                    skip = { finish(skip = true) }
                )
            }
        }
    }
}

@Composable
private fun BoxScope.TutorialOverlay(
    step: TutorialStep, bounds: Rect?, index: Int, total: Int, practicing: Boolean,
    practice: () -> Unit, returnToGuide: () -> Unit, previous: () -> Unit, next: () -> Unit, skip: () -> Unit
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    var pageHeight by remember { mutableIntStateOf(0) }
    val currentPractice by rememberUpdatedState(practice)
    val placeAtTop = if (bounds != null) bounds.center.y - origin.y > pageHeight / 2f
        else step.control == TutorialControl.Views || step.control == TutorialControl.QuickAdd
    Box(Modifier.matchParentSize().onGloballyPositioned {
        origin = it.positionInWindow()
        pageHeight = it.size.height
    }) {
        if (!practicing) {
            Canvas(Modifier.matchParentSize().pointerInput(bounds, origin) {
                detectTapGestures { point ->
                    val hole = bounds?.translate(-origin.x, -origin.y)?.inflate(5.dp.toPx())
                    if (hole?.contains(point) == true) currentPractice()
                }
            }
                .clearAndSetSemantics {}) {
                val hole = bounds?.translate(-origin.x, -origin.y)?.inflate(5.dp.toPx())
                if (hole == null) drawRect(Color.Black.copy(alpha = .58f))
                else {
                    val radius = CornerRadius(12.dp.toPx())
                    val overlay = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(Offset.Zero, size))
                        addRoundRect(RoundRect(hole, radius))
                    }
                    drawPath(overlay, Color.Black.copy(alpha = .58f))
                    drawRoundRect(Color.White, hole.topLeft, Size(hole.width, hole.height), radius, style = Stroke(2.dp.toPx()))
                }
            }
        }
        Surface(
            Modifier.align(if (placeAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                .safeDrawingPadding().padding(16.dp).widthIn(max = 480.dp).fillMaxWidth()
                .semantics { paneTitle = "Tutorial" },
            shape = RoundedCornerShape(18.dp), color = Paper, tonalElevation = 4.dp, shadowElevation = 8.dp
        ) {
            if (practicing) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Caption(step.title, Modifier.weight(1f))
                    HapticTextButton(onClick = returnToGuide) { Text("Back to guide", color = Ink) }
                    HapticTextButton(onClick = next) { Text(if (index + 1 == total) "Done" else "Next", color = Ink) }
                }
            } else {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Caption(if (total > 1) "GUIDED TOUR · ${index + 1} OF $total" else "QUICK TOUR")
                    Text(step.title, Modifier.semantics { heading() }, color = Ink, fontFamily = ManropeFamily, fontSize = 22.sp)
                    BodyCaption(step.instruction)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        HapticTextButton(onClick = skip) { Text("Skip", color = Muted) }
                        if (index > 0) HapticTextButton(onClick = previous) { Text("Back", color = Ink) }
                        Spacer(Modifier.weight(1f))
                        HapticTextButton(onClick = practice) { Text("Try it", color = Ink) }
                        HapticTextButton(onClick = next) { Text(if (index + 1 == total) "Done" else "Next", color = Ink) }
                    }
                }
            }
        }
    }
}
