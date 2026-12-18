package io.github.dhkysf.keenframe.core.guide

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TargetFrameTest {

    @Test
    fun squareBoxCases() {
        val root = loadJson("scan/target_cases.json").jsonObject
        val tol = root.getValue("tolerance").jsonPrimitive.double
        for ((index, item) in root.getValue("square_box").jsonArray.withIndex()) {
            val obj = item.jsonObject
            val input = obj.getValue("in").jsonArray.map { it.jsonPrimitive.double }
            val out = obj.getValue("out").jsonArray.map { it.jsonPrimitive.double }
            val actual = squareBox(input[0], input[1], input[2], input[3])
            assertTrue(abs(actual.l - out[0]) <= tol, "square_box #$index l: ${actual.l} vs ${out[0]}")
            assertTrue(abs(actual.t - out[1]) <= tol, "square_box #$index t: ${actual.t} vs ${out[1]}")
            assertTrue(abs(actual.r - out[2]) <= tol, "square_box #$index r: ${actual.r} vs ${out[2]}")
            assertTrue(abs(actual.b - out[3]) <= tol, "square_box #$index b: ${actual.b} vs ${out[3]}")
        }
    }

    @Test
    fun targetCases() {
        val root = loadJson("scan/target_cases.json").jsonObject
        val fov = root.getValue("fov").jsonObject
        val hfov1 = fov.getValue("hfov1").jsonPrimitive.double
        val vfov1 = fov.getValue("vfov1").jsonPrimitive.double
        val tol = root.getValue("tolerance").jsonPrimitive.double
        val tolDeg = root.getValue("tolerance_deg").jsonPrimitive.double

        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val boxArr = obj.getValue("box").jsonArray.map { it.jsonPrimitive.double }
            val box = Box(boxArr[0], boxArr[1], boxArr[2], boxArr[3])
            val createZoom = obj.getValue("createZoom").jsonPrimitive.double
            val turnRightDeg = obj.getValue("turnRightDeg").jsonPrimitive.double
            val tiltDownDeg = obj.getValue("tiltDownDeg").jsonPrimitive.double
            val zoom = obj.getValue("zoom").jsonPrimitive.double
            val zoomRange = obj.getValue("zoomRange").jsonArray.map { it.jsonPrimitive.double }

            val target = targetFromBox(box, hfov1, vfov1, createZoom)
            obj["expectTarget"]?.jsonObject?.let { expT ->
                assertTrue(abs(target.yawDeg - expT.getValue("yaw").jsonPrimitive.double) <= tolDeg, "$id yaw")
                assertTrue(abs(target.pitchDeg - expT.getValue("pitch").jsonPrimitive.double) <= tolDeg, "$id pitch")
                assertTrue(abs(target.halfDeg - expT.getValue("half").jsonPrimitive.double) <= tolDeg, "$id half")
            }

            val tracked = target.track(turnRightDeg, tiltDownDeg)
            val guide = guideToTarget(tracked, hfov1, vfov1, zoom, zoomRange[0], zoomRange[1])
            val expect = obj.getValue("expect").jsonObject

            assertTrue(abs(guide.cx - expect.getValue("cx").jsonPrimitive.double) <= tol, "$id cx")
            assertTrue(abs(guide.cy - expect.getValue("cy").jsonPrimitive.double) <= tol, "$id cy")
            assertTrue(abs(guide.size - expect.getValue("size").jsonPrimitive.double) <= tol, "$id size")
            assertTrue(abs(guide.zoomNeeded - expect.getValue("zoomNeeded").jsonPrimitive.double) <= tol, "$id zoomNeeded")
            assertTrue(abs(guide.zoomTarget - expect.getValue("zoomTarget").jsonPrimitive.double) <= tol, "$id zoomTarget")
            val expectedHint = expect["hint"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            assertEquals(expectedHint, guide.hint, "$id hint")
            assertEquals(expect.getValue("aligned").jsonPrimitive.boolean, guide.aligned, "$id aligned")
        }
    }

    @Test
    fun targetExpiredCases() {
        assertFalse(targetExpired(19_999L, AngularTarget(10.0, 0.0, 5.0)), "19999 ms, yaw 10")
        assertTrue(targetExpired(20_001L, AngularTarget(0.0, 0.0, 5.0)), "20001 ms")
        assertTrue(targetExpired(0L, AngularTarget(46.0, 0.0, 5.0)), "yaw 46")
        assertTrue(targetExpired(0L, AngularTarget(0.0, 45.1, 5.0)), "pitch +45.1")
        assertTrue(targetExpired(0L, AngularTarget(0.0, -45.1, 5.0)), "pitch -45.1")
        assertFalse(targetExpired(0L, AngularTarget(0.0, 45.0, 5.0)), "pitch +45.0")
        assertFalse(targetExpired(0L, AngularTarget(0.0, -45.0, 5.0)), "pitch -45.0")
        assertFalse(targetExpired(0L, AngularTarget(0.0, 44.9, 5.0)), "pitch +44.9")
        assertFalse(targetExpired(0L, AngularTarget(0.0, -44.9, 5.0)), "pitch -44.9")
    }

    @Test
    fun targetGuideAsPlacement() {
        val alignedGuide = TargetGuide(0.5, 0.5, 0.3, 1.0, 1.0, hint = null, aligned = true)
        assertEquals(PlacementResult(PlacementStatus.ON_POINT, hint = null), alignedGuide.asPlacement())
        assertEquals(GuideDecision(aligned = true, primary = null), combine(null, alignedGuide.asPlacement(), null))

        val zoomInGuide = TargetGuide(0.5, 0.5, 0.3, 2.5, 2.5, hint = Hint.ZOOM_IN, aligned = false)
        assertEquals(PlacementResult(PlacementStatus.OFF_POINT, hint = Hint.ZOOM_IN), zoomInGuide.asPlacement())
        assertEquals(GuideDecision(aligned = false, primary = Hint.ZOOM_IN), combine(null, zoomInGuide.asPlacement(), null))

        val moveCloserGuide = TargetGuide(0.5, 0.5, 0.1, 12.0, 10.0, hint = Hint.MOVE_CLOSER, aligned = false)
        assertEquals(PlacementResult(PlacementStatus.OFF_POINT, hint = Hint.MOVE_CLOSER), moveCloserGuide.asPlacement())
    }
}
