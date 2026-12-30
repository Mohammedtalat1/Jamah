package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundAndHaptics(private val context: Context) {

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Throwable) {
        null
    }

    private fun getVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun tick() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 45)
        vibrateMs(22)
    }

    fun success() {
        playTone(ToneGenerator.TONE_PROP_ACK, 140)
        vibrateMs(65)
    }

    fun skip() {
        playTone(ToneGenerator.TONE_PROP_NACK, 90)
        vibrateMs(35)
    }

    fun fail() {
        playTone(ToneGenerator.TONE_SUP_ERROR, 260)
        vibratePattern(longArrayOf(0, 110, 60, 150))
    }

    fun explode() {
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)
        vibratePattern(longArrayOf(0, 220, 70, 280, 60, 350))
    }

    fun lightTap() {
        vibrateMs(18)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!soundEnabled) return
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (_: Throwable) {
            // Safely ignore on devices without audio stream support
        }
    }

    private fun vibrateMs(ms: Long) {
        if (!hapticsEnabled) return
        val vibrator = getVibrator() ?: return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Throwable) {
            // Safely ignore
        }
    }

    private fun vibratePattern(pattern: LongArray) {
        if (!hapticsEnabled) return
        val vibrator = getVibrator() ?: return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Throwable) {
            // Safely ignore
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
            // Ignore
        }
    }
}
