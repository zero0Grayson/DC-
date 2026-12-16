package com.aistudio.nightpatrol.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.annotation.RawRes
import com.aistudio.nightpatrol.R
import java.io.File

enum class SfxType(
    @RawRes val defaultResId: Int,
) {
    FLAP(R.raw.sfx_flap),
    HIT(R.raw.sfx_hit),
    GAME_OVER(R.raw.sfx_gameover),
    BUTTON(R.raw.sfx_button),
    ;

    /**
     * Flap and crash feedback are core gameplay cues and stay audible even when the "other SFX"
     * switch in settings is off. Everything else is optional and gated by that switch.
     */
    val isCoreGameplayCue: Boolean
        get() = this == FLAP || this == HIT
}

/**
 * Owns the background music player and the pooled sound effects.
 *
 * All members are expected to be touched from the main thread only.
 */
class GameAudioManager(
    context: Context,
) {
    private val appContext = context.applicationContext

    private var bgmPlayer: MediaPlayer? = null
    private var bgmEnabled = true
    private var bgmVolume = DEFAULT_BGM_VOLUME
    private var currentCustomBgmPath: String? = null
    private var isAppForeground = true

    private var sfxEnabled = true
    private var sfxVolume = DEFAULT_SFX_VOLUME
    private var masterVolume = DEFAULT_MASTER_VOLUME

    private var currentCustomJumpPath: String? = null
    private var currentCustomCrashPath: String? = null

    private val soundPool: SoundPool =
        SoundPool
            .Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(audioAttributes(USAGE_GAME, CONTENT_TYPE_SONIFICATION))
            .build()

    private val sfxMap =
        mutableMapOf<SfxType, Int>().apply {
            SfxType.entries.forEach { type ->
                put(type, soundPool.load(appContext, type.defaultResId, 1))
            }
        }

    /**
     * Applies the current preference snapshot. Volume-only changes just re-apply playback state;
     * changing the custom BGM or a custom SFX file reloads the affected source.
     */
    fun syncConfig(
        bgmEnabled: Boolean,
        bgmVolume: Float,
        customBgmPath: String?,
        sfxEnabled: Boolean,
        sfxVolume: Float,
        masterVolume: Float,
        customJumpSfxPath: String?,
        customCrashSfxPath: String?,
    ) {
        val bgmSourceChanged = currentCustomBgmPath != customBgmPath || bgmPlayer == null
        this.bgmEnabled = bgmEnabled
        this.bgmVolume = bgmVolume.coerceIn(0f, 1f)
        this.sfxEnabled = sfxEnabled
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.masterVolume = masterVolume.coerceIn(0f, 1f)

        if (currentCustomJumpPath != customJumpSfxPath) {
            currentCustomJumpPath = customJumpSfxPath
            reloadSfx(SfxType.FLAP, customJumpSfxPath)
        }
        if (currentCustomCrashPath != customCrashSfxPath) {
            currentCustomCrashPath = customCrashSfxPath
            reloadSfx(SfxType.HIT, customCrashSfxPath)
        }

        if (bgmSourceChanged) {
            currentCustomBgmPath = customBgmPath
            rebuildBgmPlayer()
        } else {
            applyBgmPlaybackState()
        }
    }

    private fun reloadSfx(
        type: SfxType,
        customPath: String?,
    ) {
        sfxMap[type]?.let { soundPool.unload(it) }
        sfxMap[type] =
            if (customPath != null && File(customPath).isFile) {
                soundPool.load(customPath, 1)
            } else {
                soundPool.load(appContext, type.defaultResId, 1)
            }
    }

    private fun rebuildBgmPlayer() {
        bgmPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        bgmPlayer = null

        bgmPlayer = createCustomBgmPlayer() ?: createDefaultBgmPlayer()
        applyBgmPlaybackState()
    }

    private fun createCustomBgmPlayer(): MediaPlayer? {
        val path = currentCustomBgmPath ?: return null
        if (!File(path).isFile) return null
        return runCatching {
            MediaPlayer().apply {
                setAudioAttributes(audioAttributes(USAGE_GAME, CONTENT_TYPE_MUSIC))
                setDataSource(path)
                isLooping = true
                prepare()
            }
        }.getOrNull()
    }

    private fun createDefaultBgmPlayer(): MediaPlayer? =
        runCatching {
            MediaPlayer.create(appContext, R.raw.bgm_main)?.apply { isLooping = true }
        }.getOrNull()

    private fun applyBgmPlaybackState() {
        val player = bgmPlayer ?: return
        val effectiveVolume = (bgmVolume * masterVolume).coerceIn(0f, 1f)
        runCatching {
            player.setVolume(effectiveVolume, effectiveVolume)
            val shouldPlay = bgmEnabled && masterVolume > AUDIBLE_THRESHOLD && isAppForeground
            if (shouldPlay) {
                if (!player.isPlaying) player.start()
            } else if (player.isPlaying) {
                player.pause()
            }
        }
    }

    fun onForegroundChanged(foreground: Boolean) {
        isAppForeground = foreground
        applyBgmPlaybackState()
    }

    fun playSfx(type: SfxType) {
        if (!sfxEnabled && !type.isCoreGameplayCue) return
        if (masterVolume <= AUDIBLE_THRESHOLD || sfxVolume <= AUDIBLE_THRESHOLD) return

        val effectiveVolume = (sfxVolume * masterVolume).coerceIn(0f, 1f)
        val soundId = sfxMap[type] ?: 0
        val streamId = soundPool.play(soundId, effectiveVolume, effectiveVolume, 1, 0, 1f)
        // SoundPool returns 0 when the sample is not loaded yet; fall back to MediaPlayer.
        if (streamId == 0) playSfxFallbackWithMediaPlayer(type, effectiveVolume)
    }

    private fun playSfxFallbackWithMediaPlayer(
        type: SfxType,
        volume: Float,
    ) {
        val customPath =
            when (type) {
                SfxType.FLAP -> currentCustomJumpPath
                SfxType.HIT -> currentCustomCrashPath
                else -> null
            }
        runCatching {
            val player = createFallbackSfxPlayer(customPath, type.defaultResId) ?: return
            player.setVolume(volume, volume)
            player.setOnCompletionListener { runCatching { it.release() } }
            player.setOnErrorListener { failed, _, _ ->
                runCatching { failed.release() }
                true
            }
            player.start()
        }
    }

    private fun createFallbackSfxPlayer(
        customPath: String?,
        @RawRes defaultResId: Int,
    ): MediaPlayer? {
        if (customPath != null && File(customPath).isFile) {
            return runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(audioAttributes(USAGE_GAME, CONTENT_TYPE_SONIFICATION))
                    setDataSource(customPath)
                    prepare()
                }
            }.getOrNull()
        }
        return runCatching { MediaPlayer.create(appContext, defaultResId) }.getOrNull()
    }

    fun release() {
        runCatching {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        }
        bgmPlayer = null
        runCatching { soundPool.release() }
    }

    private companion object {
        const val MAX_STREAMS = 6
        const val AUDIBLE_THRESHOLD = 0.001f
        const val USAGE_GAME = AudioAttributes.USAGE_GAME
        const val CONTENT_TYPE_MUSIC = AudioAttributes.CONTENT_TYPE_MUSIC
        const val CONTENT_TYPE_SONIFICATION = AudioAttributes.CONTENT_TYPE_SONIFICATION
        const val DEFAULT_BGM_VOLUME = 0.70f
        const val DEFAULT_SFX_VOLUME = 0.80f
        const val DEFAULT_MASTER_VOLUME = 0.85f

        fun audioAttributes(
            usage: Int,
            contentType: Int,
        ): AudioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(usage)
                .setContentType(contentType)
                .build()
    }
}
