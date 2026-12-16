package com.aistudio.nightpatrol

import com.aistudio.nightpatrol.media.AssetValidator
import org.junit.Assert.assertEquals
import org.junit.Test

class AssetValidatorRatioTest {
    @Test
    fun `a square image formats as one to one`() {
        assertEquals("1:1", AssetValidator.formatRatio(256, 256))
    }

    @Test
    fun `background dimensions are reduced by the greatest common divisor`() {
        assertEquals("9:8", AssetValidator.formatRatio(2160, 1920))
    }

    @Test
    fun `a tall image keeps width first and stays reduced`() {
        assertEquals("1:2", AssetValidator.formatRatio(128, 256))
    }

    @Test
    fun `non positive dimensions have no ratio`() {
        assertEquals("", AssetValidator.formatRatio(0, 100))
        assertEquals("", AssetValidator.formatRatio(100, -1))
        assertEquals("", AssetValidator.formatRatio(0, 0))
    }
}
