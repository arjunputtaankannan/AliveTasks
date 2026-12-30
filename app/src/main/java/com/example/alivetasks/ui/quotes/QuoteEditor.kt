package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons

internal data class QuoteEditorRequest(
    val heading: String,
    val initialText: String,
    val initialAuthor: String? = null,
    val standalone: Boolean = false,
    val initialBookId: String? = null,
    val books: List<QuoteBook> = emptyList(),
    val isBook: Boolean = false,
    val save: (String, String, String?) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuoteEditorSheet(request: QuoteEditorRequest, dismiss: () -> Unit) {
    val text = rememberTextFieldState(request.initialText)
    val author = rememberTextFieldState(request.initialAuthor.orEmpty())
    val titleFocus = remember { FocusRequester() }
    val authorFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var bookId by remember { mutableStateOf(request.initialBookId) }
    var choosingBook by remember { mutableStateOf(false) }
    var titleRequired by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val hasChanges by rememberUpdatedState(
        text.text.toString() != request.initialText ||
            author.text.toString() != request.initialAuthor.orEmpty() || bookId != request.initialBookId
    )
    val leave by rememberUpdatedState(newValue = {
        if (hasChanges) {
            keyboard?.hide()
            confirmDiscard = true
        } else dismiss()
    })
    val confirmSheetChange: (SheetValue) -> Boolean = remember {
        { target ->
            if (target == SheetValue.Hidden && hasChanges) {
                leave()
                false
            } else true
        }
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirmSheetChange)
    val titleLabel = if (request.isBook) "Book title" else "Quote"
    val itemLabel = if (request.isBook) "book" else "quote"
    val linkedBook = request.books.firstOrNull { it.id == bookId }
    val bookChoices = remember(request.books) { request.books.map {
        CaptureChoice(it.id, it.title, it.author.takeIf(String::isNotBlank))
    } }
    val canChooseBook = !request.isBook && bookChoices.isNotEmpty()
    val openBook = { keyboard?.hide(); choosingBook = true }

    FocusCreationTitle(state, titleFocus)
    CreationTray(state, leave) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TrayTitleLayout(request.heading, icon = {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(if (request.isBook) ModernIcons.RoundedBook else ModernIcons.RoundedQuote,
                        contentDescription = null, tint = Muted, modifier = Modifier.size(24.dp))
                }
            }, trailing = {
                CaptureSaveIcon(true, "Save $itemLabel") {
                    if (text.text.isBlank()) {
                        titleRequired = true
                        titleFocus.requestFocus()
                        keyboard?.show()
                    } else {
                        keyboard?.hide()
                        request.save(text.text.toString(), author.text.toString(), bookId)
                        dismiss()
                    }
                }
            }) {
                TrayInput(text, titleLabel, if (request.isBook) "Enter a book title" else "Write a quote",
                    titleFocus, enabled = true, isTitle = true)
            }
            if (titleRequired && text.text.isBlank()) {
                Text(if (request.isBook) "Enter a book title." else "Enter a quote.", color = RailRed)
            }
            if (request.isBook || request.standalone) {
                TrayInput(author, if (request.isBook) "Author" else "Source",
                    if (request.isBook) "Add an author" else "Add a source",
                    authorFocus, enabled = true, isTitle = false)
            }
            if (linkedBook != null && canChooseBook) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp)) {
                    QuickAddValue(linkedBook.title, ModernIcons.RoundedBook, enabled = true,
                        removeLabel = "Clear linked book", remove = { bookId = null }, open = openBook)
                }
            }
        }
        if (canChooseBook) {
            HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CaptureLinkButton(CaptureLink.BOOK, bookId != null, enabled = true, open = openBook)
            }
        }
    }
    if (choosingBook) {
        CaptureLinkPicker(CaptureLink.BOOK, bookChoices, setOfNotNull(bookId),
            dismiss = { choosingBook = false }, clearLabel = "No book", title = "Choose a book") { selected ->
            bookId = selected.singleOrNull()
            choosingBook = false
        }
    }
    if (confirmDiscard) CaptureDiscardDialog(itemLabel, { confirmDiscard = false }, dismiss)
}
