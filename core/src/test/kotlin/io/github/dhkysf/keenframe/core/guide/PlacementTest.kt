package io.github.dhkysf.keenframe.core.guide

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class PlacementTest {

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
    fun placementCases() {
        val root = loadJson("guide/placement_cases.json").jsonObject
        val tol = root.getValue("tolerance").jsonPrimitive.double
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val boxElem = obj.getValue("box")
            val box = if (boxElem is JsonNull) {
                null
            } else {
                val coords = boxElem.jsonArray.map { it.jsonPrimitive.double }
                Box(coords[0], coords[1], coords[2], coords[3])
            }
            val mode = Composition.valueOf(obj.getValue("mode").jsonPrimitive.content)
            val expect = obj.getValue("expect").jsonObject

            val actual = placement(box, mode)
            assertEquals(
                PlacementStatus.valueOf(expect.getValue("status").jsonPrimitive.content),
                actual.status,
                "$id status"
            )
            val expectedHint = expect["hint"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            assertEquals(expectedHint, actual.hint, "$id hint")

            assertOptionalDouble(id, "area", expect, actual.area, tol)
            assertOptionalDouble(id, "cx", expect, actual.cx, tol)
            assertOptionalDouble(id, "cy", expect, actual.cy, tol)
            assertOptionalDouble(id, "tx", expect, actual.tx, tol)
            assertOptionalDouble(id, "ty", expect, actual.ty, tol)
            assertOptionalDouble(id, "dx", expect, actual.dx, tol)
            assertOptionalDouble(id, "dy", expect, actual.dy, tol)
        }
    }
}
