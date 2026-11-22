package com.example.alivetasks.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.ui.screens.notes.NotesNoteCard

@Composable
fun HomeRecentNotesSection(
    notes: List<NoteWithRelatedNames>,
    onNoteClick: (NoteWithRelatedNames) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onSeeAllNotes: () -> Unit
) {
    if (notes.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Recent Notes",
            actionLabel = "All notes",
            onAction = onSeeAllNotes
        )
        val previewNotes = notes.take(4)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val leftNotes = previewNotes.filterIndexed { i, _ -> i % 2 == 0 }
            val rightNotes = previewNotes.filterIndexed { i, _ -> i % 2 != 0 }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                leftNotes.forEach { n ->
                    NotesNoteCard(
                        item = n,
                        selected = false,
                        onClick = { onNoteClick(n) },
                        onLongPress = { onNoteClick(n) },
                        onFavorite = { onTogglePin(n.note.id, !n.note.isPinned) }
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rightNotes.forEach { n ->
                    NotesNoteCard(
                        item = n,
                        selected = false,
                        onClick = { onNoteClick(n) },
                        onLongPress = { onNoteClick(n) },
                        onFavorite = { onTogglePin(n.note.id, !n.note.isPinned) }
                    )
                }
            }
        }
    }
}
