package com.aistudio.nightpatrol.media

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi

object VibrationHelper {
    /** Duration of the haptic pulse fired when the player crashes into an obstacle. */
    const val COLLISION_DURATION_MS = 120L

    fun vibrateCollision(context: Context) = vibrateCollision(context, COLLISION_DURATION_MS)

    fun vibrateCollision(
        context: Context,
        durationMs: Long,
    ) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            vibrate(vibrator, durationMs)
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun vibrate(
        vibrator: Vibrator,
        durationMs: Long,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attributes =
                VibrationAttributes
                    .Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build()
            vibrator.vibrate(oneShot(durationMs, vibrator), attributes)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            vibrator.vibrate(oneShot(durationMs, vibrator), LEGACY_AUDIO_ATTRIBUTES)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun oneShot(
        durationMs: Long,
        vibrator: Vibrator,
    ): VibrationEffect {
        val amplitude =
            if (vibrator.hasAmplitudeControl()) MAX_AMPLITUDE else VibrationEffect.DEFAULT_AMPLITUDE
        return VibrationEffect.createOneShot(durationMs, amplitude)
    }

    private val LEGACY_AUDIO_ATTRIBUTES: AudioAttributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private const val MAX_AMPLITUDE = 255
}
