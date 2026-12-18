package io.github.dhkysf.keenframe.camera

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dhkysf.keenframe.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    val isSettingsLoaded: Boolean = false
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
            combine(
                settingsRepository.mirrorFrontCamera,
                settingsRepository.aspectRatio
            ) { mirror, ratio -> mirror to ratio }.collect { (mirror, ratio) ->
                _uiState.update {
                    it.copy(
                        mirrorFrontCamera = mirror,
                        aspectRatio = ratio,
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

    fun onCameraBound(hasFlashUnit: Boolean, supportsAutoFocus: Boolean) {
        _uiState.update {
            it.copy(
                hasFlashUnit = hasFlashUnit,
                supportsAutoFocus = supportsAutoFocus,
                hasError = false
            )
        }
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
