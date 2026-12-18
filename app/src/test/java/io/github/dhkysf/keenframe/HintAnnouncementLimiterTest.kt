package io.github.dhkysf.keenframe

import io.github.dhkysf.keenframe.guide.HintAnnouncementLimiter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HintAnnouncementLimiterTest {

    @Test
    fun `announces first hint immediately and rate-limits subsequent hints to 3 seconds`() {
        val limiter = HintAnnouncementLimiter(minIntervalMs = 3_000L)

        assertEquals("Turn left", limiter.nextAnnouncement("Turn left", 1_000L))
        assertNull(limiter.nextAnnouncement("Turn left", 2_000L))
        assertNull(limiter.nextAnnouncement("Tilt up", 2_500L))
        assertEquals(1_500L, limiter.remainingDelayMs(2_500L))
        assertEquals("Tilt up", limiter.nextAnnouncement("Tilt up", 4_000L))
        assertNull(limiter.nextAnnouncement(null, 4_500L))
        assertNull(limiter.nextAnnouncement("Turn left", 5_000L))
        assertEquals("Turn left", limiter.nextAnnouncement("Turn left", 7_000L))
    }
}
