package com.aistudio.nightpatrol.media

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/**
 * Decodes and caches the pixel-art bitmaps used by the game.
 *
 * Every decode keeps the source pixel grid intact (`inScaled = false`) because each draw call
 * renders into an explicit destination size and relies on `FilterQuality.None`. Callers that only
 * show a small preview pass the target size in pixels: the loader then picks the largest
 * power-of-two `inSampleSize` that still covers that size, so a 2160 x 1920 backdrop is never
 * decoded at full resolution just to fill a thumbnail.
 *
 * Decoded images are kept in a process-wide LRU cache, so moving between the menus, the skin
 * picker and the game stage decodes each asset once.
 */
object BitmapLoader {
    private const val BYTES_PER_PIXEL = 4
    private const val MAX_CACHE_BYTES = 32L * 1024 * 1024
    private const val MIN_CACHE_BYTES = 4L * 1024 * 1024
    private const val GIF_CACHE_BYTES = 12 * 1024 * 1024
    private const val HEX_RADIX = 16

    /** An eighth of the heap ceiling, bounded so one session cannot hoard every backdrop. */
    private val imageCache =
        object : LruCache<String, ImageBitmap>(imageCacheBudgetBytes()) {
            override fun sizeOf(
                key: String,
                value: ImageBitmap,
            ): Int = value.width * value.height * BYTES_PER_PIXEL
        }

    /** Decoded GIFs are heavy (every frame is a full bitmap), so the cache is bounded by bytes. */
    private val gifCache =
        object : LruCache<String, DecodedGif>(GIF_CACHE_BYTES) {
            override fun sizeOf(
                key: String,
                value: DecodedGif,
            ): Int = value.frames.size * value.width * value.height * BYTES_PER_PIXEL
        }

    /**
     * Loads a bundled drawable, downsampled no further than it takes to cover
     * [reqWidthPx] x [reqHeightPx]. Omit the request to get the source resolution.
     *
     * Fails loudly: every caller passes a resource it ships itself.
     */
    fun loadDrawable(
        resources: Resources,
        @DrawableRes resId: Int,
        reqWidthPx: Int = 0,
        reqHeightPx: Int = 0,
    ): ImageBitmap {
        val (srcWidth, srcHeight) = resourceBounds(resources, resId)
        val sample = inSampleSizeFor(srcWidth, srcHeight, reqWidthPx, reqHeightPx)
        val key = "res:$resId:$sample"
        imageCache.get(key)?.let { return it }
        val bitmap =
            checkNotNull(decodeResource(resources, resId, sample)) {
                "Drawable resource 0x${resId.toString(HEX_RADIX)} could not be decoded"
            }
        return cache(key, bitmap.asImageBitmap())
    }

    /**
     * Loads a user-uploaded PNG, downsampled no further than it takes to cover
     * [reqWidthPx] x [reqHeightPx]. Returns `null` when the file is missing or unreadable.
     */
    fun loadPngFile(
        path: String?,
        reqWidthPx: Int = 0,
        reqHeightPx: Int = 0,
    ): ImageBitmap? {
        val file = existingFile(path) ?: return null
        val (srcWidth, srcHeight) = fileBounds(file)
        val sample = inSampleSizeFor(srcWidth, srcHeight, reqWidthPx, reqHeightPx)
        // Size and timestamp are part of the key so a re-uploaded file is decoded again.
        val key = "png:${file.absolutePath}:${file.length()}:${file.lastModified()}:$sample"
        imageCache.get(key)?.let { return it }
        val bitmap =
            runCatching {
                BitmapFactory.decodeFile(file.absolutePath, decodeOptions(sample))
            }.getOrNull() ?: return null
        return cache(key, bitmap.asImageBitmap())
    }

    /** Loads a user-uploaded GIF. Returns `null` when the file is missing or not a valid GIF. */
    fun loadGifFile(path: String?): DecodedGif? {
        val file = existingFile(path) ?: return null
        val key = "gif:${file.absolutePath}:${file.length()}:${file.lastModified()}"
        gifCache.get(key)?.let { return it }
        val gif =
            runCatching { GifDecoder.decode(file.readBytes()) }.getOrNull() ?: return null
        gifCache.put(key, gif)
        return gif
    }

    /**
     * Returns a copy of [source] mirrored on its horizontal axis. Used for the pipe cap that hangs
     * down from the top of the stage.
     */
    fun flipVertical(source: ImageBitmap): ImageBitmap =
        flipVertical(source.asAndroidBitmap()).asImageBitmap()

    private fun flipVertical(source: Bitmap): Bitmap {
        val matrix = Matrix().apply { postScale(1f, -1f) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, false)
    }

    private fun existingFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        return file.takeIf { it.isFile }
    }

    private fun cache(
        key: String,
        image: ImageBitmap,
    ): ImageBitmap {
        imageCache.put(key, image)
        return image
    }

    /**
     * Largest power-of-two sample size that still decodes to at least
     * [reqWidthPx] x [reqHeightPx]. An empty request keeps the source resolution.
     */
    private fun inSampleSizeFor(
        srcWidth: Int,
        srcHeight: Int,
        reqWidthPx: Int,
        reqHeightPx: Int,
    ): Int {
        if (srcWidth <= 0 || srcHeight <= 0) return 1
        if (reqWidthPx <= 0 || reqHeightPx <= 0) return 1
        var sample = 1
        while (srcWidth / (sample * 2) >= reqWidthPx &&
            srcHeight / (sample * 2) >= reqHeightPx
        ) {
            sample *= 2
        }
        return sample
    }

    private fun boundsOptions(): BitmapFactory.Options =
        BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }

    private fun decodeOptions(sampleSize: Int): BitmapFactory.Options =
        BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = sampleSize
        }

    private fun resourceBounds(
        resources: Resources,
        @DrawableRes resId: Int,
    ): Pair<Int, Int> {
        val options = boundsOptions()
        BitmapFactory.decodeResource(resources, resId, options)
        return options.outWidth to options.outHeight
    }

    private fun fileBounds(file: File): Pair<Int, Int> {
        val options = boundsOptions()
        BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth to options.outHeight
    }

    private fun decodeResource(
        resources: Resources,
        @DrawableRes resId: Int,
        sampleSize: Int,
    ): Bitmap? = BitmapFactory.decodeResource(resources, resId, decodeOptions(sampleSize))

    private fun imageCacheBudgetBytes(): Int =
        (Runtime.getRuntime().maxMemory() / 8)
            .coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES)
            .toInt()
}
