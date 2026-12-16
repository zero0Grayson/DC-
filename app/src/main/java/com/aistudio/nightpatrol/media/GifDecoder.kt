package com.aistudio.nightpatrol.media

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap

data class GifFrame(
    val bitmap: ImageBitmap,
    val delayMs: Int,
)

data class DecodedGif(
    val width: Int,
    val height: Int,
    val frames: List<GifFrame>,
    val totalDurationMs: Int,
) {
    init {
        require(frames.isNotEmpty()) { "A decoded GIF must contain at least one frame" }
    }

    fun frameAtElapsedMs(elapsedMs: Long): GifFrame {
        if (frames.size <= 1 || totalDurationMs <= 0) return frames.first()
        var mod = (elapsedMs % totalDurationMs).toInt()
        for (frame in frames) {
            if (mod < frame.delayMs) return frame
            mod -= frame.delayMs
        }
        return frames.last()
    }
}

/**
 * Pure-Kotlin GIF87a/GIF89a decoder that preserves exact frame order,
 * exact frame delays (delayCs * 10 ms; 0 cs -> 100 ms per GIF spec),
 * transparency, interlacing, and disposal methods across all Android API levels.
 */
object GifDecoder {
    private const val HEADER_GIF87A = "GIF87a"
    private const val HEADER_GIF89A = "GIF89a"
    private const val MAX_DIMENSION = 2048
    private const val MAX_STACK_SIZE = 4096

    private const val DISPOSAL_RESTORE_BACKGROUND = 2
    private const val DISPOSAL_RESTORE_PREVIOUS = 3

    /** The GIF LZW minimum code size is 2..8 bits per spec. */
    private val MIN_CODE_SIZE_RANGE = 2..8

    fun decode(bytes: ByteArray): DecodedGif? = runCatching { decodeInternal(bytes) }.getOrNull()

    private fun decodeInternal(data: ByteArray): DecodedGif? {
        if (data.size < 14) return null
        val header = String(data, 0, 6, Charsets.US_ASCII)
        if (header != HEADER_GIF87A && header != HEADER_GIF89A) return null

        var pos = 6
        val logicalWidth = readU16(data, pos)
        pos += 2
        val logicalHeight = readU16(data, pos)
        pos += 2
        if (logicalWidth <= 0 ||
            logicalHeight <= 0 ||
            logicalWidth > MAX_DIMENSION ||
            logicalHeight > MAX_DIMENSION
        ) {
            return null
        }

        val packed = data[pos].toInt() and 0xFF
        pos++
        val gctFlag = (packed and 0x80) != 0
        val gctSize = 1 shl ((packed and 0x07) + 1)
        pos += 2 // background colour index + pixel aspect ratio

        var gct: IntArray? = null
        if (gctFlag) {
            if (pos + gctSize * 3 > data.size) return null
            gct = readColorTable(data, pos, gctSize)
            pos += gctSize * 3
        }

        val frames = mutableListOf<GifFrame>()
        var canvasPixels = IntArray(logicalWidth * logicalHeight) { Color.TRANSPARENT }
        var previousPixels = IntArray(logicalWidth * logicalHeight) { Color.TRANSPARENT }

        // GCE state
        var disposal = 0
        var transparencyFlag = false
        var transparentIndex = 0
        var delayMs = 100

        while (pos < data.size) {
            val blockId = data[pos].toInt() and 0xFF
            pos++
            when (blockId) {
                0x3B -> {
                    break
                }

                // Trailer
                0x21 -> { // Extension
                    if (pos >= data.size) break
                    val label = data[pos].toInt() and 0xFF
                    pos++
                    if (label == 0xF9) { // Graphic Control Extension
                        // One block-size byte followed by the four byte graphic control block.
                        if (pos + 5 > data.size) break
                        val blockSize = data[pos].toInt() and 0xFF
                        pos++
                        if (blockSize == 4 && pos + 4 <= data.size) {
                            val gcePacked = data[pos].toInt() and 0xFF
                            disposal = (gcePacked and 0x1C) shr 2
                            transparencyFlag = (gcePacked and 0x01) != 0
                            val delayCs = readU16(data, pos + 1)
                            delayMs = if (delayCs <= 0) 100 else delayCs * 10
                            transparentIndex = data[pos + 3].toInt() and 0xFF
                            pos += 4
                        }
                        // Skip remaining sub-blocks
                        pos = skipSubBlocks(data, pos)
                    } else {
                        pos = skipSubBlocks(data, pos)
                    }
                }

                0x2C -> { // Image Descriptor
                    if (pos + 9 > data.size) break
                    val ix = readU16(data, pos)
                    pos += 2
                    val iy = readU16(data, pos)
                    pos += 2
                    val iw = readU16(data, pos)
                    pos += 2
                    val ih = readU16(data, pos)
                    pos += 2
                    val ipacked = data[pos].toInt() and 0xFF
                    pos++
                    val lctFlag = (ipacked and 0x80) != 0
                    val interlace = (ipacked and 0x40) != 0
                    val lctSize = 1 shl ((ipacked and 0x07) + 1)

                    var activeColorTable = gct
                    if (lctFlag) {
                        if (pos + lctSize * 3 > data.size) break
                        activeColorTable = readColorTable(data, pos, lctSize)
                        pos += lctSize * 3
                    }
                    if (activeColorTable == null || pos >= data.size) break

                    val minCodeSize = data[pos].toInt() and 0xFF
                    pos++
                    val (compressed, nextPos) = readSubBlocks(data, pos)
                    pos = nextPos

                    if (iw > 0 && ih > 0) {
                        if (disposal == DISPOSAL_RESTORE_PREVIOUS) {
                            previousPixels = canvasPixels.copyOf()
                        }

                        val colorIndices = decodeLzw(minCodeSize, compressed, iw * ih)
                        drawFramePixels(
                            canvasPixels = canvasPixels,
                            canvasW = logicalWidth,
                            canvasH = logicalHeight,
                            ix = ix,
                            iy = iy,
                            iw = iw,
                            ih = ih,
                            interlace = interlace,
                            indices = colorIndices,
                            colorTable = activeColorTable,
                            transparencyFlag = transparencyFlag,
                            transparentIndex = transparentIndex,
                        )

                        val bmp = createBitmap(logicalWidth, logicalHeight, Bitmap.Config.ARGB_8888)
                        bmp.setPixels(
                            canvasPixels,
                            0,
                            logicalWidth,
                            0,
                            0,
                            logicalWidth,
                            logicalHeight,
                        )
                        frames.add(GifFrame(bmp.asImageBitmap(), delayMs))

                        // Handle disposal for next frame
                        when (disposal) {
                            DISPOSAL_RESTORE_BACKGROUND -> {
                                // Restore to background: the whole frame rectangle becomes transparent.
                                for (row in iy until minOf(iy + ih, logicalHeight)) {
                                    val rowStart = row * logicalWidth
                                    for (col in ix until minOf(ix + iw, logicalWidth)) {
                                        canvasPixels[rowStart + col] = Color.TRANSPARENT
                                    }
                                }
                            }

                            DISPOSAL_RESTORE_PREVIOUS -> {
                                canvasPixels = previousPixels.copyOf()
                            }
                        }
                    }

                    // Reset GCE per GIF spec
                    disposal = 0
                    transparencyFlag = false
                    transparentIndex = 0
                    delayMs = 100
                }

                else -> {
                    break
                }
            }
        }

        if (frames.isEmpty()) return null
        val totalMs = frames.sumOf { it.delayMs }
        return DecodedGif(logicalWidth, logicalHeight, frames, totalMs)
    }

    private fun readU16(
        data: ByteArray,
        pos: Int,
    ): Int = (data[pos].toInt() and 0xFF) or ((data[pos + 1].toInt() and 0xFF) shl 8)

    private fun readColorTable(
        data: ByteArray,
        pos: Int,
        count: Int,
    ): IntArray {
        val table = IntArray(count)
        for (i in 0 until count) {
            val base = pos + i * 3
            val r = data[base].toInt() and 0xFF
            val g = data[base + 1].toInt() and 0xFF
            val b = data[base + 2].toInt() and 0xFF
            table[i] = Color.argb(255, r, g, b)
        }
        return table
    }

    private fun skipSubBlocks(
        data: ByteArray,
        start: Int,
    ): Int {
        var pos = start
        while (pos < data.size) {
            val len = data[pos].toInt() and 0xFF
            pos++
            if (len == 0) break
            pos = minOf(pos + len, data.size)
        }
        return pos
    }

    private fun readSubBlocks(
        data: ByteArray,
        start: Int,
    ): Pair<ByteArray, Int> {
        var pos = start
        val chunks = mutableListOf<ByteArray>()
        var total = 0
        while (pos < data.size) {
            val len = data[pos].toInt() and 0xFF
            pos++
            if (len == 0) break
            val available = minOf(len, data.size - pos)
            if (available > 0) {
                chunks.add(data.copyOfRange(pos, pos + available))
                total += available
                pos += available
            }
        }
        val out = ByteArray(total)
        var offset = 0
        for (c in chunks) {
            System.arraycopy(c, 0, out, offset, c.size)
            offset += c.size
        }
        return out to pos
    }

    private fun decodeLzw(
        minCodeSize: Int,
        data: ByteArray,
        pixelCount: Int,
    ): ByteArray {
        val pixels = ByteArray(pixelCount)
        // The GIF LZW code size is 2..8 bits per spec; anything else is corrupt input.
        if (minCodeSize !in MIN_CODE_SIZE_RANGE) return pixels
        val clearCode = 1 shl minCodeSize
        val endCode = clearCode + 1
        var available = clearCode + 2
        var oldCode = -1
        var codeSize = minCodeSize + 1
        var codeMask = (1 shl codeSize) - 1

        val prefix = IntArray(MAX_STACK_SIZE)
        val suffix = ByteArray(MAX_STACK_SIZE)
        val pixelStack = ByteArray(MAX_STACK_SIZE + 1)

        for (code in 0 until clearCode) {
            prefix[code] = 0
            suffix[code] = code.toByte()
        }

        var datum = 0
        var bits = 0
        var dataIdx = 0
        var top = 0
        var first = 0
        var i = 0

        while (i < pixelCount) {
            if (top == 0) {
                if (bits < codeSize) {
                    if (dataIdx >= data.size) break
                    datum += (data[dataIdx].toInt() and 0xFF) shl bits
                    bits += 8
                    dataIdx++
                    continue
                }
                var code = datum and codeMask
                datum = datum ushr codeSize
                bits -= codeSize

                if (code > available || code == endCode) break
                if (code == clearCode) {
                    codeSize = minCodeSize + 1
                    codeMask = (1 shl codeSize) - 1
                    available = clearCode + 2
                    oldCode = -1
                    continue
                }
                if (oldCode == -1) {
                    pixelStack[top++] = suffix[code]
                    oldCode = code
                    first = code
                    continue
                }
                val inCode = code
                if (code == available) {
                    pixelStack[top++] = first.toByte()
                    code = oldCode
                }
                while (code > clearCode) {
                    pixelStack[top++] = suffix[code]
                    code = prefix[code]
                }
                first = suffix[code].toInt() and 0xFF
                pixelStack[top++] = first.toByte()

                if (available < MAX_STACK_SIZE) {
                    prefix[available] = oldCode
                    suffix[available] = first.toByte()
                    available++
                    if ((available and codeMask) == 0 && available < MAX_STACK_SIZE) {
                        codeSize++
                        codeMask += available
                    }
                }
                oldCode = inCode
            }
            top--
            pixels[i++] = pixelStack[top]
        }
        return pixels
    }

    private fun drawFramePixels(
        canvasPixels: IntArray,
        canvasW: Int,
        canvasH: Int,
        ix: Int,
        iy: Int,
        iw: Int,
        ih: Int,
        interlace: Boolean,
        indices: ByteArray,
        colorTable: IntArray,
        transparencyFlag: Boolean,
        transparentIndex: Int,
    ) {
        var pass = 1
        var inc = 8
        var iline = 0
        for (y in 0 until ih) {
            var line = y
            if (interlace) {
                if (iline >= ih) {
                    pass++
                    when (pass) {
                        2 -> {
                            iline = 4
                        }

                        3 -> {
                            iline = 2
                            inc = 4
                        }

                        4 -> {
                            iline = 1
                            inc = 2
                        }
                    }
                }
                line = iline
                iline += inc
            }
            val destY = iy + line
            if (destY !in 0 until canvasH) continue
            val srcRow = y * iw
            val dstRow = destY * canvasW
            for (x in 0 until iw) {
                val destX = ix + x
                if (destX !in 0 until canvasW) continue
                val colorIdx = indices[srcRow + x].toInt() and 0xFF
                if (transparencyFlag && colorIdx == transparentIndex) continue
                if (colorIdx < colorTable.size) {
                    canvasPixels[dstRow + destX] = colorTable[colorIdx]
                }
            }
        }
    }
}
