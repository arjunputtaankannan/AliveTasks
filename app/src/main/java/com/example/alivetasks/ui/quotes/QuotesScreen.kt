package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAdd
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.library.CollectionOverview
import com.example.alivetasks.ui.search.ThreadSearchMatch

/** Shared layout and page-local interaction state for Quotes and Books. */
@Composable
internal fun QuotesScreen(
    title: String,
    backLabel: String,
    total: Int,
    back: () -> Unit,
    background: @Composable () -> Unit,
    addAction: FloatingQuickAddAction,
    add: () -> QuoteEditorRequest,
    searchMatches: (String) -> List<ThreadSearchMatch>,
    itemKeys: List<String>,
    initialItemKey: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: LazyListScope.(swiped: String?, onSwipe: (String?) -> Unit, edit: (QuoteEditorRequest) -> Unit) -> Unit
) {
    var editor by remember { mutableStateOf<QuoteEditorRequest?>(null) }
    var swipedRow by remember { mutableStateOf<String?>(null) }
    var quickAddExpanded by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberLazyListState()
    val resultsScroll = rememberLazyListState()
    LaunchedEffect(initialItemKey, itemKeys) {
        val index = initialItemKey?.let(itemKeys::indexOf) ?: -1
        if (index >= 0) scroll.scrollToItem(index + 1)
    }
    Box(Modifier.fillMaxSize()) {
        background()
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            state = scroll,
            contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 3.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "collection-header") {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    ThemedBackButton(backLabel, back)
                    Spacer(Modifier.weight(1f))
                    headerAction?.invoke()
                }
                CollectionOverview(title, total, emptyList())
            }
            content(swipedRow, { swipedRow = it }, { editor = it })
        }
        FloatingQuickAdd(
            expanded = quickAddExpanded,
            onExpandedChange = { quickAddExpanded = it },
            onQuickAdd = {}, onHomeChoice = null, showHabits = false,
            searchMatches = { searchMatches(it) },
            query = query,
            onQueryChange = { query = it },
            resultsScroll = resultsScroll,
            notesLoaded = true,
            onSearchResult = { key ->
                val index = itemKeys.indexOf(key)
                if (index >= 0) {
                    query = null
                    quickAddExpanded = false
                    swipedRow = null
                    scroll.requestScrollToItem(index + 1)
                }
            },
            modifier = Modifier.fillMaxSize(),
            quickActions = listOf(addAction),
            onQuickAction = { editor = add() }
        )
        editor?.let { request -> key(request) { QuoteEditorSheet(request) { editor = null } } }
    }
}
