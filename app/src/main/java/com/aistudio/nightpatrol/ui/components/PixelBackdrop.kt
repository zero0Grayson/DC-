package com.aistudio.nightpatrol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.media.BitmapLoader
import com.aistudio.nightpatrol.model.BackgroundSkin
import com.aistudio.nightpatrol.ui.theme.NightBg
import kotlin.math.roundToInt

/** Default veil used when a background is shown behind text-heavy UI. */
const val DEFAULT_BACKDROP_SCRIM_ALPHA = 0.52f

/**
 * Renders the active background preserving its original aspect ratio (no stretching, no subject
 * cropping) and tiles it horizontally so wide containers never show gaps.
 *
 * The source art is 2160 x 1920, so the bitmap is decoded at the smallest power-of-two sample that
 * still covers the measured box; a 110dp card no longer allocates a 16MB backdrop.
 */
@Composable
fun PixelBackgroundBackdrop(
    backgroundSkin: BackgroundSkin,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = DEFAULT_BACKDROP_SCRIM_ALPHA,
) {
    val resources = LocalResources.current
    BoxWithConstraints(modifier = modifier.background(NightBg).clipToBounds()) {
        val reqWidthPx = constraints.maxWidth
        val reqHeightPx = constraints.maxHeight
        val backgroundBitmap =
            remember(backgroundSkin, reqWidthPx, reqHeightPx) {
                when (backgroundSkin) {
                    is BackgroundSkin.BuiltIn -> {
                        BitmapLoader.loadDrawable(
                            resources,
                            backgroundSkin.resId,
                            reqWidthPx,
                            reqHeightPx,
                        )
                    }

                    is BackgroundSkin.Custom -> {
                        BitmapLoader.loadPngFile(
                            backgroundSkin.filePath,
                            reqWidthPx,
                            reqHeightPx,
                        ) ?: BitmapLoader.loadDrawable(
                            resources,
                            R.drawable.bg_01,
                            reqWidthPx,
                            reqHeightPx,
                        )
                    }
                }
            }

        Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
            val aspect = backgroundBitmap.width.toFloat() / backgroundBitmap.height.toFloat()
            val tileH = size.height.roundToInt().coerceAtLeast(1)
            val tileW = (tileH * aspect).roundToInt().coerceAtLeast(1)
            val screenW = size.width.roundToInt()

            // Start centred, then walk back until the first tile is off-screen to the left.
            var drawX = ((screenW - tileW) / 2f).roundToInt()
            while (drawX > 0) drawX -= tileW
            while (drawX < screenW) {
                drawImage(
                    image = backgroundBitmap,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(backgroundBitmap.width, backgroundBitmap.height),
                    dstOffset = IntOffset(drawX, 0),
                    dstSize = IntSize(tileW, tileH),
                    filterQuality = FilterQuality.None,
                )
                drawX += tileW
            }
        }
        if (scrimAlpha > 0f) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(NightBg.copy(alpha = scrimAlpha)),
            )
        }
    }
}
