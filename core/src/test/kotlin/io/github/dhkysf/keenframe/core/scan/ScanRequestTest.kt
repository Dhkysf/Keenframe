package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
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

    @Test
    fun toStringRedactsHeadersAndBody() {
        val secretKey = "test-secret-123"
        val secretBody = "secret-image-body"
        for (provider in ScanProvider.entries) {
            val scanReq = buildScanRequest(
                provider = provider,
                model = provider.fast.modelId,
                effort = provider.fast.effort,
                apiKey = secretKey,
                jpegBase64 = secretBody,
                language = "English",
                aspect = "3:4",
                zoom = 1.0,
                zoomMin = 1.0,
                zoomMax = 4.0,
                mode = "thirds"
            )
            val testReq = buildTestKeyRequest(
                provider = provider,
                model = provider.fast.modelId,
                apiKey = secretKey
            )
            for (req in listOf(scanReq, testReq)) {
                val str = req.toString()
                assertFalse(str.contains(secretKey), "${provider.name} toString leaked key")
                assertFalse(str.contains(secretBody), "${provider.name} toString leaked body")
                assertTrue(str.contains(req.method), "${provider.name} toString missing method")
                assertTrue(str.contains(req.url), "${provider.name} toString missing url")
                for (headerKey in req.headers.keys) {
                    assertTrue(str.contains(headerKey), "${provider.name} toString missing header $headerKey")
                }
            }
        }
    }
}
