package com.example.alivetasks.ui.notes

import com.example.alivetasks.data.model.NoteWithRelatedNames

/** Notes collection state shared by the Home, Library, and Search surfaces. */
data class NotesFeedState(
    val notes: List<NoteWithRelatedNames> = emptyList(),
    val loaded: Boolean = false,
    val previews: Map<String, String> = emptyMap()
)
