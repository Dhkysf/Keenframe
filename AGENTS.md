# AGENTS.md

Rules for AI coding agents in this repository. If this file and the code disagree, the code wins; fix this file in the same change.

## 1. Project

**Keenframe** is an Android camera app that coaches the user while shooting: an offline live guide (level, thirds grid, subject hints, exposure hints, ready signal), an optional **AI Scan** (one frame → Google Gemini with the user's own API key → best crop + tips, then guidance into that frame), a user-drawn frame, and a capability-gated manual mode.
Owner: a beginner on Windows (Antigravity + Android Studio), test phone **POCO F4 GT** (HyperOS). Repo is **public**.

- Before every task read `docs/PROGRESS.md`. Before changing a design choice check `docs/DECISIONS.md`.
- Product scope: `PRD.md`. Milestones, owner checklists, acceptance data: `docs/PLAN.md`.

## 2. Hard constraints

- Two modules. `:core` = pure Kotlin/JVM, **no `android.*`/`androidx.*` imports**: every rule, threshold, formula, request/response format and error mapping lives here. `:app` = Compose UI, CameraX, sensors, ML Kit, HTTP, Keystore; it converts platform data to `:core` types and draws results. Never put decision logic in `:app`.
- The numbers in `.agents/rules/guide-engine.md` and `.agents/rules/ai-scan.md` are the spec. The JSON fixtures under `core/src/test/resources/` are **pinned**: never edit an expected value to make a test pass. If you think the spec is wrong, stop and explain.
- Network: only `generativelanguage.googleapis.com`, `api.openai.com`, `openrouter.ai`, `api.anthropic.com` on user tap (Scan / Test key). No analytics, crash SDKs, ads, Firebase, or server.
- The API key: Keystore-encrypted, never logged, never in backups, never in Git, never in test fixtures. Log tag `Keenframe`; log status codes, not bodies, keys, or images.
- Dependencies: only those listed in ADR-05. A new dependency needs an ADR and the owner's OK first. Add versions only through `gradle/libs.versions.toml`; never bump AGP/Kotlin/Gradle versions unless the task says so.
- Permissions: `CAMERA`, `INTERNET`, and `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="28"` only (ADR-15). Anything else needs an ADR.
- Manual controls only appear when the device reports support (`docs/DECISIONS.md` device report). Never assume a capability.
- All UI text in `strings.xml` (`values/` English, `values-in/` Indonesian). No hard-coded UI strings.

## 3. Public repo hygiene

- No local paths (`C:\Users\...`), emails, keys, keystores (`*.jks`, `*.keystore`), `local.properties`, or personal photos in commits.
- Test images/fixtures must be self-made and contain no faces of real people unless the owner says so.
- Never `git add -f`.

## 4. Ponytail

Apply Ponytail (`DietrichGebert/ponytail`) to **every** coding task:

- Check in order: does it need to exist → already in this codebase → platform/library feature → minimum code that works.
- Shortest *complete* diff; finish every caller. No speculative options or "for later" code.
- Never cut validation, error handling, privacy (sections 2–3), or accessibility.
- End your reply with 1–2 lines: what you skipped or did not check, and risks.
- Run `/ponytail-review` on your diff before committing non-trivial changes.

## 5. Codegraph

If `codegraph_*` MCP tools exist, use them first for symbols, callers, and impact before reading whole files. Query callers before changing `:core` APIs. Never invent codegraph output.

## 6. Verification (before every commit)

Run each command separately and report the results:

1. `.\gradlew.bat :core:test` — all pass. New `:core` logic gets a test in the same commit; a bug fix gets a test that fails first.
2. `.\gradlew.bat :app:assembleDebug` when anything under `app/` or Gradle files changed.
3. `.\gradlew.bat :app:lintDebug` when `app/` changed; no new errors.
4. The real camera, sensors, and Scan can only be checked on the owner's phone. End your reply with exact manual steps: install command (or Android Studio ▶ Run), what to tap, what should appear. If `adb devices` lists a device you may run `adb install -r app\build\outputs\apk\debug\app-debug.apk` yourself.
5. `git status --short` shows only the files you meant to change.

Gradle and the sandbox:
- The first Gradle run downloads a lot. If Gradle cannot reach the network or a command fails with a sandbox/permission error, rerun the **same** command outside the sandbox once. If it times out, stop and ask the owner to run it once in his own terminal or press **Sync Now** in Android Studio.
- `JAVA_HOME is not set` → stop and tell the owner to set `JAVA_HOME` to Android Studio's `jbr` folder (see `docs/PLAN.md` §3).
- If git reports `must be run in a work tree`, rerun that git command outside the sandbox. Run one command per terminal call: no `;`, `&&`, `Write-Host`, or `$LASTEXITCODE` chaining.
- `Failed to find real location of ...python.exe` is a harmless warning. Judge commands by exit code.

No throwaway scripts in the repo; use a temp folder or delete them before committing.

## 7. Git and commits

Commit automatically when a task is finished **and** section 6 passes. Do not commit half-done or failing work.

- One logical change per commit. Stage files by path (no `git add .`/`-A`). Check `git diff --cached` first.
- **Never** `git push`, force-push, amend/rebase pushed commits, or `git reset --hard`. The owner pushes.
- Do not change git config or remotes.
- Search with `git grep --no-index --exclude-standard ...`.

### Conventional Commits

`<type>(<scope>): <summary>` — imperative, lowercase start, no period, ≤ 72 chars.

- Types: `feat`, `fix`, `refactor`, `style`, `docs`, `chore`, `perf`, `test`, `build`, `revert`
- Scopes: `core`, `guide`, `scan`, `camera`, `manual`, `settings`, `ui`, `diagnostics`, `i18n`, `build`, `docs`, `agents`, `readme`
- Examples: `feat(guide): add level hysteresis`, `fix(scan): map 429 to quota error`, `test(core): pin placement cases P01-P13`

## 8. Docs and talking to the owner

- **When a task is finished, update `docs/PROGRESS.md` (and `docs/DECISIONS.md` if a decision was made or reversed) in the same commit.**
- Update `.agents/rules/project-layout.md` when files are added, moved, or removed.
- Keep `README.md` beginner-friendly (install APK, get a Gemini key, what Scan sends).
- Reply in **English**, simple and beginner-friendly. Report what changed, section 6 results, commit hash(es), the manual phone check, and the Ponytail lines. If a request conflicts with this file, explain the risk and ask first.

## Where to find more

- `docs/PLAN.md` — milestones P00–P10, setup, owner checklists, acceptance data.
- `docs/PROGRESS.md` — current state, next prompt, open manual checks, backlog.
- `docs/DECISIONS.md` — ADR log, device report.
- `.agents/rules/guide-engine.md` — level, placement, exposure, ready, target-frame math (pinned).
- `.agents/rules/ai-scan.md` — Gemini request, prompt, schema, validation, errors, key storage.
- `.agents/rules/android-app.md` — CameraX, Camera2Interop, analysis pipeline, sensors, ML Kit, UI, lifecycle.
- `.agents/rules/testing.md` — test layout, fixture loading, tolerances, fail-first.
- `.agents/rules/project-layout.md` — directory tree.
- `.agents/rules/release-checklist.md` (`@release-checklist`) and `.agents/rules/audit-rubric.md` (`@audit-rubric`) — manual rules.
- `.agents/skills/phone-check/` — build, install, logcat, and the owner check report.
- `.agents/skills/add-core-case/` — add a pinned `:core` case without loosening others.
