package io.github.dhkysf.keenframe.core.scan

import java.util.Locale
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

data class ScanHttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String>,
    val body: JsonObject?
)

fun buildScanRequest(
    model: String,
    thinkingLevel: String,
    apiKey: String,
    jpegBase64: String,
    language: String,
    aspect: String,
    zoom: Double,
    zoomMin: Double,
    zoomMax: Double,
    mode: String
): ScanHttpRequest {
    val systemText = SCAN_SYSTEM_PROMPT_TEMPLATE.replace("{LANGUAGE}", language)
    val userText = SCAN_USER_TEXT_TEMPLATE
        .replace("{ASPECT}", aspect)
        .replace("{ZOOM}", String.format(Locale.ROOT, "%.1f", zoom))
        .replace("{ZMIN}", String.format(Locale.ROOT, "%.1f", zoomMin))
        .replace("{ZMAX}", String.format(Locale.ROOT, "%.1f", zoomMax))
        .replace("{MODE}", mode)

    val body = buildJsonObject {
        putJsonObject("systemInstruction") {
            putJsonArray("parts") {
                add(buildJsonObject { put("text", systemText) })
            }
        }
        putJsonArray("contents") {
            add(buildJsonObject {
                put("role", "user")
                putJsonArray("parts") {
                    add(buildJsonObject {
                        putJsonObject("inlineData") {
                            put("mimeType", "image/jpeg")
                            put("data", jpegBase64)
                        }
                    })
                    add(buildJsonObject { put("text", userText) })
                }
            })
        }
        putJsonObject("generationConfig") {
            put("responseMimeType", "application/json")
            put("responseJsonSchema", SCAN_RESPONSE_SCHEMA)
            put("maxOutputTokens", SCAN_MAX_OUTPUT_TOKENS)
            putJsonObject("thinkingConfig") {
                put("thinkingLevel", thinkingLevel)
            }
        }
    }

    return ScanHttpRequest(
        method = "POST",
        url = "$SCAN_BASE_URL/$model:generateContent",
        headers = mapOf(
            "Content-Type" to "application/json",
            "x-goog-api-key" to apiKey
        ),
        body = body
    )
}

fun buildTestKeyRequest(
    model: String,
    apiKey: String
): ScanHttpRequest = ScanHttpRequest(
    method = "GET",
    url = "$SCAN_BASE_URL/$model",
    headers = mapOf("x-goog-api-key" to apiKey),
    body = null
)

fun ScanHttpRequest.bodyJson(): String? = body?.toString()

fun scanLanguageForLocale(languageCode: String): String =
    if (languageCode.lowercase(Locale.ROOT) in setOf("in", "id")) "Indonesian" else "English"
