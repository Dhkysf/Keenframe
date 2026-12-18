package io.github.dhkysf.keenframe.core.guide

enum class ExposureStatus {
    UNKNOWN,
    HIGHLIGHTS_CLIPPED,
    SHADOWS_CRUSHED,
    TOO_DARK,
    TOO_BRIGHT,
    OK
}

data class ExposureResult(
    val status: ExposureStatus,
    val ev: Double,
    val clipped: Double? = null,
    val crushed: Double? = null,
    val mean: Double? = null
)

fun snapEv(ev: Double, step: Double, min: Double, max: Double): Double {
    if (ev == 0.0) return 0.0
    require(step > 0.0) { "EV step must be positive" }
    val clamped = (roundHalfAwayFromZero(ev / step) * step).coerceIn(min, max)
    return if (clamped == 0.0) 0.0 else clamped
}

fun exposure(hist: IntArray, evStep: Double, evMin: Double, evMax: Double): ExposureResult {
    require(hist.size == EXPOSURE_HISTOGRAM_BINS) { "Histogram must have $EXPOSURE_HISTOGRAM_BINS bins" }

    var total = 0L
    var clippedCount = 0L
    var crushedCount = 0L
    var weightedSum = 0L
    for (i in hist.indices) {
        val count = hist[i].toLong()
        total += count
        if (i >= EXPOSURE_CLIP_BIN_START) clippedCount += count
        if (i <= EXPOSURE_CRUSH_BIN_END) crushedCount += count
        weightedSum += i.toLong() * count
    }

    if (total == 0L) return ExposureResult(status = ExposureStatus.UNKNOWN, ev = 0.0)

    val n = total.toDouble()
    val clipped = clippedCount.toDouble() / n
    val crushed = crushedCount.toDouble() / n
    val mean = weightedSum.toDouble() / n

    val status: ExposureStatus
    val rawEv: Double
    when {
        clipped > EXPOSURE_CLIP_WARN -> {
            status = ExposureStatus.HIGHLIGHTS_CLIPPED
            rawEv = if (clipped <= EXPOSURE_CLIP_SEVERE) -EXPOSURE_EV_MILD else -EXPOSURE_EV_STRONG
        }
        crushed > EXPOSURE_CRUSH_WARN && clipped < EXPOSURE_CLIP_GUARD -> {
            status = ExposureStatus.SHADOWS_CRUSHED
            rawEv = if (crushed <= EXPOSURE_CRUSH_SEVERE) EXPOSURE_EV_MILD else EXPOSURE_EV_STRONG
        }
        mean < EXPOSURE_DARK_MEAN && clipped < EXPOSURE_CLIP_GUARD -> {
            status = ExposureStatus.TOO_DARK
            rawEv = EXPOSURE_EV_MILD
        }
        mean > EXPOSURE_BRIGHT_MEAN -> {
            status = ExposureStatus.TOO_BRIGHT
            rawEv = -EXPOSURE_EV_MILD
        }
        else -> {
            status = ExposureStatus.OK
            rawEv = 0.0
        }
    }

    return ExposureResult(
        status = status,
        ev = snapEv(rawEv, evStep, evMin, evMax),
        clipped = clipped,
        crushed = crushed,
        mean = mean
    )
}
