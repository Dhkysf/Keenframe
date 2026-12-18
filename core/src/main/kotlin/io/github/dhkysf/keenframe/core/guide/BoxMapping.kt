package io.github.dhkysf.keenframe.core.guide

import kotlin.math.max
import kotlin.math.min

fun mapToDisplay(
    boxL: Double,
    boxT: Double,
    boxR: Double,
    boxB: Double,
    imageW: Int,
    imageH: Int,
    rotationDegrees: Int,
    cropL: Int,
    cropT: Int,
    cropR: Int,
    cropB: Int,
    mirror: Boolean
): Box? {
    val rot = ((rotationDegrees % 360) + 360) % 360
    val (x1, y1) = rotatePoint(cropL.toDouble(), cropT.toDouble(), imageW, imageH, rot) ?: return null
    val (x2, y2) = rotatePoint(cropR.toDouble(), cropB.toDouble(), imageW, imageH, rot) ?: return null

    val uL = min(x1, x2)
    val uT = min(y1, y2)
    val uR = max(x1, x2)
    val uB = max(y1, y2)
    val uW = uR - uL
    val uH = uB - uT
    if (uW <= 0.0 || uH <= 0.0) return null

    val l = ((boxL - uL) / uW).coerceIn(0.0, 1.0)
    val t = ((boxT - uT) / uH).coerceIn(0.0, 1.0)
    val r = ((boxR - uL) / uW).coerceIn(0.0, 1.0)
    val b = ((boxB - uT) / uH).coerceIn(0.0, 1.0)

    if (r <= l || b <= t) return null

    return if (mirror) {
        Box(l = 1.0 - r, t = t, r = 1.0 - l, b = b)
    } else {
        Box(l = l, t = t, r = r, b = b)
    }
}

private fun rotatePoint(x: Double, y: Double, w: Int, h: Int, rot: Int): Pair<Double, Double>? = when (rot) {
    0 -> x to y
    90 -> (h - y) to x
    180 -> (w - x) to (h - y)
    270 -> y to (w - x)
    else -> null
}
