package io.github.dhkysf.keenframe.core.scan

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

const val SCAN_SYSTEM_PROMPT_TEMPLATE: String =
    "You are Keenframe, a photography coach inside a phone camera app. You see one preview frame from the user's camera. Choose the single best photo the user can take from where they stand by turning the phone and zooming. Return only JSON that matches the schema.\n" +
        "Rules:\n" +
        "- frame_box_2d is the crop to shoot, as [ymin, xmin, ymax, xmax] normalized to 0-1000 on this image. Give it the same aspect ratio as the image (equal width and height in normalized units) and keep it inside the image. If the current framing is already the best, return [0, 0, 1000, 1000].\n" +
        "- Prefer the rule of thirds, a clean background, a straight horizon, and space in front of faces and moving subjects.\n" +
        "- angle: where the phone should be relative to the subject: eye_level, lower, higher, or overhead.\n" +
        "- scene_type: the closest type from the list.\n" +
        "- exposure_ev: exposure compensation from -2 to 2; 0 if the exposure is fine.\n" +
        "- tips: at most 3 concrete actions for this scene, each under 90 characters. No generic advice.\n" +
        "- Never identify real people or guess personal attributes. Call people \"person\" or \"people\".\n" +
        "- confidence: from 0 to 1, how sure you are that your framing is clearly better than the current one.\n" +
        "- Write scene, subject, and tips in {LANGUAGE}."

const val SCAN_USER_TEXT_TEMPLATE: String =
    "Aspect ratio {ASPECT}. Current zoom {ZOOM}x, zoom range {ZMIN}x to {ZMAX}x. Composition mode: {MODE}."

val SCAN_RESPONSE_SCHEMA: JsonObject = buildJsonObject {
    put("type", "object")
    putJsonObject("properties") {
        putJsonObject("scene") {
            put("type", "string")
            put("description", "Short scene description, max 60 characters.")
        }
        putJsonObject("subject") {
            put("type", "string")
            put("description", "Main subject, max 60 characters. Empty if none.")
        }
        putJsonObject("scene_type") {
            put("type", "string")
            putJsonArray("enum") {
                listOf(
                    "general", "portrait", "group", "landscape", "food",
                    "product", "night", "action", "macro", "document"
                ).forEach { add(it) }
            }
        }
        putJsonObject("frame_box_2d") {
            put("type", "array")
            putJsonObject("items") {
                put("type", "integer")
            }
            put("minItems", 4)
            put("maxItems", 4)
            put("description", "Best crop as [ymin, xmin, ymax, xmax], each 0-1000.")
        }
        putJsonObject("angle") {
            put("type", "string")
            putJsonArray("enum") {
                listOf("eye_level", "lower", "higher", "overhead").forEach { add(it) }
            }
        }
        putJsonObject("exposure_ev") {
            put("type", "number")
            put("description", "Exposure compensation, -2 to 2.")
        }
        putJsonObject("flash") {
            put("type", "string")
            putJsonArray("enum") {
                listOf("auto", "off", "on").forEach { add(it) }
            }
        }
        putJsonObject("tips") {
            put("type", "array")
            putJsonObject("items") {
                put("type", "string")
            }
            put("maxItems", 3)
        }
        putJsonObject("confidence") {
            put("type", "number")
            put("description", "0 to 1.")
        }
    }
    put(
        "required",
        buildJsonArray {
            listOf(
                "scene", "subject", "scene_type", "frame_box_2d",
                "angle", "exposure_ev", "flash", "tips", "confidence"
            ).forEach { add(it) }
        }
    )
}

private fun stripItemBounds(element: JsonElement): JsonElement = when (element) {
    is JsonObject -> JsonObject(
        element.filterKeys { it != "minItems" && it != "maxItems" }
            .mapValues { (_, v) -> stripItemBounds(v) }
    )
    is JsonArray -> JsonArray(element.map(::stripItemBounds))
    else -> element
}

fun chatScanSchema(): JsonObject {
    val stripped = stripItemBounds(SCAN_RESPONSE_SCHEMA) as JsonObject
    return JsonObject(stripped + ("additionalProperties" to JsonPrimitive(false)))
}
