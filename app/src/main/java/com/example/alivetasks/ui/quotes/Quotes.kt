package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionEmptyState
import com.example.alivetasks.ui.navigation.TutorialControl
import com.example.alivetasks.ui.navigation.tutorialAnchor
import com.example.alivetasks.ui.search.ThreadSearchMatch

internal val AddQuoteAction = FloatingQuickAddAction("quote", "Add quote", ModernIcons.RoundedQuote)

internal fun DayQuotes.newQuoteRequest() =
    QuoteEditorRequest("Add quote", "", "", standalone = true, books = books) { text, source, bookId ->
        if (bookId == null) add(text, source) else saveLine(bookId, null, text)
    }

internal fun quotesPageContent(quotes: DayQuotes): QuotePageContent {
    val all = quotes.managedQuotes()
    return QuotePageContent(
        title = "Quotes",
        total = all.size,
        itemKeys = all.map { it.key },
        searchMatches = { query -> all.searchQuotes(query).map { ThreadSearchMatch(it.quote.text, "Quote", it.key) } },
        addAction = AddQuoteAction,
        add = quotes::newQuoteRequest
    ) { edit ->
        quoteItems(quotes, all, edit)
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
    quotes: DayQuotes, all: List<ManagedQuote>, edit: (QuoteEditorRequest) -> Unit
) {
    if (all.isEmpty()) item {
        CollectionEmptyState("No quotes yet.", "Add quote", actionIcon = ModernIcons.RoundedQuote,
            detail = "Save a line you want to remember.") { edit(quotes.newQuoteRequest()) }
    }
    itemsIndexed(all, key = { _, item -> item.key }) { index, item ->
        val editQuote: () -> Unit = {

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
        QuoteOptionsRow("quote",
            edit = editQuote,
            delete = {
                val bookId = item.bookId
                val lineId = item.lineId
                if (bookId != null && lineId != null) quotes.removeLine(bookId, lineId) else quotes.remove(item.quote.id)
            }
        ) {
            val tutorial = if (index == 0) Modifier.tutorialAnchor(TutorialControl.QuoteItem, editQuote) else Modifier
            DailyQuoteText(item.quote, tutorial.fillMaxWidth()
                .appHapticClickable(onClickLabel = "Edit quote", onClick = editQuote))
        }
    }
}

@Composable
internal fun DailyQuoteText(quote: DayQuote, modifier: Modifier = Modifier) {
    QuoteTextContent(quote, modifier, compact = false, showAttribution = true, wrapInQuotes = false)
}

@Composable
internal fun HomeQuote(quote: DayQuote) {
    val compact = LocalCompactHome.current
    QuoteTextContent(quote, Modifier.fillMaxWidth(), compact, showAttribution = !compact, inlineAttribution = true)
}

@Composable
private fun QuoteTextContent(
    quote: DayQuote, modifier: Modifier, compact: Boolean, showAttribution: Boolean,
    wrapInQuotes: Boolean = true, inlineAttribution: Boolean = false
) {
    val text = when {
        !wrapInQuotes -> quote.text.trim().removeSurrounding("\"", "\"").removeSurrounding("“", "”")
        quote.source.startsWith("Inspired by ") -> quote.text
        else -> "“" + quote.text.trim().removeSurrounding("“", "”") + "”"
    }
    val style = TextStyle(
        color = Ink, fontFamily = PrimaryFontFamily, fontSize = if (compact) 14.sp else 16.sp,
        lineHeight = if (compact) 19.sp else 24.sp,
        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
    )
    val attribution = quote.source.removeSuffix(" · Original takeaway").trim().takeIf {
        showAttribution && it.isNotBlank()
    }
    if (inlineAttribution && attribution != null) {
        HomeQuoteAttribution(text, quote.bookTitle ?: attribution, modifier, style)
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
        Text(text, style = style)
        if (attribution != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                BodyCaption("— $attribution")
            }
        }
    }
}

@Composable
private fun HomeQuoteAttribution(text: String, attribution: String, modifier: Modifier, style: TextStyle) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val captionStyle = TextStyle(color = Muted, fontFamily = SecondaryFontFamily, fontSize = 10.sp)
        val captionWidth = with(density) {
            measurer.measure(attribution, captionStyle, maxLines = 1, softWrap = false).size.width.toDp() + 14.dp
        }
        val capsuleWidth = minOf(captionWidth, maxWidth)
        val annotated = buildAnnotatedString {
            append(text)
            append(" ")
            appendInlineContent("attribution", attribution)
        }
        val capsule = InlineTextContent(
            Placeholder(with(density) { capsuleWidth.toSp() }, 18.sp, PlaceholderVerticalAlign.TextCenter)
        ) {
            Box(
                Modifier.fillMaxSize().background(Ink.copy(alpha = .07f), RoundedCornerShape(HomeControlRadius / 2))
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(attribution, style = captionStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(annotated, style = style, inlineContent = mapOf("attribution" to capsule))
    }
}
