package io.github.dhkysf.keenframe.core.manual

import io.github.dhkysf.keenframe.core.guide.roundHalfAwayFromZero
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToLong

private const val ONE_SECOND_NS = 1_000_000_000L

val SHUTTER_LADDER_NS: List<Long> = listOf(
    8000, 4000, 2000, 1000, 500, 250, 125, 60, 30, 15, 8, 4, 2, 1
).map { denom -> (1e9 / denom).roundToLong() }

val ISO_LADDER: List<Int> = listOf(50, 100, 200, 400, 800, 1600, 3200, 6400)

fun shutterStops(minNs: Long, maxNs: Long): List<Long> =
    SHUTTER_LADDER_NS.filter { it in minNs..maxNs }

fun isoStops(min: Int, max: Int): List<Int> =
    ISO_LADDER.filter { it in min..max }

fun nearestStop(value: Double, stops: List<Double>): Double {
    require(stops.isNotEmpty()) { "stops must not be empty" }
    require(value > 0.0) { "value must be positive" }
    var best = stops.first()
    var bestDist = abs(ln(value / best))
    for (i in 1 until stops.size) {
        val stop = stops[i]
        val dist = abs(ln(value / stop))
        if (dist < bestDist - 1e-12 || (abs(dist - bestDist) <= 1e-12 && stop < best)) {
            best = stop
            bestDist = dist
        }
    }
    return best
}

fun formatShutter(ns: Long): String = when {
    ns < ONE_SECOND_NS -> "1/${(1e9 / ns).roundToLong()}"
    ns == ONE_SECOND_NS -> "1s"
    else -> String.format(Locale.ROOT, "%.1fs", ns / 1e9)
}

fun evToIndex(ev: Double, evStep: Double, indexMin: Int, indexMax: Int): Int {
    if (evStep <= 0.0) return 0
    return roundHalfAwayFromZero(ev / evStep).toInt().coerceIn(indexMin, indexMax)
}

fun isManualApplied(
    requestedIso: Int,
    actualIso: Int?,
    requestedExposureNs: Long,
    actualExposureNs: Long?
): Boolean {
    if (actualIso == null || actualIso <= 0 || actualExposureNs == null || actualExposureNs <= 0L) {
        return false
    }
    val isoOk = abs(actualIso - requestedIso) <= requestedIso * 0.10
    val expOk = abs(actualExposureNs - requestedExposureNs) <= requestedExposureNs * 0.10
    return isoOk && expOk
}
