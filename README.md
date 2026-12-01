# NextDNS Mobile Configurator (Material 3)

Aplikasi Android native ringan berbasis **Kotlin + Jetpack Compose (Material Design 3)** untuk mengelola konfigurasi profil [NextDNS](https://nextdns.io) melalui NextDNS REST API (`https://api.nextdns.io`) dengan pendekatan **Anti-Overthinking UX**.

## Fitur Utama

- **Autentikasi Aman (Android Keystore):** `X-Api-Key` dienkripsi dengan **AES-256-GCM** menggunakan hardware-backed `AndroidKeyStore` dan tidak pernah dicetak ke log.
- **Anti-Overthinking UX:**
  - Setiap toggle dilengkapi judul bahasa manusiawi, penjelasan fungsi, keterangan dampak nyata ke koneksi internet, dan lencana tingkat risiko (`Aman`, `Perlu Perhatian`, `Ketat / Eksperimental`).
  - **Simple Mode (Default) vs Advanced Mode:** Sembunyikan detail teknis bagi pengguna awam/keluarga atau buka seluruh kontrol lanjutan dalam satu ketukan.
  - **Konfirmasi Perubahan Berdampak Besar:** Dialog konfirmasi sebelum mematikan perlindungan keamanan utama atau mengaktifkan pemblokiran kategori luas.
  - **Optimistic UI + Debounce + Rollback + Undo:** Perubahan tampil seketika, meredam tap beruntun (anti HTTP 429), otomatis kembali ke posisi semula bila gagal disimpan, dan menyediakan tombol **Urungkan (Undo)** di Snackbar.
  - **Setelan Aman Bawaan (Safe Preset):** Pemulihan cepat satu ketukan jika pengaturan terasa terlalu ketat.
- **Tahan Perubahan API & Fitur Beta (*3-Layer Future-Proofing*):**
  1. *Defensive Parsing* — mengabaikan key baru tak dikenal dan menangani perubahan tipe field Beta tanpa crash.
  2. *Hybrid Rendering* — katalog statis terkurasi + deteksi otomatis key boolean baru dari API di bagian **Fitur Baru / Eksperimental Terdeteksi** yang langsung mengirim `PATCH` dengan key aslinya.
  3. *Bundled Catalog* — metadata terpisah di [`app/src/main/assets/features_catalog.json`](app/src/main/assets/features_catalog.json).
- **Modul Lengkap:**
  - **Perlindungan:** Security, Privacy (Blocklists & Native Tracking Protection), Parental Control (SafeSearch, YouTube Restricted Mode, Block Bypass, Kategori, Layanan/Aplikasi, Recreation Time).
  - **Panduan (Yokoffing Config):** Checklist interaktif berbasis [yokoffing/NextDNS-Config](https://github.com/yokoffing/NextDNS-Config) dengan sinkronisasi otomatis dari GitHub (`ETag` + cache lokal + fallback offline), pilihan 3 tier (*Set & Forget*, *Disarankan*, *Ketat PRO++*), toggle per-item, paket 24 TLD berisiko, serta paket cepat Denylist/Allowlist dengan 1-tap apply dan Undo.
  - **Daftar (Denylist & Allowlist):** Tambah dengan validasi domain, cari instan, toggle `active` tanpa menghapus item, dan hapus dengan Undo.
  - **Log & Analitik:** Ringkasan total/diblokir/normal, Top Blocked Domains, filter status, pencarian domain, pagination cursor, serta aksi cepat Allowlist/Denylist dari entri log.
  - **Setelan:** Info & salin hostname Private DNS (`<profile-id>.dns.nextdns.io`), retensi & lokasi log, Block Page, Performance, Web3 (`BETA`), tema Material You (Dynamic Color), dan kelola API Key.

> **Catatan Arsitektur:** Aplikasi ini mengelola konfigurasi profil NextDNS di sisi cloud melalui REST API. Aktivasi DNS pada perangkat Android tetap mengikuti pengaturan **DNS Pribadi (Private DNS)** di sistem operasi (`<profile-id>.dns.nextdns.io`).

## Tech Stack

- **Bahasa:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (Dynamic Color Android 12+)
- **Jaringan:** OkHttp + `kotlinx.serialization`
- **Keamanan:** `AndroidKeyStore` (`AES/GCM/NoPadding`)
- **Build & Optimasi:** Gradle + R8 Minification & Resource Shrinking (`minSdk 26`, `targetSdk 35`)

## Cara Build Lokal

```powershell
# Pastikan JAVA_HOME mengarah ke JDK 17 atau JDK 21
.\gradlew.bat testDebugUnitTest assembleRelease
```

APK release akan dihasilkan di `app/build/outputs/apk/release/app-release.apk`.
*(Untuk distribusi produksi Play Store, ganti `signingConfig` release dengan keystore rilis Anda sendiri.)*
