package io.github.dhkysf.keenframe.core.guide

import java.nio.ByteBuffer

fun lumaHistogram(
    plane: ByteBuffer,
    rowStride: Int,
    pixelStride: Int,
    cropLeft: Int,
    cropTop: Int,
    cropRight: Int,
    cropBottom: Int,
    step: Int,
    out: IntArray
) {
    require(out.size == EXPOSURE_HISTOGRAM_BINS) { "Histogram must have $EXPOSURE_HISTOGRAM_BINS bins" }
    require(step > 0) { "Step must be positive" }

    out.fill(0)
    val limit = plane.limit()
    var y = cropTop.coerceAtLeast(0)
    while (y < cropBottom) {
        val rowOffset = y * rowStride
        var x = cropLeft.coerceAtLeast(0)
        while (x < cropRight) {
            val idx = rowOffset + x * pixelStride
            if (idx in 0 until limit) {
                val luma = plane.get(idx).toInt() and 0xFF
                out[luma]++
            }
            x += step
        }
        y += step
    }
}
