package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionEmptyState
import com.example.alivetasks.ui.search.ThreadSearchMatch

internal val AddBookAction = FloatingQuickAddAction("book", "Add book", ModernIcons.RoundedBook)

internal fun DayQuotes.newBookRequest() =
    QuoteEditorRequest("Add a book", "", "", isBook = true) { title, author, _ ->
        saveBook(null, title, author)
    }

@Composable
internal fun booksPageContent(quotes: DayQuotes): QuotePageContent {
    var confirmDeleteBook by remember { mutableStateOf<QuoteBook?>(null) }
    val content = QuotePageContent(
        title = "Books",
        total = quotes.books.size,
        itemKeys = quotes.books.map { it.id },
        searchMatches = { query -> quotes.searchBooks(query).map { ThreadSearchMatch(it.title, "Book", it.id) } },
        addAction = AddBookAction,
        add = quotes::newBookRequest
    ) { edit ->
        bookItems(quotes, edit, delete = { confirmDeleteBook = it })
    }
    confirmDeleteBook?.let { book ->
        var deleteBookQuotes by rememberSaveable(book.id) { mutableStateOf(false) }
        ThreadAlertDialog(
            onDismissRequest = { confirmDeleteBook = null },
            title = { Text("Delete ${book.title}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyCaption("Choose whether to keep this book’s quotes.")
                    Row(
                        Modifier.fillMaxWidth()
                            .semantics {
                                toggleableState = androidx.compose.ui.state.ToggleableState(deleteBookQuotes)
                                contentDescription = "Also delete all ${book.lines.size} quotes"
                            }
                            .appHapticClickable(role = androidx.compose.ui.semantics.Role.Checkbox) {
                                deleteBookQuotes = !deleteBookQuotes
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TaskCheckboxMark(deleteBookQuotes, size = 22.dp)
                        Text("Also delete all ${book.lines.size} quotes", color = Ink, fontFamily = PrimaryFontFamily)
                    }
                    if (!deleteBookQuotes && book.lines.isNotEmpty())
                        BodyCaption("Unchecked quotes will stay in your quote list.")
                }
            },
            confirmButton = {
                HapticTextButton(onClick = {
                    quotes.removeBook(book.id, deleteBookQuotes)
                    confirmDeleteBook = null
                }) { Text("Delete book", color = RailRed) }
            },
            dismissButton = {
                HapticTextButton(onClick = { confirmDeleteBook = null }) { Text("Cancel", color = Ink) }
            },
            containerColor = Paper
        )
    }
    return content
}

private fun DayQuotes.searchBooks(query: String): List<QuoteBook> {
    val term = query.trim()
    return books.filter { it.title.contains(term, ignoreCase = true) || it.author.contains(term, ignoreCase = true) }
}

internal fun DayQuotes.bookSearchMatches(query: String): List<ThreadSearchMatch> =
    searchBooks(query).map { ThreadSearchMatch(it.title, "Book", "Books/${it.id}") }

private fun LazyListScope.bookItems(
    quotes: DayQuotes,
    edit: (QuoteEditorRequest) -> Unit, delete: (QuoteBook) -> Unit
) {
    if (quotes.books.isEmpty()) item {
        CollectionEmptyState("No books yet.", "Add book", actionIcon = ModernIcons.RoundedBook,
            detail = "Add a book to keep its quotes together.") { edit(quotes.newBookRequest()) }
    }
    items(quotes.books, key = { it.id }) { book ->
        val editBook = {
            edit(QuoteEditorRequest("Edit book", book.title, book.author, isBook = true) { title, author, _ ->
                quotes.saveBook(book.id, title, author)
            })
        }
        QuoteBookRow(book, edit = editBook, delete = { delete(book) })
    }
}

@Composable
private fun QuoteBookRow(book: QuoteBook, edit: () -> Unit, delete: () -> Unit) {
    QuoteOptionsRow(itemType = "book", edit = edit, delete = delete) {
        Column(Modifier.fillMaxWidth().appHapticClickable(onClickLabel = "Edit book", onClick = edit)) {
            Text(book.title, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            val quoteCount = "${book.lines.size} quotes"
            BodyCaption(if (book.author.isBlank()) quoteCount else "${book.author} · $quoteCount")
        }
    }
}
