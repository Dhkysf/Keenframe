package io.github.dhkysf.keenframe.core.scan

import io.github.dhkysf.keenframe.core.manual.ISO_LADDER
import io.github.dhkysf.keenframe.core.manual.SHUTTER_LADDER_NS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScenePresetsTest {

    private val isoStops = ISO_LADDER.filter { it in 50..3200 }
    private val shutterStops = SHUTTER_LADDER_NS.filter { it in 125_000L..1_000_000_000L }

    @Test
    fun actionPresetComputesFastShutter() {
        val preset = computeSceneManualPreset(
            sceneType = "action",
            autoIso = 200,
            autoExposureNs = 16_666_667L,
            isoStops = isoStops,
            shutterStopsNs = shutterStops
        )
        assertNotNull(preset)
        assertEquals(2_000_000L, preset.exposureNs)
        assertEquals(1600, preset.iso)
        assertFalse(preset.bracePhone)
    }

    @Test
    fun nightPresetComputesSlowShutterAndBraceTip() {
        val preset = computeSceneManualPreset(
            sceneType = "night",
            autoIso = 800,
            autoExposureNs = 33_333_333L,
            isoStops = isoStops,
            shutterStopsNs = shutterStops
        )
        assertNotNull(preset)
        assertEquals(66_666_667L, preset.exposureNs)
        assertEquals(400, preset.iso)
        assertTrue(preset.bracePhone)
    }

    @Test
    fun clampedDarkerAndBrighterReportEvDelta() {
        val darker = computeSceneManualPreset(
            sceneType = "action",
            autoIso = 1600,
            autoExposureNs = 33_333_333L,
            isoStops = isoStops,
            shutterStopsNs = shutterStops
        )
        assertNotNull(darker)
        assertEquals(3200, darker.iso)
        assertTrue(darker.evDelta >= SCENE_PRESET_EV_DELTA_WARN)

        val brighter = computeSceneManualPreset(
            sceneType = "night",
            autoIso = 50,
            autoExposureNs = 8_000_000L,
            isoStops = isoStops,
            shutterStopsNs = shutterStops
        )
        assertNotNull(brighter)
        assertEquals(50, brighter.iso)
        assertTrue(brighter.evDelta <= -SCENE_PRESET_EV_DELTA_WARN)
    }

    @Test
    fun nonPresetScenesAndMissingAutoReturnNull() {
        assertNull(computeSceneManualPreset("portrait", 100, 16_666_667L, isoStops, shutterStops))
        assertNull(computeSceneManualPreset("general", 100, 16_666_667L, isoStops, shutterStops))
        assertNull(computeSceneManualPreset("action", null, 16_666_667L, isoStops, shutterStops))
        assertNull(computeSceneManualPreset("night", 100, null, isoStops, shutterStops))
    }
}
