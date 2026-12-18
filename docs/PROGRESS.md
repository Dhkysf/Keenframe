# Progress

## Current state

- **Phase:** P01 Scaffold complete.
- **Next:** P02 Device report (spike).

## Done

- Reference app reviewed (Framed, iOS) and landscape check (2026-12-14): Android gap confirmed (`PRD.md` §5).
- Name check (2026-12-14): "Keenframe" chosen (ADR-12).
- Decisions recorded: ADR-01 … ADR-13 (ADR-14 waits for the P02 device report).
- Guide and Scan specs written with pinned fixtures computed by Adaya's reference implementation (`core/src/test/resources/`, `docs/PLAN.md` §7.1).
- Agent context written: `PRD.md`, `AGENTS.md`, `docs/`, `.agents/rules/`, `.agents/skills/`.

## Milestones

- [x] P00 Setup (owner, pushed as `5e9f3d6`)
- [x] P01 Scaffold
- [ ] P02 Device report (spike)
- [ ] P03 Camera basics
- [ ] P04 Guide engine (core)
- [ ] P04b Live guide (app)
- [ ] P05 Manual mode
- [ ] P06 Scan core
- [ ] P06b Scan live
- [ ] P06c Guide to frame
- [ ] P07 Polish
- [ ] P08 Audit + fixes
- [ ] P09 README + screenshots
- [ ] P10 Release v0.1.0

## Open manual checks (owner)

- P01: Run debug APK on POCO F4 GT — dark screen shows "Keenframe — camera coming soon" (English) and "Keenframe — kamera segera hadir" (Indonesian).

## Known issues

- P01: Run debug APK on POCO F4 GT — dark screen shows "Keenframe — camera coming soon" (English) and "Keenframe — kamera segera hadir" (Indonesian).

## Backlog (not in v0.1)

- Photo editor (light/colour), film looks, frames with shot settings (PRD §10).
- Pose guides for people photos.
- RAW (DNG) capture if ADR-14 allows.
- Visual re-anchoring of the target frame (reduce gyro drift).
- Auto-Scan on big scene changes (opt-in).
- Play Store release (closed test first).
- More languages.
