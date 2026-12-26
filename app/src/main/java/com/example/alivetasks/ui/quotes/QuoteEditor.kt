package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons

internal data class QuoteEditorRequest(
    val heading: String,
    val initialText: String,
    val initialAuthor: String? = null,
    val standalone: Boolean = false,
    val initialBookId: String? = null,
    val books: List<QuoteBook> = emptyList(),
    val save: (String, String, String?) -> Unit
)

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
internal fun QuoteEditorSheet(request: QuoteEditorRequest, dismiss: () -> Unit) {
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
