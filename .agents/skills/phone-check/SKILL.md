---
name: phone-check
description: Build the debug APK, install it on the owner's phone when connected, read logcat, and write the owner's manual check steps. Use at the end of every task that changes app/.
metadata:
  internal: "true"
---

# Phone check

1. Build: `.\gradlew.bat :app:assembleDebug` (one command; outside the sandbox if Gradle needs the network).
2. Device: run `adb devices`. If `adb` is not found, try `"$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices`. If no device is listed, skip to step 5.
3. Install: `adb install -r app\build\outputs\apk\debug\app-debug.apk`. `INSTALL_FAILED_USER_RESTRICTED` = the owner must enable **Install via USB** in Developer options (HyperOS) and accept the prompt on the phone.
4. Logs after the owner tries the feature: `adb logcat -d -s Keenframe:* AndroidRuntime:E` and summarise only relevant lines (never paste keys or response bodies).
5. Write the owner checklist in your reply:
   - how to install (Android Studio ▶ Run with the phone selected, or the adb command above);
   - numbered steps: what to open, tap, point the camera at;
   - what should appear (exact chip text, colours, haptic);
   - what to send back: screenshots of each step, plus `adb logcat` output if something failed.
6. Add unchecked items to `docs/PROGRESS.md` → "Open manual checks (owner)".
