package com.example.alivetasks.ui.daythread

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
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role

/** Shared haptic preference and light interaction feedback for current and future screens. */
internal object AppHaptics {
    private const val PREFERENCES = "alive_tasks_settings"
    private const val HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"
    private const val HAPTIC_FEEDBACK_LEVEL = "haptic_feedback_level"

    enum class Level { HIGH, MEDIUM, LOW, DISABLED }

    fun isEnabled(context: Context): Boolean {
        val prefs = preferences(context)
        return if (prefs.contains(HAPTIC_FEEDBACK_ENABLED)) {
            prefs.getBoolean(HAPTIC_FEEDBACK_ENABLED, true)
        } else {
            level(context) != Level.DISABLED
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(HAPTIC_FEEDBACK_ENABLED, enabled).apply()
    }

    fun level(context: Context): Level {
        val prefs = preferences(context)
        val savedLevel = prefs.getString(HAPTIC_FEEDBACK_LEVEL, null)
        if (savedLevel != null) return runCatching { Level.valueOf(savedLevel) }.getOrDefault(Level.LOW)
        // Carry forward the original on/off setting for existing installs.
        return if (prefs.getBoolean(HAPTIC_FEEDBACK_ENABLED, true)) Level.LOW else Level.DISABLED
    }

    fun setLevel(context: Context, level: Level) {
        preferences(context).edit().putString(HAPTIC_FEEDBACK_LEVEL, level.name).apply()
    }

    fun perform(context: Context) {
        val level = level(context)
        if (!isEnabled(context) || level == Level.DISABLED) return
        // Direct vibration lets the levels differ in amplitude. Still honor Android's
        // system-wide touch-feedback switch, which performHapticFeedback normally checks.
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

        val profile = when (level) {
            // The connected Vivo I2202 reports the perceived ends in reverse, so
            // map the app's labels to the opposite hardware profiles on this build.
            Level.HIGH -> HapticProfile(durationMillis = 12L, amplitude = 45)
            Level.MEDIUM -> HapticProfile(durationMillis = 21L, amplitude = 150)
            Level.LOW -> HapticProfile(durationMillis = 32L, amplitude = 255)
            Level.DISABLED -> return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appliedAmplitude = if (vibrator.hasAmplitudeControl()) profile.amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            // Amplitude and pulse duration keep the three profiles distinct.
            val effect = VibrationEffect.createWaveform(
                longArrayOf(1L, profile.durationMillis, 8L),
                intArrayOf(0, appliedAmplitude, 0),
                -1
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_UNKNOWN)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(profile.durationMillis)
        }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    private data class HapticProfile(val durationMillis: Long, val amplitude: Int)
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
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    TextButton(onClick = rememberAppHapticAction(onClick), enabled = enabled, modifier = modifier, content = content)
}

@Composable
internal fun HapticIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    IconButton(onClick = rememberAppHapticAction(onClick), modifier = modifier, enabled = enabled, content = content)
}

@Composable
internal fun HapticDropdownMenuItem(text: @Composable () -> Unit, onClick: () -> Unit) {
    DropdownMenuItem(text = text, onClick = rememberAppHapticAction(onClick))
}
