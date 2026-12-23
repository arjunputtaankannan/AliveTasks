package com.example.alivetasks.ui.notes

import com.example.alivetasks.data.repository.NotesFeedRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class NotesFeedStateHolder(repository: NotesFeedRepository, scope: CoroutineScope) {
    val feed: StateFlow<NotesFeedState> = repository.observeAllNotes()
        .map { rows ->
            NotesFeedState(
                notes = rows,
                loaded = true,
                previews = rows.associate { item -> item.note.id to noteListPreview(item.note.content) }
            )
        }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), NotesFeedState())

    val notes = feed.map { it.notes }.stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val loaded = feed.map { it.loaded }.stateIn(scope, SharingStarted.WhileSubscribed(5000L), false)

    private fun noteListPreview(content: String): String {
        content.lineSequence().forEach { raw ->
            var line = raw.trimStart()
            when {
                line.startsWith('#') -> line = line.dropWhile { it == '#' }.trimStart()
                line.startsWith("[x]", true) || line.startsWith("[ ]") -> line = line.drop(3).trimStart()
                line.startsWith('-') || line.startsWith('*') -> line = line.drop(1).trimStart()
            }
            if (line.isNotBlank()) return line.trim().take(250)
        }
        return ""
    }
}
