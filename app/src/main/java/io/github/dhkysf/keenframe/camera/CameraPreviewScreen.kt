package io.github.dhkysf.keenframe.camera

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
import android.os.Build
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.SurfaceRequest
import androidx.camera.viewfinder.core.FocusState
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.core.guide.Box as GuideBox
import io.github.dhkysf.keenframe.core.guide.TARGET_MIN_BOX
import io.github.dhkysf.keenframe.core.manual.evToIndex
import io.github.dhkysf.keenframe.core.manual.formatShutter
import io.github.dhkysf.keenframe.core.manual.isManualApplied
import io.github.dhkysf.keenframe.core.scan.SCENE_PRESET_EV_DELTA_WARN
import io.github.dhkysf.keenframe.core.scan.sceneTargetShutterNs
import io.github.dhkysf.keenframe.guide.GravitySensor
import io.github.dhkysf.keenframe.guide.GuideAnalyzer
import io.github.dhkysf.keenframe.guide.GuideConfig
import io.github.dhkysf.keenframe.guide.GuideOverlay
import io.github.dhkysf.keenframe.guide.GyroSensor
import io.github.dhkysf.keenframe.guide.TargetSource
import io.github.dhkysf.keenframe.core.util.formatEv
import io.github.dhkysf.keenframe.core.util.formatScanTitle
import io.github.dhkysf.keenframe.core.util.formatZoom
import io.github.dhkysf.keenframe.scan.ScanTipCard
import io.github.dhkysf.keenframe.scan.ScanTipCardMode
import io.github.dhkysf.keenframe.scan.ScanViewModel
import io.github.dhkysf.keenframe.scan.scanErrorMessage
import io.github.dhkysf.keenframe.scan.scanPrivacyNotice
import io.github.dhkysf.keenframe.ui.glass.GlassAccent
import io.github.dhkysf.keenframe.ui.glass.GlassBorder
import io.github.dhkysf.keenframe.ui.glass.GlassCapsule
import io.github.dhkysf.keenframe.ui.glass.GlassChip
import io.github.dhkysf.keenframe.ui.glass.GlassControlHeight
import io.github.dhkysf.keenframe.ui.glass.GlassIconButton
import io.github.dhkysf.keenframe.ui.glass.GlassOnAccent
import io.github.dhkysf.keenframe.ui.glass.GlassPill
import io.github.dhkysf.keenframe.ui.glass.GlassSecondaryText
import io.github.dhkysf.keenframe.ui.glass.GlassSnackbar
import io.github.dhkysf.keenframe.ui.glass.GlassTouchMinSize
import io.github.dhkysf.keenframe.ui.glass.glass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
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
    val gyroSensor = remember(context) { GyroSensor(context) }
    val guideAnalyzer = remember(gravitySensor, gyroSensor, viewModel) {
        GuideAnalyzer(
            gravityProvider = { gravitySensor.latest },
            gyroProvider = { gyroSensor.snapshot },
            onTargetExpired = viewModel::onTargetExpired
        )
    }
    val guideState by guideAnalyzer.state.collectAsState()
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var draftBox by remember { mutableStateOf<GuideBox?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val saveErrorText = stringResource(R.string.capture_save_error)
    val hazeState = rememberHazeState()
    val activeHazeState = if (uiState.glassBlurEnabled) hazeState else null
    val density = LocalDensity.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var bottomControlsHeightPx by remember { mutableIntStateOf(0) }
    var viewfinderBottomPx by remember { mutableFloatStateOf(0f) }
    var bottomControlsTopPx by remember { mutableFloatStateOf(0f) }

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
        uiState.evMax,
        uiState.activeTarget,
        uiState.hfov1Deg,
        uiState.vfov1Deg,
        uiState.zoomRatio,
        uiState.zoomMin,
        uiState.zoomMax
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
            evMax = uiState.evMax,
            activeTarget = uiState.activeTarget,
            hfov1Deg = uiState.hfov1Deg,
            vfov1Deg = uiState.vfov1Deg,
            zoomRatio = uiState.zoomRatio.toDouble(),
            zoomMin = uiState.zoomMin.toDouble(),
            zoomMax = uiState.zoomMax.toDouble()
        )
    }

    LaunchedEffect(scanState.resultSeq) {
        val frame = scanState.result?.frame ?: return@LaunchedEffect
        gyroSensor.reset()
        viewModel.setTargetFromBox(frame, TargetSource.SCAN, scanState.resultZoom)
    }

    LaunchedEffect(uiState.targetLost?.seq) {
        val lost = uiState.targetLost ?: return@LaunchedEffect
        delay(2000L)
        viewModel.consumeTargetLost(lost.seq)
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

    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner, gravitySensor, gyroSensor, scanViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    gravitySensor.start()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isResumed = false
                    gravitySensor.stop()
                    gyroSensor.stop()
                    scanViewModel.cancelScan()
                }
                Lifecycle.Event.ON_STOP -> scanViewModel.cancelScan()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            isResumed = true
            gravitySensor.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gravitySensor.stop()
            gyroSensor.stop()
        }
    }

    LaunchedEffect(isResumed, uiState.activeTarget != null, uiState.isBackCamera) {
        if (isResumed && uiState.activeTarget != null) {
            gyroSensor.start(frontCamera = !uiState.isBackCamera)
        } else {
            gyroSensor.stop()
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

    val noKeyMsg = stringResource(R.string.scan_no_key_snackbar, uiState.scanProvider.displayName)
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
    val scanErrorText = scanError?.let { scanErrorMessage(it.provider, it.code) }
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
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            scanError.provider.consoleUrl.toUri()
                        )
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
        val latestGuideEnabled by rememberUpdatedState(uiState.guideEnabled)
        val latestHapticsEnabled by rememberUpdatedState(uiState.hapticsEnabled)
        val latestZoomRatio by rememberUpdatedState(uiState.zoomRatio)

        val viewfinderModifier = if (uiState.aspectRatio == CameraAspectRatio.RATIO_9_16) {
            Modifier.align(Alignment.Center)
        } else {
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = with(density) { topBarHeightPx.toDp() } + 8.dp)
        }

        Box(
            modifier = viewfinderModifier
                .fillMaxWidth()
                .aspectRatio(uiState.aspectRatio.viewfinderRatio)
                .onGloballyPositioned { coords ->
                    viewfinderBottomPx = coords.positionInParent().y + coords.size.height
                }
                .clip(RoundedCornerShape(0.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var lastPos = down.position
                        var aborted = false
                        val slop = viewConfiguration.touchSlop
                        withTimeoutOrNull(400L) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pressed = event.changes.count { it.pressed }
                                if (pressed > 1 || pressed == 0) {
                                    aborted = true
                                    break
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.first()
                                lastPos = change.position
                                if ((lastPos - down.position).getDistance() > slop) {
                                    aborted = true
                                    break
                                }
                            }
                        }
                        if (aborted || !latestGuideEnabled || size.width <= 0 || size.height <= 0) {
                            return@awaitEachGesture
                        }

                        if (latestHapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val startX = lastPos.x.coerceIn(0f, w)
                        val startY = lastPos.y.coerceIn(0f, h)
                        var endX = startX
                        var endY = startY
                        draftBox = GuideBox(
                            l = (min(startX, endX) / w).toDouble(),
                            t = (min(startY, endY) / h).toDouble(),
                            r = (max(startX, endX) / w).toDouble(),
                            b = (max(startY, endY) / h).toDouble()
                        )

                        var cancelled = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount > 1) {
                                cancelled = true
                                break
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change != null) {
                                endX = change.position.x.coerceIn(0f, w)
                                endY = change.position.y.coerceIn(0f, h)
                                draftBox = GuideBox(
                                    l = (min(startX, endX) / w).toDouble(),
                                    t = (min(startY, endY) / h).toDouble(),
                                    r = (max(startX, endX) / w).toDouble(),
                                    b = (max(startY, endY) / h).toDouble()
                                )
                            }
                            if (pressedCount == 0) break
                        }

                        val finalBox = draftBox
                        draftBox = null
                        if (!cancelled && finalBox != null &&
                            max(finalBox.r - finalBox.l, finalBox.b - finalBox.t) >= TARGET_MIN_BOX
                        ) {
                            scanViewModel.clearResult()
                            gyroSensor.reset()
                            viewModel.setTargetFromBox(
                                box = finalBox,
                                source = TargetSource.USER,
                                zoomAtCreation = latestZoomRatio.toDouble()
                            )
                        }
                    }
                }
        ) {
            val request = surfaceRequest
            if (request != null) {
                if (uiState.glassBlurEnabled) {
                    CameraXViewfinder(
                        surfaceRequest = request,
                        implementationMode = ImplementationMode.EMBEDDED,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                        alignment = Alignment.Center,
                        contentScale = ContentScale.Crop,
                        isTapToFocusEnabled = uiState.supportsAutoFocus,
                        onTapToFocus = viewModel::onTapToFocus,
                        isPinchToZoomEnabled = true,
                        onZoomRatioChanged = viewModel::onZoomRatioChanged
                    )
                } else {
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
                }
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
                currentZoom = uiState.zoomRatio,
                hasActiveTarget = uiState.activeTarget != null,
                targetLostSource = uiState.targetLost?.source,
                draftBox = draftBox,
                hazeState = activeHazeState,
                onApplyEv = { ev ->
                    if (uiState.evStep > 0.0) {
                        val index = evToIndex(ev, uiState.evStep, uiState.evIndexMin, uiState.evIndexMax)
                        binder.setExposureCompensationIndex(index)
                        viewModel.setEvIndex(index)
                    }
                },
                onApplyZoom = { zoomTarget ->
                    val clamped = zoomTarget.toFloat().coerceIn(uiState.zoomMin, uiState.zoomMax)
                    binder.setZoomRatio(clamped)
                    viewModel.onZoomRatioChanged(clamped)
                },
                onClearTarget = {
                    viewModel.clearTarget()
                    scanViewModel.clearResult()
                }
            )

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
                        .background(Color(0x73000000))
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                    )
                )
        )

        TopControlsBar(
            uiState = uiState,
            hazeState = activeHazeState,
            onCycleFlash = viewModel::cycleFlash,
            onSelectAspectRatio = { ratio ->
                scanViewModel.cancelScan()
                scanViewModel.clearResult()
                viewModel.setAspectRatio(ratio)
            },
            onToggleGuide = viewModel::toggleGuide,
            onOpenSettings = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onGloballyPositioned { topBarHeightPx = it.size.height }
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        val freeGapDp = if (bottomControlsTopPx > 0f && viewfinderBottomPx > 0f) {
            with(density) { (bottomControlsTopPx - viewfinderBottomPx).toDp() } - 24.dp
        } else {
            0.dp
        }
        val tipCardMode = if (freeGapDp >= 104.dp) ScanTipCardMode.BELOW else ScanTipCardMode.COMPACT
        var tipCardExpanded by remember(scanState.resultSeq) { mutableStateOf(false) }

        val scanResult = scanState.result
        if (scanResult != null) {
            val showFlash = uiState.isBackCamera && uiState.hasFlashUnit && !uiState.isManualMode
            val showEv = !uiState.isManualMode && uiState.evStep > 0.0
            val canApplyManual = uiState.supportsManual &&
                sceneTargetShutterNs(scanResult.sceneType) != null &&
                uiState.autoIso != null &&
                uiState.autoExposureNs != null
            val canApply = (showEv && scanResult.ev != 0.0) ||
                (showFlash && scanResult.flash != uiState.activeFlashMode.name.lowercase()) ||
                canApplyManual
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = with(density) { bottomControlsHeightPx.toDp() } + 12.dp)
                    .then(
                        if (!tipCardExpanded && tipCardMode == ScanTipCardMode.BELOW) {
                            Modifier.heightIn(min = freeGapDp)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = if (!tipCardExpanded && tipCardMode == ScanTipCardMode.BELOW) {
                    Alignment.Center
                } else {
                    Alignment.BottomCenter
                }
            ) {
                ScanTipCard(
                    result = scanResult,
                    currentFlash = uiState.activeFlashMode,
                    showFlashSuggestion = showFlash,
                    showEvSuggestion = showEv,
                    canApply = canApply,
                    mode = tipCardMode,
                    expanded = tipCardExpanded,
                    showApplyInBelow = freeGapDp >= 156.dp,
                    hazeState = activeHazeState,
                    onToggleExpanded = { tipCardExpanded = !tipCardExpanded },
                    onApply = {
                        val enteredManual = viewModel.applyScanPreset(scanResult.sceneType, scanResult.flash)
                        if (enteredManual) {
                            binder.setExposureCompensationIndex(0)
                        } else if (showEv && scanResult.ev != 0.0) {
                            val index = evToIndex(
                                scanResult.ev,
                                uiState.evStep,
                                uiState.evIndexMin,
                                uiState.evIndexMax
                            )
                            binder.setExposureCompensationIndex(index)
                            viewModel.setEvIndex(index)
                        }
                    },
                    onClear = {
                        scanViewModel.clearResult()
                        viewModel.clearTarget()
                    }
                )
            }
        }

        var selectedManualTab by remember { mutableStateOf(ManualTab.ISO) }

        BottomControlsBar(
            uiState = uiState,
            isReady = isReady,
            isScanning = scanState.isScanning,
            hazeState = activeHazeState,
            onScanClick = {
                if (!scanState.isScanning) {
                    viewModel.clearTarget()
                }
                scanViewModel.onScanTapped(binder, uiState)
            },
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
                scanViewModel.cancelScan()
                scanViewModel.clearResult()
                viewModel.toggleCamera()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    bottomControlsHeightPx = coords.size.height
                    bottomControlsTopPx = coords.positionInParent().y
                }
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        )

        if (scanState.showPrivacyDialog) {
            AlertDialog(
                onDismissRequest = scanViewModel::dismissPrivacyDialog,
                title = { Text(text = stringResource(R.string.scan_privacy_dialog_title)) },
                text = { Text(text = scanPrivacyNotice(uiState.scanProvider)) },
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

        val fallbackScanTitle = stringResource(R.string.scan_card_fallback_title)
        val scanAnnouncement = if (scanResult != null) {
            stringResource(
                R.string.scan_ready_announcement,
                formatScanTitle(
                    scanResult.subject,
                    fallbackScanTitle,
                    androidx.compose.ui.text.intl.Locale.current.platformLocale
                )
            )
        } else {
            ""
        }
        Box(
            modifier = Modifier
                .size(1.dp)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    if (scanAnnouncement.isNotEmpty()) {
                        contentDescription = scanAnnouncement
                    }
                }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = with(density) { bottomControlsHeightPx.toDp() } + 12.dp)
        ) { data ->
            GlassSnackbar(data = data, hazeState = activeHazeState)
        }
    }
}

@Composable
private fun TopControlsBar(
    uiState: CameraUiState,
    hazeState: HazeState?,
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
            val (iconRes, cdRes) = when (uiState.backFlashMode) {
                FlashOption.OFF -> R.drawable.ic_flash_off to R.string.flash_off
                FlashOption.AUTO -> R.drawable.ic_flash_auto to R.string.flash_auto
                FlashOption.ON -> R.drawable.ic_flash_on to R.string.flash_on
            }
            GlassIconButton(
                contentDescription = stringResource(cdRes),
                hazeState = hazeState,
                onClick = onCycleFlash
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }

        Box {
            val ratioCd = stringResource(R.string.aspect_ratio_cd, uiState.aspectRatio.label)
            GlassPill(
                text = uiState.aspectRatio.label,
                contentDescription = ratioCd,
                hazeState = hazeState,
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
        GlassPill(
            text = stringResource(R.string.guide_toggle_label),
            contentDescription = guideCd,
            hazeState = hazeState,
            onClick = onToggleGuide,
            borderColor = if (uiState.guideEnabled) GlassAccent else GlassBorder,
            borderWidth = if (uiState.guideEnabled) 1.5.dp else 1.dp
        )

        GlassIconButton(
            contentDescription = stringResource(R.string.settings),
            hazeState = hazeState,
            onClick = onOpenSettings
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun BottomControlsBar(
    uiState: CameraUiState,
    isReady: Boolean,
    isScanning: Boolean,
    hazeState: HazeState?,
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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.isManualMode) {
            ManualPanel(
                uiState = uiState,
                selectedTab = selectedManualTab,
                hazeState = hazeState,
                onSelectTab = onSelectManualTab,
                onSelectIso = onSelectManualIso,
                onSelectShutter = onSelectManualShutter,
                onSelectWb = onSelectManualWb
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isManualMode) {
                    val isoText = uiState.appliedIso?.let { "ISO $it" } ?: "ISO —"
                    val shutterText = uiState.appliedExposureNs?.let { formatShutter(it) } ?: "—"
                    val wbPreset = WbPreset.fromCamera2Mode(uiState.appliedAwbMode)
                    val wbBadge = if (wbPreset != null) stringResource(wbPreset.badgeRes) else "—"
                    GlassChip(hazeState = hazeState) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = isoText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$shutterText · $wbBadge",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (uiState.manualNotApplied) {
                                Text(
                                    text = stringResource(R.string.manual_not_applied),
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val presetEvDelta = uiState.manualPresetEvDelta
                            if (presetEvDelta != null && abs(presetEvDelta) >= SCENE_PRESET_EV_DELTA_WARN) {
                                Text(
                                    text = stringResource(
                                        if (presetEvDelta > 0.0) R.string.manual_preset_darker
                                        else R.string.manual_preset_brighter
                                    ),
                                    color = GlassSecondaryText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (uiState.manualPresetBracePhone) {
                                Text(
                                    text = stringResource(R.string.manual_preset_brace_phone),
                                    color = GlassSecondaryText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (uiState.evIndex != 0 && uiState.evStep > 0.0) {
                    val evFormatted = formatEv(
                        uiState.evIndex * uiState.evStep,
                        androidx.compose.ui.text.intl.Locale.current.platformLocale
                    )
                    GlassChip(
                        text = stringResource(R.string.ev_badge_label, evFormatted),
                        hazeState = hazeState,
                        contentDescription = stringResource(R.string.ev_reset_cd, evFormatted),
                        onClick = onResetEv
                    )
                }
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val zoomLabel = "${formatZoom(uiState.zoomRatio.toDouble(), Locale.ROOT)}×"
                val zoomCd = stringResource(R.string.zoom_reset_cd, zoomLabel)
                GlassChip(
                    text = zoomLabel,
                    hazeState = hazeState,
                    contentDescription = zoomCd,
                    onClick = onResetZoom
                )
            }

            Box(modifier = Modifier.weight(1f))
        }

        GlassCapsule(hazeState = hazeState) {
            if (uiState.supportsManual) {
                CapsuleTabSegment(
                    text = stringResource(R.string.mode_auto),
                    selected = !uiState.isManualMode,
                    onClick = onExitManual
                )
                CapsuleTabSegment(
                    text = stringResource(R.string.mode_manual),
                    selected = uiState.isManualMode,
                    onClick = onEnterManual
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(20.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .defaultMinSize(minWidth = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onScanClick)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = stringResource(R.string.scan_cancel),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_sparkle),
                        contentDescription = null,
                        tint = GlassAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.scan_button),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val thumbCd = if (uiState.lastPhotoUri != null) {
                    stringResource(R.string.open_last_photo)
                } else {
                    stringResource(R.string.no_last_photo)
                }
                val bmp = uiState.lastPhotoThumbnail
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = GlassTouchMinSize, minHeight = GlassTouchMinSize)
                        .semantics { contentDescription = thumbCd }
                        .clickable(
                            enabled = uiState.lastPhotoUri != null,
                            role = Role.Button,
                            onClick = onOpenThumbnail
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(GlassControlHeight)
                            .then(
                                if (bmp == null) {
                                    Modifier.glass(CircleShape, hazeState)
                                } else {
                                    Modifier.clip(CircleShape)
                                }
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val shutterCd = stringResource(R.string.take_photo)
                val shutterRingColor = if (isReady) GlassAccent else Color.White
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
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                GlassIconButton(
                    contentDescription = stringResource(R.string.switch_camera),
                    hazeState = hazeState,
                    enabled = !uiState.isCapturing,
                    onClick = onSwitchCamera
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
}

@Composable
private fun CapsuleTabSegment(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 56.dp)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clip(CircleShape)
                .background(if (selected) GlassAccent else Color.Transparent)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (selected) GlassOnAccent else Color.White,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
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
