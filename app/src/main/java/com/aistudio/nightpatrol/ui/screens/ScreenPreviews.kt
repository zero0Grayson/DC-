package com.aistudio.nightpatrol.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.Difficulty
import com.aistudio.nightpatrol.model.SkinCategory
import com.aistudio.nightpatrol.ui.theme.NightPatrolTheme

/**
 * Design-time previews of every screen, kept in one place so the screen files stay focused on
 * production code.
 */
@Preview(name = "Home", showBackground = true, widthDp = 400, heightDp = 880)
@Composable
private fun HomeScreenPreview() {
    NightPatrolTheme {
        HomeScreen(
            appState = AppSettingsState(),
            onStartGame = {},
            onOpenVigilanteSkins = {},
            onOpenRecords = {},
            onOpenSkinCategory = {},
            onOpenSettings = {},
            onPlayButtonSfx = {},
        )
    }
}

@Preview(name = "Skin categories", showBackground = true, widthDp = 400, heightDp = 720)
@Composable
private fun SkinCategoryScreenPreview() {
    NightPatrolTheme {
        SkinCategoryScreen(
            appState = AppSettingsState(),
            onSelectCategory = {},
            onPlayButtonSfx = {},
            onBackToHome = {},
        )
    }
}

@Preview(name = "Records", showBackground = true, widthDp = 400, heightDp = 880)
@Composable
private fun RecordsScreenPreview() {
    NightPatrolTheme {
        RecordsScreen(
            appState = AppSettingsState(),
            onPlayButtonSfx = {},
            onBackToHome = {},
        )
    }
}

@Preview(name = "Settings", showBackground = true, widthDp = 400, heightDp = 1100)
@Composable
private fun SettingsScreenPreview() {
    NightPatrolTheme {
        SettingsScreen(
            appState = AppSettingsState(),
            pendingAudioUpload = null,
            onSelectDifficulty = {},
            onSetBgmEnabled = {},
            onSetBgmVolume = {},
            onSetSfxEnabled = {},
            onSetSfxVolume = {},
            onSetMasterVolume = {},
            onPickAudio = { _, _ -> },
            onConfirmAudioUpload = {},
            onDismissAudioUpload = {},
            onRestoreDefaultBgm = {},
            onRestoreDefaultJumpSfx = {},
            onRestoreDefaultCrashSfx = {},
            onPlayButtonSfx = {},
            onBackToHome = {},
        )
    }
}

@Preview(name = "Skin picker · vigilante", showBackground = true, widthDp = 400, heightDp = 1000)
@Composable
private fun SkinPickerVigilantePreview() {
    NightPatrolTheme {
        SkinSelectionScreen(
            category = SkinCategory.VIGILANTE,
            appState = AppSettingsState(),
            pendingImageUpload = null,
            onApplyCharacter = {},
            onApplyObstacle = {},
            onApplyBackground = {},
            onSaveCustomPngName = {},
            onSaveCustomGifName = {},
            onPickImage = { _, _ -> },
            onConfirmImageUpload = {},
            onDismissImageUpload = {},
            onPlayButtonSfx = {},
            onBackToCategory = {},
            onBackToHome = {},
        )
    }
}

@Preview(name = "Skin picker · obstacle", showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun SkinPickerObstaclePreview() {
    NightPatrolTheme {
        SkinSelectionScreen(
            category = SkinCategory.OBSTACLE,
            appState = AppSettingsState(),
            pendingImageUpload = null,
            onApplyCharacter = {},
            onApplyObstacle = {},
            onApplyBackground = {},
            onSaveCustomPngName = {},
            onSaveCustomGifName = {},
            onPickImage = { _, _ -> },
            onConfirmImageUpload = {},
            onDismissImageUpload = {},
            onPlayButtonSfx = {},
            onBackToCategory = {},
            onBackToHome = {},
        )
    }
}

@Preview(name = "Skin picker · background", showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun SkinPickerBackgroundPreview() {
    NightPatrolTheme {
        SkinSelectionScreen(
            category = SkinCategory.BACKGROUND,
            appState = AppSettingsState(),
            pendingImageUpload = null,
            onApplyCharacter = {},
            onApplyObstacle = {},
            onApplyBackground = {},
            onSaveCustomPngName = {},
            onSaveCustomGifName = {},
            onPickImage = { _, _ -> },
            onConfirmImageUpload = {},
            onDismissImageUpload = {},
            onPlayButtonSfx = {},
            onBackToCategory = {},
            onBackToHome = {},
        )
    }
}

@Preview(name = "Game", showBackground = true, widthDp = 400, heightDp = 880)
@Composable
private fun GameScreenPreview() {
    NightPatrolTheme {
        GameScreen(
            appState = AppSettingsState(),
            onPlayFlap = {},
            onPlayHit = {},
            onPlayGameOver = {},
            onPlayButton = {},
            onTriggerVibration = {},
            onRecordScore = {},
            onGameFinished = { _, _ -> },
            onExitToHome = {},
        )
    }
}

@Preview(name = "Result (new record)", showBackground = true, widthDp = 400, heightDp = 720)
@Composable
private fun ResultScreenPreview() {
    NightPatrolTheme {
        ResultScreen(
            score = 42,
            bestScore = 42,
            difficulty = Difficulty.NORMAL,
            isNewRecord = true,
            onRetry = {},
            onExitToHome = {},
            onPlayButtonSfx = {},
        )
    }
}
