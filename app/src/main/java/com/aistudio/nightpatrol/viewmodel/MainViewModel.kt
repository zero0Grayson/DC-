package com.aistudio.nightpatrol.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.nightpatrol.data.GamePreferencesRepository
import com.aistudio.nightpatrol.data.SfxSlot
import com.aistudio.nightpatrol.media.AssetValidator
import com.aistudio.nightpatrol.media.AudioValidationResult
import com.aistudio.nightpatrol.media.CustomAssetSlot
import com.aistudio.nightpatrol.media.GameAudioManager
import com.aistudio.nightpatrol.media.ImageValidationResult
import com.aistudio.nightpatrol.media.SfxType
import com.aistudio.nightpatrol.media.VibrationHelper
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.Difficulty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which audio slot the player is replacing. */
enum class AudioUploadKind {
    BGM,
    JUMP_SFX,
    CRASH_SFX,
    ;

    val sfxSlot: SfxSlot?
        get() =
            when (this) {
                BGM -> null
                JUMP_SFX -> SfxSlot.JUMP
                CRASH_SFX -> SfxSlot.CRASH
            }
}

/** An image the player picked that is waiting for confirmation before it replaces the current one. */
data class PendingImageUpload(
    val slot: CustomAssetSlot,
    val result: ImageValidationResult,
)

/** An audio file the player picked that is waiting for confirmation. */
data class PendingAudioUpload(
    val kind: AudioUploadKind,
    val result: AudioValidationResult,
)

class MainViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repository = GamePreferencesRepository(application)
    private val audioManager = GameAudioManager(application)

    val appState: StateFlow<AppSettingsState> =
        repository.stateFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettingsState(),
        )

    private val _pendingImageUpload = MutableStateFlow<PendingImageUpload?>(null)
    val pendingImageUpload: StateFlow<PendingImageUpload?> = _pendingImageUpload.asStateFlow()

    private val _pendingAudioUpload = MutableStateFlow<PendingAudioUpload?>(null)
    val pendingAudioUpload: StateFlow<PendingAudioUpload?> = _pendingAudioUpload.asStateFlow()

    init {
        appState
            .onEach { state ->
                audioManager.syncConfig(
                    bgmEnabled = state.bgmEnabled,
                    bgmVolume = state.bgmVolume,
                    customBgmPath = state.customBgmPath,
                    sfxEnabled = state.sfxEnabled,
                    sfxVolume = state.sfxVolume,
                    masterVolume = state.masterVolume,
                    customJumpSfxPath = state.customJumpSfxPath,
                    customCrashSfxPath = state.customCrashSfxPath,
                )
            }.launchIn(viewModelScope)
    }

    // region Sound effects

    fun playButtonSfx() = audioManager.playSfx(SfxType.BUTTON)

    fun playFlapSfx() = audioManager.playSfx(SfxType.FLAP)

    fun playHitSfx() = audioManager.playSfx(SfxType.HIT)

    fun playGameOverSfx() = audioManager.playSfx(SfxType.GAME_OVER)

    fun triggerCollisionVibration() {
        VibrationHelper.vibrateCollision(getApplication())
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        audioManager.onForegroundChanged(foreground)
    }

    // endregion

    // region Preferences

    fun setDifficulty(difficulty: Difficulty) = update { setDifficulty(difficulty) }

    fun applyCharacterSkin(id: String) = update { setSelectedCharacter(id) }

    fun applyObstacleSkin(id: String) = update { setSelectedObstacle(id) }

    fun applyBackgroundSkin(id: String) = update { setSelectedBackground(id) }

    fun updateCustomPngName(name: String) = update { saveCustomPngName(name) }

    fun updateCustomGifName(name: String) = update { saveCustomGifName(name) }

    fun setBgmEnabled(enabled: Boolean) = update { setBgmEnabled(enabled) }

    fun setBgmVolume(volume: Float) = update { setBgmVolume(volume) }

    fun setSfxEnabled(enabled: Boolean) = update { setSfxEnabled(enabled) }

    fun setSfxVolume(volume: Float) = update { setSfxVolume(volume) }

    fun setMasterVolume(volume: Float) = update { setMasterVolume(volume) }

    fun restoreDefaultBgm() = update { restoreDefaultBgm() }

    fun restoreDefaultJumpSfx() = update { restoreDefaultSfx(SfxSlot.JUMP) }

    fun restoreDefaultCrashSfx() = update { restoreDefaultSfx(SfxSlot.CRASH) }

    fun recordScore(
        difficulty: Difficulty,
        score: Int,
    ) = update { recordScore(difficulty, score) }

    // endregion

    // region Custom asset uploads

    fun validatePickedImage(
        uri: Uri,
        slot: CustomAssetSlot,
    ) {
        viewModelScope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    AssetValidator.validateImage(getApplication(), uri, slot)
                }
            _pendingImageUpload.value = PendingImageUpload(slot, result)
        }
    }

    fun confirmImageUpload() {
        val pending = _pendingImageUpload.value ?: return
        viewModelScope.launch {
            when (val result = pending.result) {
                is ImageValidationResult.ValidPng -> {
                    savePngForSlot(pending.slot, result.bytes)
                }

                is ImageValidationResult.ValidGif -> {
                    if (pending.slot == CustomAssetSlot.CHARACTER_GIF) {
                        repository.saveCustomGif(result.bytes)
                    }
                }

                is ImageValidationResult.Invalid -> {
                    Unit
                }
            }
            _pendingImageUpload.value = null
        }
    }

    private suspend fun savePngForSlot(
        slot: CustomAssetSlot,
        bytes: ByteArray,
    ) {
        when (slot) {
            CustomAssetSlot.CHARACTER_PNG -> repository.saveCustomPng(bytes)

            CustomAssetSlot.PIPE_CAP -> repository.saveCustomPipeCap(bytes)

            CustomAssetSlot.PIPE_BODY -> repository.saveCustomPipeBody(bytes)

            CustomAssetSlot.BACKGROUND_PNG -> repository.saveCustomBackground(bytes)

            CustomAssetSlot.CHARACTER_GIF,
            CustomAssetSlot.BGM_AUDIO,
            -> Unit
        }
    }

    fun dismissImageUpload() {
        _pendingImageUpload.value = null
    }

    fun validatePickedAudio(
        uri: Uri,
        kind: AudioUploadKind,
    ) {
        viewModelScope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    AssetValidator.validateAudio(
                        getApplication(),
                        uri,
                        isSfx =
                            kind != AudioUploadKind.BGM,
                    )
                }
            _pendingAudioUpload.value = PendingAudioUpload(kind, result)
        }
    }

    fun confirmAudioUpload() {
        val pending = _pendingAudioUpload.value ?: return
        val result = pending.result as? AudioValidationResult.Valid ?: return
        viewModelScope.launch {
            val sfxSlot = pending.kind.sfxSlot
            if (sfxSlot == null) {
                repository.saveCustomBgm(result.bytes, result.fileName, result.extension)
            } else {
                repository.saveCustomSfx(sfxSlot, result.bytes, result.fileName, result.extension)
            }
            _pendingAudioUpload.value = null
        }
    }

    fun dismissAudioUpload() {
        _pendingAudioUpload.value = null
    }

    // endregion

    private fun update(block: suspend GamePreferencesRepository.() -> Unit) {
        viewModelScope.launch { repository.block() }
    }

    override fun onCleared() {
        audioManager.release()
    }
}
