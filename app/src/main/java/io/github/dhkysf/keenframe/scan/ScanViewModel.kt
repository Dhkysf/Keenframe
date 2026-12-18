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
import io.github.dhkysf.keenframe.core.scan.validateScanResponse
import io.github.dhkysf.keenframe.settings.ApiKeyMeta
import io.github.dhkysf.keenframe.settings.ApiKeyStore
import io.github.dhkysf.keenframe.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.Executors

sealed interface TestKeyState {
    data object Idle : TestKeyState
    data object Testing : TestKeyState
    data class Success(val provider: ScanProvider, val modelId: String) : TestKeyState
    data class Error(val provider: ScanProvider, val code: String) : TestKeyState
}

data class ScanErrorUi(
    val provider: ScanProvider,
    val code: String,
    val seq: Long
)

data class ScanUiState(
    val provider: ScanProvider = ScanProvider.GEMINI,
    val keyMeta: ApiKeyMeta = ApiKeyMeta(),
    val keyCorruptedSeq: Long = 0L,
    val keySaveErrorSeq: Long = 0L,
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
    private var scanStartedAtMs = 0L
    private var errorSeq = 0L

    init {
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.scanProvider }
                .distinctUntilChanged()
                .collect { nextProvider ->
                    activeScanJob?.cancel()
                    activeScanJob = null
                    activeTestJob?.cancel()
                    activeTestJob = null
                    _uiState.update {
                        it.copy(
                            provider = nextProvider,
                            isScanning = false,
                            showPrivacyDialog = false,
                            testKeyState = TestKeyState.Idle,
                            result = null,
                            error = null
                        )
                    }
                    val (meta, corrupted) = apiKeyStore.loadMeta(nextProvider)
                    _uiState.update { state ->
                        if (state.provider != nextProvider) {
                            state
                        } else {
                            state.copy(
                                keyMeta = meta,
                                keyCorruptedSeq = if (corrupted) state.keyCorruptedSeq + 1L else state.keyCorruptedSeq
                            )
                        }
                    }
                }
        }
    }

    fun saveApiKey(provider: ScanProvider, rawKey: String) {
        viewModelScope.launch {
            apiKeyStore.saveKey(provider, rawKey).fold(
                onSuccess = { meta ->
                    _uiState.update { state ->
                        if (state.provider == provider) {
                            state.copy(keyMeta = meta, testKeyState = TestKeyState.Idle)
                        } else {
                            state
                        }
                    }
                },
                onFailure = {
                    _uiState.update { state ->
                        state.copy(keySaveErrorSeq = state.keySaveErrorSeq + 1L)
                    }
                }
            )
        }
    }

    fun consumeKeySaveError() {
        _uiState.update { it.copy(keySaveErrorSeq = 0L) }
    }

    fun removeApiKey(provider: ScanProvider) {
        activeTestJob?.cancel()
        activeTestJob = null
        if (_uiState.value.provider == provider) {
            cancelScan()
        }
        viewModelScope.launch {
            apiKeyStore.removeKey(provider)
            _uiState.update { state ->
                if (state.provider == provider) {
                    state.copy(keyMeta = ApiKeyMeta(), testKeyState = TestKeyState.Idle)
                } else {
                    state
                }
            }
        }
    }

    fun testApiKey(provider: ScanProvider, choice: ModelChoice, customModelId: String) {
        activeTestJob?.cancel()
        activeTestJob = viewModelScope.launch {
            _uiState.update { it.copy(testKeyState = TestKeyState.Testing) }
            val preset = resolveModel(provider, choice, customModelId)
            val outcome = apiKeyStore.withKey(
                provider = provider,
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
                        provider = provider,
                        modelId = preset.modelId,
                        request = buildTestKeyRequest(provider, preset.modelId, key),
                        retryOnServerError = false
                    )
                }
            ) ?: return@launch

            _uiState.update { state ->
                val next = when (outcome) {
                    is ScanHttpResult.Success -> TestKeyState.Success(provider, preset.modelId)
                    is ScanHttpResult.Error -> TestKeyState.Error(provider, outcome.code)
                }
                state.copy(testKeyState = next)
            }
        }
    }

    fun onScanTapped(binder: CameraBinder, cameraState: CameraUiState) {
        if (_uiState.value.isScanning) {
            if (SystemClock.elapsedRealtime() - scanStartedAtMs < CANCEL_TAP_GUARD_MS) return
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
        if (_uiState.value.isScanning) return
        _uiState.update { it.copy(showPrivacyDialog = false) }
        viewModelScope.launch {
            settingsRepository.setScanPrivacyAccepted(cameraState.scanProvider, true)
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
        val tapStartMs = SystemClock.elapsedRealtime()
        scanStartedAtMs = tapStartMs
        _uiState.update { it.copy(isScanning = true, result = null, error = null) }
        activeScanJob = viewModelScope.launch {
            val provider = cameraState.scanProvider
            try {
                val preset = resolveModel(
                    provider = provider,
                    choice = cameraState.scanModelChoice,
                    customModelId = cameraState.scanCustomModelId
                )
                val zoomAtCapture = cameraState.zoomRatio.toDouble()
                val jpegBase64 = binder.captureInMemory(captureExecutor).use { imageProxy ->
                    prepareScanImageBase64(
                        imageProxy = imageProxy,
                        mirrorHorizontal = !cameraState.isBackCamera
                    )
                }
                val language = scanLanguageForLocale(Locale.getDefault().language)
                val mode = when (cameraState.composition) {
                    Composition.THIRDS -> "thirds"
                    Composition.CENTER -> "center"
                }

                val result = apiKeyStore.withKey(
                    provider = provider,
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
                            provider = provider,
                            model = preset.modelId,
                            effort = preset.effort,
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
                            provider = provider,
                            modelId = preset.modelId,
                            request = request,
                            retryOnServerError = true
                        )
                    }
                ) ?: return@launch

                val totalMs = SystemClock.elapsedRealtime() - tapStartMs
                Log.i("Keenframe", "Scan finished in ${totalMs}ms")

                when (result) {
                    is ScanHttpResult.Error -> postError(provider, result.code)
                    is ScanHttpResult.Success -> {
                        val step = if (cameraState.evStep > 0.0) cameraState.evStep else 1.0 / 6.0
                        val minEv = if (cameraState.evStep > 0.0) cameraState.evMin else -2.0
                        val maxEv = if (cameraState.evStep > 0.0) cameraState.evMax else 2.0
                        when (val outcome = validateScanResponse(provider, result.body, step, minEv, maxEv)) {
                            is ScanOutcome.Ok -> _uiState.update {
                                it.copy(
                                    result = outcome,
                                    resultZoom = zoomAtCapture,
                                    resultSeq = it.resultSeq + 1L
                                )
                            }
                            is ScanOutcome.Failed -> postError(provider, outcome.error)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Keenframe", "Scan failed: ${e.javaClass.simpleName}")
                postError(provider, "UNKNOWN")
            } finally {
                _uiState.update { it.copy(isScanning = false) }
            }
        }
    }

    private fun postError(provider: ScanProvider, code: String) {
        _uiState.update {
            it.copy(error = ScanErrorUi(provider = provider, code = code, seq = ++errorSeq))
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeScanJob?.cancel()
        activeTestJob?.cancel()
        captureExecutor.shutdown()
    }

    companion object {
        private const val CANCEL_TAP_GUARD_MS = 300L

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
