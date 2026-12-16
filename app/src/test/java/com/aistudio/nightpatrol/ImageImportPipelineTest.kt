package com.aistudio.nightpatrol

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.aistudio.nightpatrol.media.AssetValidator
import com.aistudio.nightpatrol.media.CustomAssetSlot
import com.aistudio.nightpatrol.media.ImageNormalizer
import com.aistudio.nightpatrol.media.ImageValidationResult
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

/**
 * Covers the import pipeline end to end without a content resolver: whatever the gallery or the file
 * manager hands back has to end up as a PNG of exactly the geometry the slot declares.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageImportPipelineTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `a png that already matches the slot is stored byte for byte`() {
        val source = encoded(256, 256, PNG)

        val result = validate(source, CustomAssetSlot.CHARACTER_PNG)

        assertTrue(result is ImageValidationResult.ValidPng)
        val valid = result as ImageValidationResult.ValidPng
        assertArrayEquals(source, valid.bytes)
        assertEquals(256, valid.width)
        assertEquals(256, valid.height)
        assertEquals("1:1", valid.ratioText)
        assertNull(valid.conversionNote)
    }

    @Test
    fun `a gallery jpeg is cropped and re-encoded into the exact png size`() {
        val source = encoded(800, 600, JPEG)

        val result = validate(source, CustomAssetSlot.CHARACTER_PNG)

        assertTrue(result is ImageValidationResult.ValidPng)
        val valid = result as ImageValidationResult.ValidPng
        assertEquals(256, valid.width)
        assertEquals(256, valid.height)
        assertArrayEquals(PNG_SIGNATURE, valid.bytes.copyOf(PNG_SIGNATURE.size))
        assertNotNull(valid.conversionNote)
    }

    @Test
    fun `the conversion note names the container the bytes really are`() {
        // The image pipeline never reads a file name, so a JPEG that was renamed to hero.png still
        // arrives as JPEG bytes and gets converted under its real format.
        val jpegPayload = encoded(800, 600, JPEG)

        val result = validate(jpegPayload, CustomAssetSlot.CHARACTER_PNG)

        assertTrue(result is ImageValidationResult.ValidPng)
        val valid = result as ImageValidationResult.ValidPng
        assertEquals("image/jpeg", ImageNormalizer.sniffMimeType(jpegPayload))
        assertTrue(valid.conversionNote.orEmpty().contains("JPG"))
    }

    @Test
    fun `image sniffing reports png and jpeg payloads from their signatures`() {
        assertEquals("image/png", ImageNormalizer.sniffMimeType(encoded(8, 8, PNG)))
        assertEquals("image/jpeg", ImageNormalizer.sniffMimeType(encoded(8, 8, JPEG)))
        assertNull(ImageNormalizer.sniffMimeType("not an image".toByteArray()))
    }

    @Test
    fun `a png of the wrong size is refitted instead of rejected`() {
        val source = encoded(300, 300, PNG)

        val result = validate(source, CustomAssetSlot.PIPE_CAP)

        assertTrue(result is ImageValidationResult.ValidPng)
        val valid = result as ImageValidationResult.ValidPng
        assertEquals(128, valid.width)
        assertEquals(256, valid.height)
    }

    @Test
    fun `an oversized photo is cropped onto the nine by eight background canvas`() {
        val source = encoded(4000, 3000, JPEG)

        val result = validate(source, CustomAssetSlot.BACKGROUND_PNG)

        assertTrue(result is ImageValidationResult.ValidPng)
        val valid = result as ImageValidationResult.ValidPng
        assertEquals("9:8", valid.ratioText)
        assertEquals(0, valid.width % 9)
        assertTrue(valid.width in 1080..1620)
        assertEquals(valid.width / 9 * 8, valid.height)
        assertNotNull(valid.conversionNote)
    }

    @Test
    fun `a background smaller than the minimum is upscaled to the minimum canvas`() {
        val source = encoded(400, 300, PNG)

        val result = validate(source, CustomAssetSlot.BACKGROUND_PNG)

        assertTrue(result is ImageValidationResult.ValidPng)
        val valid = result as ImageValidationResult.ValidPng
        assertEquals(1080, valid.width)
        assertEquals(960, valid.height)
    }

    @Test
    fun `an animated gif is rejected in a still image slot`() {
        val result = validate("GIF89a".toByteArray(), CustomAssetSlot.CHARACTER_PNG)

        assertTrue(result is ImageValidationResult.Invalid)
        assertEquals(
            context.getString(R.string.asset_error_gif_in_static_slot_message),
            (result as ImageValidationResult.Invalid).errorMessage,
        )
    }

    @Test
    fun `bytes that are not an image at all are rejected`() {
        val result =
            validate("definitely not a picture".toByteArray(), CustomAssetSlot.BACKGROUND_PNG)

        assertTrue(result is ImageValidationResult.Invalid)
        assertEquals(
            context.getString(R.string.asset_error_image_unsupported_message),
            (result as ImageValidationResult.Invalid).errorMessage,
        )
    }

    @Test
    fun `the normalizer reports what it cropped from`() {
        val source = encoded(400, 200, PNG)

        val converted = ImageNormalizer.toPng(source, 100, 100)

        assertNotNull(converted)
        assertEquals(100, converted!!.width)
        assertEquals(100, converted.height)
        assertEquals(400, converted.source.width)
        assertEquals(200, converted.source.height)
        assertEquals("PNG", converted.source.formatLabel)
    }

    private fun validate(
        bytes: ByteArray,
        slot: CustomAssetSlot,
    ): ImageValidationResult = AssetValidator.validateImageBytes(context, bytes, slot)

    private fun encoded(
        width: Int,
        height: Int,
        format: Bitmap.CompressFormat,
    ): ByteArray {
        val bitmap = createBitmap(width, height)
        Canvas(bitmap).drawColor(Color.RED)
        val out = ByteArrayOutputStream()
        bitmap.compress(format, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    private companion object {
        val PNG = Bitmap.CompressFormat.PNG
        val JPEG = Bitmap.CompressFormat.JPEG
        val PNG_SIGNATURE =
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
    }
}
