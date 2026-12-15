package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.AudioValidationResult
import com.example.media.BitmapLoader
import com.example.media.CustomAssetSlot
import com.example.media.DecodedGif
import com.example.media.ImageValidationResult
import com.example.model.BackgroundSkin
import com.example.model.CharacterSkin
import com.example.model.ObstacleSkin
import com.example.ui.theme.BatGold
import com.example.ui.theme.GothamBorder
import com.example.ui.theme.GothamMidnight
import com.example.ui.theme.GothamSurface
import com.example.ui.theme.GothamSurfaceVariant
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.VigilanteCrimson
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

/**
 * Renders the active background preserving original aspect ratio (no stretching or clipping subject)
 * with a clean dark veil for crisp UI legibility.
 */
@Composable
fun PixelBackgroundBackdrop(
    backgroundSkin: BackgroundSkin,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.52f
) {
    val context = LocalContext.current
    val bgBitmap = remember(backgroundSkin) {
        when (backgroundSkin) {
            is BackgroundSkin.BuiltIn -> BitmapLoader.loadDrawable(context, backgroundSkin.resId)
            is BackgroundSkin.Custom -> BitmapLoader.loadPngFile(backgroundSkin.filePath)
                ?: BitmapLoader.loadDrawable(context, R.drawable.bg_01)
        }
    }

    Box(modifier = modifier.background(GothamMidnight).clipToBounds()) {
        Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
            val aspect = bgBitmap.width.toFloat() / bgBitmap.height.toFloat()
            val tileH = size.height.roundToInt().coerceAtLeast(1)
            val tileW = (tileH * aspect).roundToInt().coerceAtLeast(1)
            val screenW = size.width.roundToInt()
            var drawX = ((screenW - tileW) / 2f).roundToInt()
            while (drawX > 0) drawX -= tileW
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
        if (scrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GothamMidnight.copy(alpha = scrimAlpha))
            )
        }
    }
}

@Composable
fun AnimatedGifCanvas(
    decodedGif: DecodedGif,
    modifier: Modifier = Modifier
) {
    var frameIndex by remember(decodedGif) { mutableIntStateOf(0) }

    LaunchedEffect(decodedGif) {
        frameIndex = 0
        if (decodedGif.frames.size <= 1) return@LaunchedEffect
        while (true) {
            val delayMs = decodedGif.frames[frameIndex].delayMs.toLong().coerceAtLeast(10L)
            delay(delayMs)
            frameIndex = (frameIndex + 1) % decodedGif.frames.size
        }
    }

    val currentBitmap = decodedGif.frames.getOrElse(frameIndex) { decodedGif.frames.first() }.bitmap
    PixelSquareBitmap(bitmap = currentBitmap, modifier = modifier)
}

@Composable
fun PixelSquareBitmap(
    bitmap: ImageBitmap,
    modifier: Modifier = Modifier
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
            filterQuality = FilterQuality.None
        )
    }
}

@Composable
fun CharacterPreviewBox(
    character: CharacterSkin,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val staticBmp = remember(character) {
        when (character) {
            is CharacterSkin.BuiltIn -> BitmapLoader.loadDrawable(context, character.resId)
            is CharacterSkin.CustomStaticPng -> BitmapLoader.loadPngFile(character.filePath)
            is CharacterSkin.CustomDynamicGif -> null
        }
    }
    val gif = remember(character) {
        if (character is CharacterSkin.CustomDynamicGif) BitmapLoader.loadGifFile(character.filePath) else null
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            gif != null -> AnimatedGifCanvas(decodedGif = gif, modifier = Modifier.fillMaxSize())
            staticBmp != null -> PixelSquareBitmap(bitmap = staticBmp, modifier = Modifier.fillMaxSize())
            else -> Text("未上传", color = InkSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
fun PipePairPreviewBox(
    obstacle: ObstacleSkin,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmaps = remember(obstacle) {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val pair: Pair<Bitmap, Bitmap>? = when (obstacle) {
            is ObstacleSkin.BuiltIn -> {
                BitmapFactory.decodeResource(context.resources, obstacle.capResId, opts) to
                    BitmapFactory.decodeResource(context.resources, obstacle.bodyResId, opts)
            }
            is ObstacleSkin.Custom -> {
                val c = obstacle.capPath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it, opts) }
                val b = obstacle.bodyPath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it, opts) }
                if (c != null && b != null) c to b else null
            }
        }
        pair?.let { (cap, body) ->
            val m = Matrix().apply { postScale(1f, -1f) }
            val inv = Bitmap.createBitmap(cap, 0, 0, cap.width, cap.height, m, false)
            Triple(cap.asImageBitmap(), inv.asImageBitmap(), body.asImageBitmap())
        }
    }

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        if (bitmaps == null) {
            Text("需上传端头与柱身", color = InkSecondary, fontSize = 11.sp)
        } else {
            val (capUp, capInv, body) = bitmaps
            Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
                val pipeW = minOf(size.width * 0.44f, size.height * 0.16f).roundToInt().coerceAtLeast(8)
                val x = ((size.width - pipeW) / 2f).roundToInt()
                val capH = (pipeW * (capUp.height.toFloat() / capUp.width.toFloat())).roundToInt().coerceAtLeast(4)
                val bodyH = (pipeW * (body.height.toFloat() / body.width.toFloat())).roundToInt().coerceAtLeast(4)
                val gap = (size.height * 0.30f).roundToInt()
                val gapTop = ((size.height - gap) / 2f).roundToInt()
                val gapBottom = gapTop + gap

                // Top inverted cap + body upward
                val topCapY = gapTop - capH
                drawImage(
                    image = capInv,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(capInv.width, capInv.height),
                    dstOffset = IntOffset(x, topCapY),
                    dstSize = IntSize(pipeW, capH),
                    filterQuality = FilterQuality.None
                )
                if (topCapY > 0) {
                    drawImage(
                        image = body,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(body.width, body.height),
                        dstOffset = IntOffset(x, topCapY - bodyH + 1),
                        dstSize = IntSize(pipeW, bodyH),
                        filterQuality = FilterQuality.None
                    )
                }

                // Bottom upright cap + body downward
                drawImage(
                    image = capUp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(capUp.width, capUp.height),
                    dstOffset = IntOffset(x, gapBottom),
                    dstSize = IntSize(pipeW, capH),
                    filterQuality = FilterQuality.None
                )
                val botBodyY = gapBottom + capH - 1
                if (botBodyY < size.height) {
                    drawImage(
                        image = body,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(body.width, body.height),
                        dstOffset = IntOffset(x, botBodyY),
                        dstSize = IntSize(pipeW, bodyH),
                        filterQuality = FilterQuality.None
                    )
                }
            }
        }
    }
}

@Composable
fun PipeSkinSideBySidePreview(
    obstacle: ObstacleSkin,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmaps = remember(obstacle) {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        when (obstacle) {
            is ObstacleSkin.BuiltIn -> {
                BitmapFactory.decodeResource(context.resources, obstacle.capResId, opts)?.asImageBitmap() to
                    BitmapFactory.decodeResource(context.resources, obstacle.bodyResId, opts)?.asImageBitmap()
            }
            is ObstacleSkin.Custom -> {
                val c = obstacle.capPath?.takeIf { File(it).exists() }
                    ?.let { BitmapFactory.decodeFile(it, opts)?.asImageBitmap() }
                val b = obstacle.bodyPath?.takeIf { File(it).exists() }
                    ?.let { BitmapFactory.decodeFile(it, opts)?.asImageBitmap() }
                if (c != null && b != null) c to b else null
            }
        }
    }

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        if (bitmaps == null || bitmaps.first == null || bitmaps.second == null) {
            Text("需上传端头与柱身", color = InkSecondary, fontSize = 11.sp)
        } else {
            val capBmp = bitmaps.first!!
            val bodyBmp = bitmaps.second!!
            Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
                val gapPx = 4.dp.toPx()
                val capAspect = capBmp.width.toFloat() / capBmp.height.toFloat()
                val bodyAspect = bodyBmp.width.toFloat() / bodyBmp.height.toFloat()

                val capTargetH = (size.height * 0.78f).coerceAtMost((size.width * 0.50f) / capAspect)
                val capTargetW = capTargetH * capAspect

                val bodyTargetH = (size.height * 0.90f).coerceAtMost((size.width * 0.38f) / bodyAspect)
                val bodyTargetW = bodyTargetH * bodyAspect

                val totalW = capTargetW + gapPx + bodyTargetW
                val startX = (size.width - totalW) / 2f

                val capX = startX.roundToInt()
                val capY = ((size.height - capTargetH) / 2f).roundToInt()
                drawImage(
                    image = capBmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(capBmp.width, capBmp.height),
                    dstOffset = IntOffset(capX, capY),
                    dstSize = IntSize(capTargetW.roundToInt().coerceAtLeast(1), capTargetH.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.None
                )

                val bodyX = (startX + capTargetW + gapPx).roundToInt()
                val bodyY = ((size.height - bodyTargetH) / 2f).roundToInt()
                drawImage(
                    image = bodyBmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bodyBmp.width, bodyBmp.height),
                    dstOffset = IntOffset(bodyX, bodyY),
                    dstSize = IntSize(bodyTargetW.roundToInt().coerceAtLeast(1), bodyTargetH.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.None
                )
            }
        }
    }
}

@Composable
fun AssetSpecCard(
    slot: CustomAssetSlot,
    onPickFile: () -> Unit,
    buttonText: String,
    buttonTestTag: String,
    modifier: Modifier = Modifier
) {
    PixelPanel(
        modifier = modifier.fillMaxWidth(),
        containerColor = Color(0xFF1A1F2E),
        borderColor = Color.Black,
        shadowOffset = 3.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${slot.title} · 上传规格要求",
                color = BatGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "• 文件格式：${slot.formatRule}", color = InkPrimary, fontSize = 12.sp)
            Text(text = "• 尺寸要求：${slot.sizeRule}", color = InkPrimary, fontSize = 12.sp)
            Text(text = "• 比例要求：${slot.ratioRule}", color = InkPrimary, fontSize = 12.sp)
            slot.notes.forEach { note ->
                Text(text = "• $note", color = InkSecondary, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            PixelArcadeButton(
                text = buttonText,
                backgroundColor = BatGold,
                contentColor = GothamMidnight,
                lipColor = Color(0xFFA8760A),
                height = 46.dp,
                onClick = onPickFile,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(buttonTestTag)
            )
        }
    }
}

@Composable
fun ImageValidationPreviewDialog(
    slot: CustomAssetSlot,
    result: ImageValidationResult,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GothamSurface,
        title = {
            Text(
                text = when (result) {
                    is ImageValidationResult.Invalid -> "素材校验未通过"
                    else -> "预览并确认替换 · ${slot.title}"
                },
                color = if (result is ImageValidationResult.Invalid) VigilanteCrimson else BatGold,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (result) {
                    is ImageValidationResult.ValidPng -> {
                        Box(
                            modifier = Modifier
                                .size(150.dp)
                                .background(GothamMidnight, RoundedCornerShape(8.dp))
                                .border(1.dp, GothamBorder, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PixelSquareBitmap(bitmap = result.bitmap, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "实际尺寸：${result.width} × ${result.height} px  |  比例：${result.ratioText}",
                            color = InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        result.warningMessage?.let { warn ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFF3A280A),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BatGold)
                            ) {
                                Text(
                                    text = warn,
                                    color = BatGold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                    is ImageValidationResult.ValidGif -> {
                        Box(
                            modifier = Modifier
                                .size(150.dp)
                                .background(GothamMidnight, RoundedCornerShape(8.dp))
                                .border(1.dp, GothamBorder, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedGifCanvas(decodedGif = result.decoded, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "实际尺寸：${result.width} × ${result.height} px  |  比例：${result.ratioText}",
                            color = InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "共 ${result.decoded.frames.size} 帧动画 · 单轮时长 ${result.decoded.totalDurationMs} ms",
                            color = InkSecondary,
                            fontSize = 12.sp
                        )
                    }
                    is ImageValidationResult.Invalid -> {
                        if (result.actualWidth != null && result.actualHeight != null) {
                            Text(
                                text = "检测到实际尺寸：${result.actualWidth} × ${result.actualHeight} px（比例 ${result.actualRatio ?: "未知"}）",
                                color = InkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Text(
                            text = result.errorMessage,
                            color = Color(0xFFFF8A8E),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "调整建议：${result.suggestion}",
                            color = InkSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "您之前已保存的自定义素材不会被清除。",
                            color = BatGold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (result !is ImageValidationResult.Invalid) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.testTag("confirm_upload_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BatGold, contentColor = GothamMidnight)
                ) {
                    Text("确认替换", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = BatGold, contentColor = GothamMidnight)
                ) {
                    Text("知道了", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (result !is ImageValidationResult.Invalid) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, GothamBorder)
                ) {
                    Text("取消", color = InkPrimary)
                }
            }
        }
    )
}

@Composable
fun AudioValidationPreviewDialog(
    result: AudioValidationResult,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmTitle: String = "确认更换音频"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GothamSurface,
        title = {
            Text(
                text = if (result is AudioValidationResult.Valid) confirmTitle else "音频校验未通过",
                color = if (result is AudioValidationResult.Valid) BatGold else VigilanteCrimson,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                when (result) {
                    is AudioValidationResult.Valid -> {
                        val totalSec = result.durationMs / 1000f
                        val durFormatted = if (totalSec < 10f) {
                            String.format("%.1f 秒", totalSec)
                        } else {
                            val secInt = (result.durationMs / 1000)
                            String.format("%d分%02d秒", secInt / 60, secInt % 60)
                        }
                        Text("文件名：${result.fileName}", color = InkPrimary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("格式：${result.extension.uppercase()}  ·  时长：$durFormatted", color = BatGold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("确认后将立即切换并保存。", color = InkSecondary, fontSize = 12.sp)
                    }
                    is AudioValidationResult.Invalid -> {
                        Text(result.errorMessage, color = Color(0xFFFF8A8E), fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("调整建议：${result.suggestion}", color = InkSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("原有音频设置保持不变。", color = BatGold, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (result is AudioValidationResult.Valid) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.testTag("confirm_audio_upload_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BatGold, contentColor = GothamMidnight)
                ) {
                    Text("确认使用", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = BatGold, contentColor = GothamMidnight)
                ) {
                    Text("知道了", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (result is AudioValidationResult.Valid) {
                OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, GothamBorder)) {
                    Text("取消", color = InkPrimary)
                }
            }
        }
    )
}
