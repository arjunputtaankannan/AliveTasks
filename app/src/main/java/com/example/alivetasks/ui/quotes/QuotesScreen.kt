package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAdd
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.library.CollectionOverview
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import androidx.compose.ui.Alignment
import com.example.alivetasks.ui.navigation.PageControlsHeight
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import com.example.alivetasks.ui.navigation.PageTitleTopPadding
import com.example.alivetasks.ui.navigation.FloatingViewDock
import com.example.alivetasks.ui.navigation.FloatingViewTab
import com.example.alivetasks.ui.navigation.LibraryTrigger
import com.example.alivetasks.ui.navigation.ThreadDestination
import com.example.alivetasks.ui.search.ThreadSearchMatch

internal class QuotePageContent(
    val title: String,
    val total: Int,
    val addAction: FloatingQuickAddAction,
    val add: () -> QuoteEditorRequest,
    val searchMatches: (String) -> List<ThreadSearchMatch>,
    val itemKeys: List<String>,
    val content: LazyListScope.(edit: (QuoteEditorRequest) -> Unit) -> Unit
)

@Composable
internal fun QuotesScreen(
    quotes: DayQuotes,
    page: ThreadDestination,
    initialItemKey: String?,
    openLibrary: () -> Unit,
    background: @Composable () -> Unit,
    switchPage: (ThreadDestination) -> Unit
) {
    val quoteContent = quotesPageContent(quotes)
    val bookContent = booksPageContent(quotes)
    var selectedPage by remember(page) { mutableStateOf(page) }
    val selectPage: (ThreadDestination) -> Unit = { target ->
        if (target != selectedPage) {
            selectedPage = target
            switchPage(target)
        }
    }
    val current = if (selectedPage == ThreadDestination.BOOKS) bookContent else quoteContent
    val itemKeys = current.itemKeys
    val swipeHandle = remember { SwipePageHandle() }
    var editor by remember { mutableStateOf<QuoteEditorRequest?>(null) }
    var quickAddExpanded by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val quotesScroll = rememberLazyListState()
    val booksScroll = rememberLazyListState()
    val scroll = if (selectedPage == ThreadDestination.BOOKS) booksScroll else quotesScroll
    val resultsScroll = rememberLazyListState()
    val tabs = listOf(
        FloatingViewTab(ThreadDestination.QUOTES.routeName, "Quotes", ModernIcons.RoundedQuote, Icons.Filled.FormatQuote),
        FloatingViewTab(ThreadDestination.BOOKS.routeName, "Books", ModernIcons.RoundedBook, Icons.Filled.MenuBook)
    )
    val selectView: (String) -> Unit = {
        selectPage(if (it == ThreadDestination.QUOTES.routeName) ThreadDestination.QUOTES else ThreadDestination.BOOKS)
    }
    LaunchedEffect(initialItemKey, itemKeys) {
        val index = initialItemKey?.let(itemKeys::indexOf) ?: -1
        if (index >= 0) scroll.scrollToItem(index + 1)
    }
    Box(Modifier.fillMaxSize()) {
        background()
        SwipePages(
            selectedPage,
            neighbor = { step ->
                when {
                    step > 0 && selectedPage == ThreadDestination.QUOTES -> ThreadDestination.BOOKS
                    step < 0 && selectedPage == ThreadDestination.BOOKS -> ThreadDestination.QUOTES
                    else -> null
                }
            },
            onPage = selectPage,
            modifier = Modifier.fillMaxSize(),
            enabled = !quickAddExpanded && editor == null,
            handle = swipeHandle
        ) { visiblePage, _ ->
            val visible = if (visiblePage == ThreadDestination.BOOKS) bookContent else quoteContent
            LazyColumn(
                modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                state = if (visiblePage == ThreadDestination.BOOKS) booksScroll else quotesScroll,
                contentPadding = PaddingValues(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "collection-header") {
                    Box(Modifier.heightIn(min = PageControlsHeight), contentAlignment = Alignment.CenterStart) {
                        LibraryTrigger(onClick = openLibrary)
                    }
                    Spacer(Modifier.height(PageTitleTopPadding))
                    CollectionOverview(visible.title, visible.total, emptyList())
                }
                visible.content(this) { editor = it }
            }
        }
        if (!quickAddExpanded && editor == null) {
            FloatingViewDock(tabs, selectedPage.routeName, scrollState = scroll, swipeHandle = swipeHandle,
                modifier = Modifier.zIndex(1f), choose = selectView)
        }
        FloatingQuickAdd(
            expanded = quickAddExpanded,
            onExpandedChange = { quickAddExpanded = it },
            onQuickAdd = {}, showHabits = false,
            searchMatches = { current.searchMatches(it) },
            query = query,
            onQueryChange = { query = it },
            resultsScroll = resultsScroll,
            notesLoaded = true,
            onSearchResult = { key ->
                val index = itemKeys.indexOf(key)
                if (index >= 0) {
                    query = null
                    quickAddExpanded = false
                    scroll.requestScrollToItem(index + 1)
                }
            },
            modifier = Modifier.fillMaxSize(),
            quickActions = listOf(current.addAction),
            onQuickAction = { editor = current.add() }
        )
        editor?.let { request -> key(request) { QuoteEditorSheet(request) { editor = null } } }
    }
}
