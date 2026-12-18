package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.guide.Box
import io.github.dhkysf.keenframe.core.guide.roundHalfAwayFromZero
import io.github.dhkysf.keenframe.core.guide.snapEv
import io.github.dhkysf.keenframe.core.guide.squareBox
import kotlin.math.max
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

sealed interface ScanOutcome {
    data class Ok(
        val frame: Box?,
        val angle: String,
        val sceneType: String,
        val flash: String,
        val ev: Double,
        val tips: List<String>,
        val confidence: Double,
        val subject: String,
        val warnings: List<String>
    ) : ScanOutcome

    data class Failed(val error: String) : ScanOutcome
}

private val BLOCKED_FINISH_REASONS = setOf("SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST", "IMAGE_SAFETY")
private val VALID_ANGLES = setOf("eye_level", "lower", "higher", "overhead")
private val VALID_SCENE_TYPES = setOf(
    "general", "portrait", "group", "landscape", "food",
    "product", "night", "action", "macro", "document"
)
private val VALID_FLASH = setOf("auto", "off", "on")
private val WHITESPACE_REGEX = Regex("\\s+")

private fun JsonElement?.asJsonNumber(): Double? {
    val prim = this as? JsonPrimitive ?: return null
    if (prim.isString || prim.booleanOrNull != null) return null
    return prim.doubleOrNull?.takeIf { it.isFinite() }
}

private fun JsonElement?.asJsonString(): String? {
    val prim = this as? JsonPrimitive ?: return null
    return if (prim.isString) prim.content else null
}

private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
    if (text.codePointCount(0, text.length) <= maxCodePoints) return text
    val endIndex = text.offsetByCodePoints(0, maxCodePoints - 1)
    return text.substring(0, endIndex) + "\u2026"
}

fun validateScanJson(
    rawJson: String,
    evStep: Double,
    evMin: Double,
    evMax: Double
): ScanOutcome {
    if (rawJson.isBlank()) return ScanOutcome.Failed("EMPTY")
    val element = runCatching { Json.parseToJsonElement(rawJson) }.getOrNull()
        ?: return ScanOutcome.Failed("BAD_JSON")
    return validateScan(element, evStep, evMin, evMax)
}

fun validateScan(
    response: JsonElement,
    evStep: Double,
    evMin: Double,
    evMax: Double
): ScanOutcome {
    val root = response as? JsonObject ?: return ScanOutcome.Failed("EMPTY")
    val candidates = root["candidates"] as? JsonArray
    if (candidates == null || candidates.isEmpty()) {
        val blockReason = (root["promptFeedback"] as? JsonObject)?.get("blockReason").asJsonString()
        return ScanOutcome.Failed(if (!blockReason.isNullOrBlank()) "BLOCKED" else "EMPTY")
    }

    val firstCandidate = candidates[0] as? JsonObject ?: return ScanOutcome.Failed("EMPTY")
    val finishReason = firstCandidate["finishReason"].asJsonString()
    if (finishReason in BLOCKED_FINISH_REASONS) {
        return ScanOutcome.Failed("BLOCKED")
    }

    val parts = ((firstCandidate["content"] as? JsonObject)?.get("parts") as? JsonArray).orEmpty()
    val rawText = buildString {
        for (part in parts) {
            val partObj = part as? JsonObject ?: continue
            val thought = (partObj["thought"] as? JsonPrimitive)?.booleanOrNull == true
            if (!thought) {
                partObj["text"].asJsonString()?.let { append(it) }
            }
        }
    }
    if (rawText.isBlank()) return ScanOutcome.Failed("EMPTY")

    val payload = runCatching { Json.parseToJsonElement(rawText) }.getOrNull() as? JsonObject
        ?: return ScanOutcome.Failed("BAD_JSON")

    val warnings = mutableListOf<String>()

    // Step 4: frame_box_2d
    var frame: Box? = null
    val boxArr = payload["frame_box_2d"] as? JsonArray
    val boxNums = if (boxArr != null && boxArr.size == 4) {
        boxArr.mapNotNull { it.asJsonNumber() }
    } else {
        emptyList()
    }
    if (boxNums.size != 4) {
        warnings += "BAD_BOX"
    } else {
        val ymin = boxNums[0].coerceIn(0.0, SCAN_BOX_SCALE)
        val xmin = boxNums[1].coerceIn(0.0, SCAN_BOX_SCALE)
        val ymax = boxNums[2].coerceIn(0.0, SCAN_BOX_SCALE)
        val xmax = boxNums[3].coerceIn(0.0, SCAN_BOX_SCALE)
        if (ymin >= ymax || xmin >= xmax) {
            warnings += "BAD_BOX"
        } else {
            val l = xmin / SCAN_BOX_SCALE
            val t = ymin / SCAN_BOX_SCALE
            val r = xmax / SCAN_BOX_SCALE
            val b = ymax / SCAN_BOX_SCALE
            val size = max(r - l, b - t)
            if (size > SCAN_KEEP_FRAMING_MAX) {
                warnings += "KEEP_FRAMING"
            } else {
                if (size < SCAN_MIN_BOX_SIZE) {
                    warnings += "BOX_TOO_SMALL"
                }
                frame = squareBox(l, t, r, b)
            }
        }
    }

    // Step 5: angle
    val rawAngle = payload["angle"].asJsonString()
    val angle = if (rawAngle in VALID_ANGLES) {
        rawAngle!!
    } else {
        warnings += "BAD_ANGLE"
        "eye_level"
    }

    // Step 6: scene_type
    val sceneElem = payload["scene_type"]
    val sceneType = if (sceneElem == null || sceneElem is JsonNull) {
        "general"
    } else {
        val rawScene = sceneElem.asJsonString()
        if (rawScene in VALID_SCENE_TYPES) {
            rawScene!!
        } else {
            warnings += "BAD_SCENE"
            "general"
        }
    }

    // Step 7: flash
    val rawFlash = payload["flash"].asJsonString()
    val flash = if (rawFlash in VALID_FLASH) rawFlash!! else "auto"

    // Step 8: exposure_ev
    val rawEv = payload["exposure_ev"].asJsonNumber()
    val ev = if (rawEv == null) {
        warnings += "BAD_EV"
        0.0
    } else {
        snapEv(rawEv.coerceIn(SCAN_EV_MIN, SCAN_EV_MAX), evStep, evMin, evMax)
    }

    // Step 9: tips
    val tips = ((payload["tips"] as? JsonArray).orEmpty())
        .mapNotNull { it.asJsonString() }
        .map { it.trim().split(WHITESPACE_REGEX).joinToString(" ") }
        .filter { it.isNotEmpty() }
        .take(SCAN_MAX_TIPS)
        .map { truncateCodePoints(it, SCAN_TIP_MAX_CODE_POINTS) }

    // Step 10: confidence
    val rawConf = payload["confidence"].asJsonNumber()
    val confidence = if (rawConf == null) {
        warnings += "BAD_CONFIDENCE"
        0.0
    } else {
        roundHalfAwayFromZero(rawConf.coerceIn(0.0, 1.0) * 100.0) / 100.0
    }
    if (confidence < SCAN_LOW_CONFIDENCE) {
        warnings += "LOW_CONFIDENCE"
    }

    // Step 11: subject
    val rawSubject = payload["subject"].asJsonString()?.trim().orEmpty()
    val subject = truncateCodePoints(rawSubject, SCAN_SUBJECT_MAX_CODE_POINTS)

    return ScanOutcome.Ok(
        frame = frame,
        angle = angle,
        sceneType = sceneType,
        flash = flash,
        ev = ev,
        tips = tips,
        confidence = confidence,
        subject = subject,
        warnings = warnings
    )
}
