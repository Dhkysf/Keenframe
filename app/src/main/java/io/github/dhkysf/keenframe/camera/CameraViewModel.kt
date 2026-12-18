package io.github.dhkysf.keenframe.camera

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dhkysf.keenframe.core.guide.Composition
import io.github.dhkysf.keenframe.settings.SettingsRepository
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
    val evIndex: Int = 0
) {
    val activeFlashMode: FlashOption
        get() = if (isBackCamera && hasFlashUnit) backFlashMode else FlashOption.OFF
}

class CameraViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var focusRingSeq = 0L

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        mirrorFrontCamera = settings.mirrorFrontCamera,
                        aspectRatio = settings.aspectRatio,
                        gridEnabled = settings.gridEnabled,
                        levelEnabled = settings.levelEnabled,
                        exposureHintsEnabled = settings.exposureHintsEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        subjectGuideEnabled = settings.subjectGuideEnabled,
                        composition = settings.composition,
                        isSettingsLoaded = true
                    )
                }
            }
        }
    }

    fun toggleCamera() {
        _uiState.update {
            it.copy(
                isBackCamera = !it.isBackCamera,
                zoomRatio = 1.0f,
                evIndex = 0,
                focusRing = null,
                hasError = false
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
                hasError = false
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
                hasError = false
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
