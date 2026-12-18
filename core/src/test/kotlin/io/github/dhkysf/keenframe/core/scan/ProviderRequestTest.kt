package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ProviderRequestTest {

    @Test
    fun requestGoldenCases() {
        val root = loadJson("scan/providers/request_golden.json").jsonObject
        for (item in root.getValue("cases").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val input = obj.getValue("input").jsonObject
            val expect = obj.getValue("expect").jsonObject

            val provider = ScanProvider.valueOf(input.getValue("provider").jsonPrimitive.content)
            val effortElem = input.getValue("effort")
            val effort = if (effortElem is JsonNull) null else effortElem.jsonPrimitive.content

            val actual = buildScanRequest(
                provider = provider,
                model = input.getValue("model").jsonPrimitive.content,
                effort = effort,
                apiKey = "<API_KEY>",
                jpegBase64 = "<BASE64_JPEG>",
                language = input.getValue("language").jsonPrimitive.content,
                aspect = input.getValue("aspect").jsonPrimitive.content,
                zoom = input.getValue("zoom").jsonPrimitive.double,
                zoomMin = input.getValue("zoomMin").jsonPrimitive.double,
                zoomMax = input.getValue("zoomMax").jsonPrimitive.double,
                mode = input.getValue("mode").jsonPrimitive.content
            )

            assertEquals(expect.getValue("method").jsonPrimitive.content, actual.method, "$id method")
            assertEquals(expect.getValue("url").jsonPrimitive.content, actual.url, "$id url")
            val expectedHeaders = expect.getValue("headers").jsonObject.mapValues { it.value.jsonPrimitive.content }
            assertEquals(expectedHeaders, actual.headers, "$id headers")
            assertEquals(expect.getValue("body").jsonObject, actual.body, "$id body")
        }
    }

    @Test
    fun testKeyCases() {
        val root = loadJson("scan/providers/request_golden.json").jsonObject
        for (item in root.getValue("test_key").jsonArray) {
            val obj = item.jsonObject
            val id = obj.getValue("id").jsonPrimitive.content
            val input = obj.getValue("input").jsonObject
            val expect = obj.getValue("expect").jsonObject

            val provider = ScanProvider.valueOf(input.getValue("provider").jsonPrimitive.content)
            val actual = buildTestKeyRequest(
                provider = provider,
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

    @Test
    fun chatSchemaMatchesGolden() {
        val root = loadJson("scan/providers/request_golden.json").jsonObject
        assertEquals(root.getValue("chat_schema").jsonObject, chatScanSchema(), "chat_schema")
    }

    @Test
    fun presetsMatchGolden() {
        val root = loadJson("scan/providers/request_golden.json").jsonObject
        val presets = root.getValue("presets").jsonObject
        for ((providerName, presetObj) in presets) {
            val provider = ScanProvider.valueOf(providerName)
            val obj = presetObj.jsonObject

            val fastObj = obj.getValue("FAST").jsonObject
            val fastEffortElem = fastObj.getValue("effort")
            val fastEffort = if (fastEffortElem is JsonNull) null else fastEffortElem.jsonPrimitive.content
            assertEquals(
                ProviderPreset(fastObj.getValue("model").jsonPrimitive.content, fastEffort),
                provider.fast,
                "$providerName FAST"
            )

            val betterObj = obj.getValue("BETTER").jsonObject
            val betterEffortElem = betterObj.getValue("effort")
            val betterEffort = if (betterEffortElem is JsonNull) null else betterEffortElem.jsonPrimitive.content
            assertEquals(
                ProviderPreset(betterObj.getValue("model").jsonPrimitive.content, betterEffort),
                provider.better,
                "$providerName BETTER"
            )
        }
    }
}
