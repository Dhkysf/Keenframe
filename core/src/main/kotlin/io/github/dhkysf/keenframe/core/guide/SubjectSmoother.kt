package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs

class SubjectSmoother(
    private val alpha: Double = SUBJECT_SMOOTH_ALPHA,
    private val holdMs: Long = SUBJECT_HOLD_MS,
    private val jump: Double = SUBJECT_JUMP_THRESHOLD
) {
    private var lastBox: Box? = null
    private var lastSeenMs: Long = 0L

    fun update(box: Box?, tMs: Long): Box? {
        val prev = lastBox
        if (box == null) {
            if (prev != null && tMs >= lastSeenMs && tMs - lastSeenMs <= holdMs) {
                return prev
            }
            lastBox = null
            return null
        }

        val result = if (prev == null) {
            box
        } else {
            val prevCx = (prev.l + prev.r) / 2.0
            val prevCy = (prev.t + prev.b) / 2.0
            val boxCx = (box.l + box.r) / 2.0
            val boxCy = (box.t + box.b) / 2.0
            if (abs(boxCx - prevCx) > jump || abs(boxCy - prevCy) > jump) {
                box
            } else {
                Box(
                    l = prev.l + alpha * (box.l - prev.l),
                    t = prev.t + alpha * (box.t - prev.t),
                    r = prev.r + alpha * (box.r - prev.r),
                    b = prev.b + alpha * (box.b - prev.b)
                )
            }
        }
        lastBox = result
        lastSeenMs = tMs
        return result
    }

    fun reset() {
        lastBox = null
        lastSeenMs = 0L
    }
}
