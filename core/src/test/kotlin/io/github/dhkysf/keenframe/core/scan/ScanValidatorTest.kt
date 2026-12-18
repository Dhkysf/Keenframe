package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.guide.Box
import io.github.dhkysf.keenframe.core.loadJson
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ScanValidatorTest {

    @Test
    fun validatorCases() {
        val root = loadJson("scan/expected.json").jsonObject
        val tol = root.getValue("tolerance").jsonPrimitive.double
        val cases = root.getValue("cases").jsonObject

        for ((id, item) in cases) {
            val expect = item.jsonObject.getValue("expect").jsonObject
            val response = loadJson("scan/responses/$id.json")
            val actual = validateScan(response, 1.0 / 6.0, -2.0, 2.0)

            if (expect.getValue("ok").jsonPrimitive.boolean) {
                val ok = assertIs<ScanOutcome.Ok>(actual, "$id expected Ok")
                val frameElem = expect.getValue("frame")
                if (frameElem is JsonNull) {
                    assertNull(ok.frame, "$id frame")
                } else {
                    val arr = frameElem.jsonArray.map { it.jsonPrimitive.double }
                    val expectedBox = Box(arr[0], arr[1], arr[2], arr[3])
                    val actualBox = assertNotNull(ok.frame, "$id frame")
                    assertTrue(abs(actualBox.l - expectedBox.l) <= tol, "$id frame.l: ${actualBox.l} vs ${expectedBox.l}")
                    assertTrue(abs(actualBox.t - expectedBox.t) <= tol, "$id frame.t: ${actualBox.t} vs ${expectedBox.t}")
                    assertTrue(abs(actualBox.r - expectedBox.r) <= tol, "$id frame.r: ${actualBox.r} vs ${expectedBox.r}")
                    assertTrue(abs(actualBox.b - expectedBox.b) <= tol, "$id frame.b: ${actualBox.b} vs ${expectedBox.b}")
                }

                assertEquals(expect.getValue("angle").jsonPrimitive.content, ok.angle, "$id angle")
                assertEquals(expect.getValue("sceneType").jsonPrimitive.content, ok.sceneType, "$id sceneType")
                assertEquals(expect.getValue("flash").jsonPrimitive.content, ok.flash, "$id flash")

                val expectedEv = expect.getValue("ev").jsonPrimitive.double
                assertTrue(abs(ok.ev - expectedEv) <= tol, "$id ev: ${ok.ev} vs $expectedEv")

                val expectedTips = expect.getValue("tips").jsonArray.map { it.jsonPrimitive.content }
                assertEquals(expectedTips, ok.tips, "$id tips")

                val expectedConf = expect.getValue("confidence").jsonPrimitive.double
                assertTrue(abs(ok.confidence - expectedConf) <= tol, "$id confidence: ${ok.confidence} vs $expectedConf")

                assertEquals(expect.getValue("subject").jsonPrimitive.content, ok.subject, "$id subject")

                val expectedWarnings = expect.getValue("warnings").jsonArray.map { it.jsonPrimitive.content }
                assertEquals(expectedWarnings, ok.warnings, "$id warnings")
            } else {
                val failed = assertIs<ScanOutcome.Failed>(actual, "$id expected Failed")
                assertEquals(expect.getValue("error").jsonPrimitive.content, failed.error, "$id error")
            }
        }
    }

    @Test
    fun evWithStepOneThird() {
        val root = loadJson("scan/expected.json").jsonObject
        val tol = root.getValue("tolerance").jsonPrimitive.double
        val cases = root.getValue("ev_with_step_1_3").jsonObject

        for ((id, evElem) in cases) {
            val response = loadJson("scan/responses/$id.json")
            val ok = assertIs<ScanOutcome.Ok>(validateScan(response, 1.0 / 3.0, -2.0, 2.0), "$id expected Ok")
            val expectedEv = evElem.jsonPrimitive.double
            assertTrue(abs(ok.ev - expectedEv) <= tol, "$id ev: ${ok.ev} vs $expectedEv")
        }
    }
}
