package com.example.alivetasks.ui.quotes
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAdd
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

internal data class DayQuote(val id: String, val text: String, val source: String)
internal data class QuoteLine(val id: String, val text: String, val takeaway: Boolean = false)
internal data class QuoteBook(val id: String, val title: String, val author: String, val lines: List<QuoteLine>) {
    fun display(line: QuoteLine) = DayQuote(line.id, line.text,
        if (line.takeaway) "Inspired by $title" else listOfNotNull(author.takeIf { it.isNotBlank() }, title).joinToString(" · "))
}

private fun book(id: String, title: String, author: String, vararg lines: Pair<String, String>) =
    QuoteBook(id, title, author, lines.map { QuoteLine(it.first, it.second, it.first.contains("-takeaway-")) })

private val defaultQuoteBooks = listOf(
    book("atomic-habits", "Atomic Habits", "James Clear",
        "atomic-habits" to "You do not rise to the level of your goals. You fall to the level of your systems.",
        "atomic-compound" to "Habits are the compound interest of self-improvement.",
        "atomic-habits-takeaway-0" to "Make the next good habit small enough to repeat on a busy day.",
        "atomic-habits-takeaway-1" to "Put useful cues where you will naturally notice them.",
        "atomic-habits-takeaway-2" to "After a missed day, return to the routine at the next opportunity.",
        "atomic-habits-takeaway-3" to "Track repetitions to see whether your routine is becoming reliable."),
    book("eat-that-frog", "Eat That Frog!", "Brian Tracy",
        "eat-that-frog" to "If you have to eat two frogs, eat the ugliest one first.",
        "frog-forced-efficiency" to "There is never enough time to do everything, but there is always enough time to do the most important thing.",
        "eat-that-frog-takeaway-0" to "Choose the task with the greatest impact before filling your day with smaller ones.",
        "eat-that-frog-takeaway-1" to "Prepare the materials for your most important task ahead of time.",
        "eat-that-frog-takeaway-2" to "Break an intimidating assignment into a first step you can start now.",
        "eat-that-frog-takeaway-3" to "Batch similar small tasks after giving your highest priority focused time."),
    book("gtd", "Getting Things Done", "David Allen",
        "gtd-ideas" to "Your mind is for having ideas, not holding them.",
        "gtd-mind-like-water" to "Mind like water.",
        "gtd-takeaway-0" to "Capture commitments in a trusted place so you can stop rehearsing them mentally.",
        "gtd-takeaway-1" to "For each actionable item, decide the next concrete step.",
        "gtd-takeaway-2" to "Review your lists regularly to keep them useful and current.",
        "gtd-takeaway-3" to "Choose a task that fits your available time, energy, and circumstances."),
    book("essentialism", "Essentialism", "Greg McKeown",
        "essentialism-less" to "Doing less, but better.",
        "essentialism-right-thing" to "The right thing, in the right way, at the right time.",
        "essentialism-takeaway-0" to "Identify the few commitments that matter most before accepting new ones.",
        "essentialism-takeaway-1" to "Leave room between commitments so unexpected work can fit.",
        "essentialism-takeaway-2" to "Remove a low-value obligation to make space for a meaningful one.",
        "essentialism-takeaway-3" to "Review what you are doing and ask which activity deserves your attention most.")
)

// Original practical reflections inspired by the books.
private val additionalTakeaways = mapOf(
    "atomic-habits" to listOf(
        "Attach a new routine to something you already do each morning.",
        "Prepare your surroundings so the desired action takes fewer steps.",
        "Move distractions out of reach before starting a focused session.",
        "Choose a two-minute version of a habit for unusually busy days.",
        "Make the reward for showing up immediate and easy to notice.",
        "Notice which routines support the person you want to become.",
        "Change the cues around an unwanted habit to interrupt the pattern.",
        "Review your habit tracker for patterns instead of chasing a perfect streak.",
        "Increase the difficulty of a routine only after it feels dependable.",
        "Plan when and where you will practice before the day begins."
    ),
    "eat-that-frog" to listOf(
        "Write tomorrow's important tasks before finishing today.",
        "Separate urgent requests from work that creates lasting value.",
        "Rank your list so the most consequential action is easy to find.",
        "Divide a large project into actions you can schedule.",
        "Start with the part of the task you have been avoiding.",
        "Reserve a distraction-free block for your highest priority.",
        "Ask what result each task is meant to produce.",
        "Group routine messages into a planned session.",
        "Leave room in your calendar for unexpected requests.",
        "Review completed work and choose tomorrow's first action."
    ),
    "gtd" to listOf(
        "Keep a trusted inbox for thoughts that need a decision.",
        "Clarify whether each captured item needs action.",
        "Write next actions as specific physical steps.",
        "Keep multi-step outcomes on a projects list.",
        "Use the calendar for commitments tied to a specific time.",
        "Maintain a waiting-for list for replies and delegated work.",
        "Separate reference material from actionable reminders.",
        "Review upcoming dates and open projects once a week.",
        "Keep ideas without a commitment on a someday list.",
        "Choose your next action using context, time, and energy."
    ),
    "essentialism" to listOf(
        "Decide what matters most before accepting another commitment.",
        "Set a clear criterion for choosing between competing options.",
        "Leave unscheduled time for reflection and unexpected work.",
        "Ask which activity would make the greatest contribution today.",
        "Practice a polite refusal when a request conflicts with priorities.",
        "Remove one unnecessary step from a recurring process.",
        "Protect a regular period of rest so you can return with energy.",
        "Review commitments that no longer serve their original purpose.",
        "Make your most important intention visible where you work.",
        "Build routines that make meaningful work easier to begin."
    )
)

private const val TAKEAWAY_VERSION = 1

private val starterNotes = listOf(
    DayQuote("little-progress", "A little progress, every day.", ""),
    DayQuote("rest", "Rest is part of making progress.", "")
)

internal class DayQuotes(private val prefs: SharedPreferences) {
    private fun readQuotes(key: String): List<DayQuote>? = prefs.getString(key, null)?.let { stored ->
        runCatching {
            val array = JSONArray(stored)
            List(array.length()) { i ->
                val item = array.getJSONObject(i)
                DayQuote(item.getString("id"), item.getString("text"), item.optString("source"))
            }
        }.getOrNull()
    }
    private fun readBooks(): List<QuoteBook>? = prefs.getString("daily_quote_books", null)?.let { stored ->
        runCatching {
            val array = JSONArray(stored)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                val lines = obj.getJSONArray("lines")
                QuoteBook(obj.getString("id"), obj.getString("title"), obj.optString("author"),
                    List(lines.length()) { j ->
                        val line = lines.getJSONObject(j)
                        QuoteLine(line.getString("id"), line.getString("text"), line.optBoolean("takeaway"))
                    })
            }
        }.getOrNull()
    }

    private val previous = readQuotes("daily_quotes")
    var entries by mutableStateOf(readQuotes("daily_custom_quotes")
        ?: previous?.filterNot { it.id in setOf("atomic-habits", "eat-that-frog") } ?: starterNotes)
        private set
    private var removedQuotes by mutableStateOf(
        prefs.getStringSet("daily_removed_book_quotes", null)?.toSet()
            ?: previous?.let { setOf("atomic-habits", "eat-that-frog") - it.map { q -> q.id }.toSet() }.orEmpty()
    )
    var books by mutableStateOf(readBooks() ?: defaultQuoteBooks.map { b ->
        b.copy(lines = b.lines.filterNot { it.id in removedQuotes })
    })
        private set
    init {
        if (prefs.getInt("daily_takeaway_version", 0) < TAKEAWAY_VERSION) {
            val expanded = books.map { book ->
                val additions = additionalTakeaways[book.id].orEmpty().mapIndexed { index, text ->
                    QuoteLine("${book.id}-takeaway-extra-$index", text, takeaway = true)
                }.filterNot { line -> book.lines.any { it.id == line.id } }
                book.copy(lines = book.lines + additions)
            }
            saveBooks(expanded)
            prefs.edit().putInt("daily_takeaway_version", TAKEAWAY_VERSION).apply()
        }
    }
    private var disabledBooks by mutableStateOf(prefs.getStringSet("daily_disabled_quote_books", emptySet()).orEmpty().toSet())

    fun bookEnabled(id: String) = id !in disabledBooks
    fun setBookEnabled(id: String, enabled: Boolean) {
        disabledBooks = if (enabled) disabledBooks - id else disabledBooks + id
        prefs.edit().putStringSet("daily_disabled_quote_books", disabledBooks).apply()
    }
    private fun saveBooks(updated: List<QuoteBook>) {
        val array = JSONArray()
        updated.forEach { b ->
            val lines = JSONArray()
            b.lines.forEach { q -> lines.put(JSONObject().put("id", q.id).put("text", q.text).put("takeaway", q.takeaway)) }
            array.put(JSONObject().put("id", b.id).put("title", b.title).put("author", b.author).put("lines", lines))
        }
        prefs.edit().putString("daily_quote_books", array.toString()).apply()
        books = updated
    }
    fun saveBook(id: String?, title: String, author: String) {
        if (title.isBlank()) return
        if (id == null) saveBooks(books + QuoteBook(UUID.randomUUID().toString(), title.trim(), author.trim(), emptyList()))
        else saveBooks(books.map { if (it.id == id) it.copy(title = title.trim(), author = author.trim()) else it })
    }
    fun removeBook(id: String) = saveBooks(books.filterNot { it.id == id })
    fun saveLine(bookId: String, lineId: String?, text: String) {
        if (text.isBlank()) return
        saveBooks(books.map { b ->
            if (b.id != bookId) b else b.copy(lines = if (lineId == null)
                b.lines + QuoteLine(UUID.randomUUID().toString(), text.trim())
            else b.lines.map { if (it.id == lineId) it.copy(text = text.trim()) else it })
        })
    }
    fun removeLine(bookId: String, lineId: String) = saveBooks(books.map { b ->
        if (b.id == bookId) b.copy(lines = b.lines.filterNot { it.id == lineId }) else b
    })
    fun forDate(date: LocalDate): DayQuote? {
        val all = books.filter { bookEnabled(it.id) }.flatMap { b -> b.lines.map { b.display(it) } } + entries
        return if (all.isEmpty()) null else all[Math.floorMod(date.toEpochDay(), all.size.toLong()).toInt()]
    }
    fun add(text: String, source: String) {
        if (text.isNotBlank()) save(entries + DayQuote(UUID.randomUUID().toString(), text.trim(), source.trim()))
    }
    fun editEntry(id: String, text: String, source: String) {
        if (text.isNotBlank()) save(entries.map { if (it.id == id) it.copy(text = text.trim(), source = source.trim()) else it })
    }
    fun remove(id: String) = save(entries.filterNot { it.id == id })
    private fun save(updated: List<DayQuote>) {
        val array = JSONArray()
        updated.forEach { q -> array.put(JSONObject().put("id", q.id).put("text", q.text).put("source", q.source)) }
        prefs.edit().putString("daily_custom_quotes", array.toString()).apply()
        entries = updated
    }
}
@Composable
internal fun DailyQuoteText(quote: DayQuote, modifier: Modifier = Modifier) {
    QuoteTextContent(quote, modifier, compact = false, showAttribution = true)
}

@Composable
internal fun HomeQuote(quote: DayQuote) {
    val compact = LocalCompactHome.current
    QuoteTextContent(quote, Modifier.fillMaxWidth(), compact, showAttribution = !compact)
}

@Composable
private fun QuoteTextContent(quote: DayQuote, modifier: Modifier, compact: Boolean, showAttribution: Boolean) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
        Text(
            if (quote.source.startsWith("Inspired by ")) quote.text
            else "“" + quote.text.trim().removeSurrounding("“", "”") + "”",
            color = Ink, fontFamily = ManropeFamily, fontSize = if (compact) 14.sp else 16.sp,
            lineHeight = if (compact) 19.sp else 24.sp,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
        )
        val attribution = quote.source.removeSuffix(" · Original takeaway").trim()
        if (showAttribution && attribution.isNotBlank()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                BodyCaption("— $attribution")
            }
        }
    }
}

@Composable
private fun QuoteAction(label: String, action: () -> Unit) {
    val destructive = label == "Remove" || label.startsWith("Delete")
    TextButton(onClick = action, modifier = Modifier.heightIn(min = 40.dp)) {
        Text(label, color = if (destructive) RailRed else Ink, fontFamily = ManropeFamily, fontSize = 13.sp)
    }
}

private data class QuoteEditorRequest(
    val heading: String,
    val initialText: String,
    val initialAuthor: String? = null,
    val standalone: Boolean = false,
    val initialBookId: String? = null,
    val books: List<QuoteBook> = emptyList(),
    val save: (String, String, String?) -> Unit
)

private data class ManagedQuote(val key: String, val quote: DayQuote, val bookId: String? = null, val lineId: String? = null)

@Composable
private fun QuoteEditor(
    heading: String,
    initialText: String,
    initialAuthor: String? = null,
    requester: FocusRequester,
    standalone: Boolean = false,
    books: List<QuoteBook>,
    initialBookId: String?,
    onSave: (String, String, String?) -> Unit
) {
    val text = rememberTextFieldState(initialText)
    val author = rememberTextFieldState(initialAuthor.orEmpty())
    val authorRequester = remember { FocusRequester() }
    var showDetails by remember { mutableStateOf(initialAuthor?.isNotBlank() == true) }
    var bookId by remember { mutableStateOf(initialBookId) }
    var choosingBook by remember { mutableStateOf(false) }
    val bookChoices = remember(books) { books.map { CaptureChoice(it.id, it.title, it.author.takeIf(String::isNotBlank)) } }
    val keyboard = LocalSoftwareKeyboardController.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(heading, Modifier.padding(start = 56.dp), color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (initialAuthor == null || standalone) ModernIcons.RoundedQuote else ModernIcons.RoundedBook,
                contentDescription = null, tint = Muted, modifier = Modifier.size(56.dp).padding(18.dp))
            Box(Modifier.weight(1f)) {
                TrayInput(text, heading,
                    if (initialAuthor == null || standalone) "Write a quote" else "Book title", requester, true, isTitle = true)
            }
        }
        if (showDetails && (initialAuthor != null || standalone)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (standalone) "Source" else "Author", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                TrayInput(author, if (standalone) "Source" else "Author", if (standalone) "Add a source" else "Author",
                    authorRequester, true, isTitle = false)
            }
        }
        CaptureLinkedItems(CaptureLinkedGroup(CaptureLink.BOOK, bookChoices, setOfNotNull(bookId)) {
            keyboard?.hide()
            choosingBook = true
        }, enabled = true)
        HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HapticIconButton(onClick = { showDetails = !showDetails }) {
                Icon(Icons.AutoMirrored.Outlined.Notes, "Quote description", tint = if (showDetails) Accent else Muted)
            }
            if (books.isNotEmpty() && (standalone || initialBookId != null || initialAuthor == null)) {
                CaptureLinkButton(CaptureLink.BOOK, bookId != null, enabled = true) { choosingBook = true }
            }
            Spacer(Modifier.weight(1f))
            HapticTextButton(enabled = text.text.isNotBlank(), onClick = {
                onSave(text.text.toString(), author.text.toString(), bookId)
            }) { Text("Save", color = if (text.text.isNotBlank()) Accent else Muted, fontFamily = ManropeFamily) }
        }
    }
    if (choosingBook) CaptureLinkPicker(CaptureLink.BOOK, bookChoices, setOfNotNull(bookId),
        dismiss = { choosingBook = false }, clearLabel = "No book", title = "Choose a book") { selected ->
        bookId = selected.singleOrNull()
        choosingBook = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuoteEditorSheet(request: QuoteEditorRequest, dismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleRequester = remember { FocusRequester() }
    FocusCreationTitle(state, titleRequester)
    CreationTray(state, dismiss) {
        Column(Modifier.weight(1f, fill = false).imePadding().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            QuoteEditor(request.heading, request.initialText, request.initialAuthor, titleRequester,
                standalone = request.standalone, books = request.books, initialBookId = request.initialBookId) { text, author, bookId ->
                request.save(text, author, bookId)
                dismiss()
            }
        }
    }
}

@Composable
internal fun QuotesScreen(quotes: DayQuotes, back: () -> Unit, background: @Composable () -> Unit) {
    var editor by remember { mutableStateOf<QuoteEditorRequest?>(null) }
    var swipedQuote by remember { mutableStateOf<String?>(null) }
    var quickAddExpanded by rememberSaveable { mutableStateOf(false) }
    var quickAddBooks by rememberSaveable { mutableStateOf(false) }
    val quickSearch = rememberLazyListState()
    var booksExpanded by remember { mutableStateOf(false) }
    var confirmDeleteBook by remember { mutableStateOf<QuoteBook?>(null) }
    val scroll = remember { LazyListState() }
    Box(Modifier.fillMaxSize()) {
        background()
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            state = scroll,
            contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 3.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "quotes-header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ThemedBackButton("← SETTINGS", back)
                    Spacer(Modifier.weight(1f))
                }
                DayThreadHeading("Quotes")
                BodyCaption("A simple list of words worth keeping.")
            }
            quoteItems(quotes, swipedQuote, { swipedQuote = it }) { editor = it }
        }
        Box(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(end = 26.dp, top = 3.dp)) {
            IconButton(onClick = { booksExpanded = true }) {
                Icon(ModernIcons.RoundedBook, contentDescription = "Manage books", tint = Ink)
            }
        }
        if (booksExpanded) ThreadAlertDialog(
            onDismissRequest = { booksExpanded = false },
            title = { DayThreadHeading("Books") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    quotes.books.forEach { book ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(HomeControlRadius))
                                .appHapticClickable {
                                    editor = QuoteEditorRequest("Edit book", book.title, book.author, books = quotes.books) { title, author, _ ->
                                        quotes.saveBook(book.id, title, author)
                                    }
                                    booksExpanded = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(book.title, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp, maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                BodyCaption("${book.lines.size} quotes")
                            }
                            IconButton(onClick = {
                                editor = QuoteEditorRequest("Edit book", book.title, book.author, books = quotes.books) { title, author, _ ->
                                    quotes.saveBook(book.id, title, author)
                                }
                                booksExpanded = false
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${book.title}", tint = Ink)
                            }
                            IconButton(onClick = { confirmDeleteBook = book; booksExpanded = false }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${book.title}", tint = RailRed)
                            }
                        }
                    }
                    TasksDivider()
                    VaultOption("Add book", icon = Icons.Outlined.Add) {
                        booksExpanded = false
                        quickAddBooks = true
                        quickAddExpanded = true
                    }
                }
            },
            confirmButton = {
                HapticTextButton(onClick = { booksExpanded = false }) { Text("Done", color = Accent) }
            },
            radius = 20.dp,
            containerColor = Paper
        )
        FloatingQuickAdd(
            expanded = quickAddExpanded,
            onExpandedChange = { quickAddExpanded = it },
            onQuickAdd = {}, onHomeChoice = null, showHabits = false,
            searchMatches = { emptyList() }, query = null, onQueryChange = {},
            resultsScroll = quickSearch, notesLoaded = true, onSearchResult = {},
            modifier = Modifier.fillMaxSize(),
            quickActions = listOf(FloatingQuickAddAction(
                id = if (quickAddBooks) "book" else "quote",
                label = if (quickAddBooks) "Add book" else "Add quote",
                icon = if (quickAddBooks) ModernIcons.RoundedBook else ModernIcons.RoundedQuote
            )),
            onQuickAction = { action ->
                editor = if (action == "book") QuoteEditorRequest("Add a book", "", "", books = quotes.books) { title, author, _ ->
                    quotes.saveBook(null, title, author)
                } else QuoteEditorRequest("Add quote", "", "", standalone = true, books = quotes.books) { text, author, bookId ->
                    if (bookId == null) quotes.add(text, author) else quotes.saveLine(bookId, null, text)
                }
            }
        )
        confirmDeleteBook?.let { book ->
            AlertDialog(onDismissRequest = { confirmDeleteBook = null },
                title = { Text("Delete ${book.title}?") },
                text = { Text("This removes the book and its quotes.") },
                confirmButton = { TextButton(onClick = { quotes.removeBook(book.id); confirmDeleteBook = null }) { Text("Delete", color = RailRed) } },
                dismissButton = { TextButton(onClick = { confirmDeleteBook = null }) { Text("Cancel", color = Ink) } })
        }
        editor?.let { request -> key(request) { QuoteEditorSheet(request) { editor = null } } }
    }
}

private fun LazyListScope.quoteItems(
    quotes: DayQuotes, swiped: String?, onSwipe: (String?) -> Unit, edit: (QuoteEditorRequest) -> Unit
) {
    val all = quotes.books.flatMap { book -> book.lines.map { line ->
        ManagedQuote("book:${book.id}:${line.id}", book.display(line), book.id, line.id)
    } } + quotes.entries.map { ManagedQuote("custom:${it.id}", it) }
    item(key = "quote-count") { Caption("${all.size} QUOTES") }
    if (all.isEmpty()) item { BodyCaption("No quotes yet. Add one to get started.") }
    items(all, key = { it.key }) { item ->
        QuoteSwipeRow(item.quote, swiped == item.key,
            onSwipe = { onSwipe(if (it) item.key else null) },
            edit = {
                onSwipe(null)
                val bookId = item.bookId
                val lineId = item.lineId
                if (bookId != null && lineId != null) {
                    edit(QuoteEditorRequest("Edit quote", item.quote.text, initialBookId = bookId, books = quotes.books) { text, _, selectedBookId ->
                        if (selectedBookId != null && selectedBookId != bookId) {
                            quotes.removeLine(bookId, lineId)
                            quotes.saveLine(selectedBookId, null, text)
                        } else quotes.saveLine(bookId, lineId, text)
                    })
                } else edit(QuoteEditorRequest("Edit quote", item.quote.text, item.quote.source,
                    standalone = true, books = quotes.books) { text, author, selectedBookId ->
                    if (selectedBookId == null) quotes.editEntry(item.quote.id, text, author)
                    else {
                        quotes.remove(item.quote.id)
                        quotes.saveLine(selectedBookId, null, text)
                    }
                })
            },
            delete = {
                onSwipe(null)
                val bookId = item.bookId
                val lineId = item.lineId
                if (bookId != null && lineId != null) quotes.removeLine(bookId, lineId) else quotes.remove(item.quote.id)
            }
        ) {
            DailyQuoteText(item.quote)
        }
    }
}

@Composable
private fun QuoteSwipeRow(
    quote: DayQuote,
    swiped: Boolean,
    onSwipe: (Boolean) -> Unit,
    edit: () -> Unit,
    delete: () -> Unit,
    content: @Composable () -> Unit
) {
    val radius = RoundedCornerShape(16.dp)
    val revealDistance = with(LocalDensity.current) { 128.dp.toPx() }
    var drag by remember { mutableStateOf<Float?>(null) }
    val target = drag ?: if (swiped) revealDistance else 0f
    val offset by animateFloatAsState(
        targetValue = target,
        animationSpec = if (drag == null) tween(150) else androidx.compose.animation.core.snap(),
        label = "Quote actions"
    )
    val gesture = Modifier.pointerInput(swiped) {
        detectHorizontalDragGestures(
            onDragStart = { drag = if (swiped) revealDistance else 0f },
            onDragCancel = { drag = null },
            onDragEnd = {
                onSwipe((drag ?: 0f) > revealDistance * if (swiped) .67f else .33f)
                drag = null
            }
        ) { change, delta ->
            change.consume()
            drag = ((drag ?: 0f) - delta).coerceIn(0f, revealDistance)
        }
    }.semantics {
        customActions = listOf(
            CustomAccessibilityAction("Edit quote") { edit(); true },
            CustomAccessibilityAction("Delete quote") { delete(); true }
        )
    }
    Box(Modifier.fillMaxWidth().clip(radius).then(gesture)) {
        if (offset > 0f) Row(
            Modifier.matchParentSize().offset { IntOffset((revealDistance - offset).toInt(), 0) },
            horizontalArrangement = Arrangement.End
        ) {
            listOf(
                Triple("Edit", Icons.Outlined.Edit, Ink) to edit,
                Triple("Delete", Icons.Outlined.DeleteOutline, RailRed) to delete
            ).forEach { (action, callback) ->
                Column(Modifier.width(64.dp).fillMaxHeight().background(action.third.copy(alpha = .12f))
                    .appHapticClickable(enabled = swiped, onClick = callback),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(action.second, null, Modifier.size(18.dp), tint = action.third)
                    Text(action.first, color = action.third, fontFamily = ManropeFamily, fontSize = 11.sp)
                }
            }
        }
        ThreadGlassPanel(16.dp, modifier = Modifier.fillMaxWidth()
            .offset { IntOffset(-offset.toInt(), 0) }.clip(radius), horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
        }
    }
}

private fun LazyListScope.sourceItems(quotes: DayQuotes, edit: (QuoteEditorRequest) -> Unit) {
    item(key = "sources-summary") {
        Caption("QUOTE SOURCES")
        BodyCaption("Turn sources on or off for the Home quote rotation.")
    }
    items(quotes.books, key = { "source-${it.id}" }) { book ->
        var confirmDelete by rememberSaveable(book.id) { mutableStateOf(false) }
        ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(book.title, color = Ink, fontFamily = ManropeFamily, fontSize = 19.sp, lineHeight = 24.sp)
                        BodyCaption(listOfNotNull(book.author.takeIf { it.isNotBlank() }, "${book.lines.size} quotes").joinToString(" · "))
                    }
                    Switch(checked = quotes.bookEnabled(book.id), onCheckedChange = { quotes.setBookEnabled(book.id, it) },
                        modifier = Modifier.semantics { contentDescription = "Include ${book.title}" }, colors = settingsSwitchColors())
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                    QuoteAction("Edit source") { edit(QuoteEditorRequest("Edit source", book.title, book.author) { title, author, _ -> quotes.saveBook(book.id, title, author) }) }
                    QuoteAction("Delete source") { confirmDelete = true }
                }
                if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete ${book.title}?") },
                    text = { Text("This removes the source and its quotes.") },
                    confirmButton = { TextButton(onClick = { quotes.removeBook(book.id); confirmDelete = false }) { Text("Delete") } },
                    dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
            }
        }
    }
}
