package com.example.alivetasks.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.crypto.FieldType
import com.example.alivetasks.data.crypto.SecretField
import com.example.alivetasks.data.crypto.SecretKind
import com.example.alivetasks.data.crypto.VaultSecret
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.habits.RitualCards
import com.example.alivetasks.ui.home.DayPlan
import com.example.alivetasks.ui.projects.HomeFocusProjectCard
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.reminder.MockCallScreen
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.projects.ProjectProgress
import com.example.alivetasks.ui.projects.ProjectMilestoneTrail
import com.example.alivetasks.ui.habits.RitualActivityHeatmap
import com.example.alivetasks.ui.habits.RitualWeekCard
import com.example.alivetasks.ui.habits.habitWeekStart
import com.example.alivetasks.ui.home.DayToolbarAction
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.HorizontalDivider
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.data.profile.ProfileQrField
import com.example.alivetasks.ui.navigation.LibraryBack
import com.example.alivetasks.ui.navigation.LibraryDrawerContent
import com.example.alivetasks.ui.navigation.LibraryDrawerLayout
import com.example.alivetasks.ui.settings.TemplatePage
import com.example.alivetasks.ui.settings.TemplateRow
import com.example.alivetasks.ui.settings.TemplateTypeRow
import com.example.alivetasks.ui.home.popups.HomePlusSize
import com.example.alivetasks.ui.home.popups.SolidPlusButton
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionChecklistItem
import com.example.alivetasks.ui.library.CollectionEntryRow
import com.example.alivetasks.ui.library.CollectionOverview
import com.example.alivetasks.ui.library.CollectionSelection
import com.example.alivetasks.ui.navigation.LibraryTrigger
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import com.example.alivetasks.ui.navigation.FloatingViewDock
import com.example.alivetasks.ui.navigation.FloatingViewTab
import com.example.alivetasks.ui.library.CollectionSortButton
import com.example.alivetasks.ui.library.LibraryCollectionKind
import com.example.alivetasks.ui.library.viewTabs
import com.example.alivetasks.ui.quotes.DailyQuoteText
import com.example.alivetasks.ui.quotes.HomeQuote
import com.example.alivetasks.ui.quotes.DayQuote
import com.example.alivetasks.ui.quotes.QuoteOptionsRow
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.ui.vault.SecretCard
import java.time.LocalDate

@Composable
internal fun WelcomePreview(feature: WelcomeFeature, modifier: Modifier, onHoldChanged: (Boolean) -> Unit) {
    WelcomePreviewFrame(feature, modifier, onHoldChanged)
}

@Composable
internal fun WelcomeGlassAppearance(content: @Composable () -> Unit) {

    val resources = LocalContext.current.resources
    val wallpaper = remember(resources) { welcomeGlassWallpaper(resources) }
    val placement = remember { mutableStateOf<WallpaperPlacement?>(null) }
    CompositionLocalProvider(
        LocalHomeGlass provides true,
        LocalDarkAppearance provides useDarkGlass(wallpaper, WelcomeGlassOpacity),
        LocalGlassBackground provides GlassBackground.OCEAN,
        LocalGlassWallpaper provides wallpaper,
        LocalGlassWallpaperSelected provides true,
        LocalWallpaperPlacement provides placement,
        LocalWallpaperOpacity provides WelcomeGlassOpacity,
        LocalGlassFinish provides WelcomeGlassFinish,
        LocalOverlayGlassFinish provides WelcomeOverlayFinish,
        LocalOverlayWallpaperOpacity provides WelcomeOverlayOpacity,
        LocalOverlayFrostedWallpaper provides rememberFrostedWallpaper(wallpaper, WelcomeOverlayFinish),
        LocalFrostedWallpaper provides rememberFrostedWallpaper(wallpaper, WelcomeGlassFinish)
    ) {
        content()
    }
}

@Composable
private fun WelcomePreviewFrame(feature: WelcomeFeature, modifier: Modifier, onHoldChanged: (Boolean) -> Unit) {
    val holdChanged = rememberUpdatedState(onHoldChanged)
    val shape = RoundedCornerShape(20.dp)
    val glass = LocalHomeGlass.current
    val frameBorder = Modifier.border(1.dp, if (glass) Ink.copy(alpha = .15f) else FBorder, shape)
    val frameBackground = if (glass) Modifier else Modifier.dayHomeBackground()
    Box(modifier.fillMaxWidth().clip(shape).then(frameBackground)
        .then(frameBorder).clearAndSetSemantics {
            contentDescription = when (feature) {
                WelcomeFeature.Reminders -> "Sample incoming reminder call for Send the first draft, with Decline and Answer. Reminders can also appear as an alarm or notification."
                WelcomeFeature.Habits -> "Sample Rituals screen with progress rings, weekly check-ins, and an activity heatmap."
                else -> "Sample ${feature.previewTitle} screen"
            }
        }) {
        val showQuickAdd = feature !in setOf(
            WelcomeFeature.QuickAdd, WelcomeFeature.Reminders, WelcomeFeature.Drawer, WelcomeFeature.ProjectDetail
        )
        if (feature == WelcomeFeature.Reminders) ReminderPreview()
        else if (feature == WelcomeFeature.Drawer) DrawerPreview()
        else if (feature == WelcomeFeature.ProjectDetail) ProjectDetailPreview()
        else Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = false)
                .padding(horizontal = PageHorizontalInset, vertical = PageControlsTopPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            run {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    if (feature == WelcomeFeature.Templates) LibraryBack("← SETTINGS", back = {})
                    else LibraryTrigger(onClick = {})
                    if (feature == WelcomeFeature.Habits) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CollectionSortButton("Week 24, 2026", ModernIcons.RoundedCalendar) {}
                            Box(Modifier.dayHomeGlass(HomeControlRadius, Tile).padding(8.dp)) {
                                Icon(ModernIcons.Archive, null, Modifier.size(16.dp), tint = Ink)
                            }
                        }
                    } else if (feature == WelcomeFeature.Notes || feature == WelcomeFeature.Projects) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CollectionSortButton(
                                if (feature == WelcomeFeature.Notes) "Edited date" else "Target date",
                                ModernIcons.RoundedCalendar
                            ) {}
                            CollectionSortButton(compact = true) {}
                        }
                    } else if (feature == WelcomeFeature.Secrets) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CollectionSortButton {}
                            CollectionSortButton("Alive Secrets settings", ModernIcons.RoundedSettings, compact = true) {}
                        }
                    } else if (feature == WelcomeFeature.Plan ||
                        feature == WelcomeFeature.QuickAdd) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.dayHomeGlass(HomeControlRadius, Tile, balanceReflection = true)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val todayLabel = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"))
                                Text("TODAY, ${todayLabel.uppercase()}", Modifier.weight(1f, fill = false),
                                    color = Ink, fontFamily = SecondaryFontFamily, fontSize = 11.sp, maxLines = 1)
                                Icon(ModernIcons.ChevronDown, null, Modifier.size(16.dp), tint = Muted)
                            }
                            CollectionSortButton(compact = true) {}
                        }
                    }
                }
            }
            when (feature) {
                WelcomeFeature.Plan -> PlanPreview()
                WelcomeFeature.Reminders -> Unit
                WelcomeFeature.Habits -> HabitsPreview()
                WelcomeFeature.Projects -> ProjectsPreview()
                WelcomeFeature.ProjectDetail -> Unit
                WelcomeFeature.Notes -> NotesPreview()
                WelcomeFeature.Quotes -> QuotesPreview()
                WelcomeFeature.Drawer -> Unit
                WelcomeFeature.Templates -> TemplatesPreview()
                WelcomeFeature.QuickAdd -> PlanPreview()
                WelcomeFeature.Secrets -> SecretsPreview()
            }
        }
        if (feature == WelcomeFeature.QuickAdd) TaskQuickAddPreview(Modifier.align(Alignment.BottomCenter))
        val tabs = when (feature) {
            WelcomeFeature.Projects -> LibraryCollectionKind.Projects.viewTabs()
            WelcomeFeature.Notes -> LibraryCollectionKind.Notes.viewTabs()
            WelcomeFeature.Quotes -> listOf(
                FloatingViewTab("Quotes", "Quotes", ModernIcons.RoundedQuote, ModernIcons.RoundedQuote),
                FloatingViewTab("Books", "Books", ModernIcons.RoundedBook, ModernIcons.RoundedBook)
            )
            WelcomeFeature.Templates -> listOf(
                FloatingViewTab(TemplatePage.PROJECT.name, TemplatePage.PROJECT.title, ModernIcons.ProjectTemplate, ModernIcons.FolderFilled),
                FloatingViewTab(TemplatePage.NOTE.name, TemplatePage.NOTE.title, ModernIcons.NoteTemplate, ModernIcons.NoteTemplateFilled)
            )
            else -> emptyList()
        }
        if (tabs.isNotEmpty()) {
            FloatingViewDock(tabs, selectedId = when (feature) {
                WelcomeFeature.Notes -> "All"
                else -> tabs.first().id
            },
                scrollState = rememberLazyListState(), choose = {})
        }
        if (showQuickAdd) {
            SolidPlusButton("Quick Add", modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
                size = HomePlusSize, onClick = {})
        }
        // The sample rows stay inert while the user swipes the welcome pager.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                holdChanged.value(true)
                try {
                    waitForUpOrCancellation()?.consume()
                } finally {
                    holdChanged.value(false)
                }
            }
        })
    }
}

@Composable
private fun PlanPreview() {
    val essential = remember { Task("preview-essential", "Sketch the first idea", priority = TaskPriority.Essential.label) }
    val nextTask = remember {
        Task("preview-next", "Gather references", priority = TaskPriority.ShouldDo.label)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { DayThreadHeading("A new day.") }
        Column(horizontalAlignment = Alignment.End) {
            Heading("0/2")
            Caption("DONE")
        }
    }
    DayProgress(done = 0, total = 2)
    HomeQuote(DayQuote("preview-home-quote", "A small start still changes the shape of the day.", "Field Notes"))
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val plan = remember(context, today) {
        DayPlan(context.getSharedPreferences("welcome_preview", android.content.Context.MODE_PRIVATE), today)
    }
    val rituals = remember {
        listOf(
            Habit("welcome-water", "Fill the water bottle", emoji = "💧"),
            Habit("welcome-read", "Read for 10 minutes", emoji = "📖")
        )
    }
    RitualCards(rituals, today, plan, history = {}, update = {}, toggle = {})
    val focusProject = remember {
        ProjectWithStats(
            project = Project(id = "welcome-project", name = "Launch plan", colorHex = "#2C8878"),
            totalTasks = 4,
            completedTasks = 2,
            milestones = listOf(ProjectMilestone(id = "welcome-draft", projectId = "welcome-project", title = "First draft"))
        )
    }
    HomeFocusProjectCard(focusProject, open = {})
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Row(Modifier.height(38.dp).clip(RoundedCornerShape(12.dp))
            .dayHomeGlass(12.dp, Tile, balanceReflection = true).padding(horizontal = 3.dp)) {
            DayToolbarAction("Overdue", ModernIcons.Clock, 36.dp, count = 0, countColor = RailRed) {}
            DayToolbarAction("Inbox", ModernIcons.Inbox, 36.dp, count = 1) {}
            DayToolbarAction("Switch to calendar timeline", ModernIcons.RoundedCalendar, 36.dp) {}
        }
    }
    TrailTaskEntry(essential, open = {}, toggle = {}, todayEssential = true, titleEnabled = false,
        priority = { PriorityText(essential.priority, todayEssential = true) },
        schedule = {
            Spacer(Modifier.weight(1f))
            Caption("9:30 AM")
        },
        focusAction = { TaskFocusButton(iconOnly = true) {} }, actions = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f)) {
                    TaskRecordLink("Launch plan", ModernIcons.Project, null, "#2C8878", "Open project", {}, compact = true)
                }
                Box(Modifier.weight(1f)) {
                    TaskRecordLink("Add a note", ModernIcons.RoundedNote, null, null, "Add a note", {}, compact = true)
                }
            }
        })
    TrailTaskEntry(nextTask, open = {}, toggle = {}, titleEnabled = false,
        priority = { PriorityText(nextTask.priority) },
        schedule = {
            Spacer(Modifier.weight(1f))
            Caption("10:30 AM")
        },
        focusAction = { TaskFocusButton(iconOnly = true) {} },
        actions = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f)) {
                    TaskRecordLink("Launch plan", ModernIcons.Project, null, "#2C8878", "Open project", {}, compact = true)
                }
                Box(Modifier.weight(1f)) {
                    TaskRecordLink("Add a note", ModernIcons.RoundedNote, null, null, "Add a note", {}, compact = true)
                }
            }
        })
}

@Composable
private fun ReminderPreview() {
    MockCallScreen(
        title = "Send the first draft",
        description = "Attach the outline and send it to the team.",
        type = "TASK",
        priority = TaskPriority.ShouldDo.label,
        projectName = "Launch plan",
        projectIcon = null,
        onAnswer = {},
        onDecline = {},
        onReplayVoice = {},
        onOpenNote = {},
        onSaveNote = {},
        onComplete = {},
        onSnooze = {}
    )
}

@Composable
private fun HabitsPreview() {
    val today = remember { LocalDate.of(2026, 6, 12) }
    val week = remember(today) { List(7) { today.habitWeekStart().plusDays(it.toLong()) } }
    val dates = remember(today) {
        (1L..42).filter { it % 9 != 0L }.map { today.minusDays(it).toString() }.toSet()
    }
    val habit = remember { Habit("preview-reading", "Read for 10 minutes", streak = 8, emoji = "📖") }
    val walk = remember { Habit("preview-walk", "Take a morning walk", emoji = "🚶") }
    val walkDates = remember(dates, today) {
        dates.filterIndexed { index, _ -> index % 2 == 0 }.toSet() + today.toString()
    }
    val counts = remember(dates, walkDates) {
        (dates + walkDates).associateWith { (if (it in dates) 1 else 0) + (if (it in walkDates) 1 else 0) }
    }

    CollectionOverview("Rituals", 2, emptyList(), totalLabel = "RITUALS")
    DetailCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jun 8 – Jun 14, 2026", Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp)
            Icon(ModernIcons.Ritual, null, Modifier.size(20.dp), tint = Accent)
        }
        TasksDivider()
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompletionProgressRing("Today", counts[today.toString()] ?: 0, 2, Modifier.weight(3f), compact = true)
            CompletionProgressRing("This week", week.sumOf { counts[it.toString()] ?: 0 }, 14, Modifier.weight(4f), compact = true)
            CompletionProgressRing(
                "This month", counts.filterKeys { it.startsWith("2026-06") }.values.sum(),
                today.lengthOfMonth() * 2, Modifier.weight(4f), compact = true
            )
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val weekdayFormat = remember { java.time.format.DateTimeFormatter.ofPattern("EEE") }
        week.forEach { day ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Caption(day.format(weekdayFormat))
                BodyCaption(day.dayOfMonth.toString())
                Caption(if (day > today) "–" else "${counts[day.toString()] ?: 0}/2")
            }
        }
    }
    RitualWeekCard(habit, week, today, dates, editableDates = true, onOpen = {}, onDayClick = {})
    RitualWeekCard(walk, week, today, walkDates, editableDates = true, onOpen = {}, onDayClick = {})
    RitualActivityHeatmap(2, today, counts)
}

@Composable
private fun ProjectsPreview() {
    val selection = remember { CollectionSelection() }
    CollectionOverview("Projects", 2, listOf("ACTIVE" to 2, "DONE" to 0, "ARCHIVED" to 0))
    CollectionEntryRow(
        id = "preview-project", selection = selection, context = "Active", title = "Weekend reset",
        emoji = null, openLabel = "Open project", open = {}, fallbackIcon = ModernIcons.Project,
        dateContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Caption("Sat – Sun")
                ListLinkArrow(Muted)
            }
        }, contextContent = {
            Caption("ACTIVE")
            PriorityText(TaskPriority.ShouldDo.label)
        }, trailing = { DetailOptionsMenu("Project options", compact = true) {} }
    ) {
        ProjectProgress(2, 4, 1, 3)
        CollectionChecklistItem("Pack donations", checked = false, enabled = false) {}
    }
    CollectionEntryRow(
        id = "preview-launch", selection = selection, context = "Active", title = "Launch plan",
        emoji = null, openLabel = "Open project", open = {}, fallbackIcon = ModernIcons.Project,
        colorHex = "#2C8878", dateLabel = "Jan 4 – Jan 12",
        trailing = { DetailOptionsMenu("Project options", compact = true) {} }
    ) {
        ProjectProgress(3, 5, 1, 2)
        CollectionChecklistItem("Send the first draft", checked = false, enabled = false) {}
    }
}

@Composable
private fun ProjectDetailPreview() {
    val tasks = remember {
        listOf(
            Task(id = "preview-clear-shelves", taskName = "Clear the shelves", status = "Done"),
            Task(id = "preview-sort-clothes", taskName = "Sort clothes to donate", status = "Done"),
            Task(id = "preview-pack-donations", taskName = "Pack donations"),
            Task(id = "preview-drop-off-boxes", taskName = "Drop off boxes")
        )
    }
    val milestones = remember {
        listOf(
            ProjectMilestone("preview-sort", "preview-project", "Sort the closet", completedAt = 1L),
            ProjectMilestone("preview-pack", "preview-project", "Pack donations"),
            ProjectMilestone("preview-drop-off", "preview-project", "Drop off boxes")
        )
    }
    DetailPage(
        scroll = rememberLazyListState(),
        feedbackHost = remember { SnackbarHostState() },
        header = { LibraryBack("← BACK", back = {}) { DetailOptionsMenu("Project options") {} } },
        footer = {},
        clipScrollContentToSafeArea = true
    ) {
        item {
            DetailCard(bottomPadding = 4.dp) {
                DetailRecordHeader("PROJECT", "Weekend reset", null, ModernIcons.Project, titleGap = 0.dp,
                    metadata = { PriorityText(TaskPriority.ShouldDo.label) })
                Text("Clear out the closet and donate what we no longer use.", color = Ink,
                    fontFamily = PrimaryFontFamily, fontSize = 15.sp, lineHeight = 22.sp)
                ProjectProgress(tasks.count { it.status == "Done" }, tasks.size, 1, milestones.size, showRings = true)
                Column {
                    DetailProperty("Schedule", "Sat – Sun", leadingIcon = ModernIcons.RoundedCalendar) {}
                    TasksDivider()
                    DetailReminderRow(null, enabled = true, reminderCount = 0, clear = {}, leadingIcon = ModernIcons.Bell) {}
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            ProjectMilestoneTrail(milestones, enabled = true, openFull = {}) {}
        }
        item { Caption("TASKS", Modifier.padding(top = 16.dp, bottom = 8.dp)) }
        tasks.forEachIndexed { index, task ->
            item(key = task.id) {
                TrailTaskEntry(
                    task = task,
                    open = {},
                    toggle = {},
                    nextTask = tasks.getOrNull(index + 1).takeIf { task.status == "Done" },
                    priority = { PriorityText(task.priority) },
                    schedule = { Caption("Unscheduled", Modifier.weight(1f)) },
                    actions = {}
                )
            }
        }
    }
}

@Composable
private fun NotesPreview() {
    val selection = remember { CollectionSelection() }
    CollectionOverview("Notes", 3, listOf("FAVORITES" to 1, "LOCKED" to 0, "ARCHIVED" to 0))
    CollectionEntryRow(
        id = "preview-note", selection = selection, context = null, title = "Donation checklist",
        emoji = null, openLabel = "Open note", open = {}, fallbackIcon = ModernIcons.RoundedNote,
        colorHex = "#2C8878", compact = true,
        trailing = {
            Icon(ModernIcons.FavoriteFilled, null, tint = Ink, modifier = Modifier.size(16.dp))
        }
    ) {
        BodyCaption("Bag the clothes and set aside books for the library.")
        Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(ModernIcons.RoundedTasks, null, tint = Muted, modifier = Modifier.size(18.dp))
            BodyCaption("1/3 checked")
            Icon(ModernIcons.ChevronDown, null, tint = Muted, modifier = Modifier.size(16.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                TaskRecordLink("Weekend reset", ModernIcons.Project, null, "#2C8878",
                    "Open project", onClick = {}, compact = true)
            }
            Caption("Dec 30 · 10:15 AM")
        }
    }
    CollectionEntryRow(
        id = "preview-personal-note", selection = selection, context = null, title = "Weekend ideas",
        emoji = null, openLabel = "Open note", open = {}, fallbackIcon = ModernIcons.RoundedNote,
        compact = true, trailing = { Icon(ModernIcons.Favorite, null, tint = Muted, modifier = Modifier.size(16.dp)) }
    ) {
        BodyCaption("Try the canal walk and pick up coffee on the way home.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BodyCaption("Personal")
            Caption("Dec 29 · 6:20 PM")
        }
    }
    CollectionEntryRow(
        id = "preview-launch-note", selection = selection, context = null, title = "Draft review",
        emoji = null, openLabel = "Open note", open = {}, fallbackIcon = ModernIcons.RoundedNote,
        compact = true, trailing = { Icon(ModernIcons.Favorite, null, tint = Muted, modifier = Modifier.size(16.dp)) }
    ) {
        BodyCaption("Confirm the launch date and check the links before sharing.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                TaskRecordLink("Launch plan", ModernIcons.Project, null, "#2C8878",
                    "Open project", onClick = {}, compact = true)
            }
            Caption("Dec 28 · 4:40 PM")
        }
    }
}

@Composable
private fun QuotesPreview() {
    CollectionOverview("Quotes", 3, emptyList())
    QuoteOptionsRow("quote", edit = {}, delete = {}) {
        DailyQuoteText(DayQuote("preview-quote-margin",
            "The margin is where there’s room to change your mind.", "Field Notes"))
    }
    QuoteOptionsRow("quote", edit = {}, delete = {}) {
        DailyQuoteText(DayQuote("preview-quote-book",
            "Make a little room for the things you want to return to.", "Notes on Slowing Down"))
    }
    QuoteOptionsRow("quote", edit = {}, delete = {}) {
        DailyQuoteText(DayQuote("preview-quote-personal",
            "Leave tomorrow one clear place to begin.", "Personal reflection"))
    }
}

@Composable
private fun DrawerPreview() {
    val drawerPreviewPlacement = remember { mutableStateOf<WallpaperPlacement?>(null) }
    CompositionLocalProvider(LocalWallpaperPlacement provides drawerPreviewPlacement) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            clip = true
            compositingStrategy = CompositingStrategy.Offscreen
        }) {
            LibraryDrawerLayout(
                screen = "Day thread", open = true, dismiss = {}, onCardTap = {}, handleBack = false,
                drawer = {
                    LibraryDrawerContent(
                        profile = LocalProfile(
                            name = "Arjun", photoFile = null, setupComplete = true,
                            qrEnabled = true, qrFields = setOf(ProfileQrField.NAME.id)
                        ),
                        profilePhoto = null, editProfile = {},
                        saveQrSelection = {}, taskCount = 2, habitCount = 2, projectCount = 2, noteCount = 3,
                        quoteCount = 3, vaultPairCount = null, showVault = false, interactive = false,
                        buyCoffee = {}, open = {}
                    )
                }
            ) {
                if (LocalHomeGlass.current) HomeWallpaper(LocalGlassWallpaper.current, glassHome = true)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = false)
                    .padding(horizontal = PageHorizontalInset, vertical = PageControlsTopPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LibraryTrigger(onClick = {})
                    PlanPreview()
                }
            }
        }
    }
}

@Composable
private fun TemplatesPreview() {
    val rows = listOf(
        TemplateRow("Product launch", "#2C8878", null, "4 milestones"),
        TemplateRow("Personal goal", "#846DA3", null, "3 milestones"),
        TemplateRow("Weekend reset", null, null, "2 milestones")
    )
    CollectionOverview(TemplatePage.PROJECT.title, rows.size, emptyList(), totalLabel = "TOTAL")
    rows.forEach { row -> TemplateTypeRow(TemplatePage.PROJECT, row, edit = {}, delete = {}) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskQuickAddPreview(modifier: Modifier) {
    Box(Modifier.fillMaxSize().background(BottomSheetDefaults.ScrimColor))
    val radius = 24.dp
    val shape = RoundedCornerShape(topStart = radius, topEnd = radius)
    val surface = if (LocalHomeGlass.current) Modifier.threadGlassOverlay(radius, Paper, shape) else Modifier.background(Paper)
    Column(modifier.fillMaxWidth().clip(shape).then(surface)
        .padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TrayTitleLayout("New task", icon = {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(ModernIcons.RoundedTasks, null, tint = Ink, modifier = Modifier.size(22.dp))
            }
        }, trailing = { CaptureSaveIcon(true, "Save task") {} }) {
            TrayInput("Send the first draft", {}, "Task title", "Enter a task title", enabled = false, isTitle = true)
        }
        TrayInput("", {}, "Description", "Add details", enabled = false)
        QuickAddValue("Today", ModernIcons.RoundedCalendar, enabled = true) {}
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = FBorder)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            listOf(
                ModernIcons.RoundedCalendar to "Task schedule",
                ModernIcons.Bell to "Task reminder",
                ModernIcons.Flag to "Task priority",
                ModernIcons.RoundedTasks to "Task subtasks",
                CaptureLink.PROJECT.icon to "Link project",
                CaptureLink.NOTE.icon to "Link note"
            ).forEachIndexed { index, (icon, label) ->
                HapticIconButton(onClick = {}) { CaptureToolbarIcon(icon, label, selected = index == 0) }
            }
        }
    }
}

@Composable
private fun SecretsPreview() {
    val pair = remember {
        VaultSecret("preview-wifi", "Home Wi-Fi", SecretKind.WIFI,
            listOf(SecretField(FieldType.USERNAME, "Home network"), SecretField(FieldType.PASSWORD, "••••••••")))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { DayThreadHeading("Alive Secrets") }
        Column(horizontalAlignment = Alignment.End) {
            Text("2", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 26.sp)
            Caption("PAIRS")
        }
    }
    SecretCard(pair, first = true, last = true, group = null, expanded = false, show = false, busy = false,
        copy = { _, _, _ -> }, openSite = {}, pulsing = false, plain = false, document = false,
        expand = {}, favorite = {}, edit = {}, duplicate = {}, delete = {}, restore = {})
    val account = remember {
        VaultSecret("preview-account", "Library card", SecretKind.LOGIN,
            listOf(SecretField(FieldType.USERNAME, "Reader account"), SecretField(FieldType.PASSWORD, "••••••••")))
    }
    SecretCard(account, first = true, last = true, group = null, expanded = false, show = false, busy = false,
        copy = { _, _, _ -> }, openSite = {}, pulsing = false, plain = false, document = false,
        expand = {}, favorite = {}, edit = {}, duplicate = {}, delete = {}, restore = {})
}
