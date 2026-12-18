package io.github.dhkysf.keenframe.guide

import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import io.github.dhkysf.keenframe.core.guide.EXPOSURE_HISTOGRAM_BINS
import io.github.dhkysf.keenframe.core.guide.ExposureResult
import io.github.dhkysf.keenframe.core.guide.GuideDecision
import io.github.dhkysf.keenframe.core.guide.LevelResult
import io.github.dhkysf.keenframe.core.guide.LevelTracker
import io.github.dhkysf.keenframe.core.guide.PlacementResult
import io.github.dhkysf.keenframe.core.guide.PlacementStatus
import io.github.dhkysf.keenframe.core.guide.ReadyGate
import io.github.dhkysf.keenframe.core.guide.combine
import io.github.dhkysf.keenframe.core.guide.exposure
import io.github.dhkysf.keenframe.core.guide.lumaHistogram
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class GuideConfig(
    val guideEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val exposureEnabled: Boolean = true,
    val evStep: Double = 0.0,
    val evMin: Double = 0.0,
    val evMax: Double = 0.0
)

data class GuideState(
    val level: LevelResult? = null,
    val exposure: ExposureResult? = null,
    val decision: GuideDecision = GuideDecision(aligned = false, primary = null),
    val ready: Boolean = false,
    val rollDeg: Double? = null,
    val orientationDeg: Int? = null
)

class GuideAnalyzer(
    private val gravityProvider: () -> GravityReading?
) : ImageAnalysis.Analyzer {

    @Volatile
    var config: GuideConfig = GuideConfig()

    private val _state = MutableStateFlow(GuideState())
    val state: StateFlow<GuideState> = _state.asStateFlow()

    // Analyzer-thread-only objects
    private val levelTracker = LevelTracker()
    private val readyGate = ReadyGate()
    private val histogram = IntArray(EXPOSURE_HISTOGRAM_BINS)
    private var lastProcessedMs = 0L
    private var fpsWindowStartMs = 0L
    private var fpsFrameCount = 0

    override fun analyze(image: ImageProxy) {
        try {
            val cfg = config
            if (!cfg.guideEnabled) {
                readyGate.update(false, 0L)
                lastProcessedMs = 0L
                fpsWindowStartMs = 0L
                fpsFrameCount = 0
                if (_state.value != GuideState()) {
                    _state.value = GuideState()
                }
                return
            }

            val nowMs = image.imageInfo.timestamp / 1_000_000L
            if (lastProcessedMs != 0L && nowMs >= lastProcessedMs && nowMs - lastProcessedMs < MIN_INTERVAL_MS) {
                return
            }
            if (nowMs < lastProcessedMs) {
                readyGate.update(false, nowMs)
                fpsWindowStartMs = nowMs
                fpsFrameCount = 0
            }
            lastProcessedMs = nowMs

            if (fpsWindowStartMs == 0L) {
                fpsWindowStartMs = nowMs
            }
            fpsFrameCount++
            val elapsedFpsMs = nowMs - fpsWindowStartMs
            if (elapsedFpsMs >= FPS_LOG_INTERVAL_MS) {
                val fps = fpsFrameCount * 1000.0 / elapsedFpsMs
                Log.d("Keenframe", String.format(Locale.ROOT, "guide fps=%.1f", fps))
                fpsWindowStartMs = nowMs
                fpsFrameCount = 0
            }

            val levelResult = if (cfg.levelEnabled) {
                val g = gravityProvider()
                if (g != null) levelTracker.update(g.ax, g.ay, g.az) else levelTracker.update(0.0, 0.0, 0.0)
            } else {
                null
            }

            val exposureResult = if (cfg.exposureEnabled && cfg.evStep > 0.0 && cfg.evMin < cfg.evMax) {
                val yPlane = image.planes[0]
                val crop = image.cropRect
                lumaHistogram(
                    plane = yPlane.buffer,
                    rowStride = yPlane.rowStride,
                    pixelStride = yPlane.pixelStride,
                    cropLeft = crop.left,
                    cropTop = crop.top,
                    cropRight = crop.right,
                    cropBottom = crop.bottom,
                    step = HISTOGRAM_STEP,
                    out = histogram
                )
                exposure(histogram, cfg.evStep, cfg.evMin, cfg.evMax)
            } else {
                null
            }

            val decision = combine(levelResult, NO_SUBJECT_PLACEMENT, exposureResult)
            val ready = readyGate.update(decision.aligned, nowMs)

            _state.value = GuideState(
                level = levelResult,
                exposure = exposureResult,
                decision = decision,
                ready = ready,
                rollDeg = levelResult?.roll,
                orientationDeg = levelResult?.orientation
            )
        } finally {
            image.close()
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 66L
        const val FPS_LOG_INTERVAL_MS = 5000L
        const val HISTOGRAM_STEP = 4
        val NO_SUBJECT_PLACEMENT = PlacementResult(PlacementStatus.NO_SUBJECT)
    }
}
