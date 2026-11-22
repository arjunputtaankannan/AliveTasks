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

    fun isEnabled(context: Context): Boolean = preferences(context).getBoolean(HAPTIC_FEEDBACK_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(HAPTIC_FEEDBACK_ENABLED, enabled).apply()
    }

    fun perform(context: Context, view: View? = null) {
        if (!isEnabled(context)) return
        val target = view ?: (context as? android.app.Activity)?.window?.decorView ?: return
        target.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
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
