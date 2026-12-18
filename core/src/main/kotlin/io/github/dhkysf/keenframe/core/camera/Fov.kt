package io.github.dhkysf.keenframe.core.camera

import kotlin.math.atan

data class Fov(
    val horizontalDeg: Double,
    val verticalDeg: Double
)

fun displayedFov(
    focalMm: Double,
    sensorWmm: Double,
    sensorHmm: Double,
    portrait: Boolean,
    aspectW: Int,
    aspectH: Int
): Fov {
    require(focalMm > 0.0 && sensorWmm > 0.0 && sensorHmm > 0.0 && aspectW > 0 && aspectH > 0) {
        "FOV inputs must be positive"
    }
    val targetRatio = if (portrait) aspectH.toDouble() / aspectW else aspectW.toDouble() / aspectH
    val sensorRatio = sensorWmm / sensorHmm
    val cropW: Double
    val cropH: Double
    if (targetRatio > sensorRatio) {
        cropW = sensorWmm
        cropH = sensorWmm / targetRatio
    } else {
        cropH = sensorHmm
        cropW = sensorHmm * targetRatio
    }
    val fovW = Math.toDegrees(2.0 * atan(cropW / (2.0 * focalMm)))
    val fovH = Math.toDegrees(2.0 * atan(cropH / (2.0 * focalMm)))
    return if (portrait) Fov(horizontalDeg = fovH, verticalDeg = fovW) else Fov(horizontalDeg = fovW, verticalDeg = fovH)
}
