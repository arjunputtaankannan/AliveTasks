package com.example.alivetasks.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.crypto.FieldType
import com.example.alivetasks.data.crypto.SecretField
import com.example.alivetasks.data.crypto.SecretKind
import com.example.alivetasks.data.crypto.VaultSecret
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.reminder.CallAction
import com.example.alivetasks.reminder.CallAvatar
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.habits.RitualTrendCard
import com.example.alivetasks.ui.habits.RitualWeekCard
import com.example.alivetasks.ui.habits.habitWeekStart
import com.example.alivetasks.ui.home.popups.QuickAddRow
import com.example.alivetasks.ui.home.popups.QuickSearchField
import com.example.alivetasks.ui.home.popups.SolidPlusButton
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionChecklistItem
import com.example.alivetasks.ui.library.CollectionEntryRow
import com.example.alivetasks.ui.library.CollectionOverview
import com.example.alivetasks.ui.library.CollectionSelection
import com.example.alivetasks.ui.navigation.LibraryTrigger
import com.example.alivetasks.ui.quotes.AddBookAction
import com.example.alivetasks.ui.quotes.AddQuoteAction
import com.example.alivetasks.ui.quotes.DailyQuoteText
import com.example.alivetasks.ui.quotes.DayQuote
import com.example.alivetasks.ui.quotes.QuoteOptionsRow
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.ui.vault.SecretCard
import java.time.LocalDate

@Composable
internal fun WelcomePreview(feature: WelcomeFeature) {
    if (feature != WelcomeFeature.Glass) {
        WelcomePreviewFrame(feature)
        return
    }

    val wallpaper = remember { welcomeGlassWallpaper() }
    val placement = remember { mutableStateOf<WallpaperPlacement?>(null) }
    val finish = GlassFinish.NATURAL.ordinal.toFloat()
    CompositionLocalProvider(
        LocalHomeGlass provides true,
        LocalDarkAppearance provides useDarkGlass(wallpaper, 1f),
        LocalGlassBackground provides GlassBackground.OCEAN,
        LocalGlassWallpaper provides wallpaper,
        LocalGlassWallpaperSelected provides true,
        LocalWallpaperPlacement provides placement,
        LocalWallpaperOpacity provides 1f,
        LocalGlassFinish provides finish,
        LocalFrostedWallpaper provides rememberFrostedWallpaper(wallpaper, finish)
    ) {
        WelcomePreviewFrame(feature)
    }
}

@Composable
private fun WelcomePreviewFrame(feature: WelcomeFeature) {
    val shape = RoundedCornerShape(20.dp)
    val frameBorder = if (LocalHomeGlass.current) Modifier else Modifier.border(1.dp, FBorder, shape)
    Box(Modifier.fillMaxWidth().clip(shape).dayHomeBackground()
        .then(frameBorder).clearAndSetSemantics {
            contentDescription = when (feature) {
                WelcomeFeature.Reminders -> "Sample incoming reminder call for Send the first draft, with Decline and Answer. Reminders can also appear as an alarm or notification."
                WelcomeFeature.Glass -> "Sample Home screen with the Glass theme and a mountain wallpaper."
                WelcomeFeature.Habits -> "Sample Rituals screen with a weekly check-in card and a check-in trend chart."
                else -> "Sample ${feature.previewTitle} screen"
            }
        }) {
        if (feature == WelcomeFeature.Glass) {
            Box(Modifier.matchParentSize()) { HomeWallpaper(LocalGlassWallpaper.current, glassHome = true) }
        }
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (feature != WelcomeFeature.Reminders) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    LibraryTrigger(onClick = {})
                    if (feature == WelcomeFeature.Habits) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.dayHomeGlass(HomeControlRadius, Tile).padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Caption("WEEK 24")
                                Icon(ModernIcons.ChevronDown, null, Modifier.size(13.dp), tint = Muted)
                            }
                            Box(Modifier.dayHomeGlass(HomeControlRadius, Tile).padding(8.dp)) {
                                Icon(ModernIcons.Archive, null, Modifier.size(16.dp), tint = Ink)
                            }
                        }
                    } else if (feature == WelcomeFeature.Plan || feature == WelcomeFeature.Glass ||
                        feature == WelcomeFeature.QuickAdd) {
                        Row(Modifier.dayHomeGlass(HomeControlRadius, Tile)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Caption("TODAY")
                            Icon(ModernIcons.ChevronDown, null, tint = Muted, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
            when (feature) {
                WelcomeFeature.Plan -> PlanPreview()
                WelcomeFeature.Reminders -> ReminderPreview()
                WelcomeFeature.Glass -> ThreadGlassPanel(HomeControlRadius, Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanPreview()
                    }
                }
                WelcomeFeature.Habits -> HabitsPreview()
                WelcomeFeature.Projects -> ProjectsPreview()
                WelcomeFeature.Notes -> NotesPreview()
                WelcomeFeature.Quotes -> QuotesPreview()
                WelcomeFeature.QuickAdd -> QuickAddPreview()
                WelcomeFeature.Secrets -> SecretsPreview()
            }
            if (feature != WelcomeFeature.QuickAdd && feature != WelcomeFeature.Reminders) {
                SolidPlusButton("Quick Add", modifier = Modifier.align(Alignment.End), size = 42.dp, onClick = {})
            }
        }
        // The sample rows stay inert while the user swipes the welcome pager.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                waitForUpOrCancellation()?.consume()
            }
        })
    }
}

@Composable
private fun PlanPreview() {
    val essential = remember { Task("preview-essential", "Sketch the first idea", priority = TaskPriority.Essential.label) }
    val completed = remember {
        Task("preview-completed", "Gather references", status = "Done", priority = TaskPriority.ShouldDo.label)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { DayThreadHeading("Day thread") }
        Column(horizontalAlignment = Alignment.End) {
            Heading("1/2")
            Caption("DONE")
        }
    }
    DayProgress(done = 1, total = 2)
    TrailTaskEntry(essential, open = {}, toggle = {}, todayEssential = true, titleEnabled = false,
        priority = { PriorityText(essential.priority, todayEssential = true) },
        schedule = {
            Spacer(Modifier.weight(1f))
            Caption("9:30 AM")
        },
        focusAction = { TaskFocusButton(iconOnly = true) {} }, actions = {})
    TrailTaskEntry(completed, open = {}, toggle = {}, titleEnabled = false,
        priority = { PriorityText(completed.priority) },
        schedule = {
            Spacer(Modifier.weight(1f))
            Caption("9:00 AM")
        }, actions = {})
}

@Composable
private fun ReminderPreview() {
    val answerColor = focusEnergyColor("Light")
    ThreadGlassPanel(HomeControlRadius, Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CallAvatar(connected = false, projectIcon = null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Caption("INCOMING REMINDER CALL")
                    Text("Send the first draft", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 19.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallAction("Decline", ModernIcons.PhoneDown, RailRed.copy(alpha = .16f), RailRed) {}
                CallAction("Answer", ModernIcons.PhoneAnswerFilled, answerColor.copy(alpha = .16f), answerColor) {}
            }
        }
    }
    TasksDivider()
    val modes = listOf(
        ReminderManager.MODE_NOTIFICATION to "Notification",
        ReminderManager.MODE_ALARM to "Alarm",
        ReminderManager.MODE_CALL to "Call"
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        modes.forEach { (mode, label) ->
            Column(Modifier.weight(1f).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(reminderModeIcon(mode), null, tint = Ink, modifier = Modifier.size(18.dp))
                BodyCaption(label)
            }
        }
    }
}

@Composable
private fun HabitsPreview() {
    val today = remember { LocalDate.of(2026, 6, 12) }
    val week = remember(today) { List(7) { today.habitWeekStart().plusDays(it.toLong()) } }
    val dates = remember(today) {
        (1L..42).filter { it % 9 != 0L }.map { today.minusDays(it).toString() }.toSet()
    }
    val habit = remember { Habit("preview-reading", "Read for 10 minutes", streak = 8, emoji = "Reading") }

    CollectionOverview("Rituals", 1, emptyList(), totalLabel = "RITUAL")
    BodyCaption("4 of 7 check-ins this week")
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val weekdayFormat = remember { java.time.format.DateTimeFormatter.ofPattern("EEE") }
        week.forEach { day ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Caption(day.format(weekdayFormat))
                BodyCaption(day.dayOfMonth.toString())
            }
        }
    }
    RitualWeekCard(habit, week, today, dates, editableDates = true, onOpen = {}, onDayClick = {})
    RitualTrendCard(dates, today)
}

@Composable
private fun ProjectsPreview() {
    val selection = remember { CollectionSelection() }
    CollectionOverview("Projects", 1, emptyList())
    CollectionEntryRow(
        id = "preview-project", selection = selection, context = "In progress", title = "Weekend reset",
        emoji = null, openLabel = "Open project", open = {}, fallbackIcon = ModernIcons.Project,
        dateLabel = "Sat – Sun"
    ) {
        BodyCaption("2/4 tasks · 1/3 milestones")
        CollectionChecklistItem("Sort the spare room", checked = false, enabled = false) {}
        LinearProgressIndicator(progress = { .5f }, modifier = Modifier.fillMaxWidth().height(4.dp),
            color = Accent, trackColor = FBorder)
        TaskActionLink("Donation checklist", dense = true,
            leading = { Icon(ModernIcons.RoundedNote, null, tint = Ink, modifier = Modifier.size(14.dp)) }) {}
    }
}

@Composable
private fun NotesPreview() {
    val selection = remember { CollectionSelection() }
    CollectionOverview("Notes", 1, emptyList())
    CollectionEntryRow(
        id = "preview-note", selection = selection, context = "Weekend reset", title = "Donation checklist",
        emoji = null, openLabel = "Open note", open = {}, fallbackIcon = ModernIcons.RoundedNote,
        colorHex = "#2C8878", dateLabel = "Today · 10:15 AM",
        contextContent = {
            RecordIcon(null, ModernIcons.Project, "#2C8878", size = 18.dp)
            Caption("WEEKEND RESET")
        },
        trailing = {
            Icon(ModernIcons.FavoriteFilled, null, tint = Ink, modifier = Modifier.size(16.dp))
        }
    ) {
        Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(ModernIcons.RoundedTasks, null, tint = Muted, modifier = Modifier.size(18.dp))
            BodyCaption("1 of 3 checked")
            Icon(ModernIcons.ChevronDown, null, tint = Muted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun QuotesPreview() {
    CollectionOverview("Quotes", 2, emptyList())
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
private fun QuickAddPreview() {
    DayThreadHeading("Day thread")
    ThreadGlassPanel(HomeControlRadius, Modifier.fillMaxWidth(), color = Paper) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            QuickAddRow(AddBookAction.label, AddBookAction.icon, onClick = null)
            QuickAddRow(AddQuoteAction.label, AddQuoteAction.icon, onClick = null)
            QuickAddRow("Add task", ModernIcons.RoundedTasks, onClick = null)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    QuickSearchField(active = false, query = "", focusOnStart = false,
                        privateSearch = false, onQueryChange = {}, activate = {})
                }
                SolidPlusButton("Close Quick Add", icon = ModernIcons.Close, onClick = {})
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
            Text("1", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 26.sp)
            Caption("PAIR")
        }
    }
    SecretCard(pair, first = true, last = true, group = null, expanded = true, show = false, busy = false,
        copy = { _, _, _ -> }, openSite = {}, pulsing = false, plain = false, document = false,
        expand = {}, favorite = {}, edit = {}, duplicate = {}, delete = {}, restore = {})
}
