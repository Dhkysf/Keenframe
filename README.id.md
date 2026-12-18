[English](README.md)

# Keenframe

Kamera Android yang membantu mengarahkan komposisi foto: panduan langsung offline plus AI Scan opsional dengan API key sendiri.

v0.1.0 · Android 8.0+ · MIT

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01-guide.png" width="220" alt="Panduan langsung"/><br/><sub>Panduan langsung</sub></td>
    <td align="center"><img src="docs/screenshots/02-scan.png" width="220" alt="Hasil AI Scan"/><br/><sub>Tips &amp; bingkai AI Scan</sub></td>
    <td align="center"><img src="docs/screenshots/03-your-frame.png" width="220" alt="Bingkai buatan sendiri"/><br/><sub>Bingkai sendiri</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/04-manual.png" width="220" alt="Mode manual"/><br/><sub>Mode manual</sub></td>
    <td align="center"><img src="docs/screenshots/05-settings.png" width="220" alt="Pengaturan AI Scan"/><br/><sub>Pengaturan AI Scan</sub></td>
    <td align="center"><img src="docs/screenshots/06-intro.png" width="220" alt="Pengenalan privasi"/><br/><sub>Pengenalan privasi</sub></td>
  </tr>
</table>

## Fitur utama

- **Panduan langsung:** garis horizon, grid sepertiga, kotak subjek, saran pencahayaan, dan tanda siap dengan getaran singkat.
- **Bingkai sendiri:** gambar bingkai di sekitar subjek di layar, lalu ikuti petunjuk arah untuk meratakannya.
- **AI Scan:** kirim satu foto ke penyedia AI pilihanmu untuk mendapat label adegan, maksimal 3 tips, saran bingkai, saran EV & flash, serta preset aksi/malam.
- **Mode manual:** pengaturan ISO, shutter speed, dan white balance jika kamera HP mendukungnya.
- **Tampilan kaca:** overlay transparan dengan opsi matikan blur di Pengaturan.
- **Bahasa:** Indonesia dan Inggris.

## Cara kerja

- Panduan langsung berjalan sepenuhnya di HP menggunakan sensor dan ML Kit on-device.
- AI Scan hanya berjalan saat kamu mengetuk **Scan**, lalu mengirim satu foto (JPEG 1024 px, tanpa EXIF) langsung ke penyedia pilihanmu dengan key milikmu.
- Tidak ada server Keenframe.

## Cara pasang

1. Unduh `Keenframe-0.1.0.apk` dari [GitHub Releases](https://github.com/Dhkysf/Keenframe/releases).
2. Izinkan **Instal aplikasi tidak dikenal** untuk browser atau file manager saat diminta Android.
3. Buka file APK untuk memasang.
4. *(Opsional)* Cocokkan hash SHA-256 yang tertera di catatan rilis:
   - Windows: `certutil -hashfile Keenframe-0.1.0.apk SHA256`
   - Linux/macOS: `sha256sum Keenframe-0.1.0.apk`

## Mendapatkan API key untuk AI Scan

AI Scan bersifat opsional — panduan langsung tetap berjalan tanpa key. Halaman resmi penyedia (dicek 2026-12-18):

- **OpenRouter** (ada model gratis, sekitar 50 scan per hari di model gratis): https://openrouter.ai/settings/keys
- **Gemini:** https://aistudio.google.com/apikey
- **OpenAI** (berbayar): https://platform.openai.com/api-keys
- **Anthropic** (berbayar): https://platform.claude.com/keys/api-keys

Lalu di aplikasi: **Pengaturan → AI Scan** → pilih penyedia → tempel key → **Uji key**. Jangan bagikan key kamu; Keenframe menyimpannya terenkripsi hanya di HP kamu.

## Privasi

- Tidak ada data yang keluar dari HP kecuali saat kamu mengetuk **Scan** atau **Uji key**.
- Scan mengirim satu JPEG 1024 px tanpa metadata EXIF/lokasi, dan Keenframe tidak pernah menyimpannya.
- API key dienkripsi dengan Android Keystore, dikecualikan dari backup Android, dan tidak pernah dicatat di log.
- Tidak ada akun, iklan, atau analitik di Keenframe (catatan: Google ML Kit dapat mengirim metrik penggunaan anonim, dan layanan AI gratis dapat mencatat foto yang dikirim).

Lihat [PRIVACY.md](PRIVACY.md) untuk kebijakan lengkapnya.

## Perangkat yang sudah diuji

- **POCO F4 GT** (Android 14, HyperOS).

HP lain seharusnya bisa berjalan, namun belum diuji. Jika ada kendala di perangkatmu, silakan buka issue di [GitHub Issues](https://github.com/Dhkysf/Keenframe/issues) dan sertakan laporan kamera (**Pengaturan → Laporan kamera**).

## Build dari source

Membutuhkan **Android Studio** dan **JDK 21** (JBR bawaan Android Studio sudah cukup).

```powershell
.\gradlew.bat :core:test
.\gradlew.bat :app:assembleDebug
```

Struktur modul: `:core` berisi logika Kotlin murni dengan unit test terpin; `:app` berisi UI Compose, CameraX, sensor, dan integrasi ML Kit.

## Kredit & lisensi

Dibuat dengan CameraX, ML Kit, Jetpack Compose, [Haze](https://github.com/chrisbanes/haze) (Chris Banes), dan kotlinx-serialization.

Lisensi: [MIT](LICENSE)
