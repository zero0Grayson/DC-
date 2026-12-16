package com.aistudio.nightpatrol

import com.aistudio.nightpatrol.media.AudioFormat
import com.aistudio.nightpatrol.media.AudioFormatSniffer
import com.aistudio.nightpatrol.media.AudioSniffResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Audio containers are identified from their signature only. Pickers hand back renamed files all
 * the time, so trusting a `.mp3` suffix is what used to mislabel a WAV clip and then fail to decode
 * it under the wrong container.
 */
class AudioFormatSnifferTest {
    @Test
    fun `a wave file is recognised from its riff header`() {
        assertSniffed(AudioSniffResult.Supported(AudioFormat.WAV), wavHeader())
    }

    @Test
    fun `an ogg file is recognised from its capture pattern`() {
        assertSniffed(AudioSniffResult.Supported(AudioFormat.OGG), padded("OggS"))
    }

    @Test
    fun `an mp3 with an id3 tag is recognised`() {
        assertSniffed(AudioSniffResult.Supported(AudioFormat.MP3), padded("ID3"))
    }

    @Test
    fun `a bare mpeg frame without an id3 tag is recognised as mp3`() {
        val frame = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00)

        assertSniffed(AudioSniffResult.Supported(AudioFormat.MP3), frame)
    }

    @Test
    fun `bytes that merely start with ff are not mistaken for mp3`() {
        val allOnes = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())

        assertSniffed(AudioSniffResult.Unknown, allOnes)
    }

    @Test
    fun `a raw aac frame is reported as unsupported instead of mp3`() {
        val adtsFrame = byteArrayOf(0xFF.toByte(), 0xF1.toByte(), 0x50, 0x80.toByte())

        assertSniffed(AudioSniffResult.Unsupported("AAC"), adtsFrame)
    }

    @Test
    fun `known containers we cannot decode are named in the result`() {
        assertSniffed(AudioSniffResult.Unsupported("FLAC"), padded("fLaC"))
        assertSniffed(AudioSniffResult.Unsupported("AMR"), padded("#!AMR"))
        assertSniffed(AudioSniffResult.Unsupported("MIDI"), padded("MThd"))
        assertSniffed(AudioSniffResult.Unsupported("M4A / MP4"), ftypBox())
    }

    @Test
    fun `an image picked into an audio slot is not audio at all`() {
        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

        assertSniffed(AudioSniffResult.Unknown, jpegHeader)
        assertSniffed(AudioSniffResult.Unknown, padded("hello there"))
        assertSniffed(AudioSniffResult.Unknown, ByteArray(0))
    }

    @Test
    fun `a renamed file contradicts the container the bytes actually hold`() {
        assertTrue(AudioFormatSniffer.contradicts("theme.mp3", AudioFormat.WAV))
        assertTrue(AudioFormatSniffer.contradicts("theme.ogg", AudioFormat.WAV))
    }

    @Test
    fun `a matching or missing extension is not a contradiction`() {
        assertFalse(AudioFormatSniffer.contradicts("theme.wav", AudioFormat.WAV))
        assertFalse(AudioFormatSniffer.contradicts("THEME.WAV", AudioFormat.WAV))
        assertFalse(AudioFormatSniffer.contradicts("theme", AudioFormat.MP3))
        assertFalse(AudioFormatSniffer.contradicts("theme.", AudioFormat.MP3))
    }

    private fun assertSniffed(
        expected: AudioSniffResult,
        bytes: ByteArray,
    ) {
        assertEquals(expected, AudioFormatSniffer.sniff(bytes))
    }

    private fun wavHeader(): ByteArray {
        val header = ByteArray(12)
        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(header, 0)
        "WAVE".toByteArray(Charsets.US_ASCII).copyInto(header, 8)
        return header
    }

    /** Signature followed by zero padding, standing in for the rest of the file. */
    private fun padded(
        signature: String,
        size: Int = 32,
    ): ByteArray = ByteArray(size).also { signature.toByteArray(Charsets.US_ASCII).copyInto(it, 0) }

    private fun ftypBox(): ByteArray {
        val header = ByteArray(4)
        header[3] = 0x18
        return header +
            "ftyp".toByteArray(Charsets.US_ASCII) +
            "M4A ".toByteArray(Charsets.US_ASCII)
    }
}
