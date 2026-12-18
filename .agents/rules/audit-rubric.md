---
trigger: manual
description: Read-only audit rubric for Keenframe (privacy, key safety, camera lifecycle, guide correctness, Scan robustness, accessibility) and the AUDIT.md report format. Use with @audit-rubric.
---

# Audit Rubric

## Rules
- **Read-only:** do not edit app code during an audit.
- Write findings to `AUDIT.md` (git-ignored; never commit). Save after each area.
- Label every finding `Verified` (seen in code or command output) or `Suspected` (needs the phone). Give file:line, impact, and a one-line fix idea. Severity: Blocker / High / Medium / Low.

## Areas
1. **Privacy & network:** every network call (only the four allowed providers: `generativelanguage.googleapis.com`, `api.openai.com`, `openrouter.ai`, `api.anthropic.com` — only after a tap); image contents (size, EXIF, aspect crop); nothing written to disk; permissions in the merged manifest; ML Kit and provider free-tier disclosures present.
2. **API key safety:** Keystore usage (per-provider aliases and DataStore keys), IV handling, backup disabled, never logged (`Log.`, `println`, exceptions with request objects, `toString` of data classes), cleared on remove.
3. **Camera & lifecycle:** unbinding, detector close, sensor unregister, executor shutdown, `image.close()`, rotation/background/resume, front-camera mirroring.
4. **Guide correctness:** `:core` matches the rule files; no decision logic in `:app`; coordinate mapping for each rotation and aspect ratio; hint debounce; ready edge haptic.
5. **Scan robustness:** all error kinds reachable and shown; retry/timeout/cancel; validator used on every response; model presets in one place.
6. **UI & accessibility:** content descriptions, touch targets, contrast of chips over bright scenes, TalkBack rate limit, Indonesian completeness (`values-in` has every key).
7. **Docs & tests:** AGENTS/rules drift, PROGRESS accuracy, missing tests, fixtures untouched (`git log -- core/src/test/resources`).
