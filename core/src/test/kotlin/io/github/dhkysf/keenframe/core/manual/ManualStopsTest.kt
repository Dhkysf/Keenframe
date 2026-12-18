package io.github.dhkysf.keenframe.core.manual

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ManualStopsTest {

    @Test
    fun shutterStopsFullAndPartialRanges() {
        val full = shutterStops(61_000L, 1_000_000_000L)
        assertEquals(14, full.size)
        assertEquals(125_000L, full.first())
        assertEquals(1_000_000_000L, full.last())

        val partial = shutterStops(200_000L, 33_333_333L)
        assertEquals(8, partial.size)
        assertEquals(250_000L, partial.first())
        assertEquals(33_333_333L, partial.last())
    }

    @Test
    fun isoStopsRanges() {
        assertEquals(listOf(50, 100, 200, 400, 800, 1600, 3200), isoStops(50, 3200))
        assertEquals(listOf(100, 200, 400, 800, 1600), isoStops(100, 1600))
    }

    @Test
    fun nearestStopLogDistanceAndTieBreak() {
        val shutterSec = SHUTTER_LADDER_NS.map { it / 1e9 }
        assertTrue(abs(nearestStop(1.0 / 90.0, shutterSec) - 1.0 / 125.0) < 1e-9)
        assertTrue(abs(nearestStop(1.0 / 60.0, shutterSec) - 1.0 / 60.0) < 1e-9)

        val isoDouble = ISO_LADDER.map { it.toDouble() }
        assertEquals(400.0, nearestStop(320.0, isoDouble))

        val tieValue = sqrt(100.0 * 200.0)
        assertEquals(100.0, nearestStop(tieValue, listOf(100.0, 200.0)))
    }

    @Test
    fun formatShutterFormatsAllRanges() {
        assertEquals("1/500", formatShutter(2_000_000L))
        assertEquals("1/125", formatShutter(8_000_000L))
        assertEquals("1/15", formatShutter(66_666_667L))
        assertEquals("1s", formatShutter(1_000_000_000L))
        assertEquals("2.5s", formatShutter(2_500_000_000L))
    }

    @Test
    fun evToIndexRoundsHalfAwayFromZeroClampsAndGuardsStep() {
        assertEquals(1, evToIndex(0.5, 1.0, -4, 4))
        assertEquals(-1, evToIndex(-0.5, 1.0, -4, 4))
        assertEquals(4, evToIndex(0.7, 1.0 / 6.0, -24, 24))
        assertEquals(-4, evToIndex(-0.7, 1.0 / 6.0, -24, 24))
        assertEquals(0, evToIndex(0.0, 1.0 / 6.0, -24, 24))
        assertEquals(24, evToIndex(10.0, 1.0 / 6.0, -24, 24))
        assertEquals(-24, evToIndex(-10.0, 1.0 / 6.0, -24, 24))
        assertEquals(0, evToIndex(1.0, 0.0, -24, 24))
        assertEquals(0, evToIndex(1.0, -0.5, -24, 24))
    }

    @Test
    fun isManualAppliedChecksTenPercentTolerance() {
        assertTrue(isManualApplied(400, 400, 8_000_000L, 8_000_000L))
        assertTrue(isManualApplied(400, 440, 8_000_000L, 8_800_000L))
        assertFalse(isManualApplied(400, 441, 8_000_000L, 8_000_000L))
        assertFalse(isManualApplied(400, 400, 8_000_000L, 8_800_001L))
        assertFalse(isManualApplied(400, null, 8_000_000L, 8_000_000L))
        assertFalse(isManualApplied(400, 400, 8_000_000L, null))
        assertFalse(isManualApplied(400, 0, 8_000_000L, 8_000_000L))
    }
}
