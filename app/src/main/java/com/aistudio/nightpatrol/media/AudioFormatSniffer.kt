package com.aistudio.nightpatrol.media

/** Audio containers the game can decode, identified from the file contents. */
enum class AudioFormat(
    /** Extension the decoded file is stored under, matching what its bytes really are. */
    val extension: String,
    /** Short label for the confirmation dialog, such as `WAV`. */
    val label: String,
) {
    MP3("mp3", "MP3"),
    WAV("wav", "WAV"),
    OGG("ogg", "OGG"),
}

/** What the file signature says about a picked audio file. */
sealed interface AudioSniffResult {
    /** The container is one the game can decode. */
    data class Supported(
        val format: AudioFormat,
    ) : AudioSniffResult

    /** The container is recognized by its signature but cannot be decoded, for example FLAC. */
    data class Unsupported(
        val label: String,
    ) : AudioSniffResult

    /** The header matches nothing we know, so the file is not audio we can handle. */
    data object Unknown : AudioSniffResult
}

/**
 * Identifies an audio file from its magic bytes.
 *
 * Only the contents count. A `.mp3` that really holds a WAV stream is imported as WAV, and a clip
 * with no extension at all still works. Deciding by name is what produces the confusing
 * "decode failed" errors users hit with renamed files, because the decoder is handed a container it
 * cannot parse under the name the file claims.
 */
object AudioFormatSniffer {
    fun sniff(bytes: ByteArray): AudioSniffResult {
        supportedFormat(bytes)?.let { return AudioSniffResult.Supported(it) }
        unsupportedLabel(bytes)?.let { return AudioSniffResult.Unsupported(it) }
        return AudioSniffResult.Unknown
    }

    /**
     * True when the file name claims a different format than the contents, for example
     * `theme.mp3` holding a WAV stream. A name without an extension is not a contradiction.
     */
    fun contradicts(
        displayName: String,
        format: AudioFormat,
    ): Boolean {
        val claimed = displayName.substringAfterLast('.', "").lowercase()
        return claimed.isNotEmpty() && claimed != format.extension
    }

    private fun supportedFormat(bytes: ByteArray): AudioFormat? =
        when {
            isWave(bytes) -> AudioFormat.WAV
            bytes.hasAscii(0, "OggS") -> AudioFormat.OGG
            bytes.hasAscii(0, ID3_TAG) || hasMpegFrameHeader(bytes) -> AudioFormat.MP3
            else -> null
        }

    private fun unsupportedLabel(bytes: ByteArray): String? =
        when {
            bytes.hasAscii(0, "fLaC") -> "FLAC"
            bytes.hasAscii(4, "ftyp") -> "M4A / MP4"
            isAdtsFrame(bytes) -> "AAC"
            bytes.hasAscii(0, "#!AMR") -> "AMR"
            bytes.hasAscii(0, "FORM") && bytes.hasAscii(8, "AIFF") -> "AIFF"
            bytes.hasAscii(0, "MThd") -> "MIDI"
            bytes.hasPrefix(ASF_SIGNATURE) -> "WMA"
            else -> null
        }

    /** `RIFF....WAVE` - the chunk at offset 8 is what separates WAV from other RIFF containers. */
    private fun isWave(bytes: ByteArray): Boolean =
        bytes.hasAscii(0, "RIFF") && bytes.hasAscii(8, "WAVE")

    /**
     * ADTS (raw AAC) frames share the 0xFFF sync word with MPEG audio but always leave the layer
     * bits at zero, a combination MPEG audio reserves.
     */
    private fun isAdtsFrame(bytes: ByteArray): Boolean {
        if (bytes.size < 2) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        return b0 == 0xFF && (b1 and 0xF6) == 0xF0
    }

    /**
     * A bare MPEG audio frame, which is how an MP3 without an ID3 tag starts. Checking the version,
     * layer, bit rate and sample rate fields keeps arbitrary bytes that merely begin with 0xFF from
     * being accepted as MP3.
     */
    private fun hasMpegFrameHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 != 0xFF || (b1 and 0xE0) != 0xE0) return false
        val version = (b1 shr 3) and 0x03
        val layer = (b1 shr 1) and 0x03
        if (version == RESERVED_VERSION || layer == RESERVED_LAYER) return false
        val b2 = bytes[2].toInt() and 0xFF
        val bitrateIndex = (b2 shr 4) and 0x0F
        val sampleRateIndex = (b2 shr 2) and 0x03
        return bitrateIndex != INVALID_BITRATE && sampleRateIndex != INVALID_SAMPLE_RATE
    }

    private const val ID3_TAG = "ID3"
    private const val RESERVED_VERSION = 1
    private const val RESERVED_LAYER = 0
    private const val INVALID_BITRATE = 0x0F
    private const val INVALID_SAMPLE_RATE = 0x03

    /** ASF/WMA header GUID. */
    private val ASF_SIGNATURE =
        byteArrayOf(
            0x30,
            0x26,
            0xB2.toByte(),
            0x75,
            0x8E.toByte(),
            0x66,
            0xCF.toByte(),
            0x11,
        )
}
