package com.example.alivetasks.ui.tasks

import androidx.compose.foundation.lazy.LazyListScope
import com.example.alivetasks.ui.library.LibraryCollectionState
import com.example.alivetasks.ui.library.LibraryCollectionKind
import com.example.alivetasks.ui.library.libraryCollectionItems

/** Tasks page entry point; shared collection rendering lives in the library feature. */
internal fun LazyListScope.TasksScreen(state: LibraryCollectionState) {
    libraryCollectionItems(kind = LibraryCollectionKind.Tasks, state = state)
}
