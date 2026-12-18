package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SubjectSmootherTest {

    private val tol = 0.001

    private fun assertBox(expected: Box?, actual: Box?, step: String) {
        if (expected == null) {
            assertNull(actual, "$step: expected null, got $actual")
            return
        }
        assertNotNull(actual, "$step: expected $expected, got null")
        assertTrue(abs(actual.l - expected.l) <= tol, "$step l: expected ${expected.l} ± $tol, got ${actual.l}")
        assertTrue(abs(actual.t - expected.t) <= tol, "$step t: expected ${expected.t} ± $tol, got ${actual.t}")
        assertTrue(abs(actual.r - expected.r) <= tol, "$step r: expected ${expected.r} ± $tol, got ${actual.r}")
        assertTrue(abs(actual.b - expected.b) <= tol, "$step b: expected ${expected.b} ± $tol, got ${actual.b}")
    }

    @Test
    fun smootherSequence() {
        val smoother = SubjectSmoother()
        val a = Box(0.2, 0.2, 0.4, 0.4)
        val b = Box(0.3, 0.2, 0.5, 0.4)
        val c = Box(0.7, 0.7, 0.9, 0.9)

        assertBox(a, smoother.update(a, 0L), "t0")
        assertBox(Box(0.24, 0.2, 0.44, 0.4), smoother.update(b, 100L), "t100")
        assertBox(Box(0.24, 0.2, 0.44, 0.4), smoother.update(null, 200L), "t200")
        assertBox(null, smoother.update(null, 500L), "t500")
        assertBox(c, smoother.update(c, 600L), "t600")
        assertBox(a, smoother.update(a, 700L), "t700")
    }
}
