package io.github.dhkysf.keenframe.core.guide

data class GuideDecision(
    val aligned: Boolean,
    val primary: Hint?
)

fun combine(level: LevelResult?, placement: PlacementResult, exposure: ExposureResult?): GuideDecision {
    val levelOk = level == null || level.state == LevelState.LEVEL || level.state == LevelState.FLAT
    val sizeOk = placement.status != PlacementStatus.CUT_OFF &&
        placement.status != PlacementStatus.TOO_BIG &&
        placement.status != PlacementStatus.TOO_SMALL
    val placeOk = placement.status == PlacementStatus.ON_POINT || placement.status == PlacementStatus.NO_SUBJECT
    val aligned = levelOk && sizeOk && placeOk

    val exposureHint = if (exposure != null && exposure.status != ExposureStatus.OK && exposure.status != ExposureStatus.UNKNOWN) {
        when {
            exposure.ev < 0.0 -> Hint.EV_DOWN
            exposure.ev > 0.0 -> Hint.EV_UP
            else -> null
        }
    } else {
        null
    }

    return GuideDecision(
        aligned = aligned,
        primary = level?.hint ?: placement.hint ?: exposureHint
    )
}

class ReadyGate {
    private var alignedSinceMs: Long? = null

    fun update(aligned: Boolean, tMs: Long): Boolean {
        if (!aligned) {
            alignedSinceMs = null
            return false
        }
        val start = alignedSinceMs ?: tMs.also { alignedSinceMs = it }
        return (tMs - start) >= READY_HOLD_MS
    }
}
