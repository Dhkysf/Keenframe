[Bahasa Indonesia](README.id.md)

# Keenframe

An Android camera that coaches your framing: live offline guide plus an optional AI Scan with your own key.

v0.1.0 · Android 8.0+ · MIT

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01-guide.png" width="220" alt="Live guide"/><br/><sub>Live guide</sub></td>
    <td align="center"><img src="docs/screenshots/02-scan.png" width="220" alt="AI Scan tips and frame"/><br/><sub>AI Scan tips &amp; frame</sub></td>
    <td align="center"><img src="docs/screenshots/03-your-frame.png" width="220" alt="Your frame"/><br/><sub>Your frame</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/04-manual.png" width="220" alt="Manual mode"/><br/><sub>Manual mode</sub></td>
    <td align="center"><img src="docs/screenshots/05-settings.png" width="220" alt="AI Scan settings"/><br/><sub>AI Scan settings</sub></td>
    <td align="center"><img src="docs/screenshots/06-intro.png" width="220" alt="Privacy intro"/><br/><sub>Privacy intro</sub></td>
  </tr>
</table>

## What it does

- **Live guide:** horizon level, rule-of-thirds grid, subject position box, exposure hints, and a ready signal with a short haptic tick.
- **Your frame:** draw a frame around your subject on the viewfinder and follow the turn/tilt hints to line it up.
- **AI Scan:** sends one photo to your chosen AI provider and returns the scene label, up to 3 tips, a suggested frame, EV and flash suggestions, and action/night presets.
- **Manual mode:** ISO, shutter speed, and white balance controls when your phone's camera supports them.
- **Smoked-glass UI:** translucent overlays with an optional Glass blur switch in Settings.
- **Languages:** English and Indonesian.

## How it works

- The live guide runs fully on your phone using device sensors and on-device ML Kit.
- AI Scan only runs when you tap **Scan** and sends one photo (1024 px JPEG, no EXIF) straight to the provider you chose, using your own key.
- There is no Keenframe server.

## Install

1. Download `Keenframe-0.1.0.apk` from [GitHub Releases](https://github.com/Dhkysf/Keenframe/releases).
2. Allow **Install unknown apps** for your browser or file manager when Android asks.
3. Open the APK to install.
4. *(Optional)* Compare the SHA-256 hash shown in the release notes:
   - Windows: `certutil -hashfile Keenframe-0.1.0.apk SHA256`
   - Linux/macOS: `sha256sum Keenframe-0.1.0.apk`

## Get a key for AI Scan

AI Scan is optional — the live guide works without a key. Official key pages (checked 2026-12-18):

- **OpenRouter** (has free models, about 50 scans a day on free models): https://openrouter.ai/settings/keys
- **Gemini:** https://aistudio.google.com/apikey
- **OpenAI** (paid): https://platform.openai.com/api-keys
- **Anthropic** (paid): https://platform.claude.com/keys/api-keys

Then in the app: **Settings → AI Scan** → pick the provider → paste the key → **Test key**. Never share your key; Keenframe stores it encrypted on your phone only.

## Privacy

- Nothing leaves your phone unless you tap **Scan** or **Test key**.
- Scan sends a single 1024 px JPEG with all EXIF/location metadata stripped, and Keenframe never stores it.
- Your API keys are encrypted with Android Keystore, excluded from Android backups, and never logged.
- No accounts, ads, or analytics in Keenframe (note: Google ML Kit may send anonymous usage metrics, and free AI tiers may log submitted photos).

See [PRIVACY.md](PRIVACY.md) for the full policy.

## Tested on

- **POCO F4 GT** (Android 14, HyperOS).

Other phones should work, but are untested. If something looks off on your device, please open an issue on [GitHub Issues](https://github.com/Dhkysf/Keenframe/issues) and attach your Camera report (**Settings → Camera report**).

## Build from source

Requires **Android Studio** and **JDK 21** (Android Studio's bundled JBR is fine).

```powershell
.\gradlew.bat :core:test
.\gradlew.bat :app:assembleDebug
```

Module layout: `:core` holds pure Kotlin logic with pinned offline tests; `:app` holds the Compose UI, CameraX, sensors, and ML Kit integration. For signed release builds, see [docs/RELEASE.md](docs/RELEASE.md).

## Credits & licence

Built with CameraX, ML Kit, Jetpack Compose, [Haze](https://github.com/chrisbanes/haze) (Chris Banes), and kotlinx-serialization.

Licence: [MIT](LICENSE)
