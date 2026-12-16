package com.aistudio.nightpatrol

import com.aistudio.nightpatrol.media.GifDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GifDecoderTest {
    @Test
    fun `decodes minimal two frame animated gif`() {
        val decoded = GifDecoder.decode(twoFrameGif)

        assertNotNull(decoded)
        assertEquals(2, decoded!!.width)
        assertEquals(2, decoded.height)
        assertEquals(2, decoded.frames.size)
        assertEquals(120, decoded.frames[0].delayMs)
        assertEquals(250, decoded.frames[1].delayMs)
        assertEquals(370, decoded.totalDurationMs)
    }

    @Test
    fun `rejects bytes that are not a gif at all`() {
        assertNull(GifDecoder.decode("definitely not a gif".toByteArray()))
        assertNull(GifDecoder.decode(byteArrayOf('B'.code.toByte(), 'M'.code.toByte(), 0x00)))
    }

    @Test
    fun `rejects empty and truncated input`() {
        assertNull(GifDecoder.decode(ByteArray(0)))
        // Cut off in the middle of the global colour table, before any image block.
        assertNull(GifDecoder.decode(twoFrameGif.copyOfRange(0, TRUNCATED_LENGTH)))
    }

    @Test
    fun `frame lookup follows the frame delays and loops back to the start`() {
        val decoded = GifDecoder.decode(twoFrameGif)!!

        assertEquals(120, decoded.frameAtElapsedMs(0).delayMs)
        assertEquals(120, decoded.frameAtElapsedMs(119).delayMs)
        assertEquals(250, decoded.frameAtElapsedMs(120).delayMs)
        assertEquals(250, decoded.frameAtElapsedMs(369).delayMs)
        assertEquals(120, decoded.frameAtElapsedMs(370).delayMs)
        assertEquals(120, decoded.frameAtElapsedMs(370L * 1_000L).delayMs)
    }

    @Test
    fun `a very large elapsed value stays inside the final frame`() {
        val decoded = GifDecoder.decode(twoFrameGif)!!

        // Long.MAX_VALUE % 370 == 227, which lands inside the 250 ms second frame.
        assertEquals(250, decoded.frameAtElapsedMs(Long.MAX_VALUE).delayMs)
    }

    @Test
    fun `a single frame gif always resolves to that frame`() {
        val decoded = GifDecoder.decode(singleFrameGif)!!

        assertEquals(1, decoded.frames.size)
        assertEquals(120, decoded.frames[0].delayMs)
        assertEquals(120, decoded.totalDurationMs)
        val onlyFrame = decoded.frames[0]
        assertSame(onlyFrame, decoded.frameAtElapsedMs(0))
        assertSame(onlyFrame, decoded.frameAtElapsedMs(120))
        assertSame(onlyFrame, decoded.frameAtElapsedMs(999_999))
    }

    private val twoFrameGif =
        byteArrayOf(
            // Minimal 2x2 2-frame GIF89a with delays 120ms and 250ms
            'G'.code.toByte(),
            'I'.code.toByte(),
            'F'.code.toByte(),
            '8'.code.toByte(),
            '9'.code.toByte(),
            'a'.code.toByte(),
            0x02,
            0x00,
            0x02,
            0x00,
            0x80.toByte(),
            0x00,
            0x00,
            0x00,
            0x00,
            0x00,
            0xFF.toByte(),
            0xFF.toByte(),
            0xFF.toByte(),
            // Frame 1 GCE (delay 12cs = 120ms)
            0x21,
            0xF9.toByte(),
            0x04,
            0x00,
            0x0C,
            0x00,
            0x00,
            0x00,
            // Frame 1 Image
            0x2C,
            0x00,
            0x00,
            0x00,
            0x00,
            0x02,
            0x00,
            0x02,
            0x00,
            0x00,
            0x02,
            0x02,
            0x44,
            0x01,
            0x00,
            // Frame 2 GCE (delay 25cs = 250ms)
            0x21,
            0xF9.toByte(),
            0x04,
            0x00,
            0x19,
            0x00,
            0x00,
            0x00,
            // Frame 2 Image
            0x2C,
            0x00,
            0x00,
            0x00,
            0x00,
            0x02,
            0x00,
            0x02,
            0x00,
            0x00,
            0x02,
            0x02,
            0x4C,
            0x01,
            0x00,
            0x3B,
        )

    /** The first frame of [twoFrameGif] closed off with the GIF trailer byte. */
    private val singleFrameGif: ByteArray =
        twoFrameGif.copyOfRange(0, FIRST_FRAME_END) + byteArrayOf(0x3B)

    private companion object {
        /** Index just past frame 1's image block terminator. */
        const val FIRST_FRAME_END = 42
        const val TRUNCATED_LENGTH = 16
    }
}
