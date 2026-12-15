package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettingsState
import com.example.model.BackgroundSkin
import com.example.model.CharacterSkin
import com.example.model.Difficulty
import com.example.model.DifficultyScores
import com.example.model.ObstacleSkin
import com.example.model.ScoreRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "night_patrol_prefs")

class GamePreferencesRepository(private val context: Context) {

    private val customDir: File
        get() = File(context.filesDir, "custom_assets").apply { mkdirs() }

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

    val stateFlow: Flow<AppSettingsState> = context.gameDataStore.data.map { prefs ->
        val scoresMap = Difficulty.entries.associateWith { diff ->
            val high = prefs[Keys.highScoreKey(diff)] ?: 0
            val recentJson = prefs[Keys.recentScoresKey(diff)]
            val recent = parseScoreList(recentJson)
            DifficultyScores(highScore = high, recentRecords = recent)
        }

        val pngPath = prefs[Keys.CUSTOM_PNG_PATH]?.takeIf { File(it).exists() }
        val gifPath = prefs[Keys.CUSTOM_GIF_PATH]?.takeIf { File(it).exists() }
        val capPath = prefs[Keys.CUSTOM_PIPE_CAP_PATH]?.takeIf { File(it).exists() }
        val bodyPath = prefs[Keys.CUSTOM_PIPE_BODY_PATH]?.takeIf { File(it).exists() }
        val bgPath = prefs[Keys.CUSTOM_BG_PATH]?.takeIf { File(it).exists() }
        val bgmPath = prefs[Keys.CUSTOM_BGM_PATH]?.takeIf { File(it).exists() }
        val jumpSfxPath = prefs[Keys.CUSTOM_JUMP_SFX_PATH]?.takeIf { File(it).exists() }
        val crashSfxPath = prefs[Keys.CUSTOM_CRASH_SFX_PATH]?.takeIf { File(it).exists() }

        AppSettingsState(
            selectedDifficulty = Difficulty.fromId(prefs[Keys.SELECTED_DIFFICULTY]),
            selectedCharacterId = prefs[Keys.SELECTED_CHARACTER_ID] ?: CharacterSkin.DEFAULT_ID,
            selectedObstacleId = prefs[Keys.SELECTED_OBSTACLE_ID] ?: ObstacleSkin.DEFAULT_ID,
            selectedBackgroundId = prefs[Keys.SELECTED_BACKGROUND_ID] ?: BackgroundSkin.DEFAULT_ID,
            customPngName = prefs[Keys.CUSTOM_PNG_NAME] ?: "",
            customPngPath = pngPath,
            customGifName = prefs[Keys.CUSTOM_GIF_NAME] ?: "",
            customGifPath = gifPath,
            customPipeCapPath = capPath,
            customPipeBodyPath = bodyPath,
            customBgPath = bgPath,
            customBgmPath = bgmPath,
            customBgmFileName = if (bgmPath != null) prefs[Keys.CUSTOM_BGM_FILENAME] else null,
            customJumpSfxPath = jumpSfxPath,
            customJumpSfxName = if (jumpSfxPath != null) prefs[Keys.CUSTOM_JUMP_SFX_NAME] else null,
            customCrashSfxPath = crashSfxPath,
            customCrashSfxName = if (crashSfxPath != null) prefs[Keys.CUSTOM_CRASH_SFX_NAME] else null,
            bgmEnabled = prefs[Keys.BGM_ENABLED] ?: true,
            bgmVolume = prefs[Keys.BGM_VOLUME] ?: 0.70f,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.80f,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f,
            scoresByDifficulty = scoresMap
        )
    }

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
        val file = File(customDir, "custom_bird_static.png")
        file.writeBytes(bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_PNG_PATH] = file.absolutePath }
    }

    suspend fun saveCustomPngName(name: String) {
        val clean = name.take(CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH)
        context.gameDataStore.edit { it[Keys.CUSTOM_PNG_NAME] = clean }
    }

    suspend fun saveCustomGif(bytes: ByteArray) {
        val file = File(customDir, "custom_bird_dynamic.gif")
        file.writeBytes(bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_GIF_PATH] = file.absolutePath }
    }

    suspend fun saveCustomGifName(name: String) {
        val clean = name.take(CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH)
        context.gameDataStore.edit { it[Keys.CUSTOM_GIF_NAME] = clean }
    }

    suspend fun saveCustomPipeCap(bytes: ByteArray) {
        val file = File(customDir, "custom_pipe_cap.png")
        file.writeBytes(bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_PIPE_CAP_PATH] = file.absolutePath }
    }

    suspend fun saveCustomPipeBody(bytes: ByteArray) {
        val file = File(customDir, "custom_pipe_body.png")
        file.writeBytes(bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_PIPE_BODY_PATH] = file.absolutePath }
    }

    suspend fun saveCustomBackground(bytes: ByteArray) {
        val file = File(customDir, "custom_bg.png")
        file.writeBytes(bytes)
        context.gameDataStore.edit { it[Keys.CUSTOM_BG_PATH] = file.absolutePath }
    }

    suspend fun restoreDefaultBackground() {
        context.gameDataStore.edit { it[Keys.SELECTED_BACKGROUND_ID] = BackgroundSkin.DEFAULT_ID }
    }

    suspend fun saveCustomBgm(bytes: ByteArray, fileName: String, ext: String) {
        customDir.listFiles { f -> f.name.startsWith("custom_bgm.") }?.forEach { it.delete() }
        val file = File(customDir, "custom_bgm.$ext")
        file.writeBytes(bytes)
        context.gameDataStore.edit {
            it[Keys.CUSTOM_BGM_PATH] = file.absolutePath
            it[Keys.CUSTOM_BGM_FILENAME] = fileName
        }
    }

    suspend fun restoreDefaultBgm() {
        context.gameDataStore.edit {
            it.remove(Keys.CUSTOM_BGM_PATH)
            it.remove(Keys.CUSTOM_BGM_FILENAME)
        }
        customDir.listFiles { f -> f.name.startsWith("custom_bgm.") }?.forEach { it.delete() }
    }

    suspend fun saveCustomSfx(kind: String, bytes: ByteArray, fileName: String, ext: String) {
        val prefix = if (kind == "jump") "custom_jump_sfx." else "custom_crash_sfx."
        customDir.listFiles { f -> f.name.startsWith(prefix) }?.forEach { it.delete() }
        val file = File(customDir, "$prefix$ext")
        file.writeBytes(bytes)
        context.gameDataStore.edit {
            if (kind == "jump") {
                it[Keys.CUSTOM_JUMP_SFX_PATH] = file.absolutePath
                it[Keys.CUSTOM_JUMP_SFX_NAME] = fileName
            } else {
                it[Keys.CUSTOM_CRASH_SFX_PATH] = file.absolutePath
                it[Keys.CUSTOM_CRASH_SFX_NAME] = fileName
            }
        }
    }

    suspend fun restoreDefaultSfx(kind: String) {
        val prefix = if (kind == "jump") "custom_jump_sfx." else "custom_crash_sfx."
        customDir.listFiles { f -> f.name.startsWith(prefix) }?.forEach { it.delete() }
        context.gameDataStore.edit {
            if (kind == "jump") {
                it.remove(Keys.CUSTOM_JUMP_SFX_PATH)
                it.remove(Keys.CUSTOM_JUMP_SFX_NAME)
            } else {
                it.remove(Keys.CUSTOM_CRASH_SFX_PATH)
                it.remove(Keys.CUSTOM_CRASH_SFX_NAME)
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

    suspend fun recordScore(difficulty: Difficulty, score: Int) {
        val dateStr = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date())
        context.gameDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.highScoreKey(difficulty)] ?: 0
            if (score > currentHigh) {
                prefs[Keys.highScoreKey(difficulty)] = score
            }
            val currentList = parseScoreList(prefs[Keys.recentScoresKey(difficulty)]).toMutableList()
            currentList.add(0, ScoreRecord(score = score, date = dateStr))
            val trimmed = currentList.take(20)
            val json = JSONArray().apply {
                trimmed.forEach { rec ->
                    put(JSONObject().apply {
                        put("score", rec.score)
                        put("date", rec.date)
                    })
                }
            }.toString()
            prefs[Keys.recentScoresKey(difficulty)] = json
        }
    }

    private fun parseScoreList(json: String?): List<ScoreRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val item = arr.get(idx)
                if (item is JSONObject) {
                    ScoreRecord(item.optInt("score", 0), item.optString("date", ""))
                } else {
                    ScoreRecord(arr.getInt(idx), "")
                }
            }
        }.getOrDefault(emptyList())
    }
}
