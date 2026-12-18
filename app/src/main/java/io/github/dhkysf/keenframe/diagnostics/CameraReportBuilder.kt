package io.github.dhkysf.keenframe.diagnostics

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.os.Build
import android.util.Range
import android.util.Rational
import androidx.camera.camera2.interop.cameraId
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import io.github.dhkysf.keenframe.core.camera.displayedFov
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

suspend fun buildCameraReport(context: Context): String {
    val sb = StringBuilder()
    val versionName = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "n/a"
    } catch (e: Exception) {
        "error: ${e.javaClass.simpleName}"
    }
    sb.appendLine("Keenframe Camera Report")
    sb.appendLine("Manufacturer: ${Build.MANUFACTURER}")
    sb.appendLine("Model: ${Build.MODEL}")
    sb.appendLine("Device: ${Build.DEVICE}")
    sb.appendLine("SDK_INT: ${Build.VERSION.SDK_INT}")
    sb.appendLine("App versionName: $versionName")
    sb.appendLine("Date: ${LocalDate.now()}")
    sb.appendLine()

    withContext(Dispatchers.Default) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val logicalIds = try {
            manager.cameraIdList.toList()
        } catch (e: Exception) {
            sb.appendLine("cameraIdList: error: ${e.javaClass.simpleName}")
            emptyList()
        }

        val seenPhysical = mutableSetOf<String>()
        for (id in logicalIds) {
            appendCameraSection(sb, manager, id, physicalOf = null)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    val chars = manager.getCameraCharacteristics(id)
                    for (physId in chars.physicalCameraIds) {
                        if (physId != id && seenPhysical.add("$id->$physId")) {
                            appendCameraSection(sb, manager, physId, physicalOf = id)
                        }
                    }
                } catch (e: Exception) {
                    sb.appendLine("physicalCameraIds($id): error: ${e.javaClass.simpleName}")
                }
            }
        }
    }

    appendCameraXSection(sb, context)
    return sb.toString().trimEnd()
}

private fun appendCameraSection(
    sb: StringBuilder,
    manager: CameraManager,
    id: String,
    physicalOf: String?
) {
    val header = if (physicalOf == null) "=== Camera $id ===" else "=== Camera $id (physical of $physicalOf) ==="
    sb.appendLine(header)
    val c = try {
        manager.getCameraCharacteristics(id)
    } catch (e: Exception) {
        sb.appendLine("error: ${e.javaClass.simpleName}")
        sb.appendLine()
        return
    }

    fun <T> key(name: String, block: () -> T): T? {
        return try {
            block()
        } catch (e: Exception) {
            sb.appendLine("$name: error: ${e.javaClass.simpleName}")
            null
        }
    }

    fun line(name: String, format: () -> String?) {
        try {
            sb.appendLine("$name: ${format() ?: "n/a"}")
        } catch (e: Exception) {
            sb.appendLine("$name: error: ${e.javaClass.simpleName}")
        }
    }

    line("LENS_FACING") {
        c.get(CameraCharacteristics.LENS_FACING)?.let { facingName(it) }
    }
    line("INFO_SUPPORTED_HARDWARE_LEVEL") {
        c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)?.let { hwLevelName(it) }
    }
    line("REQUEST_AVAILABLE_CAPABILITIES") {
        c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.joinToString(", ") { capabilityName(it) }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        line("physicalCameraIds") {
            c.physicalCameraIds.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "none"
        }
    }
    line("SENSOR_INFO_SENSITIVITY_RANGE") {
        c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)?.toString()
    }
    line("SENSOR_MAX_ANALOG_SENSITIVITY") {
        c.get(CameraCharacteristics.SENSOR_MAX_ANALOG_SENSITIVITY)?.toString()
    }
    line("SENSOR_INFO_EXPOSURE_TIME_RANGE") {
        c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)?.let { range ->
            "${range.lower}..${range.upper} ns (${formatExposureNs(range.lower)} .. ${formatExposureNs(range.upper)})"
        }
    }
    line("CONTROL_AE_COMPENSATION_RANGE") {
        c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)?.toString()
    }
    line("CONTROL_AE_COMPENSATION_STEP") {
        c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)?.let { formatRational(it) }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        line("CONTROL_ZOOM_RATIO_RANGE") {
            c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)?.toString()
        }
    } else {
        sb.appendLine("CONTROL_ZOOM_RATIO_RANGE: n/a (API < 30)")
    }
    line("SCALER_AVAILABLE_MAX_DIGITAL_ZOOM") {
        c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM)?.toString()
    }

    val focalLengths = key("LENS_INFO_AVAILABLE_FOCAL_LENGTHS") {
        c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
    }
    if (focalLengths != null || sb.lines().lastOrNull()?.startsWith("LENS_INFO_AVAILABLE_FOCAL_LENGTHS: error:") != true) {
        sb.appendLine("LENS_INFO_AVAILABLE_FOCAL_LENGTHS: ${focalLengths?.joinToString(", ") ?: "n/a"}")
    }

    line("LENS_INFO_AVAILABLE_APERTURES") {
        c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.joinToString(", ")
    }

    val physicalSize = key("SENSOR_INFO_PHYSICAL_SIZE") {
        c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    }
    if (physicalSize != null || sb.lines().lastOrNull()?.startsWith("SENSOR_INFO_PHYSICAL_SIZE: error:") != true) {
        sb.appendLine("SENSOR_INFO_PHYSICAL_SIZE: ${physicalSize?.toString() ?: "n/a"}")
    }

    line("SENSOR_INFO_PIXEL_ARRAY_SIZE") {
        c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)?.toString()
    }
    line("SENSOR_INFO_ACTIVE_ARRAY_SIZE") {
        c.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)?.toString()
    }
    line("SENSOR_ORIENTATION") {
        c.get(CameraCharacteristics.SENSOR_ORIENTATION)?.toString()
    }
    line("CONTROL_AF_AVAILABLE_MODES") {
        c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.joinToString(", ") { afModeName(it) }
    }
    line("CONTROL_AE_AVAILABLE_MODES") {
        c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES)?.joinToString(", ") { aeModeName(it) }
    }
    line("CONTROL_AWB_AVAILABLE_MODES") {
        c.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)?.joinToString(", ") { awbModeName(it) }
    }
    line("FLASH_INFO_AVAILABLE") {
        c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)?.toString()
    }
    line("LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION") {
        c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.joinToString(", ") { oisModeName(it) }
    }
    line("CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES") {
        c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.joinToString(", ") { videoStabName(it) }
    }

    val streamMap = key("SCALER_STREAM_CONFIGURATION_MAP") {
        c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
    }
    line("LARGEST_JPEG_SIZE") {
        streamMap?.getOutputSizes(ImageFormat.JPEG)?.maxByOrNull { it.width.toLong() * it.height }?.toString()
    }
    line("LARGEST_YUV_420_888_SIZE") {
        streamMap?.getOutputSizes(ImageFormat.YUV_420_888)?.maxByOrNull { it.width.toLong() * it.height }?.toString()
    }
    line("RAW_SENSOR_EXISTS") {
        val rawSizes = streamMap?.getOutputSizes(ImageFormat.RAW_SENSOR)
        if (rawSizes == null || rawSizes.isEmpty()) {
            "false"
        } else {
            val maxRaw = rawSizes.maxByOrNull { it.width.toLong() * it.height }
            "true (max $maxRaw)"
        }
    }
    line("DISPLAYED_FOV_PORTRAIT_3_4") {
        val f = focalLengths?.firstOrNull()?.toDouble()
        val w = physicalSize?.width?.toDouble()
        val h = physicalSize?.height?.toDouble()
        if (f != null && f > 0.0 && w != null && w > 0.0 && h != null && h > 0.0) {
            val fov = displayedFov(f, w, h, portrait = true, aspectW = 3, aspectH = 4)
            String.format(Locale.US, "H %.2f° x V %.2f°", fov.horizontalDeg, fov.verticalDeg)
        } else {
            "n/a"
        }
    }
    sb.appendLine()
}

private suspend fun appendCameraXSection(sb: StringBuilder, context: Context) {
    sb.appendLine("=== CameraX ===")
    val provider = try {
        ProcessCameraProvider.awaitInstance(context)
    } catch (e: Exception) {
        sb.appendLine("ProcessCameraProvider: error: ${e.javaClass.simpleName}")
        return
    }

    val selectors = listOf(
        "DEFAULT_BACK_CAMERA" to CameraSelector.DEFAULT_BACK_CAMERA,
        "DEFAULT_FRONT_CAMERA" to CameraSelector.DEFAULT_FRONT_CAMERA
    )
    for ((label, selector) in selectors) {
        sb.appendLine("--- $label ---")
        try {
            if (!provider.hasCamera(selector)) {
                sb.appendLine("available: false")
                continue
            }
            val info = provider.getCameraInfo(selector)
            val camera2Id = info.cameraId
            val zoom = info.zoomState.value
            val exp = info.exposureState
            sb.appendLine("camera2Id: $camera2Id")
            sb.appendLine("zoomState: min=${zoom?.minZoomRatio ?: "n/a"}, max=${zoom?.maxZoomRatio ?: "n/a"}")
            sb.appendLine(
                "exposureState: supported=${exp.isExposureCompensationSupported}, " +
                    "range=${exp.exposureCompensationRange}, " +
                    "step=${formatRational(exp.exposureCompensationStep)}"
            )
            sb.appendLine("hasFlashUnit: ${info.hasFlashUnit()}")
        } catch (e: Exception) {
            sb.appendLine("error: ${e.javaClass.simpleName}")
        }
    }
}

private fun formatExposureNs(ns: Long): String {
    if (ns <= 0L) return "0 s"
    val sec = ns / 1_000_000_000.0
    return if (sec < 1.0) {
        val denom = 1_000_000_000.0 / ns
        String.format(Locale.US, "1/%.0f s", denom)
    } else {
        String.format(Locale.US, "%.2f s", sec)
    }
}

private fun formatRational(r: Rational): String =
    String.format(Locale.US, "%s (%.4f)", r.toString(), r.toDouble())

private fun facingName(v: Int): String = when (v) {
    CameraCharacteristics.LENS_FACING_FRONT -> "FRONT"
    CameraCharacteristics.LENS_FACING_BACK -> "BACK"
    CameraCharacteristics.LENS_FACING_EXTERNAL -> "EXTERNAL"
    else -> "UNKNOWN($v)"
}

private fun hwLevelName(v: Int): String = when (v) {
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
    else -> "UNKNOWN($v)"
}

private fun capabilityName(v: Int): String = when (v) {
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE -> "BACKWARD_COMPATIBLE"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR -> "MANUAL_SENSOR"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING -> "MANUAL_POST_PROCESSING"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW -> "RAW"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_PRIVATE_REPROCESSING -> "PRIVATE_REPROCESSING"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_READ_SENSOR_SETTINGS -> "READ_SENSOR_SETTINGS"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE -> "BURST_CAPTURE"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_YUV_REPROCESSING -> "YUV_REPROCESSING"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT -> "DEPTH_OUTPUT"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO -> "CONSTRAINED_HIGH_SPEED_VIDEO"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MOTION_TRACKING -> "MOTION_TRACKING"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA -> "LOGICAL_MULTI_CAMERA"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MONOCHROME -> "MONOCHROME"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_SECURE_IMAGE_DATA -> "SECURE_IMAGE_DATA"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_SYSTEM_CAMERA -> "SYSTEM_CAMERA"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_OFFLINE_PROCESSING -> "OFFLINE_PROCESSING"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR -> "ULTRA_HIGH_RESOLUTION_SENSOR"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_REMOSAIC_REPROCESSING -> "REMOSAIC_REPROCESSING"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT -> "DYNAMIC_RANGE_TEN_BIT"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_STREAM_USE_CASE -> "STREAM_USE_CASE"
    CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_COLOR_SPACE_PROFILES -> "COLOR_SPACE_PROFILES"
    else -> "CAP($v)"
}

private fun afModeName(v: Int): String = when (v) {
    CameraMetadata.CONTROL_AF_MODE_OFF -> "OFF"
    CameraMetadata.CONTROL_AF_MODE_AUTO -> "AUTO"
    CameraMetadata.CONTROL_AF_MODE_MACRO -> "MACRO"
    CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO -> "CONTINUOUS_VIDEO"
    CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE -> "CONTINUOUS_PICTURE"
    CameraMetadata.CONTROL_AF_MODE_EDOF -> "EDOF"
    else -> "AF($v)"
}

private fun aeModeName(v: Int): String = when (v) {
    CameraMetadata.CONTROL_AE_MODE_OFF -> "OFF"
    CameraMetadata.CONTROL_AE_MODE_ON -> "ON"
    CameraMetadata.CONTROL_AE_MODE_ON_AUTO_FLASH -> "ON_AUTO_FLASH"
    CameraMetadata.CONTROL_AE_MODE_ON_ALWAYS_FLASH -> "ON_ALWAYS_FLASH"
    CameraMetadata.CONTROL_AE_MODE_ON_AUTO_FLASH_REDEYE -> "ON_AUTO_FLASH_REDEYE"
    CameraMetadata.CONTROL_AE_MODE_ON_EXTERNAL_FLASH -> "ON_EXTERNAL_FLASH"
    else -> "AE($v)"
}

private fun awbModeName(v: Int): String = when (v) {
    CameraMetadata.CONTROL_AWB_MODE_OFF -> "OFF"
    CameraMetadata.CONTROL_AWB_MODE_AUTO -> "AUTO"
    CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT -> "INCANDESCENT"
    CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT -> "FLUORESCENT"
    CameraMetadata.CONTROL_AWB_MODE_WARM_FLUORESCENT -> "WARM_FLUORESCENT"
    CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT -> "DAYLIGHT"
    CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT -> "CLOUDY_DAYLIGHT"
    CameraMetadata.CONTROL_AWB_MODE_TWILIGHT -> "TWILIGHT"
    CameraMetadata.CONTROL_AWB_MODE_SHADE -> "SHADE"
    else -> "AWB($v)"
}

private fun oisModeName(v: Int): String = when (v) {
    CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_OFF -> "OFF"
    CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON -> "ON"
    else -> "OIS($v)"
}

private fun videoStabName(v: Int): String = when (v) {
    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_OFF -> "OFF"
    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON -> "ON"
    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION -> "PREVIEW_STABILIZATION"
    else -> "VSTAB($v)"
}
