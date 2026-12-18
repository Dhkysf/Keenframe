package io.github.dhkysf.keenframe.scan

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dhkysf.keenframe.camera.CameraBinder
import io.github.dhkysf.keenframe.camera.CameraUiState
import io.github.dhkysf.keenframe.core.guide.Composition
import io.github.dhkysf.keenframe.core.scan.ModelChoice
import io.github.dhkysf.keenframe.core.scan.ScanOutcome
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import io.github.dhkysf.keenframe.core.scan.buildScanRequest
import io.github.dhkysf.keenframe.core.scan.buildTestKeyRequest
import io.github.dhkysf.keenframe.core.scan.resolveModel
import io.github.dhkysf.keenframe.core.scan.scanLanguageForLocale
import io.github.dhkysf.keenframe.core.scan.validateScanJson
import io.github.dhkysf.keenframe.settings.ApiKeyMeta
import io.github.dhkysf.keenframe.settings.ApiKeyStore
import io.github.dhkysf.keenframe.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.Executors

sealed interface TestKeyState {
    data object Idle : TestKeyState
    data object Testing : TestKeyState
    data class Success(val modelId: String) : TestKeyState
    data class Error(val code: String) : TestKeyState
}

data class ScanErrorUi(
    val code: String,
    val seq: Long
)

data class ScanUiState(
    val keyMeta: ApiKeyMeta = ApiKeyMeta(),
    val keyCorruptedSeq: Long = 0L,
    val noKeyPromptSeq: Long = 0L,
    val testKeyState: TestKeyState = TestKeyState.Idle,
    val isScanning: Boolean = false,
    val showPrivacyDialog: Boolean = false,
    val result: ScanOutcome.Ok? = null,
    val resultZoom: Double = 1.0,
    val resultSeq: Long = 0L,
    val error: ScanErrorUi? = null
)

class ScanViewModel(
    private val apiKeyStore: ApiKeyStore,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val captureExecutor = Executors.newSingleThreadExecutor()
    private var activeScanJob: Job? = null
    private var activeTestJob: Job? = null
    private var errorSeq = 0L

    init {
        viewModelScope.launch {
            val (meta, corrupted) = apiKeyStore.loadMeta()
            _uiState.update { state ->
                state.copy(
                    keyMeta = meta,
                    keyCorruptedSeq = if (corrupted) state.keyCorruptedSeq + 1L else state.keyCorruptedSeq
                )
            }
        }
    }

    fun saveApiKey(rawKey: String) {
        viewModelScope.launch {
            val meta = apiKeyStore.saveKey(rawKey)
            _uiState.update { it.copy(keyMeta = meta, testKeyState = TestKeyState.Idle) }
        }
    }

    fun removeApiKey() {
        activeTestJob?.cancel()
        viewModelScope.launch {
            apiKeyStore.removeKey()
            _uiState.update { it.copy(keyMeta = ApiKeyMeta(), testKeyState = TestKeyState.Idle) }
        }
    }

    fun testApiKey(choice: ModelChoice, customModelId: String) {
        activeTestJob?.cancel()
        activeTestJob = viewModelScope.launch {
            _uiState.update { it.copy(testKeyState = TestKeyState.Testing) }
            val (modelId, _) = resolveModel(choice, customModelId)
            val outcome = apiKeyStore.withKey(
                onMissing = {
                    _uiState.update { it.copy(keyMeta = ApiKeyMeta(), testKeyState = TestKeyState.Idle) }
                    null
                },
                onCorrupted = {
                    _uiState.update {
                        it.copy(
                            keyMeta = ApiKeyMeta(),
                            keyCorruptedSeq = it.keyCorruptedSeq + 1L,
                            testKeyState = TestKeyState.Idle
                        )
                    }
                    null
                },
                block = { key ->
                    ScanHttpClient.execute(
                        provider = ScanProvider.GEMINI,
                        modelId = modelId,
                        request = buildTestKeyRequest(modelId, key),
                        retryOnServerError = false
                    )
                }
            ) ?: return@launch

            _uiState.update { state ->
                val next = when (outcome) {
                    is ScanHttpResult.Success -> TestKeyState.Success(modelId)
                    is ScanHttpResult.Error -> TestKeyState.Error(outcome.code)
                }
                state.copy(testKeyState = next)
            }
        }
    }

    fun onScanTapped(binder: CameraBinder, cameraState: CameraUiState) {
        if (_uiState.value.isScanning) {
            cancelScan()
            return
        }
        if (!_uiState.value.keyMeta.hasKey) {
            _uiState.update { it.copy(noKeyPromptSeq = it.noKeyPromptSeq + 1L) }
            return
        }
        if (!cameraState.scanPrivacyAccepted) {
            _uiState.update { it.copy(showPrivacyDialog = true) }
            return
        }
        startScan(binder, cameraState)
    }

    fun confirmPrivacyAndScan(binder: CameraBinder, cameraState: CameraUiState) {
        _uiState.update { it.copy(showPrivacyDialog = false) }
        viewModelScope.launch {
            settingsRepository.setScanPrivacyAccepted(true)
        }
        startScan(binder, cameraState)
    }

    fun dismissPrivacyDialog() {
        _uiState.update { it.copy(showPrivacyDialog = false) }
    }

    fun cancelScan() {
        activeScanJob?.cancel()
        activeScanJob = null
        _uiState.update { it.copy(isScanning = false) }
    }

    fun clearResult() {
        _uiState.update { it.copy(result = null) }
    }

    fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun startScan(binder: CameraBinder, cameraState: CameraUiState) {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            val tapStartMs = SystemClock.elapsedRealtime()
            _uiState.update { it.copy(isScanning = true, result = null, error = null) }
            try {
                val (modelId, thinkingLevel) = resolveModel(
                    cameraState.scanModelChoice,
                    cameraState.scanCustomModelId
                )
                val zoomAtCapture = cameraState.zoomRatio.toDouble()
                val imageProxy = binder.captureInMemory(captureExecutor)
                val jpegBase64 = prepareScanImageBase64(
                    imageProxy = imageProxy,
                    mirrorHorizontal = !cameraState.isBackCamera
                )
                val language = scanLanguageForLocale(Locale.getDefault().language)
                val mode = when (cameraState.composition) {
                    Composition.THIRDS -> "thirds"
                    Composition.CENTER -> "center"
                }

                val result = apiKeyStore.withKey(
                    onMissing = {
                        _uiState.update {
                            it.copy(
                                keyMeta = ApiKeyMeta(),
                                noKeyPromptSeq = it.noKeyPromptSeq + 1L
                            )
                        }
                        null
                    },
                    onCorrupted = {
                        _uiState.update {
                            it.copy(
                                keyMeta = ApiKeyMeta(),
                                keyCorruptedSeq = it.keyCorruptedSeq + 1L
                            )
                        }
                        null
                    },
                    block = { key ->
                        val request = buildScanRequest(
                            model = modelId,
                            thinkingLevel = thinkingLevel,
                            apiKey = key,
                            jpegBase64 = jpegBase64,
                            language = language,
                            aspect = cameraState.aspectRatio.label,
                            zoom = cameraState.zoomRatio.toDouble(),
                            zoomMin = cameraState.zoomMin.toDouble(),
                            zoomMax = cameraState.zoomMax.toDouble(),
                            mode = mode
                        )
                        ScanHttpClient.execute(
                            provider = ScanProvider.GEMINI,
                            modelId = modelId,
                            request = request,
                            retryOnServerError = true
                        )
                    }
                ) ?: return@launch

                val totalMs = SystemClock.elapsedRealtime() - tapStartMs
                Log.i("Keenframe", "Scan finished in ${totalMs}ms")

                when (result) {
                    is ScanHttpResult.Error -> postError(result.code)
                    is ScanHttpResult.Success -> {
                        val step = if (cameraState.evStep > 0.0) cameraState.evStep else 1.0 / 6.0
                        val minEv = if (cameraState.evStep > 0.0) cameraState.evMin else -2.0
                        val maxEv = if (cameraState.evStep > 0.0) cameraState.evMax else 2.0
                        when (val outcome = validateScanJson(result.body, step, minEv, maxEv)) {
                            is ScanOutcome.Ok -> _uiState.update {
                                it.copy(
                                    result = outcome,
                                    resultZoom = zoomAtCapture,
                                    resultSeq = it.resultSeq + 1L
                                )
                            }
                            is ScanOutcome.Failed -> postError(outcome.error)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Keenframe", "Scan failed: ${e.javaClass.simpleName}")
                postError("UNKNOWN")
            } finally {
                _uiState.update { it.copy(isScanning = false) }
            }
        }
    }

    private fun postError(code: String) {
        _uiState.update {
            it.copy(error = ScanErrorUi(code = code, seq = ++errorSeq))
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeScanJob?.cancel()
        activeTestJob?.cancel()
        captureExecutor.shutdown()
    }

    companion object {
        fun factory(
            apiKeyStore: ApiKeyStore,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ScanViewModel(apiKeyStore, settingsRepository) as T
        }
    }
}
