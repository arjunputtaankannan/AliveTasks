package com.example.alivetasks.ui.projects

import androidx.compose.foundation.lazy.LazyListScope
import com.example.alivetasks.ui.library.LibraryCollectionState
import com.example.alivetasks.ui.library.LibraryCollectionKind
import com.example.alivetasks.ui.library.libraryCollectionItems

/** Projects page entry point; shared collection rendering lives in the library feature. */
internal fun LazyListScope.ProjectsScreen(state: LibraryCollectionState) {
    libraryCollectionItems(kind = LibraryCollectionKind.Projects, state = state)
}
