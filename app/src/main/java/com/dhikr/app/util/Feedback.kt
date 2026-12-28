package com.dhikr.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.dhikr.app.R
import com.dhikr.app.data.VibrationStrength
import kotlin.math.min

/**
 * Small wrapper around the platform vibrator.
 * Amplitude is used when the device supports it; otherwise the duration still varies by strength.
 */
class Haptics(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    val isSupported: Boolean
        get() = try {
            vibrator?.hasVibrator() == true
        } catch (_: Exception) {
            false
        }

    fun performPress(strength: VibrationStrength) {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            val amplitude = if (v.hasAmplitudeControl()) strength.amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            v.vibrate(VibrationEffect.createOneShot(strength.durationMs, amplitude))
        } catch (_: Exception) {
            // Haptics are best-effort; never let a missing/blocked vibrator interrupt the counter.
        }
    }

    /** A distinct double pulse when the user reaches the chosen target. */
    fun performGoal(strength: VibrationStrength) {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            // Longer, fuller pulses than 1.1.2 so the goal is unmistakable even inside a case.
            val first = when (strength) {
                VibrationStrength.LIGHT -> 32L
                VibrationStrength.MEDIUM -> 46L
                VibrationStrength.STRONG -> 66L
            }
            val gap = 80L
            val second = first + 18L
            val timings = longArrayOf(0L, first, gap, second)
            if (v.hasAmplitudeControl()) {
                val base = strength.amplitude
                val amplitudes = intArrayOf(0, base, 0, min(255, base + 55))
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                v.vibrate(VibrationEffect.createWaveform(timings, -1))
            }
        } catch (_: Exception) {
            // Best-effort.
        }
    }
}

/** Soft, short click synthesized for the app. Played only when the user enables press sound. */
class SoundPlayer(context: Context) {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val clickId: Int = try {
        soundPool.load(context.applicationContext, R.raw.click, 1)
    } catch (_: Exception) {
        0
    }

    fun playClick() {
        if (clickId == 0) return
        try {
            soundPool.play(clickId, 0.55f, 0.55f, 1, 0, 1f)
        } catch (_: Exception) {
            // Ignore audio failures.
        }
    }

    fun release() {
        try {
            soundPool.release()
        } catch (_: Exception) {
            // Ignore.
        }
    }
}
