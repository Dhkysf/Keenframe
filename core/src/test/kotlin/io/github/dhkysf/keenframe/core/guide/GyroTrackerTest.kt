package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GyroTrackerTest {

    @Test
    fun backCameraTurnRight() {
        val tracker = GyroTracker()
        repeat(10) {
            tracker.step(wx = 0.0, wy = -0.5, dtSec = 0.1, frontCamera = false)
        }
        assertTrue(abs(tracker.turnRightDeg - 28.65) <= 0.01, "turnRightDeg=${tracker.turnRightDeg}")
        assertTrue(abs(tracker.tiltDownDeg - 0.0) <= 0.01, "tiltDownDeg=${tracker.tiltDownDeg}")
    }

    @Test
    fun backCameraTiltUp() {
        val tracker = GyroTracker()
        repeat(5) {
            tracker.step(wx = 0.2, wy = 0.0, dtSec = 0.1, frontCamera = false)
        }
        assertTrue(abs(tracker.turnRightDeg - 0.0) <= 0.01, "turnRightDeg=${tracker.turnRightDeg}")
        assertTrue(abs(tracker.tiltDownDeg - (-5.73)) <= 0.01, "tiltDownDeg=${tracker.tiltDownDeg}")
    }

    @Test
    fun frontCameraSignsFlipped() {
        val tracker = GyroTracker()
        repeat(10) {
            tracker.step(wx = 0.0, wy = -0.5, dtSec = 0.1, frontCamera = true)
        }
        assertTrue(abs(tracker.turnRightDeg - (-28.65)) <= 0.01, "turnRightDeg=${tracker.turnRightDeg}")
        assertTrue(abs(tracker.tiltDownDeg - 0.0) <= 0.01, "tiltDownDeg=${tracker.tiltDownDeg}")
    }

    @Test
    fun skipsInvalidOrLargeDtAndResets() {
        val tracker = GyroTracker()
        tracker.step(wx = 0.1, wy = -0.5, dtSec = 0.5, frontCamera = false)
        tracker.step(wx = 0.1, wy = -0.5, dtSec = 0.0, frontCamera = false)
        tracker.step(wx = 0.1, wy = -0.5, dtSec = -0.01, frontCamera = false)
        assertEquals(0.0, tracker.turnRightDeg)
        assertEquals(0.0, tracker.tiltDownDeg)

        tracker.step(wx = 0.1, wy = -0.5, dtSec = 0.1, frontCamera = false)
        assertTrue(tracker.turnRightDeg != 0.0 && tracker.tiltDownDeg != 0.0)
        tracker.reset()
        assertEquals(0.0, tracker.turnRightDeg)
        assertEquals(0.0, tracker.tiltDownDeg)
    }
}
