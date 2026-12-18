package io.github.dhkysf.keenframe.core.guide

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LevelTest {

    private fun assertClose(label: String, expected: Double, actual: Double?, tol: Double) {
        assertNotNull(actual, "$label: expected $expected but was null")
        assertTrue(abs(actual - expected) <= tol, "$label: expected $expected ± $tol, got $actual")
    }

    private fun assertOptionalDouble(
        id: String,
        field: String,
        expect: JsonObject,
        actual: Double?,
        tol: Double
    ) {
        val expected = expect[field]?.jsonPrimitive?.doubleOrNull
        if (expected == null) {
            assertNull(actual, "$id $field: expected null, got $actual")
        } else {
            assertClose("$id $field", expected, actual, tol)
        }
    }

    @Test
    fun roundHalfAwayFromZeroCases() {
        val cases = listOf(
            0.0 to 0.0,
            0.5 to 1.0,
            -0.5 to -1.0,
            1.5 to 2.0,
            -1.5 to -2.0,
            2.5 to 3.0,
            -2.5 to -3.0
        )
        for ((input, expected) in cases) {
            assertEquals(expected, roundHalfAwayFromZero(input), "roundHalfAwayFromZero($input)")
        }
    }

    @Test
    fun levelCases() {
        val root = loadJson("guide/level_cases.json").jsonObject
        val tol = root.getValue("tolerance_deg").jsonPrimitive.double
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val g = obj.getValue("gravity").jsonArray.map { it.jsonPrimitive.double }
            val expect = obj.getValue("expect").jsonObject

            val actual = LevelTracker().update(g[0], g[1], g[2])
            assertEquals(
                LevelState.valueOf(expect.getValue("state").jsonPrimitive.content),
                actual.state,
                "$id state"
            )
            val expectedHint = expect["hint"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            assertEquals(expectedHint, actual.hint, "$id hint")

            assertOptionalDouble(id, "roll", expect, actual.roll, tol)
            assertOptionalDouble(id, "deviation", expect, actual.deviation, tol)
            assertOptionalDouble(id, "pitch", expect, actual.pitch, tol)

            val expectedOrientation = expect["orientation"]?.jsonPrimitive?.intOrNull
            if (expectedOrientation == null) {
                assertNull(actual.orientation, "$id orientation: expected null, got ${actual.orientation}")
            } else {
                assertEquals(expectedOrientation, actual.orientation, "$id orientation")
            }
        }
    }

    @Test
    fun hysteresisSequence() {
        val root = loadJson("guide/level_cases.json").jsonObject
        val tol = root.getValue("tolerance_deg").jsonPrimitive.double
        val tracker = LevelTracker()
        root.getValue("hysteresis_sequence").jsonArray.forEachIndexed { index, item ->
            val obj = item.jsonObject
            val g = obj.getValue("gravity").jsonArray.map { it.jsonPrimitive.double }
            val actual = tracker.update(g[0], g[1], g[2])
            assertEquals(
                LevelState.valueOf(obj.getValue("state").jsonPrimitive.content),
                actual.state,
                "hysteresis[$index] state"
            )
            val expectedHint = obj["hint"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            assertEquals(expectedHint, actual.hint, "hysteresis[$index] hint")
            assertClose(
                "hysteresis[$index] deviation",
                obj.getValue("deviation").jsonPrimitive.double,
                actual.deviation,
                tol
            )
        }
    }

    @Test
    fun lowPassCases() {
        val root = loadJson("guide/lowpass_cases.json").jsonObject
        val alpha = root.getValue("alpha").jsonPrimitive.double
        var prev: DoubleArray? = null
        root.getValue("steps").jsonArray.forEachIndexed { index, item ->
            val obj = item.jsonObject
            val input = obj.getValue("input").jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()
            val expected = obj.getValue("output").jsonArray.map { it.jsonPrimitive.double }
            prev = lowPass(prev, input, alpha)
            for (i in 0..2) {
                assertClose("lowpass[$index][$i]", expected[i], prev!![i], 0.001)
            }
        }
    }
}
