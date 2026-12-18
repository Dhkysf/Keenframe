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
) {
    override fun toString(): String =
        "ScanHttpRequest(method=$method, url=$url, headers=${headers.keys})"
}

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

fun buildScanRequest(
    provider: ScanProvider,
    model: String,
    effort: String?,
    apiKey: String,
    jpegBase64: String,
    language: String,
    aspect: String,
    zoom: Double,
    zoomMin: Double,
    zoomMax: Double,
    mode: String
): ScanHttpRequest {
    if (provider == ScanProvider.GEMINI) {
        return buildScanRequest(
            model = model,
            thinkingLevel = effort ?: CUSTOM_THINKING_LEVEL,
            apiKey = apiKey,
            jpegBase64 = jpegBase64,
            language = language,
            aspect = aspect,
            zoom = zoom,
            zoomMin = zoomMin,
            zoomMax = zoomMax,
            mode = mode
        )
    }

    val systemText = SCAN_SYSTEM_PROMPT_TEMPLATE.replace("{LANGUAGE}", language)
    val userText = SCAN_USER_TEXT_TEMPLATE
        .replace("{ASPECT}", aspect)
        .replace("{ZOOM}", String.format(Locale.ROOT, "%.1f", zoom))
        .replace("{ZMIN}", String.format(Locale.ROOT, "%.1f", zoomMin))
        .replace("{ZMAX}", String.format(Locale.ROOT, "%.1f", zoomMax))
        .replace("{MODE}", mode)
    val schema = chatScanSchema()

    return when (provider) {
        ScanProvider.OPENAI -> ScanHttpRequest(
            method = "POST",
            url = OPENAI_CHAT_URL,
            headers = mapOf(
                "Content-Type" to "application/json",
                "Authorization" to "Bearer $apiKey"
            ),
            body = buildChatCompletionsBody(model, systemText, userText, jpegBase64, schema) {
                put("max_completion_tokens", SCAN_MAX_OUTPUT_TOKENS)
                put("reasoning_effort", effort ?: ScanProvider.OPENAI.customEffort!!)
            }
        )
        ScanProvider.OPENROUTER -> ScanHttpRequest(
            method = "POST",
            url = OPENROUTER_CHAT_URL,
            headers = mapOf(
                "Content-Type" to "application/json",
                "Authorization" to "Bearer $apiKey",
                "HTTP-Referer" to OPENROUTER_REFERER,
                "X-Title" to OPENROUTER_TITLE
            ),
            body = buildChatCompletionsBody(model, systemText, userText, jpegBase64, schema) {
                put("max_tokens", SCAN_MAX_OUTPUT_TOKENS)
                putJsonObject("reasoning") { put("enabled", false) }
            }
        )
        ScanProvider.ANTHROPIC -> ScanHttpRequest(
            method = "POST",
            url = ANTHROPIC_MESSAGES_URL,
            headers = mapOf(
                "Content-Type" to "application/json",
                "x-api-key" to apiKey,
                "anthropic-version" to ANTHROPIC_VERSION
            ),
            body = buildJsonObject {
                put("model", model)
                put("max_tokens", SCAN_MAX_OUTPUT_TOKENS)
                put("system", systemText)
                putJsonArray("messages") {
                    add(buildJsonObject {
                        put("role", "user")
                        putJsonArray("content") {
                            add(buildJsonObject {
                                put("type", "image")
                                putJsonObject("source") {
                                    put("type", "base64")
                                    put("media_type", "image/jpeg")
                                    put("data", jpegBase64)
                                }
                            })
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", userText)
                            })
                        }
                    })
                }
                putJsonObject("output_config") {
                    put("effort", effort ?: ScanProvider.ANTHROPIC.customEffort!!)
                    putJsonObject("format") {
                        put("type", "json_schema")
                        put("schema", schema)
                    }
                }
            }
        )
        ScanProvider.GEMINI -> error("unreachable")
    }
}

private inline fun buildChatCompletionsBody(
    model: String,
    systemText: String,
    userText: String,
    jpegBase64: String,
    schema: JsonObject,
    extra: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit
): JsonObject = buildJsonObject {
    put("model", model)
    putJsonArray("messages") {
        add(buildJsonObject {
            put("role", "system")
            put("content", systemText)
        })
        add(buildJsonObject {
            put("role", "user")
            putJsonArray("content") {
                add(buildJsonObject {
                    put("type", "text")
                    put("text", userText)
                })
                add(buildJsonObject {
                    put("type", "image_url")
                    putJsonObject("image_url") {
                        put("url", "data:image/jpeg;base64,$jpegBase64")
                    }
                })
            }
        })
    }
    putJsonObject("response_format") {
        put("type", "json_schema")
        putJsonObject("json_schema") {
            put("name", "keenframe_scan")
            put("strict", false)
            put("schema", schema)
        }
    }
    extra()
}

fun buildTestKeyRequest(
    provider: ScanProvider,
    model: String,
    apiKey: String
): ScanHttpRequest = when (provider) {
    ScanProvider.GEMINI -> buildTestKeyRequest(model, apiKey)
    ScanProvider.OPENAI -> ScanHttpRequest(
        method = "GET",
        url = "$OPENAI_MODELS_URL/$model",
        headers = mapOf("Authorization" to "Bearer $apiKey"),
        body = null
    )
    ScanProvider.OPENROUTER -> ScanHttpRequest(
        method = "GET",
        url = OPENROUTER_KEY_URL,
        headers = mapOf("Authorization" to "Bearer $apiKey"),
        body = null
    )
    ScanProvider.ANTHROPIC -> ScanHttpRequest(
        method = "GET",
        url = "$ANTHROPIC_MODELS_URL/$model",
        headers = mapOf(
            "x-api-key" to apiKey,
            "anthropic-version" to ANTHROPIC_VERSION
        ),
        body = null
    )
}

fun ScanHttpRequest.bodyJson(): String? = body?.toString()

fun scanLanguageForLocale(languageCode: String): String =
    if (languageCode.lowercase(Locale.ROOT) in setOf("in", "id")) "Indonesian" else "English"
