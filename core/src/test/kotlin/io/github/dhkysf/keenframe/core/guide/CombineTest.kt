package io.github.dhkysf.keenframe.core.guide

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

class CombineTest {

    @Test
    fun combineCases() {
        val root = loadJson("guide/combine_cases.json").jsonObject
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content

            val levelObj = obj.getValue("level").jsonObject
            val level = LevelResult(
                state = LevelState.valueOf(levelObj.getValue("state").jsonPrimitive.content),
                hint = levelObj["hint"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            )

            val placeObj = obj.getValue("placement").jsonObject
            val placement = PlacementResult(
                status = PlacementStatus.valueOf(placeObj.getValue("status").jsonPrimitive.content),
                hint = placeObj["hint"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            )

            val expObj = obj.getValue("exposure").jsonObject
            val exposure = ExposureResult(
                status = ExposureStatus.valueOf(expObj.getValue("status").jsonPrimitive.content),
                ev = expObj.getValue("ev").jsonPrimitive.double
            )

            val expect = obj.getValue("expect").jsonObject
            val actual = combine(level, placement, exposure)
            assertEquals(expect.getValue("aligned").jsonPrimitive.boolean, actual.aligned, "$id aligned")
            val expectedPrimary = expect["primary"]?.jsonPrimitive?.contentOrNull?.let { Hint.valueOf(it) }
            assertEquals(expectedPrimary, actual.primary, "$id primary")
        }
    }

    @Test
    fun readySequence() {
        val root = loadJson("guide/combine_cases.json").jsonObject
        val gate = ReadyGate()
        root.getValue("ready_sequence").jsonArray.forEachIndexed { index, item ->
            val obj = item.jsonObject
            val tMs = obj.getValue("t_ms").jsonPrimitive.long
            val aligned = obj.getValue("aligned").jsonPrimitive.boolean
            val expectedReady = obj.getValue("ready").jsonPrimitive.boolean
            assertEquals(expectedReady, gate.update(aligned, tMs), "ready[$index] at t=$tMs")
        }
    }
}
