package io.github.dhkysf.keenframe.core.guide

import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class LumaHistogramTest {

    private fun testBuffer(): ByteBuffer {
        val width = 8
        val height = 8
        val rowStride = 12
        val buf = ByteBuffer.allocate(height * rowStride)
        for (y in 0 until height) {
            for (x in 0 until width) {
                buf.put(y * rowStride + x, (10 * y + x).toByte())
            }
            for (p in width until rowStride) {
                buf.put(y * rowStride + p, 255.toByte())
            }
        }
        buf.position(0)
        return buf
    }

    @Test
    fun h01FullCropWithPadding() {
        val buf = testBuffer()
        val out = IntArray(EXPOSURE_HISTOGRAM_BINS)
        lumaHistogram(
            plane = buf,
            rowStride = 12,
            pixelStride = 1,
            cropLeft = 0,
            cropTop = 0,
            cropRight = 8,
            cropBottom = 8,
            step = 4,
            out = out
        )
        assertEquals(0, buf.position())
        assertEquals(4, out.sum())
        assertEquals(1, out[0])
        assertEquals(1, out[4])
        assertEquals(1, out[40])
        assertEquals(1, out[44])
        assertEquals(0, out[255])
    }

    @Test
    fun h02SubCrop() {
        val buf = testBuffer()
        val out = IntArray(EXPOSURE_HISTOGRAM_BINS)
        lumaHistogram(
            plane = buf,
            rowStride = 12,
            pixelStride = 1,
            cropLeft = 4,
            cropTop = 4,
            cropRight = 8,
            cropBottom = 8,
            step = 4,
            out = out
        )
        assertEquals(1, out.sum())
        assertEquals(1, out[44])
    }

    @Test
    fun h03ReusesOutputArray() {
        val buf = testBuffer()
        val out = IntArray(EXPOSURE_HISTOGRAM_BINS)
        lumaHistogram(buf, 12, 1, 0, 0, 8, 8, 4, out)
        lumaHistogram(buf, 12, 1, 4, 4, 8, 8, 4, out)

        val fresh = IntArray(EXPOSURE_HISTOGRAM_BINS)
        lumaHistogram(buf, 12, 1, 4, 4, 8, 8, 4, fresh)

        assertEquals(fresh.toList(), out.toList())
        assertEquals(0, out[0])
        assertEquals(1, out[44])
        assertEquals(1, out.sum())
    }
}
