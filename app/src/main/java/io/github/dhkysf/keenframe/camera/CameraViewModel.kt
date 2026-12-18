package io.github.dhkysf.keenframe.camera

import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dhkysf.keenframe.core.guide.Box
import io.github.dhkysf.keenframe.core.guide.Composition
import io.github.dhkysf.keenframe.core.guide.frameFromSubject
import io.github.dhkysf.keenframe.core.guide.squareBox
import io.github.dhkysf.keenframe.core.guide.targetFromBox
import io.github.dhkysf.keenframe.core.manual.isManualApplied
import io.github.dhkysf.keenframe.core.manual.nearestStop
import io.github.dhkysf.keenframe.core.scan.ModelChoice
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import io.github.dhkysf.keenframe.core.scan.computeSceneManualPreset
import io.github.dhkysf.keenframe.guide.ActiveTarget
import io.github.dhkysf.keenframe.guide.TargetSource
import io.github.dhkysf.keenframe.settings.SettingsRepository
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CameraAspectRatio(
    val label: String,
    val viewfinderRatio: Float,
    val viewPortWidth: Int,
    val viewPortHeight: Int
) {
    RATIO_3_4("3:4", 3f / 4f, 3, 4),
    RATIO_9_16("9:16", 9f / 16f, 9, 16),
    RATIO_1_1("1:1", 1f, 1, 1);
}

enum class FlashOption {
    OFF,
    AUTO,
    ON;

    fun next(): FlashOption = when (this) {
        OFF -> AUTO
        AUTO -> ON
        ON -> OFF
    }
}

data class FocusRingState(
    val position: Offset,
    val focusState: Int,
    val id: Long
)

data class TargetLostNotice(
    val source: TargetSource,
    val seq: Long
)

data class CameraUiState(
    val isBackCamera: Boolean = true,
    val aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_3_4,
    val backFlashMode: FlashOption = FlashOption.OFF,
    val hasFlashUnit: Boolean = false,
    val supportsAutoFocus: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val isCapturing: Boolean = false,
    val hasError: Boolean = false,
    val focusRing: FocusRingState? = null,
    val lastPhotoUri: Uri? = null,
    val lastPhotoThumbnail: Bitmap? = null,
    val captureErrorSeq: Long = 0L,
    val mirrorFrontCamera: Boolean = true,
    val glassBlurEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    val isSettingsLoaded: Boolean = false,
    val guideEnabled: Boolean = true,
    val gridEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val exposureHintsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val subjectGuideEnabled: Boolean = true,
    val composition: Composition = Composition.THIRDS,
    val evStep: Double = 0.0,
    val evMin: Double = 0.0,
    val evMax: Double = 0.0,
    val evIndexMin: Int = 0,
    val evIndexMax: Int = 0,
    val evIndex: Int = 0,
    val zoomMin: Float = 1.0f,
    val zoomMax: Float = 1.0f,
    val scanProvider: ScanProvider = ScanProvider.GEMINI,
    val scanModelChoice: ModelChoice = ModelChoice.FAST,
    val scanCustomModelId: String = "",
    val scanPrivacyAccepted: Boolean = false,
    val supportsManual: Boolean = false,
    val isoStops: List<Int> = emptyList(),
    val shutterStopsNs: List<Long> = emptyList(),
    val wbPresets: List<WbPreset> = emptyList(),
    val isManualMode: Boolean = false,
    val manualIso: Int = 100,
    val manualExposureNs: Long = 16_666_667L,
    val manualWb: WbPreset = WbPreset.AUTO,
    val autoIso: Int? = null,
    val autoExposureNs: Long? = null,
    val appliedIso: Int? = null,
    val appliedExposureNs: Long? = null,
    val appliedAwbMode: Int? = null,
    val manualChangeSeq: Long = 0L,
    val manualNotApplied: Boolean = false,
    val manualPresetEvDelta: Double? = null,
    val manualPresetBracePhone: Boolean = false,
    val hfov1Deg: Double = 53.0,
    val vfov1Deg: Double = 67.3,
    val activeTarget: ActiveTarget? = null,
    val targetLost: TargetLostNotice? = null
) {
    val activeFlashMode: FlashOption
        get() = if (isBackCamera && hasFlashUnit && !isManualMode) backFlashMode else FlashOption.OFF
}

class CameraViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var focusRingSeq = 0L
    private var targetLostSeq = 0L
    @Volatile private var latestAutoIso: Int? = null
    @Volatile private var latestAutoExposureNs: Long? = null
    private var lastAutoPublishMs = 0L

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        mirrorFrontCamera = settings.mirrorFrontCamera,
                        glassBlurEnabled = settings.glassBlurEnabled,
                        onboardingDone = settings.onboardingDone,
                        aspectRatio = settings.aspectRatio,
                        gridEnabled = settings.gridEnabled,
                        levelEnabled = settings.levelEnabled,
                        exposureHintsEnabled = settings.exposureHintsEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        subjectGuideEnabled = settings.subjectGuideEnabled,
                        composition = settings.composition,
                        scanProvider = settings.scanProvider,
                        scanModelChoice = settings.scanModelChoice,
                        scanCustomModelId = settings.scanCustomModelId,
                        scanPrivacyAccepted = settings.scanPrivacyAccepted,
                        isSettingsLoaded = true
                    )
                }
            }
        }
    }

    fun toggleCamera() {
        latestAutoIso = null
        latestAutoExposureNs = null
        _uiState.update {
            it.copy(
                isBackCamera = !it.isBackCamera,
                zoomRatio = 1.0f,
                evIndex = 0,
                focusRing = null,
                hasError = false,
                isManualMode = false,
                autoIso = null,
                autoExposureNs = null,
                appliedIso = null,
                appliedExposureNs = null,
                appliedAwbMode = null,
                manualNotApplied = false,
                manualPresetEvDelta = null,
                manualPresetBracePhone = false,
                activeTarget = null,
                targetLost = null
            )
        }
    }

    fun setAspectRatio(ratio: CameraAspectRatio) {
        if (ratio == _uiState.value.aspectRatio) return
        _uiState.update {
            it.copy(
                aspectRatio = ratio,
                zoomRatio = 1.0f,
                focusRing = null,
                hasError = false,
                isManualMode = false,
                manualNotApplied = false,
                manualPresetEvDelta = null,
                manualPresetBracePhone = false,
                activeTarget = null,
                targetLost = null
            )
        }
        viewModelScope.launch {
            settingsRepository.setAspectRatio(ratio)
        }
    }

    fun setMirrorFrontCamera(enabled: Boolean) {
        _uiState.update { it.copy(mirrorFrontCamera = enabled) }
        viewModelScope.launch {
            settingsRepository.setMirrorFrontCamera(enabled)
        }
    }

    fun setGlassBlurEnabled(enabled: Boolean) {
        _uiState.update { it.copy(glassBlurEnabled = enabled) }
        viewModelScope.launch {
            settingsRepository.setGlassBlurEnabled(enabled)
        }
    }

    fun setOnboardingDone(done: Boolean) {
        _uiState.update { it.copy(onboardingDone = done) }
        viewModelScope.launch {
            settingsRepository.setOnboardingDone(done)
        }
    }

    fun cycleFlash() {
        _uiState.update {
            if (!it.isBackCamera || !it.hasFlashUnit) it
            else it.copy(backFlashMode = it.backFlashMode.next())
        }
    }

    fun onCameraBound(info: BoundCameraInfo) {
        _uiState.update {
            it.copy(
                hasFlashUnit = info.hasFlashUnit,
                supportsAutoFocus = info.supportsAutoFocus,
                evStep = info.evStep,
                evMin = info.evMin,
                evMax = info.evMax,
                evIndexMin = info.evIndexMin,
                evIndexMax = info.evIndexMax,
                evIndex = 0,
                zoomMin = info.zoomMin,
                zoomMax = info.zoomMax,
                supportsManual = info.supportsManual,
                isoStops = info.isoStops,
                shutterStopsNs = info.shutterStopsNs,
                wbPresets = info.wbPresets,
                isManualMode = false,
                manualNotApplied = false,
                manualPresetEvDelta = null,
                manualPresetBracePhone = false,
                hasError = false,
                hfov1Deg = info.hfov1Deg,
                vfov1Deg = info.vfov1Deg
            )
        }
    }

    fun enterManualMode() {
        _uiState.update { state ->
            if (!state.supportsManual || state.isoStops.isEmpty() || state.shutterStopsNs.isEmpty()) {
                return@update state
            }
            val startIso = (latestAutoIso ?: 100).toDouble()
            val snappedIso = nearestStop(startIso, state.isoStops.map { it.toDouble() }).roundToInt()
            val startExp = (latestAutoExposureNs ?: 16_666_667L).toDouble()
            val snappedExp = nearestStop(startExp, state.shutterStopsNs.map { it.toDouble() }).roundToLong()
            val defaultWb = if (WbPreset.AUTO in state.wbPresets) WbPreset.AUTO else (state.wbPresets.firstOrNull() ?: WbPreset.AUTO)
            state.copy(
                isManualMode = true,
                manualIso = snappedIso,
                manualExposureNs = snappedExp,
                manualWb = defaultWb,
                evIndex = 0,
                manualChangeSeq = state.manualChangeSeq + 1L,
                manualNotApplied = false,
                manualPresetEvDelta = null,
                manualPresetBracePhone = false
            )
        }
    }

    fun exitManualMode() {
        _uiState.update {
            it.copy(
                isManualMode = false,
                manualNotApplied = false,
                manualPresetEvDelta = null,
                manualPresetBracePhone = false
            )
        }
    }

    fun applyScanPreset(sceneType: String, flash: String): Boolean {
        val state = _uiState.value
        val suggestedFlash = when (flash) {
            "off" -> FlashOption.OFF
            "on" -> FlashOption.ON
            else -> FlashOption.AUTO
        }
        val preset = if (state.supportsManual) {
            computeSceneManualPreset(
                sceneType = sceneType,
                autoIso = latestAutoIso,
                autoExposureNs = latestAutoExposureNs,
                isoStops = state.isoStops,
                shutterStopsNs = state.shutterStopsNs
            )
        } else {
            null
        }
        if (preset != null) {
            val defaultWb = if (WbPreset.AUTO in state.wbPresets) {
                WbPreset.AUTO
            } else {
                state.wbPresets.firstOrNull() ?: WbPreset.AUTO
            }
            _uiState.update { current ->
                current.copy(
                    isManualMode = true,
                    manualIso = preset.iso,
                    manualExposureNs = preset.exposureNs,
                    manualWb = defaultWb,
                    evIndex = 0,
                    manualChangeSeq = current.manualChangeSeq + 1L,
                    manualNotApplied = false,
                    manualPresetEvDelta = preset.evDelta,
                    manualPresetBracePhone = preset.bracePhone
                )
            }
            return true
        }
        if (state.isBackCamera && state.hasFlashUnit && !state.isManualMode) {
            _uiState.update { it.copy(backFlashMode = suggestedFlash) }
        }
        return false
    }

    fun setManualIso(iso: Int) {
        _uiState.update {
            it.copy(
                manualIso = iso,
                manualChangeSeq = it.manualChangeSeq + 1L,
                manualNotApplied = false,
                manualPresetEvDelta = null
            )
        }
    }

    fun setManualShutter(exposureNs: Long) {
        _uiState.update {
            it.copy(
                manualExposureNs = exposureNs,
                manualChangeSeq = it.manualChangeSeq + 1L,
                manualNotApplied = false,
                manualPresetEvDelta = null,
                manualPresetBracePhone = false
            )
        }
    }

    fun setManualWb(wb: WbPreset) {
        _uiState.update { it.copy(manualWb = wb) }
    }

    fun setManualNotApplied(notApplied: Boolean) {
        _uiState.update { it.copy(manualNotApplied = notApplied) }
    }

    fun onCaptureResult(iso: Int?, exposureNs: Long?, awbMode: Int?) {
        val current = _uiState.value
        if (!current.isManualMode) {
            if (iso != null) latestAutoIso = iso
            if (exposureNs != null) latestAutoExposureNs = exposureNs
            val now = SystemClock.elapsedRealtime()
            if (now - lastAutoPublishMs < 150L) return
            lastAutoPublishMs = now
            _uiState.update {
                it.copy(
                    autoIso = latestAutoIso ?: it.autoIso,
                    autoExposureNs = latestAutoExposureNs ?: it.autoExposureNs
                )
            }
            return
        }
        _uiState.update { state ->
            val stillBad = if (state.manualNotApplied) {
                !isManualApplied(state.manualIso, iso, state.manualExposureNs, exposureNs)
            } else {
                false
            }
            state.copy(
                appliedIso = iso,
                appliedExposureNs = exposureNs,
                appliedAwbMode = awbMode,
                manualNotApplied = stillBad
            )
        }
    }

    fun toggleGuide() {
        _uiState.update { it.copy(guideEnabled = !it.guideEnabled) }
    }

    fun setEvIndex(index: Int) {
        _uiState.update { state ->
            state.copy(evIndex = index.coerceIn(state.evIndexMin, state.evIndexMax))
        }
    }

    fun setGridEnabled(enabled: Boolean) {
        _uiState.update { it.copy(gridEnabled = enabled) }
        viewModelScope.launch { settingsRepository.setGridEnabled(enabled) }
    }

    fun setLevelEnabled(enabled: Boolean) {
        _uiState.update { it.copy(levelEnabled = enabled) }
        viewModelScope.launch { settingsRepository.setLevelEnabled(enabled) }
    }

    fun setExposureHintsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(exposureHintsEnabled = enabled) }
        viewModelScope.launch { settingsRepository.setExposureHintsEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setSubjectGuideEnabled(enabled: Boolean) {
        _uiState.update { it.copy(subjectGuideEnabled = enabled) }
        viewModelScope.launch { settingsRepository.setSubjectGuideEnabled(enabled) }
    }

    fun setComposition(composition: Composition) {
        _uiState.update { it.copy(composition = composition) }
        viewModelScope.launch { settingsRepository.setComposition(composition) }
    }

    fun setScanProvider(provider: ScanProvider) {
        if (provider != _uiState.value.scanProvider && _uiState.value.activeTarget?.source == TargetSource.SCAN) {
            clearTarget()
        }
        viewModelScope.launch { settingsRepository.setScanProvider(provider) }
    }

    fun setScanModelChoice(choice: ModelChoice) {
        val provider = _uiState.value.scanProvider
        _uiState.update { it.copy(scanModelChoice = choice) }
        viewModelScope.launch { settingsRepository.setScanModelChoice(provider, choice) }
    }

    fun setScanCustomModelId(modelId: String) {
        val provider = _uiState.value.scanProvider
        _uiState.update { it.copy(scanCustomModelId = modelId) }
        viewModelScope.launch { settingsRepository.setScanCustomModelId(provider, modelId) }
    }

    fun onBindError() {
        _uiState.update { it.copy(hasError = true) }
    }

    fun onZoomRatioChanged(ratio: Float) {
        _uiState.update { it.copy(zoomRatio = ratio) }
    }

    fun resetZoomState() {
        _uiState.update { it.copy(zoomRatio = 1.0f) }
    }

    fun onTapToFocus(position: Offset, focusState: Int) {
        _uiState.update { state ->
            if (!state.supportsAutoFocus) return@update state
            val current = state.focusRing
            val id = if (current != null && current.position == position) {
                current.id
            } else {
                ++focusRingSeq
            }
            state.copy(focusRing = FocusRingState(position, focusState, id))
        }
    }

    fun clearFocusRing() {
        _uiState.update { it.copy(focusRing = null) }
    }

    fun setTargetFromBox(box: Box, source: TargetSource, zoomAtCreation: Double) {
        _uiState.update { state ->
            val zoom = zoomAtCreation.coerceAtLeast(0.1)
            val frame = when (source) {
                TargetSource.USER -> frameFromSubject(box, state.composition)
                TargetSource.SCAN -> squareBox(box.l, box.t, box.r, box.b)
            }
            val angular = targetFromBox(
                box = frame,
                hfov1Deg = state.hfov1Deg,
                vfov1Deg = state.vfov1Deg,
                zoom = zoom
            )
            val subjectAnchor = if (source == TargetSource.USER) {
                val cx = (box.l + box.r) / 2.0
                val cy = (box.t + box.b) / 2.0
                val eps = 0.001
                targetFromBox(
                    box = Box(cx - eps, cy - eps, cx + eps, cy + eps),
                    hfov1Deg = state.hfov1Deg,
                    vfov1Deg = state.vfov1Deg,
                    zoom = zoom
                )
            } else {
                null
            }
            state.copy(
                activeTarget = ActiveTarget(
                    target = angular,
                    createdAtMs = SystemClock.elapsedRealtime(),
                    source = source,
                    isBackCamera = state.isBackCamera,
                    subjectAnchor = subjectAnchor
                ),
                targetLost = null
            )
        }
    }

    fun clearTarget() {
        _uiState.update { it.copy(activeTarget = null, targetLost = null) }
    }

    fun onTargetExpired(expired: ActiveTarget) {
        _uiState.update { state ->
            if (state.activeTarget != expired) {
                state
            } else {
                state.copy(
                    activeTarget = null,
                    targetLost = TargetLostNotice(expired.source, ++targetLostSeq)
                )
            }
        }
    }

    fun consumeTargetLost(seq: Long) {
        _uiState.update { state ->
            if (state.targetLost?.seq == seq) state.copy(targetLost = null) else state
        }
    }

    fun onCaptureStarted() {
        _uiState.update { it.copy(isCapturing = true) }
    }

    fun onCaptureSaved(uri: Uri?, thumbnail: Bitmap?) {
        _uiState.update {
            it.copy(
                isCapturing = false,
                lastPhotoUri = uri ?: it.lastPhotoUri,
                lastPhotoThumbnail = thumbnail ?: it.lastPhotoThumbnail
            )
        }
    }

    fun onCaptureFailed() {
        _uiState.update {
            it.copy(
                isCapturing = false,
                captureErrorSeq = it.captureErrorSeq + 1L
            )
        }
    }

    companion object {
        fun factory(settingsRepository: SettingsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CameraViewModel(settingsRepository) as T
            }
    }
}
