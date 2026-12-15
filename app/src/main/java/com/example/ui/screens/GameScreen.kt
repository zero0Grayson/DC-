package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.FlappyGameSimulation
import com.example.game.GameConstants
import com.example.game.GamePhase
import com.example.game.TapOutcome
import com.example.media.BitmapLoader
import com.example.media.DecodedGif
import com.example.model.AppSettingsState
import com.example.model.BackgroundSkin
import com.example.model.CharacterSkin
import com.example.model.ObstacleSkin
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootBox
import com.example.ui.components.FlootPrimaryButton
import com.example.ui.components.FlootSecondaryButton
import com.example.ui.theme.FlootBg
import com.example.ui.theme.FlootGoldStageBorder
import com.example.ui.theme.FlootInkDim
import com.example.ui.theme.FlootPauseOverlay
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private data class LoadedPipeBitmaps(
    val capUpright: ImageBitmap,
    val capInverted: ImageBitmap,
    val body: ImageBitmap
)

@Composable
fun GameScreen(
    appState: AppSettingsState,
    onPlayFlap: () -> Unit,
    onPlayScore: () -> Unit,
    onPlayHit: () -> Unit,
    onPlayGameOver: () -> Unit,
    onPlayButton: () -> Unit,
    onTriggerVibration: () -> Unit,
    onRecordScore: (Int) -> Unit,
    onGameFinished: (score: Int, isNewRecord: Boolean) -> Unit,
    onExitToHome: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeChar = remember(appState) { appState.resolveActiveCharacter() }
    val activeObstacle = remember(appState) { appState.resolveActiveObstacle() }
    val activeBackground = remember(appState) { appState.resolveActiveBackground() }

    val staticCharBitmap: ImageBitmap? = remember(activeChar) {
        when (activeChar) {
            is CharacterSkin.BuiltIn -> BitmapLoader.loadDrawable(context, activeChar.resId)
            is CharacterSkin.CustomStaticPng -> BitmapLoader.loadPngFile(activeChar.filePath)
                ?: BitmapLoader.loadDrawable(context, R.drawable.bird_01)
            is CharacterSkin.CustomDynamicGif -> null
        }
    }

    val gifChar: DecodedGif? = remember(activeChar) {
        if (activeChar is CharacterSkin.CustomDynamicGif) {
            BitmapLoader.loadGifFile(activeChar.filePath)
        } else null
    }

    val pipeBitmaps: LoadedPipeBitmaps = remember(activeObstacle) {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val (capBmp, bodyBmp) = when (activeObstacle) {
            is ObstacleSkin.BuiltIn -> {
                BitmapFactory.decodeResource(context.resources, activeObstacle.capResId, opts) to
                    BitmapFactory.decodeResource(context.resources, activeObstacle.bodyResId, opts)
            }
            is ObstacleSkin.Custom -> {
                val c = activeObstacle.capPath?.takeIf { File(it).exists() }
                    ?.let { BitmapFactory.decodeFile(it, opts) }
                    ?: BitmapFactory.decodeResource(context.resources, R.drawable.pipe_01_cap, opts)
                val b = activeObstacle.bodyPath?.takeIf { File(it).exists() }
                    ?.let { BitmapFactory.decodeFile(it, opts) }
                    ?: BitmapFactory.decodeResource(context.resources, R.drawable.pipe_01_body, opts)
                c to b
            }
        }
        val flipMatrix = Matrix().apply { postScale(1f, -1f) }
        val invertedCapBmp = Bitmap.createBitmap(capBmp, 0, 0, capBmp.width, capBmp.height, flipMatrix, false)
        LoadedPipeBitmaps(
            capUpright = capBmp.asImageBitmap(),
            capInverted = invertedCapBmp.asImageBitmap(),
            body = bodyBmp.asImageBitmap()
        )
    }

    val bgBitmap: ImageBitmap = remember(activeBackground) {
        when (activeBackground) {
            is BackgroundSkin.BuiltIn -> BitmapLoader.loadDrawable(context, activeBackground.resId)
            is BackgroundSkin.Custom -> BitmapLoader.loadPngFile(activeBackground.filePath)
                ?: BitmapLoader.loadDrawable(context, R.drawable.bg_01)
        }
    }

    val simulation = remember(appState.selectedDifficulty) {
        FlappyGameSimulation(appState.selectedDifficulty)
    }

    var uiPhase by remember { mutableStateOf(GamePhase.READY) }
    var isPaused by remember { mutableStateOf(false) }
    var uiScore by remember { mutableIntStateOf(0) }
    var frameCounter by remember { mutableIntStateOf(0) }
    var gifElapsedMs by remember { mutableIntStateOf(0) }
    val shakeProgress = remember { Animatable(0f) }
    val virtualWidth = 360f

    val previousBest = appState.scoresByDifficulty[appState.selectedDifficulty]?.highScore ?: 0

    BackHandler {
        onPlayButton()
        if (uiPhase == GamePhase.PLAYING && !isPaused) {
            isPaused = true
        } else {
            onExitToHome()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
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
        isPaused = false
        shakeProgress.snapTo(0f)
    }

    LaunchedEffect(simulation, isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dtMs = ((now - lastNanos) / 1_000_000f).coerceIn(1f, 50f)
                lastNanos = now
                gifElapsedMs = (gifElapsedMs + dtMs.roundToInt()) % 600_000

                val events = simulation.step(dtMs, virtualWidth)
                if (events.scored) {
                    uiScore = simulation.score
                    onPlayScore()
                }
                if (events.collided) {
                    uiPhase = simulation.phase
                    uiScore = simulation.score
                    onPlayHit()
                    onTriggerVibration()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRecordScore(simulation.score)
                }
                if (uiPhase != simulation.phase) {
                    uiPhase = simulation.phase
                }
                frameCounter++
            }
        }
    }

    // Play strong 320ms crash shake on the entire gameStage + let hit SFX ring out before GameOver SFX & ResultScreen
    LaunchedEffect(uiPhase) {
        if (uiPhase == GamePhase.GAME_OVER) {
            shakeProgress.snapTo(0f)
            shakeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = LinearEasing)
            )
            delay(40L)
            onPlayGameOver()
            val finalScore = simulation.score
            onGameFinished(finalScore, finalScore > previousBest)
        }
    }

    FlootAppShell(onLogoClick = {
        onPlayButton()
        onExitToHome()
    }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Game HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFCBD5DC), fontSize = 12.sp)) {
                            append("得分 ")
                        }
                        withStyle(SpanStyle(color = Color(0xFFF4CF72), fontSize = 17.sp, fontWeight = FontWeight.Black)) {
                            append("$uiScore")
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.testTag("game_score_text")
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFCBD5DC), fontSize = 12.sp)) {
                            append("${appState.selectedDifficulty.displayName}最高分 ")
                        }
                        withStyle(SpanStyle(color = Color(0xFFF4CF72), fontSize = 17.sp, fontWeight = FontWeight.Black)) {
                            append("$previousBest")
                        }
                    },
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .background(Color(0xFF26394E))
                        .border(1.dp, Color(0xFF74869A))
                        .clickable(role = Role.Button) {
                            onPlayButton()
                            if (uiPhase != GamePhase.GAME_OVER) {
                                isPaused = true
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("game_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "暂停",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "暂停",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Framed 9:16 Stage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val maxStageW = maxWidth
                val maxStageH = maxHeight
                val targetW = minOf(maxStageW, maxStageH * (9f / 16f))

                val p = shakeProgress.value
                val (stageShakeXDp, stageShakeYDp) = if (uiPhase == GamePhase.GAME_OVER && p in 0.001f..0.999f) {
                    when {
                        p < 0.15f -> (-10f * (p / 0.15f)) to (4f * (p / 0.15f))
                        p < 0.30f -> (-10f + 19f * ((p - 0.15f) / 0.15f)) to (4f - 8f * ((p - 0.15f) / 0.15f))
                        p < 0.45f -> (9f - 16f * ((p - 0.30f) / 0.15f)) to (-4f + 7f * ((p - 0.30f) / 0.15f))
                        p < 0.60f -> (-7f + 13f * ((p - 0.45f) / 0.15f)) to (3f - 5.5f * ((p - 0.45f) / 0.15f))
                        p < 0.75f -> (6f - 9f * ((p - 0.60f) / 0.15f)) to (-2.5f + 3.5f * ((p - 0.60f) / 0.15f))
                        else -> (-3f * (1f - (p - 0.75f) / 0.25f)) to (1f * (1f - (p - 0.75f) / 0.25f))
                    }
                } else 0f to 0f

                FlootBox(
                    modifier = Modifier
                        .width(targetW)
                        .aspectRatio(9f / 16f)
                        .graphicsLayer {
                            translationX = stageShakeXDp.dp.toPx()
                            translationY = stageShakeYDp.dp.toPx()
                        },
                    backgroundColor = FlootBg,
                    borderColor = FlootGoldStageBorder,
                    borderWidth = 3.dp,
                    shadowOffset = 5.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .testTag("game_canvas")
                                .pointerInput(simulation, isPaused) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        if (!isPaused && simulation.phase != GamePhase.GAME_OVER) {
                                            val outcome = simulation.onTap(virtualWidth)
                                            if (outcome == TapOutcome.FLAPPED) {
                                                uiPhase = simulation.phase
                                                onPlayFlap()
                                            }
                                        }
                                    }
                                }
                        ) {
                            val tick = frameCounter
                            val currentScale = size.height / GameConstants.VIRTUAL_HEIGHT

                            // Inner canvas micro-shake synced with stage shake
                            var shakeX = 0f
                            var shakeY = 0f
                            if (simulation.shakeElapsedMs < GameConstants.SCREEN_SHAKE_DURATION_MS) {
                                val progress = simulation.shakeElapsedMs / GameConstants.SCREEN_SHAKE_DURATION_MS
                                val decay = (1f - progress) * (1f - progress)
                                val maxAmp = 8.dp.toPx()
                                val freq = progress * 10f * PI.toFloat()
                                shakeX = sin(freq) * maxAmp * decay
                                shakeY = sin(freq * 1.37f) * maxAmp * 0.6f * decay
                            }

                            translate(left = shakeX, top = shakeY) {
                                // 1. Continuous seamless scrolling background
                                val bgAspect = bgBitmap.width.toFloat() / bgBitmap.height.toFloat()
                                val tileH = size.height.roundToInt().coerceAtLeast(1)
                                val tileW = (tileH * bgAspect).roundToInt().coerceAtLeast(1)
                                val rawScrollScreen = simulation.bgScrollVirtualPx * currentScale
                                val scrollMod = ((rawScrollScreen % tileW) + tileW) % tileW
                                val offsetInt = scrollMod.roundToInt() % tileW
                                val screenWInt = size.width.roundToInt()

                                var bgX = -offsetInt
                                while (bgX < screenWInt) {
                                    drawImage(
                                        image = bgBitmap,
                                        srcOffset = IntOffset.Zero,
                                        srcSize = IntSize(bgBitmap.width, bgBitmap.height),
                                        dstOffset = IntOffset(bgX, 0),
                                        dstSize = IntSize(tileW, tileH),
                                        filterQuality = FilterQuality.None
                                    )
                                    bgX += tileW
                                }

                                // 2. Integer-aligned pipe cap & body pairs with 1px seam overlap
                                val pipeW = (GameConstants.PIPE_WIDTH * currentScale).roundToInt().coerceAtLeast(1)
                                val capH = (pipeW * (pipeBitmaps.capUpright.height.toFloat() / pipeBitmaps.capUpright.width.toFloat()))
                                    .roundToInt().coerceAtLeast(1)
                                val bodyTileH = (pipeW * (pipeBitmaps.body.height.toFloat() / pipeBitmaps.body.width.toFloat()))
                                    .roundToInt().coerceAtLeast(1)
                                val screenHInt = size.height.roundToInt()

                                for (pipe in simulation.pipes) {
                                    val pLeft = (pipe.x * currentScale).roundToInt()
                                    val gapTop = (pipe.gapTopY * currentScale).roundToInt()
                                    val gapBottom = (pipe.gapBottomY * currentScale).roundToInt()

                                    clipRect(
                                        left = pLeft.toFloat(),
                                        top = 0f,
                                        right = (pLeft + pipeW).toFloat(),
                                        bottom = gapTop.toFloat()
                                    ) {
                                        val capTopY = gapTop - capH
                                        drawImage(
                                            image = pipeBitmaps.capInverted,
                                            srcOffset = IntOffset.Zero,
                                            srcSize = IntSize(pipeBitmaps.capInverted.width, pipeBitmaps.capInverted.height),
                                            dstOffset = IntOffset(pLeft, capTopY),
                                            dstSize = IntSize(pipeW, capH),
                                            filterQuality = FilterQuality.None
                                        )
                                        var bodyBottom = capTopY + 1
                                        while (bodyBottom > 0) {
                                            val bodyTop = bodyBottom - bodyTileH
                                            drawImage(
                                                image = pipeBitmaps.body,
                                                srcOffset = IntOffset.Zero,
                                                srcSize = IntSize(pipeBitmaps.body.width, pipeBitmaps.body.height),
                                                dstOffset = IntOffset(pLeft, bodyTop),
                                                dstSize = IntSize(pipeW, bodyTileH),
                                                filterQuality = FilterQuality.None
                                            )
                                            bodyBottom = bodyTop + 1
                                        }
                                    }

                                    clipRect(
                                        left = pLeft.toFloat(),
                                        top = gapBottom.toFloat(),
                                        right = (pLeft + pipeW).toFloat(),
                                        bottom = size.height
                                    ) {
                                        drawImage(
                                            image = pipeBitmaps.capUpright,
                                            srcOffset = IntOffset.Zero,
                                            srcSize = IntSize(pipeBitmaps.capUpright.width, pipeBitmaps.capUpright.height),
                                            dstOffset = IntOffset(pLeft, gapBottom),
                                            dstSize = IntSize(pipeW, capH),
                                            filterQuality = FilterQuality.None
                                        )
                                        var bodyTop = gapBottom + capH - 1
                                        while (bodyTop < screenHInt) {
                                            drawImage(
                                                image = pipeBitmaps.body,
                                                srcOffset = IntOffset.Zero,
                                                srcSize = IntSize(pipeBitmaps.body.width, pipeBitmaps.body.height),
                                                dstOffset = IntOffset(pLeft, bodyTop),
                                                dstSize = IntSize(pipeW, bodyTileH),
                                                filterQuality = FilterQuality.None
                                            )
                                            bodyTop += bodyTileH - 1
                                        }
                                    }
                                }

                                // 3. Vigilante Character with Floot tilt rotation
                                val charBmp: ImageBitmap? = when {
                                    gifChar != null -> gifChar.frameAtElapsedMs(gifElapsedMs.toLong() + tick * 0L).bitmap
                                    else -> staticCharBitmap
                                }
                                if (charBmp != null) {
                                    val bh = 54f * currentScale
                                    val aspect = charBmp.width.toFloat() / charBmp.height.toFloat()
                                    val bw = (bh * aspect).roundToInt().coerceAtLeast(1)
                                    val bhInt = bh.roundToInt().coerceAtLeast(1)
                                    val cx = simulation.birdX * currentScale
                                    val cy = simulation.birdY * currentScale
                                    val rotRad = (simulation.velocityY * 0.045f).coerceIn(-0.32f, 0.50f)
                                    val rotDeg = rotRad * (180f / PI.toFloat())

                                    rotate(
                                        degrees = rotDeg,
                                        pivot = androidx.compose.ui.geometry.Offset(cx, cy)
                                    ) {
                                        drawImage(
                                            image = charBmp,
                                            srcOffset = IntOffset.Zero,
                                            srcSize = IntSize(charBmp.width, charBmp.height),
                                            dstOffset = IntOffset((cx - bw / 2f).roundToInt(), (cy - bhInt / 2f).roundToInt()),
                                            dstSize = IntSize(bw, bhInt),
                                            filterQuality = FilterQuality.None
                                        )
                                    }
                                }
                            }
                        }

                        // Centered score inside stage (white with dark outline)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            listOf(
                                (-2).dp to 0.dp,
                                2.dp to 0.dp,
                                0.dp to (-2).dp,
                                0.dp to 2.dp,
                                2.dp to 2.dp
                            ).forEach { (ox, oy) ->
                                Text(
                                    text = "$uiScore",
                                    color = Color(0xFF101827),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 32.sp,
                                    modifier = Modifier.offset(x = ox, y = oy)
                                )
                            }
                            Text(
                                text = "$uiScore",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 32.sp
                            )
                        }

                        if (uiPhase == GamePhase.READY && !isPaused) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 52.dp)
                                    .background(Color(0xCC101A29))
                                    .border(1.dp, FlootGoldStageBorder)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "轻点屏幕开始飞行",
                                    color = Color(0xFFF5D47B),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Floot Pause Overlay
                        if (isPaused && uiPhase != GamePhase.GAME_OVER) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(FlootPauseOverlay)
                                    .clickable(enabled = true, onClick = {}),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "游戏暂停",
                                    color = Color(0xFFF5D47B),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.height(22.dp))
                                FlootPrimaryButton(
                                    text = "继续游戏",
                                    icon = Icons.Filled.PlayArrow,
                                    height = 48.dp,
                                    fontSize = 15.sp,
                                    onClick = {
                                        onPlayButton()
                                        isPaused = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .testTag("pause_resume_button")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlootSecondaryButton(
                                    text = "重新开始",
                                    height = 48.dp,
                                    onClick = {
                                        onPlayButton()
                                        simulation.reset(virtualWidth)
                                        uiPhase = simulation.phase
                                        uiScore = 0
                                        isPaused = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .testTag("pause_restart_button")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlootSecondaryButton(
                                    text = "返回主菜单",
                                    height = 48.dp,
                                    onClick = {
                                        onPlayButton()
                                        onExitToHome()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .testTag("pause_home_button")
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "轻点屏幕，让义警向上飞",
                color = FlootInkDim,
                fontSize = 12.sp
            )
        }
    }
}
