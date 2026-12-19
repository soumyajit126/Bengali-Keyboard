package com.example.banglakeyboard.ime

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Handles configurable haptic vibration and subtle keypress sound effects.
 */
class FeedbackManager(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun performKeyFeedback(
        hapticEnabled: Boolean,
        vibrationDurationMs: Int,
        soundEnabled: Boolean,
        isSpecialKey: Boolean = false
    ) {
        if (hapticEnabled && vibrator?.hasVibrator() == true) {
            val duration = vibrationDurationMs.toLong().coerceIn(5L, 60L)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amplitude = if (isSpecialKey) 180 else 120
                    vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(duration)
                }
            } catch (_: Exception) {
                // Ignore vibration errors on restricted devices
            }
        }
        if (soundEnabled) {
            val effect = if (isSpecialKey) {
                AudioManager.FX_KEYPRESS_SPACEBAR
            } else {
                AudioManager.FX_KEYPRESS_STANDARD
            }
            runCatching { audioManager?.playSoundEffect(effect, 0.45f) }
        }
    }
}
