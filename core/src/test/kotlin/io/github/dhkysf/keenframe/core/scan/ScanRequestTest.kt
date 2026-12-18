package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ScanRequestTest {

    @Test
    fun requestGoldenCases() {
        val root = loadJson("scan/request_golden.json").jsonObject
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val input = obj.getValue("input").jsonObject
            val expect = obj.getValue("expect").jsonObject

            val actual = buildScanRequest(
                model = input.getValue("model").jsonPrimitive.content,
                thinkingLevel = input.getValue("thinkingLevel").jsonPrimitive.content,
                apiKey = "<API_KEY>",
                jpegBase64 = "<BASE64_JPEG>",
                language = input.getValue("language").jsonPrimitive.content,
                aspect = input.getValue("aspect").jsonPrimitive.content,
                zoom = input.getValue("zoom").jsonPrimitive.double,
                zoomMin = input.getValue("zoomMin").jsonPrimitive.double,
                zoomMax = input.getValue("zoomMax").jsonPrimitive.double,
                mode = input.getValue("mode").jsonPrimitive.content
            )

            assertEquals("POST", actual.method, "$id method")
            assertEquals(expect.getValue("url").jsonPrimitive.content, actual.url, "$id url")
            val expectedHeaders = expect.getValue("headers").jsonObject.mapValues { it.value.jsonPrimitive.content }
            assertEquals(expectedHeaders, actual.headers, "$id headers")
            assertEquals(expect.getValue("body").jsonObject, actual.body, "$id body")
        }
    }

    @Test
    fun testKeyCase() {
        val root = loadJson("scan/request_golden.json").jsonObject
        val testKey = root.getValue("test_key").jsonObject
        val id = testKey.getValue("id").jsonPrimitive.content
        val input = testKey.getValue("input").jsonObject
        val expect = testKey.getValue("expect").jsonObject

        val actual = buildTestKeyRequest(
            model = input.getValue("model").jsonPrimitive.content,
            apiKey = "<API_KEY>"
        )

        assertEquals(expect.getValue("method").jsonPrimitive.content, actual.method, "$id method")
        assertEquals(expect.getValue("url").jsonPrimitive.content, actual.url, "$id url")
        val expectedHeaders = expect.getValue("headers").jsonObject.mapValues { it.value.jsonPrimitive.content }
        assertEquals(expectedHeaders, actual.headers, "$id headers")
        assertNull(actual.body, "$id body")
    }
}
