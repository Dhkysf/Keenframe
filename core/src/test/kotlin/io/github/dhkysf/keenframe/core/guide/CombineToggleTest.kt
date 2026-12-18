package io.github.dhkysf.keenframe.core.guide

import kotlin.test.Test
import kotlin.test.assertEquals

class CombineToggleTest {

    @Test
    fun tOff1LevelNullExposureOk() {
        val decision = combine(
            level = null,
            placement = PlacementResult(PlacementStatus.NO_SUBJECT),
            exposure = ExposureResult(ExposureStatus.OK, 0.0)
        )
        assertEquals(true, decision.aligned)
        assertEquals(null, decision.primary)
    }

    @Test
    fun tOff2LevelNullExposureClipped() {
        val decision = combine(
            level = null,
            placement = PlacementResult(PlacementStatus.NO_SUBJECT),
            exposure = ExposureResult(ExposureStatus.HIGHLIGHTS_CLIPPED, -0.6667)
        )
        assertEquals(true, decision.aligned)
        assertEquals(Hint.EV_DOWN, decision.primary)
    }

    @Test
    fun tOff3LevelTiltedExposureNull() {
        val decision = combine(
            level = LevelResult(LevelState.TILTED, Hint.ROTATE_CW),
            placement = PlacementResult(PlacementStatus.NO_SUBJECT),
            exposure = null
        )
        assertEquals(false, decision.aligned)
        assertEquals(Hint.ROTATE_CW, decision.primary)
    }
}
