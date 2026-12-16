package com.aistudio.nightpatrol.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.get
import com.aistudio.nightpatrol.R
import java.util.Locale
import kotlin.math.abs

enum class CustomAssetSlot(
    @StringRes val titleRes: Int,
    /** Exact pixel size a PNG must have, or `null` when the slot accepts a size range. */
    val expectedPngSize: IntSize? = null,
) {
    CHARACTER_PNG(
        titleRes = R.string.asset_slot_character_png_title,
        expectedPngSize = IntSize(256, 256),
    ),
    CHARACTER_GIF(
        titleRes = R.string.asset_slot_character_gif_title,
    ),
    PIPE_CAP(
        titleRes = R.string.asset_slot_pipe_cap_title,
        expectedPngSize = IntSize(128, 256),
    ),
    PIPE_BODY(
        titleRes = R.string.asset_slot_pipe_body_title,
        expectedPngSize = IntSize(128, 128),
    ),
    BACKGROUND_PNG(
        titleRes = R.string.asset_slot_background_title,
    ),
    BGM_AUDIO(
        titleRes = R.string.asset_slot_bgm_title,
    ),
    ;

    /**
     * MIME filter for the system document picker. The PNG slots also offer JPG/WEBP/HEIC, because
     * the import pipeline converts whatever comes back into the geometry the slot requires.
     */
    val documentMimeTypes: Array<String>
        get() =
            when (this) {
                CHARACTER_GIF -> arrayOf("image/gif")

                BGM_AUDIO -> arrayOf("audio/*")

                CHARACTER_PNG,
                PIPE_CAP,
                PIPE_BODY,
                BACKGROUND_PNG,
                -> arrayOf("image/*")
            }

    /** Only the animated slot relies on the frames of a GIF; every other slot is static art. */
    val requiresAnimation: Boolean
        get() = this == CHARACTER_GIF
}

sealed class ImageValidationResult {
    data class ValidPng(
        val bytes: ByteArray,
        val bitmap: ImageBitmap,
        val width: Int,
        val height: Int,
        val ratioText: String,
        val warningMessage: String? = null,
        /** Set when the pipeline scaled/cropped/re-encoded the picked file to fit the slot. */
        val conversionNote: String? = null,
    ) : ImageValidationResult() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is ValidPng) return false
            return bytes.contentEquals(other.bytes) &&
                bitmap === other.bitmap &&
                width == other.width &&
                height == other.height &&
                ratioText == other.ratioText &&
                warningMessage == other.warningMessage &&
                conversionNote == other.conversionNote
        }

        override fun hashCode(): Int {
            var result = bytes.contentHashCode()
            result = HASH_MULTIPLIER * result + System.identityHashCode(bitmap)
            result = HASH_MULTIPLIER * result + width
            result = HASH_MULTIPLIER * result + height
            result = HASH_MULTIPLIER * result + ratioText.hashCode()
            result = HASH_MULTIPLIER * result + (warningMessage?.hashCode() ?: 0)
            result = HASH_MULTIPLIER * result + (conversionNote?.hashCode() ?: 0)
            return result
        }
    }

    data class ValidGif(
        val bytes: ByteArray,
        val decoded: DecodedGif,
        val width: Int,
        val height: Int,
        val ratioText: String,
        val warningMessage: String? = null,
    ) : ImageValidationResult() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is ValidGif) return false
            return bytes.contentEquals(other.bytes) &&
                decoded === other.decoded &&
                width == other.width &&
                height == other.height &&
                ratioText == other.ratioText &&
                warningMessage == other.warningMessage
        }

        override fun hashCode(): Int {
            var result = bytes.contentHashCode()
            result = HASH_MULTIPLIER * result + System.identityHashCode(decoded)
            result = HASH_MULTIPLIER * result + width
            result = HASH_MULTIPLIER * result + height
            result = HASH_MULTIPLIER * result + ratioText.hashCode()
            result = HASH_MULTIPLIER * result + (warningMessage?.hashCode() ?: 0)
            return result
        }
    }

    data class Invalid(
        val actualWidth: Int? = null,
        val actualHeight: Int? = null,
        val actualRatio: String? = null,
        val errorMessage: String,
        val suggestion: String,
    ) : ImageValidationResult()
}

sealed class AudioValidationResult {
    data class Valid(
        val bytes: ByteArray,
        val fileName: String,
        /** Extension of the container the bytes really are, not the one the file name claimed. */
        val extension: String,
        val durationMs: Long,
        /** Set when the file name contradicted the contents, so the dialog can say so. */
        val formatNote: String? = null,
    ) : AudioValidationResult() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Valid) return false
            return bytes.contentEquals(other.bytes) &&
                fileName == other.fileName &&
                extension == other.extension &&
                durationMs == other.durationMs &&
                formatNote == other.formatNote
        }

        override fun hashCode(): Int {
            var result = bytes.contentHashCode()
            result = HASH_MULTIPLIER * result + fileName.hashCode()
            result = HASH_MULTIPLIER * result + extension.hashCode()
            result = HASH_MULTIPLIER * result + durationMs.hashCode()
            result = HASH_MULTIPLIER * result + (formatNote?.hashCode() ?: 0)
            return result
        }
    }

    data class Invalid(
        val errorMessage: String,
        val suggestion: String,
    ) : AudioValidationResult()
}

private const val HASH_MULTIPLIER = 31

/** Hard ceiling on a custom background, matching the limit documented in the upload hint. */
private const val MAX_BACKGROUND_BYTES = 10 * 1024 * 1024

/** The background canvas is 9:8; the game renders it scrolled, so the ratio cannot drift. */
private const val BACKGROUND_ASPECT_WIDTH = 9
private const val BACKGROUND_ASPECT_HEIGHT = 8
private const val BACKGROUND_ASPECT = 9f / 8f
private const val BACKGROUND_ASPECT_TOLERANCE = 0.03f

/** Anything narrower than this is upscaled rather than stretched onto the canvas. */
private const val MIN_BACKGROUND_WIDTH = 1080
private const val MIN_BACKGROUND_HEIGHT =
    MIN_BACKGROUND_WIDTH / BACKGROUND_ASPECT_WIDTH * BACKGROUND_ASPECT_HEIGHT

/** Wide enough for any phone screen, small enough that the PNG stays well under the size limit. */
private const val MAX_BACKGROUND_WIDTH = 1620

object AssetValidator {
    fun validateImage(
        context: Context,
        uri: Uri,
        slot: CustomAssetSlot,
    ): ImageValidationResult {
        val bytes =
            readBytesFromUri(context, uri)
                ?: return ImageValidationResult.Invalid(
                    errorMessage =
                        context.getString(
                            R.string.asset_error_image_unreadable_short_message,
                        ),
                    suggestion =
                        context.getString(
                            R.string.asset_error_image_unreadable_suggestion,
                        ),
                )

        return validateImageBytes(context, bytes, slot)
    }

    /**
     * Validates already-read image bytes. Split from [validateImage] so the conversion pipeline can
     * be unit tested without a content resolver.
     */
    fun validateImageBytes(
        context: Context,
        bytes: ByteArray,
        slot: CustomAssetSlot,
    ): ImageValidationResult {
        if (bytes.isEmpty()) {
            return ImageValidationResult.Invalid(
                errorMessage = context.getString(R.string.asset_error_empty_file_message),
                suggestion = context.getString(R.string.asset_error_empty_file_suggestion),
            )
        }

        return when (slot) {
            CustomAssetSlot.CHARACTER_GIF -> {
                validateGifBytes(context, bytes)
            }

            CustomAssetSlot.BACKGROUND_PNG -> {
                validateBackgroundImageBytes(context, bytes)
            }

            CustomAssetSlot.CHARACTER_PNG,
            CustomAssetSlot.PIPE_CAP,
            CustomAssetSlot.PIPE_BODY,
            -> {
                validateFixedSizeImageBytes(context, bytes, slot)
            }

            CustomAssetSlot.BGM_AUDIO -> {
                ImageValidationResult.Invalid(
                    errorMessage =
                        context.getString(
                            R.string.asset_error_audio_slot_wrong_type_message,
                        ),
                    suggestion =
                        context.getString(
                            R.string.asset_error_audio_slot_wrong_type_suggestion,
                        ),
                )
            }
        }
    }

    private fun isPng(bytes: ByteArray): Boolean =
        ImageNormalizer.sniffMimeType(bytes) == ImageNormalizer.MIME_PNG

    private fun isGif(bytes: ByteArray): Boolean =
        ImageNormalizer.sniffMimeType(bytes) == ImageNormalizer.MIME_GIF

    /**
     * Accepts any still image and makes it fit the exact size the slot declares. A PNG that is
     * already exact is stored byte for byte, alpha untouched; everything else is scaled to cover the
     * target, centre-cropped and re-encoded as PNG.
     */
    private fun validateFixedSizeImageBytes(
        context: Context,
        bytes: ByteArray,
        slot: CustomAssetSlot,
    ): ImageValidationResult {
        val expectedSize =
            checkNotNull(slot.expectedPngSize) {
                "Slot ${slot.name} does not declare a fixed PNG size"
            }
        if (isGif(bytes)) return animatedGifInStaticSlot(context)
        decodeExactPng(bytes, expectedSize.width, expectedSize.height)?.let { exact ->
            return ImageValidationResult.ValidPng(
                bytes = bytes,
                bitmap = exact.asImageBitmap(),
                width = expectedSize.width,
                height = expectedSize.height,
                ratioText = ratioTextOf(context, expectedSize.width, expectedSize.height),
            )
        }
        val converted =
            ImageNormalizer.toPng(bytes, expectedSize.width, expectedSize.height)
                ?: return unsupportedImage(context)
        return converted.toValidationResult(context)
    }

    /**
     * Accepts any still image and fits it onto the 9:8 background canvas. A PNG that already meets
     * the specification is stored byte for byte; anything else is cropped and resized.
     */
    private fun validateBackgroundImageBytes(
        context: Context,
        bytes: ByteArray,
    ): ImageValidationResult {
        if (isGif(bytes)) return animatedGifInStaticSlot(context)
        if (bytes.size > MAX_BACKGROUND_BYTES) {
            return ImageValidationResult.Invalid(
                errorMessage = context.getString(R.string.asset_error_background_too_large_message),
                suggestion =
                    context.getString(
                        R.string.asset_error_background_too_large_suggestion,
                    ),
            )
        }
        val source = ImageNormalizer.readSource(bytes) ?: return unsupportedImage(context)
        if (isPng(bytes) && meetsBackgroundSpec(source.width, source.height)) {
            // Only now is a full decode worth its memory: the bytes are kept as the artist exported.
            val exact = decodeBitmap(bytes) ?: return unsupportedImage(context)
            return ImageValidationResult.ValidPng(
                bytes = bytes,
                bitmap = exact.asImageBitmap(),
                width = exact.width,
                height = exact.height,
                ratioText = ratioTextOf(context, exact.width, exact.height),
                warningMessage = checkHorizontalSeamlessWarning(context, exact),
            )
        }
        val targetWidth = backgroundTargetWidth(source.width)
        val targetHeight = targetWidth / BACKGROUND_ASPECT_WIDTH * BACKGROUND_ASPECT_HEIGHT
        val converted =
            ImageNormalizer.toPng(bytes, targetWidth, targetHeight)
                ?: return unsupportedImage(context)
        if (converted.bytes.size > MAX_BACKGROUND_BYTES) {
            converted.bitmap.recycle()
            return ImageValidationResult.Invalid(
                errorMessage = context.getString(R.string.asset_error_background_too_large_message),
                suggestion =
                    context.getString(
                        R.string.asset_error_background_too_large_suggestion,
                    ),
            )
        }
        return converted.toValidationResult(
            context = context,
            warningMessage = checkHorizontalSeamlessWarning(context, converted.bitmap),
        )
    }

    private fun meetsBackgroundSpec(
        width: Int,
        height: Int,
    ): Boolean {
        if (width < MIN_BACKGROUND_WIDTH || height < MIN_BACKGROUND_HEIGHT) return false
        val aspect = width.toFloat() / height.toFloat()
        return abs(aspect - BACKGROUND_ASPECT) <= BACKGROUND_ASPECT_TOLERANCE
    }

    /**
     * Keeps the 9:8 ratio exact and never re-encodes below [MIN_BACKGROUND_WIDTH] or above
     * [MAX_BACKGROUND_WIDTH]: a photographic PNG at full camera resolution can blow past the
     * 10 MB ceiling long before it looks any sharper on a phone.
     */
    private fun backgroundTargetWidth(sourceWidth: Int): Int {
        val clamped = sourceWidth.coerceIn(MIN_BACKGROUND_WIDTH, MAX_BACKGROUND_WIDTH)
        return clamped / BACKGROUND_ASPECT_WIDTH * BACKGROUND_ASPECT_WIDTH
    }

    private fun ImageNormalizer.Converted.toValidationResult(
        context: Context,
        warningMessage: String? = null,
    ) = ImageValidationResult.ValidPng(
        bytes = bytes,
        bitmap = bitmap.asImageBitmap(),
        width = width,
        height = height,
        ratioText = ratioTextOf(context, width, height),
        warningMessage = warningMessage ?: missingTransparencyWarning(context),
        conversionNote =
            context.getString(
                R.string.asset_note_auto_fitted,
                source.formatLabel,
                source.width,
                source.height,
                width,
                height,
            ),
    )

    private fun ratioTextOf(
        context: Context,
        width: Int,
        height: Int,
    ): String = formatRatio(width, height).ifEmpty { context.getString(R.string.common_unknown) }

    /** Camera formats can never carry an alpha channel, which the sprite art assumes. */
    private fun ImageNormalizer.Converted.missingTransparencyWarning(context: Context): String? =
        if (sourceHasAlpha) null else context.getString(R.string.asset_note_no_transparency)

    private fun animatedGifInStaticSlot(context: Context) =
        ImageValidationResult.Invalid(
            errorMessage = context.getString(R.string.asset_error_gif_in_static_slot_message),
            suggestion = context.getString(R.string.asset_error_gif_in_static_slot_suggestion),
        )

    private fun unsupportedImage(context: Context) =
        ImageValidationResult.Invalid(
            errorMessage = context.getString(R.string.asset_error_image_unsupported_message),
            suggestion = context.getString(R.string.asset_error_image_unsupported_suggestion),
        )

    private fun decodeBitmap(bytes: ByteArray): Bitmap? =
        runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()

    /**
     * Returns the decoded bitmap only when [bytes] is a PNG that already has the exact size the slot
     * wants. The size comes from the header, so a wrong-sized photo is never decoded at full size
     * just to be thrown away.
     */
    private fun decodeExactPng(
        bytes: ByteArray,
        width: Int,
        height: Int,
    ): Bitmap? {
        if (!isPng(bytes)) return null
        val source = ImageNormalizer.readSource(bytes) ?: return null
        if (source.width != width || source.height != height) return null
        return decodeBitmap(bytes)
    }

    private fun validateGifBytes(
        context: Context,
        bytes: ByteArray,
    ): ImageValidationResult {
        if (!isGif(bytes)) {
            return ImageValidationResult.Invalid(
                errorMessage = context.getString(R.string.asset_error_not_gif_message),
                suggestion = context.getString(R.string.asset_error_not_gif_suggestion),
            )
        }
        if (bytes.size > 5 * 1024 * 1024) {
            return ImageValidationResult.Invalid(
                errorMessage = context.getString(R.string.asset_error_gif_too_large_message),
                suggestion = context.getString(R.string.asset_error_gif_too_large_suggestion),
            )
        }
        val decoded =
            GifDecoder.decode(bytes)
                ?: return ImageValidationResult.Invalid(
                    errorMessage =
                        context.getString(
                            R.string.asset_error_gif_decode_failed_message,
                        ),
                    suggestion =
                        context.getString(
                            R.string.asset_error_gif_decode_failed_suggestion,
                        ),
                )

        val w = decoded.width
        val h = decoded.height
        val ratioText = formatRatio(w, h).ifEmpty { context.getString(R.string.common_unknown) }

        if (w != 256 || h != 256) {
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage =
                    context.getString(
                        R.string.asset_error_gif_wrong_size_message,
                        w,
                        h,
                        ratioText,
                    ),
                suggestion = context.getString(R.string.asset_error_gif_wrong_size_suggestion),
            )
        }

        if (decoded.frames.size < 2) {
            return ImageValidationResult.Invalid(
                actualWidth = w,
                actualHeight = h,
                actualRatio = ratioText,
                errorMessage =
                    context.getString(
                        R.string.asset_error_gif_not_animated_message,
                        decoded.frames.size,
                    ),
                suggestion = context.getString(R.string.asset_error_gif_not_animated_suggestion),
            )
        }

        return ImageValidationResult.ValidGif(
            bytes = bytes,
            decoded = decoded,
            width = w,
            height = h,
            ratioText = ratioText,
        )
    }

    private fun checkHorizontalSeamlessWarning(
        context: Context,
        bmp: Bitmap,
    ): String? {
        val w = bmp.width
        val h = bmp.height
        if (w < 2 || h < 2) return null
        var diffRows = 0
        val step = maxOf(1, h / 240)
        var sampled = 0
        for (y in 0 until h step step) {
            sampled++
            val left = bmp[0, y]
            val right = bmp[w - 1, y]
            val dr = abs(Color.red(left) - Color.red(right))
            val dg = abs(Color.green(left) - Color.green(right))
            val db = abs(Color.blue(left) - Color.blue(right))
            if ((dr + dg + db) / 3 > 22) {
                diffRows++
            }
        }
        return if (sampled > 0 && diffRows.toFloat() / sampled > 0.08f) {
            context.getString(
                R.string.asset_background_seamless_warning,
                diffRows * 100 / sampled,
            )
        } else {
            null
        }
    }

    fun validateAudio(
        context: Context,
        uri: Uri,
        isSfx: Boolean = false,
    ): AudioValidationResult {
        val bytes =
            readBytesFromUri(context, uri)
                ?: return AudioValidationResult.Invalid(
                    errorMessage =
                        context.getString(
                            R.string.asset_error_audio_unreadable_short_message,
                        ),
                    suggestion =
                        context.getString(
                            R.string.asset_error_audio_unreadable_suggestion,
                        ),
                )
        val displayName = queryFileName(context, uri) ?: if (isSfx) "custom_sfx" else "custom_bgm"
        return validateAudioBytes(context, bytes, displayName, isSfx)
    }

    /**
     * Validates already-read audio bytes. Split from [validateAudio] so the container detection can be
     * unit tested without a content resolver.
     *
     * The format comes from the file signature and never from the file name, so a clip that was
     * renamed on the way here (a `.mp3` holding a WAV stream, or a file with no extension at all) is
     * still imported under the container it really is.
     */
    fun validateAudioBytes(
        context: Context,
        bytes: ByteArray,
        displayName: String,
        isSfx: Boolean = false,
    ): AudioValidationResult {
        val format =
            when (val sniffed = AudioFormatSniffer.sniff(bytes)) {
                is AudioSniffResult.Supported -> {
                    sniffed.format
                }

                is AudioSniffResult.Unsupported -> {
                    return AudioValidationResult.Invalid(
                        errorMessage =
                            context.getString(
                                R.string.asset_error_audio_actual_format_message,
                                sniffed.label,
                                displayName,
                            ),
                        suggestion =
                            context.getString(
                                R.string.asset_error_audio_unsupported_format_suggestion,
                            ),
                    )
                }

                AudioSniffResult.Unknown -> {
                    return AudioValidationResult.Invalid(
                        errorMessage =
                            context.getString(
                                R.string.asset_error_audio_unsupported_format_message,
                                displayName,
                            ),
                        suggestion =
                            context.getString(
                                R.string.asset_error_audio_unsupported_format_suggestion,
                            ),
                    )
                }
            }

        val tempFile =
            java.io.File.createTempFile("audio_check_", ".${format.extension}", context.cacheDir)
        return try {
            tempFile.writeBytes(bytes)
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(tempFile.absolutePath)
                val durationStr =
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION,
                    )
                val hasAudio =
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO,
                    )
                val durationMs = durationStr?.toLongOrNull() ?: 0L
                if (hasAudio == null && durationMs <= 0L) {
                    return AudioValidationResult.Invalid(
                        errorMessage =
                            context.getString(
                                R.string.asset_error_audio_decode_failed_message,
                            ),
                        suggestion =
                            context.getString(
                                R.string.asset_error_audio_decode_failed_suggestion,
                            ),
                    )
                }
                val minMs = if (isSfx) 100L else 10_000L
                val maxMs = if (isSfx) 3_000L else 300_000L
                if (durationMs < minMs || durationMs > maxMs) {
                    val secText = String.format(Locale.getDefault(), "%.1f", durationMs / 1000f)
                    return AudioValidationResult.Invalid(
                        errorMessage =
                            context.getString(
                                R.string.asset_error_audio_duration_seconds_message,
                                secText,
                            ),
                        suggestion =
                            if (isSfx) {
                                context.getString(
                                    R.string.asset_error_audio_sfx_duration_suggestion,
                                )
                            } else {
                                context.getString(R.string.asset_error_audio_duration_suggestion)
                            },
                    )
                }
                AudioValidationResult.Valid(
                    bytes = bytes,
                    fileName = displayName,
                    extension = format.extension,
                    durationMs = durationMs,
                    formatNote =
                        if (AudioFormatSniffer.contradicts(displayName, format)) {
                            context.getString(
                                R.string.asset_audio_format_mismatch_note,
                                displayName,
                                format.label,
                            )
                        } else {
                            null
                        },
                )
            } finally {
                retriever.release()
            }
        } catch (_: Exception) {
            AudioValidationResult.Invalid(
                errorMessage = context.getString(R.string.asset_error_audio_parse_failed_message),
                suggestion = context.getString(R.string.asset_error_audio_parse_failed_suggestion),
            )
        } finally {
            tempFile.delete()
        }
    }

    private fun readBytesFromUri(
        context: Context,
        uri: Uri,
    ): ByteArray? =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()

    private fun queryFileName(
        context: Context,
        uri: Uri,
    ): String? =
        runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else {
                        null
                    }
                }
        }.getOrNull()

    /**
     * Reduced width/height ratio such as "1:1". Returns an empty string when the dimensions are
     * unusable, so callers can fall back to their own localized label.
     */
    fun formatRatio(
        w: Int,
        h: Int,
    ): String {
        if (w <= 0 || h <= 0) return ""
        val g = gcd(w, h)
        return "${w / g}:${h / g}"
    }

    private fun gcd(
        a: Int,
        b: Int,
    ): Int {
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
