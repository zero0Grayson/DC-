package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import java.io.File

enum class SfxType {
    FLAP,
    SCORE,
    HIT,
    GAME_OVER,
    BUTTON
}

class GameAudioManager(context: Context) {
    private val appContext = context.applicationContext

    private var bgmPlayer: MediaPlayer? = null
    private var bgmEnabled = true
    private var bgmVolume = 0.70f
    private var currentCustomBgmPath: String? = null
    private var isAppForeground = true

    private var sfxEnabled = true
    private var sfxVolume = 0.80f
    private var masterVolume = 0.85f

    private var currentCustomJumpPath: String? = null
    private var currentCustomCrashPath: String? = null

    private val soundPool: SoundPool
    private val sfxMap = mutableMapOf<SfxType, Int>()
    private val loadedIds = mutableSetOf<Int>()

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedIds.add(sampleId)
            }
        }
        sfxMap[SfxType.FLAP] = soundPool.load(appContext, R.raw.sfx_flap, 1)
        sfxMap[SfxType.SCORE] = soundPool.load(appContext, R.raw.sfx_score, 1)
        sfxMap[SfxType.HIT] = soundPool.load(appContext, R.raw.sfx_hit, 1)
        sfxMap[SfxType.GAME_OVER] = soundPool.load(appContext, R.raw.sfx_gameover, 1)
        sfxMap[SfxType.BUTTON] = soundPool.load(appContext, R.raw.sfx_button, 1)
    }

    fun syncConfig(
        bgmEnabled: Boolean,
        bgmVolume: Float,
        customBgmPath: String?,
        sfxEnabled: Boolean,
        sfxVolume: Float,
        masterVolume: Float,
        customJumpSfxPath: String?,
        customCrashSfxPath: String?
    ) {
        val bgmSourceChanged = currentCustomBgmPath != customBgmPath || bgmPlayer == null
        this.bgmEnabled = bgmEnabled
        this.bgmVolume = bgmVolume.coerceIn(0f, 1f)
        this.sfxEnabled = sfxEnabled
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.masterVolume = masterVolume.coerceIn(0f, 1f)

        if (currentCustomJumpPath != customJumpSfxPath) {
            currentCustomJumpPath = customJumpSfxPath
            sfxMap[SfxType.FLAP]?.let { soundPool.unload(it) }
            sfxMap[SfxType.FLAP] = if (customJumpSfxPath != null && File(customJumpSfxPath).exists()) {
                soundPool.load(customJumpSfxPath, 1)
            } else {
                soundPool.load(appContext, R.raw.sfx_flap, 1)
            }
        }

        if (currentCustomCrashPath != customCrashSfxPath) {
            currentCustomCrashPath = customCrashSfxPath
            sfxMap[SfxType.HIT]?.let { soundPool.unload(it) }
            sfxMap[SfxType.HIT] = if (customCrashSfxPath != null && File(customCrashSfxPath).exists()) {
                soundPool.load(customCrashSfxPath, 1)
            } else {
                soundPool.load(appContext, R.raw.sfx_hit, 1)
            }
        }

        if (bgmSourceChanged) {
            currentCustomBgmPath = customBgmPath
            rebuildBgmPlayer()
        } else {
            applyBgmPlaybackState()
        }
    }

    private fun rebuildBgmPlayer() {
        bgmPlayer?.let {
            runCatching {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        bgmPlayer = null

        val path = currentCustomBgmPath
        val player = runCatching {
            if (path != null && File(path).exists()) {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(path)
                    isLooping = true
                    prepare()
                }
            } else {
                MediaPlayer.create(appContext, R.raw.bgm_main)?.apply {
                    isLooping = true
                }
            }
        }.getOrNull() ?: runCatching {
            MediaPlayer.create(appContext, R.raw.bgm_main)?.apply {
                isLooping = true
            }
        }.getOrNull()

        bgmPlayer = player
        applyBgmPlaybackState()
    }

    private fun applyBgmPlaybackState() {
        val player = bgmPlayer ?: return
        val effVol = (bgmVolume * masterVolume).coerceIn(0f, 1f)
        runCatching {
            player.setVolume(effVol, effVol)
            if (bgmEnabled && masterVolume > 0.001f && isAppForeground) {
                if (!player.isPlaying) {
                    player.start()
                }
            } else {
                if (player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    fun onForegroundChanged(foreground: Boolean) {
        isAppForeground = foreground
        applyBgmPlaybackState()
    }

    fun playSfx(type: SfxType) {
        val isJumpOrCrash = type == SfxType.FLAP || type == SfxType.HIT
        if ((!sfxEnabled && !isJumpOrCrash) || masterVolume <= 0.001f || sfxVolume <= 0.001f) return
        val effVol = (sfxVolume * masterVolume).coerceIn(0f, 1f)
        val soundId = sfxMap[type]
        val streamId = if (soundId != null) {
            soundPool.play(soundId, effVol, effVol, 1, 0, 1f)
        } else 0

        if (streamId == 0) {
            playSfxFallbackWithMediaPlayer(type, effVol)
        }
    }

    private fun playSfxFallbackWithMediaPlayer(type: SfxType, volume: Float) {
        runCatching {
            val customPath = when (type) {
                SfxType.FLAP -> currentCustomJumpPath
                SfxType.HIT -> currentCustomCrashPath
                else -> null
            }
            val mp = if (customPath != null && File(customPath).exists()) {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(customPath)
                    prepare()
                }
            } else {
                val resId = when (type) {
                    SfxType.FLAP -> R.raw.sfx_flap
                    SfxType.SCORE -> R.raw.sfx_score
                    SfxType.HIT -> R.raw.sfx_hit
                    SfxType.GAME_OVER -> R.raw.sfx_gameover
                    SfxType.BUTTON -> R.raw.sfx_button
                }
                MediaPlayer.create(appContext, resId)
            } ?: return
            mp.setVolume(volume, volume)
            mp.setOnCompletionListener { player -> runCatching { player.release() } }
            mp.setOnErrorListener { player, _, _ -> runCatching { player.release() }; true }
            mp.start()
        }
    }

    fun release() {
        runCatching {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        }
        bgmPlayer = null
        runCatching { soundPool.release() }
    }
}

object VibrationHelper {
    fun vibrateCollision(context: Context, durationMs: Long = 150L) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val amp = if (vibrator.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE
                val effect = VibrationEffect.createOneShot(durationMs, amp)
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE
                val effect = VibrationEffect.createOneShot(durationMs, amp)
                @Suppress("DEPRECATION")
                vibrator.vibrate(
                    effect,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }
}
