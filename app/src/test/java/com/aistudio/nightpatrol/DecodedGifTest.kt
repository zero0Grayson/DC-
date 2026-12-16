package com.aistudio.nightpatrol

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.aistudio.nightpatrol.media.DecodedGif
import com.aistudio.nightpatrol.media.GifFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DecodedGifTest {
    // Lazy, because Robolectric cannot create bitmaps while the test instance is built.
    private val first: GifFrame by lazy { frame(100) }
    private val second: GifFrame by lazy { frame(200) }
    private val third: GifFrame by lazy { frame(300) }
    private val gif: DecodedGif by lazy {
        DecodedGif(SIZE, SIZE, listOf(first, second, third), TOTAL_DURATION_MS)
    }

    @Test
    fun `total duration is the sum of the frame delays`() {
        assertEquals(TOTAL_DURATION_MS, gif.totalDurationMs)
        assertEquals(100, first.delayMs)
        assertEquals(200, second.delayMs)
        assertEquals(300, third.delayMs)
    }

    @Test
    fun `frame boundaries follow the cumulative frame delays`() {
        assertSame(first, gif.frameAtElapsedMs(0))
        assertSame(first, gif.frameAtElapsedMs(99))
        assertSame(second, gif.frameAtElapsedMs(100))
        assertSame(second, gif.frameAtElapsedMs(299))
        assertSame(third, gif.frameAtElapsedMs(300))
        assertSame(third, gif.frameAtElapsedMs(599))
    }

    @Test
    fun `elapsed time past one loop wraps around to the start`() {
        assertSame(first, gif.frameAtElapsedMs(TOTAL_DURATION_MS.toLong()))
        assertSame(second, gif.frameAtElapsedMs(700))
        assertSame(third, gif.frameAtElapsedMs(1_199))
        assertSame(first, gif.frameAtElapsedMs(TOTAL_DURATION_MS * 1_000L))
    }

    @Test
    fun `a negative elapsed time resolves to the first frame`() {
        assertSame(first, gif.frameAtElapsedMs(-1))
        assertSame(first, gif.frameAtElapsedMs(-TOTAL_DURATION_MS * 3L))
    }

    @Test
    fun `a non positive total duration resolves to the first frame`() {
        val instant = DecodedGif(SIZE, SIZE, listOf(first, second, third), 0)

        assertSame(first, instant.frameAtElapsedMs(250))
    }

    @Test
    fun `an empty frame list is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            DecodedGif(SIZE, SIZE, emptyList(), 0)
        }
    }

    private fun frame(delayMs: Int): GifFrame {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        return GifFrame(bitmap.asImageBitmap(), delayMs)
    }

    private companion object {
        const val SIZE = 2
        const val TOTAL_DURATION_MS = 600
    }
}
