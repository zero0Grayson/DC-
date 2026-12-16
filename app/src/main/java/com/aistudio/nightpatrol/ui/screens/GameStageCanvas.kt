package com.aistudio.nightpatrol.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aistudio.nightpatrol.game.FlappyGameSimulation
import com.aistudio.nightpatrol.game.GameConstants
import com.aistudio.nightpatrol.game.GamePhase
import com.aistudio.nightpatrol.media.DecodedGif
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The pipe cap (upright and mirrored) plus the body tile, all decoded at source resolution. */
internal data class LoadedPipeBitmaps(
    val capUpright: ImageBitmap,
    val capInverted: ImageBitmap,
    val body: ImageBitmap,
)

/** Every bitmap the game stage needs for the current skin selection. */
internal data class GameStageArtwork(
    val background: ImageBitmap,
    val pipes: LoadedPipeBitmaps,
    val staticCharacter: ImageBitmap?,
    val animatedCharacter: DecodedGif?,
)

/**
 * Draws one frame of a run: scrolling backdrop, obstacle pairs, and the character.
 *
 * Everything is placed in virtual stage units (a 360 x 640 playfield) and scaled by
 * `size.height / VIRTUAL_HEIGHT`, then rounded to whole pixels so the pixel art stays crisp.
 *
 * @param animationElapsedMs wall-clock time driving the GIF frame, the idle hover and the crash
 *   pose. The Canvas must read it unconditionally so this draw pass is invalidated on every
 *   animation frame.
 */
internal fun DrawScope.drawGameScene(
    simulation: FlappyGameSimulation,
    artwork: GameStageArtwork,
    animationElapsedMs: Int,
) {
    val scale = size.height / GameConstants.VIRTUAL_HEIGHT
    val shake = canvasShake(simulation.shakeElapsedMs)

    translate(left = shake.x, top = shake.y) {
        drawScrollingBackground(artwork.background, simulation.bgScrollVirtualPx, scale)
        drawPipes(simulation, artwork.pipes, scale)
        drawCharacter(simulation, artwork, animationElapsedMs, scale)
    }
    drawCrashFlash(simulation.shakeElapsedMs)
}

/** White flash that decays right after a crash, drawn over the shaken scene. */
private fun DrawScope.drawCrashFlash(elapsedMs: Float) {
    if (elapsedMs >= HIT_FLASH_DURATION_MS) return
    val remaining = 1f - (elapsedMs / HIT_FLASH_DURATION_MS).coerceIn(0f, 1f)
    drawRect(
        color = Color.White.copy(alpha = remaining * remaining * HIT_FLASH_MAX_ALPHA),
        topLeft = Offset.Zero,
        size = size,
    )
}

/** Decaying sine wobble applied to the whole scene right after a crash. */
private fun DrawScope.canvasShake(elapsedMs: Float): Offset {
    if (elapsedMs >= GameConstants.SCREEN_SHAKE_DURATION_MS) return Offset.Zero
    val progress = elapsedMs / GameConstants.SCREEN_SHAKE_DURATION_MS
    val decay = (1f - progress) * (1f - progress)
    val amplitude = 8.dp.toPx()
    val frequency = progress * 10f * PI.toFloat()
    return Offset(
        x = sin(frequency) * amplitude * decay,
        y = sin(frequency * 1.37f) * amplitude * 0.6f * decay,
    )
}

private fun DrawScope.drawScrollingBackground(
    background: ImageBitmap,
    scrollVirtualPx: Float,
    scale: Float,
) {
    val aspect = background.width.toFloat() / background.height.toFloat()
    val tileH = size.height.roundToInt().coerceAtLeast(1)
    val tileW = (tileH * aspect).roundToInt().coerceAtLeast(1)
    val scrollScreen = scrollVirtualPx * scale
    val offset = (((scrollScreen % tileW) + tileW) % tileW).roundToInt() % tileW
    val screenW = size.width.roundToInt()

    var tileLeft = -offset
    while (tileLeft < screenW) {
        drawArtwork(
            image = background,
            left = tileLeft,
            top = 0,
            width = tileW,
            height = tileH,
        )
        tileLeft += tileW
    }
}

private fun DrawScope.drawPipes(
    simulation: FlappyGameSimulation,
    pipes: LoadedPipeBitmaps,
    scale: Float,
) {
    val pipeW = (GameConstants.PIPE_WIDTH * scale).roundToInt().coerceAtLeast(1)
    // Widths are fixed by the gap; heights must follow each asset's height/width ratio.
    val capH = (pipeW * pipes.capUpright.heightPerWidth()).roundToInt().coerceAtLeast(1)
    val bodyTileH = (pipeW * pipes.body.heightPerWidth()).roundToInt().coerceAtLeast(1)
    val screenH = size.height.roundToInt()

    for (pipe in simulation.pipes) {
        val left = (pipe.x * scale).roundToInt()
        val gapTop = (pipe.gapTopY * scale).roundToInt()
        val gapBottom = (pipe.gapBottomY * scale).roundToInt()

        clipRect(
            left = left.toFloat(),
            top = 0f,
            right = (left + pipeW).toFloat(),
            bottom = gapTop.toFloat(),
        ) {
            val capTop = gapTop - capH
            drawArtwork(pipes.capInverted, left, capTop, pipeW, capH)
            drawBodyUpwards(pipes.body, left, capTop + SEAM_OVERLAP_PX, pipeW, bodyTileH)
        }

        clipRect(
            left = left.toFloat(),
            top = gapBottom.toFloat(),
            right = (left + pipeW).toFloat(),
            bottom = size.height,
        ) {
            drawArtwork(pipes.capUpright, left, gapBottom, pipeW, capH)
            drawBodyDownwards(
                body = pipes.body,
                left = left,
                startY = gapBottom + capH - SEAM_OVERLAP_PX,
                pipeW = pipeW,
                bodyTileH = bodyTileH,
                screenH = screenH,
            )
        }
    }
}

/** Stacks body tiles from [bottomY] up past the top edge, overlapping by one pixel per seam. */
private fun DrawScope.drawBodyUpwards(
    body: ImageBitmap,
    left: Int,
    bottomY: Int,
    pipeW: Int,
    bodyTileH: Int,
) {
    var tileBottom = bottomY
    while (tileBottom > 0) {
        val tileTop = tileBottom - bodyTileH
        drawArtwork(body, left, tileTop, pipeW, bodyTileH)
        tileBottom = tileTop + SEAM_OVERLAP_PX
    }
}

/** Stacks body tiles from [startY] down past the bottom edge, overlapping by one pixel per seam. */
private fun DrawScope.drawBodyDownwards(
    body: ImageBitmap,
    left: Int,
    startY: Int,
    pipeW: Int,
    bodyTileH: Int,
    screenH: Int,
) {
    var tileTop = startY
    while (tileTop < screenH) {
        drawArtwork(body, left, tileTop, pipeW, bodyTileH)
        tileTop += bodyTileH - SEAM_OVERLAP_PX
    }
}

private fun DrawScope.drawCharacter(
    simulation: FlappyGameSimulation,
    artwork: GameStageArtwork,
    animationElapsedMs: Int,
    scale: Float,
) {
    val bitmap =
        artwork.animatedCharacter
            ?.frameAtElapsedMs(animationElapsedMs.toLong())
            ?.bitmap
            ?: artwork.staticCharacter
            ?: return

    val drawH = GameConstants.BIRD_DRAW_SIZE * scale
    val drawW = (drawH * bitmap.aspect()).roundToInt().coerceAtLeast(1)
    val drawHInt = drawH.roundToInt().coerceAtLeast(1)
    // A static sprite would look dead behind the start hint, so the bird hovers in place until
    // the first tap hands it over to gravity.
    val bobVirtualPx =
        if (simulation.phase == GamePhase.READY) {
            sin(animationElapsedMs / IDLE_BOB_PERIOD_MS * TWO_PI) * IDLE_BOB_AMPLITUDE_VIRTUAL_PX
        } else {
            0f
        }
    val centerX = simulation.birdX * scale
    val centerY = (simulation.birdY + bobVirtualPx) * scale
    val rotationDegrees = characterTiltDegrees(simulation, animationElapsedMs)

    rotate(degrees = rotationDegrees, pivot = Offset(centerX, centerY)) {
        drawArtwork(
            image = bitmap,
            left = (centerX - drawW / 2f).roundToInt(),
            top = (centerY - drawHInt / 2f).roundToInt(),
            width = drawW,
            height = drawHInt,
        )
    }
}

/**
 * Pitch of the sprite. Flying and dying pitch is advanced by the simulation; only the idle hover
 * waggle is derived here, from the animation clock that drives the bob.
 */
private fun characterTiltDegrees(
    simulation: FlappyGameSimulation,
    animationElapsedMs: Int,
): Float =
    if (simulation.phase == GamePhase.READY) {
        // Gentle waggle that trails the hover bob.
        cos(animationElapsedMs / IDLE_BOB_PERIOD_MS * TWO_PI) * IDLE_TILT_DEGREES
    } else {
        simulation.birdTiltDegrees
    }

private fun DrawScope.drawArtwork(
    image: ImageBitmap,
    left: Int,
    top: Int,
    width: Int,
    height: Int,
) {
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(width.coerceAtLeast(1), height.coerceAtLeast(1)),
        filterQuality = FilterQuality.None,
    )
}

private fun ImageBitmap.aspect(): Float = width.toFloat() / height.toFloat()

/** Height the image needs when it is drawn at a fixed width. */
private fun ImageBitmap.heightPerWidth(): Float = height.toFloat() / width.toFloat()

private const val SEAM_OVERLAP_PX = 1
private const val TWO_PI = 2f * PI.toFloat()

/** Hover shown while the run waits for its first tap. */
private const val IDLE_BOB_PERIOD_MS = 1400f
private const val IDLE_BOB_AMPLITUDE_VIRTUAL_PX = 5f
private const val IDLE_TILT_DEGREES = 4f

/** Hit flash, timed from the collision instant. */
private const val HIT_FLASH_DURATION_MS = 110f
private const val HIT_FLASH_MAX_ALPHA = 0.55f
