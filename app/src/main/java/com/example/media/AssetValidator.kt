package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs

enum class CustomAssetSlot(
    val title: String,
    val formatRule: String,
    val sizeRule: String,
    val ratioRule: String,
    val notes: List<String>
) {
    CHARACTER_PNG(
        title = "自定义静态角色 (PNG)",
        formatRule = "仅支持 PNG 格式（不支持 JPG、JPEG、WEBP 或 GIF）",
        sizeRule = "256 × 256 px",
        ratioRule = "1:1 正方形",
        notes = listOf(
            "推荐使用透明背景 PNG 图片",
            "角色主体应完整居中，避免贴近边缘或被切掉头/身体",
            "不要上传带多余背景、文字或其他角色的图片",
            "游戏中将保持原始比例，不会擅自拉伸或裁切",
            "使用独立静态槽位，不影响 8 个内置角色和动态 GIF 角色"
        )
    ),
    CHARACTER_GIF(
        title = "自定义动态角色 (GIF)",
        formatRule = "仅支持动态 GIF 格式（不支持 PNG、JPG、JPEG、WEBP 或视频）",
        sizeRule = "256 × 256 px（建议 ≤ 5 MB）",
        ratioRule = "1:1 正方形",
        notes = listOf(
            "推荐使用透明背景动态 GIF",
            "动画主体应完整居中，避免贴边或被裁切",
            "必须包含至少 2 帧动画并能正常解码循环播放",
            "严格保留原 GIF 的帧顺序与帧间隔，不擅自加速或删帧",
            "使用独立动态槽位，不影响 8 个内置角色和静态 PNG 角色"
        )
    ),
    PIPE_CAP(
        title = "自定义障碍端头 (PNG)",
        formatRule = "仅支持 PNG 格式",
        sizeRule = "128 × 256 px",
        ratioRule = "1:2 竖向比例",
        notes = listOf(
            "优先使用透明背景，端头宽度必须为 128px 与柱身一致",
            "必须上传单独的障碍端头图片，不能上传完整长柱",
            "上传前请确认朝上端头方向正确（上方障碍将自动垂直翻转）",
            "端头底部需能与柱身顶部准确对齐拼接"
        )
    ),
    PIPE_BODY(
        title = "自定义障碍柱身 (PNG)",
        formatRule = "仅支持 PNG 格式",
        sizeRule = "128 × 128 px",
        ratioRule = "1:1 正方形",
        notes = listOf(
            "优先使用透明背景，柱身宽度必须为 128px 与端头一致",
            "必须上传单独的柱身图片，不能上传完整障碍",
            "柱身图片必须能够上下重复平铺，顶部与底部需无缝衔接",
            "游戏中保持原始像素比例，不会横向拉伸"
        )
    ),
    BACKGROUND_PNG(
        title = "自定义背景图片 (PNG)",
        formatRule = "仅支持 PNG 格式（不支持 JPG、JPEG、WEBP 或 GIF）",
        sizeRule = "推荐 2160 × 1920 px，最低建议 1080 × 960 px（建议 ≤ 10 MB）",
        ratioRule = "9:8 比例",
        notes = listOf(
            "游戏中保持原始比例从右向左持续滚动循环",
            "如需无缝衔接，请确保图片最左与最右边缘能自然接续",
            "不要上传主体紧贴左右边缘的图片",
            "若左右边缘无法自然无缝循环，上传检测将明确提示，不会擅自修改原图"
        )
    ),
    BGM_AUDIO(
        title = "自定义背景音乐",
        formatRule = "支持 MP3、WAV、OGG 格式",
        sizeRule = "音频时长：10 秒至 5 分钟",
        ratioRule = "可正常解码播放",
        notes = listOf(
            "上传后将显示文件名与准确时长，确认后立即切换播放并保存",
            "支持随时恢复默认背景音乐 bgm_main.mp3"
        )
    )
}

sealed class ImageValidationResult {
    data class ValidPng(
        val bytes: ByteArray,
        val bitmap: ImageBitmap,
        val width: Int,
        val height: Int,
        val ratioText: String,
        val warningMessage: String? = null
    ) : ImageValidationResult()

    data class ValidGif(
        val bytes: ByteArray,
        val decoded: DecodedGif,
        val width: Int,
        val height: Int,
        val ratioText: String,
        val warningMessage: String? = null
    ) : ImageValidationResult()

    data class Invalid(
        val actualWidth: Int? = null,
        val actualHeight: Int? = null,
        val actualRatio: String? = null,
        val errorMessage: String,
        val suggestion: String
    ) : ImageValidationResult()
}

sealed class AudioValidationResult {
    data class Valid(
        val bytes: ByteArray,
        val fileName: String,
        val extension: String,
        val durationMs: Long
    ) : AudioValidationResult()

    data class Invalid(
        val errorMessage: String,
        val suggestion: String
    ) : AudioValidationResult()
}

object AssetValidator {

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun validateImage(context: Context, uri: Uri, slot: CustomAssetSlot): ImageValidationResult {
        val bytes = readBytesFromUri(context, uri)
            ?: return ImageValidationResult.Invalid(
                errorMessage = "无法读取所选文件。",
                suggestion = "请重新选择本地存储中的有效图片文件。"
            )

        if (bytes.isEmpty()) {
            return ImageValidationResult.Invalid(
                errorMessage = "所选文件为空文件。",
                suggestion = "请选择完整的图片文件。"
            )
        }

        return when (slot) {
            CustomAssetSlot.CHARACTER_GIF -> validateGifBytes(bytes)
            CustomAssetSlot.CHARACTER_PNG -> validatePngBytes(bytes, expectedW = 256, expectedH = 256, exactMatch = true, checkSeamless = false)
            CustomAssetSlot.PIPE_CAP -> validatePngBytes(bytes, expectedW = 128, expectedH = 256, exactMatch = true, checkSeamless = false)
            CustomAssetSlot.PIPE_BODY -> validatePngBytes(bytes, expectedW = 128, expectedH = 128, exactMatch = true, checkSeamless = false)
            CustomAssetSlot.BACKGROUND_PNG -> validateBackgroundPngBytes(bytes)
            CustomAssetSlot.BGM_AUDIO -> ImageValidationResult.Invalid(
                errorMessage = "当前入口仅支持背景音乐文件。",
                suggestion = "请选择音频文件。"
            )
        }
    }

    private fun isPng(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        for (i in PNG_SIGNATURE.indices) {
            if (bytes[i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun isGif(bytes: ByteArray): Boolean {
        if (bytes.size < 6) return false
        val h = String(bytes, 0, 6, Charsets.US_ASCII)
        return h == "GIF87a" || h == "GIF89a"
    }

    private fun validatePngBytes(
        bytes: ByteArray,
        expectedW: Int,
        expectedH: Int,
        exactMatch: Boolean,
        checkSeamless: Boolean
    ): ImageValidationResult {
        if (!isPng(bytes)) {
            return ImageValidationResult.Invalid(
                errorMessage = "文件格式不符合要求：当前文件不是标准的 PNG 格式。",
                suggestion = "请将图片导出为 .png 格式后再上传（不支持 JPG、JPEG、WEBP 或 GIF）。"
            )
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return ImageValidationResult.Invalid(
                errorMessage = "PNG 图片解码失败，文件可能已损坏。",
                suggestion = "请使用制图工具重新导出标准 PNG 图片。"
            )
        val w = bmp.width
        val h = bmp.height
        val ratioText = formatRatio(w, h)

        if (exactMatch && (w != expectedW || h != expectedH)) {
            bmp.recycle()
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage = "图片尺寸不符合要求：实际尺寸为 ${w} × ${h} px（比例 ${ratioText}），要求必须为 ${expectedW} × ${expectedH} px。",
                suggestion = "请在绘图软件中将画布调整为 ${expectedW} × ${expectedH} px 后重新导出 PNG。"
            )
        }

        val warning = if (checkSeamless) checkHorizontalSeamlessWarning(bmp) else null
        return ImageValidationResult.ValidPng(
            bytes = bytes,
            bitmap = bmp.asImageBitmap(),
            width = w,
            height = h,
            ratioText = ratioText,
            warningMessage = warning
        )
    }

    private fun validateBackgroundPngBytes(bytes: ByteArray): ImageValidationResult {
        if (!isPng(bytes)) {
            return ImageValidationResult.Invalid(
                errorMessage = "文件格式不符合要求：背景仅支持 PNG 格式。",
                suggestion = "请导出为 .png 格式后再上传（不支持 JPG、JPEG、WEBP 或 GIF）。"
            )
        }
        if (bytes.size > 10 * 1024 * 1024) {
            return ImageValidationResult.Invalid(
                errorMessage = "文件体积过大（超过 10 MB 建议上限）。",
                suggestion = "请适度压缩 PNG 体积至 10 MB 以内后重新上传。"
            )
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return ImageValidationResult.Invalid(
                errorMessage = "PNG 背景解码失败，文件可能已损坏。",
                suggestion = "请重新导出标准 PNG 图片。"
            )
        val w = bmp.width
        val h = bmp.height
        val ratioText = formatRatio(w, h)

        if (w < 1080 || h < 960) {
            bmp.recycle()
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage = "图片分辨率低于最低建议尺寸：实际为 ${w} × ${h} px，最低要求为 1080 × 960 px（推荐 2160 × 1920 px）。",
                suggestion = "请提高背景图片分辨率至至少 1080 × 960 px（推荐 2160 × 1920 px，9:8 比例）。"
            )
        }

        val actualAspect = w.toFloat() / h.toFloat()
        val expectedAspect = 9f / 8f // 1.125
        if (abs(actualAspect - expectedAspect) > 0.03f) {
            bmp.recycle()
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage = "图片长宽比例不符合要求：实际为 ${w} × ${h} px（比例 ${ratioText}），要求为 9:8 比例。",
                suggestion = "请调整画布比例为 9:8（推荐 2160 × 1920 px 或 1080 × 960 px）后再上传。"
            )
        }

        val warning = checkHorizontalSeamlessWarning(bmp)
        return ImageValidationResult.ValidPng(
            bytes = bytes,
            bitmap = bmp.asImageBitmap(),
            width = w,
            height = h,
            ratioText = ratioText,
            warningMessage = warning
        )
    }

    private fun validateGifBytes(bytes: ByteArray): ImageValidationResult {
        if (!isGif(bytes)) {
            return ImageValidationResult.Invalid(
                errorMessage = "文件格式不符合要求：当前文件不是有效的 GIF 文件。",
                suggestion = "请上传动态 .gif 文件（不支持 PNG、JPG、WEBP 或视频格式）。"
            )
        }
        if (bytes.size > 5 * 1024 * 1024) {
            return ImageValidationResult.Invalid(
                errorMessage = "GIF 文件体积超过 5 MB 建议上限。",
                suggestion = "请控制动态 GIF 体积在 5 MB 以内后重新上传。"
            )
        }
        val decoded = GifDecoder.decode(bytes)
            ?: return ImageValidationResult.Invalid(
                errorMessage = "GIF 动画解码失败，无法识别有效帧数据。",
                suggestion = "请使用标准 GIF89a 动画重新导出后上传。"
            )

        val w = decoded.width
        val h = decoded.height
        val ratioText = formatRatio(w, h)

        if (w != 256 || h != 256) {
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage = "GIF 尺寸不符合要求：实际为 ${w} × ${h} px（比例 ${ratioText}），要求必须为 256 × 256 px（1:1）。",
                suggestion = "请将动态 GIF 导出尺寸调整为 256 × 256 px 后重新上传。"
            )
        }

        if (decoded.frames.size < 2) {
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage = "检测到该 GIF 仅包含 ${decoded.frames.size} 帧，不是动态 GIF 动画。",
                suggestion = "请上传包含 2 帧及以上动画的动态 GIF 文件；若是静态角色请使用静态 PNG 入口。"
            )
        }

        return ImageValidationResult.ValidGif(
            bytes = bytes,
            decoded = decoded,
            width = w,
            height = h,
            ratioText = ratioText
        )
    }

    private fun checkHorizontalSeamlessWarning(bmp: Bitmap): String? {
        val w = bmp.width
        val h = bmp.height
        if (w < 2 || h < 2) return null
        var diffRows = 0
        val step = maxOf(1, h / 240)
        var sampled = 0
        for (y in 0 until h step step) {
            sampled++
            val left = bmp.getPixel(0, y)
            val right = bmp.getPixel(w - 1, y)
            val dr = abs(Color.red(left) - Color.red(right))
            val dg = abs(Color.green(left) - Color.green(right))
            val db = abs(Color.blue(left) - Color.blue(right))
            if ((dr + dg + db) / 3 > 22) {
                diffRows++
            }
        }
        return if (sampled > 0 && diffRows.toFloat() / sampled > 0.08f) {
            "提示：检测到该背景图左右边缘像素差异较大（约 ${diffRows * 100 / sampled}% 行不连续），滚动循环时可能出现接缝。游戏不会擅自裁切或修改您的原图，如希望完全无缝，建议在绘图工具中处理左右首尾衔接。"
        } else null
    }

    fun validateAudio(context: Context, uri: Uri, isSfx: Boolean = false): AudioValidationResult {
        val bytes = readBytesFromUri(context, uri)
            ?: return AudioValidationResult.Invalid(
                errorMessage = "无法读取所选音频文件。",
                suggestion = "请重新选择有效的 MP3、WAV 或 OGG 音频文件。"
            )
        val displayName = queryFileName(context, uri) ?: if (isSfx) "custom_sfx" else "custom_bgm"
        val ext = detectAudioFormat(bytes, displayName, context.contentResolver.getType(uri))
            ?: return AudioValidationResult.Invalid(
                errorMessage = "音频格式不受支持（当前文件：$displayName）。",
                suggestion = "仅支持 MP3、WAV、OGG 格式，请转换格式后重试。"
            )

        val tempFile = java.io.File.createTempFile("audio_check_", ".$ext", context.cacheDir)
        return try {
            tempFile.writeBytes(bytes)
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(tempFile.absolutePath)
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                val durationMs = durationStr?.toLongOrNull() ?: 0L
                if (hasAudio == null && durationMs <= 0L) {
                    return AudioValidationResult.Invalid(
                        errorMessage = "无法解码该音频文件，可能已损坏或不是有效音频。",
                        suggestion = "请确认文件可正常播放后再上传。"
                    )
                }
                val minMs = if (isSfx) 100L else 10_000L
                val maxMs = if (isSfx) 3_000L else 300_000L
                if (durationMs < minMs || durationMs > maxMs) {
                    val secText = String.format("%.1f", durationMs / 1000f)
                    return AudioValidationResult.Invalid(
                        errorMessage = "音频时长不符合要求（当前约 ${secText} 秒）。",
                        suggestion = if (isSfx) "音效时长必须在 0.1 秒至 3 秒之间。" else "背景音乐时长必须在 10 秒至 5 分钟（300 秒）之间。"
                    )
                }
                AudioValidationResult.Valid(
                    bytes = bytes,
                    fileName = displayName,
                    extension = ext,
                    durationMs = durationMs
                )
            } finally {
                retriever.release()
            }
        } catch (_: Exception) {
            AudioValidationResult.Invalid(
                errorMessage = "音频解析失败，文件可能受损或编码不受设备支持。",
                suggestion = "请重新导出标准 MP3、WAV 或 OGG 文件。"
            )
        } finally {
            tempFile.delete()
        }
    }

    private fun detectAudioFormat(bytes: ByteArray, name: String, mime: String?): String? {
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() && bytes[11] == 'E'.code.toByte()
        ) return "wav"

        if (bytes.size >= 4 &&
            bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() &&
            bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte()
        ) return "ogg"

        if (bytes.size >= 3 &&
            bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()
        ) return "mp3"

        if (bytes.size >= 2 && (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0) {
            return "mp3"
        }

        val lower = name.lowercase()
        return when {
            lower.endsWith(".mp3") || mime == "audio/mpeg" || mime == "audio/mp3" -> "mp3"
            lower.endsWith(".wav") || mime == "audio/wav" || mime == "audio/x-wav" -> "wav"
            lower.endsWith(".ogg") || mime == "audio/ogg" || mime == "application/ogg" -> "ogg"
            else -> null
        }
    }

    private fun readBytesFromUri(context: Context, uri: Uri): ByteArray? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    fun formatRatio(w: Int, h: Int): String {
        if (w <= 0 || h <= 0) return "未知"
        val g = gcd(w, h)
        return "${w / g}:${h / g}"
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = a
        var y = b
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }
}
