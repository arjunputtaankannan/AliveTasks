package com.example.alivetasks.ui.notes

import androidx.compose.foundation.lazy.LazyListScope
import com.example.alivetasks.ui.library.LibraryCollectionState
import com.example.alivetasks.ui.library.libraryCollectionItems

/** Notes page entry point; shared collection rendering lives in the library feature. */
internal fun LazyListScope.NotesScreen(state: LibraryCollectionState) {
    libraryCollectionItems(kind = "Notes", state = state)
}
