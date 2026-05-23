package com.example.myexpenses.core.ui.haptic

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Direct-vibrator haptic helper.
 *
 * Bypasses [View.performHapticFeedback], which honours the host view's
 * `isHapticFeedbackEnabled` flag — Compose's AndroidComposeView reports that
 * intermittently false depending on window flags, overlay containers, and
 * OEM quirks. That's the "haptic works sometimes" symptom.
 *
 * Routes through the system [Vibrator] with predefined effects on Q+
 * (TICK / CLICK / DOUBLE_CLICK / HEAVY_CLICK). The OS still honours the
 * user's system-wide haptic toggle through this pipeline — we should
 * never override that.
 *
 * Falls back to [View.performHapticFeedback] with `FLAG_IGNORE_VIEW_SETTING`
 * on API 28 (the minSdk floor) or when the device has no vibrator hardware.
 *
 * No runtime permission needed — `VIBRATE` is an install-time permission
 * declared in the manifest.
 */
class Haptic(private val view: View) {
    private val vibrator: Vibrator? = view.context.getVibrator()

    /** Tab taps, chip taps, arrow nudges — anything light and frequent. */
    fun tick() = vibrateOrFallback(
        predefined = VibrationEffect.EFFECT_TICK,
        fallback = HapticFeedbackConstants.CLOCK_TICK,
    )

    /** Toggle / button taps — a touch more definitive than [tick]. */
    fun click() = vibrateOrFallback(
        predefined = VibrationEffect.EFFECT_CLICK,
        fallback = HapticFeedbackConstants.CONTEXT_CLICK,
    )

    /** Save / commit / "you did the thing" success cue. */
    fun confirm() = vibrateOrFallback(
        predefined = VibrationEffect.EFFECT_DOUBLE_CLICK,
        fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        },
    )

    /** Destructive / blocked / validation error cue. */
    fun reject() = vibrateOrFallback(
        predefined = VibrationEffect.EFFECT_HEAVY_CLICK,
        fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        },
    )

    /** Genuine long-press gesture — not a tap. */
    fun longPress() = vibrateOrFallback(
        predefined = VibrationEffect.EFFECT_HEAVY_CLICK,
        fallback = HapticFeedbackConstants.LONG_PRESS,
    )

    private fun vibrateOrFallback(predefined: Int, fallback: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createPredefined(predefined))
            return
        }
        @Suppress("DEPRECATION") // FLAG_IGNORE_VIEW_SETTING deprecated in 33 but still functional; only reached on API 28 or no-hardware.
        view.performHapticFeedback(fallback, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
    }
}

private fun Context.getVibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java)
    }

@Composable
fun rememberHaptic(): Haptic {
    val view = LocalView.current
    return remember(view) { Haptic(view) }
}
