package com.aistudio.nightpatrol

import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.BackgroundSkin
import com.aistudio.nightpatrol.model.CharacterSkin
import com.aistudio.nightpatrol.model.Difficulty
import com.aistudio.nightpatrol.model.DifficultyScores
import com.aistudio.nightpatrol.model.ObstacleSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsStateTest {
    @Test
    fun `difficulty fromId resolves known ids and falls back to normal`() {
        Difficulty.entries.forEach { difficulty ->
            assertEquals(difficulty, Difficulty.fromId(difficulty.id))
        }

        assertEquals(Difficulty.NORMAL, Difficulty.fromId(null))
        assertEquals(Difficulty.NORMAL, Difficulty.fromId(""))
        assertEquals(Difficulty.NORMAL, Difficulty.fromId("nightmare"))
    }

    @Test
    fun `selected built in character id resolves to that built in`() {
        val selected = CharacterSkin.builtIns[2]
        val state = AppSettingsState(selectedCharacterId = selected.id)

        assertEquals(selected, state.resolveActiveCharacter())
    }

    @Test
    fun `an unknown character id falls back to the first built in`() {
        val state = AppSettingsState(selectedCharacterId = "ghost_bird")

        assertEquals(CharacterSkin.builtIns.first(), state.resolveActiveCharacter())
    }

    @Test
    fun `custom static character is active only while its path is set`() {
        val withPath =
            AppSettingsState(
                selectedCharacterId = CharacterSkin.CUSTOM_PNG_ID,
                customPngName = "vigilante",
                customPngPath = "/files/vigilante.png",
            )
        assertEquals(
            CharacterSkin.CustomStaticPng("vigilante", "/files/vigilante.png"),
            withPath.resolveActiveCharacter(),
        )

        val withoutPath =
            AppSettingsState(
                selectedCharacterId = CharacterSkin.CUSTOM_PNG_ID,
                customPngName = "vigilante",
                customPngPath = null,
            )
        assertEquals(CharacterSkin.builtIns.first(), withoutPath.resolveActiveCharacter())
    }

    @Test
    fun `custom animated character is active only while its path is set`() {
        val withPath =
            AppSettingsState(
                selectedCharacterId = CharacterSkin.CUSTOM_GIF_ID,
                customGifName = "bat",
                customGifPath = "/files/bat.gif",
            )
        assertEquals(
            CharacterSkin.CustomDynamicGif("bat", "/files/bat.gif"),
            withPath.resolveActiveCharacter(),
        )

        val withoutPath = AppSettingsState(selectedCharacterId = CharacterSkin.CUSTOM_GIF_ID)
        assertEquals(CharacterSkin.builtIns.first(), withoutPath.resolveActiveCharacter())
    }

    @Test
    fun `custom obstacle is active only when selected with both halves`() {
        val complete =
            AppSettingsState(
                selectedObstacleId = ObstacleSkin.CUSTOM_ID,
                customPipeCapPath = "/files/cap.png",
                customPipeBodyPath = "/files/body.png",
            )
        assertEquals(
            ObstacleSkin.Custom("/files/cap.png", "/files/body.png"),
            complete.resolveActiveObstacle(),
        )

        val capOnly =
            AppSettingsState(
                selectedObstacleId = ObstacleSkin.CUSTOM_ID,
                customPipeCapPath = "/files/cap.png",
                customPipeBodyPath = null,
            )
        assertEquals(ObstacleSkin.builtIns.first(), capOnly.resolveActiveObstacle())

        val notSelected =
            AppSettingsState(
                selectedObstacleId = ObstacleSkin.DEFAULT_ID,
                customPipeCapPath = "/files/cap.png",
                customPipeBodyPath = "/files/body.png",
            )
        assertEquals(ObstacleSkin.builtIns.first(), notSelected.resolveActiveObstacle())
    }

    @Test
    fun `selected built in obstacle id resolves to that built in`() {
        val selected = ObstacleSkin.builtIns[1]
        val state = AppSettingsState(selectedObstacleId = selected.id)

        assertEquals(selected, state.resolveActiveObstacle())
    }

    @Test
    fun `custom background is active only when selected with a path`() {
        val withPath =
            AppSettingsState(
                selectedBackgroundId = BackgroundSkin.CUSTOM_ID,
                customBgPath = "/files/night.png",
            )
        assertEquals(BackgroundSkin.Custom("/files/night.png"), withPath.resolveActiveBackground())

        val withoutPath = AppSettingsState(selectedBackgroundId = BackgroundSkin.CUSTOM_ID)
        assertEquals(BackgroundSkin.builtIns.first(), withoutPath.resolveActiveBackground())

        val notSelected =
            AppSettingsState(
                selectedBackgroundId = BackgroundSkin.DEFAULT_ID,
                customBgPath = "/files/night.png",
            )
        assertEquals(BackgroundSkin.builtIns.first(), notSelected.resolveActiveBackground())
    }

    @Test
    fun `selected built in background id resolves to that built in`() {
        val selected = BackgroundSkin.builtIns[3]
        val state = AppSettingsState(selectedBackgroundId = selected.id)

        assertEquals(selected, state.resolveActiveBackground())
    }

    @Test
    fun `a custom obstacle missing one half falls back to the first built in`() {
        val state =
            AppSettingsState(
                selectedObstacleId = ObstacleSkin.CUSTOM_ID,
                customPipeCapPath = "cap",
                customPipeBodyPath = null,
            )

        assertEquals(ObstacleSkin.builtIns.first(), state.resolveActiveObstacle())
    }

    @Test
    fun `default scores map holds an empty entry for every difficulty`() {
        val scoresByDifficulty = AppSettingsState().scoresByDifficulty

        assertEquals(Difficulty.entries.toSet(), scoresByDifficulty.keys)
        Difficulty.entries.forEach { difficulty ->
            assertEquals(DifficultyScores(), scoresByDifficulty[difficulty])
        }
    }
}
