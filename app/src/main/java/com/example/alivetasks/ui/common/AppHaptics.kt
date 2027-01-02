package com.example.alivetasks.ui.common

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role

/** Shared haptic preference and light interaction feedback for current and future screens. */
internal object AppHaptics {
    private const val PREFERENCES = "alive_tasks_settings"
    private const val HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"
    private const val LEGACY_HAPTIC_FEEDBACK_LEVEL = "haptic_feedback_level"

    fun isEnabled(context: Context): Boolean {
        val prefs = preferences(context)
        return if (prefs.contains(HAPTIC_FEEDBACK_ENABLED)) {
            prefs.getBoolean(HAPTIC_FEEDBACK_ENABLED, true)
        } else {
            prefs.getString(LEGACY_HAPTIC_FEEDBACK_LEVEL, null) != "DISABLED"
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(HAPTIC_FEEDBACK_ENABLED, enabled).apply()
    }

    fun perform(context: Context) {
        if (!isEnabled(context)) return
        val systemFeedbackEnabled = runCatching {
            Settings.System.getInt(context.contentResolver, "haptic_feedback_enabled", 1) == 1
        }.getOrDefault(true)
        if (!systemFeedbackEnabled) return

        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() != true) {
            return
        }

        val durationMillis = 32L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appliedAmplitude = if (vibrator.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE
            val effect = VibrationEffect.createWaveform(
                longArrayOf(1L, durationMillis, 8L),
                intArrayOf(0, appliedAmplitude, 0),
                -1
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_UNKNOWN)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMillis)
        }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
}

/** Use from any Compose screen to trigger feedback through the user's app setting. */
@Composable
internal fun rememberAppHapticFeedback(): () -> Unit {
    val context = LocalContext.current
    return remember(context) { { AppHaptics.perform(context) } }
}

@Composable
internal fun rememberAppHapticAction(action: () -> Unit): () -> Unit {
    val performHaptic = rememberAppHapticFeedback()
    return remember(performHaptic, action) { { performHaptic(); action() } }
}

/** A clickable modifier that follows the shared haptic preference. */
@Composable
internal fun Modifier.appHapticClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val performHaptic = rememberAppHapticFeedback()
    return clickable(enabled = enabled, onClickLabel = onClickLabel, role = role) {
        performHaptic()
        onClick()
    }
}

@Composable
internal fun HapticTextButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    ThreadTextButton(onClick = rememberAppHapticAction(onClick), enabled = enabled, modifier = modifier,
        primary = primary, content = content)
}

@Composable
internal fun HapticIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showGlassFace: Boolean = true,
    content: @Composable () -> Unit
) {
    val action = rememberAppHapticAction(onClick)
    // Checkmarks and actions inside a chip already have their own surface.
    if (showGlassFace) ThreadIconButton(action, modifier, enabled, content)
    else IconButton(action, modifier, enabled, content = content)
}

@Composable
internal fun HapticDropdownMenuItem(text: @Composable () -> Unit, onClick: () -> Unit) {
    DropdownMenuItem(
        text = text,
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        onClick = rememberAppHapticAction(onClick)
    )
}
