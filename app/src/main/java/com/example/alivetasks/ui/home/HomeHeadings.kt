package com.example.alivetasks.ui.home
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import java.time.LocalDate

internal enum class DayHeadingState {
    Fresh, Past, Recovery, Complete, Pickup, Finishing, Flow
}

private val dayHeadingOptions = mapOf(
    DayHeadingState.Fresh to listOf(
        "Day thread", "A fresh start.", "Begin here.", "A new day.",
        "Today’s possibilities.", "One step at a time."
    ),
    DayHeadingState.Past to listOf(
        "Day thread", "A day in review.", "Looking back.", "Past progress.",
        "The daily record.", "Earlier that day."
    ),
    DayHeadingState.Recovery to listOf(
        "Recovery day", "A gentler pace.", "Room to recharge.", "Take it slowly.",
        "Space to rest.", "A lighter day."
    ),
    DayHeadingState.Complete to listOf(
        "You did enough.", "That’s a wrap.", "All planned work done.", "A day well spent.",
        "Time to unwind.", "Everything checked off."
    ),
    DayHeadingState.Pickup to listOf(
        "Pick up where you left off.", "Continue your session.", "Ready to resume?",
        "Back to your task.", "Your next step awaits.", "Resume your focus."
    ),
    DayHeadingState.Finishing to listOf(
        "Finish the day.", "The home stretch.", "Nearly there.", "One more push.",
        "Close out the day.", "The final stretch."
    ),
    DayHeadingState.Flow to listOf(
        "In your flow.", "Focus in progress.", "Stay with it.", "Making headway.",
        "One task at a time.", "Your focus session."
    )
)

internal fun rotatingDayHeading(state: DayHeadingState, date: LocalDate): String {
    val options = dayHeadingOptions.getValue(state)
    return options[Math.floorMod(date.toEpochDay(), options.size.toLong()).toInt()]
}