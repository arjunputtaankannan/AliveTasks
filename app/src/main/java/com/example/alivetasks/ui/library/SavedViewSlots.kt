package com.example.alivetasks.ui.library

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal data class SavedViewEntry(val name: String, val value: String)

internal class SavedViewSlots(private val prefs: SharedPreferences, private val baseKey: String) {
    var entries by mutableStateOf(readEntries())
        private set

    fun add(name: String, value: String) {
        val label = name.trim().take(NameLimit)
        if (label.isEmpty()) return
        val occupied = readEntries()
        val slot = (1..Limit).firstOrNull { it !in occupied } ?: return
        prefs.edit().putString(key(slot), value).putString(nameKey(slot), label).apply()
        entries = readEntries()
    }

    fun remove(slot: Int) {
        prefs.edit().remove(key(slot)).remove(nameKey(slot)).apply()
        entries = readEntries()
    }

    private fun readEntries(): Map<Int, SavedViewEntry> = buildMap {
        for (slot in 1..Limit) {
            prefs.getString(key(slot), null)?.let { value ->
                val name = prefs.getString(nameKey(slot), null) ?: "Saved view $slot"
                put(slot, SavedViewEntry(name, value))
            }
        }
    }

    // Slot 1 uses the original preference key so existing saved views retain their contents.
    private fun key(slot: Int): String = if (slot == 1) baseKey else "${baseKey}_$slot"
    private fun nameKey(slot: Int): String = "${key(slot)}_name"

    companion object {
        const val Limit = 3
        const val NameLimit = 14
    }
}
