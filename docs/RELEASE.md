# Release Build Guide

## 1. Create the release keystore

1. In Android Studio, open **Build → Generate Signed App Bundle or APK → APK → Next → Create new…**.
2. Choose a **Key store path** outside the repository, for example `E:\Keys\keenframe-release.jks`.
3. Set a strong password, alias `keenframe`, validity `25+` years, and your name in **First and Last Name**.
4. Click **OK**, then **Cancel** the wizard (Gradle will run the build).

> **Backup warning:** Back up the `.jks` file and passwords in a password manager and on another drive. If they are lost, future updates cannot install over this version.

## 2. Create `keystore.properties`

Create `keystore.properties` at the repository root (already git-ignored) with your own values:

```properties
storeFile=E:/Keys/keenframe-release.jks
storePassword=CHANGE_ME
keyAlias=keenframe
keyPassword=CHANGE_ME
```

## 3. Build the signed release APK

```powershell
.\gradlew.bat :app:assembleRelease
```

The signed APK is written to `app\build\outputs\apk\release\app-release.apk`.

## 4. Compute SHA-256

PowerShell:

```powershell
Get-FileHash -Algorithm SHA256 dist\Keenframe-0.1.0.apk
```

Or with `certutil` / `sha256sum`:

```powershell
certutil -hashfile dist\Keenframe-0.1.0.apk SHA256
```

```bash
sha256sum dist/Keenframe-0.1.0.apk
```
