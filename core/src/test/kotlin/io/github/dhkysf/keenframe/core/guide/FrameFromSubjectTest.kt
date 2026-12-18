package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class FrameFromSubjectTest {

    private val tol = 0.001

    private fun assertCase(
        id: String,
        subject: Box,
        mode: Composition,
        expectedFrame: Box,
        expectedZoomNeeded: Double
    ) {
        val actual = frameFromSubject(subject, mode)
        assertTrue(abs(actual.l - expectedFrame.l) <= tol, "$id l: ${actual.l} vs ${expectedFrame.l}")
        assertTrue(abs(actual.t - expectedFrame.t) <= tol, "$id t: ${actual.t} vs ${expectedFrame.t}")
        assertTrue(abs(actual.r - expectedFrame.r) <= tol, "$id r: ${actual.r} vs ${expectedFrame.r}")
        assertTrue(abs(actual.b - expectedFrame.b) <= tol, "$id b: ${actual.b} vs ${expectedFrame.b}")
        val zoomNeeded = 1.0 / (actual.r - actual.l)
        assertTrue(abs(zoomNeeded - expectedZoomNeeded) <= tol, "$id zoomNeeded: $zoomNeeded vs $expectedZoomNeeded")
    }

    @Test
    fun subjectFrameCases() {
        assertCase("U01", Box(0.40, 0.40, 0.60, 0.60), Composition.THIRDS, Box(0.3333, 0.3333, 0.8333, 0.8333), 2.0)
        assertCase("U02", Box(0.30, 0.45, 0.65, 0.70), Composition.THIRDS, Box(0.1833, -0.0083, 1.0583, 0.8667), 1.143)
        assertCase("U03", Box(0.30, 0.45, 0.65, 0.70), Composition.CENTER, Box(0.0375, 0.1375, 0.9125, 1.0125), 1.143)
        assertCase("U04", Box(0.10, 0.20, 0.70, 0.80), Composition.THIRDS, Box(0.0667, 0.1667, 1.0667, 1.1667), 1.0)
        assertCase("U05", Box(0.55, 0.10, 0.75, 0.30), Composition.THIRDS, Box(0.3167, 0.0333, 0.8167, 0.5333), 2.0)
        assertCase("U06", Box(0.30, 0.20, 0.45, 0.80), Composition.THIRDS, Box(0.0417, 0.1667, 1.0417, 1.1667), 1.0)
    }

    @Test
    fun u02ChainZoomNeeded() {
        val u02Frame = frameFromSubject(Box(0.30, 0.45, 0.65, 0.70), Composition.THIRDS)
        val guide = guideToTarget(
            target = targetFromBox(u02Frame, 53.0, 67.3, 1.0),
            hfov1Deg = 53.0,
            vfov1Deg = 67.3,
            zoom = 1.0,
            zoomMin = 1.0,
            zoomMax = 10.0
        )
        assertTrue(abs(guide.zoomNeeded - 1.143) <= tol, "U02 chain zoomNeeded: ${guide.zoomNeeded} vs 1.143")
    }
}
