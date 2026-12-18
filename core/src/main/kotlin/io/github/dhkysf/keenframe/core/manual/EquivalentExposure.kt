package io.github.dhkysf.keenframe.core.manual

import io.github.dhkysf.keenframe.core.guide.roundHalfAwayFromZero
import kotlin.math.log2

data class Equivalent(
    val iso: Int,
    val timeNs: Long,
    val evDelta: Double
)

fun equivalentExposure(
    autoIso: Int,
    autoTimeNs: Long,
    targetTimeNs: Long,
    isoMin: Int,
    isoMax: Int
): Equivalent {
    require(targetTimeNs > 0L) { "targetTimeNs must be positive" }
    val isoNeeded = autoIso.toDouble() * autoTimeNs.toDouble() / targetTimeNs.toDouble()
    val iso = roundHalfAwayFromZero(isoNeeded).toInt().coerceIn(isoMin, isoMax)
    val rawDelta = log2(isoNeeded / iso.toDouble())
    val evDelta = if (rawDelta == 0.0) 0.0 else rawDelta
    return Equivalent(iso = iso, timeNs = targetTimeNs, evDelta = evDelta)
}
