package io.github.dhkysf.keenframe.core.guide

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ExposureTest {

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
            assertNotNull(actual, "$id $field: expected $expected but was null")
            assertTrue(abs(actual - expected) <= tol, "$id $field: expected $expected ± $tol, got $actual")
        }
    }

    @Test
    fun exposureCases() {
        val root = loadJson("guide/exposure_cases.json").jsonObject
        val tol = root.getValue("tolerance").jsonPrimitive.double
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val hist = IntArray(EXPOSURE_HISTOGRAM_BINS)
            for (pair in obj.getValue("bins").jsonArray) {
                val arr = pair.jsonArray
                hist[arr[0].jsonPrimitive.int] = arr[1].jsonPrimitive.int
            }
            val rawStep = obj.getValue("evStep").jsonPrimitive.double
            val evStep = when (rawStep) {
                0.166667 -> 1.0 / 6.0
                0.333333 -> 1.0 / 3.0
                0.5 -> 0.5
                else -> error("Unexpected evStep $rawStep in $id")
            }
            val range = obj.getValue("evRange").jsonArray.map { it.jsonPrimitive.double }
            val expect = obj.getValue("expect").jsonObject

            val actual = exposure(hist, evStep, range[0], range[1])
            assertEquals(
                ExposureStatus.valueOf(expect.getValue("status").jsonPrimitive.content),
                actual.status,
                "$id status"
            )
            val expectedEv = expect.getValue("ev").jsonPrimitive.double
            assertTrue(abs(actual.ev - expectedEv) <= tol, "$id ev: expected $expectedEv ± $tol, got ${actual.ev}")

            assertOptionalDouble(id, "clipped", expect, actual.clipped, tol)
            assertOptionalDouble(id, "crushed", expect, actual.crushed, tol)
            assertOptionalDouble(id, "mean", expect, actual.mean, tol)
        }
    }
}
