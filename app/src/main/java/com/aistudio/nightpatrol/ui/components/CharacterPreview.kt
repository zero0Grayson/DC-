package com.aistudio.nightpatrol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.media.BitmapLoader
import com.aistudio.nightpatrol.media.DecodedGif
import com.aistudio.nightpatrol.model.CharacterSkin
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Floor that keeps a zero-length frame delay, which a corrupt GIF can carry, from spinning the
 * animation loop. The decoder already normalises the 0 cs -> 100 ms case.
 */
private const val MIN_GIF_FRAME_DELAY_MS = 10

@Composable
fun AnimatedGifCanvas(
    decodedGif: DecodedGif,
    modifier: Modifier = Modifier,
) {
    var frameIndex by remember(decodedGif) { mutableIntStateOf(0) }

    LaunchedEffect(decodedGif) {
        frameIndex = 0
        if (decodedGif.frames.size <= 1) return@LaunchedEffect
        while (true) {
            val frameDelay =
                decodedGif.frames[frameIndex]
                    .delayMs
                    .coerceAtLeast(MIN_GIF_FRAME_DELAY_MS)
            delay(frameDelay.milliseconds)
            frameIndex = (frameIndex + 1) % decodedGif.frames.size
        }
    }

    val currentBitmap =
        decodedGif.frames
            .getOrElse(frameIndex) { decodedGif.frames.first() }
            .bitmap
    PixelSquareBitmap(bitmap = currentBitmap, modifier = modifier)
}

/** Draws [bitmap] centred and letterboxed inside the largest square that fits. */
@Composable
fun PixelSquareBitmap(
    bitmap: ImageBitmap,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val side = minOf(size.width, size.height).roundToInt().coerceAtLeast(1)
        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        val drawW: Int
        val drawH: Int
        if (aspect >= 1f) {
            drawW = side
            drawH = (side / aspect).roundToInt().coerceAtLeast(1)
        } else {
            drawH = side
            drawW = (side * aspect).roundToInt().coerceAtLeast(1)
        }
        val left = ((size.width - drawW) / 2f).roundToInt()
        val top = ((size.height - drawH) / 2f).roundToInt()
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(drawW, drawH),
            filterQuality = FilterQuality.None,
        )
    }
}

@Composable
fun CharacterPreviewBox(
    character: CharacterSkin,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val staticBitmap =
        remember(character) {
            when (character) {
                is CharacterSkin.BuiltIn -> BitmapLoader.loadDrawable(resources, character.resId)
                is CharacterSkin.CustomStaticPng -> BitmapLoader.loadPngFile(character.filePath)
                is CharacterSkin.CustomDynamicGif -> null
            }
        }
    val gif =
        remember(character) {
            if (character is CharacterSkin.CustomDynamicGif) {
                BitmapLoader.loadGifFile(character.filePath)
            } else {
                null
            }
        }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            gif != null -> {
                AnimatedGifCanvas(decodedGif = gif, modifier = Modifier.fillMaxSize())
            }

            staticBitmap != null -> {
                PixelSquareBitmap(
                    bitmap = staticBitmap,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                Text(
                    text = stringResource(R.string.common_not_uploaded),
                    color = NightInkSecondary,
                )
            }
        }
    }
}
