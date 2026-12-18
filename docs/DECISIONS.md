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
- **Decision:** `:app` — AndroidX/Compose from the wizard, CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-compose`), ML Kit `object-detection` + `face-detection` (bundled), `kotlinx-coroutines-android`, DataStore Preferences, `lifecycle-viewmodel-compose`. `:core` — `kotlinx-serialization-json` only; tests `kotlin-test`. Anything else needs a new ADR and the owner's OK.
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

## ADR-14: Device capabilities of the POCO F4 GT (pending P02)
- **Decision:** _To be filled from the P02 camera report_: hardware level and `MANUAL_SENSOR` per camera, ISO/exposure ranges, EV step, zoom range, logical multi-camera behaviour.
- **Consequence:** Decides what P05 manual mode and P06c scene presets may offer.
