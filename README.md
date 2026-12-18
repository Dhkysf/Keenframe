<p align="center">
  <img src="docs/icon.png" alt="Keenframe icon" width="96">
</p>

<h1 align="center">Keenframe</h1>

<p align="center">
  An Android camera that coaches your framing: a live guide that works offline, plus an optional AI Scan that uses your own key (Gemini, OpenAI, OpenRouter or Anthropic).
</p>

<p align="center">
  <a href="https://github.com/Dhkysf/Keenframe/releases/latest"><img src="https://img.shields.io/github/v/release/Dhkysf/Keenframe?style=flat-square&label=release&color=FFC94D" alt="Latest release"></a>
  <a href="https://github.com/Dhkysf/Keenframe/releases"><img src="https://img.shields.io/github/downloads/Dhkysf/Keenframe/total?style=flat-square&color=10b981" alt="Downloads"></a>
  <a href="#-install"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square" alt="Android 8.0+"></a>
  <a href="#developer-docs"><img src="https://img.shields.io/badge/built%20with-Kotlin%20%C2%B7%20Compose%20%C2%B7%20CameraX-7F52FF?style=flat-square" alt="Built with Kotlin, Compose and CameraX"></a>
  <a href="#-ai-scan-providers"><img src="https://img.shields.io/badge/AI-optional%20%C2%B7%20your%20key-94a3b8?style=flat-square" alt="AI optional, bring your own key"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/Dhkysf/Keenframe?style=flat-square&color=94a3b8" alt="MIT License"></a>
</p>

<p align="center">
  <a href="https://github.com/Dhkysf/Keenframe/releases/latest"><img src="https://img.shields.io/badge/Download_APK_v0.1.0-FFC94D?style=for-the-badge" alt="Download Keenframe v0.1.0 APK"></a>
  <br>
  <a href="README.id.md">Baca dalam Bahasa Indonesia</a>
</p>

<p align="center">
  <a href="#-features">Features</a> ·
  <a href="#-how-it-works">How it works</a> ·
  <a href="#-install">Install</a> ·
  <a href="#-ai-scan-providers">Providers</a> ·
  <a href="#troubleshooting">Troubleshooting</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#developer-docs">Developer docs</a>
</p>

**What Keenframe does NOT do:** no account, no ads, no analytics, no own server, and nothing leaves your phone unless you tap **Scan** or **Test key**.

<p align="center">
  <img src="docs/screenshots/01-guide.png" alt="Live guide with level and subject hint" width="32%">
  <img src="docs/screenshots/02-scan.png" alt="AI Scan tip card with a suggested frame" width="32%">
  <img src="docs/screenshots/03-your-frame.png" alt="A drawn frame with turn hints" width="32%">
</p>

## ✨ Features

- **Live guide (offline):** horizon level, rule-of-thirds grid, subject position hints (on-device ML Kit, faces on the front camera), exposure hints, and a ready signal with a short haptic tick.
- **Your frame:** long-press and drag to draw the shot you want. Keenframe adds room around your subject, places it on a thirds point (or the centre), and tells you where to turn, tilt or zoom. The frame stays on the object while you move the phone (gyro tracking).
- **AI Scan (optional):** one tap returns the scene, up to 3 tips, a suggested frame to follow, EV and flash suggestions, and **action/night presets** that switch to a matching manual exposure.
- **Manual mode:** ISO, shutter speed and white balance on phones that support it.
- **Smoked-glass UI:** aligned controls with real backdrop blur (switch it off in Settings if your phone feels slow), aspect ratios 1:1 / 3:4 / 9:16 / Full, and a front-camera mirror option.
- **English and Indonesian**, TalkBack labels, and 48 dp touch targets.

<table>
  <tr>
    <td width="33%" valign="top">
      <a href="docs/screenshots/04-manual.png"><img src="docs/screenshots/04-manual.png" alt="Manual mode panel" width="100%"></a><br>
      <strong>Manual mode</strong><br>
      ISO, shutter and white balance, with a live readout of what the camera really applied.
    </td>
    <td width="33%" valign="top">
      <a href="docs/screenshots/05-settings.png"><img src="docs/screenshots/05-settings.png" alt="AI Scan settings with provider picker" width="100%"></a><br>
      <strong>AI Scan settings</strong><br>
      Pick a provider, paste your key, tap <strong>Test key</strong>. One key per provider, stored encrypted.
    </td>
    <td width="33%" valign="top">
      <a href="docs/screenshots/06-intro.png"><img src="docs/screenshots/06-intro.png" alt="Privacy intro card" width="100%"></a><br>
      <strong>Plain-words intro</strong><br>
      Three short cards explain the guide, Scan and privacy before the camera permission.
    </td>
  </tr>
</table>

## 🧭 How it works

- **The guide runs fully on your phone.** Sensors and on-device ML Kit read the preview; frames are processed and dropped right away.
- **Scan runs only when you tap it.** Keenframe sends one 1024 px JPEG of the current view (no EXIF or location) straight to the provider you chose, with your key, and checks the answer before showing it.
- **There is no Keenframe server.** Your phone talks to the provider directly over HTTPS.

## 📲 Install

1. Download `Keenframe-0.1.0.apk` from [GitHub Releases](https://github.com/Dhkysf/Keenframe/releases/latest).
2. Open it on your phone. When Android asks, allow **Install unknown apps** for your browser or file manager.
3. Tap **Install**, open Keenframe, go through the intro, and allow the camera.

- **Verify SHA-256 (optional):** compare with the hash in the release notes.

  ```powershell
  certutil -hashfile Keenframe-0.1.0.apk SHA256
  ```

  On Linux or macOS: `sha256sum Keenframe-0.1.0.apk`.
- **Requirements:** Android 8.0 or newer. Tested on a POCO F4 GT (Android 14, HyperOS).
- **APK size:** about 82 MB, because the ML Kit models are bundled (the guide works offline from the first launch).

## 🔑 AI Scan providers

The live guide works without a key. For Scan, get a key from one provider and paste it in **Settings → AI Scan → Test key**.

| Provider | Where to get a key | Fast / Better preset | Notes |
| --- | --- | --- | --- |
| **OpenRouter** | [openrouter.ai/settings/keys](https://openrouter.ai/settings/keys) | `nvidia/nemotron-3.5-super-vl:free` / `google/gemma-4-31b-it:free` | Free vision models, about 50 scans a day on free models. The free list changes often: use **Custom model ID** if a preset disappears. |
| **Google Gemini** | [aistudio.google.com/apikey](https://aistudio.google.com/apikey) | `gemini-3.5-flash-lite` / `gemini-4-hydrogen` | Free tier with rate limits. Free-tier data may be used by Google to improve its products. |
| **OpenAI** | [platform.openai.com/api-keys](https://platform.openai.com/api-keys) | `gpt-6-luna` / `gpt-6.1-terra` | Paid per scan on your account. |
| **Anthropic (Claude)** | [platform.claude.com/keys/api-keys](https://platform.claude.com/keys/api-keys) | `claude-haiku-5-5` / `claude-sonnet-5-5` | Paid per scan on your account. |

Presets were checked on 2026-12-18. Every provider also accepts a **Custom model ID**.

## Troubleshooting

- **"App not installed" when updating:** a debug build signed with another key is installed. Uninstall it first, then install the release APK (your saved keys are removed with it).
- **"… rejected this key" / "This API key isn't valid":** paste the key again without spaces and tap **Test key**; check that the key belongs to the provider selected in Settings.
- **"Free limit reached on OpenRouter" / quota:** wait (OpenRouter free models reset daily) or pick another provider; the button opens the provider's console.
- **"Model not available":** pick **Fast**, **Better**, or another **Custom model ID** in Settings.
- **"Your phone didn't apply this setting":** some phones ignore certain ISO/shutter values; try a neighbouring value.
- **Preview feels slow:** turn off **Settings → Appearance → Glass blur**.
- **Something looks wrong on your phone:** open an [issue](https://github.com/Dhkysf/Keenframe/issues) and attach **Settings → Camera report**.

## Privacy

- Nothing leaves your phone unless you tap **Scan** or **Test key** (Test key sends no text or photo).
- API keys are encrypted with Android Keystore, excluded from backups, and never logged.
- Photos are saved only to your gallery (`Pictures/Keenframe`).
- Google ML Kit may send anonymous usage metrics, and free AI plans (Gemini free tier, OpenRouter free models) may log the photos you scan.

See [PRIVACY.md](PRIVACY.md) for details.

## Developer docs

<details>
<summary><strong>Build from source</strong></summary>

1. Install [Android Studio](https://developer.android.com/studio) (the bundled JBR 21 is fine) and open this folder.
2. Run the pure-Kotlin logic tests and build a debug APK:

   ```powershell
   .\gradlew.bat :core:test
   .\gradlew.bat :app:assembleDebug
   ```

   Expected result: `BUILD SUCCESSFUL` for both; the APK is in `app\build\outputs\apk\debug\`.
3. Or click **Run** (`▶`) with a phone connected over USB or wireless debugging.

</details>

<details>
<summary><strong>Run the tests</strong></summary>

```powershell
.\gradlew.bat :core:test
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

- `:core` holds every rule, formula, request format and error mapping, pinned by JSON fixtures in `core/src/test/resources/` (computed by a reference implementation; never edited to make a test pass).
- `:app` tests cover string parity (English/Indonesian), hint throttling and TalkBack rate limiting.

</details>

<details>
<summary><strong>Signed release build</strong></summary>

Create a keystore outside the repo, add a git-ignored `keystore.properties`, then run `.\gradlew.bat :app:assembleRelease`. Step-by-step guide, backup warning and SHA-256 commands: [docs/RELEASE.md](docs/RELEASE.md).

</details>

<details>
<summary><strong>Project layout</strong></summary>

```text
/
├─ app/                      Android app (Compose UI, CameraX, sensors, ML Kit, HTTP, Keystore)
│  └─ src/main/java/io/github/dhkysf/keenframe/
│     ├─ camera/             viewfinder, controls, manual mode
│     ├─ guide/              live guide overlay, analyzers, gyro
│     ├─ scan/               AI Scan client, image prep, tip card
│     ├─ settings/           settings, per-provider key store
│     ├─ diagnostics/        camera report
│     └─ ui/                 glass components, onboarding, theme
├─ core/                     pure Kotlin/JVM logic (no Android imports)
│  └─ src/
│     ├─ main/kotlin/…/core/ camera, guide, manual, scan, util
│     └─ test/resources/     pinned fixtures (guide/, scan/, scan/providers/)
├─ docs/
│  ├─ screenshots/
│  ├─ DECISIONS.md
│  ├─ PLAN.md
│  ├─ PROGRESS.md
│  └─ RELEASE.md
├─ .agents/                  agent rules and skills
├─ AGENTS.md
├─ PRD.md
├─ PRIVACY.md
├─ README.md
├─ README.id.md
└─ LICENSE
```

</details>

<details>
<summary><strong>Development</strong></summary>

Contributor and AI agent instructions live in [AGENTS.md](AGENTS.md), with the product scope in [PRD.md](PRD.md), scoped rules in `.agents/rules/`, step-by-step procedures in `.agents/skills/`, and project logs in [docs/DECISIONS.md](docs/DECISIONS.md), [docs/PLAN.md](docs/PLAN.md) and [docs/PROGRESS.md](docs/PROGRESS.md).

</details>

## License

MIT, see [LICENSE](LICENSE). Built with CameraX, Jetpack Compose, Google ML Kit (on-device, [ML Kit terms](https://developers.google.com/ml-kit/terms)), [Haze](https://github.com/chrisbanes/haze) by Chris Banes (Apache 2.0), and kotlinx-serialization (Apache 2.0).
