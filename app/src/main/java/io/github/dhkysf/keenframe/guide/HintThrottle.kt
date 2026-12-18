package io.github.dhkysf.keenframe.guide

/**
 * Throttles UI hint updates so [shown] changes at most once per [windowMs]
 * and always converges to the latest offered value when the window ends.
 */
class HintThrottle<T>(private val windowMs: Long = 400L) {
    var shown: T? = null
        private set
    private var hasShown = false
    private var lastShownAtMs = 0L
    private var pending: T? = null
    private var hasPending = false

    fun offer(value: T?, nowMs: Long): T? {
        if (!hasShown) {
            if (value == null) return null
            shown = value
            hasShown = true
            lastShownAtMs = nowMs
            return shown
        }
        if (value == shown) {
            pending = null
            hasPending = false
            return shown
        }
        val elapsed = nowMs - lastShownAtMs
        if (elapsed >= windowMs || elapsed < 0L) {
            shown = value
            lastShownAtMs = nowMs
            pending = null
            hasPending = false
            return shown
        }
        pending = value
        hasPending = true
        return shown
    }

    fun nextFlushAtMs(): Long? = if (hasPending) lastShownAtMs + windowMs else null

    fun flushIfDue(nowMs: Long): T? {
        if (hasPending && (nowMs - lastShownAtMs >= windowMs || nowMs < lastShownAtMs)) {
            shown = pending
            lastShownAtMs = nowMs
            pending = null
            hasPending = false
        }
        return shown
    }
}
