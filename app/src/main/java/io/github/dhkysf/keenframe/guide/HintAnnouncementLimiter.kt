package io.github.dhkysf.keenframe.guide

/**
 * Rate-limits TalkBack announcements of the primary guide hint to at most once every [minIntervalMs].
 */
class HintAnnouncementLimiter(private val minIntervalMs: Long = 3_000L) {
    private var lastAnnouncedAtMs: Long = Long.MIN_VALUE
    private var lastAnnouncedText: String? = null

    fun nextAnnouncement(text: String?, nowMs: Long): String? {
        if (text.isNullOrBlank()) {
            lastAnnouncedText = null
            return null
        }
        if (text == lastAnnouncedText) return null
        if (remainingDelayMs(nowMs) > 0L) return null
        lastAnnouncedAtMs = nowMs
        lastAnnouncedText = text
        return text
    }

    fun remainingDelayMs(nowMs: Long): Long {
        if (lastAnnouncedAtMs == Long.MIN_VALUE) return 0L
        return (minIntervalMs - (nowMs - lastAnnouncedAtMs)).coerceAtLeast(0L)
    }
}
