# Progress

## Current state

- **Phase:** v0.1.0 released.
- **Next:** v0.1.1 ideas.

## Done

- Reference app reviewed (Framed, iOS) and landscape check (2026-12-14): Android gap confirmed (`PRD.md` §5).
- Name check (2026-12-14): "Keenframe" chosen (ADR-12).
- Decisions recorded: ADR-01 … ADR-13 (ADR-14 waits for the P02 device report).
- Guide and Scan specs written with pinned fixtures computed by Adaya's reference implementation (`core/src/test/resources/`, `docs/PLAN.md` §7.1).
- Agent context written: `PRD.md`, `AGENTS.md`, `docs/`, `.agents/rules/`, `.agents/skills/`.
- Audit P08: 22 findings; fixed in P08a/P08b except RR-01 (release signing and R8, moved to P10) and A6-03 (Indonesian/TalkBack phone test, owner skipped).
- Release v0.1.0 prep (2026-12-18): re-checked OpenRouter free vision models, OpenAI/Anthropic/Gemini model & key docs, and ML Kit terms (no preset change); configured release signing and full R8, and built signed release APK.
- v0.1.0 released 2026-12-18 (tag `v0.1.0` → `1ff0c86`, APK SHA-256 `35B4F761DB4B86101BDE8FB52640CAFF683C04D698740CF5C11B713160594088`, verified by downloading the GitHub release asset); owner smoke test passed on the POCO F4 GT; R8 fix: keep ML Kit ComponentRegistrar constructors.

## Milestones

- [x] P00 Setup (owner, pushed as `5e9f3d6`)
- [x] P01 Scaffold
- [x] P02 Device report (spike) (report received, ADR-14 recorded)
- [x] P03 Camera basics
- [x] P03b Settings + mirror toggle + aspect dropdown (code)
- [x] P04 Guide engine (core)
- [x] P04b Live guide (app), part 1 of 2 (owner confirmed; haptics are silent when the phone is in silent mode: Android/HyperOS system behaviour, kept on purpose)
- [x] P04c Subject guide (ML Kit) (owner confirmed)
- [x] P05 Manual mode (owner confirmed)
- [x] P06 Scan core (S12/S13 validator edge cases pinned and fixed)
- [x] P06b Scan live (code; live Scan untested because the owner's Gemini key gets 403 on generation, Google-side)
- [x] P06c Guide to frame (owner confirmed tracking, hints, tap-focus/pinch, ✕ and expiry, front camera; haptics untested because the phone is in silent mode, ADR-17)
- [x] P06c2 "Your frame" = subject, not crop (owner confirmed: small zoom, cup on a thirds point with the desk visible, Center works)
- [x] P06d Scan providers (core) (reviewed)
- [x] P06e Scan providers (app) + scene presets Apply (owner confirmed on POCO: OpenRouter Test key and Scan with Fast and Better, Apply incl. scene presets, provider-named errors, Gemini key and model kept)
- [x] P07 Glass UI redesign (owner confirmed: aligned controls, glass blur, snackbar placement, manual panel, smooth with blur on and off)
- [x] P07b Polish (owner confirmed: layout, adaptive card, contrast, intro, icon; Indonesian and TalkBack not tested on the phone — owner skipped them, parity test covers the strings)
- [x] P08 Audit (22 findings, report kept locally, git-ignored)
- [x] P08a Audit fixes, part 1 (owner confirmed on POCO: Scan works, cancel stops fast, double tap safe, text readable on a white wall, Glass blur off/on works, hint chip keeps changing)
- [x] P08b Audit fixes, part 2 (owner confirmed: intro privacy line fits, labels unchanged)
- [x] P09 README + screenshots
- [x] P10 Release v0.1.0 (released 2026-12-18, tag `v0.1.0` → `1ff0c86`, owner smoke test passed on POCO F4 GT)

## Open manual checks (owner)

- P06b Scan UI (needs a working provider key)
- Scan eval (PLAN §7.3)

## Known issues

- None yet.

## v0.1.1 ideas

- Smaller APK (ARM-only or ABI split).
- Make the release build fail with a clear message when `keystore.properties` is missing (today it silently builds without the release signature).
- Indonesian and TalkBack phone test.

## Backlog (not in v0.1)

- Photo editor (light/colour), film looks, frames with shot settings (PRD §10).
- Pose guides for people photos.
- RAW (DNG) capture if ADR-14 allows.
- Visual re-anchoring of the target frame (reduce gyro drift).
- Auto-Scan on big scene changes (opt-in).
- Play Store release (closed test first).
- More languages.
