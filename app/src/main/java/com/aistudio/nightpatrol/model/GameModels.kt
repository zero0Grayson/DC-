package com.aistudio.nightpatrol.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.aistudio.nightpatrol.R

enum class Difficulty(
    val id: String,
    @StringRes val displayNameRes: Int,
    val gravity: Float,
    val obstacleSpeed: Float,
    val gapHeightPx: Float,
    val flapForce: Float,
) {
    EASY("easy", R.string.difficulty_easy, 0.13f, 1.45f, 225f, -4.2f),
    NORMAL("normal", R.string.difficulty_normal, 0.15f, 1.70f, 210f, -4.4f),
    MEDIUM("medium", R.string.difficulty_medium, 0.17f, 1.90f, 195f, -4.6f),
    HARD("hard", R.string.difficulty_hard, 0.19f, 2.15f, 160f, -4.8f),
    ;

    companion object {
        fun fromId(id: String?): Difficulty = entries.find { it.id == id } ?: NORMAL
    }
}

enum class SkinCategory(
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
) {
    VIGILANTE(R.string.skin_category_vigilante, R.string.skin_category_vigilante_desc),
    OBSTACLE(R.string.skin_category_obstacle, R.string.skin_category_obstacle_desc),
    BACKGROUND(R.string.skin_category_background, R.string.skin_category_background_desc),
}

sealed class CharacterSkin(
    open val id: String,
) {
    /** User-typed name of a custom slot; empty when the slot still uses its default name. */
    open val name: String = ""

    /** String resource that names the skin whenever [name] is blank. */
    @get:StringRes
    open val nameRes: Int = 0

    data class BuiltIn(
        override val id: String,
        @StringRes override val nameRes: Int,
        @DrawableRes val resId: Int,
    ) : CharacterSkin(id)

    data class CustomStaticPng(
        override val name: String,
        val filePath: String?,
    ) : CharacterSkin(CUSTOM_PNG_ID) {
        override val nameRes: Int = DEFAULT_CUSTOM_PNG_NAME
    }

    data class CustomDynamicGif(
        override val name: String,
        val filePath: String?,
    ) : CharacterSkin(CUSTOM_GIF_ID) {
        override val nameRes: Int = DEFAULT_CUSTOM_GIF_NAME
    }

    companion object {
        const val DEFAULT_ID = "bird_01"
        const val CUSTOM_PNG_ID = "custom_png"
        const val CUSTOM_GIF_ID = "custom_gif"

        @StringRes
        val DEFAULT_CUSTOM_PNG_NAME: Int = R.string.skin_custom_static_default_nickname

        @StringRes
        val DEFAULT_CUSTOM_GIF_NAME: Int = R.string.skin_custom_gif_default_nickname
        const val MAX_CUSTOM_NICKNAME_LENGTH = 8

        val builtIns: List<BuiltIn> =
            listOf(
                BuiltIn("bird_01", R.string.skin_character_bird_01_short_name, R.drawable.bird_01),
                BuiltIn("bird_02", R.string.skin_character_bird_02_short_name, R.drawable.bird_02),
                BuiltIn("bird_03", R.string.skin_character_bird_03_short_name, R.drawable.bird_03),
                BuiltIn("bird_04", R.string.skin_character_bird_04_short_name, R.drawable.bird_04),
                BuiltIn("bird_05", R.string.skin_character_bird_05_short_name, R.drawable.bird_05),
                BuiltIn("bird_06", R.string.skin_character_bird_06_short_name, R.drawable.bird_06),
                BuiltIn("bird_07", R.string.skin_character_bird_07_short_name, R.drawable.bird_07),
                BuiltIn("bird_08", R.string.skin_character_bird_08_short_name, R.drawable.bird_08),
            )
    }
}

sealed class ObstacleSkin(
    open val id: String,
) {
    /** String resource of the display name of the skin. */
    @get:StringRes
    open val nameRes: Int = 0

    data class BuiltIn(
        override val id: String,
        @StringRes override val nameRes: Int,
        @DrawableRes val capResId: Int,
        @DrawableRes val bodyResId: Int,
    ) : ObstacleSkin(id)

    data class Custom(
        val capPath: String?,
        val bodyPath: String?,
    ) : ObstacleSkin(CUSTOM_ID) {
        override val nameRes: Int = R.string.skin_custom_obstacle_name
    }

    companion object {
        const val DEFAULT_ID = "pipe_01"
        const val CUSTOM_ID = "custom_pipe"

        val builtIns: List<BuiltIn> =
            listOf(
                BuiltIn(
                    "pipe_01",
                    R.string.skin_obstacle_pipe_01_short_name,
                    R.drawable.pipe_01_cap,
                    R.drawable.pipe_01_body,
                ),
                BuiltIn(
                    "pipe_02",
                    R.string.skin_obstacle_pipe_02_short_name,
                    R.drawable.pipe_02_cap,
                    R.drawable.pipe_02_body,
                ),
                BuiltIn(
                    "pipe_03",
                    R.string.skin_obstacle_pipe_03_short_name,
                    R.drawable.pipe_03_cap,
                    R.drawable.pipe_03_body,
                ),
                BuiltIn(
                    "pipe_04",
                    R.string.skin_obstacle_pipe_04_short_name,
                    R.drawable.pipe_04_cap,
                    R.drawable.pipe_04_body,
                ),
            )
    }
}

sealed class BackgroundSkin(
    open val id: String,
) {
    /** String resource of the display name of the skin. */
    @get:StringRes
    open val nameRes: Int = 0

    data class BuiltIn(
        override val id: String,
        @StringRes override val nameRes: Int,
        @DrawableRes val resId: Int,
    ) : BackgroundSkin(id)

    data class Custom(
        val filePath: String?,
    ) : BackgroundSkin(CUSTOM_ID) {
        override val nameRes: Int = R.string.skin_custom_background_name
    }

    companion object {
        const val DEFAULT_ID = "bg_01"
        const val CUSTOM_ID = "custom_bg"

        val builtIns: List<BuiltIn> =
            listOf(
                BuiltIn(
                    "bg_01",
                    R.string.skin_background_bg_01_short_name,
                    R.drawable.bg_01,
                ),
                BuiltIn(
                    "bg_02",
                    R.string.skin_background_bg_02_short_name,
                    R.drawable.bg_02,
                ),
                BuiltIn(
                    "bg_03",
                    R.string.skin_background_bg_03_short_name,
                    R.drawable.bg_03,
                ),
                BuiltIn("bg_04", R.string.skin_background_bg_04_short_name, R.drawable.bg_04),
                BuiltIn("bg_05", R.string.skin_background_bg_05_short_name, R.drawable.bg_05),
                BuiltIn("bg_06", R.string.skin_background_bg_06_short_name, R.drawable.bg_06),
                BuiltIn("bg_07", R.string.skin_background_bg_07_short_name, R.drawable.bg_07),
                BuiltIn("bg_08", R.string.skin_background_bg_08_short_name, R.drawable.bg_08),
            )
    }
}

data class ScoreRecord(
    val score: Int,
    val date: String,
)

data class DifficultyScores(
    val highScore: Int = 0,
    val recentRecords: List<ScoreRecord> = emptyList(),
)

data class AppSettingsState(
    val selectedDifficulty: Difficulty = Difficulty.NORMAL,
    val selectedCharacterId: String = CharacterSkin.DEFAULT_ID,
    val selectedObstacleId: String = ObstacleSkin.DEFAULT_ID,
    val selectedBackgroundId: String = BackgroundSkin.DEFAULT_ID,
    val customPngName: String = "",
    val customPngPath: String? = null,
    val customGifName: String = "",
    val customGifPath: String? = null,
    val customPipeCapPath: String? = null,
    val customPipeBodyPath: String? = null,
    val customBgPath: String? = null,
    val customBgmPath: String? = null,
    val customBgmFileName: String? = null,
    val customJumpSfxPath: String? = null,
    val customJumpSfxName: String? = null,
    val customCrashSfxPath: String? = null,
    val customCrashSfxName: String? = null,
    val bgmEnabled: Boolean = true,
    val bgmVolume: Float = 0.70f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.80f,
    val masterVolume: Float = 0.85f,
    val scoresByDifficulty: Map<Difficulty, DifficultyScores> =
        Difficulty.entries.associateWith {
            DifficultyScores()
        },
) {
    fun resolveActiveCharacter(): CharacterSkin =
        when (selectedCharacterId) {
            CharacterSkin.CUSTOM_PNG_ID -> {
                if (customPngPath != null) {
                    CharacterSkin.CustomStaticPng(
                        name = customPngName.trim(),
                        filePath = customPngPath,
                    )
                } else {
                    CharacterSkin.builtIns.first()
                }
            }

            CharacterSkin.CUSTOM_GIF_ID -> {
                if (customGifPath != null) {
                    CharacterSkin.CustomDynamicGif(
                        name = customGifName.trim(),
                        filePath = customGifPath,
                    )
                } else {
                    CharacterSkin.builtIns.first()
                }
            }

            else -> {
                CharacterSkin.builtIns.find { it.id == selectedCharacterId }
                    ?: CharacterSkin.builtIns.first()
            }
        }

    fun resolveActiveObstacle(): ObstacleSkin =
        if (selectedObstacleId == ObstacleSkin.CUSTOM_ID && customPipeCapPath != null &&
            customPipeBodyPath != null
        ) {
            ObstacleSkin.Custom(customPipeCapPath, customPipeBodyPath)
        } else {
            ObstacleSkin.builtIns.find { it.id == selectedObstacleId }
                ?: ObstacleSkin.builtIns.first()
        }

    fun resolveActiveBackground(): BackgroundSkin =
        if (selectedBackgroundId == BackgroundSkin.CUSTOM_ID && customBgPath != null) {
            BackgroundSkin.Custom(customBgPath)
        } else {
            BackgroundSkin.builtIns.find { it.id == selectedBackgroundId }
                ?: BackgroundSkin.builtIns.first()
        }
}
