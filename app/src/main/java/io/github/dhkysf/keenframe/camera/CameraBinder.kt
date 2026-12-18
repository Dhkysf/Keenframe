package io.github.dhkysf.keenframe.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.util.Rational
import android.util.Size
import android.view.Surface
import androidx.camera.camera2.interop.applyCamera2InteropAsync
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import io.github.dhkysf.keenframe.core.camera.Fov
import io.github.dhkysf.keenframe.core.camera.displayedFov
import io.github.dhkysf.keenframe.core.manual.isoStops
import io.github.dhkysf.keenframe.core.manual.shutterStops
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class BoundCameraInfo(
    val hasFlashUnit: Boolean,
    val supportsAutoFocus: Boolean,
    val evStep: Double,
    val evMin: Double,
    val evMax: Double,
    val evIndexMin: Int,
    val evIndexMax: Int,
    val zoomMin: Float,
    val zoomMax: Float,
    val supportsManual: Boolean,
    val isoStops: List<Int>,
    val shutterStopsNs: List<Long>,
    val wbPresets: List<WbPreset>,
    val hfov1Deg: Double,
    val vfov1Deg: Double
)

class CameraBinder {

    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var analysisExecutor: ExecutorService? = null
    private var targetRotation: Int = Surface.ROTATION_0

    suspend fun bind(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        isBackCamera: Boolean,
        aspectRatio: CameraAspectRatio,
        flashOption: FlashOption,
        analyzer: ImageAnalysis.Analyzer? = null,
        onCaptureResult: ((iso: Int?, exposureNs: Long?, awbMode: Int?) -> Unit)? = null,
        onSurfaceRequest: (SurfaceRequest) -> Unit
    ): BoundCameraInfo {
        val activeProvider = provider ?: ProcessCameraProvider.awaitInstance(context.applicationContext)
            .also { provider = it }

        val aspectStrategy = when (aspectRatio) {
            CameraAspectRatio.RATIO_9_16 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
            CameraAspectRatio.RATIO_3_4, CameraAspectRatio.RATIO_1_1 ->
                AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        }
        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectStrategy)
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()

        val preview = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .build()
            .apply {
                setSurfaceProvider { request -> onSurfaceRequest(request) }
            }

        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(targetRotation)
            .setFlashMode(if (isBackCamera) flashOption.toCameraXFlashMode() else ImageCapture.FLASH_MODE_OFF)
            .build()

        val analysisSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(640, 480),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                )
            )
            .build()

        val analysis = ImageAnalysis.Builder()
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setResolutionSelector(analysisSelector)
            .build()

        if (analyzer != null) {
            val executor = analysisExecutor ?: Executors.newSingleThreadExecutor().also {
                analysisExecutor = it
            }
            analysis.setAnalyzer(executor, analyzer)
        }

        val viewPort = ViewPort.Builder(
            Rational(aspectRatio.viewPortWidth, aspectRatio.viewPortHeight),
            Surface.ROTATION_0
        )
            .setScaleType(ViewPort.FILL_CENTER)
            .build()

        val useCaseGroup = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(capture)
            .addUseCase(analysis)
            .setViewPort(viewPort)
            .build()

        val selector = if (isBackCamera) {
            CameraSelector.DEFAULT_BACK_CAMERA
        } else {
            CameraSelector.DEFAULT_FRONT_CAMERA
        }

        activeProvider.unbindAll()
        val boundCamera = activeProvider.bindToLifecycle(lifecycleOwner, selector, useCaseGroup)
        camera = boundCamera
        imageCapture = capture
        imageAnalysis = analysis

        val hasFlash = boundCamera.cameraInfo.hasFlashUnit()
        val chars = boundCamera.cameraInfo.cameraCharacteristics
        val afModes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
        val supportsAfAuto = afModes?.contains(CameraMetadata.CONTROL_AF_MODE_AUTO) == true
        val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val hasManualSensor = caps?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) == true
        val isoRange = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val expRange = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val isoList = if (hasManualSensor && isoRange != null) isoStops(isoRange.lower, isoRange.upper) else emptyList()
        val shutterList = if (hasManualSensor && expRange != null) shutterStops(expRange.lower, expRange.upper) else emptyList()
        val awbModes = chars.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
        val wbList = if (awbModes != null) WbPreset.entries.filter { awbModes.contains(it.camera2Mode) } else emptyList()
        val supportsManual = hasManualSensor && isoList.isNotEmpty() && shutterList.isNotEmpty()

        if (onCaptureResult != null) {
            boundCamera.cameraControl.applyCamera2InteropAsync {
                repeatingCaptureCallback = object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult
                    ) {
                        onCaptureResult(
                            result.get(CaptureResult.SENSOR_SENSITIVITY),
                            result.get(CaptureResult.SENSOR_EXPOSURE_TIME),
                            result.get(CaptureResult.CONTROL_AWB_MODE)
                        )
                    }
                }
            }
        }

        setFlashMode(flashOption, enabled = isBackCamera && hasFlash)

        val expState = boundCamera.cameraInfo.exposureState
        val stepRational = expState.exposureCompensationStep
        val evSupported = expState.isExposureCompensationSupported && stepRational.denominator != 0
        val evStep = if (evSupported) {
            stepRational.numerator.toDouble() / stepRational.denominator.toDouble()
        } else {
            0.0
        }
        val evIndexMin = if (evSupported) expState.exposureCompensationRange.lower else 0
        val evIndexMax = if (evSupported) expState.exposureCompensationRange.upper else 0
        val zoomState = boundCamera.cameraInfo.zoomState.value
        val zoomMin = zoomState?.minZoomRatio ?: 1.0f
        val zoomMax = zoomState?.maxZoomRatio ?: 1.0f

        val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.firstOrNull()?.toDouble() ?: 0.0
        val physicalSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val fov = if (focal > 0.0 && physicalSize != null && physicalSize.width > 0f && physicalSize.height > 0f) {
            displayedFov(
                focalMm = focal,
                sensorWmm = physicalSize.width.toDouble(),
                sensorHmm = physicalSize.height.toDouble(),
                portrait = true,
                aspectW = aspectRatio.viewPortWidth,
                aspectH = aspectRatio.viewPortHeight
            )
        } else {
            Fov(horizontalDeg = 53.0, verticalDeg = 67.3)
        }

        Log.i(
            "Keenframe",
            "Bound lens=${if (isBackCamera) "BACK" else "FRONT"} ratio=${aspectRatio.label} " +
                "preview=${preview.resolutionInfo?.resolution} " +
                "capture=${capture.resolutionInfo?.resolution} " +
                "analysis=${analysis.resolutionInfo?.resolution} " +
                "crop=${capture.resolutionInfo?.cropRect}"
        )

        return BoundCameraInfo(
            hasFlashUnit = hasFlash,
            supportsAutoFocus = supportsAfAuto,
            evStep = evStep,
            evMin = evIndexMin * evStep,
            evMax = evIndexMax * evStep,
            evIndexMin = evIndexMin,
            evIndexMax = evIndexMax,
            zoomMin = zoomMin,
            zoomMax = zoomMax,
            supportsManual = supportsManual,
            isoStops = isoList,
            shutterStopsNs = shutterList,
            wbPresets = wbList,
            hfov1Deg = fov.horizontalDeg,
            vfov1Deg = fov.verticalDeg
        )
    }

    fun applyManualSettings(iso: Int, exposureNs: Long, awbMode: Int) {
        val activeCamera = camera ?: return
        activeCamera.cameraControl.applyCamera2InteropAsync {
            captureRequest[CaptureRequest.CONTROL_AE_MODE] = CameraMetadata.CONTROL_AE_MODE_OFF
            captureRequest[CaptureRequest.SENSOR_SENSITIVITY] = iso
            captureRequest[CaptureRequest.SENSOR_EXPOSURE_TIME] = exposureNs
            captureRequest[CaptureRequest.SENSOR_FRAME_DURATION] = maxOf(exposureNs, 33_333_333L)
            captureRequest[CaptureRequest.CONTROL_AWB_MODE] = awbMode
        }
    }

    fun clearManualSettings() {
        val activeCamera = camera ?: return
        activeCamera.cameraControl.applyCamera2InteropAsync {
            clearAllCaptureRequestOptions()
        }
    }

    fun setFlashMode(flashOption: FlashOption, enabled: Boolean) {
        imageCapture?.flashMode = if (enabled) {
            flashOption.toCameraXFlashMode()
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    fun setZoomRatio(ratio: Float) {
        camera?.cameraControl?.setZoomRatio(ratio)
    }

    fun setTargetRotation(surfaceRotation: Int) {
        targetRotation = surfaceRotation
        imageCapture?.targetRotation = surfaceRotation
    }

    fun setExposureCompensationIndex(index: Int) {
        val activeCamera = camera ?: return
        val expState = activeCamera.cameraInfo.exposureState
        if (!expState.isExposureCompensationSupported) return
        val range = expState.exposureCompensationRange
        activeCamera.cameraControl.setExposureCompensationIndex(index.coerceIn(range.lower, range.upper))
    }

    fun unbind() {
        imageAnalysis?.clearAnalyzer()
        imageAnalysis = null
        provider?.unbindAll()
        camera = null
        imageCapture = null
    }

    fun shutdown(onShutdown: (() -> Unit)? = null) {
        unbind()
        val exec = analysisExecutor
        analysisExecutor = null
        if (exec != null) {
            if (onShutdown != null) {
                exec.execute { onShutdown() }
            }
            exec.shutdown()
        } else {
            onShutdown?.invoke()
        }
    }

    fun takePhoto(
        context: Context,
        mirrorHorizontal: Boolean = false,
        onSaved: (Uri?) -> Unit,
        onError: (Int) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError(ImageCapture.ERROR_INVALID_CAMERA)
            return
        }
        val name = "KF_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Keenframe")
            }
        }
        val metadata = ImageCapture.Metadata().apply {
            isReversedHorizontal = mirrorHorizontal
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        )
            .setMetadata(metadata)
            .build()

        val startMs = SystemClock.elapsedRealtime()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val elapsedMs = SystemClock.elapsedRealtime() - startMs
                    Log.i("Keenframe", "Photo saved in ${elapsedMs}ms")
                    onSaved(outputFileResults.savedUri)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e("Keenframe", "Capture failed: code=${exception.imageCaptureError}")
                    onError(exception.imageCaptureError)
                }
            }
        )
    }

    suspend fun captureInMemory(executor: Executor): ImageProxy {
        val capture = imageCapture ?: throw IllegalStateException("Camera not bound")
        val previousFlash = capture.flashMode
        capture.flashMode = ImageCapture.FLASH_MODE_OFF
        val restored = AtomicBoolean(false)
        fun restoreFlash() {
            if (restored.compareAndSet(false, true)) {
                capture.flashMode = previousFlash
            }
        }
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { restoreFlash() }
            capture.takePicture(
                executor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        restoreFlash()
                        if (cont.isActive) {
                            cont.resume(image)
                        } else {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        restoreFlash()
                        if (cont.isActive) {
                            cont.resumeWithException(exception)
                        }
                    }
                }
            )
        }
    }
}

private fun FlashOption.toCameraXFlashMode(): Int = when (this) {
    FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
    FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
    FlashOption.ON -> ImageCapture.FLASH_MODE_ON
}

internal fun orientationToSurfaceRotation(degrees: Int): Int = when (degrees) {
    in 45..134 -> Surface.ROTATION_270
    in 135..224 -> Surface.ROTATION_180
    in 225..314 -> Surface.ROTATION_90
    else -> Surface.ROTATION_0
}

suspend fun decodeThumbnail(context: Context, uri: Uri, sizePx: Int = 144): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > sizePx * 2 ||
                    bounds.outHeight / sampleSize > sizePx * 2
                ) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }
        } catch (_: Exception) {
            null
        }
    }
