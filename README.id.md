<p align="center">
  <img src="docs/icon.png" alt="Ikon Keenframe" width="96">
</p>

<h1 align="center">Keenframe</h1>

<p align="center">
  Kamera Android yang bantu kamu ngatur komposisi foto: panduan langsung yang jalan offline, plus AI Scan opsional pakai API key kamu sendiri (Gemini, OpenAI, OpenRouter, atau Anthropic).
</p>

<p align="center">
  <a href="https://github.com/Dhkysf/Keenframe/releases/latest"><img src="https://img.shields.io/github/v/release/Dhkysf/Keenframe?style=flat-square&label=rilis&color=FFC94D" alt="Rilis terbaru"></a>
  <a href="https://github.com/Dhkysf/Keenframe/releases"><img src="https://img.shields.io/github/downloads/Dhkysf/Keenframe/total?style=flat-square&label=unduhan&color=10b981" alt="Jumlah unduhan"></a>
  <a href="#-cara-install"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square" alt="Android 8.0+"></a>
  <a href="#dokumentasi-developer"><img src="https://img.shields.io/badge/dibuat%20dengan-Kotlin%20%C2%B7%20Compose%20%C2%B7%20CameraX-7F52FF?style=flat-square" alt="Dibuat dengan Kotlin, Compose, dan CameraX"></a>
  <a href="#-provider-ai-scan"><img src="https://img.shields.io/badge/AI-opsional%20%C2%B7%20key%20sendiri-94a3b8?style=flat-square" alt="AI opsional, pakai key sendiri"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/Dhkysf/Keenframe?style=flat-square&color=94a3b8" alt="Lisensi MIT"></a>
</p>

<p align="center">
  <a href="https://github.com/Dhkysf/Keenframe/releases/latest"><img src="https://img.shields.io/badge/Download_APK_v0.1.0-FFC94D?style=for-the-badge" alt="Download APK Keenframe v0.1.0"></a>
  <br>
  <a href="README.md">Read in English</a>
</p>

<p align="center">
  <a href="#-fitur">Fitur</a> ·
  <a href="#-cara-kerja">Cara kerja</a> ·
  <a href="#-cara-install">Install</a> ·
  <a href="#-provider-ai-scan">Provider</a> ·
  <a href="#kalau-ada-masalah">Kalau ada masalah</a> ·
  <a href="#privasi">Privasi</a> ·
  <a href="#dokumentasi-developer">Developer</a>
</p>

**Yang TIDAK dilakukan Keenframe:** nggak ada akun, iklan, analytics, atau server sendiri, dan nggak ada data yang keluar dari HP kecuali kamu tap **Scan** atau **Test key**.

<p align="center">
  <img src="docs/screenshots/01-guide.png" alt="Panduan langsung dengan garis level dan petunjuk subjek" width="32%">
  <img src="docs/screenshots/02-scan.png" alt="Kartu tips AI Scan dengan saran frame" width="32%">
  <img src="docs/screenshots/03-your-frame.png" alt="Frame buatan sendiri dengan petunjuk arah" width="32%">
</p>

## ✨ Fitur

- **Panduan langsung (offline):** garis level, grid sepertiga, petunjuk posisi subjek (ML Kit di HP, termasuk wajah di kamera depan), petunjuk exposure, dan tanda "siap jepret" plus getar singkat.
- **Your frame:** tekan lama lalu tarik buat gambar foto yang kamu mau. Keenframe kasih ruang di sekitar subjek, taruh di titik sepertiga (atau tengah), lalu kasih petunjuk putar, miringkan, atau zoom. Frame-nya tetap nempel di objek walau HP digerakkan (giroskop).
- **AI Scan (opsional):** sekali tap dapat nama adegan, maksimal 3 tips, saran frame, saran EV dan flash, plus **preset action/night** yang langsung pindah ke exposure manual yang pas.
- **Mode manual:** ISO, shutter, dan white balance di HP yang mendukung.
- **Tampilan kaca gelap:** tombol rapi dengan blur beneran (bisa dimatikan di Settings kalau HP terasa berat), rasio 1:1 / 3:4 / 9:16 / Full, dan opsi mirror kamera depan.
- **Bahasa Inggris dan Indonesia**, label TalkBack, dan area sentuh minimal 48 dp.

<table>
  <tr>
    <td width="33%" valign="top">
      <a href="docs/screenshots/04-manual.png"><img src="docs/screenshots/04-manual.png" alt="Panel mode manual" width="100%"></a><br>
      <strong>Mode manual</strong><br>
      ISO, shutter, dan white balance, plus info nilai yang benar-benar dipakai kamera.
    </td>
    <td width="33%" valign="top">
      <a href="docs/screenshots/05-settings.png"><img src="docs/screenshots/05-settings.png" alt="Pengaturan AI Scan dengan pilihan provider" width="100%"></a><br>
      <strong>Pengaturan AI Scan</strong><br>
      Pilih provider, paste key, tap <strong>Test key</strong>. Satu key per provider, disimpan terenkripsi.
    </td>
    <td width="33%" valign="top">
      <a href="docs/screenshots/06-intro.png"><img src="docs/screenshots/06-intro.png" alt="Kartu intro privasi" width="100%"></a><br>
      <strong>Intro singkat</strong><br>
      Tiga kartu pendek soal panduan, Scan, dan privasi sebelum minta izin kamera.
    </td>
  </tr>
</table>

## 🧭 Cara kerja

- **Panduan jalan sepenuhnya di HP.** Sensor dan ML Kit di HP membaca preview; gambarnya langsung dibuang setelah diproses.
- **Scan cuma jalan kalau kamu tap.** Keenframe kirim satu JPEG 1024 px (tanpa EXIF atau lokasi) langsung ke provider pilihanmu pakai key kamu, lalu jawabannya dicek dulu sebelum ditampilkan.
- **Nggak ada server Keenframe.** HP kamu langsung terhubung ke provider lewat HTTPS.

## 📲 Cara install

1. Download `Keenframe-0.1.0.apk` dari [GitHub Releases](https://github.com/Dhkysf/Keenframe/releases/latest).
2. Buka di HP. Kalau Android minta, izinkan **Install aplikasi tidak dikenal** untuk browser atau file manager-mu.
3. Tap **Install**, buka Keenframe, ikuti intro, lalu izinkan kamera.

- **Cek SHA-256 (opsional):** cocokkan dengan hash di catatan rilis.

  ```powershell
  certutil -hashfile Keenframe-0.1.0.apk SHA256
  ```

  Di Linux atau macOS: `sha256sum Keenframe-0.1.0.apk`.
- **Syarat:** Android 8.0 ke atas. Sudah dites di POCO F4 GT (Android 14, HyperOS).
- **Ukuran APK:** sekitar 82 MB, karena model ML Kit dibundel (panduan langsung bisa jalan offline sejak pertama dibuka).

## 🔑 Provider AI Scan

Panduan langsung jalan tanpa key. Buat Scan, ambil key dari salah satu provider lalu paste di **Settings → AI Scan → Test key**.

| Provider | Tempat ambil key | Preset Fast / Better | Catatan |
| --- | --- | --- | --- |
| **OpenRouter** | [openrouter.ai/settings/keys](https://openrouter.ai/settings/keys) | `nvidia/nemotron-3.5-super-vl:free` / `google/gemma-4-31b-it:free` | Ada model vision gratis, sekitar 50 scan per hari. Daftar model gratis sering berubah: pakai **Custom model ID** kalau preset hilang. |
| **Google Gemini** | [aistudio.google.com/apikey](https://aistudio.google.com/apikey) | `gemini-3.5-flash-lite` / `gemini-4-hydrogen` | Ada free tier dengan batas pemakaian. Data di free tier bisa dipakai Google untuk meningkatkan produknya. |
| **OpenAI** | [platform.openai.com/api-keys](https://platform.openai.com/api-keys) | `gpt-6-luna` / `gpt-6.1-terra` | Berbayar per scan di akunmu. |
| **Anthropic (Claude)** | [platform.claude.com/keys/api-keys](https://platform.claude.com/keys/api-keys) | `claude-haiku-5-5` / `claude-sonnet-5-5` | Berbayar per scan di akunmu. |

Preset dicek pada 2026-12-18. Semua provider juga bisa pakai **Custom model ID**.

## Kalau ada masalah

- **"Aplikasi tidak terinstal" saat update:** masih ada versi debug dengan tanda tangan berbeda. Uninstall dulu, lalu install APK rilis (key yang tersimpan ikut terhapus).
- **"Kunci API ini tidak valid" / key ditolak:** paste ulang key tanpa spasi lalu tap **Test key**; pastikan key-nya sesuai provider yang dipilih di Settings.
- **Batas gratis habis / kuota:** tunggu dulu (model gratis OpenRouter reset tiap hari) atau ganti provider; tombolnya membuka console provider.
- **Model tidak tersedia:** pilih **Fast**, **Better**, atau **Custom model ID** lain di Settings.
- **"Ponsel Anda tidak menerapkan pengaturan ini":** beberapa HP mengabaikan nilai ISO/shutter tertentu; coba nilai di sebelahnya.
- **Preview terasa berat:** matikan **Settings → Appearance → Glass blur**.
- **Ada yang aneh di HP-mu:** buka [issue](https://github.com/Dhkysf/Keenframe/issues) dan lampirkan **Settings → Camera report**.

## Privasi

- Nggak ada data yang keluar dari HP kecuali kamu tap **Scan** atau **Test key** (Test key tidak mengirim teks atau foto).
- API key dienkripsi dengan Android Keystore, tidak ikut backup, dan tidak pernah dicatat di log.
- Foto hanya disimpan di galeri (`Pictures/Keenframe`).
- Google ML Kit bisa mengirim metrik pemakaian anonim, dan paket AI gratis (free tier Gemini, model gratis OpenRouter) bisa mencatat foto yang kamu scan.

Detail lengkap ada di [PRIVACY.md](PRIVACY.md) (bahasa Inggris).

## Dokumentasi developer

<details>
<summary><strong>Build dari source</strong></summary>

1. Install [Android Studio](https://developer.android.com/studio) (JBR 21 bawaannya sudah cukup) lalu buka folder ini.
2. Jalankan tes logika dan build APK debug:

   ```powershell
   .\gradlew.bat :core:test
   .\gradlew.bat :app:assembleDebug
   ```

   Hasil yang diharapkan: `BUILD SUCCESSFUL` untuk keduanya; APK ada di `app\build\outputs\apk\debug\`.
3. Atau klik **Run** (`▶`) dengan HP tersambung lewat USB atau wireless debugging.

</details>

<details>
<summary><strong>Menjalankan tes</strong></summary>

```powershell
.\gradlew.bat :core:test
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

- `:core` berisi semua aturan, rumus, format request, dan pemetaan error, dikunci oleh fixture JSON di `core/src/test/resources/`.
- Tes `:app` mengecek kelengkapan terjemahan (Inggris/Indonesia), throttle hint, dan batas pengumuman TalkBack.

</details>

<details>
<summary><strong>Build rilis bertanda tangan</strong></summary>

Buat keystore di luar repo, tambahkan `keystore.properties` (diabaikan git), lalu jalankan `.\gradlew.bat :app:assembleRelease`. Panduan lengkap, peringatan backup, dan perintah SHA-256: [docs/RELEASE.md](docs/RELEASE.md).

</details>

<details>
<summary><strong>Struktur project</strong></summary>

Lihat bagian **Project layout** di [README.md](README.md#developer-docs).

</details>

## Lisensi

MIT, lihat [LICENSE](LICENSE). Dibuat dengan CameraX, Jetpack Compose, Google ML Kit (di perangkat, [ketentuan ML Kit](https://developers.google.com/ml-kit/terms)), [Haze](https://github.com/chrisbanes/haze) oleh Chris Banes (Apache 2.0), dan kotlinx-serialization (Apache 2.0).
