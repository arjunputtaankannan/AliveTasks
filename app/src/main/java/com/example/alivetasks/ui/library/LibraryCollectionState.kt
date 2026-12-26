package com.example.alivetasks.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.alivetasks.data.model.CollectionBatchAction

/** Data and actions shared by the Tasks, Projects, and Notes collection pages. */
internal data class LibraryCollectionState(
    val filters: CollectionFilter,
    val visit: (String) -> Unit,
    val selection: CollectionSelection,
    val applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    val collapseTaskGroupsByDefault: Boolean,
    val onChanged: () -> Unit,
    val pinnedBackground: @Composable () -> Modifier
)
