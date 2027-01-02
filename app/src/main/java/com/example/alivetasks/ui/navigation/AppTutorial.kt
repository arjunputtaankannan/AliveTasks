package com.example.alivetasks.ui.navigation

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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

internal enum class TutorialControl {
    Library, Date, QuickAdd, Filters, Views, HomeTask, RitualLink, RitualItem, HabitWeek, HabitItem,
    QuoteItem, Theme, SecretsSettings
}

internal class RitualTutorialActions(val label: String, val back: () -> Unit, val done: () -> Unit, val skip: () -> Unit)
internal val LocalRitualTutorial = compositionLocalOf<RitualTutorialActions?> { null }
internal val LocalSecretsQuickAddTutorial = compositionLocalOf { false }

private data class TutorialStep(
    val id: String, val page: ThreadDestination, val control: TutorialControl,
    val title: String, val instruction: String, val requiresHabits: Boolean = false
)

private val publicSteps = listOf(
    TutorialStep("library", ThreadDestination.HOME, TutorialControl.Library,
        "Find your pages", "Tap Library to open the drawer. Tap outside it to return to Home."),
    TutorialStep("dates", ThreadDestination.HOME, TutorialControl.Date,
        "Plan a day or a range", "Tap the date to pick one day or a range. Swipe left or right on Home to move between days."),
    TutorialStep("quick-add", ThreadDestination.HOME, TutorialControl.QuickAdd,
        "Add or search from Home", "Tap + to see what you can add. The search field here searches across the app."),
    TutorialStep("home-reorder", ThreadDestination.HOME, TutorialControl.HomeTask,
        "Reorder your day", "In the default Home list, touch and hold an open task, then drag it up or down. Today’s Essential stays pinned at the top."),
    TutorialStep("home-ritual-history", ThreadDestination.HOME, TutorialControl.RitualItem,
        "Open a ritual’s history", "Touch and hold a Daily Ritual card to open its monthly history. If you use the list layout, tap the ritual name.", requiresHabits = true),
    TutorialStep("home-ritual-link", ThreadDestination.HOME, TutorialControl.RitualLink,
        "Jump to Rituals", "Tap the Daily Rituals heading on Home to open the Rituals page and see your rituals together.", requiresHabits = true),
    TutorialStep("tasks", ThreadDestination.TASKS, TutorialControl.Views,
        "Switch task views", "Swipe across the list or tap a bottom tab. Tap the collapsed tab to expand it while you’re scrolled down."),
    TutorialStep("task-filters", ThreadDestination.TASKS, TutorialControl.Filters,
        "Save a task view", "Use Sort & filter to try a view. Save it with a name if you want to load it again. The date picker is separate."),
    TutorialStep("projects", ThreadDestination.PROJECTS, TutorialControl.Filters,
        "Organize your projects", "Open Sort & filter to change or save your view. Touch and hold a project to select it, then tap more projects to act on them together."),
    TutorialStep("notes", ThreadDestination.NOTES, TutorialControl.QuickAdd,
        "Link a note to your work", "In Add note, you can choose a type and color or link a project and tasks. A note can link to tasks from different projects."),
    TutorialStep("note-filters", ThreadDestination.NOTES, TutorialControl.Filters,
        "Find notes on this page", "Use Sort & filter to narrow the list. Save a view to return to the same filters later."),
    TutorialStep("habits", ThreadDestination.HABITS, TutorialControl.HabitWeek,
        "Track your week", "Tap the week label to jump to another week, or swipe the list to move one week at a time. Use the archive icon to switch lists. Below your active rituals, tap a heatmap day for its total or swipe for another three months."),
    TutorialStep("habit-history", ThreadDestination.HABITS, TutorialControl.HabitItem,
        "Open a ritual’s check-in history", "Tap today’s cell on the list for a quick check-in. Earlier days ask you to confirm. Tap the ritual name to open its calendar, check-in trends, and streak summary."),
    TutorialStep("quotes", ThreadDestination.QUOTES, TutorialControl.Views,
        "Find your quote collection", "Open Quotes from Library to browse the collection that supplies the daily quote on Home. Switch between Quotes and Books using the bottom tabs."),
    TutorialStep("quote-edit", ThreadDestination.QUOTES, TutorialControl.QuoteItem,
        "Edit a quote or connect it to a book", "Tap a quote to edit it or choose its book. The three-dot menu also lets you delete it."),
    TutorialStep("quote-add", ThreadDestination.QUOTES, TutorialControl.QuickAdd,
        "Add and search in the current tab", "Use + on Quotes to add a quote, or on Books to add a book. Search from + looks in the tab you’re viewing."),
    TutorialStep("settings", ThreadDestination.SETTINGS, TutorialControl.Theme,
        "Make the app yours", "Choose a theme in Appearance. Scroll down to set your launch page or manage project and note templates.")
)

private const val SecretsAccessStepId = "secrets-access"
private val secretsStep = TutorialStep("secrets", ThreadDestination.SECRET_VAULT, TutorialControl.QuickAdd,
    "Add a pair or a secret group", "Tap + and choose New pair to save fields such as a login, link, or contact. Choose New secret group to organize related pairs. Search here looks in the current Secrets view.")
private val secretsSettingsStep = TutorialStep("secrets-settings", ThreadDestination.SECRET_VAULT, TutorialControl.SecretsSettings,
    "Control where Secrets appears", "Open Alive Secrets settings to manage groups and choose whether Secrets appears in Library and Home search. When you hide it from Library, press and hold Library to open it again.")

private fun tutorialSeenKey(page: ThreadDestination) =
    if (page == ThreadDestination.SECRET_VAULT) "seen_SECRET_VAULT_quick_add" else "seen_${page.name}"

private val ThreadDestination.tutorialLabel: String
    get() = when (this) {
        ThreadDestination.HOME -> "HOME"
        ThreadDestination.TASKS -> "TASKS"
        ThreadDestination.SECRET_VAULT -> "ALIVE SECRETS"
        else -> routeName.uppercase()
    }

private data class TutorialTarget(val owner: Any, val bounds: Rect, val tryAction: (() -> Unit)?)
private val LocalTutorialBounds = compositionLocalOf<MutableMap<TutorialControl, TutorialTarget>?> { null }
internal val tutorialInProgress: Boolean
    @Composable get() = LocalTutorialBounds.current != null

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
    showSecretsInLibrary: Boolean,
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
    val steps = remember(habitsEnabled) {
        publicSteps.filter { habitsEnabled || (it.page != ThreadDestination.HABITS && !it.requiresHabits) }
    }
    val secretsAccessStep = TutorialStep(SecretsAccessStepId, ThreadDestination.HOME, TutorialControl.Library,
        "Open Alive Secrets",
        if (showSecretsInLibrary) "Open Library and choose Alive Secrets. If you hide Secrets in its settings, press and hold Library to open it again."
        else "Alive Secrets is hidden from Library. Press and hold Library to open it, then unlock as usual.")
    val secretsSteps = listOf(secretsStep, secretsSettingsStep)
    val pageSteps = steps + secretsSteps
    val destination = routes.current.destination
    val page = if (destination == ThreadDestination.BOOKS) ThreadDestination.QUOTES else destination
    val anchors = remember(routes.encoded) { mutableStateMapOf<TutorialControl, TutorialTarget>() }
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    var practicing by rememberSaveable { mutableStateOf(false) }
    var returnRoutes by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    var replaying by rememberSaveable { mutableStateOf(false) }
    var startupHandled by rememberSaveable { mutableStateOf(false) }
    var suppressPage by rememberSaveable { mutableStateOf<String?>(null) }
    val startup = returnRoutes != null
    val replaySteps = steps + secretsAccessStep + secretsSteps
    val active = (if (replaying) replaySteps else pageSteps).firstOrNull { it.id == activeId }
    val canGuideSecrets = page != ThreadDestination.SECRET_VAULT || anchors.containsKey(TutorialControl.QuickAdd)

    fun goTo(step: TutorialStep) {
        activeId = step.id
        practicing = false
        if (destination == step.page && routes.current.argument == null) {
            changeRoutes(routes)
            return
        }
        changeRoutes(if (step.page == ThreadDestination.HOME) ThreadRouteStack.home()
            else ThreadRouteStack.of(ThreadRoute.of(ThreadDestination.HOME), ThreadRoute.of(step.page)))
    }
    fun markSeen(page: ThreadDestination) { prefs.edit().putBoolean(tutorialSeenKey(page), true).apply() }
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
        replaying = false
    }

    LaunchedEffect(page, activeId, canStart, canGuideSecrets, ordinaryLaunch, habitsEnabled, replayRequested, replaying, practicing) {
        if (replaying && practicing && active?.id == secretsAccessStep.id && page == ThreadDestination.SECRET_VAULT) {
            goTo(secretsStep)
            return@LaunchedEffect
        }
        if (replaying && active?.page == ThreadDestination.SECRET_VAULT && page == ThreadDestination.HOME) {
            goTo(secretsAccessStep)
            return@LaunchedEffect
        }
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
            replaying = true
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
        if (page == null || prefs.getBoolean(tutorialSeenKey(page), false)) return@LaunchedEffect
        val first = if (page == ThreadDestination.SECRET_VAULT) secretsStep else steps.firstOrNull { it.page == page }
        activeId = first?.id
    }

    val pageReady = page == active?.page && canStart
    val waitingForUnlock = replaying && active?.page == ThreadDestination.SECRET_VAULT &&
        page == ThreadDestination.SECRET_VAULT && !canGuideSecrets && !practicing
    val visible = active != null && ((practicing || pageReady) && canGuideSecrets || waitingForUnlock)
    val modal = visible && !practicing && !waitingForUnlock
    val awaitingPageGuide = page != null && !prefs.getBoolean(tutorialSeenKey(page), false) &&
        (page == ThreadDestination.SECRET_VAULT || steps.any { it.page == page })
    val practicingRitual = practicing &&
        (active?.control == TutorialControl.HabitItem || active?.control == TutorialControl.RitualItem)
    val sequence = when {
        replaying -> replaySteps
        startup -> steps
        else -> pageSteps.filter { it.page == active?.page }
    }
    val index = sequence.indexOfFirst { it.id == activeId }
    fun advance() {
        val current = active ?: return
        val next = sequence.getOrNull(index + 1)
        if (next == null) finish(skip = false)
        else {
            if (next.page != current.page) markSeen(current.page)
            goTo(next)
        }
    }
    CompositionLocalProvider(
        LocalTutorialBounds provides anchors.takeIf { active != null || awaitingPageGuide },
        LocalRitualTutorial provides if (practicingRitual && active != null) RitualTutorialActions(
            label = if (active.control == TutorialControl.HabitItem) "Rituals · 3 of 3" else "Daily rituals",
            back = { goTo(active) }, done = ::advance, skip = { finish(skip = true) }
        ) else null,
        LocalSecretsQuickAddTutorial provides (practicing && active == secretsStep && page == ThreadDestination.SECRET_VAULT)
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().then(if (modal) Modifier.clearAndSetSemantics {} else Modifier)) { content() }
            if (visible && active != null) {
                val target = anchors[active.control]
                val habitControlMissing = active.page == ThreadDestination.HABITS && target == null
                val opensRitualDetail = active.control == TutorialControl.HabitItem && target?.tryAction != null
                BackHandler(enabled = modal) { finish(skip = true) }
                TutorialOverlay(
                    step = active, bounds = target?.bounds,
                    index = index, total = sequence.size + if (!startup && !replaying && active.page == ThreadDestination.HABITS) 1 else 0,
                    practicing = practicing, waitingForUnlock = waitingForUnlock,
                    canPractice = !habitControlMissing,
                    practice = {
                        practicing = true
                        if (active.id != secretsAccessStep.id || showSecretsInLibrary) target?.tryAction?.invoke()
                    },
                    returnToGuide = {
                        goTo(active)
                    },
                    previous = { sequence.getOrNull(index - 1)?.let(::goTo) },
                    next = {
                        if (opensRitualDetail && !practicing) {
                            practicing = true
                            target?.tryAction?.invoke()
                        } else advance()
                    },
                    skip = { finish(skip = true) }
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.RitualDetailTutorialOverlay(
    label: String, practicing: Boolean, practice: () -> Unit, returnToGuide: () -> Unit,
    back: () -> Unit, done: () -> Unit, skip: () -> Unit
) {
    val step = TutorialStep(
        "ritual-detail", ThreadDestination.HABITS, TutorialControl.HabitItem,
        "Explore ritual history",
        "Swipe the calendar to change months, or tap a date to check in or undo. Swipe the trend chart to switch periods, or tap a bar to see its total."
    )
    TutorialOverlay(
        step = step, bounds = null, index = 2, total = 3, practicing = practicing,
        waitingForUnlock = false, canPractice = true, practice = practice, returnToGuide = returnToGuide,
        previous = back, next = done, skip = skip, caption = label
    )
}

@Composable
private fun BoxScope.TutorialOverlay(
    step: TutorialStep, bounds: Rect?, index: Int, total: Int, practicing: Boolean,
    waitingForUnlock: Boolean, canPractice: Boolean,
    practice: () -> Unit, returnToGuide: () -> Unit, previous: () -> Unit, next: () -> Unit, skip: () -> Unit,
    caption: String? = null
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    var pageHeight by remember { mutableIntStateOf(0) }
    val currentPractice by rememberUpdatedState(practice)
    val placeAtTop = when {
        waitingForUnlock -> true
        bounds != null -> bounds.center.y - origin.y > pageHeight / 2f
        else -> step.control == TutorialControl.Views || step.control == TutorialControl.QuickAdd
    }
    Box(Modifier.matchParentSize().onGloballyPositioned {
        origin = it.positionInWindow()
        pageHeight = it.size.height
    }) {
        if (!practicing && !waitingForUnlock) {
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
        ThreadOverlaySurface(
            Modifier.align(if (placeAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                .safeDrawingPadding().padding(16.dp).widthIn(max = 480.dp).fillMaxWidth()
                .semantics { paneTitle = "Tutorial" },
            radius = 18.dp, color = Paper, tonalElevation = 4.dp, shadowElevation = 8.dp
        ) {
            if (waitingForUnlock) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Caption("Unlock Alive Secrets to continue", Modifier.weight(1f))
                    HapticTextButton(onClick = skip) { Text("Skip Secrets", color = Ink) }
                }
            } else if (practicing) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    TutorialPracticeActions(step.title, if (index + 1 == total) "Done" else "Next", returnToGuide, next)
                    if (step.control == TutorialControl.HomeTask || step.id == SecretsAccessStepId) {
                        BodyCaption(step.instruction, Modifier.padding(bottom = 8.dp))
                    }
                }
            } else {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Caption(caption ?: if (total > 1) "${step.page.tutorialLabel} · ${index + 1} OF $total"
                        else "${step.page.tutorialLabel} · QUICK TOUR")
                    Text(step.title, Modifier.semantics { heading() }, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 22.sp)
                    BodyCaption(step.instruction)
                    if (!canPractice) {
                        BodyCaption("Once a ritual appears in this view, you can try this here.")
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        HapticTextButton(onClick = skip) { Text("Skip", color = Muted) }
                        if (index > 0) HapticTextButton(onClick = previous, modifier = Modifier.widthIn(min = BackButtonMinWidth)) {
                            Text("Back", color = Ink)
                        }
                        Spacer(Modifier.weight(1f))
                        if (canPractice) HapticTextButton(onClick = practice) { Text("Try it", color = Ink) }
                        HapticTextButton(primary = true, onClick = next) {
                            Text(if (index + 1 == total) "Done" else "Next", color = if (LocalHomeGlass.current) ActionLabel else Ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TutorialPracticeActions(title: String, completionLabel: String, back: () -> Unit, done: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Caption(title, Modifier.weight(1f))
        HapticTextButton(onClick = back) { Text("Back to guide", color = Ink) }
        HapticTextButton(primary = true, onClick = done) { Text(completionLabel, color = if (LocalHomeGlass.current) ActionLabel else Ink) }
    }
}
