package com.example.alivetasks.ui.library

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class SavedViewSlots(private val prefs: SharedPreferences, private val baseKey: String) {
    var entries by mutableStateOf(readEntries())
        private set

    fun add(value: String) {
        val occupied = readEntries()
        val slot = (1..Limit).firstOrNull { it !in occupied } ?: return
        prefs.edit().putString(key(slot), value).apply()
        entries = readEntries()
    }

    fun remove(slot: Int) {
        prefs.edit().remove(key(slot)).apply()
        entries = readEntries()
    }

    private fun readEntries(): Map<Int, String> = buildMap {
        for (slot in 1..Limit) {
            prefs.getString(key(slot), null)?.let { put(slot, it) }
        }
    }

    // Slot 1 uses the original preference key so existing saved views retain their contents.
    private fun key(slot: Int): String = if (slot == 1) baseKey else "${baseKey}_$slot"

    companion object {
        const val Limit = 3
    }
}
