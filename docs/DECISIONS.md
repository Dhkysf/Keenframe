# Architecture Decisions (Keenframe)

Short log of key decisions. Do not reverse one silently: add a new ADR that marks the old one **Superseded**.

## ADR-01: Android only, native Kotlin + Jetpack Compose
- **Decision:** v0.1 targets Android phones only, written in Kotlin with Compose (Material 3).
- **Why:** The owner has no Mac (iOS builds need Xcode). Real manual camera control (ISO, shutter) needs Camera2, which Flutter/React Native camera plugins and the web `getUserMedia` API do not expose properly. Competitors with AI framing guidance are mostly iOS-only, so Android is the gap.
- **Rejected:** Flutter (camera plugin lacks manual sensor control), PWA (no manual control, weak sensor access), Kotlin Multiplatform (no iOS target possible anyway).

## ADR-02: CameraX ≥ 1.7 with Camera2Interop V2 for manual control
- **Decision:** CameraX for preview/capture/analysis; manual ISO/shutter/WB through the stable Camera2Interop V2 API (no opt-in since CameraX 1.7.0, 2026-11-18). Viewfinder: `CameraXViewfinder` from `camera-compose`.
- **Why:** CameraX handles device quirks and lifecycle; V2 interop gives Camera2 keys without dropping to raw Camera2.
- **Consequence:** Manual controls are only offered when the device reports `MANUAL_SENSOR` (ADR-14).

## ADR-03: Hybrid AI — offline live guide + optional cloud Scan
- **Decision:** All live guidance runs on the phone (sensors, ML Kit, rule engine). Gemini is used only when the user taps Scan.
- **Why:** The guide must be free, instant (≥ 10 fps), and work offline/without a key. A vision LLM is too slow and costly for every frame, but good at judging a scene once.

## ADR-04: BYOK Gemini over REST, no backend
- **Decision:** The user pastes their own Gemini API key. The app calls `generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` directly with `HttpURLConnection`, key in the `x-goog-api-key` header. No Firebase, no Keenframe server.
- **Why:** No hosting cost, no accounts, no shared key to abuse; free within Google's free tier. Firebase AI Logic would need a Firebase project per user.
- **Consequences:** Clear error mapping (ai-scan.md); the key is stored encrypted (ADR-09).

## ADR-05: Allowed dependencies
- **Decision:** `:app` — AndroidX/Compose from the wizard, CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-compose`), ML Kit `object-detection` + `face-detection` (bundled), `kotlinx-coroutines-android`, DataStore Preferences, `lifecycle-viewmodel-compose`, `dev.chrisbanes.haze:haze` (1.7.2, see ADR-22). `:core` — `kotlinx-serialization-json` only; tests `kotlin-test`. Anything else needs a new ADR and the owner's OK.
- **Why:** Small, auditable app; fewer licences and privacy surprises. HTTP is one POST + one GET, so no OkHttp/Retrofit/Ktor.

## ADR-06: Pure `:core` module holds all decisions
- **Decision:** Every rule, threshold, formula, prompt, schema, validator and error mapping lives in a `kotlin("jvm")` module without Android imports. `:app` only adapts platform data and draws.
- **Why:** The agent cannot test on a phone, but it can run JVM tests. Adaya can check the logic against a reference implementation without an emulator.

## ADR-07: Coordinates, hint semantics, and target tracking
- **Decision:** Normalized upright-display coordinates; hints describe phone movement. A target frame is stored as angles (yaw, pitch, half-width) relative to the optical axis and tracked with the integrated gyroscope; it expires after 20 s, beyond 45°, on camera switch, or on Clear.
- **Why:** Angles stay correct across zoom changes and need no visual tracking. One coordinate convention avoids sign bugs between ML Kit, the overlay and Gemini boxes.
- **Known limit:** Gyro drift and translation (walking) are not compensated in v0.1; the user re-scans. Visual re-anchoring is backlog.

## ADR-08: Gemini model presets (provisional)
- **Decision:** Fast = `gemini-3.5-flash-lite` (`thinkingLevel: minimal`, default); Better = `gemini-4-hydrogen` (`thinkingLevel: low`); Custom ID allowed. All in `ModelPresets.kt`.
- **Why:** Both were on the free API tier on 2026-12-18 (Google "Choosing a model" page: Flash-Lite fastest/cheapest, Hydrogen fast and stronger; Neon/Carbon need the paid tier). Scan latency matters more than deep reasoning.
- **Status:** Final default chosen from the Scan eval (PLAN §7.3). Re-check at every release; Google renamed/deprecated models several times in 2026 (e.g. `gemini-4-argon`).

## ADR-09: API key in Android Keystore, no backups
- **Decision:** AES-256-GCM key in `AndroidKeyStore`; ciphertext + IV in DataStore Preferences; `allowBackup="false"`.
- **Why:** `androidx.security:security-crypto` (EncryptedSharedPreferences) is deprecated, and `datastore-tink` was still alpha (1.3.0-alpha, 2026). Keystore is platform API, no extra dependency.

## ADR-10: Privacy defaults
- **Decision:** Keenframe sends nothing except a tapped Scan/Test-key request. Scan image = displayed crop, 1024 px, JPEG 80, no EXIF, never stored. No location permission, no analytics. ML Kit metrics and Gemini free-tier data use are disclosed.
- **Why:** A camera app sees private scenes; trust is part of the product.

## ADR-11: Languages
- **Decision:** UI in English (default) and Indonesian. AI tips in the UI language. Dev docs, code, commits, and agent replies in English.
- **Why:** Universal product; the owner's home market is Indonesia; the owner works with coding agents in English.

## ADR-12: Name "Keenframe", package `io.github.dhkysf.keenframe`
- **Decision:** App name Keenframe; repo `Dhkysf/Keenframe`; applicationId `io.github.dhkysf.keenframe`.
- **Why:** "Keen eye for the frame". Name search on 2026-12-14 found many taken camera-coach names (Framewise, FrameCoach, ShotCoach, LensCoach, LensMate, FrameCue, Framecraft, Lumen, Thirds Camera, LevelShot, Composure, GoodAngle …) but no app called Keenframe. `keenframe.com` is a photographer's portfolio and "Keenframe®" a chess-board design concept, so: no custom domain, the website (if any) is GitHub Pages. `io.github.<user>` is a namespace the owner controls.

## ADR-13: minSdk 26, target ≥ 36, MIT
- **Decision:** `minSdk 26` (Android 8.0); `targetSdk` ≥ 36 (Google Play requires API 36 for new apps/updates from 2026-08-31); MIT licence.
- **Why:** Covers nearly all active phones while keeping old-device camera quirks manageable; Play-ready from day one.

## ADR-14: Device capabilities of the POCO F4 GT
- **Source:** owner's P02 camera report, 2026-12-18 (Xiaomi 21121210G ingres, Android 14 / SDK 34, app 0.1.0-dev).
- **Cameras exposed to apps:** only 0 (BACK, 26 mm-class main, focal 5.43 mm, f/1.89, sensor 7.3984×5.5552 mm, pixel array 4624×3472) and 1 (FRONT, focal 3.14 mm, f/2.24, sensor 4.1472×3.1232 mm). No logical multi-camera and no physical ids, so the 8 MP ultra-wide and 2 MP macro are not available to third-party apps. Zoom ratio 1.0–10.0 on both (digital above 1×).
- **Back (0):** hardware level LEVEL_3; capabilities include MANUAL_SENSOR, MANUAL_POST_PROCESSING, RAW, READ_SENSOR_SETTINGS, BURST_CAPTURE. ISO 50–3200 (max analog 3200). Exposure time 61 µs–1 s (1/16393 s–1 s). EV index −24..24, step 1/6 (= −4..+4 EV). AF: OFF, AUTO, MACRO, CONTINUOUS_VIDEO, CONTINUOUS_PICTURE. AE: OFF, ON, ON_AUTO_FLASH, ON_ALWAYS_FLASH. AWB: AUTO + 7 presets + OFF. Flash yes. OIS: none. Largest JPEG/YUV by area 3472×3472 (the full 4624×3472 is RAW-only).
- **Front (1):** LEVEL_3, MANUAL_SENSOR reported; ISO 50–3200; exposure 88 µs–3.17 s; EV −24..24 step 1/6; AF OFF only (fixed focus); no flash.
- **Displayed FOV (portrait 3:4, from displayedFov):** back H 54.13° × V 68.53°; front H 52.70° × V 66.88°. The pinned target fixtures use 53.0° × 67.3° as an input; that stays valid because FOV is a parameter. The app uses the real values per camera.
- **Decisions:**
  1. Manual ISO/shutter (P05) is allowed on both cameras because both report MANUAL_SENSOR. Verified on the phone in P05 (no "didn't apply" warnings).
  2. Shutter UI range: 1/8000 s–1 s on the back camera (clamped to the reported range); ISO 50–3200.
  3. Scene presets: action 1/500 s and night 1/15 s both fit the range; ISO clamp 50–3200.
  4. Tap-to-focus and focus ring only when AF AUTO is available (back yes, front no). Flash UI only when a flash unit exists (back yes, front no).
  5. No lens switching and no ultra-wide in v0.1. Guidance may ask for zoom up to 10×, but above ~2× it is a digital crop; P06c shows a "digital zoom, lower detail" note above 2×.
  6. No OIS, so the night preset keeps the "brace the phone" tip.
  7. RAW (DNG, 4624×3472) is possible later (v0.2 backlog).
- **Revisit when:** a tester with another phone sends a report; HyperOS updates change the report.

## ADR-15: Gallery saving on Android 8–9 needs WRITE_EXTERNAL_STORAGE (maxSdkVersion 28)
- **Decision:** Declare WRITE_EXTERNAL_STORAGE with android:maxSdkVersion="28". Request it at runtime only on API 26–28, and only when the user first takes a photo.
- **Why:** On Android 10+ an app can add photos to MediaStore without any storage permission. On Android 8–9 (minSdk 26), inserting into the shared Pictures collection needs this permission. maxSdkVersion="28" means it is never requested or shown on Android 10+.
- **Rejected:** raising minSdk to 29 (drops Android 8–9 phones for one permission); saving to app-private storage (photos would not appear in the gallery).

## ADR-16: Front-camera mirroring is a user setting (default ON)
- **Decision:** Saved front-camera photos follow a "Mirror front camera" setting (default ON). Live front-camera preview stays mirrored in both cases. Back-camera photos are never mirrored.
- **Why:** Matches stock-camera convention (selfies saved as seen in the preview) while letting users turn it OFF so text in selfies reads correctly.
- **Consequence:** The setting is read at capture time and passed to `ImageCapture.Metadata.isReversedHorizontal`, so toggling it requires no camera rebind.

## ADR-17: Ready haptic follows the system (silent mode mutes it)
- **Decision:** Use `View.performHapticFeedback` only, with no `VIBRATE` permission and no override of silent mode.
- **Why:** Respect the user's sound/vibration setting, the shutter ring already shows "ready" visually, and `FLAG_IGNORE_GLOBAL_SETTING` is ignored on Android 13+ anyway.

## ADR-18: Manual mode turns off auto flash and exposure hints
- **Decision:** While Manual mode is active, hide the flash button (force flash OFF) and turn off the live guide's exposure hints (`exposure = null` to `combine`). Level and subject hints keep working.
- **Why:** With `CONTROL_AE_MODE_OFF`, auto flash and EV compensation have no effect; showing them would mislead the user.

## ADR-19: Gyro sign convention for target tracking
- **Decision:** For the back camera, `turnRight = −∫wy` and `tiltDown = −∫wx` (rad/s integrated in portrait-locked device coordinates). For the front camera, both signs are flipped because the preview is mirrored and the lens faces the user. Rotation about `z` is ignored.
- **Why:** Matches Android's right-hand rule around `+y` (up) and `+x` (right) in portrait orientation.
- **Status:** Confirmed on the POCO in P06c: frame stays on the object when turning, back and front camera.

## ADR-20: A drawn frame marks the subject; Keenframe adds context
- **Decision:** A user-drawn box ("Your frame") marks the subject, not the final crop. Keenframe builds a square photo frame around it where the subject's larger side fills `SUBJECT_FILL = 0.4` (40 % of the frame width, capped at frame size 1.0) and places the subject on the active Composition point (Thirds or Center), read at creation time. The subject centre is tracked as a second angular target and drawn as an accent dot. AI Scan boxes keep the crop meaning (Gemini already returns a full composition).
- **Why:** Owner feedback after P06c: drawing tightly around a cup on a desk forced 2.7–3× digital zoom and cropped out all surroundings, and gyro tracking cannot see the user stepping closer (ADR-07). A subject-plus-context frame matches what people expect from drawing around what caught their eye.
- **Revisit when:** Revisit the `0.4` fill value after more real-world shooting.

## ADR-21: Scan supports four bring-your-own-key providers
- **Decision:** Scan supports Gemini, OpenAI, OpenRouter (OpenAI-compatible), and Anthropic, with one key per provider, all over plain HTTPS directly from the phone and no Keenframe server.
- **Why:** The owner's Gemini key is refused for generation by Google (403), and the owner and a friend test with OpenRouter and Anthropic keys. OpenRouter's `:free` models give a no-cost option (20 requests/min, 50/day on accounts with less than $10 of credits, per OpenRouter's limits page, checked 2026-12-18).
- **Consequences:** `AGENTS.md` §2 network rule extends to `api.openai.com`, `openrouter.ai`, and `api.anthropic.com`. ADR-04 is superseded only in its "Gemini only" part.

## ADR-22: Smoked-glass overlays with Haze 1.7.2
- **Decision:** Camera, guide, and scan overlays use a unified smoked-glass style (`ui/glass/Glass.kt`) powered by `dev.chrisbanes.haze:haze:1.7.2` (core only, no `haze-materials`). While "Glass blur" is ON (default), `CameraXViewfinder` uses `ImplementationMode.EMBEDDED` (TextureView) and acts as the sole `hazeSource`. A Settings → Appearance → "Glass blur" switch disables the blur effect and switches the viewfinder back to `ImplementationMode.EXTERNAL`.
- **Why:** Haze 2.x requires `kotlin-stdlib` 2.4 (Keenframe is on Kotlin 2.2.10), and 1.7.3 pulls Compose UI 1.12 / stdlib 2.3; 1.7.2 stays compatible with our toolchain. `EMBEDDED` is required because `EXTERNAL` (`SurfaceView`) cannot be captured for backdrop blur.
- **Consequences:** ADR-05's `:app` dependency list gains `dev.chrisbanes.haze:haze:1.7.2`.
