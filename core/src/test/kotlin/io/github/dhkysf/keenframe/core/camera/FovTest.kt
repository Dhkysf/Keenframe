package io.github.dhkysf.keenframe.core.camera

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class FovTest {

    private fun assertFov(
        id: String,
        expectedH: Double,
        expectedV: Double,
        actual: Fov
    ) {
        val tol = 0.01
        assertTrue(
            abs(actual.horizontalDeg - expectedH) <= tol,
            "$id horizontalDeg: expected $expectedH ± $tol, got ${actual.horizontalDeg}"
        )
        assertTrue(
            abs(actual.verticalDeg - expectedV) <= tol,
            "$id verticalDeg: expected $expectedV ± $tol, got ${actual.verticalDeg}"
        )
    }

    @Test
    fun pinnedFovCases() {
        assertFov("F01", 61.93, 77.32, displayedFov(4.0, 6.4, 4.8, portrait = true, 3, 4))
        assertFov("F02", 48.46, 77.32, displayedFov(4.0, 6.4, 4.8, portrait = true, 9, 16))
        assertFov("F03", 61.93, 61.93, displayedFov(4.0, 6.4, 4.8, portrait = true, 1, 1))
        assertFov("F04", 77.32, 61.93, displayedFov(4.0, 6.4, 4.8, portrait = false, 4, 3))
    }
}
