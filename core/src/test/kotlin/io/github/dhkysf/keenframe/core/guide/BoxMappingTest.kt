package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoxMappingTest {

    private val tol = 0.001

    private fun assertBox(expected: Box?, actual: Box?, id: String) {
        if (expected == null) {
            assertNull(actual, "$id: expected null, got $actual")
            return
        }
        assertNotNull(actual, "$id: expected $expected, got null")
        assertTrue(abs(actual.l - expected.l) <= tol, "$id l: expected ${expected.l} ± $tol, got ${actual.l}")
        assertTrue(abs(actual.t - expected.t) <= tol, "$id t: expected ${expected.t} ± $tol, got ${actual.t}")
        assertTrue(abs(actual.r - expected.r) <= tol, "$id r: expected ${expected.r} ± $tol, got ${actual.r}")
        assertTrue(abs(actual.b - expected.b) <= tol, "$id b: expected ${expected.b} ± $tol, got ${actual.b}")
    }

    @Test
    fun m01_portrait90_full() {
        assertBox(
            Box(0.25, 0.25, 0.5, 0.5),
            mapToDisplay(120.0, 160.0, 240.0, 320.0, 640, 480, 90, 0, 0, 640, 480, false),
            "M01"
        )
    }

    @Test
    fun m02_portrait90_mirror() {
        assertBox(
            Box(0.5, 0.25, 0.75, 0.5),
            mapToDisplay(120.0, 160.0, 240.0, 320.0, 640, 480, 90, 0, 0, 640, 480, true),
            "M02"
        )
    }

    @Test
    fun m03_portrait90_squareCrop() {
        assertBox(
            Box(0.25, 0.1667, 0.5, 0.5),
            mapToDisplay(120.0, 160.0, 240.0, 320.0, 640, 480, 90, 80, 0, 560, 480, false),
            "M03"
        )
    }

    @Test
    fun m04_portrait270_mirror() {
        assertBox(
            Box(0.5, 0.25, 0.75, 0.5),
            mapToDisplay(120.0, 160.0, 240.0, 320.0, 640, 480, 270, 0, 0, 640, 480, true),
            "M04"
        )
    }

    @Test
    fun m05_clampedToCrop() {
        assertBox(
            Box(0.2083, 0.0, 0.4167, 0.0833),
            mapToDisplay(100.0, 20.0, 200.0, 120.0, 640, 480, 90, 80, 0, 560, 480, false),
            "M05"
        )
    }

    @Test
    fun m06_outsideCrop_returnsNull() {
        assertBox(
            null,
            mapToDisplay(100.0, 570.0, 200.0, 600.0, 640, 480, 90, 80, 0, 560, 480, false),
            "M06"
        )
    }

    @Test
    fun m07_rotation0() {
        assertBox(
            Box(0.1, 0.1, 0.5, 0.5),
            mapToDisplay(64.0, 48.0, 320.0, 240.0, 640, 480, 0, 0, 0, 640, 480, false),
            "M07"
        )
    }

    @Test
    fun m08_rotation180() {
        assertBox(
            Box(0.1875, 0.3333, 0.375, 0.6667),
            mapToDisplay(120.0, 160.0, 240.0, 320.0, 640, 480, 180, 0, 0, 640, 480, false),
            "M08"
        )
    }

    @Test
    fun m09_16by9_portrait90() {
        assertBox(
            Box(0.1111, 0.1562, 0.5556, 0.4688),
            mapToDisplay(40.0, 100.0, 200.0, 300.0, 640, 360, 90, 0, 0, 640, 360, false),
            "M09"
        )
    }
}
