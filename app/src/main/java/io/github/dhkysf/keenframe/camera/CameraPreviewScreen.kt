package io.github.dhkysf.keenframe.camera

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.SurfaceRequest
import androidx.camera.viewfinder.core.FocusState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.core.manual.formatShutter
import io.github.dhkysf.keenframe.core.manual.isManualApplied
import io.github.dhkysf.keenframe.guide.GravitySensor
import io.github.dhkysf.keenframe.guide.GuideAnalyzer
import io.github.dhkysf.keenframe.guide.GuideConfig
import io.github.dhkysf.keenframe.guide.GuideOverlay
import io.github.dhkysf.keenframe.guide.formatEv
import io.github.dhkysf.keenframe.scan.ScanTipCard
import io.github.dhkysf.keenframe.scan.ScanViewModel
import io.github.dhkysf.keenframe.scan.scanErrorMessageRes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CameraPreviewScreen(
    viewModel: CameraViewModel,
    scanViewModel: ScanViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val scanState by scanViewModel.uiState.collectAsState()

    val binder = remember { CameraBinder() }
    val gravitySensor = remember(context) { GravitySensor(context) }
    val guideAnalyzer = remember(gravitySensor) { GuideAnalyzer { gravitySensor.latest } }
    val guideState by guideAnalyzer.state.collectAsState()
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var showShutterFlash by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val saveErrorText = stringResource(R.string.capture_save_error)

    val triggerCapture = remember(binder, viewModel, context) {
        {
            val state = viewModel.uiState.value
            if (!state.isCapturing) {
                viewModel.onCaptureStarted()
                scope.launch {
                    showShutterFlash = true
                    delay(100L)
                    showShutterFlash = false
                }
                binder.takePhoto(
                    context = context,
                    mirrorHorizontal = !state.isBackCamera && state.mirrorFrontCamera,
                    onSaved = { uri ->
                        scope.launch {
                            val thumb = uri?.let { decodeThumbnail(context, it) }
                            viewModel.onCaptureSaved(uri, thumb)
                        }
                    },
                    onError = { _ -> viewModel.onCaptureFailed() }
                )
            }
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            triggerCapture()
        } else {
            viewModel.onCaptureFailed()
        }
    }

    LaunchedEffect(
        lifecycleOwner,
        uiState.isBackCamera,
        uiState.aspectRatio,
        uiState.isSettingsLoaded
    ) {
        if (!uiState.isSettingsLoaded) return@LaunchedEffect
        surfaceRequest = null
        try {
            val info = binder.bind(
                context = context,
                lifecycleOwner = lifecycleOwner,
                isBackCamera = uiState.isBackCamera,
                aspectRatio = uiState.aspectRatio,
                flashOption = uiState.backFlashMode,
                analyzer = guideAnalyzer,
                onCaptureResult = viewModel::onCaptureResult,
                onSurfaceRequest = { request -> surfaceRequest = request }
            )
            viewModel.onCameraBound(info)
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Keenframe", "Preview bind failed: ${e.javaClass.simpleName}")
            viewModel.onBindError()
        } finally {
            binder.unbind()
        }
    }

    LaunchedEffect(
        uiState.guideEnabled,
        uiState.levelEnabled,
        uiState.exposureHintsEnabled,
        uiState.isManualMode,
        uiState.subjectGuideEnabled,
        uiState.composition,
        uiState.isBackCamera,
        uiState.evStep,
        uiState.evMin,
        uiState.evMax
    ) {
        guideAnalyzer.config = GuideConfig(
            guideEnabled = uiState.guideEnabled,
            levelEnabled = uiState.levelEnabled,
            exposureEnabled = uiState.exposureHintsEnabled && !uiState.isManualMode,
            subjectEnabled = uiState.subjectGuideEnabled,
            composition = uiState.composition,
            mirrorFront = !uiState.isBackCamera,
            evStep = uiState.evStep,
            evMin = uiState.evMin,
            evMax = uiState.evMax
        )
    }

    val isReady = uiState.guideEnabled && guideState.ready
    var wasReady by remember { mutableStateOf(false) }
    LaunchedEffect(isReady, uiState.hapticsEnabled) {
        if (isReady && !wasReady && uiState.hapticsEnabled) {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(constant)
        }
        wasReady = isReady
    }

    DisposableEffect(binder, guideAnalyzer, scanViewModel) {
        onDispose {
            scanViewModel.cancelScan()
            binder.shutdown { guideAnalyzer.close() }
        }
    }

    DisposableEffect(lifecycleOwner, gravitySensor, scanViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> gravitySensor.start()
                Lifecycle.Event.ON_PAUSE -> {
                    gravitySensor.stop()
                    scanViewModel.cancelScan()
                }
                Lifecycle.Event.ON_STOP -> scanViewModel.cancelScan()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            gravitySensor.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gravitySensor.stop()
        }
    }

    LaunchedEffect(uiState.activeFlashMode, uiState.isBackCamera, uiState.hasFlashUnit, uiState.isManualMode) {
        binder.setFlashMode(
            flashOption = uiState.backFlashMode,
            enabled = uiState.isBackCamera && uiState.hasFlashUnit && !uiState.isManualMode
        )
    }

    var wasManual by remember { mutableStateOf(false) }
    LaunchedEffect(
        uiState.isManualMode,
        uiState.manualIso,
        uiState.manualExposureNs,
        uiState.manualWb
    ) {
        if (uiState.isManualMode) {
            wasManual = true
            binder.applyManualSettings(
                iso = uiState.manualIso,
                exposureNs = uiState.manualExposureNs,
                awbMode = uiState.manualWb.camera2Mode
            )
        } else if (wasManual) {
            wasManual = false
            binder.clearManualSettings()
        }
    }

    LaunchedEffect(uiState.isManualMode, uiState.manualChangeSeq) {
        if (!uiState.isManualMode) return@LaunchedEffect
        delay(1000L)
        val latest = viewModel.uiState.value
        if (latest.isManualMode &&
            !isManualApplied(
                requestedIso = latest.manualIso,
                actualIso = latest.appliedIso,
                requestedExposureNs = latest.manualExposureNs,
                actualExposureNs = latest.appliedExposureNs
            )
        ) {
            viewModel.setManualNotApplied(true)
            Log.w(
                "Keenframe",
                "Manual setting not applied: reqIso=${latest.manualIso} actIso=${latest.appliedIso} " +
                    "reqExpNs=${latest.manualExposureNs} actExpNs=${latest.appliedExposureNs}"
            )
        }
    }

    LaunchedEffect(uiState.captureErrorSeq) {
        if (uiState.captureErrorSeq > 0L) {
            snackbarHostState.showSnackbar(saveErrorText)
        }
    }

    val noKeyMsg = stringResource(R.string.scan_no_key_snackbar)
    val settingsActionLabel = stringResource(R.string.settings)
    LaunchedEffect(scanState.noKeyPromptSeq) {
        if (scanState.noKeyPromptSeq > 0L) {
            val res = snackbarHostState.showSnackbar(
                message = noKeyMsg,
                actionLabel = settingsActionLabel,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                onOpenSettings()
            }
        }
    }

    val corruptedMsg = stringResource(R.string.scan_key_corrupted)
    LaunchedEffect(scanState.keyCorruptedSeq) {
        if (scanState.keyCorruptedSeq > 0L) {
            snackbarHostState.showSnackbar(corruptedMsg)
        }
    }

    val scanError = scanState.error
    val scanErrorText = scanError?.let { stringResource(scanErrorMessageRes(it.code)) }
    val checkQuotaLabel = stringResource(R.string.scan_check_quota)
    LaunchedEffect(scanError?.seq) {
        if (scanError != null && scanErrorText != null) {
            val actionLabel = when (scanError.code) {
                "KEY_INVALID", "KEY_REJECTED", "MODEL_NOT_FOUND" -> settingsActionLabel
                "QUOTA" -> checkQuotaLabel
                else -> null
            }
            val res = snackbarHostState.showSnackbar(
                message = scanErrorText,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                when (scanError.code) {
                    "KEY_INVALID", "KEY_REJECTED", "MODEL_NOT_FOUND" -> onOpenSettings()
                    "QUOTA" -> {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/usage"))
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            // No browser available
                        }
                    }
                }
            }
            scanViewModel.consumeError()
        }
    }

    val focusRing = uiState.focusRing
    LaunchedEffect(focusRing?.id, focusRing?.focusState) {
        if (focusRing != null && focusRing.focusState != FocusState.STARTED) {
            delay(1000L)
            viewModel.clearFocusRing()
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation != ORIENTATION_UNKNOWN) {
                    binder.setTargetRotation(orientationToSurfaceRotation(orientation))
                }
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (listener.canDetectOrientation()) listener.enable()
                Lifecycle.Event.ON_PAUSE -> listener.disable()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            listener.canDetectOrientation()
        ) {
            listener.enable()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            listener.disable()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(uiState.aspectRatio.viewfinderRatio)
                .clip(RoundedCornerShape(0.dp))
        ) {
            val request = surfaceRequest
            if (request != null) {
                CameraXViewfinder(
                    surfaceRequest = request,
                    modifier = Modifier.fillMaxSize(),
                    alignment = Alignment.Center,
                    contentScale = ContentScale.Crop,
                    isTapToFocusEnabled = uiState.supportsAutoFocus,
                    onTapToFocus = viewModel::onTapToFocus,
                    isPinchToZoomEnabled = true,
                    onZoomRatioChanged = viewModel::onZoomRatioChanged
                )
            } else if (uiState.hasError) {
                Text(
                    text = stringResource(R.string.camera_error),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }

            GuideOverlay(
                guideEnabled = uiState.guideEnabled,
                gridEnabled = uiState.gridEnabled,
                levelEnabled = uiState.levelEnabled,
                subjectEnabled = uiState.subjectGuideEnabled,
                aspectRatio = uiState.aspectRatio,
                guideState = guideState,
                liveGravityState = gravitySensor.liveReading,
                onApplyEv = { ev ->
                    if (uiState.evStep > 0.0) {
                        val index = (ev / uiState.evStep).roundToInt()
                            .coerceIn(uiState.evIndexMin, uiState.evIndexMax)
                        binder.setExposureCompensationIndex(index)
                        viewModel.setEvIndex(index)
                    }
                }
            )

            val targetFrame = scanState.result?.frame
            if (targetFrame != null) {
                val frameColor = MaterialTheme.colorScheme.primary
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val l = (targetFrame.l * size.width).toFloat()
                    val t = (targetFrame.t * size.height).toFloat()
                    val r = (targetFrame.r * size.width).toFloat()
                    val b = (targetFrame.b * size.height).toFloat()
                    drawRect(
                        color = frameColor,
                        topLeft = Offset(l, t),
                        size = Size(r - l, b - t),
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(10.dp.toPx(), 6.dp.toPx()),
                                0f
                            )
                        )
                    )
                }
            }

            if (focusRing != null) {
                val ringColor = when (focusRing.focusState) {
                    FocusState.FOCUSED -> Color(0xFF4CAF50)
                    FocusState.NOT_FOCUSED, FocusState.FAILED -> Color(0xFFE53935)
                    else -> Color.White
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = ringColor,
                        radius = 32.dp.toPx(),
                        center = focusRing.position,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            if (showShutterFlash) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                )
            }
        }

        TopControlsBar(
            uiState = uiState,
            onCycleFlash = viewModel::cycleFlash,
            onSelectAspectRatio = { ratio ->
                scanViewModel.clearResult()
                viewModel.setAspectRatio(ratio)
            },
            onToggleGuide = viewModel::toggleGuide,
            onOpenSettings = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        var selectedManualTab by remember { mutableStateOf(ManualTab.ISO) }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val scanResult = scanState.result
            if (scanResult != null) {
                ScanTipCard(
                    result = scanResult,
                    currentFlash = uiState.activeFlashMode,
                    showFlashSuggestion = uiState.isBackCamera && uiState.hasFlashUnit && !uiState.isManualMode,
                    showEvApply = !uiState.isManualMode && uiState.evStep > 0.0,
                    onApplyEv = { ev ->
                        if (uiState.evStep > 0.0) {
                            val index = (ev / uiState.evStep).roundToInt()
                                .coerceIn(uiState.evIndexMin, uiState.evIndexMax)
                            binder.setExposureCompensationIndex(index)
                            viewModel.setEvIndex(index)
                        }
                    },
                    onClear = scanViewModel::clearResult,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            BottomControlsBar(
                uiState = uiState,
                isReady = isReady,
                isScanning = scanState.isScanning,
                onScanClick = { scanViewModel.onScanTapped(binder, uiState) },
                selectedManualTab = selectedManualTab,
                onSelectManualTab = { selectedManualTab = it },
                onEnterManual = viewModel::enterManualMode,
                onExitManual = viewModel::exitManualMode,
                onSelectManualIso = viewModel::setManualIso,
                onSelectManualShutter = viewModel::setManualShutter,
                onSelectManualWb = viewModel::setManualWb,
                onResetZoom = {
                    binder.setZoomRatio(1.0f)
                    viewModel.resetZoomState()
                },
                onResetEv = {
                    binder.setExposureCompensationIndex(0)
                    viewModel.setEvIndex(0)
                },
                onOpenThumbnail = {
                    val uri = uiState.lastPhotoUri ?: return@BottomControlsBar
                    openInGallery(context, uri)
                },
                onShutterClick = {
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        writePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        triggerCapture()
                    }
                },
                onSwitchCamera = {
                    scanViewModel.clearResult()
                    viewModel.toggleCamera()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (scanState.showPrivacyDialog) {
            AlertDialog(
                onDismissRequest = scanViewModel::dismissPrivacyDialog,
                title = { Text(text = stringResource(R.string.scan_privacy_dialog_title)) },
                text = { Text(text = stringResource(R.string.scan_privacy_notice)) },
                confirmButton = {
                    TextButton(
                        onClick = { scanViewModel.confirmPrivacyAndScan(binder, uiState) }
                    ) {
                        Text(text = stringResource(R.string.scan_continue))
                    }
                },
                dismissButton = {
                    TextButton(onClick = scanViewModel::dismissPrivacyDialog) {
                        Text(text = stringResource(R.string.scan_cancel))
                    }
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun TopControlsBar(
    uiState: CameraUiState,
    onCycleFlash: () -> Unit,
    onSelectAspectRatio: (CameraAspectRatio) -> Unit,
    onToggleGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var aspectMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (uiState.hasFlashUnit && uiState.isBackCamera && !uiState.isManualMode) {
            val (labelRes, cdRes) = when (uiState.backFlashMode) {
                FlashOption.OFF -> R.string.flash_label_off to R.string.flash_off
                FlashOption.AUTO -> R.string.flash_label_auto to R.string.flash_auto
                FlashOption.ON -> R.string.flash_label_on to R.string.flash_on
            }
            val cd = stringResource(cdRes)
            OverlayPillButton(
                text = stringResource(labelRes),
                contentDescription = cd,
                onClick = onCycleFlash
            )
        } else {
            Spacer(modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp))
        }

        Box {
            val ratioCd = stringResource(R.string.aspect_ratio_cd, uiState.aspectRatio.label)
            OverlayPillButton(
                text = uiState.aspectRatio.label,
                contentDescription = ratioCd,
                enabled = !uiState.isCapturing,
                onClick = { aspectMenuExpanded = true }
            )
            DropdownMenu(
                expanded = aspectMenuExpanded,
                onDismissRequest = { aspectMenuExpanded = false }
            ) {
                CameraAspectRatio.entries.forEach { ratio ->
                    val isSelected = ratio == uiState.aspectRatio
                    DropdownMenuItem(
                        text = { Text(text = ratio.label) },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            aspectMenuExpanded = false
                            onSelectAspectRatio(ratio)
                        },
                        modifier = Modifier.semantics { selected = isSelected }
                    )
                }
            }
        }

        val guideCd = stringResource(
            if (uiState.guideEnabled) R.string.guide_on_cd else R.string.guide_off_cd
        )
        OverlayPillButton(
            text = stringResource(R.string.guide_toggle_label),
            contentDescription = guideCd,
            onClick = onToggleGuide,
            textColor = if (uiState.guideEnabled) MaterialTheme.colorScheme.primary else Color.White
        )

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = CircleShape
                )
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.settings),
                tint = Color.White
            )
        }
    }
}

@Composable
private fun BottomControlsBar(
    uiState: CameraUiState,
    isReady: Boolean,
    isScanning: Boolean,
    onScanClick: () -> Unit,
    selectedManualTab: ManualTab,
    onSelectManualTab: (ManualTab) -> Unit,
    onEnterManual: () -> Unit,
    onExitManual: () -> Unit,
    onSelectManualIso: (Int) -> Unit,
    onSelectManualShutter: (Long) -> Unit,
    onSelectManualWb: (WbPreset) -> Unit,
    onResetZoom: () -> Unit,
    onResetEv: () -> Unit,
    onOpenThumbnail: () -> Unit,
    onShutterClick: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (uiState.isManualMode) {
            ManualPanel(
                uiState = uiState,
                selectedTab = selectedManualTab,
                onSelectTab = onSelectManualTab,
                onSelectIso = onSelectManualIso,
                onSelectShutter = onSelectManualShutter,
                onSelectWb = onSelectManualWb,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Row(
            modifier = Modifier.padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.supportsManual) {
                ModePill(
                    isManual = uiState.isManualMode,
                    onSelectAuto = onExitManual,
                    onSelectManual = onEnterManual
                )
            }
            TextButton(
                onClick = onScanClick,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .background(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.scan_cancel),
                        color = Color.White,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.scan_button),
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val zoomLabel = String.format(Locale.ROOT, "%.1f×", uiState.zoomRatio)
            val zoomCd = stringResource(R.string.zoom_reset_cd, zoomLabel)
            OverlayPillButton(
                text = zoomLabel,
                contentDescription = zoomCd,
                onClick = onResetZoom
            )
            if (uiState.isManualMode) {
                val isoText = uiState.appliedIso?.let { "ISO $it" } ?: "ISO —"
                val shutterText = uiState.appliedExposureNs?.let { formatShutter(it) } ?: "—"
                val wbPreset = WbPreset.fromCamera2Mode(uiState.appliedAwbMode)
                val wbBadge = if (wbPreset != null) stringResource(wbPreset.badgeRes) else "—"
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$isoText · $shutterText · $wbBadge",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    if (uiState.manualNotApplied) {
                        Text(
                            text = stringResource(R.string.manual_not_applied),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }
                }
            } else if (uiState.evIndex != 0 && uiState.evStep > 0.0) {
                val evFormatted = formatEv(uiState.evIndex * uiState.evStep)
                OverlayPillButton(
                    text = stringResource(R.string.ev_badge_label, evFormatted),
                    contentDescription = stringResource(R.string.ev_reset_cd, evFormatted),
                    onClick = onResetEv
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val thumbCd = if (uiState.lastPhotoUri != null) {
                stringResource(R.string.open_last_photo)
            } else {
                stringResource(R.string.no_last_photo)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    .semantics { contentDescription = thumbCd }
                    .clickable(
                        enabled = uiState.lastPhotoUri != null,
                        role = Role.Button,
                        onClick = onOpenThumbnail
                    ),
                contentAlignment = Alignment.Center
            ) {
                val bmp = uiState.lastPhotoThumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            val shutterCd = stringResource(R.string.take_photo)
            val shutterRingColor = if (isReady) {
                MaterialTheme.colorScheme.primary
            } else {
                Color.White
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(4.dp, shutterRingColor, CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(if (uiState.isCapturing) Color.White.copy(alpha = 0.4f) else Color.White)
                    .semantics { contentDescription = shutterCd }
                    .clickable(
                        enabled = !uiState.isCapturing,
                        role = Role.Button,
                        onClick = onShutterClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isCapturing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color.Black,
                        strokeWidth = 2.5.dp
                    )
                }
            }

            val switchCd = stringResource(R.string.switch_camera)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .semantics { contentDescription = switchCd }
                    .clickable(
                        enabled = !uiState.isCapturing,
                        role = Role.Button,
                        onClick = onSwitchCamera
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    val inset = 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    drawArc(
                        color = Color.White,
                        startAngle = 35f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = stroke
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = 215f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = stroke
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayPillButton(
    text: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textColor: Color = Color.White
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .background(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(24.dp)
            )
            .semantics { this.contentDescription = contentDescription }
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

private fun openInGallery(context: android.content.Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "image/jpeg")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No gallery app available
    }
}
