package io.github.dhkysf.keenframe.core.manual

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class EquivalentExposureTest {

    @Test
    fun equivalentExposureCases() {
        val root = loadJson("scan/equivalent_exposure_cases.json").jsonObject
        val tol = root.getValue("tolerance").jsonPrimitive.double
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val autoIso = obj.getValue("autoIso").jsonPrimitive.int
            val autoTimeNs = (obj.getValue("autoTimeS").jsonPrimitive.double * 1e9).roundToLong()
            val targetTimeNs = (obj.getValue("targetTimeS").jsonPrimitive.double * 1e9).roundToLong()
            val isoRange = obj.getValue("isoRange").jsonArray.map { it.jsonPrimitive.int }
            val expect = obj.getValue("expect").jsonObject
            val expectedIso = expect.getValue("iso").jsonPrimitive.int
            val expectedTimeNs = (expect.getValue("timeS").jsonPrimitive.double * 1e9).roundToLong()
            val expectedEvDelta = expect.getValue("evDelta").jsonPrimitive.double

            val actual = equivalentExposure(
                autoIso = autoIso,
                autoTimeNs = autoTimeNs,
                targetTimeNs = targetTimeNs,
                isoMin = isoRange[0],
                isoMax = isoRange[1]
            )
            assertEquals(expectedIso, actual.iso, "$id iso")
            assertEquals(expectedTimeNs, actual.timeNs, "$id timeNs")
            assertTrue(
                abs(actual.evDelta - expectedEvDelta) <= tol,
                "$id evDelta: expected $expectedEvDelta ± $tol, got ${actual.evDelta}"
            )
        }
    }
}
