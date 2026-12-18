---
trigger: glob
globs: "core/src/*/kotlin/io/github/dhkysf/keenframe/core/scan/**, core/src/test/resources/scan/**, app/src/main/java/io/github/dhkysf/keenframe/scan/**, app/src/main/java/io/github/dhkysf/keenframe/settings/**"
description: AI Scan spec - Gemini REST request, prompt and JSON schema, image preparation, response validation, error mapping, scene presets, model presets, and API key storage. Pinned by core/src/test/resources/scan fixtures.
---

# AI Scan (spec, pinned)

Pure parts live in `:core` (`io.github.dhkysf.keenframe.core.scan`): request builder, prompt/schema constants, response validator, error mapper, scene presets, equivalent-exposure math. `:app` does the HTTP call, image preparation, key storage, and UI. Fixtures in `core/src/test/resources/scan/` are pinned (see AGENTS.md §2).

## Request

- `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent`
- Headers: `Content-Type: application/json`, `x-goog-api-key: <key>`. Never put the key in the URL.
- Body: exactly the structure in `scan/request_golden.json` (`systemInstruction`, one user turn with `inlineData` JPEG + text, `generationConfig` with `responseMimeType: application/json`, `responseJsonSchema`, `maxOutputTokens: 2048`, `thinkingConfig.thinkingLevel`).
- The system prompt, user text template, and schema are `const`/`val` in `ScanPrompt.kt` and must produce the golden JSON byte-for-byte after parsing (test compares parsed JSON trees). `{LANGUAGE}` = `English` or `Indonesian` from the app locale. Zoom numbers use `String.format(Locale.ROOT, "%.1f", z)`. `mode` = `thirds` / `center`.
- Changing the prompt or schema is a product decision: it needs a new ADR, a regenerated golden (by Adaya), and a rerun of the Scan eval (`docs/PLAN.md` §7.3).
- Timeout 20 s total. Retry once after 1.5 s only for `SERVER`. Cancel the call when the app goes to the background or the user taps Clear.
- **Test key:** `GET https://generativelanguage.googleapis.com/v1beta/models/{model}` with the same header (case `test_key` in the golden). 200 = key and model OK. No generation cost.

## Image preparation (app)

1. Take an in-memory still with `ImageCapture` (not saved).
2. Rotate upright and crop to **exactly the region the viewfinder shows** for the current aspect ratio, so the model's normalized box maps 1:1 onto the displayed frame (guide-engine conventions).
3. Scale so the long edge is 1024 px; JPEG quality 80 via `Bitmap.compress` (writes no EXIF). Base64 without line breaks (`Base64.NO_WRAP`).
4. Never write the image to disk or logs. Release bitmaps after encoding.

## Response validation (pinned: `scan/expected.json`)

Input: the raw `generateContent` response JSON, device EV step and range.

1. No `candidates` → `BLOCKED` if `promptFeedback.blockReason` exists, else `EMPTY`.
2. `candidates[0].finishReason` in {`SAFETY`, `PROHIBITED_CONTENT`, `BLOCKLIST`, `IMAGE_SAFETY`} → `BLOCKED`.
3. Text = concatenation of `parts[].text` where `thought != true`. Blank → `EMPTY`. Not a JSON object → `BAD_JSON`.
4. `frame_box_2d`: must be 4 numbers (not booleans), else `frame = null` + warning `BAD_BOX`. Clamp each to 0..1000. Need `ymin < ymax` and `xmin < xmax`, else `BAD_BOX`. Convert to normalized `l=xmin/1000, t=ymin/1000, r=xmax/1000, b=ymax/1000`. If `max(w,h) > 0.97` → `frame = null` + `KEEP_FRAMING`. Else if `max(w,h) < 0.1` add `BOX_TOO_SMALL`; then `frame = squareBox(...)` (guide-engine §E.1).
5. `angle` not in the enum → `eye_level` + `BAD_ANGLE`.
6. `scene_type` missing or null → `general` (no warning); present but not in the enum → `general` + `BAD_SCENE`.
7. `flash` not in the enum or missing → `auto` (no warning).
8. `exposure_ev` not a number → `0.0` + `BAD_EV`; else clamp to [−2, 2], then snap to the device step/range (guide-engine §C snap).
9. `tips`: keep the first 3 non-blank strings; collapse runs of whitespace to one space; trim; if longer than 90 code points, cut to 89 and append `…`.
10. `confidence` not a number → `0.0` + `BAD_CONFIDENCE`; else clamp to [0, 1] and round to 2 decimals. `< 0.3` adds `LOW_CONFIDENCE` (this also applies after `BAD_CONFIDENCE`, so both warnings appear).
11. `subject`: string or empty; trimmed; same truncation rule at 60.
12. Warnings keep the order in which the steps above add them.

`ok: true` results go to the UI; any `ok: false` maps to an error message (below). Unknown fields are ignored.

## Errors (pinned: `scan/error_cases.json`)

| Input | Kind | Message idea (strings.xml) |
|---|---|---|
| no network | `OFFLINE` | "You're offline. The live guide still works." |
| timeout | `TIMEOUT` | "Gemini took too long. Try again." |
| 400 with `API_KEY_INVALID` in body | `KEY_INVALID` | "This API key isn't valid." + Settings button |
| other 400 | `BAD_REQUEST` | "Scan failed (request). Please report this." |
| 401 / 403 | `KEY_REJECTED` | "Google rejected this key." |
| 404 | `MODEL_NOT_FOUND` | "Model not available. Pick another model in Settings." |
| 429 | `QUOTA` | "Free quota reached. Try later or check your quota in AI Studio." |
| 5xx | `SERVER` | "Google's server had a problem. Try again." |
| anything else | `UNKNOWN` | "Scan failed." |
| validator `BLOCKED` / `EMPTY` / `BAD_JSON` | same names | "Couldn't read this scene. Try again." |

## Scene presets (pinned: `scan/equivalent_exposure_cases.json`)

"Apply" on the tip card sets EV (validated) and flash. If the device report allows manual ISO/shutter **and** the scene type has a shutter target, switch to manual with an equivalent exposure:

- `action` → shutter 1/500 s; `night` → shutter 1/15 s (plus tip "Brace the phone"); all other types → no manual change.
- `isoNeeded = autoIso × autoTime / targetTime`; `iso = clamp(round(isoNeeded), isoMin, isoMax)`; `evDelta = log2(isoNeeded / iso)` (positive = darker than auto). If `|evDelta| ≥ 0.5`, show "Photo may look darker/brighter" next to the badge.
- `autoIso` / `autoTime` come from the latest `TotalCaptureResult` (`SENSOR_SENSITIVITY`, `SENSOR_EXPOSURE_TIME`).

## Models (ADR-08, provisional)

- Presets: **Fast** = `gemini-3.5-flash-lite` with `thinkingLevel: minimal` (default); **Better** = `gemini-4-hydrogen` with `thinkingLevel: low`. Both are on Google's free API tier (checked 2026-12-18).
- "Custom model ID" (advanced): free text, validated with the Test-key call; thinking level `low`.
- Model names change often. Keep them in one place (`ModelPresets.kt`), never scattered.

## Key storage (app)

- AES-256-GCM key in `AndroidKeyStore` (alias `keenframe_api_key`). Store `base64(iv)+":"+base64(ciphertext)` in DataStore Preferences.
- `android:allowBackup="false"` and no backup rules that include app data.
- UI shows only the last 4 characters. "Remove key" deletes the stored value and the Keystore entry.
- The key exists in memory only for the duration of a request; never in `toString()`, logs, crash text, or analytics.

## Privacy texts

Onboarding and Settings state in plain words: Scan sends one photo of the current view to Google using your key; on free-tier keys Google may use it to improve its products; nothing is sent unless you tap Scan.
