package com.aistudio.nightpatrol.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Re-encodes whatever the system pickers hand back into the exact PNG geometry a slot expects.
 *
 * Picking from the gallery almost never yields a usable sprite: it is a JPEG photo of a few
 * thousand pixels, a WEBP sticker, or a PNG exported at the wrong canvas size. Every slot
 * ultimately wants a PNG with a fixed pixel size, so the import pipeline scales the source until it
 * *covers* the target box, centre-crops the overflow and re-encodes it as PNG. Cropping instead of
 * stretching keeps an imported sprite undistorted, and centring means the subject stays in frame.
 */
object ImageNormalizer {
    /** Pixel dimensions and container format of an encoded image, read without decoding pixels. */
    data class Source(
        val width: Int,
        val height: Int,
        val mimeType: String,
    ) {
        /** Short label such as `JPG` for the confirmation dialog. */
        val formatLabel: String
            get() =
                when (val subtype = mimeType.substringAfter('/', "")) {
                    "jpeg" -> "JPG"
                    "heic", "heif" -> "HEIC"
                    "" -> "IMG"
                    else -> subtype.uppercase()
                }
    }

    /** A normalised PNG together with the source it was derived from. */
    class Converted(
        val bytes: ByteArray,
        /** The freshly drawn target image. The caller owns it and must not recycle it while shown. */
        val bitmap: Bitmap,
        val width: Int,
        val height: Int,
        val source: Source,
        /** False for camera formats like JPEG, which can never carry transparency. */
        val sourceHasAlpha: Boolean,
    )

    /**
     * Container format read from the file signature. Deciding this ourselves instead of trusting the
     * decoder keeps the confirmation dialog's label accurate and stops a picked PDF, video or other
     * non-image file from ever reaching the decoder.
     */
    fun sniffMimeType(bytes: ByteArray): String? =
        when {
            bytes.hasPrefix(PNG_SIGNATURE) -> MIME_PNG

            bytes.hasPrefix(GIF87A) || bytes.hasPrefix(GIF89A) -> MIME_GIF

            bytes.hasPrefix(JPEG_SIGNATURE) -> "image/jpeg"

            bytes.hasPrefix(
                RIFF_SIGNATURE,
            ) && bytes.hasAscii(WEBP_BRAND_OFFSET, "WEBP") -> "image/webp"

            bytes.hasPrefix(BMP_SIGNATURE) -> "image/bmp"

            bytes.hasAscii(FTYP_OFFSET, "ftyp") -> "image/heic"

            else -> null
        }

    /** Reads the pixel size of a supported image without decoding it. */
    fun readSource(bytes: ByteArray): Source? {
        val mimeType = sniffMimeType(bytes) ?: return null
        return runCatching {
            val options =
                BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                null
            } else {
                Source(options.outWidth, options.outHeight, mimeType)
            }
        }.getOrNull()
    }

    /**
     * Scales [bytes] to cover [targetWidth] x [targetHeight], centre-crops the overflow and returns
     * the re-encoded PNG. Returns `null` when the device cannot decode the source (for example HEIC
     * before Android 9).
     */
    fun toPng(
        bytes: ByteArray,
        targetWidth: Int,
        targetHeight: Int,
    ): Converted? {
        if (targetWidth <= 0 || targetHeight <= 0) return null
        val source = readSource(bytes) ?: return null
        val options =
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize(source, targetWidth, targetHeight)
            }
        val decoded =
            runCatching {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            }.getOrNull() ?: return null
        return try {
            val target = drawCover(decoded, targetWidth, targetHeight)
            val out = ByteArrayOutputStream()
            if (!target.compress(Bitmap.CompressFormat.PNG, PNG_COMPRESSION_QUALITY, out)) {
                target.recycle()
                return null
            }
            Converted(
                bytes = out.toByteArray(),
                bitmap = target,
                width = targetWidth,
                height = targetHeight,
                source = source,
                sourceHasAlpha = decoded.hasAlpha(),
            )
        } finally {
            decoded.recycle()
        }
    }

    private fun drawCover(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap {
        val target = createBitmap(targetWidth, targetHeight)
        val scale =
            max(
                targetWidth.toFloat() / source.width.toFloat(),
                targetHeight.toFloat() / source.height.toFloat(),
            )
        val matrix =
            Matrix().apply {
                postScale(scale, scale)
                postTranslate(
                    (targetWidth - source.width * scale) / 2f,
                    (targetHeight - source.height * scale) / 2f,
                )
            }
        val paint =
            Paint().apply {
                // Enlarging keeps hard pixel edges so sprite art stays crisp; only shrinking is
                // filtered, where nearest-neighbour sampling would alias.
                isAntiAlias = false
                isFilterBitmap = scale < 1f
            }
        Canvas(target).drawBitmap(source, matrix, paint)
        return target
    }

    /**
     * Largest power-of-two downscale that still leaves the decoded image at least as big as the
     * target, so a 12 MP photo never allocates a full-size bitmap on the way to a 256 px sprite.
     */
    private fun sampleSize(
        source: Source,
        targetWidth: Int,
        targetHeight: Int,
    ): Int {
        var sample = 1
        while (source.width / (sample * 2) >= targetWidth &&
            source.height / (sample * 2) >= targetHeight
        ) {
            sample *= 2
        }
        return sample
    }

    const val MIME_PNG = "image/png"
    const val MIME_GIF = "image/gif"

    private const val PNG_COMPRESSION_QUALITY = 100

    private val PNG_SIGNATURE =
        byteArrayOf(
            0x89.toByte(),
            0x50,
            0x4E,
            0x47,
            0x0D,
            0x0A,
            0x1A,
            0x0A,
        )
    private val GIF87A = "GIF87a".toByteArray(Charsets.US_ASCII)
    private val GIF89A = "GIF89a".toByteArray(Charsets.US_ASCII)
    private val JPEG_SIGNATURE = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
    private val RIFF_SIGNATURE = "RIFF".toByteArray(Charsets.US_ASCII)
    private val BMP_SIGNATURE = "BM".toByteArray(Charsets.US_ASCII)
    private const val WEBP_BRAND_OFFSET = 8
    private const val FTYP_OFFSET = 4
}
