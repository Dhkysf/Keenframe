---
trigger: manual
description: Manual release checklist for a Keenframe version (signed APK on GitHub Releases). Use with @release-checklist.
---

# Release Checklist

Do these in order. Stop and report if a step fails. Never push; the owner pushes and creates the GitHub Release.

1. `git status --short` is clean; `docs/PROGRESS.md` lists no open blockers.
2. Bump `versionCode` (+1) and `versionName` (`0.x.y`) in `app/build.gradle.kts`.
3. Run AGENTS.md §6 checks: `:core:test`, `:app:assembleDebug`, `:app:lintDebug` (no errors).
4. Re-check model presets against all four providers' model lists (Gemini, OpenAI, OpenRouter, Anthropic); update `ModelPresets.kt` + ADR-08/ADR-21 if a preset is deprecated.
5. Re-check the privacy texts (ML Kit data disclosure, terms/free-tier policies for Gemini, OpenAI, OpenRouter, Anthropic) and `PRIVACY.md`; quote the date checked.
6. Build the release APK: `.\gradlew.bat :app:assembleRelease` with `keystore.properties` present (owner-only file). If it is missing, stop and tell the owner how to create a keystore in Android Studio (Build → Generate Signed App Bundle/APK → create new), stored OUTSIDE the repo.
7. Rename the APK to `Keenframe-<versionName>.apk` (no spaces). Compute SHA-256 (`Get-FileHash -Algorithm SHA256`).
8. Write user-facing notes to git-ignored `RELEASE_NOTES_v<versionName>.md`: what is new, how to install (allow "Install unknown apps"), how to get an API key (Gemini, OpenAI, OpenRouter, or Anthropic), what Scan sends, the SHA-256.
9. Owner smoke test on the phone with the release APK, installed over the previous version: launch, permission, guide (level, subject hint, ready tick), capture saved upright in portrait and landscape, Scan with key, Scan without key (message), quota/invalid key message, manual mode (if supported), Indonesian UI, background/resume, 15-minute session without crash.
10. Commit `chore(release): v<versionName>` and create an annotated tag `v<versionName>`. Do not push.
