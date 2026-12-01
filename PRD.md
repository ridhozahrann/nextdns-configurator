# Product Requirements Document (PRD)
## NextDNS Mobile Configurator (Material 3)

**Versi Dokumen:** 1.1  
**Status:** Siap Pengembangan  
**Platform Target:** Mobile (Android / iOS — Material Design 3)  
**Integrasi Utama:** NextDNS REST API (`https://api.nextdns.io`)

---

## 1. Ringkasan Produk & Tujuan
**NextDNS Mobile Configurator** adalah aplikasi mobile berbasis **Material Design 3 (Material 3)** untuk mengelola konfigurasi profil NextDNS secara cepat, jelas, dan aman. Aplikasi ini dirancang tidak hanya untuk *power user*, tetapi juga agar **mudah dipahami oleh pengguna awam maupun anggota keluarga**, sehingga mengurangi rasa ragu (*overthinking*) akibat takut salah mengaktifkan atau menonaktifkan pengaturan yang dapat mengganggu koneksi internet mereka.

* **Tujuan Utama:** Menyediakan antarmuka mobile yang intuitif, minim jargon teknis yang membingungkan, memiliki pengamanan terhadap salah ubah (*safe-by-default*), serta tahan terhadap pembaruan fitur dan perubahan API dari NextDNS.
* **Catatan Arsitektur Penting:** Aplikasi ini berkomunikasi dengan **NextDNS REST API** untuk mengelola konfigurasi profil di sisi akun/cloud. Aktivasi koneksi DNS pada perangkat mobile itu sendiri tetap mengikuti pengaturan *Private DNS* sistem operasi (`<profile-id>.dns.nextdns.io`) atau klien DNS resmi perangkat.

---

## 2. Target Pengguna
* **Pengguna Awam / Anggota Keluarga:** Membutuhkan kontrol sederhana dengan penjelasan bahasa sehari-hari untuk menyalakan/mematikan perlindungan atau mengecek alasan suatu situs tidak bisa dibuka tanpa takut merusak setelan jaringan.
* **Pengelola Profil Bersama:** Mengatur profil DNS untuk rumah, kantor, atau perangkat lain dan ingin memastikan perubahan setelan aman serta mudah dipulihkan.
* **Power User:** Menginginkan akses cepat ke seluruh *toggle* detail, daftar *denylist/allowlist*, fitur eksperimental (`BETA`), dan log kueri DNS langsung dari ponsel.

---

## 3. Prinsip Utama Pengalaman Pengguna (*Anti-Overthinking UX*)
1. **Bahasa Manusiawi & Penjelasan Dampak Nyata:**
   * Setiap *toggle* wajib memiliki judul yang mudah dipahami, deskripsi singkat tentang fungsi utamanya, serta keterangan dampak langsung ke akses internet (misalnya: *"Memblokir situs penipuan/phishing. Risiko memblokir situs normal: sangat rendah"*).
   * Menyertakan indikator tingkat dampak/risiko ringan (misalnya **Aman**, **Perlu Perhatian**, atau **Ketat / Eksperimental**).
2. **Mode Tampilan Bertahap (*Simple Mode* vs. *Advanced Mode*):**
   * **Simple Mode (Default):** Menampilkan kelompok pengaturan utama yang paling relevan dan aman tanpa membanjiri pengguna dengan istilah jaringan teknis.
   * **Advanced Mode:** Membuka seluruh pengaturan mendalam per kategori NextDNS, daftar *blocklist*, dan fitur berlabel `BETA`.
3. **Pencegahan Salah Pencet & Pemulihan Cepat:**
   * **Konfirmasi Perubahan Berdampak Besar:** Menampilkan dialog konfirmasi ringkas sebelum mematikan proteksi keamanan utama atau mengaktifkan pemblokiran kategori layanan luas.
   * **Umpan Balik Sinkronisasi Jelas:** Menampilkan status secara tegas (`Menyimpan...`, `Tersimpan`, atau `Gagal disimpan — setelan tidak berubah`) beserta aksi **Undo** pada `Snackbar` bila relevan.
   * **Setelan Aman Bawaan (*Safe Preset*):** Menyediakan opsi pemulihan cepat ke konfigurasi yang seimbang dan aman apabila pengguna merasa setelannya terlalu ketat atau menyebabkan kendala akses.

---

## 4. Ruang Lingkup Produk (MVP vs. Rilis Lanjutan)

| Area | MVP (v1.0) | Rilis Lanjutan (v1.1+) |
| :--- | :--- | :--- |
| **Autentikasi & Profil** | Input & simpan `X-Api-Key` secara terenkripsi; daftar profil & pilih profil aktif; ganti/hapus API Key. | Buat, duplikasi, atau hapus profil langsung dari aplikasi. |
| **Mode Tampilan & Toggle** | *Simple Mode* & *Advanced Mode*; kontrol *toggle* (on/off) pada *Security*, *Privacy*, *Parental Control*, dan *Settings* dengan penjelasan dampak, lencana `BETA`, dan *hybrid rendering*. | *Preset* cepat multi-toggle (*Safe & Balanced*, *Strict*, *Minimal/Gaming*) & jadwal otomatis. |
| **Denylist & Allowlist** | Tambah, hapus, cari, dan *toggle* aktif/nonaktif (`active`: `true`/`false`) domain pada *denylist* & *allowlist*. | Impor/ekspor daftar domain bulk (CSV/TXT) & manajemen *DNS Rewrites*. |
| **Logs & Analytics** | Lihat log kueri DNS (filter status & pencarian domain, *pagination*) serta ringkasan analitik dasar. | *Live log streaming* & grafik *time-series* interaktif. |
| **Ketahanan API & Katalog** | *Defensive parsing* + *hybrid rendering* (statis terkurasi + deteksi otomatis *key* boolean baru) + *bundled catalog*. | Sinkronisasi *remote catalog* untuk pembaruan label/deskripsi tanpa rilis aplikasi baru. |

---

## 5. Pemetaan Fitur On/Off NextDNS ke Modul & Komponen Material 3

| Modul / Navigasi | Endpoint Utama (`https://api.nextdns.io`) | Fitur On/Off & Kontrol Utama | Komponen Material 3 |
| :--- | :--- | :--- | :--- |
| **Security** | `/profiles/:id/security` | *Threat Intelligence Feeds*, *AI-Driven Threat Detection* (berpotensi `BETA`), *Google Safe Browsing*, *Cryptojacking Protection*, *DNS Rebinding Protection*, *IDN Homograph Attacks Protection*, *Typosquatting Protection*, *Domain Generation Algorithms (DGA)*, *Newly Registered Domains (NRDs)*, *Dynamic DNS (DDNS)*, *Parked Domains*, *CSAM*, serta fitur keamanan baru. | `Card` + `Switch` + teks dampak singkat + lencana `BETA` jika berlaku. |
| **Privacy** | `/profiles/:id/privacy` | *Blocklists* pihak ketiga, *Native Tracking Protection* (Apple, Windows, Samsung, Xiaomi, Huawei, dll. — termasuk yang berlabel `BETA`), *Block Disguised Third-Party Trackers*, *Allow Affiliate & Tracking Links*, serta *toggle* privasi baru. | `Card` + `Switch` / `Checkbox` + info dampak + lencana `BETA` jika berlaku. |
| **Parental Control** | `/profiles/:id/parentalControl` | *SafeSearch*, *YouTube Restricted Mode*, *Block Bypass Methods* (VPN, proxy, DoH publik, Tor), blokir layanan/aplikasi & kategori, serta jadwal waktu aktif (*Recreation Time*). | `Switch`, `FilterChip`, `ListItem`, `TimePicker` / `DropdownMenu`. |
| **Denylist & Allowlist** | `/profiles/:id/denylist`<br>`/profiles/:id/allowlist` | *Toggle* `active` (`true`/`false`) per domain tanpa menghapus item, tambah domain baru, cari domain, dan hapus domain. | `SearchBar`, `ListItem` dengan `Switch` di sisi kanan, `FloatingActionButton`. |
| **Settings** | `/profiles/:id/settings` | *Logs* (pencatatan log, *Log Clients IP*, *Log Domains*, retensi/penyimpanan log), *Block Page*, *Performance* (*Anonymized EDNS Client Subnet*, *Cache Boost*, *CNAME Flattening*), *Web3* (berpotensi `BETA`), serta preferensi aplikasi (*Simple/Advanced Mode*, *Tampilkan Fitur Beta*, kelola API Key). | `Switch`, `SegmentedButton` / `DropdownMenu`, `Card`. |

---

## 6. Penanganan Fitur "Beta" & Fitur Baru NextDNS (*Future-Proofing*)

Untuk memastikan aplikasi tetap stabil ketika API NextDNS berstatus Beta, memiliki fitur berlabel `BETA`, atau merilis fitur baru di masa mendatang, diterapkan **tiga lapis arsitektur**:

### 6.1. Lapis Parsing Data: *Defensive Deserialization*
* **Ignore Unknown Keys:** Serializer JSON wajib mengabaikan properti baru yang belum dikenali aplikasi agar tidak memicu *error* deserialisasi.
* **Nullable & Safe Fallback:** Hindari mewajibkan *field* non-standar/Beta selalu ada (*non-null* tanpa *default*). Jika suatu *field* hilang atau tipe datanya berubah (misalnya dari `boolean` menjadi objek), aplikasi menangkapnya secara aman dan menggunakan nilai *fallback* agar layar tidak *crash*.

### 6.2. Lapis UI: *Hybrid Rendering* (Statis + Dinamis)
Setiap halaman konfigurasi fitur boolean (*Security*, *Privacy*, *Parental Control*, *Settings*) merender konten dengan dua mekanisme:
1. **Daftar Terkurasi (Statis):** Menampilkan fitur yang sudah dipetakan lengkap dengan judul ramah pengguna, penjelasan dampak ke internet, dan lencana **`BETA`** (menggunakan `Badge` / `AssistChip` Material 3) beserta catatan bahwa fitur eksperimental berpotensi memicu *false positive*.
2. **Deteksi Otomatis (*Dynamic Fallback*):** Apabila respons JSON dari *endpoint* mengandung *key* bertipe `boolean` (`true`/`false`) yang belum terdaftar di katalog statis aplikasi, aplikasi otomatis menampilkannya pada bagian **"Fitur Baru / Eksperimental Terdeteksi"**:
   * Nama *key* dari API diformat otomatis menjadi judul yang mudah dibaca (contoh: `newSecurityToggle` $\rightarrow$ *New Security Toggle*).
   * Diberi komponen `Switch` Material 3 serta penanda fitur baru/eksperimental.
   * Interaksi `Switch` langsung mengirim `PATCH` menggunakan nama *key* aslinya ke API NextDNS, sehingga fitur on/off baru langsung dapat digunakan tanpa menunggu rilis pembaruan aplikasi.

### 6.3. Lapis Katalog Konfigurasi (`features_catalog.json`)
* Metadata tampilan (judul, deskripsi dampak, pengelompokan *Simple/Advanced*, dan status `isBeta`) disimpan dalam struktur katalog terpisah dari logika jaringan.
* Aplikasi menyertakan salinan *bundled* di dalam paket instalasi agar tetap berfungsi *offline*, dengan opsi pembaruan *remote* pada rilis lanjutan agar label `BETA` maupun deskripsi fitur baru dapat diperbarui tanpa merilis ulang aplikasi.

---

## 7. Kebutuhan Fungsional Utama

1. **Autentikasi & Manajemen API Key**
   * Pengguna memasukkan `X-Api-Key` akun NextDNS.
   * Aplikasi memvalidasi *key* melalui *endpoint* profil dan menampilkan pesan yang jelas jika *key* tidak valid atau terjadi gangguan jaringan.
   * Pengguna dapat mengganti atau menghapus API Key kapan saja.
2. **Pemilihan & Perpindahan Profil**
   * Menampilkan daftar profil milik akun dan menyimpan profil aktif terakhir.
   * Saat berpindah profil, seluruh *state* layar (*Security*, *Privacy*, *Parental Control*, *Denylist/Allowlist*, *Settings*, *Logs*) diperbarui sesuai profil yang dipilih.
3. **Mutasi Toggle yang Aman & Responsif**
   * **Optimistic UI Update + Rollback:** Perubahan `Switch` langsung diperbarui di layar sambil mengirim `PATCH` ke API. Jika gagal atau *timeout*, status dikembalikan ke posisi semula (*rollback*) dan muncul `Snackbar` notifikasi.
   * **Debounce & Rate Limit Handling:** Meredam penekanan *toggle* beruntun dalam waktu singkat untuk mencegah *HTTP 429 (Too Many Requests)* dan menangani *retry* terukur saat gangguan sementara.
   * **Dialog Konfirmasi:** Menampilkan konfirmasi sebelum menjalankan perubahan yang berdampak besar terhadap konektivitas atau keamanan.
4. **Manajemen Denylist & Allowlist**
   * Menambah domain baru dengan validasi format dasar sebelum dikirim ke API.
   * Mengaktifkan/menonaktifkan domain melalui *switch* (`active`: `true`/`false`) tanpa harus menghapus domain.
   * Menghapus domain (dengan konfirmasi atau opsi *Undo*) dan pencarian domain secara instan.
5. **Pemantauan Log & Analitik**
   * Menampilkan daftar log kueri DNS (domain, status seperti `blocked`/`allowed`/`default`, waktu, dan informasi terkait dari API).
   * Mendukung filter status, pencarian domain, *pull-to-refresh*, dan *pagination*.

---

## 8. Kebutuhan Desain & Antarmuka (Material 3)
* **Sistem Desain & Warna:** Mengikuti pedoman **Material Design 3**, mendukung *Dynamic Color* (bila tersedia di sistem operasi) dengan *fallback* tema terang dan gelap yang kontras dan nyaman dibaca.
* **Navigasi:** Menggunakan `NavigationBar` (3–5 tujuan utama) di layar ponsel dan `NavigationRail` pada layar lebar/tablet, dipadukan dengan `TopAppBar` yang memuat *Profile Switcher* dan indikator mode (*Simple* / *Advanced*).
* **Komponen Utama:** `Card` (pengelompokan fitur), `Switch` (*toggle* on/off), `Badge` / `AssistChip` (penanda `BETA` dan tingkat dampak), `FilterChip` dan `SearchBar` (filter log & domain), `AlertDialog` (konfirmasi perubahan penting), `Snackbar` (umpan balik & *Undo*), serta *skeleton/loading state*.
* **Aksesibilitas:** Ukuran *touch target* minimal `48dp`, kontras teks memadai, serta dukungan penskalaan ukuran teks (*font scaling*) sistem.

---

## 9. Kebutuhan Teknis, Keamanan & Metrik Keberhasilan

### 9.1. Teknis & Keamanan
* **Komunikasi API:** Menggunakan HTTPS ke `https://api.nextdns.io` dengan header `X-Api-Key` serta penanganan status `2xx` dan *error* (`400`, `401`, `403`, `404`, `429`, `5xx`, termasuk parsing array `errors` NextDNS).
* **Penyimpanan Kredensial:** `X-Api-Key` wajib disimpan di penyimpanan terenkripsi perangkat (Android Keystore / EncryptedSharedPreferences atau iOS Keychain / secure storage setara) dan dilarang dicetak pada *log* produksi.
* **Arsitektur Kode:** Memisahkan lapisan UI, *state management*, *repository/network*, dan *serialization* agar mudah diuji dan dirawat.

### 9.2. Metrik Keberhasilan (Success Metrics)
* **Keandalan Sinkronisasi:** Perubahan *toggle* dan daftar domain tersinkronisasi secara konsisten dengan *rollback* akurat bila terjadi kegagalan jaringan.
* **Ketahanan Terhadap Perubahan API:** Zero *crash* ketika NextDNS menambahkan *field* baru atau mengubah struktur fitur Beta.
* **Kejelasan & Kemudahan Pakai:** Pengguna baru maupun non-teknis dapat memahami fungsi tiap pengaturan, menghindari salah konfigurasi, dan memblokir/mengizinkan domain dalam hitungan detik.