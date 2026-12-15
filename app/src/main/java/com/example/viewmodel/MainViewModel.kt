package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.media.AssetValidator
import com.example.media.AudioValidationResult
import com.example.media.CustomAssetSlot
import com.example.media.GameAudioManager
import com.example.media.ImageValidationResult
import com.example.media.SfxType
import com.example.media.VibrationHelper
import com.example.model.AppSettingsState
import com.example.model.Difficulty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AudioUploadKind {
    BGM,
    JUMP_SFX,
    CRASH_SFX
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GamePreferencesRepository(application)
    val audioManager = GameAudioManager(application)

    val appState: StateFlow<AppSettingsState> = repo.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettingsState()
    )

    private val _pendingImageUpload = MutableStateFlow<Pair<CustomAssetSlot, ImageValidationResult>?>(null)
    val pendingImageUpload: StateFlow<Pair<CustomAssetSlot, ImageValidationResult>?> = _pendingImageUpload.asStateFlow()

    private val _pendingAudioUpload = MutableStateFlow<Pair<AudioUploadKind, AudioValidationResult>?>(null)
    val pendingAudioUpload: StateFlow<Pair<AudioUploadKind, AudioValidationResult>?> = _pendingAudioUpload.asStateFlow()

    init {
        viewModelScope.launch {
            appState.collect { state ->
                audioManager.syncConfig(
                    bgmEnabled = state.bgmEnabled,
                    bgmVolume = state.bgmVolume,
                    customBgmPath = state.customBgmPath,
                    sfxEnabled = state.sfxEnabled,
                    sfxVolume = state.sfxVolume,
                    masterVolume = state.masterVolume,
                    customJumpSfxPath = state.customJumpSfxPath,
                    customCrashSfxPath = state.customCrashSfxPath
                )
            }
        }
    }

    fun playButtonSfx() = audioManager.playSfx(SfxType.BUTTON)
    fun playFlapSfx() = audioManager.playSfx(SfxType.FLAP)
    fun playScoreSfx() = audioManager.playSfx(SfxType.SCORE)
    fun playHitSfx() = audioManager.playSfx(SfxType.HIT)
    fun playGameOverSfx() = audioManager.playSfx(SfxType.GAME_OVER)

    fun triggerCollisionVibration() {
        VibrationHelper.vibrateCollision(getApplication(), 120L)
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        audioManager.onForegroundChanged(foreground)
    }

    fun setDifficulty(difficulty: Difficulty) {
        viewModelScope.launch { repo.setDifficulty(difficulty) }
    }

    fun applyCharacterSkin(id: String) {
        viewModelScope.launch { repo.setSelectedCharacter(id) }
    }

    fun applyObstacleSkin(id: String) {
        viewModelScope.launch { repo.setSelectedObstacle(id) }
    }

    fun applyBackgroundSkin(id: String) {
        viewModelScope.launch { repo.setSelectedBackground(id) }
    }

    fun restoreDefaultBackground() {
        viewModelScope.launch { repo.restoreDefaultBackground() }
    }

    fun updateCustomPngName(name: String) {
        viewModelScope.launch { repo.saveCustomPngName(name) }
    }

    fun updateCustomGifName(name: String) {
        viewModelScope.launch { repo.saveCustomGifName(name) }
    }

    fun setBgmEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setBgmEnabled(enabled) }
    }

    fun setBgmVolume(volume: Float) {
        viewModelScope.launch { repo.setBgmVolume(volume) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setSfxEnabled(enabled) }
    }

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch { repo.setSfxVolume(volume) }
    }

    fun setMasterVolume(volume: Float) {
        viewModelScope.launch { repo.setMasterVolume(volume) }
    }

    fun restoreDefaultBgm() {
        viewModelScope.launch { repo.restoreDefaultBgm() }
    }

    fun restoreDefaultJumpSfx() {
        viewModelScope.launch { repo.restoreDefaultSfx("jump") }
    }

    fun restoreDefaultCrashSfx() {
        viewModelScope.launch { repo.restoreDefaultSfx("crash") }
    }

    fun recordScore(difficulty: Difficulty, score: Int) {
        viewModelScope.launch { repo.recordScore(difficulty, score) }
    }

    fun validatePickedImage(uri: Uri, slot: CustomAssetSlot) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                AssetValidator.validateImage(getApplication(), uri, slot)
            }
            _pendingImageUpload.value = slot to result
        }
    }

    fun confirmImageUpload() {
        val current = _pendingImageUpload.value ?: return
        val (slot, result) = current
        viewModelScope.launch {
            when (result) {
                is ImageValidationResult.ValidPng -> {
                    when (slot) {
                        CustomAssetSlot.CHARACTER_PNG -> repo.saveCustomPng(result.bytes)
                        CustomAssetSlot.PIPE_CAP -> repo.saveCustomPipeCap(result.bytes)
                        CustomAssetSlot.PIPE_BODY -> repo.saveCustomPipeBody(result.bytes)
                        CustomAssetSlot.BACKGROUND_PNG -> repo.saveCustomBackground(result.bytes)
                        else -> Unit
                    }
                }
                is ImageValidationResult.ValidGif -> {
                    if (slot == CustomAssetSlot.CHARACTER_GIF) {
                        repo.saveCustomGif(result.bytes)
                    }
                }
                is ImageValidationResult.Invalid -> Unit
            }
            _pendingImageUpload.value = null
        }
    }

    fun dismissImageUpload() {
        _pendingImageUpload.value = null
    }

    fun validatePickedAudio(uri: Uri, kind: AudioUploadKind) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                AssetValidator.validateAudio(getApplication(), uri, isSfx = kind != AudioUploadKind.BGM)
            }
            _pendingAudioUpload.value = kind to result
        }
    }

    fun confirmAudioUpload() {
        val pair = _pendingAudioUpload.value ?: return
        val (kind, result) = pair
        if (result !is AudioValidationResult.Valid) return
        viewModelScope.launch {
            when (kind) {
                AudioUploadKind.BGM -> repo.saveCustomBgm(result.bytes, result.fileName, result.extension)
                AudioUploadKind.JUMP_SFX -> repo.saveCustomSfx("jump", result.bytes, result.fileName, result.extension)
                AudioUploadKind.CRASH_SFX -> repo.saveCustomSfx("crash", result.bytes, result.fileName, result.extension)
            }
            _pendingAudioUpload.value = null
        }
    }

    fun dismissAudioUpload() {
        _pendingAudioUpload.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
