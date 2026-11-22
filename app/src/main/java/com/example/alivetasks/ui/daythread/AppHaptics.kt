package com.example.alivetasks.ui.daythread

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.VibrationAttributes
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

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

    fun perform(context: Context) {
        val level = level(context)
        if (level == Level.DISABLED) return
        // Direct vibration lets the levels differ in amplitude. Still honor Android's
        // system-wide touch-feedback switch, which performHapticFeedback normally checks.
        val systemFeedbackEnabled = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1
        }.getOrDefault(true)
        if (!systemFeedbackEnabled) return

        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() != true) return

        val (durationMs, amplitude) = when (level) {
            Level.HIGH -> 32L to 230
            Level.MEDIUM -> 22L to 115
            Level.LOW -> 14L to 32
            Level.DISABLED -> return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appliedAmplitude = if (vibrator.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            val effect = VibrationEffect.createOneShot(durationMs, appliedAmplitude)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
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

/** A clickable modifier that follows the shared haptic preference. */
@Composable
internal fun Modifier.appHapticClickable(onClick: () -> Unit): Modifier {
    val performHaptic = rememberAppHapticFeedback()
    return clickable {
        performHaptic()
        onClick()
    }
}
