package com.example.alivetasks.ui.daythread

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyListScope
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

private data class QuoteBook(val id: String, val title: String, val author: String, val excerpts: List<Pair<String, String>>) {
    val quotes = excerpts.map { (id, text) -> DayQuote(id, text, "$author · $title") }
}

private val quoteBooks = listOf(
    QuoteBook("atomic-habits", "Atomic Habits", "James Clear", listOf(
        "atomic-habits" to "You do not rise to the level of your goals. You fall to the level of your systems.",
        "atomic-compound" to "Habits are the compound interest of self-improvement."
    )),
    QuoteBook("eat-that-frog", "Eat That Frog!", "Brian Tracy", listOf(
        "eat-that-frog" to "If you have to eat two frogs, eat the ugliest one first.",
        "frog-forced-efficiency" to "There is never enough time to do everything, but there is always enough time to do the most important thing."
    )),
    QuoteBook("gtd", "Getting Things Done", "David Allen", listOf(
        "gtd-ideas" to "Your mind is for having ideas, not holding them.",
        "gtd-mind-like-water" to "Mind like water."
    )),
    QuoteBook("essentialism", "Essentialism", "Greg McKeown", listOf(
        "essentialism-less" to "Doing less, but better.",
        "essentialism-right-thing" to "The right thing, in the right way, at the right time."
    ))
)

private val starterNotes = listOf(
    DayQuote("little-progress", "A little progress, every day.", ""),
    DayQuote("rest", "Rest is part of making progress.", "")
)
private val previousBookQuoteIds = setOf("atomic-habits", "eat-that-frog")
private val bookQuoteIds = quoteBooks.flatMap { it.quotes }.mapTo(mutableSetOf()) { it.id }

internal class DayQuotes(private val prefs: SharedPreferences) {
    private val previous = readQuotes("daily_quotes")
    var entries by mutableStateOf(readQuotes("daily_custom_quotes")
        ?: previous?.filterNot { it.id in previousBookQuoteIds } ?: starterNotes)
        private set

    private var disabledBooks by mutableStateOf(prefs.getStringSet("daily_disabled_quote_books", emptySet()).orEmpty().toSet())
    private var removedQuotes by mutableStateOf(
        prefs.getStringSet("daily_removed_book_quotes", null)?.toSet()
            ?: previous?.let { previousBookQuoteIds - it.map { quote -> quote.id }.toSet() }.orEmpty()
    )

    private fun readQuotes(key: String): List<DayQuote>? {
        val stored = prefs.getString(key, null) ?: return null
        return runCatching {
            val quotes = JSONArray(stored)
            List(quotes.length()) { index ->
                val item = quotes.getJSONObject(index)
                DayQuote(item.getString("id"), item.getString("text"), item.optString("source"))
            }
        }.getOrNull()
    }

    fun bookEnabled(id: String) = id !in disabledBooks
    fun includesQuote(id: String) = id !in removedQuotes

    fun setBookEnabled(id: String, enabled: Boolean) {
        disabledBooks = if (enabled) disabledBooks - id else disabledBooks + id
        prefs.edit().putStringSet("daily_disabled_quote_books", disabledBooks).apply()
    }

    fun forDate(date: LocalDate): DayQuote? {
        val quotes = quoteBooks.filter { bookEnabled(it.id) }
            .flatMap { book -> book.quotes.filter { includesQuote(it.id) } } + entries
        if (quotes.isEmpty()) return null
        return quotes[Math.floorMod(date.toEpochDay(), quotes.size.toLong()).toInt()]
    }

    fun add(text: String, source: String) {
        if (text.isBlank()) return
        save(entries + DayQuote(UUID.randomUUID().toString(), text.trim(), source.trim()))
    }

    fun remove(id: String) {
        if (id in bookQuoteIds) {
            removedQuotes = removedQuotes + id
            prefs.edit().putStringSet("daily_removed_book_quotes", removedQuotes).apply()
        } else {
            save(entries.filterNot { it.id == id })
        }
    }

    private fun save(quotes: List<DayQuote>) {
        val json = JSONArray()
        quotes.forEach { quote ->
            json.put(JSONObject().put("id", quote.id).put("text", quote.text).put("source", quote.source))
        }
        prefs.edit().putString("daily_custom_quotes", json.toString()).apply()
        entries = quotes
    }
}
@Composable
internal fun DailyQuoteText(quote: DayQuote, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(quote.text, color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp)
        if (quote.source.isNotBlank()) BodyCaption(quote.source)
    }
}

internal fun LazyListScope.quoteLibrary(quotes: DayQuotes, back: () -> Unit) {
    item(key = "quotes-header") {
        ThemedBackButton("← SETTINGS", back)
        Spacer(Modifier.height(8.dp))
        DayThreadHeading("Quotes")
        BodyCaption("Turn on books to include their quotes on Home.")
    }
    item(key = "book-quotes-heading") { Caption("BOOKS") }
    items(quoteBooks, key = { "book-${it.id}" }) { book ->
        var expanded by rememberSaveable { mutableStateOf(false) }
        val included = book.quotes.filter { quotes.includesQuote(it.id) }
        ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(role = Role.Button,
                                onClickLabel = if (expanded) "Hide quotes" else "Show quotes") { expanded = !expanded }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(book.title, color = Ink, style = MaterialTheme.typography.titleMedium)
                            BodyCaption("${book.author} · ${included.size} quotes")
                        }
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = Muted)
                    }
                    Switch(checked = quotes.bookEnabled(book.id), onCheckedChange = { quotes.setBookEnabled(book.id, it) },
                        modifier = Modifier.padding(horizontal = 8.dp).semantics {
                            contentDescription = "Show ${book.title} quotes on Home"
                        },
                        colors = settingsSwitchColors())
                }
                if (expanded) {
                    if (included.isEmpty()) BodyCaption("No quotes in this book.", Modifier.padding(8.dp))
                    included.forEach { quote ->
                        HorizontalDivider(color = Ink.copy(alpha = .12f))
                        Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(quote.text, Modifier.weight(1f), color = Muted,
                                fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp)
                            IconButton(onClick = { quotes.remove(quote.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Remove quote", tint = Muted)
                            }
                        }
                    }
                }
            }
        }
    }
    item(key = "custom-quotes-heading") { Caption("MY QUOTES", Modifier.padding(top = 8.dp)) }
    item(key = "quote-editor") {
        var adding by rememberSaveable { mutableStateOf(false) }
        var text by rememberSaveable { mutableStateOf("") }
        var source by rememberSaveable { mutableStateOf("") }
        if (!adding) {
            FPrimaryButton("Add quote") { adding = true }
        } else {
            ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultInput(text, { text = it.take(280) }, "Quote")
                    VaultInput(source, { source = it.take(120) }, "Author or book (optional)", singleLine = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { adding = false; text = ""; source = "" }) { Text("Cancel") }
                        TextButton(enabled = text.isNotBlank(), onClick = {
                            quotes.add(text, source)
                            adding = false
                            text = ""
                            source = ""
                        }) { Text("Save quote") }
                    }
                }
            }
        }
    }
    if (quotes.entries.isEmpty()) item(key = "quotes-empty") {
        BodyCaption("Add a quote to show it on Home.")
    }
    items(quotes.entries, key = { it.id }) { quote ->
        ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DailyQuoteText(quote, Modifier.weight(1f))
                IconButton(onClick = { quotes.remove(quote.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, "Remove quote", tint = Muted)
                }
            }
        }
    }
}
