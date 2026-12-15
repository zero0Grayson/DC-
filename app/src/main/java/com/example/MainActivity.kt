package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.SkinCategory
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkinCategoryScreen
import com.example.ui.screens.SkinSelectionScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel

object Routes {
    const val HOME = "home"
    const val CATEGORY = "category"
    const val SKINS = "skins/{category}"
    const val RECORDS = "records"
    const val SETTINGS = "settings"
    const val GAME = "game"
    const val RESULT = "result/{score}/{isNewRecord}"

    fun skins(category: SkinCategory): String = "skins/${category.name}"
    fun result(score: Int, isNewRecord: Boolean): String = "result/$score/$isNewRecord"
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                NightPatrolApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegroundChanged(true)
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppForegroundChanged(false)
    }
}

@Composable
fun NightPatrolApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val appState by viewModel.appState.collectAsStateWithLifecycle()
    val pendingImageUpload by viewModel.pendingImageUpload.collectAsStateWithLifecycle()
    val pendingAudioUpload by viewModel.pendingAudioUpload.collectAsStateWithLifecycle()

    fun navigateHome() {
        navController.popBackStack(Routes.HOME, inclusive = false)
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                appState = appState,
                onStartGame = { navController.navigate(Routes.GAME) },
                onOpenVigilanteSkins = { navController.navigate(Routes.skins(SkinCategory.VIGILANTE)) },
                onOpenRecords = { navController.navigate(Routes.RECORDS) },
                onOpenSkinCategory = { navController.navigate(Routes.CATEGORY) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onPlayButtonSfx = viewModel::playButtonSfx
            )
        }

        composable(Routes.CATEGORY) {
            SkinCategoryScreen(
                appState = appState,
                onSelectCategory = { cat -> navController.navigate(Routes.skins(cat)) },
                onPlayButtonSfx = viewModel::playButtonSfx,
                onBackToHome = ::navigateHome
            )
        }

        composable(
            route = Routes.SKINS,
            arguments = listOf(navArgument("category") { type = NavType.StringType })
        ) { backStackEntry ->
            val catName = backStackEntry.arguments?.getString("category")
            val category = SkinCategory.entries.find { it.name == catName } ?: SkinCategory.VIGILANTE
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
                onBackToHome = ::navigateHome
            )
        }

        composable(Routes.RECORDS) {
            RecordsScreen(
                appState = appState,
                onPlayButtonSfx = viewModel::playButtonSfx,
                onBackToHome = ::navigateHome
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
                onBackToHome = ::navigateHome
            )
        }

        composable(Routes.GAME) {
            GameScreen(
                appState = appState,
                onPlayFlap = viewModel::playFlapSfx,
                onPlayScore = viewModel::playScoreSfx,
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
                onExitToHome = ::navigateHome
            )
        }

        composable(
            route = Routes.RESULT,
            arguments = listOf(
                navArgument("score") { type = NavType.IntType },
                navArgument("isNewRecord") { type = NavType.BoolType }
            )
        ) { backStackEntry ->
            val score = backStackEntry.arguments?.getInt("score") ?: 0
            val isNewRecord = backStackEntry.arguments?.getBoolean("isNewRecord") ?: false
            val bestScore = appState.scoresByDifficulty[appState.selectedDifficulty]?.highScore ?: score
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
                onPlayButtonSfx = viewModel::playButtonSfx
            )
        }
    }
}
