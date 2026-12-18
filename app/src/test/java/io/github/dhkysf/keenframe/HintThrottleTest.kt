package io.github.dhkysf.keenframe

import io.github.dhkysf.keenframe.guide.HintThrottle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HintThrottleTest {

    @Test
    fun `alternating hints every 100ms for 2s throttle to 400ms and end on last value`() {
        val throttle = HintThrottle<String>(windowMs = 400L)
        val changeTimes = mutableListOf<Long>()
        var prev: String? = null
        var lastEmitted = ""

        for (t in 0L..2000L step 100L) {
            val due = throttle.nextFlushAtMs()
            if (due != null && t >= due) {
                val flushed = throttle.flushIfDue(t)
                if (flushed != prev) {
                    changeTimes.add(t)
                    prev = flushed
                }
            }
            val next = if ((t / 100L) % 2L == 0L) "Turn left" else "Tilt up"
            lastEmitted = next
            val current = throttle.offer(next, t)
            if (current != prev) {
                changeTimes.add(t)
                prev = current
            }
        }

        val finalDue = throttle.nextFlushAtMs()
        if (finalDue != null) {
            val flushed = throttle.flushIfDue(finalDue)
            if (flushed != prev) {
                changeTimes.add(finalDue)
                prev = flushed
            }
        }

        assertEquals(lastEmitted, prev)
        assertEquals(lastEmitted, throttle.shown)
        assertTrue(changeTimes.size >= 5, "Expected at least 5 changes over 2s, got $changeTimes")
        for (i in 1 until changeTimes.size) {
            val delta = changeTimes[i] - changeTimes[i - 1]
            assertTrue(delta >= 400L, "Change interval $delta ms < 400ms at index $i")
        }
    }

    @Test
    fun `initial null is ignored and first non-null shows immediately`() {
        val throttle = HintThrottle<String>(windowMs = 400L)
        assertNull(throttle.offer(null, 100L))
        assertNull(throttle.nextFlushAtMs())
        assertEquals("Turn left", throttle.offer("Turn left", 200L))
        assertNull(throttle.nextFlushAtMs())
    }

    @Test
    fun `reverting to shown value cancels pending flush`() {
        val throttle = HintThrottle<String>(windowMs = 400L)
        assertEquals("A", throttle.offer("A", 100L))
        assertEquals("A", throttle.offer("B", 200L))
        assertEquals(500L, throttle.nextFlushAtMs())
        assertEquals("A", throttle.offer("A", 300L))
        assertNull(throttle.nextFlushAtMs())
    }

    @Test
    fun `transitioning to null is throttled and applied when window ends`() {
        val throttle = HintThrottle<String>(windowMs = 400L)
        assertEquals("A", throttle.offer("A", 100L))
        assertEquals("A", throttle.offer(null, 250L))
        assertEquals(500L, throttle.nextFlushAtMs())
        assertNull(throttle.flushIfDue(500L))
        assertNull(throttle.nextFlushAtMs())
    }
}
