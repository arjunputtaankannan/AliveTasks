package com.example.alivetasks.ui.quotes
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(quote.text, color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp)
        if (quote.source.isNotBlank()) BodyCaption(quote.source)
    }
}

@Composable
internal fun HomeQuote(quote: DayQuote) {
    val compact = LocalCompactHome.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (quote.source.startsWith("Inspired by ")) quote.text
            else "“" + quote.text.trim().removeSurrounding("“", "”") + "”",
            color = Ink, fontFamily = ManropeFamily, fontSize = if (compact) 14.sp else 16.sp,
            lineHeight = if (compact) 19.sp else 24.sp,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
        )
        val attribution = quote.source.removeSuffix(" · Original takeaway").trim()
        if (!compact && attribution.isNotBlank()) {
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
    val save: (String, String) -> Unit
)

@Composable
private fun QuoteEditor(
    initialText: String,
    initialAuthor: String? = null,
    onCancel: () -> Unit,
    standalone: Boolean = false,
    onSave: (String, String) -> Unit
) {
    var text by rememberSaveable(initialText) { mutableStateOf(initialText) }
    var author by rememberSaveable(initialAuthor) { mutableStateOf(initialAuthor.orEmpty()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Caption(if (standalone) "YOUR QUOTE" else if (initialAuthor == null) "BOOK QUOTE" else "BOOK DETAILS")
        OutlinedTextField(text, { text = it }, label = { Text(if (initialAuthor == null || standalone) "Quote" else "Book title") },
            modifier = Modifier.fillMaxWidth(), minLines = if (initialAuthor == null || standalone) 3 else 1,
            shape = RoundedCornerShape(HomeControlRadius),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink, unfocusedTextColor = Ink,
                focusedBorderColor = Accent, unfocusedBorderColor = Muted.copy(alpha = .55f), cursorColor = Accent,
                focusedLabelColor = Accent, unfocusedLabelColor = Muted))
        if (initialAuthor != null) OutlinedTextField(author, { author = it }, label = { Text(if (standalone) "Source (optional)" else "Author") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(HomeControlRadius),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink, unfocusedTextColor = Ink,
                focusedBorderColor = Accent, unfocusedBorderColor = Muted.copy(alpha = .55f), cursorColor = Accent,
                focusedLabelColor = Accent, unfocusedLabelColor = Muted))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            FActionButton("Cancel", primary = false, action = onCancel)
            FActionButton("Save", primary = true, action = { if (text.isNotBlank()) onSave(text, author) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuoteEditorSheet(request: QuoteEditorRequest, dismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper,
        contentColor = Ink,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Muted.copy(alpha = .55f)) }
    ) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DayThreadHeading(request.heading)
            BodyCaption("Keep the words you want to return to.")
            ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
                QuoteEditor(request.initialText, request.initialAuthor, dismiss,
                    standalone = request.standalone) { text, author ->
                    request.save(text, author)
                    dismiss()
                }
            }
        }
    }
}

@Composable
internal fun QuotesScreen(quotes: DayQuotes, back: () -> Unit, background: @Composable () -> Unit) {
    // A fresh list outside the drawer layer gives Quotes its own draw on entry.
    val scroll = remember { LazyListState() }
    var editor by remember { mutableStateOf<QuoteEditorRequest?>(null) }
    Box(Modifier.fillMaxSize()) {
        background()
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            state = scroll,
            contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 3.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            quoteLibrary(quotes, back) { editor = it }
        }
        editor?.let { request -> QuoteEditorSheet(request) { editor = null } }
    }
}

private fun LazyListScope.quoteLibrary(quotes: DayQuotes, back: () -> Unit, edit: (QuoteEditorRequest) -> Unit) {
    item(key = "quotes-header") {
        ThemedBackButton("← SETTINGS", back)
        DayThreadHeading("Quotes")
        BodyCaption("Manage books and their quotes for Home.")
    }
    item(key = "book-quotes-heading") { Caption("BOOKS") }
    items(quotes.books, key = { "book-${it.id}" }) { b ->
        var expanded by rememberSaveable { mutableStateOf(false) }
        var confirmDelete by rememberSaveable { mutableStateOf(false) }
        ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).heightIn(min = 48.dp)
                        .appHapticClickable { expanded = !expanded }.padding(8.dp)) {
                        Text(b.title, color = Ink, style = MaterialTheme.typography.titleMedium)
                        BodyCaption(listOfNotNull(b.author.takeIf { it.isNotBlank() }, "${b.lines.size} entries").joinToString(" · "))
                    }
                    Switch(checked = quotes.bookEnabled(b.id), onCheckedChange = { quotes.setBookEnabled(b.id, it) },
                        modifier = Modifier.padding(horizontal = 8.dp).semantics { contentDescription = "Include ${b.title}" },
                        colors = settingsSwitchColors())
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, "Expand book", tint = Muted)
                    }
                }
                if (expanded) {
                    HorizontalDivider(color = Ink.copy(alpha = .12f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                        QuoteAction("Edit book") { edit(QuoteEditorRequest("Edit book", b.title, b.author) { title, author -> quotes.saveBook(b.id, title, author) }) }
                        QuoteAction("Delete book") { confirmDelete = true }
                    }
                    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
                        title = { Text("Delete ${b.title}?") },
                        text = { Text("This removes the book and its quotes.") },
                        confirmButton = { TextButton(onClick = { quotes.removeBook(b.id); confirmDelete = false }) { Text("Delete") } },
                        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
                    b.lines.forEach { line ->
                        HorizontalDivider(color = Ink.copy(alpha = .12f))
                        DailyQuoteText(b.display(line), Modifier.padding(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                            QuoteAction("Edit") { edit(QuoteEditorRequest("Edit quote", line.text) { text, _ -> quotes.saveLine(b.id, line.id, text) }) }
                            QuoteAction("Remove") { quotes.removeLine(b.id, line.id) }
                        }
                    }
                    FPrimaryButton("Add quote") { edit(QuoteEditorRequest("Add quote", "") { text, _ -> quotes.saveLine(b.id, null, text) }) }
                }
            }
        }
    }
    item(key = "add-book") {
        FPrimaryButton("Add book") { edit(QuoteEditorRequest("Add a book", "", "") { title, author -> quotes.saveBook(null, title, author) }) }
    }
    item(key = "custom-quotes-heading") { Caption("MY QUOTES", Modifier.padding(top = 8.dp)) }
    items(quotes.entries, key = { it.id }) { q ->
        ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                DailyQuoteText(q, Modifier.padding(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                    QuoteAction("Edit") { edit(QuoteEditorRequest("Edit quote", q.text, q.source, standalone = true) { text, author -> quotes.editEntry(q.id, text, author) }) }
                    QuoteAction("Remove") { quotes.remove(q.id) }
                }
            }
        }
    }
    item(key = "add-custom-quote") {
        FPrimaryButton("Add standalone quote") { edit(QuoteEditorRequest("Add a quote", "", "", standalone = true) { text, author -> quotes.add(text, author) }) }
    }
}
