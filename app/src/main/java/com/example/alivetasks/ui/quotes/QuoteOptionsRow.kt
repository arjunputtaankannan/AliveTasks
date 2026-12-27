package com.example.alivetasks.ui.quotes

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.DetailOptionsMenu
import com.example.alivetasks.ui.common.ThreadGlassPanel
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption

@Composable
internal fun QuoteOptionsRow(
    itemType: String,
    edit: () -> Unit,
    delete: () -> Unit,
    content: @Composable () -> Unit
) {
    ThreadGlassPanel(16.dp, modifier = Modifier.fillMaxWidth(), horizontalEdgeHighlights = true) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { content() }
            DetailOptionsMenu("$itemType options", compact = true) { dismiss ->
                TaskViewMenuOption("Edit", icon = ModernIcons.PenNib) { dismiss(); edit() }
                TaskViewMenuOption("Delete", icon = ModernIcons.Trash) { dismiss(); delete() }
            }
        }
    }
}
