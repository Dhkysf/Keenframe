# Keenframe — Product Requirements Document

- **Status:** Draft v0.1 (planning, no code yet)
- **Owner:** Adhika Yusuf (GitHub `Dhkysf`)
- **Repo:** `Dhkysf/Keenframe` (public, MIT)
- **Platform:** Android (phones), Kotlin + Jetpack Compose
- **Last updated:** 2026-12-18

## 1. Summary

Keenframe is an Android camera app that **coaches you while you shoot**. Most people never learn framing, horizon levelling, or exposure. Keenframe works this out with them, live, before they press the shutter:

- **Live guide (on-device, offline, free):** a level indicator, a rule-of-thirds grid, subject detection with "turn left / tilt up / step back" hints, exposure hints, and a shutter ring that lights up when the shot is lined up.
- **AI Scan (optional, cloud):** one tap sends a single downscaled frame to your choice of Gemini, OpenAI, OpenRouter or Anthropic (**bring your own key**). The model returns the best crop for the scene, the shooting angle, an exposure suggestion, and up to 3 short tips. Keenframe then guides the user into that frame (where to turn, how far to zoom) and lights the shutter when they are there.
- **Your frame:** the user can also draw the frame they want on the viewfinder. The same guidance brings them to it, without AI.
- **Manual mode:** ISO, shutter speed, exposure compensation, and white balance, but only on phones whose camera actually reports manual support.

The name says the idea: a **keen** eye for the **frame**.

## 2. Problem

1. Phone cameras are good, but most photos are badly framed: tilted horizons, the subject dead centre or cut off, too much empty space, blown-out skies.
2. Photography advice ("rule of thirds", "expose for the highlights") is abstract. People do not know what to change in *this* scene right now.
3. Pro/manual modes show ISO and shutter numbers with no explanation, so beginners never use them.
4. Apps that do AI framing guidance (Framed, Framewise AI, Compose: AI Camera) are almost all **iPhone-only** and usually subscription-based. Android users have few options.

## 3. Target users

| Persona | Situation | What they need |
|---|---|---|
| **Casual shooter** (primary) | Takes photos of friends, food, trips; no photography knowledge | Simple, glanceable hints; a clear "now shoot" signal; nothing to configure |
| **Learner** | Wants to get better, curious about manual settings | To see *why* a framing is better; manual controls with plain-language explanations |
| **Content creator** | Shoots products or portraits for social media | Consistent framing, aspect ratios (4:5, 9:16), quick AI suggestions on location |

Language: English and Indonesian UI at v0.1 (the app is meant to be universal; Indonesian is the owner's home market).

## 4. Goals and non-goals

### Goals (v0.1)
- G1. Live guide that works **offline, with no account and no key**, on any supported phone.
- G2. AI Scan with **your choice of Gemini, OpenAI, OpenRouter or Anthropic (bring your own key)**: no Keenframe server, no sign-up, no subscription.
- G3. Guide-to-frame: from an AI frame or a user-drawn frame to an aligned shot, with clear directions and a ready signal.
- G4. Honest manual mode: controls appear only when the camera supports them; otherwise the app says so.
- G5. Privacy by default: nothing leaves the phone unless the user taps Scan.
- G6. Proof instead of claims: all decision logic lives in a pure Kotlin module with pinned, offline tests.

### Non-goals (v0.1)
- iOS, tablets-first layouts, Wear OS.
- Photo editor, film looks, frames, or a photo library (planned for v0.2+, see §10).
- Video recording.
- Pose library / pose guides (v0.2+).
- Our own backend, accounts, cloud sync, analytics, or ads.
- Bundling a shared API key, or any paid tier.
- Claiming "professional" results or computational-photography features (night mode, HDR stacking).

## 5. Landscape and differentiation

Checked on 2026-12-14:

| Product | Platform | What it does | Gap Keenframe fills |
|---|---|---|---|
| Framed — Take Aesthetic Photos | iOS only | Scan finds the best framing, zoom, exposure and angle; draw-your-frame; live tracking; RAW + manual; full editor; 200+ poses | Not on Android |
| Framewise AI, Compose: AI Camera, Compoz | Mostly iOS | AI composition coaching / scoring | Not on Android; closed |
| Stock Android cameras / Pro modes | Android | Grid lines, sometimes a level; manual sliders | No coaching, no "where to move" guidance |
| Open Camera and similar | Android | Excellent manual control | No AI or composition guidance |

**Keenframe's differentiators**
1. **Android-first** AI framing coach.
2. **Offline live guide** that is useful even without AI.
3. **BYOK AI Scan**: your choice of Gemini, OpenAI, OpenRouter or Anthropic (bring your own key), no Keenframe account.
4. **Capability-honest manual mode**, based on a real device report.
5. **Open source** with pinned tests for every rule.

Keenframe borrows **ideas** from the products above, never their code, text, or assets.

## 6. Features and requirements

Priority: **P0** is required for v0.1, **P1** should ship in v0.1, **P2** comes later.

### F1. Camera basics — P0
- Full-screen viewfinder, back and front camera, tap to focus, pinch to zoom, flash (off/auto/on).
- Aspect ratios 3:4 (default), 9:16, 1:1. 4:5 is a crop of 3:4 at save time (P1).
- Photos are saved to the phone's gallery (`Pictures/Keenframe`) via MediaStore, with correct orientation. No storage permission needed on Android 10+.
- Last-photo thumbnail opens the photo in the system gallery.
- **Acceptance:** owner checklist in `docs/PLAN.md` §6 (P03).

### F2. Device camera report — P0 (spike)
- A diagnostics screen lists, per camera: facing, hardware level, capabilities (MANUAL_SENSOR, RAW, …), ISO range, exposure-time range, EV range and step, zoom range, focal lengths, sensor size, and physical cameras. "Copy report" puts it on the clipboard.
- Its output decides what manual mode offers (ADR after P02).
- **Acceptance:** the owner's POCO F4 GT report is recorded in `docs/DECISIONS.md`.

### F3. Live guide — P0
- **Level:** horizon line that turns accent-coloured when level (±1.5°, hysteresis to 2.0°), with "rotate" hints; works in portrait and landscape; hidden when the phone points straight down/up (overhead shots).
- **Grid:** rule-of-thirds lines (toggle).
- **Subject guide:** detects the most prominent subject (on-device ML Kit object + face detection), shows its box, the target point, and one hint: turn left/right, tilt up/down, move closer, step back.
- **Exposure hint:** from the preview's brightness histogram ("highlights clipping → EV −0.7").
- **One hint at a time**, by priority: level → subject size/cut-off → placement → exposure.
- **Ready signal:** when level, subject OK, and placement OK for 300 ms, the shutter ring lights up and the phone gives one short haptic tick.
- Composition modes: Thirds (default) and Center.
- All numbers and rules: `.agents/rules/guide-engine.md`; pinned cases: `core/src/test/resources/guide/`.
- **Acceptance:** all pinned guide cases pass; owner checklist (P04b).

### F4. Manual mode — P1
- ISO, shutter speed, EV, and white-balance presets, shown only when the device report allows them (MANUAL_SENSOR for ISO/shutter). Otherwise only EV and WB presets, with a short "your phone's camera does not allow manual ISO/shutter for other apps" note.
- Each control has a one-line plain-language explanation ("Faster shutter = freezes motion, darker photo").
- A small badge shows the current settings; "Auto" resets everything.
- **Acceptance:** owner checklist (P05) on the POCO F4 GT.

### F5. AI Scan — P0
- One **Scan** button. On tap: grab the current analysis frame, downscale to 1024 px on the long edge, JPEG quality 80, no EXIF/location, then send it to your chosen provider (Gemini, OpenAI, OpenRouter or Anthropic) with a fixed prompt and a JSON schema.
- Response: best crop (`frame_box_2d`), angle, scene type, EV, flash, up to 3 tips, confidence. Everything is validated and clamped in `:core` before the UI sees it (`.agents/rules/ai-scan.md`).
- The target frame is drawn on the viewfinder. Guidance (turn / tilt / zoom / move closer) brings the user into it; it follows the phone's movement using the gyroscope. The tip card shows the tips and the scene label; low confidence says "Not sure about this one".
- Clear error messages: no key, invalid key, quota reached, offline, timeout, blocked image, server error.
- **Acceptance:** pinned validator/target/error cases pass; owner Scan eval of 10 scenes (`docs/PLAN.md` §7.3).

### F6. Your frame — P1
- Long-press and drag on the viewfinder draws a frame. It snaps to the photo's aspect ratio and uses the same guidance as F5. Works offline.

### F7. Settings and key management — P0
- Provider & API key (per provider: Gemini, OpenAI, OpenRouter, Anthropic): paste, mask, "Test key", remove. Link to Google AI Studio's key page for Gemini. The key is encrypted with an Android Keystore key and stored only on the phone. It is never logged, exported, or put in backups.
- Model: **Fast** (default) or **Better**, plus "Custom model ID" (advanced). Defaults in ADR-08.
- Guide toggles: grid, level, subject guide, exposure hints, haptics; composition mode.
- About: version, licences, privacy note, link to the repo.

### F8. Onboarding and permissions — P1
- 3 short cards: what the guide does, what Scan does (and that it sends one photo to your chosen provider with your key), privacy.
- Camera permission request with a clear rationale; if denied, a screen with a button to the app settings.
- No location, microphone, or contacts permissions (WRITE_EXTERNAL_STORAGE only with maxSdkVersion="28" on Android 8–9, ADR-15).

### F9. Localisation and accessibility — P1
- English (default) and Indonesian strings for every UI text. AI tips come back in the app language.
- TalkBack labels on every control; hints are also announced (rate-limited). Minimum touch target 48 dp. Text contrast ≥ 4.5:1 on the viewfinder overlays (scrim behind chips).

### F10. Proof — P0
- `:core` unit tests (JVM, offline) with pinned cases measured by Adaya's reference implementation.
- Owner checklists after each UI milestone, with screenshots in the PR/commit discussion.
- `docs/PROGRESS.md` updated in every task commit.

## 7. Privacy and safety policy (applies to every feature)

1. Keenframe itself makes **one** kind of network request: the AI Scan / Test-key call to the chosen provider (`generativelanguage.googleapis.com`, `api.openai.com`, `openrouter.ai`, or `api.anthropic.com`), and only after a user tap.
2. The Scan image is a 1024 px JPEG without EXIF. It is never stored by Keenframe after the call.
3. The API key never leaves the phone except in the request header to the chosen provider. Never logged; excluded from Android backups.
4. No analytics, crash reporting services, ads, or trackers in Keenframe's own code.
5. Third-party disclosure: Google ML Kit's on-device APIs may send usage metrics to Google under the ML Kit terms; free AI plans (Gemini free tier, OpenRouter free models) may log or use submitted photos. Both are stated in onboarding and `PRIVACY.md` (wording re-checked at release, P09).
6. Photos are saved only to the user's gallery.

## 8. Technical overview

```
Keenframe/
├── app/                     ← Android app (Compose UI, CameraX, sensors, ML Kit, HTTP, Keystore)
│   └── src/main/java/io/github/dhkysf/keenframe/
│       ├── camera/  guide/  scan/  settings/  ui/  diagnostics/
├── core/                    ← pure Kotlin/JVM: all decision logic, no Android imports
│   ├── src/main/kotlin/io/github/dhkysf/keenframe/core/  (guide/, scan/, util/)
│   └── src/test/            ← kotlin.test + pinned JSON fixtures
├── docs/                    ← PLAN, PROGRESS, DECISIONS
├── .agents/                 ← rules + dev skills for coding agents
└── PRD.md, AGENTS.md, README.md, PRIVACY.md, LICENSE
```

- Kotlin, Jetpack Compose (Material 3), CameraX ≥ 1.7 with the stable Camera2Interop V2 for manual controls, `camera-compose` viewfinder.
- ML Kit object detection (stream mode, prominent object) + face detection, bundled models.
- Provider REST APIs (Gemini, OpenAI, OpenRouter, Anthropic) over `HttpURLConnection` + kotlinx-serialization; coroutines.
- Settings in DataStore Preferences; key ciphertext encrypted with an AES-GCM key in Android Keystore.
- `minSdk 26`, `targetSdk`/`compileSdk` ≥ 36 (Google Play requirement since 31 Aug 2026).
- Package / applicationId: `io.github.dhkysf.keenframe`.

## 9. Success metrics

- v0.1 release: all `:core` tests pass; all owner checklists ticked on the POCO F4 GT; Scan eval ≥ 8/10 scenes rated "useful".
- Performance on the POCO F4 GT: guide hints update at ≥ 10 analysis fps; shutter-to-saved ≤ 1.5 s; Scan median ≤ 6 s on Wi-Fi with the Fast model.
- Stability: no crash in a 15-minute mixed session (guide + 5 scans + manual mode + rotate + background/resume).
- Adoption (3 months after release): GitHub stars/issues from people other than the owner; at least one tester on a non-Xiaomi phone.

## 10. Release plan

- **v0.1.0:** F1–F3, F5, F7, F10 (P0) plus F4, F6, F8, F9 (P1). Signed APK on GitHub Releases. Milestones P00–P10 in `docs/PLAN.md`.
- **v0.2 ideas (P2):** photo editor (light/colour basics), film looks, frames with shot settings, pose guides for people photos, 4:5 export presets, RAW (DNG) capture if the device report allows, a Play Store release (closed testing first), more languages.

## 11. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Xiaomi/POCO limits Camera2 manual control for third-party apps | P02 device-report spike before building manual mode; capability-gated UI |
| Provider model names change (they did several times in 2026) | Model ID is a setting with presets; `MODEL_NOT_FOUND` error tells the user to pick another; presets reviewed at release |
| AI frame boxes are wrong or vague | Validator clamps/defaults; confidence shown; user can redraw the frame; Scan eval before release |
| Gyroscope drift moves the target frame over time | Target expires after 20 s or on large movement; "Scan again" button; documented limit (ADR-07) |
| Users paste a key and hit free-tier limits | Clear `QUOTA` message with a link to AI Studio usage; Scan is optional, guide still works |
| Battery/heat from continuous analysis | Analysis at ≤ 15 fps, 640×480, `STRATEGY_KEEP_ONLY_LATEST`; analysis paused when the app is in the background |
| Agent cannot test on a real phone | `:core` holds the logic (testable offline); owner checklists + screenshots after each UI milestone |
| Name collision | "Keenframe" checked 2026-12-14: no camera/photo app found; `keenframe.com` is a photographer's portfolio site, so the project uses GitHub Pages, not a custom domain (ADR-12) |

## 12. Open questions

1. Default composition mode for detected faces: Thirds or Center? (Proposed: Thirds; revisit after the owner checklist.)
2. Should Scan run automatically when the scene changes a lot? (Proposed: no in v0.1; quota and privacy.)
3. Play Store in v0.1 or v0.2? (Proposed: v0.2; new personal developer accounts must run a closed test first — re-check Google's current rule at that time.)
