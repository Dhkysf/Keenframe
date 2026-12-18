---
trigger: glob
globs: "app/**, gradle/**, *.gradle.kts, settings.gradle.kts"
description: Android app rules - module boundaries, CameraX and Camera2Interop usage, capability gating, analysis pipeline, sensors, ML Kit, Compose UI layout, permissions, lifecycle, Xiaomi/HyperOS quirks.
---

# Android App Rules

## Build
- Package / applicationId `io.github.dhkysf.keenframe`. `minSdk 26`; `compileSdk`/`targetSdk` as created by the Android Studio wizard, at least 36.
- Kotlin DSL Gradle, version catalog `gradle/libs.versions.toml`. Keep the wizard's AGP/Kotlin/Gradle versions unless a task says otherwise.
- `:core` is a `kotlin("jvm")` module with `kotlinx-serialization-json` only (+ `kotlin-test` for tests). `:app` depends on `:core`.
- Debug builds only until P10. Release signing config reads from `keystore.properties` (git-ignored); never commit keystores.

## Package layout in `:app`
`camera/` (CameraX binding, capture, zoom/focus/flash, manual controls) · `guide/` (sensor + analysis adapters → `:core`, overlay drawing) · `scan/` (image prep, HTTP, ScanViewModel) · `settings/` (DataStore, Keystore) · `diagnostics/` (camera report) · `ui/` (screens, theme, components). One ViewModel per screen; state as immutable data classes in `StateFlow`.

## CameraX
- Use CameraX ≥ 1.7 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-compose`). Viewfinder: `CameraXViewfinder` (built-in pinch-to-zoom and tap-to-focus).
- Bind `Preview` + `ImageCapture` + `ImageAnalysis` together. If the device cannot combine all three at the chosen resolution, drop analysis resolution first, never the capture.
- Aspect ratios: 3:4 → `AspectRatio.RATIO_4_3`; 9:16 → `RATIO_16_9`; 1:1 → capture 4:3 and crop to a centred square at save time (ViewPort/crop rect), and the viewfinder shows the same crop.
- Saved photos: `ImageCapture.OutputFileOptions` with MediaStore, `RELATIVE_PATH = Pictures/Keenframe`, display name `KF_yyyyMMdd_HHmmss.jpg`. Set `targetRotation` from an `OrientationEventListener` so landscape shots are saved upright.
- **Manual controls** use the stable Camera2Interop V2 (`camera2Interop { }` / `Camera2Interop.forCameraControl()` + `CameraControl.applyInteropAsync()`): `CONTROL_AE_MODE_OFF` + `SENSOR_SENSITIVITY` + `SENSOR_EXPOSURE_TIME`; WB presets via `CONTROL_AWB_MODE`. EV via `CameraControl.setExposureCompensationIndex`. Read live values from the `TotalCaptureResult` (session capture callback).
- **Capability gating:** ISO/shutter only if `REQUEST_AVAILABLE_CAPABILITIES` contains `MANUAL_SENSOR` for the active camera; ranges from `SENSOR_INFO_SENSITIVITY_RANGE`, `SENSOR_INFO_EXPOSURE_TIME_RANGE`. RAW is out of scope for v0.1.
- Field of view for guide-engine §E: from `LENS_INFO_AVAILABLE_FOCAL_LENGTHS[0]` and `SENSOR_INFO_PHYSICAL_SIZE`, swapped for portrait display, cropped to the aspect ratio. Unit-test the pure part in `:core` if you add math.

## Analysis pipeline
- `ImageAnalysis` 640×480 target, `STRATEGY_KEEP_ONLY_LATEST`, `OUTPUT_IMAGE_FORMAT_YUV_420_888`, single background executor. Throttle to one processed frame per 66 ms. Always `image.close()` in `finally`.
- Per frame: histogram from the Y plane (respect `rowStride`/`pixelStride`; every 4th pixel), ML Kit detection, box mapping to the displayed frame (rotation + crop; mirror for the front camera), then `:core` engine. Publish one `GuideState` per frame.
- ML Kit: `object-detection` (STREAM_MODE, single prominent object, classification off) and `face-detection` (fast mode, no landmarks/contours). Bundled models only. Close detectors in `onCleared`.
- Pause analysis when the app is not resumed; unbind on `ON_STOP`.

## Sensors
- `TYPE_GRAVITY` (fallback `TYPE_ACCELEROMETER` + low-pass) at `SENSOR_DELAY_GAME` for the level. `TYPE_GYROSCOPE` only while a target frame is active, integrated to `turnRightDeg`/`tiltDownDeg` in display orientation (portrait: rotation about device y = turn, about device x = tilt; check signs on the phone with the owner, then record them in DECISIONS).
- Unregister listeners in `onPause`.

## UI (Compose, Material 3)
- Dark UI over a full-bleed viewfinder. Top bar: flash, aspect ratio, guide toggle, settings. Bottom: last-photo thumbnail, shutter (ring = accent when `ready`), camera flip. Above the shutter: mode pill (Auto/Manual) and the **Scan** button.
- Adaptive `ScanTipCard`: if `freeGap >= 104 dp` under the preview, place below the preview; else compact above the zoom chip.
- Overlay layers (top to bottom): hint chip (one primary hint, plain words + arrow icon), exposure chip, target frame / subject box + target dot, level line, grid. Chips have a scrim for ≥ 4.5:1 contrast.
- The app is locked to portrait; icons and chips rotate to match device orientation (animated 200 ms).
- Hints change at most every 400 ms (debounce) so text does not flicker; the arrow may update every frame.
- Haptic: `HapticFeedbackConstants.CONFIRM` (API 30+, else `VIRTUAL_KEY`) on the `ready` rising edge only; off when the setting is off.
- Every control has a `contentDescription`; touch targets ≥ 48 dp. TalkBack announces a new primary hint at most every 3 s.

## Permissions and lifecycle
- `CAMERA` (runtime, with rationale + "Open settings" when permanently denied), `INTERNET`, and `WRITE_EXTERNAL_STORAGE` with `android:maxSdkVersion="28"` (ADR-15; requested at runtime only on API 26–28 on first capture). Note that ML Kit's Google transport library merges `ACCESS_NETWORK_STATE` into the manifest. Nothing else.
- Survive rotation of the device and background/resume without leaking the camera, detectors, or sensor listeners.

## Xiaomi / HyperOS notes (POCO F4 GT)
- Installing from Android Studio/adb needs Developer options → **USB debugging** and **Install via USB** (HyperOS may ask for a Mi account to enable it).
- Do not trust capabilities from memory: the P02 device report in `docs/DECISIONS.md` is the source of truth.
