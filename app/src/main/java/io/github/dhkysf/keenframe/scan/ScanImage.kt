package io.github.dhkysf.keenframe.scan

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Base64
import android.util.Log
import androidx.camera.core.ImageProxy
import io.github.dhkysf.keenframe.core.scan.SCAN_IMAGE_LONG_EDGE_PX
import io.github.dhkysf.keenframe.core.scan.SCAN_JPEG_QUALITY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

suspend fun prepareScanImageBase64(
    imageProxy: ImageProxy,
    mirrorHorizontal: Boolean
): String = withContext(Dispatchers.Default) {
    var current: Bitmap? = null
    try {
        val raw = imageProxy.toBitmap()
        current = raw
        val crop = imageProxy.cropRect
        val cropped = if (
            raw.width == imageProxy.width &&
            raw.height == imageProxy.height &&
            crop.width() > 0 &&
            crop.height() > 0 &&
            (crop.left != 0 || crop.top != 0 || crop.width() != raw.width || crop.height() != raw.height)
        ) {
            val left = crop.left.coerceIn(0, raw.width - 1)
            val top = crop.top.coerceIn(0, raw.height - 1)
            val width = crop.width().coerceAtMost(raw.width - left)
            val height = crop.height().coerceAtMost(raw.height - top)
            val next = Bitmap.createBitmap(raw, left, top, width, height)
            if (next !== raw) {
                current = next
                raw.recycle()
            }
            next
        } else {
            raw
        }

        val rot = imageProxy.imageInfo.rotationDegrees
        val rotatedW = if (rot == 90 || rot == 270) cropped.height else cropped.width
        val rotatedH = if (rot == 90 || rot == 270) cropped.width else cropped.height
        val longEdge = max(rotatedW, rotatedH)
        val scale = if (longEdge > SCAN_IMAGE_LONG_EDGE_PX) {
            SCAN_IMAGE_LONG_EDGE_PX.toFloat() / longEdge.toFloat()
        } else {
            1f
        }

        val matrix = Matrix().apply {
            if (rot != 0) postRotate(rot.toFloat())
            if (mirrorHorizontal) postScale(-1f, 1f)
            if (scale < 1f) postScale(scale, scale)
        }

        val finalBmp = if (matrix.isIdentity) {
            cropped
        } else {
            val next = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
            if (next !== cropped) {
                current = next
                cropped.recycle()
            }
            next
        }

        val out = ByteArrayOutputStream()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, SCAN_JPEG_QUALITY, out)
        val finalW = finalBmp.width
        val finalH = finalBmp.height
        finalBmp.recycle()
        current = null

        val bytes = out.toByteArray()
        Log.i(
            "Keenframe",
            "Scan image prepared: proxy=${imageProxy.width}x${imageProxy.height} crop=${crop.width()}x${crop.height()} " +
                "final=${finalW}x${finalH} bytes=${bytes.size}"
        )
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } finally {
        if (current != null && !current.isRecycled) {
            current.recycle()
        }
    }
}
