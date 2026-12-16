package com.aistudio.nightpatrol.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.game.FlappyGameSimulation
import com.aistudio.nightpatrol.game.GameConstants
import com.aistudio.nightpatrol.game.GamePhase
import com.aistudio.nightpatrol.game.TapOutcome
import com.aistudio.nightpatrol.media.BitmapLoader
import com.aistudio.nightpatrol.media.DecodedGif
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.BackgroundSkin
import com.aistudio.nightpatrol.model.CharacterSkin
import com.aistudio.nightpatrol.model.ObstacleSkin
import com.aistudio.nightpatrol.ui.components.FlootAppShell
import com.aistudio.nightpatrol.ui.components.FlootBox
import com.aistudio.nightpatrol.ui.components.FlootPrimaryButton
import com.aistudio.nightpatrol.ui.components.FlootSecondaryButton
import com.aistudio.nightpatrol.ui.components.label
import com.aistudio.nightpatrol.ui.theme.NightBg
import com.aistudio.nightpatrol.ui.theme.NightBorderInput
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightGoldFrame
import com.aistudio.nightpatrol.ui.theme.NightGoldLight
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkMuted
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import com.aistudio.nightpatrol.ui.theme.NightScrim
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** Pause between the bird settling on the floor and the end-of-run screen opening. */
private val LANDING_HOLD = 240.milliseconds

/** Safety cap for the death drop, in case a stalled frame keeps the bird airborne. */
private val GAME_OVER_MAX_WAIT = 1_500.milliseconds

/** How often the death drop is polled while waiting for the bird to land. */
private val GAME_OVER_POLL_INTERVAL = 16.milliseconds

/** The animation clock wraps here so a very long session cannot lose float precision. */
private const val ANIMATION_CLOCK_WRAP_MS = 600_000

/** Score scale punch applied when a pipe is cleared, settling back to 1. */
private const val SCORE_POP_SCALE = 1.32f

/** Outline thickness of the score digits, in pixels. */
private const val SCORE_STROKE_WIDTH_PX = 8f

@Composable
fun GameScreen(
    appState: AppSettingsState,
    onPlayFlap: () -> Unit,
    onPlayHit: () -> Unit,
    onPlayGameOver: () -> Unit,
    onPlayButton: () -> Unit,
    onTriggerVibration: () -> Unit,
    onRecordScore: (Int) -> Unit,
    onGameFinished: (score: Int, isNewRecord: Boolean) -> Unit,
    onExitToHome: () -> Unit,
) {
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeChar = remember(appState) { appState.resolveActiveCharacter() }
    val activeObstacle = remember(appState) { appState.resolveActiveObstacle() }
    val activeBackground = remember(appState) { appState.resolveActiveBackground() }

    val staticCharBitmap: ImageBitmap? =
        remember(activeChar, resources) {
            when (activeChar) {
                is CharacterSkin.BuiltIn -> {
                    BitmapLoader.loadDrawable(resources, activeChar.resId)
                }

                is CharacterSkin.CustomStaticPng -> {
                    BitmapLoader.loadPngFile(activeChar.filePath)
                        ?: BitmapLoader.loadDrawable(resources, R.drawable.bird_01)
                }

                is CharacterSkin.CustomDynamicGif -> {
                    null
                }
            }
        }

    val gifChar: DecodedGif? =
        remember(activeChar, resources) {
            (activeChar as? CharacterSkin.CustomDynamicGif)?.let {
                BitmapLoader.loadGifFile(it.filePath)
            }
        }

    val pipeBitmaps: LoadedPipeBitmaps =
        remember(activeObstacle, resources) {
            val capUpright =
                when (activeObstacle) {
                    is ObstacleSkin.BuiltIn -> {
                        BitmapLoader.loadDrawable(resources, activeObstacle.capResId)
                    }

                    is ObstacleSkin.Custom -> {
                        BitmapLoader.loadPngFile(activeObstacle.capPath)
                            ?: BitmapLoader.loadDrawable(resources, R.drawable.pipe_01_cap)
                    }
                }
            val body =
                when (activeObstacle) {
                    is ObstacleSkin.BuiltIn -> {
                        BitmapLoader.loadDrawable(resources, activeObstacle.bodyResId)
                    }

                    is ObstacleSkin.Custom -> {
                        BitmapLoader.loadPngFile(activeObstacle.bodyPath)
                            ?: BitmapLoader.loadDrawable(resources, R.drawable.pipe_01_body)
                    }
                }
            LoadedPipeBitmaps(
                capUpright = capUpright,
                capInverted = BitmapLoader.flipVertical(capUpright),
                body = body,
            )
        }

    val bgBitmap: ImageBitmap =
        remember(activeBackground, resources) {
            when (activeBackground) {
                is BackgroundSkin.BuiltIn -> {
                    BitmapLoader.loadDrawable(resources, activeBackground.resId)
                }

                is BackgroundSkin.Custom -> {
                    BitmapLoader.loadPngFile(activeBackground.filePath)
                        ?: BitmapLoader.loadDrawable(resources, R.drawable.bg_01)
                }
            }
        }

    val stageArtwork =
        remember(bgBitmap, pipeBitmaps, staticCharBitmap, gifChar) {
            GameStageArtwork(
                background = bgBitmap,
                pipes = pipeBitmaps,
                staticCharacter = staticCharBitmap,
                animatedCharacter = gifChar,
            )
        }

    val simulation =
        remember(appState.selectedDifficulty) {
            FlappyGameSimulation(appState.selectedDifficulty)
        }

    var uiPhase by remember { mutableStateOf(GamePhase.READY) }
    var isPaused by remember { mutableStateOf(false) }
    var uiScore by remember { mutableIntStateOf(0) }
    // Bumped on every animation frame: the Canvas reads it to pick the current GIF frame, to run
    // the idle hover and to invalidate its draw pass while the simulation mutates in place.
    var animationElapsedMs by remember { mutableIntStateOf(0) }
    var isNewRecord by remember { mutableStateOf(false) }
    val virtualWidth = GameConstants.VIRTUAL_WIDTH

    val previousBest = appState.scoresByDifficulty[appState.selectedDifficulty]?.highScore ?: 0

    // The frame loop outlives a composition, so it reads the best score through this holder. The
    // verdict is taken at the crash, before this run is written to the repository, so the result
    // does not depend on how fast that write lands.
    val bestBeforeRun = rememberUpdatedState(previousBest)

    BackHandler {
        onPlayButton()
        when {
            // Back dismisses the pause panel like any other overlay instead of throwing the run
            // away; the panel has its own exit button for leaving.
            isPaused -> isPaused = false

            uiPhase == GamePhase.PLAYING -> isPaused = true

            else -> onExitToHome()
        }
    }

    DisposableEffect(lifecycleOwner, simulation) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE && simulation.phase == GamePhase.PLAYING) {
                    isPaused = true
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(simulation) {
        simulation.reset(virtualWidth)
        uiPhase = simulation.phase
        uiScore = 0
        animationElapsedMs = 0
        isPaused = false
        isNewRecord = false
    }

    LaunchedEffect(simulation, isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dtMs = ((now - lastNanos) / 1_000_000f).coerceIn(1f, 50f)
                lastNanos = now
                animationElapsedMs =
                    (animationElapsedMs + dtMs.roundToInt()) % ANIMATION_CLOCK_WRAP_MS

                val (scored, collided) = simulation.step(dtMs, virtualWidth)
                if (scored) {
                    uiScore = simulation.score
                }
                if (collided) {
                    isNewRecord = simulation.score > bestBeforeRun.value
                    uiPhase = simulation.phase
                    uiScore = simulation.score
                    onPlayHit()
                    onTriggerVibration()
                    onRecordScore(simulation.score)
                }
                if (uiPhase != simulation.phase) {
                    uiPhase = simulation.phase
                }
            }
        }
    }

    // The result screen waits for the crash animation to actually land. A fixed delay either cuts
    // a fall from the top short or stalls after a crash right above the floor.
    LaunchedEffect(uiPhase) {
        if (uiPhase != GamePhase.GAME_OVER) return@LaunchedEffect
        withTimeoutOrNull(GAME_OVER_MAX_WAIT) {
            while (simulation.birdY < GameConstants.BIRD_FLOOR_Y) {
                delay(GAME_OVER_POLL_INTERVAL)
            }
        }
        delay(LANDING_HOLD)
        onPlayGameOver()
        onGameFinished(simulation.score, isNewRecord)
    }

    FlootAppShell(onLogoClick = {
        onPlayButton()
        onExitToHome()
    }) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Game HUD（得分只在舞台中央展示，这里只保留最高分与暂停）
            val bestScoreLabel =
                stringResource(
                    R.string.game_best_score_label,
                    appState.selectedDifficulty.label(),
                ) + " "
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text =
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = NightInkSecondary, fontSize = 12.sp)) {
                                append(bestScoreLabel)
                            }
                            withStyle(
                                SpanStyle(
                                    color = NightGold,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                            ) {
                                append("$previousBest")
                            }
                        },
                    fontFamily = FontFamily.Monospace,
                )

                // Pausing is only meaningful while the stage is live; the pause panel has its own
                // resume button, so the HUD button stays disabled while the panel is open.
                val canPause = (uiPhase != GamePhase.GAME_OVER) && !isPaused
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .background(NightControl)
                            .border(1.dp, NightBorderInput)
                            .clickable(enabled = canPause, role = Role.Button) {
                                onPlayButton()
                                isPaused = true
                            }.padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("game_pause_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.game_pause_button),
                        tint = NightInk,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.game_pause_button),
                        color = NightInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Framed 9:16 Stage
            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val maxStageW = maxWidth
                val maxStageH = maxHeight
                val targetW = minOf(maxStageW, maxStageH * (9f / 16f))

                FlootBox(
                    modifier =
                        Modifier
                            .width(targetW)
                            .aspectRatio(9f / 16f),
                    backgroundColor = NightBg,
                    borderColor = NightGoldFrame,
                    borderWidth = 3.dp,
                    shadowOffset = 5.dp,
                ) {
                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                        Canvas(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                                    .testTag("game_canvas")
                                    .pointerInput(simulation, isPaused) {
                                        // React to every finger going down, not just the first one of
                                        // a gesture, so fast alternating taps are never dropped.
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                if (
                                                    event.changes.none {
                                                        it.changedToDownIgnoreConsumed()
                                                    }
                                                ) {
                                                    continue
                                                }
                                                val canFlap =
                                                    !isPaused &&
                                                        simulation.phase != GamePhase.GAME_OVER
                                                if (canFlap) {
                                                    val outcome = simulation.onTap(virtualWidth)
                                                    if (outcome == TapOutcome.FLAPPED) {
                                                        uiPhase = simulation.phase
                                                        onPlayFlap()
                                                    }
                                                }
                                            }
                                        }
                                    },
                        ) {
                            drawGameScene(
                                simulation = simulation,
                                artwork = stageArtwork,
                                animationElapsedMs = animationElapsedMs,
                            )
                        }

                        // Centered score inside stage (white with dark outline)
                        GameScoreReadout(
                            score = uiScore,
                            modifier =
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 20.dp)
                                    .testTag("game_score_text"),
                        )

                        ReadyHint(
                            visible = uiPhase == GamePhase.READY && !isPaused,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 52.dp),
                        )

                        GamePauseOverlay(
                            visible = isPaused && uiPhase != GamePhase.GAME_OVER,
                            onResume = {
                                onPlayButton()
                                isPaused = false
                            },
                            onRestart = {
                                onPlayButton()
                                simulation.reset(virtualWidth)
                                uiPhase = simulation.phase
                                uiScore = 0
                                animationElapsedMs = 0
                                isPaused = false
                                isNewRecord = false
                            },
                            onExitToHome = {
                                onPlayButton()
                                onExitToHome()
                            },
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.game_footer_hint),
                color = NightInkMuted,
                fontSize = 12.sp,
            )
        }
    }
}

/**
 * Score readout drawn over the stage: a dark outlined digit stack that punches up slightly every
 * time a pipe is cleared.
 */
@Composable
private fun GameScoreReadout(
    score: Int,
    modifier: Modifier = Modifier,
) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(score) {
        if (score <= 0) return@LaunchedEffect
        pop.snapTo(SCORE_POP_SCALE)
        pop.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier =
            modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        contentAlignment = Alignment.Center,
    ) {
        val baseStyle =
            TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
            )
        Text(
            text = "$score",
            style =
                baseStyle.copy(
                    color = NightBg,
                    drawStyle =
                        Stroke(
                            width = SCORE_STROKE_WIDTH_PX,
                            join = StrokeJoin.Round,
                        ),
                ),
        )
        Text(
            text = "$score",
            style = baseStyle.copy(color = NightInk),
        )
    }
}

/** Pulsing tap-to-start hint shown while the run waits for its first flap. */
@Composable
private fun ReadyHint(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(120)),
        modifier = modifier,
    ) {
        val transition = rememberInfiniteTransition(label = "readyHint")
        val pulse by
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "readyHintPulse",
            )

        Box(
            modifier =
                Modifier
                    .graphicsLayer {
                        alpha = 0.72f + 0.28f * pulse
                        translationY = -4.dp.toPx() * pulse
                    }.background(NightBg.copy(alpha = 0.8f))
                    .border(1.dp, NightGoldFrame)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.game_tap_to_start_hint),
                color = NightGoldLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Dimmed pause panel: blocks stage taps and offers resume, restart and exit. */
@Composable
private fun GamePauseOverlay(
    visible: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToHome: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(120)),
    ) {
        val blockerInteraction = remember { MutableInteractionSource() }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(NightScrim)
                    .clickable(
                        interactionSource = blockerInteraction,
                        indication = null,
                        onClick = {},
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.game_paused_title),
                color = NightGoldLight,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(modifier = Modifier.height(22.dp))
            FlootPrimaryButton(
                text = stringResource(R.string.game_resume_button),
                icon = Icons.Filled.PlayArrow,
                height = 48.dp,
                fontSize = 15.sp,
                onClick = onResume,
                modifier =
                    Modifier
                        .fillMaxWidth(0.75f)
                        .testTag("pause_resume_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlootSecondaryButton(
                text = stringResource(R.string.game_restart_button),
                height = 48.dp,
                onClick = onRestart,
                modifier =
                    Modifier
                        .fillMaxWidth(0.75f)
                        .testTag("pause_restart_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlootSecondaryButton(
                text = stringResource(R.string.common_back_to_main_menu),
                height = 48.dp,
                onClick = onExitToHome,
                modifier =
                    Modifier
                        .fillMaxWidth(0.75f)
                        .testTag("pause_home_button"),
            )
        }
    }
}
