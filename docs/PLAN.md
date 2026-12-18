# Keenframe — Plan

Product scope and requirements: `PRD.md`. This file holds the build order, setup, owner checklists, and acceptance data.

## 1. Goal (v0.1.0)

An Android camera app with an offline live guide, AI Scan using your choice of Gemini, OpenAI, OpenRouter or Anthropic (bring your own key) with guide-to-frame, a user-drawn frame, and capability-gated manual mode. Signed APK on GitHub Releases. Tested on the owner's POCO F4 GT.

## 2. How we work

- One milestone = one prompt (`PNN.md`, written by Adaya, kept outside the repo). Big milestones are split: `PNN` = pure `:core` logic + pinned tests (checkable without a phone), `PNNb`/`PNNc` = Android/UI (checked on the phone).
- The agent commits; the **owner pushes**; Adaya pulls, reviews the diff and test results, and green-lights the next prompt.
- After each UI milestone the owner runs the checklist in §6 and sends screenshots.
- Unknown device behaviour is never assumed: first a spike (P02), then an ADR, then the feature.

## 3. Setup (P00 — owner, by hand, once)

The agent cannot do these well (long downloads, GUI wizards, phone settings).

1. **Android Studio** (latest stable) installed; finish the first-run wizard so the SDK downloads.
2. **New project:** File → New → New Project → **Empty Activity** (the Compose one) → Next:
   - Name `Keenframe`
   - Package name `io.github.dhkysf.keenframe`
   - Save location: a new folder, e.g. `E:\Projects\Keenframe` (no spaces in the path is safest)
   - Minimum SDK **API 26**
   - Build configuration language **Kotlin DSL**
   - Finish, then wait until the Gradle sync at the bottom finishes (first time can take 10+ minutes).
3. **Phone:** Developer options → **USB debugging** ON and **Install via USB** ON (HyperOS may ask you to sign in to a Mi account). Connect by USB, accept the "Allow USB debugging" prompt.
4. Press ▶ **Run** with the POCO selected. "Hello Android!" (or similar) must appear on the phone.
5. **JAVA_HOME** (so the agent can run Gradle): in PowerShell
   `[Environment]::SetEnvironmentVariable('JAVA_HOME','C:\Program Files\Android\Android Studio\jbr','User')`
   then fully restart Antigravity. Check in a new terminal: `& "$env:JAVA_HOME\bin\java.exe" -version`.
6. **adb on PATH** (optional, convenient):
   `$p = [Environment]::GetEnvironmentVariable('Path','User')`
   `[Environment]::SetEnvironmentVariable('Path', "$p;$env:LOCALAPPDATA\Android\Sdk\platform-tools", 'User')`
7. Copy this context pack into the project root (merge folders: `PRD.md`, `AGENTS.md`, `docs/`, `.agents/`, `core/src/test/resources/`).
8. In the project folder: `.\gradlew.bat --version` once in your own terminal (proves Gradle + Java work outside Android Studio).
9. **GitHub:** create an empty public repo `Dhkysf/Keenframe` (no README/licence/gitignore on GitHub). Then `git init`, `git add .`, `git commit -m "chore: initial android studio project and agent context"`, `git branch -M main`, `git remote add origin https://github.com/Dhkysf/Keenframe.git`, `git push -u origin main`. Check that `local.properties` is NOT in the commit (the wizard's `.gitignore` already ignores it).
10. Optional: `codegraph init` in the folder and add `.codegraph/` to `.gitignore`.

Tell Adaya when pushed; P01 starts from that commit.

## 4. Architecture (short)

```
CameraX (Preview + ImageCapture + ImageAnalysis) ──► app/guide adapters ──► :core guide engine ──► GuideState ──► Compose overlay
Sensors (gravity, gyro) ────────────────────────────┘                                          
Scan button ─► app/scan: still → crop/rotate → 1024px JPEG ─► :core ScanRequest ─► HTTP ─► :core ScanValidator ─► target frame (:core §E) ─► overlay
Settings ─► DataStore + Keystore (key)            Diagnostics ─► Camera2 characteristics report
```

### Hint texts (strings.xml; English / Indonesian)

| Hint | en | id |
|---|---|---|
| `PAN_LEFT` / `PAN_RIGHT` | Turn left / Turn right | Putar ke kiri / Putar ke kanan |
| `TILT_UP` / `TILT_DOWN` | Tilt up / Tilt down | Arahkan ke atas / Arahkan ke bawah |
| `ROTATE_CW` / `ROTATE_CCW` | Straighten ↻ / Straighten ↺ | Luruskan ↻ / Luruskan ↺ |
| `MOVE_CLOSER` / `STEP_BACK` | Move closer / Step back | Mendekat / Mundur sedikit |
| `ZOOM_IN` / `ZOOM_OUT` | Zoom in / Zoom out | Perbesar zoom / Perkecil zoom |
| `EV_UP` / `EV_DOWN` | Too dark · tap for EV +0.7 / Too bright · tap for EV −0.7 | Terlalu gelap · ketuk untuk EV +0,7 / Terlalu terang · ketuk untuk EV −0,7 |
| ready | Looks good — shoot! | Pas! Jepret sekarang |

(EV numbers are filled from the engine output and formatted for the locale.)

## 5. Milestones

| # | Title | Scope | Reasoning | Checked by |
|---|---|---|---|---|
| P00 | Setup | §3 (owner) | — | owner |
| P01 | Scaffold | `:core` JVM module + fixture loader smoke test, app name/theme/strings skeleton (en/id), MIT `LICENSE`, beginner `README`, `.gitignore` additions, version catalog entries | Medium | Adaya (diff + `:core:test` log) |
| P02 | Device report (spike) | CameraX preview + Diagnostics screen listing Camera2 characteristics per camera + Copy button | Medium | owner screenshots → ADR-14 |
| P03 | Camera basics | F1: capture to MediaStore, aspect ratios, tap focus, pinch zoom, flash, flip, thumbnail, orientation | High | owner checklist |
| P04 | Guide engine (core) | guide-engine §A–D in `:core` + all `guide/*` fixtures green | Medium | Adaya (reference compare) |
| P04b | Live guide (app) | sensors + analysis + ML Kit + overlay + hints + ready/haptic + settings toggles | High | owner checklist |
| P05 | Manual mode | F4 gated by ADR-14; equivalent-exposure helper used later by Scan presets | High | owner checklist |
| P06 | Scan core | ai-scan pure parts + target-frame math (§E) + all `scan/*` fixtures green | Medium | Adaya |
| P06b | Scan live | key settings (Keystore), Test key, Scan call, tip card, static target overlay, all error messages | High | owner checklist + Scan eval |
| P06c | Guide to frame | gyro tracking, guide-to-target hints, ready on target, target expiry, draw-your-frame (F6), scene presets "Apply" | High | owner checklist |
| P07 | Glass UI redesign | smoked-glass tokens (`Glass.kt`), Haze 1.7.2 backdrop blur + Settings toggle, aligned 3-column bottom controls, unified Auto\|Manual\|Scan capsule, top `ScanTipCard`, glass `SnackbarHost` | Medium | owner checklist |
| P07b | Polish | layout fixes (viewfinder under top bar, adaptive tip card, contrast), onboarding (F8), Indonesian complete, accessibility (F9), adaptive icon, `PRIVACY.md` | Medium | owner checklist |
| P08 | Audit | `@audit-rubric` read-only → Adaya writes fix prompts P08a… | High | Adaya |
| P09 | README + screenshots | real phone screenshots, install guide, key guide, privacy summary | Medium | Adaya |
| P10 | Release v0.1.0 (done) | `@release-checklist` | Medium | owner + Adaya (APK hash) |

## 6. Owner checklists

**P02** — Settings/Diagnostics (or the debug entry) → Camera report → screenshot every camera section + tap Copy and paste the text to Adaya.

**P03**
1. Photo in 3:4, 9:16, 1:1 each → open in Gallery (`Pictures/Keenframe`): correct shape, not stretched.
2. Landscape photo is saved upright. Front camera photo is not upside down.
3. Tap to focus shows a focus ring; pinch zoom works and shows the zoom value; flash off/auto/on works in a dark room.
4. Background the app, come back: preview works. Rotate the phone: no crash.

**P04b**
1. Phone held straight → level line accent-coloured, no hint. Rotate ~5° clockwise → "Straighten ↺"; back to straight → hint disappears.
2. Point at a cup on a table in the centre → box on the cup, "Turn right" or similar, dot at a third point. Follow the hints → shutter ring lights up + one haptic tick.
3. Cup very small in frame → "Move closer". Very close so it touches the edge → "Step back".
4. Point at a bright window → "Too bright · tap for EV −0.7"; tap → preview darker.
5. Phone flat facing the table → no level line (overhead).
6. Toggle grid/level/guide/haptics in Settings → each takes effect.

**P05** — Manual pill → ISO and shutter sliders (only if ADR-14 allows) change brightness live; badge shows values; Auto resets. If not allowed: only EV + WB with the explanation text.

**P06b**
1. No key → Scan shows "add a key" with a Settings button. Paste key → Test key = OK. Wrong key → "This API key isn't valid."
2. Scan in a room → spinner, then target frame + tip card within ~6 s (note the time). Airplane mode → offline message, guide still works.
3. Run the Scan eval (§7.3).

**P06c** — After Scan, follow hints: frame moves as you turn; ZOOM_IN when centred; ready tick when inside. Wait 20 s → target expires, "Scan again". Long-press-drag to draw a frame → same guidance offline. "Apply" on an `action` scene in manual-capable mode → shutter 1/500 shown.

**P07** — Bottom controls aligned (thumbnail/shutter/switch on one line, capsule and zoom chip centred on shutter axis, EV chip on left without shifting zoom); smoked-glass backdrop blur on colourful scenes; Scan tip card at top with working Apply; snackbar above controls (not over shutter); Manual mode glass panel and left readout; smoothness check with Glass blur ON vs OFF.

**P07b** — Fresh install → onboarding 3 cards → permission → camera. Deny permission → explanation + Open settings. Switch phone to Indonesian → all texts Indonesian. TalkBack on → controls announced.

## 7. Acceptance data

### 7.1 Pinned `:core` cases

Computed by Adaya's reference implementation of the rule text (not shipped). Highlights so mistakes are easy to spot:

- Level: 3° clockwise → `ALMOST`/`ROTATE_CCW`; 10° counter-clockwise → `TILTED`/`ROTATE_CW`; landscape −87.5° → orientation −90, deviation +2.5; flat (pitch 65°) → `FLAT`. Hysteresis 1.0 → 1.8 → 2.1 → 1.8 → 1.4 gives LEVEL, LEVEL, ALMOST, ALMOST, LEVEL.
- Placement: centred box 0.2×0.3 → target (1/3, 1/3), `PAN_RIGHT`; box (0.25, 0.02, 0.42, 0.25) → `TILT_UP` (dy +0.1983); full-body box h 0.75 → ty 0.5; box touching the left edge with area 0.3 → `CUT_OFF`.
- Exposure (step 1/6): 5 % clipped → `HIGHLIGHTS_CLIPPED` −0.6667; 10 % clipped → −1.3333; 50 % crushed → +1.3333; step 0.5 with 5 % clipped → −0.5; range ±1 with 10 % clipped → −1.0.
- Target frame (FOV 53.0° × 67.3°): box (0.55, 0.30, 0.85, 0.60) → yaw 11.279°, pitch −3.808°, zoomNeeded 3.333, hint `PAN_RIGHT`; after turning onto it → `ZOOM_IN`; at zoom 3.333 → aligned; turned 5° too far → cx 0.4123, `PAN_LEFT`; 0.06 box with max zoom 8 → `MOVE_CLOSER`.
- Scan validator: messy response S03 → frame (0.2, 0.0, 0.8, 0.6), EV 2.0, angle `eye_level` + `BAD_ANGLE`, scene `general` + `BAD_SCENE`, 3 tips (second truncated to 89 chars + `…`), confidence 1.0.
- Equivalent exposure: ISO 400 @ 1/60 → 1/500 with ISO max 3200 → ISO 3200, evDelta +0.06.

### 7.2 Device report (P02) must show, per camera id

facing · hardware level · capabilities list · ISO range · exposure-time range · EV range + step · zoom ratio range · focal lengths · sensor physical size · active array size · physical camera ids · AF modes · AWB modes · flash available · OIS available. Result recorded as ADR-14.

### 7.3 Scan eval (P06b, owner)

Shoot these 10 scenes with **Fast**, then the same 10 with **Better**. For each: does the frame contain the main subject and look like a better photo (Y/N)? Are the tips concrete for this scene (Y/N)? Latency in seconds.

1. One person outdoors · 2. Group of three · 3. Plate of food on a table · 4. Product on a desk · 5. Landscape with a horizon · 6. Building or street · 7. Night scene · 8. Pet or moving subject · 9. Backlit window · 10. Sign or document.

Pass: ≥ 8/10 "useful" (both Y) with the default model, median latency ≤ 6 s on Wi-Fi. Results go into ADR-08 (final model default).

## 8. Out of scope for v0.1

Editor, film looks, frames, poses, video, RAW, Play Store, tablets, iOS. See PRD §10.
