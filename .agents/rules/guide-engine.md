---
trigger: glob
globs: "core/**, app/src/main/java/io/github/dhkysf/keenframe/guide/**"
description: Exact spec of the live guide and target-frame math (level, subject placement, exposure, hint priority, ready gate, guide-to-frame). Pinned by fixtures in core/src/test/resources/guide and scan/target_cases.json.
---

# Guide Engine (spec, pinned)

All of this lives in `:core` (`io.github.dhkysf.keenframe.core.guide`). The app only feeds inputs and draws outputs. Every constant below is a named `const val` in one file `GuideConstants.kt`. Fixtures under `core/src/test/resources/guide/` and `scan/target_cases.json` were computed by an independent reference implementation of this text. If your result differs from a fixture, **your code is wrong or this text is ambiguous**: report the difference, never change the fixture.

## Conventions (read first)

- **Normalized frame coordinates:** `x` 0→1 left→right, `y` 0→1 top→bottom, in the **upright displayed frame** (what the user sees, after rotation and crop to the selected aspect ratio). A box is `l, t, r, b`.
- Because coordinates are normalized, a box with equal normalized width and height has the frame's aspect ratio ("squared box").
- **Hints always describe how to move the phone**, never how the subject moves:
  - `PAN_LEFT` / `PAN_RIGHT` = turn the phone left/right.
  - `TILT_UP` / `TILT_DOWN` = point the phone up/down.
  - `ROTATE_CW` / `ROTATE_CCW` = rotate the phone clockwise/counter-clockwise as seen by the user.
  - `MOVE_CLOSER`, `STEP_BACK`, `ZOOM_IN`, `ZOOM_OUT`, `EV_UP`, `EV_DOWN`.
- To move a subject **right** in the frame you **pan left**. To move it **down** in the frame you **tilt up**.
- Rounding in tests: compare with the fixture's `tolerance` (0.001 for normalized values, 0.01 for degrees). Do not round inside production code except where this spec says "snap".

## A. Level

Input: gravity vector `(ax, ay, az)` in Android device coordinates (x right, y up along the long edge, z out of the screen; upright portrait reads ≈ `(0, 9.81, 0)`). Source: `TYPE_GRAVITY`, falling back to `TYPE_ACCELEROMETER` with the low-pass below.

1. `g = sqrt(ax²+ay²+az²)`. If `g < 1.0` → state `UNKNOWN`, no hint.
2. `pitch = deg(asin(clamp(az/g, -1, 1)))`. If `|pitch| > 60` → state `FLAT` (phone points down or up; the level is not shown), no hint.
3. `roll = deg(atan2(-ax, ay))`, range (−180, 180]. Positive = phone rotated clockwise.
4. `orientation = roundHalfAwayFromZero(roll / 90) * 90`; if it is −180 use 180.
5. `deviation = roll − orientation`, wrapped into [−180, 180] (in practice [−45, 45]).
6. Hysteresis (stateful `LevelTracker`): if currently level, stay level while `|deviation| ≤ 2.0`; if not level, become level when `|deviation| ≤ 1.5`.
7. Output state: `LEVEL` (no hint); else `ALMOST` if `|deviation| ≤ 4.0`, else `TILTED`. Hint for `ALMOST`/`TILTED`: `deviation > 0` → `ROTATE_CCW`, `< 0` → `ROTATE_CW`.
8. `UNKNOWN` and `FLAT` reset the tracker to not-level.

Low-pass (only for the accelerometer fallback): `out = prev + 0.15 * (cur − prev)`, first sample passes through. Fixture: `guide/lowpass_cases.json`.

Fixtures: `guide/level_cases.json` (L01–L10, each from a fresh tracker) and its `hysteresis_sequence` (one tracker, in order).

## B. Subject placement

Input: the chosen subject box (normalized) or none, and the mode `THIRDS` (default) or `CENTER`.
Subject choice (app side): the largest face if any face has area ≥ 0.02, else ML Kit's prominent object (stream mode) if its area ≥ 0.01, else none.

Let `w = r−l`, `h = b−t`, `area = w·h`, `cx = (l+r)/2`, `cy = (t+b)/2`. Checks in this order:

1. No box → `NO_SUBJECT`, no hint.
2. Box touches an edge (`l ≤ 0.01` or `t ≤ 0.01` or `r ≥ 0.99` or `b ≥ 0.99`) **and** `area > 0.15` → `CUT_OFF`, hint `STEP_BACK`.
3. `area > 0.55` → `TOO_BIG`, hint `STEP_BACK`.
4. `area < 0.03` → `TOO_SMALL`, hint `MOVE_CLOSER`.
5. Target point:
   - `CENTER` mode: `(0.5, 0.5)`.
   - `THIRDS` mode: `tx = 0.5` if `w ≥ 0.5`, else `1/3` if `cx ≤ 0.5`, else `2/3`. `ty = 0.5` if `h ≥ 0.6`, else `1/3` if `cy ≤ 0.5`, else `2/3`. (Explicit tie rule; do not use "nearest" with float comparison.)
6. `dx = tx − cx`, `dy = ty − cy`. If `|dx| ≤ 0.05` and `|dy| ≤ 0.05` → `ON_POINT`, no hint.
7. Otherwise `OFF_POINT`. If `|dx| ≥ |dy|`: `dx > 0` → `PAN_LEFT`, else `PAN_RIGHT`. Else: `dy > 0` → `TILT_UP`, else `TILT_DOWN`.

Output also carries `area, cx, cy` and (from step 5 on) `tx, ty, dx, dy` so the UI can draw the target dot and an arrow.
Fixture: `guide/placement_cases.json` (P01–P13).

## C. Exposure

Input: a 256-bin luma histogram of the analysis frame (Y plane; sample every 4th pixel in both directions), the device EV step and EV range.
Let `n` = total count, `clipped = sum(bins 250..255)/n`, `crushed = sum(bins 0..5)/n`, `mean = Σ i·bin[i] / n`.

1. `n = 0` → `UNKNOWN`, ev 0.
2. `clipped > 0.02` → `HIGHLIGHTS_CLIPPED`, ev = −0.7 if `clipped ≤ 0.08` else −1.3.
3. else `crushed > 0.25` and `clipped < 0.005` → `SHADOWS_CRUSHED`, ev = +0.7 if `crushed ≤ 0.45` else +1.3.
4. else `mean < 60` and `clipped < 0.005` → `TOO_DARK`, ev +0.7.
5. else `mean > 195` → `TOO_BRIGHT`, ev −0.7.
6. else `OK`, ev 0.

**Snap:** `ev = clamp(roundHalfAwayFromZero(ev / step) * step, evMin, evMax)` (0 stays 0). Use the exact step (`1/6`, `1/3`) from the device's `Rational`, not the 6-decimal value in the fixture.
The suggestion is advisory: the app shows it as a chip; it changes EV only when the user taps the chip.
Fixture: `guide/exposure_cases.json` (E01–E11).

## D. Combine and ready

- `levelOk` = state `LEVEL` or `FLAT`. `sizeOk` = placement not in {`CUT_OFF`, `TOO_BIG`, `TOO_SMALL`}. `placeOk` = placement `ON_POINT` or `NO_SUBJECT`. A switched-off feature is passed as null: it counts as OK and contributes no hint.
- `aligned = levelOk && sizeOk && placeOk` (exposure never blocks).
- **Primary hint** (exactly one or none), first match wins: level hint → size/cut-off hint → placement hint → exposure (`EV_DOWN` if ev < 0, `EV_UP` if ev > 0, only when exposure status is not `OK`/`UNKNOWN`) → none.
- `ReadyGate`: `ready` becomes true when `aligned` has been continuously true for ≥ 300 ms (timestamps from the frame, in ms); any non-aligned frame resets it.
- Haptic tick only on the false → true edge of `ready`.
Fixture: `guide/combine_cases.json` (C01–C07 + `ready_sequence`).

## E. Target frame (AI Scan box or user-drawn box)

Inputs from the app: the displayed frame's field of view **at zoom 1.0**, horizontal `hfov1` and vertical `vfov1` in degrees (computed from the active camera's focal length and sensor size, rotated for the display and cropped to the aspect ratio), the current zoom ratio, and the device zoom range.

1. **Square the box** (`squareBox`): `s = clamp(max(w, h), 0.1, 1.0)`; centre clamped to `[s/2, 1−s/2]` on both axes; result `(cx−s/2, cy−s/2, cx+s/2, cy+s/2)`.
2. **Create the angular target** at the zoom `z0` the box was drawn/scanned at. With `Th = tan(hfov1/2)/z0`, `Tv = tan(vfov1/2)/z0`, `ex = cx−0.5`, `ey = cy−0.5`:
   - `yaw = deg(atan(ex·2·Th))` (+ = right of centre)
   - `pitch = deg(atan(ey·2·Tv))` (+ = below centre)
   - `half = deg(atan(s·Th))`
3. **Track** with the gyroscope (integrated since creation): `yaw' = yaw − turnRightDeg`, `pitch' = pitch − tiltDownDeg`, `half` unchanged.
4. **Guide** at current zoom `z` with `Th = tan(hfov1/2)/z`, `Tv = tan(vfov1/2)/z`:
   - on-screen centre `cx = 0.5 + tan(yaw')/(2·Th)`, `cy = 0.5 + tan(pitch')/(2·Tv)`, size `= tan(half)/Th`
   - `zoomNeeded = tan(hfov1/2)/tan(half)`, `zoomTarget = clamp(zoomNeeded, zMin, zMax)`
   - `posOk = |cx−0.5| ≤ 0.03 && |cy−0.5| ≤ 0.03`; `zoomOk = |z/zoomTarget − 1| ≤ 0.05`
   - hint (with `ex = cx−0.5`, `ey = cy−0.5` from this step): if not `posOk` → larger of `|ex|`,`|ey|` (ties → horizontal): `ex > 0` → `PAN_RIGHT`, `ex < 0` → `PAN_LEFT`, `ey > 0` → `TILT_DOWN`, `ey < 0` → `TILT_UP`. Else if not `zoomOk` → `ZOOM_IN` if `zoomTarget > z` else `ZOOM_OUT`. Else if `zoomNeeded > zMax·1.05` → `MOVE_CLOSER`. Else none (`aligned`).
   - Note the sign difference from §B: here the box is a place in the scene, so you turn **toward** it.
5. While a target is active, it replaces §B placement in §D (`placeOk` = target aligned); the level rule still applies.
6. The target expires 20 s after creation, when `|yaw'|` or `|pitch'|` exceeds 45°, on camera switch, or on user "Clear". The UI then offers "Scan again".
7. **Frame from a drawn subject** (`frameFromSubject`): for a user-drawn box (normalized displayed coords, not squared) and the active composition mode, with `SUBJECT_FILL = 0.4` (the subject's larger side takes 40 % of the photo width):
   - `s = max(w, h)`; frame size `F = min(s / SUBJECT_FILL, 1.0)`.
   - Target point inside the frame (same rule as §B): `CENTER` → `(0.5, 0.5)`; `THIRDS` → `tx = 1/3` if `cx ≤ 0.5` else `2/3`, `ty = 1/3` if `cy ≤ 0.5` else `2/3`.
   - `frame = (cx − tx·F, cy − ty·F, cx − tx·F + F, cy − ty·F + F)`. Not clamped to `[0, 1]`: it is a place in the scene and may extend past the current view (the user turns toward it).
   - The frame then goes through §E.2 unchanged (`targetFromBox(frame, hfov1, vfov1, zoomAtCreation)`), so `zoomNeeded = zoomAtCreation / F`; a subject that already fills enough of the view gives `F = 1` and no zoom.
   - Why: gyro tracking cannot see the user stepping closer (ADR-07), so a tight crop forced big digital zoom; a subject-plus-context frame matches what people expect from "draw around what caught your eye". Scan frames keep the crop meaning (§E.1).
Fixture: `scan/target_cases.json` (`square_box` + T01–T07; FOV 53.0° × 67.3°, a 26 mm-equivalent 4:3 camera in portrait).

## Performance

- Analysis frames: `ImageAnalysis` 640×480 target, `STRATEGY_KEEP_ONLY_LATEST`, processed at most every 66 ms (≈ 15 fps). Sensors at `SENSOR_DELAY_GAME`.
- The engine is allocation-light: no per-frame lists bigger than the histogram; reuse the histogram array.
