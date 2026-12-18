package io.github.dhkysf.keenframe

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dhkysf.keenframe.camera.CameraPreviewScreen
import io.github.dhkysf.keenframe.camera.CameraViewModel
import io.github.dhkysf.keenframe.diagnostics.CameraReportScreen
import io.github.dhkysf.keenframe.scan.ScanViewModel
import io.github.dhkysf.keenframe.settings.ApiKeyStore
import io.github.dhkysf.keenframe.settings.SettingsRepository
import io.github.dhkysf.keenframe.settings.SettingsScreen
import io.github.dhkysf.keenframe.ui.onboarding.OnboardingScreen
import io.github.dhkysf.keenframe.ui.theme.KeenframeTheme

private enum class AppScreen {
    CAMERA,
    SETTINGS,
    CAMERA_REPORT,
    ONBOARDING
}

class MainActivity : ComponentActivity() {
    private val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(applicationContext)
    }

    private val apiKeyStore: ApiKeyStore by lazy {
        ApiKeyStore(applicationContext)
    }

    private val cameraViewModel: CameraViewModel by lazy {
        ViewModelProvider(this, CameraViewModel.factory(settingsRepository))[CameraViewModel::class.java]
    }

    private val scanViewModel: ScanViewModel by lazy {
        ViewModelProvider(this, ScanViewModel.factory(apiKeyStore, settingsRepository))[ScanViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            KeenframeTheme {
                KeenframeRoot(
                    cameraViewModel = cameraViewModel,
                    scanViewModel = scanViewModel
                )
            }
        }
    }
}

@Composable
private fun KeenframeRoot(
    cameraViewModel: CameraViewModel,
    scanViewModel: ScanViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var screen by rememberSaveable { mutableStateOf(AppScreen.CAMERA) }
    val uiState by cameraViewModel.uiState.collectAsState()
    val scanState by scanViewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.isSettingsLoaded, uiState.onboardingDone, hasPermission) {
        if (uiState.isSettingsLoaded && uiState.onboardingDone && !hasPermission && !permissionRequested) {
            permissionRequested = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = hasPermission && screen != AppScreen.CAMERA) {
        screen = when (screen) {
            AppScreen.CAMERA_REPORT -> AppScreen.SETTINGS
            AppScreen.ONBOARDING -> AppScreen.SETTINGS
            AppScreen.SETTINGS -> AppScreen.CAMERA
            AppScreen.CAMERA -> AppScreen.CAMERA
        }
    }

    when {
        !uiState.isSettingsLoaded -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black)
        )
        !uiState.onboardingDone -> OnboardingScreen(
            onFinish = { cameraViewModel.setOnboardingDone(true) }
        )
        screen == AppScreen.ONBOARDING -> OnboardingScreen(
            onFinish = { screen = AppScreen.SETTINGS }
        )
        !hasPermission -> PermissionRationaleScreen(
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            }
        )
        screen == AppScreen.CAMERA_REPORT -> CameraReportScreen(
            onBack = { screen = AppScreen.SETTINGS }
        )
        screen == AppScreen.SETTINGS -> SettingsScreen(
            mirrorFrontCamera = uiState.mirrorFrontCamera,
            onMirrorFrontCameraChange = cameraViewModel::setMirrorFrontCamera,
            glassBlurEnabled = uiState.glassBlurEnabled,
            onGlassBlurEnabledChange = cameraViewModel::setGlassBlurEnabled,
            gridEnabled = uiState.gridEnabled,
            onGridEnabledChange = cameraViewModel::setGridEnabled,
            levelEnabled = uiState.levelEnabled,
            onLevelEnabledChange = cameraViewModel::setLevelEnabled,
            exposureHintsEnabled = uiState.exposureHintsEnabled,
            onExposureHintsEnabledChange = cameraViewModel::setExposureHintsEnabled,
            hapticsEnabled = uiState.hapticsEnabled,
            onHapticsEnabledChange = cameraViewModel::setHapticsEnabled,
            subjectGuideEnabled = uiState.subjectGuideEnabled,
            onSubjectGuideEnabledChange = cameraViewModel::setSubjectGuideEnabled,
            composition = uiState.composition,
            onCompositionChange = cameraViewModel::setComposition,
            scanProvider = uiState.scanProvider,
            onScanProviderChange = cameraViewModel::setScanProvider,
            hasApiKey = scanState.keyMeta.hasKey,
            apiKeyLast4 = scanState.keyMeta.last4,
            keyCorruptedSeq = scanState.keyCorruptedSeq,
            keySaveErrorSeq = scanState.keySaveErrorSeq,
            onConsumeKeySaveError = scanViewModel::consumeKeySaveError,
            testKeyState = scanState.testKeyState,
            onSaveApiKey = { scanViewModel.saveApiKey(uiState.scanProvider, it) },
            onRemoveApiKey = { scanViewModel.removeApiKey(uiState.scanProvider) },
            onTestApiKey = {
                scanViewModel.testApiKey(
                    uiState.scanProvider,
                    uiState.scanModelChoice,
                    uiState.scanCustomModelId
                )
            },
            scanModelChoice = uiState.scanModelChoice,
            onScanModelChoiceChange = cameraViewModel::setScanModelChoice,
            scanCustomModelId = uiState.scanCustomModelId,
            onScanCustomModelIdChange = cameraViewModel::setScanCustomModelId,
            onOpenCameraReport = { screen = AppScreen.CAMERA_REPORT },
            onShowIntro = { screen = AppScreen.ONBOARDING },
            onBack = { screen = AppScreen.CAMERA }
        )
        else -> CameraPreviewScreen(
            viewModel = cameraViewModel,
            scanViewModel = scanViewModel,
            onOpenSettings = { screen = AppScreen.SETTINGS }
        )
    }
}

@Composable
private fun PermissionRationaleScreen(onOpenSettings: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.camera_permission_rationale),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = stringResource(R.string.open_settings))
            }
        }
    }
}
