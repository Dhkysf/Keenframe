package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.manual.equivalentExposure
import io.github.dhkysf.keenframe.core.manual.nearestStop
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val ACTION_TARGET_SHUTTER_NS = 2_000_000L
const val NIGHT_TARGET_SHUTTER_NS = 66_666_667L
const val SCENE_PRESET_EV_DELTA_WARN = 0.5

data class SceneManualPreset(
    val iso: Int,
    val exposureNs: Long,
    val evDelta: Double,
    val bracePhone: Boolean
)

fun sceneTargetShutterNs(sceneType: String): Long? = when (sceneType) {
    "action" -> ACTION_TARGET_SHUTTER_NS
    "night" -> NIGHT_TARGET_SHUTTER_NS
    else -> null
}

fun computeSceneManualPreset(
    sceneType: String,
    autoIso: Int?,
    autoExposureNs: Long?,
    isoStops: List<Int>,
    shutterStopsNs: List<Long>
): SceneManualPreset? {
    val targetNs = sceneTargetShutterNs(sceneType) ?: return null
    if (autoIso == null || autoIso <= 0 || autoExposureNs == null || autoExposureNs <= 0L) return null
    if (isoStops.isEmpty() || shutterStopsNs.isEmpty()) return null

    val snappedTarget = nearestStop(targetNs.toDouble(), shutterStopsNs.map { it.toDouble() }).roundToLong()
    val eq = equivalentExposure(
        autoIso = autoIso,
        autoTimeNs = autoExposureNs,
        targetTimeNs = snappedTarget,
        isoMin = isoStops.min(),
        isoMax = isoStops.max()
    )
    val snappedIso = nearestStop(eq.iso.toDouble(), isoStops.map { it.toDouble() }).roundToInt()
    return SceneManualPreset(
        iso = snappedIso,
        exposureNs = snappedTarget,
        evDelta = eq.evDelta,
        bracePhone = sceneType == "night"
    )
}
