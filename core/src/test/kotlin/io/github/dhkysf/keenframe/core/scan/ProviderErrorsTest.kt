package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.loadJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ProviderErrorsTest {

    @Test
    fun providerErrorCases() {
        val root = loadJson("scan/providers/error_cases.json").jsonObject
        for ((index, item) in root.getValue("cases").jsonArray.withIndex()) {
            val obj = item.jsonObject
            val provider = ScanProvider.valueOf(obj.getValue("provider").jsonPrimitive.content)
            val httpPrim = obj.getValue("http").jsonPrimitive
            val bodyElem = obj.getValue("body")
            val body = if (bodyElem is JsonNull) null else bodyElem.toString()

            val failure = when (val code = httpPrim.intOrNull) {
                null -> when (httpPrim.content) {
                    "OFFLINE" -> HttpFailure.Offline
                    "TIMEOUT" -> HttpFailure.Timeout
                    else -> error("Unexpected http value ${httpPrim.content} at index $index")
                }
                else -> HttpFailure.Status(code, body)
            }

            val expected = obj.getValue("expect").jsonPrimitive.content
            assertEquals(expected, mapScanError(provider, failure), "case #$index ($provider $httpPrim)")
        }
    }
}
