package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.navigation.LibraryTrigger
import com.example.alivetasks.ui.search.ThreadSearchMatch

@Composable
internal fun QuotesPage(
    quotes: DayQuotes, openLibrary: () -> Unit, openBooks: () -> Unit,
    background: @Composable () -> Unit, initialItemKey: String? = null
) {
    val all = quotes.managedQuotes()
    QuotesScreen(
        title = "Quotes",
        total = all.size,
        itemKeys = all.map { it.key },
        initialItemKey = initialItemKey,
        searchMatches = { query -> all.searchQuotes(query).map { ThreadSearchMatch(it.quote.text, "Quote", it.key) } },
        leadingAction = { LibraryTrigger(onClick = openLibrary) },
        background = background,
        headerAction = {
            IconButton(onClick = openBooks) {
                Icon(ModernIcons.RoundedBook, contentDescription = "Open books", tint = Ink)
            }
        },
        addAction = FloatingQuickAddAction("quote", "Add quote", ModernIcons.RoundedQuote),
        add = {
            QuoteEditorRequest("Add quote", "", "", standalone = true, books = quotes.books) { text, source, bookId ->
                if (bookId == null) quotes.add(text, source) else quotes.saveLine(bookId, null, text)
            }
        }
    ) { swiped, onSwipe, edit ->
        quoteItems(quotes, all, swiped, onSwipe, edit)
    }
}

private data class ManagedQuote(val key: String, val quote: DayQuote, val bookId: String? = null, val lineId: String? = null)

private fun DayQuotes.managedQuotes(): List<ManagedQuote> =
    books.flatMap { book -> book.lines.map { line ->
        ManagedQuote("book:${book.id}:${line.id}", book.display(line), book.id, line.id)
    } } + entries.map { ManagedQuote("custom:${it.id}", it) }

private fun List<ManagedQuote>.searchQuotes(query: String): List<ManagedQuote> {
    val term = query.trim()
    return filter { it.quote.text.contains(term, ignoreCase = true) || it.quote.source.contains(term, ignoreCase = true) }
}

internal fun DayQuotes.quoteSearchMatches(query: String): List<ThreadSearchMatch> =
    managedQuotes().searchQuotes(query).map { ThreadSearchMatch(it.quote.text, "Quote", "Quotes/${it.key}") }

private fun LazyListScope.quoteItems(
    quotes: DayQuotes, all: List<ManagedQuote>, swiped: String?, onSwipe: (String?) -> Unit, edit: (QuoteEditorRequest) -> Unit
) {
    if (all.isEmpty()) item { BodyCaption("No quotes yet. Add one to get started.") }
    items(all, key = { it.key }) { item ->
        val editQuote: () -> Unit = {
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
        }
        CollectionSwipeRow("quote", swiped == item.key,
            onSwipe = { onSwipe(if (it) item.key else null) },
            edit = editQuote,
            delete = {
                onSwipe(null)
                val bookId = item.bookId
                val lineId = item.lineId
                if (bookId != null && lineId != null) quotes.removeLine(bookId, lineId) else quotes.remove(item.quote.id)
            }
        ) {
            DailyQuoteText(item.quote, Modifier.fillMaxWidth()
                .appHapticClickable(onClickLabel = "Edit quote", onClick = editQuote))
        }
    }
}

@Composable
private fun DailyQuoteText(quote: DayQuote, modifier: Modifier = Modifier) {
    QuoteTextContent(quote, modifier, compact = false, showAttribution = true, wrapInQuotes = false)
}

@Composable
internal fun HomeQuote(quote: DayQuote) {
    val compact = LocalCompactHome.current
    QuoteTextContent(quote, Modifier.fillMaxWidth(), compact, showAttribution = !compact)
}

@Composable
private fun QuoteTextContent(quote: DayQuote, modifier: Modifier, compact: Boolean, showAttribution: Boolean, wrapInQuotes: Boolean = true) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
        Text(
            if (!wrapInQuotes) quote.text.trim().removeSurrounding("\"", "\"").removeSurrounding("“", "”")
            else if (quote.source.startsWith("Inspired by ")) quote.text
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
