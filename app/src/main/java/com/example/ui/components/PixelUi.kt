package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.BitmapLoader
import com.example.model.BackgroundSkin
import com.example.ui.theme.BatGold
import com.example.ui.theme.GothamMidnight
import com.example.ui.theme.GothamSurface
import com.example.ui.theme.InkPrimary
import kotlin.math.roundToInt

/**
 * Live horizontally scrolling pixel skyline backdrop for Home, preserving original
 * colors and aspect ratio with minimal light scrim so pixel art stays vibrant.
 */
@Composable
fun AnimatedHomeBackdrop(
    backgroundSkin: BackgroundSkin,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bgBitmap = remember(backgroundSkin) {
        when (backgroundSkin) {
            is BackgroundSkin.BuiltIn -> BitmapLoader.loadDrawable(context, backgroundSkin.resId)
            is BackgroundSkin.Custom -> BitmapLoader.loadPngFile(backgroundSkin.filePath)
                ?: BitmapLoader.loadDrawable(context, R.drawable.bg_01)
        }
    }

    var scrollPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                scrollPx += 36f * dtSec
            }
        }
    }

    Box(modifier = modifier.background(GothamMidnight)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val aspect = bgBitmap.width.toFloat() / bgBitmap.height.toFloat()
            val tileH = size.height.roundToInt().coerceAtLeast(1)
            val tileW = (tileH * aspect).roundToInt().coerceAtLeast(1)
            val offsetInt = ((scrollPx % tileW) + tileW).roundToInt() % tileW
            val screenW = size.width.roundToInt()

            var drawX = -offsetInt
            while (drawX < screenW) {
                drawImage(
                    image = bgBitmap,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bgBitmap.width, bgBitmap.height),
                    dstOffset = IntOffset(drawX, 0),
                    dstSize = IntSize(tileW, tileH),
                    filterQuality = FilterQuality.None
                )
                drawX += tileW
            }
        }
        // Subtle veil (only 18%) so text remains legible without dulling the artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
        )
    }
}

/**
 * Retro pixel-arcade framed panel with thick black outline, subtle top inner highlight,
 * and crisp hard-edge pixel drop shadow.
 */
@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1A1E2B),
    borderColor: Color = Color.Black,
    innerHighlight: Color = Color.White.copy(alpha = 0.10f),
    shadowOffset: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val off = shadowOffset.toPx()
                drawRect(
                    color = Color.Black.copy(alpha = 0.72f),
                    topLeft = Offset(off, off),
                    size = Size(size.width, size.height)
                )
            }
            .background(containerColor, RoundedCornerShape(3.dp))
            .border(2.5.dp, borderColor, RoundedCornerShape(3.dp))
            .drawBehind {
                val borderPx = 2.5.dp.toPx()
                drawLine(
                    color = innerHighlight,
                    start = Offset(borderPx, borderPx + 1f),
                    end = Offset(size.width - borderPx, borderPx + 1f),
                    strokeWidth = 2.dp.toPx()
                )
            }
    ) {
        content()
    }
}

/**
 * Chunky tactile 3D pixel-arcade button with thick black border, top bevel, and press animation.
 */
@Composable
fun PixelArcadeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    backgroundColor: Color = Color(0xFF23293B),
    contentColor: Color = InkPrimary,
    lipColor: Color = Color(0xFF0E1018),
    fontSize: TextUnit = 15.sp,
    height: Dp = 50.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressShift = if (isPressed) 3.dp else 0.dp

    Box(
        modifier = modifier
            .height(height + 4.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip / pixel shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = 4.dp)
                .background(Color.Black, RoundedCornerShape(3.dp))
                .border(2.5.dp, Color.Black, RoundedCornerShape(3.dp))
        )
        // Main button face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressShift)
                .background(backgroundColor, RoundedCornerShape(3.dp))
                .border(2.5.dp, Color.Black, RoundedCornerShape(3.dp))
                .drawBehind {
                    val b = 2.5.dp.toPx()
                    // Top bevel highlight
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(b, b + 1f),
                        end = Offset(size.width - b, b + 1f),
                        strokeWidth = 2.dp.toPx()
                    )
                    // Bottom inner lip
                    drawLine(
                        color = lipColor.copy(alpha = 0.55f),
                        start = Offset(b, size.height - b - 1f),
                        end = Offset(size.width - b, size.height - b - 1f),
                        strokeWidth = 2.5.dp.toPx()
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Hard-edged pixel-style outlined/shadowed text for titles and scores over open artwork.
 */
@Composable
fun PixelShadowText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.Default,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    shadowOffset: Dp = 3.dp,
    letterSpacing: TextUnit = 1.sp,
    textAlign: TextAlign = TextAlign.Center
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val offsets = listOf(
            -1.5.dp to -1.5.dp,
            1.5.dp to -1.5.dp,
            -1.5.dp to 1.5.dp,
            1.5.dp to 1.5.dp,
            shadowOffset to shadowOffset
        )
        offsets.forEach { (ox, oy) ->
            Text(
                text = text,
                color = Color.Black,
                fontSize = fontSize,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                textAlign = textAlign,
                modifier = Modifier.offset(x = ox, y = oy)
            )
        }
        Text(
            text = text,
            color = color,
            fontSize = fontSize,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            textAlign = textAlign
        )
    }
}

@Composable
fun PixelBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = GothamSurface.copy(alpha = 0.92f),
    borderColor: Color = BatGold,
    textColor: Color = InkPrimary
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(3.dp),
        border = BorderStroke(2.dp, borderColor)
    ) {
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
