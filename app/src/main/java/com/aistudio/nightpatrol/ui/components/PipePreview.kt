package com.aistudio.nightpatrol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.media.BitmapLoader
import com.aistudio.nightpatrol.model.ObstacleSkin
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import kotlin.math.roundToInt

/** The cap and body halves of an obstacle skin, or `null` when a custom half is missing. */
data class PipeArtwork(
    val cap: ImageBitmap,
    val body: ImageBitmap,
)

/** Decodes both halves of [obstacle]. Returns `null` when either half is unavailable. */
@Composable
fun rememberPipeArtwork(obstacle: ObstacleSkin): PipeArtwork? {
    val resources = LocalResources.current
    return remember(obstacle) {
        val capBitmap: ImageBitmap?
        val bodyBitmap: ImageBitmap?
        when (obstacle) {
            is ObstacleSkin.BuiltIn -> {
                capBitmap = BitmapLoader.loadDrawable(resources, obstacle.capResId)
                bodyBitmap = BitmapLoader.loadDrawable(resources, obstacle.bodyResId)
            }

            is ObstacleSkin.Custom -> {
                capBitmap = BitmapLoader.loadPngFile(obstacle.capPath)
                bodyBitmap = BitmapLoader.loadPngFile(obstacle.bodyPath)
            }
        }
        if (capBitmap != null && bodyBitmap != null) {
            PipeArtwork(cap = capBitmap, body = bodyBitmap)
        } else {
            null
        }
    }
}

/** Shows the cap and the body of an obstacle skin side by side for the skin picker. */
@Composable
fun PipeSkinSideBySidePreview(
    obstacle: ObstacleSkin,
    modifier: Modifier = Modifier,
) {
    val artwork = rememberPipeArtwork(obstacle)

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        if (artwork == null) {
            Text(
                text = stringResource(R.string.common_pipe_upload_both),
                color = NightInkSecondary,
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
                val gapPx = 4.dp.toPx()
                val capAspect = artwork.cap.width.toFloat() / artwork.cap.height.toFloat()
                val bodyAspect = artwork.body.width.toFloat() / artwork.body.height.toFloat()

                val capTargetH =
                    (size.height * 0.78f).coerceAtMost(
                        (size.width * 0.50f) / capAspect,
                    )
                val capTargetW = capTargetH * capAspect

                val bodyTargetH =
                    (size.height * 0.90f).coerceAtMost((size.width * 0.38f) / bodyAspect)
                val bodyTargetW = bodyTargetH * bodyAspect

                val startX = (size.width - (capTargetW + gapPx + bodyTargetW)) / 2f

                drawArtwork(
                    image = artwork.cap,
                    left = startX.roundToInt(),
                    top = ((size.height - capTargetH) / 2f).roundToInt(),
                    width = capTargetW.roundToInt(),
                    height = capTargetH.roundToInt(),
                )
                drawArtwork(
                    image = artwork.body,
                    left = (startX + capTargetW + gapPx).roundToInt(),
                    top = ((size.height - bodyTargetH) / 2f).roundToInt(),
                    width = bodyTargetW.roundToInt(),
                    height = bodyTargetH.roundToInt(),
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArtwork(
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
