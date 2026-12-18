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
    imageProxy.use { proxy ->
        val raw = proxy.toBitmap()
        val crop = proxy.cropRect
        val cropped = if (
            raw.width == proxy.width &&
            raw.height == proxy.height &&
            crop.width() > 0 &&
            crop.height() > 0 &&
            (crop.left != 0 || crop.top != 0 || crop.width() != raw.width || crop.height() != raw.height)
        ) {
            val left = crop.left.coerceIn(0, raw.width - 1)
            val top = crop.top.coerceIn(0, raw.height - 1)
            val width = crop.width().coerceAtMost(raw.width - left)
            val height = crop.height().coerceAtMost(raw.height - top)
            Bitmap.createBitmap(raw, left, top, width, height).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        val rot = proxy.imageInfo.rotationDegrees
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
            Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true).also {
                if (it !== cropped) cropped.recycle()
            }
        }

        val out = ByteArrayOutputStream()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, SCAN_JPEG_QUALITY, out)
        val finalW = finalBmp.width
        val finalH = finalBmp.height
        finalBmp.recycle()

        val bytes = out.toByteArray()
        Log.i(
            "Keenframe",
            "Scan image prepared: proxy=${proxy.width}x${proxy.height} crop=${crop.width()}x${crop.height()} " +
                "final=${finalW}x${finalH} bytes=${bytes.size}"
        )
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
