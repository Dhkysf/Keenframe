package io.github.dhkysf.keenframe.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class FixturesTest {

    @Test
    fun guideFixturesLoadWithExpectedCounts() {
        val level = loadJson("guide/level_cases.json").jsonObject
        assertEquals(10, level.getValue("cases").jsonArray.size)
        assertEquals(7, level.getValue("hysteresis_sequence").jsonArray.size)

        val lowpass = loadJson("guide/lowpass_cases.json").jsonObject
        assertEquals(3, lowpass.getValue("steps").jsonArray.size)

        val placement = loadJson("guide/placement_cases.json").jsonObject
        assertEquals(13, placement.getValue("cases").jsonArray.size)

        val exposure = loadJson("guide/exposure_cases.json").jsonObject
        assertEquals(11, exposure.getValue("cases").jsonArray.size)

        val combine = loadJson("guide/combine_cases.json").jsonObject
        assertEquals(7, combine.getValue("cases").jsonArray.size)
        assertEquals(8, combine.getValue("ready_sequence").jsonArray.size)
    }

    @Test
    fun scanFixturesLoadWithExpectedCounts() {
        val target = loadJson("scan/target_cases.json").jsonObject
        assertEquals(5, target.getValue("square_box").jsonArray.size)
        assertEquals(7, target.getValue("cases").jsonArray.size)

        val requestGolden = loadJson("scan/request_golden.json").jsonObject
        val requestCases = requestGolden.getValue("cases").jsonArray
        assertEquals(2, requestCases.size)
        assertEquals(
            listOf("R01", "R02"),
            requestCases.map { it.jsonObject.getValue("id").jsonPrimitive.content }
        )
        assertTrue(requestGolden["test_key"] is JsonObject)

        val expected = loadJson("scan/expected.json").jsonObject
        val expectedCases = expected.getValue("cases").jsonObject
        assertEquals(13, expectedCases.size)
        for (i in 1..13) {
            val id = "S%02d".format(i)
            assertTrue(expectedCases.containsKey(id), "Missing $id in scan/expected.json")
            loadJson("scan/responses/$id.json")
        }

        val errors = loadJson("scan/error_cases.json").jsonObject
        assertEquals(10, errors.getValue("cases").jsonArray.size)

        val eqExposure = loadJson("scan/equivalent_exposure_cases.json").jsonObject
        assertEquals(5, eqExposure.getValue("cases").jsonArray.size)
    }

    @Test
    fun providerFixturesLoadWithExpectedCounts() {
        val requestGolden = loadJson("scan/providers/request_golden.json").jsonObject
        assertEquals(4, requestGolden.getValue("cases").jsonArray.size)
        assertEquals(3, requestGolden.getValue("test_key").jsonArray.size)

        val expected = loadJson("scan/providers/expected.json").jsonObject
        val expectedCases = expected.getValue("cases").jsonObject
        assertEquals(11, expectedCases.size)
        for (id in expectedCases.keys) {
            loadJson("scan/providers/responses/$id.json")
        }

        val errors = loadJson("scan/providers/error_cases.json").jsonObject
        assertEquals(10, errors.getValue("cases").jsonArray.size)
    }
}
