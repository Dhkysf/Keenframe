package io.github.dhkysf.keenframe.guide

import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import io.github.dhkysf.keenframe.BuildConfig
import io.github.dhkysf.keenframe.core.guide.AngularTarget
import io.github.dhkysf.keenframe.core.guide.Box
import io.github.dhkysf.keenframe.core.guide.Composition
import io.github.dhkysf.keenframe.core.guide.EXPOSURE_HISTOGRAM_BINS
import io.github.dhkysf.keenframe.core.guide.ExposureResult
import io.github.dhkysf.keenframe.core.guide.GuideDecision
import io.github.dhkysf.keenframe.core.guide.LevelResult
import io.github.dhkysf.keenframe.core.guide.LevelTracker
import io.github.dhkysf.keenframe.core.guide.PlacementResult
import io.github.dhkysf.keenframe.core.guide.PlacementStatus
import io.github.dhkysf.keenframe.core.guide.ReadyGate
import io.github.dhkysf.keenframe.core.guide.SUBJECT_FACE_MIN_AREA
import io.github.dhkysf.keenframe.core.guide.SUBJECT_OBJECT_MIN_AREA
import io.github.dhkysf.keenframe.core.guide.SubjectSmoother
import io.github.dhkysf.keenframe.core.guide.TargetGuide
import io.github.dhkysf.keenframe.core.guide.asPlacement
import io.github.dhkysf.keenframe.core.guide.combine
import io.github.dhkysf.keenframe.core.guide.exposure
import io.github.dhkysf.keenframe.core.guide.guideToTarget
import io.github.dhkysf.keenframe.core.guide.lumaHistogram
import io.github.dhkysf.keenframe.core.guide.mapToDisplay
import io.github.dhkysf.keenframe.core.guide.placement
import io.github.dhkysf.keenframe.core.guide.targetExpired
import io.github.dhkysf.keenframe.core.guide.track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class TargetSource {
    SCAN,
    USER
}

data class ActiveTarget(
    val target: AngularTarget,
    val createdAtMs: Long,
    val source: TargetSource,
    val isBackCamera: Boolean,
    val subjectAnchor: AngularTarget? = null
)

data class GuideConfig(
    val guideEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val exposureEnabled: Boolean = true,
    val subjectEnabled: Boolean = true,
    val composition: Composition = Composition.THIRDS,
    val mirrorFront: Boolean = false,
    val evStep: Double = 0.0,
    val evMin: Double = 0.0,
    val evMax: Double = 0.0,
    val activeTarget: ActiveTarget? = null,
    val hfov1Deg: Double = 53.0,
    val vfov1Deg: Double = 67.3,
    val zoomRatio: Double = 1.0,
    val zoomMin: Double = 1.0,
    val zoomMax: Double = 1.0
)

data class GuideState(
    val level: LevelResult? = null,
    val exposure: ExposureResult? = null,
    val subjectBox: Box? = null,
    val placement: PlacementResult = PlacementResult(PlacementStatus.NO_SUBJECT),
    val targetGuide: TargetGuide? = null,
    val targetSubjectX: Double? = null,
    val targetSubjectY: Double? = null,
    val decision: GuideDecision = GuideDecision(aligned = false, primary = null),
    val ready: Boolean = false,
    val rollDeg: Double? = null,
    val orientationDeg: Int? = null
)

class GuideAnalyzer(
    private val gravityProvider: () -> GravityReading?,
    private val gyroProvider: () -> GyroAngles = { GyroAngles() },
    private val onTargetExpired: (ActiveTarget) -> Unit = {}
) : ImageAnalysis.Analyzer {

    @Volatile
    var config: GuideConfig = GuideConfig()

    private val _state = MutableStateFlow(GuideState())
    val state: StateFlow<GuideState> = _state.asStateFlow()

    private val objectDetector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
            .build()
    )
    private val faceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.1f)
            .build()
    )
    private var closed = false

    // Analyzer-thread-only objects
    private val levelTracker = LevelTracker()
    private val subjectSmoother = SubjectSmoother()
    private val readyGate = ReadyGate()
    private val histogram = IntArray(EXPOSURE_HISTOGRAM_BINS)
    private var lastProcessedMs = 0L
    private var fpsWindowStartMs = 0L
    private var fpsFrameCount = 0
    private var lastDetectErrorLogMs = 0L
    private var lastMirrorFront: Boolean? = null

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        try {
            val cfg = config
            if (!cfg.guideEnabled) {
                readyGate.update(false, 0L)
                subjectSmoother.reset()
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
                subjectSmoother.reset()
                fpsWindowStartMs = nowMs
                fpsFrameCount = 0
            }
            lastProcessedMs = nowMs

            if (lastMirrorFront != cfg.mirrorFront) {
                subjectSmoother.reset()
                lastMirrorFront = cfg.mirrorFront
            }

            if (fpsWindowStartMs == 0L) {
                fpsWindowStartMs = nowMs
            }
            fpsFrameCount++
            val elapsedFpsMs = nowMs - fpsWindowStartMs
            if (elapsedFpsMs >= FPS_LOG_INTERVAL_MS) {
                if (BuildConfig.DEBUG) {
                    val fps = fpsFrameCount * 1000.0 / elapsedFpsMs
                    Log.d("Keenframe", String.format(Locale.ROOT, "guide fps=%.1f", fps))
                }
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

            val smoothedBox: Box?
            val placementResult: PlacementResult
            val targetGuide: TargetGuide?
            val targetSubjectX: Double?
            val targetSubjectY: Double?
            val active = cfg.activeTarget?.takeIf { it.isBackCamera == !cfg.mirrorFront }
            if (active != null) {
                subjectSmoother.reset()
                val angles = gyroProvider()
                val tracked = active.target.track(angles.turnRightDeg, angles.tiltDownDeg)
                val ageMs = SystemClock.elapsedRealtime() - active.createdAtMs
                if (targetExpired(ageMs, tracked)) {
                    onTargetExpired(active)
                    targetGuide = null
                    targetSubjectX = null
                    targetSubjectY = null
                    smoothedBox = null
                    placementResult = NO_SUBJECT_PLACEMENT
                } else {
                    val guide = guideToTarget(
                        target = tracked,
                        hfov1Deg = cfg.hfov1Deg,
                        vfov1Deg = cfg.vfov1Deg,
                        zoom = cfg.zoomRatio,
                        zoomMin = cfg.zoomMin,
                        zoomMax = cfg.zoomMax
                    )
                    val subjectGuide = active.subjectAnchor?.let { anchor ->
                        guideToTarget(
                            target = anchor.track(angles.turnRightDeg, angles.tiltDownDeg),
                            hfov1Deg = cfg.hfov1Deg,
                            vfov1Deg = cfg.vfov1Deg,
                            zoom = cfg.zoomRatio,
                            zoomMin = cfg.zoomMin,
                            zoomMax = cfg.zoomMax
                        )
                    }
                    targetGuide = guide
                    targetSubjectX = subjectGuide?.cx
                    targetSubjectY = subjectGuide?.cy
                    smoothedBox = null
                    placementResult = guide.asPlacement()
                }
            } else {
                targetGuide = null
                targetSubjectX = null
                targetSubjectY = null
                if (cfg.subjectEnabled) {
                    val chosen = detectSubject(image, cfg.mirrorFront, nowMs)
                    smoothedBox = subjectSmoother.update(chosen, nowMs)
                    placementResult = placement(smoothedBox, cfg.composition)
                } else {
                    subjectSmoother.reset()
                    smoothedBox = null
                    placementResult = NO_SUBJECT_PLACEMENT
                }
            }

            val decision = combine(levelResult, placementResult, exposureResult)
            val ready = readyGate.update(decision.aligned, nowMs)

            _state.value = GuideState(
                level = levelResult,
                exposure = exposureResult,
                subjectBox = smoothedBox,
                placement = placementResult,
                targetGuide = targetGuide,
                targetSubjectX = targetSubjectX,
                targetSubjectY = targetSubjectY,
                decision = decision,
                ready = ready,
                rollDeg = levelResult?.roll,
                orientationDeg = levelResult?.orientation
            )
        } finally {
            image.close()
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun detectSubject(image: ImageProxy, mirrorFront: Boolean, nowMs: Long): Box? {
        val mediaImage = image.image ?: return null
        val rotation = image.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        val crop = image.cropRect
        val w = image.width
        val h = image.height

        val bestFace = try {
            val faces = Tasks.await(faceDetector.process(inputImage), DETECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            pickLargest(faces.map { it.boundingBox }, w, h, rotation, crop, mirrorFront, SUBJECT_FACE_MIN_AREA)
        } catch (e: Exception) {
            logDetectError(e, nowMs)
            null
        }
        if (bestFace != null) return bestFace

        return try {
            val objects = Tasks.await(objectDetector.process(inputImage), DETECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            pickLargest(objects.map { it.boundingBox }, w, h, rotation, crop, mirrorFront, SUBJECT_OBJECT_MIN_AREA)
        } catch (e: Exception) {
            logDetectError(e, nowMs)
            null
        }
    }

    private fun pickLargest(
        rects: List<Rect>,
        imageW: Int,
        imageH: Int,
        rotation: Int,
        crop: Rect,
        mirror: Boolean,
        minArea: Double
    ): Box? {
        var best: Box? = null
        var bestArea = minArea
        for (rect in rects) {
            val mapped = mapToDisplay(
                boxL = rect.left.toDouble(),
                boxT = rect.top.toDouble(),
                boxR = rect.right.toDouble(),
                boxB = rect.bottom.toDouble(),
                imageW = imageW,
                imageH = imageH,
                rotationDegrees = rotation,
                cropL = crop.left,
                cropT = crop.top,
                cropR = crop.right,
                cropB = crop.bottom,
                mirror = mirror
            ) ?: continue
            val area = (mapped.r - mapped.l) * (mapped.b - mapped.t)
            if (area >= bestArea) {
                best = mapped
                bestArea = area
            }
        }
        return best
    }

    private fun logDetectError(e: Exception, nowMs: Long) {
        if (lastDetectErrorLogMs == 0L || nowMs - lastDetectErrorLogMs >= ERROR_LOG_INTERVAL_MS) {
            Log.w("Keenframe", "Subject detection skipped: ${e.javaClass.simpleName}")
            lastDetectErrorLogMs = nowMs
        }
    }

    fun close() {
        if (closed) return
        closed = true
        objectDetector.close()
        faceDetector.close()
    }

    private companion object {
        const val MIN_INTERVAL_MS = 66L
        const val FPS_LOG_INTERVAL_MS = 5000L
        const val ERROR_LOG_INTERVAL_MS = 5000L
        const val DETECT_TIMEOUT_MS = 200L
        const val HISTOGRAM_STEP = 4
        val NO_SUBJECT_PLACEMENT = PlacementResult(PlacementStatus.NO_SUBJECT)
    }
}
