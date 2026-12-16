package com.aistudio.nightpatrol.media

/*
 * Shared magic-byte helpers for the asset sniffers.
 *
 * Container formats are decided from these signatures and never from a file name: pickers hand back
 * renamed files all the time (chat apps, cloud drives and download managers all rewrite extensions),
 * and an extension is only ever a hint about what a file was *called*.
 */

/** True when the bytes at [offset] spell [text] in ASCII. */
internal fun ByteArray.hasAscii(
    offset: Int,
    text: String,
): Boolean {
    if (size < offset + text.length) return false
    for (i in text.indices) {
        if (this[offset + i] != text[i].code.toByte()) return false
    }
    return true
}

/** True when the array starts with [prefix]. */
internal fun ByteArray.hasPrefix(prefix: ByteArray): Boolean {
    if (size < prefix.size) return false
    for (i in prefix.indices) {
        if (this[i] != prefix[i]) return false
    }
    return true
}
