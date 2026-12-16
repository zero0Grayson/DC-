package com.aistudio.nightpatrol.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.BackgroundSkin
import com.aistudio.nightpatrol.model.CharacterSkin
import com.aistudio.nightpatrol.model.Difficulty
import com.aistudio.nightpatrol.model.DifficultyScores
import com.aistudio.nightpatrol.model.ObstacleSkin
import com.aistudio.nightpatrol.model.ScoreRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.gameDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "night_patrol_prefs")

/** The two custom sound-effect slots a player can replace. */
enum class SfxSlot(
    val fileStemPrefix: String,
) {
    JUMP("custom_jump_sfx"),
    CRASH("custom_crash_sfx"),
}

/**
 * Single source of truth for everything the player can configure.
 *
 * File handling is the only blocking work here; every read/write of the custom asset directory
 * hops to [Dispatchers.IO] so callers can invoke these methods from any dispatcher.
 */
class GamePreferencesRepository(
    private val context: Context,
) {
    private val customDir: File by lazy {
        File(context.filesDir, CUSTOM_ASSETS_DIR).apply { mkdirs() }
    }

    private object Keys {
        val SELECTED_DIFFICULTY = stringPreferencesKey("selected_difficulty")
        val SELECTED_CHARACTER_ID = stringPreferencesKey("selected_character_id")
        val SELECTED_OBSTACLE_ID = stringPreferencesKey("selected_obstacle_id")
        val SELECTED_BACKGROUND_ID = stringPreferencesKey("selected_background_id")

        val CUSTOM_PNG_NAME = stringPreferencesKey("custom_png_name")
        val CUSTOM_PNG_PATH = stringPreferencesKey("custom_png_path")
        val CUSTOM_GIF_NAME = stringPreferencesKey("custom_gif_name")
        val CUSTOM_GIF_PATH = stringPreferencesKey("custom_gif_path")
        val CUSTOM_PIPE_CAP_PATH = stringPreferencesKey("custom_pipe_cap_path")
        val CUSTOM_PIPE_BODY_PATH = stringPreferencesKey("custom_pipe_body_path")
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val CUSTOM_BGM_PATH = stringPreferencesKey("custom_bgm_path")
        val CUSTOM_BGM_FILENAME = stringPreferencesKey("custom_bgm_filename")
        val CUSTOM_JUMP_SFX_PATH = stringPreferencesKey("custom_jump_sfx_path")
        val CUSTOM_JUMP_SFX_NAME = stringPreferencesKey("custom_jump_sfx_name")
        val CUSTOM_CRASH_SFX_PATH = stringPreferencesKey("custom_crash_sfx_path")
        val CUSTOM_CRASH_SFX_NAME = stringPreferencesKey("custom_crash_sfx_name")

        val BGM_ENABLED = booleanPreferencesKey("bgm_enabled")
        val BGM_VOLUME = floatPreferencesKey("bgm_volume")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")

        fun highScoreKey(diff: Difficulty) = intPreferencesKey("high_score_${diff.id}")

        fun recentScoresKey(diff: Difficulty) = stringPreferencesKey("recent_scores_${diff.id}")
    }

    // The mapping checks that the stored custom-asset files still exist, so it runs off the
    // collector's (main) thread instead of doing file IO during composition.
    val stateFlow: Flow<AppSettingsState> =
        context.gameDataStore.data
            .map(::toAppSettingsState)
            .flowOn(Dispatchers.IO)

    private fun toAppSettingsState(prefs: Preferences): AppSettingsState {
        val scoresMap =
            Difficulty.entries.associateWith { diff ->
                DifficultyScores(
                    highScore = prefs[Keys.highScoreKey(diff)] ?: 0,
                    recentRecords = parseScoreList(prefs[Keys.recentScoresKey(diff)]),
                )
            }

        val pngPath = existingPath(prefs[Keys.CUSTOM_PNG_PATH])
        val gifPath = existingPath(prefs[Keys.CUSTOM_GIF_PATH])
        val bgmPath = existingPath(prefs[Keys.CUSTOM_BGM_PATH])
        val jumpSfxPath = existingPath(prefs[Keys.CUSTOM_JUMP_SFX_PATH])
        val crashSfxPath = existingPath(prefs[Keys.CUSTOM_CRASH_SFX_PATH])

        return AppSettingsState(
            selectedDifficulty = Difficulty.fromId(prefs[Keys.SELECTED_DIFFICULTY]),
            selectedCharacterId = prefs[Keys.SELECTED_CHARACTER_ID] ?: CharacterSkin.DEFAULT_ID,
            selectedObstacleId = prefs[Keys.SELECTED_OBSTACLE_ID] ?: ObstacleSkin.DEFAULT_ID,
            selectedBackgroundId = prefs[Keys.SELECTED_BACKGROUND_ID] ?: BackgroundSkin.DEFAULT_ID,
            customPngName = prefs[Keys.CUSTOM_PNG_NAME] ?: "",
            customPngPath = pngPath,
            customGifName = prefs[Keys.CUSTOM_GIF_NAME] ?: "",
            customGifPath = gifPath,
            customPipeCapPath = existingPath(prefs[Keys.CUSTOM_PIPE_CAP_PATH]),
            customPipeBodyPath = existingPath(prefs[Keys.CUSTOM_PIPE_BODY_PATH]),
            customBgPath = existingPath(prefs[Keys.CUSTOM_BG_PATH]),
            customBgmPath = bgmPath,
            customBgmFileName = if (bgmPath != null) prefs[Keys.CUSTOM_BGM_FILENAME] else null,
            customJumpSfxPath = jumpSfxPath,
            customJumpSfxName = if (jumpSfxPath != null) prefs[Keys.CUSTOM_JUMP_SFX_NAME] else null,
            customCrashSfxPath = crashSfxPath,
            customCrashSfxName =
                if (crashSfxPath !=
                    null
                ) {
                    prefs[Keys.CUSTOM_CRASH_SFX_NAME]
                } else {
                    null
                },
            bgmEnabled = prefs[Keys.BGM_ENABLED] ?: true,
            bgmVolume = prefs[Keys.BGM_VOLUME] ?: DEFAULT_BGM_VOLUME,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: DEFAULT_SFX_VOLUME,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: DEFAULT_MASTER_VOLUME,
            scoresByDifficulty = scoresMap,
        )
    }

    /** A stored path only counts while the backing file is still on disk. */
    private fun existingPath(path: String?): String? = path?.takeIf { File(it).isFile }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.gameDataStore.edit { it[Keys.SELECTED_DIFFICULTY] = difficulty.id }
    }

    suspend fun setSelectedCharacter(id: String) {
        context.gameDataStore.edit { it[Keys.SELECTED_CHARACTER_ID] = id }
    }

    suspend fun setSelectedObstacle(id: String) {
        context.gameDataStore.edit { it[Keys.SELECTED_OBSTACLE_ID] = id }
    }

    suspend fun setSelectedBackground(id: String) {
        context.gameDataStore.edit { it[Keys.SELECTED_BACKGROUND_ID] = id }
    }

    suspend fun saveCustomPng(bytes: ByteArray) {
        val path = writeCustomAsset("custom_bird_static.png", bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_PNG_PATH] = path }
    }

    suspend fun saveCustomPngName(name: String) {
        val clean = name.take(CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH)
        context.gameDataStore.edit { it[Keys.CUSTOM_PNG_NAME] = clean }
    }

    suspend fun saveCustomGif(bytes: ByteArray) {
        val path = writeCustomAsset("custom_bird_dynamic.gif", bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_GIF_PATH] = path }
    }

    suspend fun saveCustomGifName(name: String) {
        val clean = name.take(CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH)
        context.gameDataStore.edit { it[Keys.CUSTOM_GIF_NAME] = clean }
    }

    suspend fun saveCustomPipeCap(bytes: ByteArray) {
        val path = writeCustomAsset("custom_pipe_cap.png", bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_PIPE_CAP_PATH] = path }
    }

    suspend fun saveCustomPipeBody(bytes: ByteArray) {
        val path = writeCustomAsset("custom_pipe_body.png", bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_PIPE_BODY_PATH] = path }
    }

    suspend fun saveCustomBackground(bytes: ByteArray) {
        val path = writeCustomAsset("custom_bg.png", bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_BG_PATH] = path }
    }

    suspend fun saveCustomBgm(
        bytes: ByteArray,
        fileName: String,
        ext: String,
    ) {
        val path =
            writeCustomAsset(
                fileName = "custom_bgm.$ext",
                bytes = bytes,
                clearPrefix = CUSTOM_BGM_PREFIX,
            )
        context.gameDataStore.edit {
            it[Keys.CUSTOM_BGM_PATH] = path
            it[Keys.CUSTOM_BGM_FILENAME] = fileName
        }
    }

    suspend fun restoreDefaultBgm() {
        deleteCustomAssets(CUSTOM_BGM_PREFIX)
        context.gameDataStore.edit {
            it.remove(Keys.CUSTOM_BGM_PATH)
            it.remove(Keys.CUSTOM_BGM_FILENAME)
        }
    }

    suspend fun saveCustomSfx(
        slot: SfxSlot,
        bytes: ByteArray,
        fileName: String,
        ext: String,
    ) {
        val path =
            writeCustomAsset(
                fileName = "${slot.fileStemPrefix}.$ext",
                bytes = bytes,
                clearPrefix = "${slot.fileStemPrefix}.",
            )
        context.gameDataStore.edit {
            when (slot) {
                SfxSlot.JUMP -> {
                    it[Keys.CUSTOM_JUMP_SFX_PATH] = path
                    it[Keys.CUSTOM_JUMP_SFX_NAME] = fileName
                }

                SfxSlot.CRASH -> {
                    it[Keys.CUSTOM_CRASH_SFX_PATH] = path
                    it[Keys.CUSTOM_CRASH_SFX_NAME] = fileName
                }
            }
        }
    }

    suspend fun restoreDefaultSfx(slot: SfxSlot) {
        deleteCustomAssets("${slot.fileStemPrefix}.")
        context.gameDataStore.edit {
            when (slot) {
                SfxSlot.JUMP -> {
                    it.remove(Keys.CUSTOM_JUMP_SFX_PATH)
                    it.remove(Keys.CUSTOM_JUMP_SFX_NAME)
                }

                SfxSlot.CRASH -> {
                    it.remove(Keys.CUSTOM_CRASH_SFX_PATH)
                    it.remove(Keys.CUSTOM_CRASH_SFX_NAME)
                }
            }
        }
    }

    suspend fun setBgmEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.BGM_ENABLED] = enabled }
    }

    suspend fun setBgmVolume(volume: Float) {
        context.gameDataStore.edit { it[Keys.BGM_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.gameDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMasterVolume(volume: Float) {
        context.gameDataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun recordScore(
        difficulty: Difficulty,
        score: Int,
    ) {
        val dateLabel = SimpleDateFormat(SCORE_DATE_PATTERN, Locale.getDefault()).format(Date())
        context.gameDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.highScoreKey(difficulty)] ?: 0
            if (score > currentHigh) {
                prefs[Keys.highScoreKey(difficulty)] = score
            }
            val records = parseScoreList(prefs[Keys.recentScoresKey(difficulty)])
            val updated =
                (listOf(ScoreRecord(score = score, date = dateLabel)) + records)
                    .take(MAX_RECENT_RECORDS)
            prefs[Keys.recentScoresKey(difficulty)] = encodeScoreList(updated)
        }
    }

    private fun encodeScoreList(records: List<ScoreRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put(KEY_SCORE, record.score)
                    put(KEY_DATE, record.date)
                },
            )
        }
        return array.toString()
    }

    private fun parseScoreList(json: String?): List<ScoreRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            List(array.length()) { index ->
                val item = array[index]
                if (item is JSONObject) {
                    ScoreRecord(item.optInt(KEY_SCORE, 0), item.optString(KEY_DATE, ""))
                } else {
                    // Legacy format: a bare array of integer scores.
                    ScoreRecord(array.getInt(index), "")
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun writeCustomAsset(
        fileName: String,
        bytes: ByteArray,
        clearPrefix: String? = null,
    ): String =
        withContext(Dispatchers.IO) {
            val dir = customDir
            if (clearPrefix != null) deleteMatchingFiles(dir, clearPrefix)
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            file.absolutePath
        }

    private suspend fun deleteCustomAssets(prefix: String) =
        withContext(Dispatchers.IO) {
            deleteMatchingFiles(customDir, prefix)
        }

    private fun deleteMatchingFiles(
        dir: File,
        prefix: String,
    ) {
        dir.listFiles { file -> file.name.startsWith(prefix) }?.forEach { it.delete() }
    }

    private companion object {
        const val CUSTOM_ASSETS_DIR = "custom_assets"
        const val CUSTOM_BGM_PREFIX = "custom_bgm."
        const val SCORE_DATE_PATTERN = "MM-dd HH:mm"
        const val MAX_RECENT_RECORDS = 20
        const val KEY_SCORE = "score"
        const val KEY_DATE = "date"
        const val DEFAULT_BGM_VOLUME = 0.70f
        const val DEFAULT_SFX_VOLUME = 0.80f
        const val DEFAULT_MASTER_VOLUME = 0.85f
    }
}
