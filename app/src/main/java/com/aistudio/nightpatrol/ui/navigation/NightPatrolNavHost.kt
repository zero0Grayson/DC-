package com.aistudio.nightpatrol.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aistudio.nightpatrol.model.SkinCategory
import com.aistudio.nightpatrol.ui.screens.GameScreen
import com.aistudio.nightpatrol.ui.screens.HomeScreen
import com.aistudio.nightpatrol.ui.screens.RecordsScreen
import com.aistudio.nightpatrol.ui.screens.ResultScreen
import com.aistudio.nightpatrol.ui.screens.SettingsScreen
import com.aistudio.nightpatrol.ui.screens.SkinCategoryScreen
import com.aistudio.nightpatrol.ui.screens.SkinSelectionScreen
import com.aistudio.nightpatrol.viewmodel.MainViewModel

/** Route table of the app. Arguments are named so the `navArgument` declarations stay in sync. */
object Routes {
    const val HOME = "home"
    const val CATEGORY = "category"
    const val RECORDS = "records"
    const val SETTINGS = "settings"
    const val GAME = "game"

    const val ARG_CATEGORY = "category"
    const val ARG_SCORE = "score"
    const val ARG_IS_NEW_RECORD = "isNewRecord"

    const val SKINS = "skins/{$ARG_CATEGORY}"
    const val RESULT = "result/{$ARG_SCORE}/{$ARG_IS_NEW_RECORD}"

    fun skins(category: SkinCategory): String = "skins/${category.name}"

    fun result(
        score: Int,
        isNewRecord: Boolean,
    ): String = "result/$score/$isNewRecord"
}

/**
 * Screen transition length. The navigation default is 700ms, which makes every menu tap feel
 * sluggish; a short fade with a hint of horizontal travel matches the arcade pacing of the app.
 */
private const val NAV_TRANSITION_MS = 220

/** Fraction of the screen width a pushed page travels while fading in. */
private const val NAV_SLIDE_FRACTION = 16

@Composable
fun NightPatrolNavHost(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val appState by viewModel.appState.collectAsStateWithLifecycle()
    val pendingImageUpload by viewModel.pendingImageUpload.collectAsStateWithLifecycle()
    val pendingAudioUpload by viewModel.pendingAudioUpload.collectAsStateWithLifecycle()

    fun navigateHome() {
        navController.popBackStack(Routes.HOME, inclusive = false)
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
        enterTransition = {
            fadeIn(tween(NAV_TRANSITION_MS)) +
                slideInHorizontally(tween(NAV_TRANSITION_MS)) { fullWidth ->
                    fullWidth / NAV_SLIDE_FRACTION
                }
        },
        exitTransition = { fadeOut(tween(NAV_TRANSITION_MS / 2)) },
        popEnterTransition = { fadeIn(tween(NAV_TRANSITION_MS)) },
        popExitTransition = {
            fadeOut(tween(NAV_TRANSITION_MS / 2)) +
                slideOutHorizontally(tween(NAV_TRANSITION_MS)) { fullWidth ->
                    fullWidth / NAV_SLIDE_FRACTION
                }
        },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                appState = appState,
                onStartGame = { navController.navigate(Routes.GAME) },
                onOpenVigilanteSkins = {
                    navController.navigate(Routes.skins(SkinCategory.VIGILANTE))
                },
                onOpenRecords = { navController.navigate(Routes.RECORDS) },
                onOpenSkinCategory = { navController.navigate(Routes.CATEGORY) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onPlayButtonSfx = viewModel::playButtonSfx,
            )
        }

        composable(Routes.CATEGORY) {
            SkinCategoryScreen(
                appState = appState,
                onSelectCategory = { cat -> navController.navigate(Routes.skins(cat)) },
                onPlayButtonSfx = viewModel::playButtonSfx,
                onBackToHome = ::navigateHome,
            )
        }

        composable(
            route = Routes.SKINS,
            arguments =
                listOf(
                    navArgument(Routes.ARG_CATEGORY) { type = NavType.StringType },
                ),
        ) { backStackEntry ->
            val categoryName = backStackEntry.arguments?.getString(Routes.ARG_CATEGORY)
            val category =
                SkinCategory.entries.find { it.name == categoryName }
                    ?: SkinCategory.VIGILANTE
            SkinSelectionScreen(
                category = category,
                appState = appState,
                pendingImageUpload = pendingImageUpload,
                onApplyCharacter = viewModel::applyCharacterSkin,
                onApplyObstacle = viewModel::applyObstacleSkin,
                onApplyBackground = viewModel::applyBackgroundSkin,
                onSaveCustomPngName = viewModel::updateCustomPngName,
                onSaveCustomGifName = viewModel::updateCustomGifName,
                onPickImage = viewModel::validatePickedImage,
                onConfirmImageUpload = viewModel::confirmImageUpload,
                onDismissImageUpload = viewModel::dismissImageUpload,
                onPlayButtonSfx = viewModel::playButtonSfx,
                onBackToCategory = { navController.popBackStack() },
                onBackToHome = ::navigateHome,
            )
        }

        composable(Routes.RECORDS) {
            RecordsScreen(
                appState = appState,
                onPlayButtonSfx = viewModel::playButtonSfx,
                onBackToHome = ::navigateHome,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                appState = appState,
                pendingAudioUpload = pendingAudioUpload,
                onSelectDifficulty = viewModel::setDifficulty,
                onSetBgmEnabled = viewModel::setBgmEnabled,
                onSetBgmVolume = viewModel::setBgmVolume,
                onSetSfxEnabled = viewModel::setSfxEnabled,
                onSetSfxVolume = viewModel::setSfxVolume,
                onSetMasterVolume = viewModel::setMasterVolume,
                onPickAudio = viewModel::validatePickedAudio,
                onConfirmAudioUpload = viewModel::confirmAudioUpload,
                onDismissAudioUpload = viewModel::dismissAudioUpload,
                onRestoreDefaultBgm = viewModel::restoreDefaultBgm,
                onRestoreDefaultJumpSfx = viewModel::restoreDefaultJumpSfx,
                onRestoreDefaultCrashSfx = viewModel::restoreDefaultCrashSfx,
                onPlayButtonSfx = viewModel::playButtonSfx,
                onBackToHome = ::navigateHome,
            )
        }

        composable(Routes.GAME) {
            GameScreen(
                appState = appState,
                onPlayFlap = viewModel::playFlapSfx,
                onPlayHit = viewModel::playHitSfx,
                onPlayGameOver = viewModel::playGameOverSfx,
                onPlayButton = viewModel::playButtonSfx,
                onTriggerVibration = viewModel::triggerCollisionVibration,
                onRecordScore = { score ->
                    viewModel.recordScore(appState.selectedDifficulty, score)
                },
                onGameFinished = { score, isNewRecord ->
                    navController.navigate(Routes.result(score, isNewRecord)) {
                        popUpTo(Routes.GAME) { inclusive = true }
                    }
                },
                onExitToHome = ::navigateHome,
            )
        }

        composable(
            route = Routes.RESULT,
            arguments =
                listOf(
                    navArgument(Routes.ARG_SCORE) { type = NavType.IntType },
                    navArgument(Routes.ARG_IS_NEW_RECORD) { type = NavType.BoolType },
                ),
        ) { backStackEntry ->
            val score = backStackEntry.arguments?.getInt(Routes.ARG_SCORE) ?: 0
            val isNewRecord =
                backStackEntry.arguments?.getBoolean(Routes.ARG_IS_NEW_RECORD) ?: false
            val bestScore =
                appState.scoresByDifficulty[appState.selectedDifficulty]?.highScore ?: score
            ResultScreen(
                score = score,
                bestScore = bestScore,
                difficulty = appState.selectedDifficulty,
                isNewRecord = isNewRecord,
                onRetry = {
                    navController.navigate(Routes.GAME) {
                        popUpTo(Routes.RESULT) { inclusive = true }
                    }
                },
                onExitToHome = ::navigateHome,
                onPlayButtonSfx = viewModel::playButtonSfx,
            )
        }
    }
}
