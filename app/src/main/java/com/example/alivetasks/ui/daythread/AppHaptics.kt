package com.example.alivetasks.ui.daythread

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/** Shared haptic preference and light interaction feedback for current and future screens. */
internal object AppHaptics {
    private const val PREFERENCES = "alive_tasks_settings"
    private const val HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"
    private const val HAPTIC_FEEDBACK_LEVEL = "haptic_feedback_level"

    enum class Level { HIGH, MEDIUM, LOW, DISABLED }

    fun level(context: Context): Level {
        val prefs = preferences(context)
        val savedLevel = prefs.getString(HAPTIC_FEEDBACK_LEVEL, null)
        if (savedLevel != null) return runCatching { Level.valueOf(savedLevel) }.getOrDefault(Level.MEDIUM)
        // Carry forward the original on/off setting for existing installs.
        return if (prefs.getBoolean(HAPTIC_FEEDBACK_ENABLED, true)) Level.MEDIUM else Level.DISABLED
    }

    fun setLevel(context: Context, level: Level) {
        preferences(context).edit()
            .putString(HAPTIC_FEEDBACK_LEVEL, level.name)
            .putBoolean(HAPTIC_FEEDBACK_ENABLED, level != Level.DISABLED)
            .apply()
    }

    fun perform(context: Context, view: View? = null) {
        val level = level(context)
        if (level == Level.DISABLED) return
        val target = view ?: (context as? android.app.Activity)?.window?.decorView ?: return
        val feedback = when (level) {
            Level.HIGH -> HapticFeedbackConstants.LONG_PRESS
            Level.MEDIUM -> HapticFeedbackConstants.CONTEXT_CLICK
            Level.LOW -> HapticFeedbackConstants.CLOCK_TICK
            Level.DISABLED -> return
        }
        target.performHapticFeedback(feedback)
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
}

/** Use from any Compose screen to trigger feedback through the user's app setting. */
@Composable
internal fun rememberAppHapticFeedback(): () -> Unit {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) { { AppHaptics.perform(context, view) } }
}

/** A clickable modifier that follows the shared haptic preference. */
@Composable
internal fun Modifier.appHapticClickable(onClick: () -> Unit): Modifier {
    val performHaptic = rememberAppHapticFeedback()
    return clickable {
        performHaptic()
        onClick()
    }
}
