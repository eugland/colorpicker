package com.primortex.color.ui.util

import android.graphics.ImageFormat
import android.graphics.Rect
import android.media.Image
import androidx.camera.core.ImageInfo
import androidx.camera.core.ImageProxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.ByteBuffer

/** The live camera reads the color of the center pixel from each YUV frame. */
class SampleCenterArgbUnitTest {

    @Test
    fun gray_givesGray() {
        assertEquals(0xFF808080.toInt(), sampleCenterArgb(uniform(y = 128, u = 128, v = 128)))
    }

    @Test
    fun blackAndWhite() {
        assertEquals(0xFF000000.toInt(), sampleCenterArgb(uniform(y = 0, u = 128, v = 128)))
        assertEquals(0xFFFFFFFF.toInt(), sampleCenterArgb(uniform(y = 255, u = 128, v = 128)))
    }

    @Test
    fun aKnownColor_givesTheExpectedRgb() {
        // Y 81, U 90, V 240 is a strong red (BT.601 full range).
        assertEquals(0xFFEE0E0D.toInt(), sampleCenterArgb(uniform(y = 81, u = 90, v = 240)))
    }

    @Test
    fun valuesOutsideRgb_areClamped() {
        assertEquals(0xFFFF78FF.toInt(), sampleCenterArgb(uniform(y = 255, u = 255, v = 255)))
        assertEquals(0xFF008700.toInt(), sampleCenterArgb(uniform(y = 0, u = 0, v = 0)))
        // Green below 0 and above 255.
        assertEquals(0xFFB200E1.toInt(), sampleCenterArgb(uniform(y = 0, u = 255, v = 255)))
        assertEquals(0xFF4BFF1C.toInt(), sampleCenterArgb(uniform(y = 255, u = 0, v = 0)))
    }

    @Test
    fun anotherFormat_givesNull() {
        assertNull(sampleCenterArgb(uniform(y = 128, u = 128, v = 128, format = ImageFormat.JPEG)))
    }

    @Test
    fun buffersTooShortForTheCenter_giveNull() {
        val full = 8 * 6
        assertNull(sampleCenterArgb(image(8, 6, yPlane = plane(full / 2, 8, 1), uPlane = plane(12, 4, 1), vPlane = plane(12, 4, 1))))
        assertNull(sampleCenterArgb(image(8, 6, yPlane = plane(full, 8, 1), uPlane = plane(4, 4, 1), vPlane = plane(12, 4, 1))))
        assertNull(sampleCenterArgb(image(8, 6, yPlane = plane(full, 8, 1), uPlane = plane(12, 4, 1), vPlane = plane(4, 4, 1))))
    }

    @Test
    fun rowPadding_andInterleavedChroma_readTheCenterPixel() {
        // 8 x 6 frame. Y rows are padded to 16 bytes; U and V are interleaved (pixel stride 2)
        // with 16-byte rows, as many cameras deliver NV12/NV21. Center: x 4, y 3; chroma x 2, y 1.
        val y = plane(size = 16 * 6, rowStride = 16, pixelStride = 1, fill = 0)
        val u = plane(size = 16 * 3, rowStride = 16, pixelStride = 2, fill = 0)
        val v = plane(size = 16 * 3, rowStride = 16, pixelStride = 2, fill = 0)
        y.buffer.put(3 * 16 + 4, 81.toByte())
        u.buffer.put(1 * 16 + 2 * 2, 90.toByte())
        v.buffer.put(1 * 16 + 2 * 2, 240.toByte())

        assertEquals(0xFFEE0E0D.toInt(), sampleCenterArgb(image(8, 6, y, u, v)))
    }

    @Test
    fun oddSizes_roundTheCenterDown() {
        // 5 x 3 frame: center x 2, y 1; chroma x 1, y 0.
        val y = plane(size = 5 * 3, rowStride = 5, pixelStride = 1, fill = 0)
        val u = plane(size = 3 * 2, rowStride = 3, pixelStride = 1, fill = 0)
        val v = plane(size = 3 * 2, rowStride = 3, pixelStride = 1, fill = 0)
        y.buffer.put(1 * 5 + 2, 128.toByte())
        u.buffer.put(1, 128.toByte())
        v.buffer.put(1, 128.toByte())

        assertEquals(0xFF808080.toInt(), sampleCenterArgb(image(5, 3, y, u, v)))
    }

    private fun uniform(y: Int, u: Int, v: Int, format: Int = ImageFormat.YUV_420_888) = image(
        width = 8, height = 6,
        yPlane = plane(8 * 6, 8, 1, y),
        uPlane = plane(4 * 3, 4, 1, u),
        vPlane = plane(4 * 3, 4, 1, v),
        format = format
    )

    private fun plane(size: Int, rowStride: Int, pixelStride: Int, fill: Int = 128) =
        FakePlane(ByteBuffer.allocate(size).apply { repeat(size) { put(it, fill.toByte()) } }, rowStride, pixelStride)

    private fun image(
        width: Int,
        height: Int,
        yPlane: FakePlane,
        uPlane: FakePlane,
        vPlane: FakePlane,
        format: Int = ImageFormat.YUV_420_888
    ) = FakeImage(width, height, format, arrayOf(yPlane, uPlane, vPlane))

    private class FakePlane(private val buf: ByteBuffer, private val row: Int, private val pixel: Int) : ImageProxy.PlaneProxy {
        override fun getRowStride() = row
        override fun getPixelStride() = pixel
        override fun getBuffer(): ByteBuffer = buf
    }

    private class FakeImage(
        private val w: Int,
        private val h: Int,
        private val fmt: Int,
        private val planeArray: Array<ImageProxy.PlaneProxy>
    ) : ImageProxy {
        override fun close() = Unit
        override fun getCropRect(): Rect = throw UnsupportedOperationException()
        override fun setCropRect(rect: Rect?) = throw UnsupportedOperationException()
        override fun getFormat() = fmt
        override fun getHeight() = h
        override fun getWidth() = w
        override fun getPlanes() = planeArray
        override fun getImageInfo(): ImageInfo = throw UnsupportedOperationException()
        override fun getImage(): Image? = null
    }
}
