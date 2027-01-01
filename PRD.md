# Product Requirements Document (PRD): Ayana

> [!IMPORTANT]
> **Status:** Aktif - Implementasi v2.6.1
> **Pemilik Produk:** Nawfal Ulinnuha Faiz
> **Tanggal:** 1 Januari 2027
> **Direktori Proyek:** `C:\Ayana` (branch aktif `ayana`, remote `upstream` ke `grapedjuice/aeri-mobile`)
> **Basis Kode Upstream:** `grapedjuice/aeri-mobile` branch `main`, commit `c9fc974` (pasca tag `v0.0.3`, GNU GPL v3.0)
> **Target Perangkat Utama:** Android 8.0+ (`minSdk 26`, `targetSdk 37`), prioritas harian **Poco X7 Pro** (`arm64-v8a`)

---

## 1. Ringkasan Eksekutif

**Ayana** adalah klien pemutar YouTube Music native Android milik pribadi berbasis fork dari `grapedjuice/aeri-mobile` (Kotlin 2.5.0, Jetpack Compose, Media3 1.11.1, QuickJS-ng NDK). Ayana dibuat agar Nawfal Ulinnuha Faiz memiliki kebebasan penuh mengatur identitas visual, bahasa antarmuka, sumber lirik, alur pembaruan, dan penambahan fitur harian (seperti lirik offline permanen, pemutar file audio lokal, serta gesture pemutaran) tanpa harus menulis ulang ~111.000 baris kode pemutar, parser InnerTube, dan challenge solver dari nol.

Seluruh rancangan arsitektur Ayana mengikuti prinsip **Upstream-Safe Fork**: perubahan dikonsentrasikan pada lapisan identitas, konfigurasi, berkas additive, dan modul terisolasi sehingga perbaikan playback/InnerTube/solver dari `grapedjuice/aeri-mobile` tetap bisa ditarik (`git merge upstream/main`) dengan konflik minimal.

### Tujuan Utama
1. **Identitas mandiri penuh ("Ayana"):** nama aplikasi, ikon vektor adaptif orisinal, `applicationId` terpisah agar dapat terpasang berdampingan dengan Aeri resmi, dan release keystore lokal yang konsisten.
2. **Mandiri dari server privat upstream:** memutus total pemanggilan ke `lyrics.aerimusic.app` (patuh larangan pembuat asli sekaligus menghilangkan jeda tunggu 2,5 detik sebelum fallback LRCLib) dan menonaktifkan auto-updater ke `grapedjuice/aeri-mobile` secara default.
3. **Antarmuka Bahasa Indonesia menyeluruh:** terjemahan lengkap 34 berkas `strings*.xml` (1.662 `<string>` + 56 `<plurals>`) dengan validator otomatis agar bebas error format.
4. **Kenyamanan dan keandalan harian:** memperbaiki potensi macet login Google WebView (issue `#109`), menyimpan lirik lagu unduhan secara permanen tanpa batas 28 hari, menambahkan pemutar musik lokal (`MediaStore.Audio`) yang menyatu dengan pipeline Media3/EQ, serta gesture double-tap seek di Now Playing.

### Non-Tujuan (Out of Scope)
- **Bukan rilis Google Play Store atau produk komersial closed-source:** klien YouTube Music unofficial bergantung pada API InnerTube; tetap digunakan untuk pemakaian pribadi (dan tetap patuh GPL-3.0 apabila suatu saat dibagikan ke teman).
- **Tidak menulis ulang dari nol:** mesin Media3, DSP/equalizer 10-band + AutoEq, SponsorBlock, Chromecast/DLNA/FCast, Android Auto, QuickJS solver, dan widget bawaan dipertahankan.
- **Tidak menyalin atau memanfaatkan infrastruktur privat Aeri:** dilarang mengekstrak `LYRICS_PROXY_KEY` atau membebani `lyrics.aerimusic.app` maupun `files.aerimusic.app`.
- **Fitur berisiko konflik tinggi ditahan dulu:** floating lyrics overlay, pemutar Video Musik + Picture-in-Picture (PiP), cloud backup Google Drive, dan perombakan layout landscape/tablet tidak masuk Fase 1 maupun Fase 2 selama upstream masih bergerak cepat di fase alpha.

---

## 2. Kepatuhan Lisensi (GPL-3.0) dan Tata Kelola Fork

1. **Pemakaian pribadi:** GNU GPL v3.0 mengizinkan modifikasi penuh terhadap nama, ikon, paket, dan fitur untuk penggunaan pribadi tanpa kewajiban merilis source code.
2. **Kesiapan distribusi terbatas (jika sewaktu-waktu dibagikan ke teman):**
   - Mempertahankan berkas `LICENSE`, `THIRD_PARTY_NOTICES.md`, dan halaman Licenses di dalam aplikasi (`LicenseAssets` Gradle task).
   - Menambahkan bagian keterangan modifikasi yang jelas di bagian atas `THIRD_PARTY_NOTICES.md` dan halaman About bahwa **Ayana** adalah versi modifikasi dari `grapedjuice/aeri-mobile` (GPL-3.0) oleh Nawfal Ulinnuha Faiz.
   - Menyediakan akses ke source code lengkap versi ubahan di bawah GPL-3.0 kepada setiap penerima APK.
3. **Kepatuhan layanan privat:** seluruh request ke `https://lyrics.aerimusic.app` dinonaktifkan secara default di kode sumber, bukan hanya mengosongkan API key.

---

## 3. Arsitektur Sistem dan Keputusan Teknis Tervalidasi

### Peta Modul Saat Ini (Terukur di Disk)

| Modul | Jumlah File (`src/main`) | Baris Kode | Peran | Sentuhan di Ayana |
| --- | --- | --- | --- | --- |
| `:app` | 385 | 58.650 | UI Compose, Settings, Theme, Widget, `SignInActivity`, `res/` | Rebrand, ikon, `values-in`, hardening login, About/Updates, Fase 2 UI |
| `:player` | 201 | 31.137 | Media3 `PlaybackService`, EQ/DSP, Download, Cache, Android Auto, `Updates` | Kontrol `UpdateJob`, Fase 2 pemutar URI `local:`, lirik offline permanen |
| `:innertube` | 62 | 12.409 | Klien API YouTube Music, parser, `LyricsClient`, `UpdateCheck` | Lepas proxy lirik privat, `UpdateCheck` berbasis `BuildConfig`/config |
| `:solver` | 21 | 77.370 | QuickJS-ng (C) + JNI bridge challenge solver stream | Tidak diubah (tarik langsung dari `upstream`) |
| `:cast` | 34 | 5.684 | Chromecast, DLNA, FCast | Tidak diubah |
| `:jam` | 6 | 1.298 | Listen together | Tidak diubah |
| `:link` | 7 | 1.870 | Pairing ke Aeri desktop | Tidak diubah |
| **Total** | **716** | **188.418** | **111.048 baris non-QuickJS** | **Mayoritas perubahan terisolasi di `:app`, `:innertube`, `:player`** |

### Alur Git dan Isolasi Upstream

```mermaid
flowchart LR
    U["upstream/main (grapedjuice/aeri-mobile)"] -->|"git fetch upstream"| M["main (mirror bersih upstream)"]
    M -->|"git merge main (tarik fix playback/solver)"| A["ayana (branch kerja pribadi)"]
    A -->|"scripts/build-ayana.ps1"| R["rilis/ayana-x.y.z-arm64-v8a.apk (Release Signed)"]
```

### Keputusan Arsitektur Inti (Tervalidasi 3 Ronde dengan Jev `jev-1.13-free`)

1. **Identitas Paket (`applicationId` saja, bukan rename package Kotlin):**
   - *Hasil Jev R3:* `appid_only` (confidence `0,98`, probabilitas `0,99`).
   - *Implementasi:* ubah `applicationId` menjadi `app.ayana.music` (dapat diganti sebelum rilis pertama jika diinginkan) dan authority `${applicationId}.covers` serta `${applicationId}.files`. Pertahankan package Kotlin internal `io.github.grapedjuice.ytmrs` agar `git merge upstream/main` tidak memicu konflik di 695 file.
2. **Strategi Lokalisasi Bahasa Indonesia:**
   - *Hasil Jev R2 & R3:* `fase_1_fondasi` (confidence `0,96`, skor `2,89/3`), pendekatan `all_with_validator` (probabilitas `0,62`).
   - *Implementasi:* terjemahkan seluruh 34 file `app/src/main/res/values-in/strings*.xml` (file additive terpisah sehingga nol konflik dengan `values/strings*.xml` upstream), dilengkapi skrip validator Python otomatis untuk memastikan 0 kesalahan placeholder (`%1$s`, `%1$d`) dan escape XML.
3. **Strategi Auto-Updater:**
   - *Hasil Jev R3:* `configurable_off` (confidence `1,00`, probabilitas `1,00`).
   - *Implementasi:* ganti hardcode `grapedjuice/aeri-mobile` dengan nilai konfigurasi `BuildConfig.UPDATE_REPO` (default `""`). Bila kosong, `UpdateJob` tidak dijadwalkan dan halaman Settings › Pembaruan menampilkan status pembaruan manual tanpa request jaringan.
4. **Strategi Pemutar Musik Lokal (Fase 2):**
   - *Hasil Jev R3:* `integrated_prefix` (confidence `1,00`, probabilitas `1,00`).
   - *Implementasi:* tambah modul file terisolasi (`LocalAudioStore.kt`, `LibChip.LocalFiles`) yang memetakan `content://media/external/audio/media/<id>` menjadi `Track` berawalan ID `local:` sehingga langsung diputar melalui `PlaybackService` Media3 yang sudah ada (otomatis mendapat 10-band EQ, AutoEq, crossfade, speed/pitch, widget, dan Android Auto).
5. **Strategi Rebrand Visual:**
   - *Hasil Jev R3:* `full_vector_rebrand` (confidence `0,62`, probabilitas `0,81`).
   - *Implementasi:* buat adaptive launcher icon vektor XML orisinal Ayana (monogram geometris modern dan minimalis, mendukung monochrome themed icon Android 13+), ganti ilustrasi ghost di halaman About, dan ganti nama tema default `look_aeri` menjadi `Ayana`.

---

## 4. Identitas Visual dan Sistem Branding Ayana

- **Nama Tampilan (`app_name`):** `Ayana`
- **Application ID (Default PRD):** `app.ayana.music` (terpisah dari `app.aerimusic.android`, sehingga tidak bentrok jika Aeri resmi terpasang di perangkat yang sama)
- **Skema Versi:** `1.0.0-ayana` (`versionCode` mulai `10000`, naik `+1` per rilis agar selalu valid untuk upgrade di atas build sebelumnya)
- **Deep Link Scheme:** `ayana://jam` (menggantikan `aeri://jam` di `AndroidManifest.xml`)
- **Ikon Aplikasi (Terpasang - Variasi B2 Suzuhara Ayana):**
  - Master aset disimpan di `docs/branding/ayana_icon_b2_master.png` (potret anime Suzuhara Ayana bermata ungu-amethyst terbuka lembut, rambut perak-putih, jepit emas `XII`, anting mutiara, blazer gelap + pita, headphone putih-perak di langit malam sakura).
  - Launcher adaptive icon (`mipmap-anydpi/ic_launcher.xml`): foreground penuh 108dp `drawable-xxxhdpi/ayana_launcher_fg.webp` lewat `drawable/ic_launcher_foreground.xml`, latar `icon_background` `#FF0D1126` di `values/colors.xml`, serta ikon monokrom Material You `drawable/ghost_themed.xml` (headphone + kilau berlian amethyst).
  - Logo in-app (`HomeHeader` 32dp & `AboutPage` 44dp): `drawable-xxxhdpi/ghost.webp` berbentuk badge bulat halus Suzuhara Ayana dengan garis tepi lavender tipis.
  - Watermark kartu share lirik (`drawable/ghost_mono.xml`) dan ikon status bar/Quick Settings Tile 24dp (`player/src/main/res/drawable/ic_playback.xml`) memakai siluet vektor putih bersih.
- **Tema Default:** mengubah label `look_aeri` menjadi `Ayana` (pure black dengan aksen dinamis sampul album), sambil tetap mempertahankan pilihan Material You dan Liquid Glass.

---

## 5. Spesifikasi Fungsional Rinci

### Fase 1: Fondasi Ayana, Kepatuhan Fork, Lirik Mandiri, Bahasa Indonesia, dan Stabilitas Login (`v1.0.0-ayana`)

#### FR-1.1 Rebrand Menyeluruh dan Catatan GPL
- **Target Berkas:**
  - `app/build.gradle.kts` (`applicationId`, `appVersion`, `appVersionCode`, `UPDATE_REPO`)
  - `app/src/main/AndroidManifest.xml` (scheme `ayana`, label)
  - 11 berkas `app/src/main/res/values/strings*.xml` yang memuat 32 referensi merek Aeri (`strings.xml`, `strings_backup.xml`, `strings_history.xml`, `strings_link.xml`, `strings_look.xml`, `strings_recognize.xml`, `strings_releases.xml`, `strings_settings_tip.xml`, `strings_sources.xml`, `strings_updates.xml`, `strings_widget.xml`)
  - Catatan khusus `strings_link.xml`: referensi perangkat komputer ("Aeri on your computer" / "Aeri Link") tetap diberi keterangan jelas karena fitur pairing memang terhubung ke aplikasi desktop Aeri.
  - `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/settings/AboutPage.kt` (tampilkan info Ayana, basis upstream `grapedjuice/aeri-mobile`, link lisensi GPL-3.0, sembunyikan `DownloadCounter` ketika `UPDATE_REPO` kosong).
  - `THIRD_PARTY_NOTICES.md` (tambahkan blok deklarasi modifikasi Ayana oleh Nawfal Ulinnuha Faiz + tanggal + tautan upstream).
- **Kriteria Terima:**
  - Tidak ada teks "Aeri" yang keliru merujuk ke nama aplikasi Android ini di launcher, notifikasi, widget, halaman About, atau pengaturan umum (kecuali konteks pairing "Aeri Link" desktop dan atribusi lisensi).
  - `aapt2 dump badging` menampilkan `package: name='app.ayana.music'` dan `application-label:'Ayana'`.

#### FR-1.2 Release Keystore Lokal dan Skrip Build Terverifikasi
- **Target Berkas:**
  - Keystore lokal di luar git (misalnya `C:\Ayana\signing\ayana-release.jks` atau `%LOCALAPPDATA%\Ayana\ayana-release.jks`) + `C:\Ayana\keystore.properties` (sudah ter-gitignore di `.gitignore`).
  - `scripts/build-ayana.ps1`: skrip build satu perintah untuk menjalankan `.\gradlew.bat assembleRelease --no-daemon`, menyalin output ke `rilis/ayana-<version>-arm64-v8a.apk`, menjalankan `aapt2 dump badging`, `apksigner verify --verbose --print-certs`, dan menulis file `.sha256`.
- **Kriteria Terima:**
  - `apksigner verify` lulus dengan `CN=Ayana` / identitas release keystore milik Nawfal Ulinnuha Faiz (bukan `CN=Android Debug`).
  - `git status` memastikan tidak ada file `.jks` atau `keystore.properties` yang masuk ke indeks git.

#### FR-1.3 Pemutusan Proxy Lirik Privat dan Optimasi Sumber Lirik Langsung
- **Akar Masalah:** `LyricsClient.kt` dan `LyricsAccess.kt` menembak `https://lyrics.aerimusic.app/v2/lyrics` dan menahan permintaan `lrclib.net` selama `streamWaitMs = 2500` ms menunggu respons proxy.
- **Target Berkas:**
  - `innertube/src/main/kotlin/io/github/grapedjuice/ytmrs/innertube/LyricsClient.kt`
  - `innertube/src/main/kotlin/io/github/grapedjuice/ytmrs/innertube/LyricsAccess.kt`
  - `innertube/src/main/kotlin/io/github/grapedjuice/ytmrs/innertube/LyricsSources.kt`
  - `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/LyricsModel.kt` & `LyricsSourcesPage.kt`
- **Spesifikasi Perubahan:**
  - Tambahkan sakelar/guard `proxyEnabled: Boolean = false` (aktif hanya jika `LYRICS_PROXY_KEY` non-kosong dan ditujukan untuk proxy sendiri).
  - Saat `proxyEnabled == false`: lewati panggilan `proxy.fetch(q)` sepenuhnya dan langsung luncurkan `lrclib(...)`, `unison(...)`, `youtube(...)`, dan `netease(...)` secara paralel tanpa jeda `streamWaitMs = 2500` ms.
  - Jadikan NetEase Cloud Music aktif secara default (tetap bisa dimatikan user di Settings › Lirik › Sumber Lirik) agar ketersediaan lirik word-synced/line-synced tetap luas meski tanpa proxy privat.
  - Sembunyikan entri provider yang eksklusif berasal dari proxy privat (Better Lyrics proxy, BiniLyrics, QQ Music, KuGou proxy) dari daftar urutan sumber jika proxy nonaktif agar UI bersih.
- **Kriteria Terima:**
  - Unit test di `:innertube:test` membuktikan nol HTTP request ke `lyrics.aerimusic.app` saat `access == null`.
  - Waktu tunggu `lrclib` turun menjadi 0 ms (tanpa jeda 2.500 ms).

#### FR-1.4 Kontrol Auto-Updater (`BuildConfig.UPDATE_REPO`)
- **Target Berkas:**
  - `app/build.gradle.kts` (tambah `buildConfigField("String", "UPDATE_REPO", ...)` dari property/env `AYANA_UPDATE_REPO`, default `""`)
  - `innertube/src/main/kotlin/io/github/grapedjuice/ytmrs/innertube/update/UpdateCheck.kt`
  - `player/src/main/kotlin/io/github/grapedjuice/ytmrs/player/Updates.kt` & `UpdateJob.kt`
  - `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/settings/UpdatesGroup.kt`
- **Spesifikasi Perubahan:**
  - Jika `UPDATE_REPO` kosong: `UpdateJob` tidak dijadwalkan saat boot maupun startup, `updates.check()` langsung no-op aman, dan halaman Settings › Pembaruan menampilkan informasi versi Ayana saat ini dengan status pembaruan dikelola manual.
  - Jika suatu saat diisi repo pribadi (misal `NawfalFaiz30/ayana`), mekanisme cek rilis GitHub otomatis berjalan menargetkan repo tersebut dengan pola aset `ayana-<version>-<abi>.apk`.
- **Kriteria Terima:**
  - Saat `UPDATE_REPO` kosong, tidak ada request ke `api.github.com/repos/grapedjuice/aeri-mobile/releases` dan tidak ada notifikasi update palsu.

#### FR-1.5 Lokalisasi UI Bahasa Indonesia Penuh
- **Target Berkas:**
  - `app/build.gradle.kts`: ubah `localeFilters += "en"` menjadi `localeFilters += listOf("en", "in")` (juga verifikasi dukungan tag bahasa `id`/`in` pada Android 8-17).
  - Buat seluruh 34 berkas di `app/src/main/res/values-in/strings*.xml` (mencakup 1.662 `<string>` dan 56 `<plurals>`).
  - `scripts/validate_strings.py`: validator otomatis yang membandingkan `values/strings*.xml` vs `values-in/strings*.xml` (kelengkapan key, urutan dan tipe format specifier `%s`, `%d`, `%1$s`, `%1$d`, `%%`, escape `\'`, dan validitas XML).
- **Pedoman Bahasa:**
  - Bahasa Indonesia alami, ringkas, sesuai EYD V, cocok untuk label tombol/menu pendek agar tidak terpotong di layar 360-412 dp.
  - Istilah audio/teknis universal tetap memakai istilah yang familiar (Equalizer, Crossfade, AutoEq, Chromecast, DLNA, Playlist, Shuffle, Sleep Timer, Widget, Backup).
- **Kriteria Terima:**
  - `python scripts/validate_strings.py` lulus dengan 0 error dan 0 key hilang.
  - `.\gradlew.bat lintDebug` tidak melaporkan error `StringFormatInvalid` atau `MissingQuantity`.
  - Saat bahasa sistem HP disetel ke Bahasa Indonesia, antarmuka Ayana tampil dalam Bahasa Indonesia; saat bahasa sistem Inggris, kembali ke Bahasa Inggris.

#### FR-1.6 Hardening Login Google WebView (`SignInActivity.kt`)
- **Akar Masalah (Issue `#109`):** `SignInActivity.kt` hanya memeriksa `SAPISID=` pada `onPageFinished` ketika URL persis diawali `https://music.youtube.com/`, dan tidak memanggil `cookies.flush()`, sehingga redirect SPA atau domain `m.youtube.com`/`www.youtube.com` kadang gagal menutup WebView.
- **Target Berkas:** `app/src/main/kotlin/io/github/grapedjuice/ytmrs/SignInActivity.kt`
- **Spesifikasi Perubahan:**
  - Buat helper `tryCaptureYouTubeSession(cookies)` yang memanggil `cookies.flush()`, memeriksa cookie dari `https://music.youtube.com/` dan `https://www.youtube.com/`, dan mengakui sesi valid apabila memuat `SAPISID=` atau `__Secure-3PAPISID=`.
  - Panggil pengecekan tersebut pada `onPageStarted`, `onPageCommitVisible`, `doUpdateVisitedHistory`, dan `onPageFinished` setiap kali host berada di `music.youtube.com` (atau pasca login selesai).
  - Tambahkan tombol aksi **"Selesai"** di top bar `SignInActivity` (muncul saat halaman sudah memuat domain `youtube.com`) untuk memicu pengecekan cookie manual dan memberi pesan jelas jika sesi belum terbentuk.
- **Kriteria Terima:**
  - Login akun Google pada WebView langsung menutup jendela dan mengaktifkan perpustakaan akun begitu cookie sesi muncul, tanpa terjebak di tampilan web YouTube Music.

#### FR-1.7 Kerapian Pengaturan Layanan Tanpa Credential
- **Target Berkas:** `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/settings/ConnectionsPage.kt`, `DiscordPage.kt`
- **Spesifikasi:**
  - Jika `BuildConfig.DISCORD_APP_ID == 0L`, sembunyikan baris Discord RPC dari daftar Settings › Koneksi agar tidak membingungkan dan mencegah unduhan dari `files.aerimusic.app`.
  - Jika Last.fm API key kosong, biarkan ListenBrainz tampil penuh dan sembunyikan (atau tandai ringkas) opsi Last.fm.

---

### Fase 2: Upgrade Harian (`v1.1.0-ayana`)

#### FR-2.1 Lirik Offline Permanen untuk Lagu Hasil Download
- **Akar Masalah:** `Lyrics.kt` / `DiskLyricsCache` menetapkan kedaluwarsa 28 hari (`KeptLyrics.young`), sehingga lagu yang diunduh offline bisa kehilangan liriknya setelah 4 minggu tanpa internet.
- **Target Berkas:** `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/LyricsCacheFiles.kt`, `LyricsModel.kt`, `LyricsForDownloads.kt`, `player/.../DownloadFiles.kt`
- **Spesifikasi:**
  - Buat `DownloadedLyricsStore` (memakai mekanisme folder permanen seperti `OwnLyrics`, terpisah dari folder cache LRU 20 MB).
  - Saat `LyricsForDownloads` berhasil mengunduh lirik untuk lagu dengan `DownloadStatus.Done`, simpan salinannya ke `DownloadedLyricsStore` tanpa batas kedaluwarsa; hapus otomatis hanya ketika lagu tersebut dihapus dari daftar unduhan.
  - Prioritas pembacaan lirik: `OwnLyrics` (pilihan manual) -> `DownloadedLyricsStore` -> `DiskLyricsCache` -> jaringan.
  - Opsional: ketika pengaturan "Simpan unduhan sebagai file" aktif, sertakan toggle untuk ikut menuliskan berkas `.lrc` berdampingan dengan file audio.
- **Kriteria Terima:**
  - Lagu yang sudah diunduh tetap menampilkan lirik sinkron dalam mode pesawat bahkan setelah tanggal sistem dimajukan lebih dari 30 hari (terverifikasi lewat unit test `now` clock injection).

#### FR-2.2 Pemutar Musik Lokal (`MediaStore.Audio`)
- **Target Berkas Baru (Terisolasi):**
  - `player/src/main/kotlin/io/github/grapedjuice/ytmrs/player/local/LocalAudioStore.kt`
  - `player/src/main/kotlin/io/github/grapedjuice/ytmrs/player/local/LocalAudioScanner.kt`
  - `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/LocalFilesScreen.kt`
- **Titik Integrasi Minimal di Kode Existing:**
  - `app/src/main/AndroidManifest.xml`: izin `READ_MEDIA_AUDIO` (API 33+) dan `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`), diminta on-demand hanya saat pengguna membuka tab Musik Lokal.
  - `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/LibraryScreen.kt`: tambah `LibChip.LocalFiles` (`needsAccount = false`).
  - `player/src/main/kotlin/io/github/grapedjuice/ytmrs/player/AudioProvider.kt` / `PlaybackService.kt`: deteksi `track.id.startsWith("local:")` untuk langsung memutar URI `content://media/external/audio/media/<id>` lewat Media3 tanpa meminta stream ke InnerTube.
- **Spesifikasi:**
  - Memindai audio lokal (MP3, FLAC, M4A, OGG, WAV, OPUS) berdurasi >= 10 detik (menyaring nada dering/notifikasi pendek secara default, bisa diubah).
  - Menyediakan filter folder (pilih folder musik yang ingin ditampilkan / sembunyikan folder WhatsApp Audio dsb.) dan pencarian judul/artis/album lokal.
  - Mendukung lirik file `.lrc` dengan nama sama di folder yang sama (atau fallback pencarian LRCLib berdasarkan metadata judul + artis).
  - Lagu lokal bisa masuk ke queue bersama lagu YouTube Music, memakai 10-band EQ, AutoEq, crossfade, speed/pitch, sleep timer, widget, dan notifikasi media.
- **Kriteria Terima:**
  - File MP3/FLAC di memori internal Poco X7 Pro terbaca, bisa diputar penuh offline, melewati DSP equalizer, dan dapat di-seek tanpa crash.

#### FR-2.3 Double-Tap Seek pada Sampul Now Playing
- **Target Berkas:** `app/src/main/kotlin/io/github/grapedjuice/ytmrs/ui/np/NowPlayingLayer.kt`, `FullCover.kt`, `PlaybackPage.kt`
- **Spesifikasi:**
  - Ketuk dua kali area 35% kiri sampul album -> mundur `N` detik; area 35% kanan -> maju `N` detik (tengah 30% dibiarkan netral agar tidak mengganggu interaksi lain).
  - Opsi pengaturan di Settings › Pemutaran: Mati / 5 detik / 10 detik (default) / 15 detik.
  - Tampilkan indikator singkat animasi `-10 dtk` / `+10 dtk` di sisi yang diketuk; tetap menjaga gesture swipe horizontal ganti lagu dan single tap berfungsi normal tanpa jeda yang mengganggu.
- **Kriteria Terima:**
  - Double-tap kiri/kanan menggeser posisi player akurat sesuai durasi terpilih, clamping aman di `0` dan `durationMs`, tidak memicu skip lagu secara tidak sengaja.

---

### Fase 3: Kustomisasi Lanjutan Opsional (`v1.2.0-ayana`, Kerjakan Jika Dibutuhkan)

- **FR-3.1 Ekspor/Impor Preset EQ & Tema JSON Ringkas:** berbagi preset equalizer atau palet tema dalam 1 file `.json` kecil (<5 KB) terpisah dari full backup.
- **FR-3.2 Pemilih Warna Aksen Hex Bebas:** input kode warna hex / slider hue kustom di halaman Tema di luar 6 warna tetap bawaan.

---

## 6. Kebutuhan Non-Fungsional

- **Performa Lirik:** menghilangkan timeout proxy 2,5 detik sehingga lirik dari Unison/LRCLib tampil lebih cepat pada lagu yang belum di-cache.
- **Privasi dan Jaringan:**
  - 0 telemetry/analytics/crash reporting.
  - 0 panggilan keluar ke `lyrics.aerimusic.app`, `files.aerimusic.app`, atau `api.github.com/repos/grapedjuice/aeri-mobile` pada konfigurasi default Ayana.
- **Kompatibilitas dan Keamanan:**
  - Tetap lolos pemeriksaan API level `animalsnifferMain` (`minSdk 26`).
  - Tidak ada credential atau keystore di repository git.
  - Tetap memakai R8 minification dan resource shrinking pada build release.

---

## 7. Strategi Pengujian dan Kriteria Lulus Rilis (Definition of Done)

Setiap rilis Ayana wajib melewati seluruh gerbang verifikasi berikut sebelum diserahkan/dipasang:

1. **Validasi String dan Lokalisasi:**
   ```powershell
   python scripts/validate_strings.py
   ```
   Harus keluar `0` error (seluruh 34 file `values-in/strings*.xml` cocok key & format specifier terhadap `values/strings*.xml`).
2. **Unit Test dan Cek API Android 8:**
   ```powershell
   .\gradlew.bat :innertube:test :jam:test :link:test :cast:test testDebugUnitTest animalsnifferMain --no-daemon
   ```
   Harus 100% lulus, termasuk unit test baru untuk pemutusan proxy lirik, `UpdateCheck` kosong, dan (di Fase 2) `DownloadedLyricsStore` + `LocalAudioStore`.
3. **Build Release dan Verifikasi Artefak APK:**
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts/build-ayana.ps1
   ```
   Verifikasi wajib pada `rilis/ayana-<ver>-arm64-v8a.apk`:
   - `aapt2 dump badging`: `package='app.ayana.music'`, `application-label='Ayana'`, `native-code='arm64-v8a'`, `versionCode`/`versionName` sesuai.
   - `apksigner verify --verbose --print-certs`: lulus verifikasi v2+ dan memakai sertifikat release Ayana (bukan `CN=Android Debug`).
   - Checksum `.sha256` tercatat.
4. **Uji Asap di Perangkat Nyata (Poco X7 Pro):**
   - Instalasi berhasil berdampingan (atau bersih) dengan ikon dan nama "Ayana".
   - Antarmuka tampil Bahasa Indonesia penuh tanpa teks terpotong parah atau crash format.
   - Login Google berhasil menangkap sesi tanpa terjebak di WebView.
   - Pemutaran lagu, equalizer, lirik sinkron, download offline + uji mode pesawat, serta notifikasi media berjalan normal.

---

## 8. Rencana Pelaksanaan dan Hal yang Perlu Dikonfirmasi

### Urutan Kerja Fase 1 (`v1.0.0-ayana`)
1. Konfigurasi `app/build.gradle.kts`, `AndroidManifest.xml`, keystore release lokal, dan `scripts/build-ayana.ps1`.
2. Desain dan pemasangan ikon vektor adaptif Ayana + pembaruan 32 referensi merek + `AboutPage.kt` + `THIRD_PARTY_NOTICES.md`.
3. Pemutusan proxy lirik privat (`LyricsClient.kt`, `LyricsAccess.kt`, `LyricsSources.kt`) + unit test + pengaturan `BuildConfig.UPDATE_REPO`.
4. Pembuatan 34 berkas `values-in/strings*.xml` + `scripts/validate_strings.py` + `localeFilters`.
5. Hardening `SignInActivity.kt` + perapian Settings untuk layanan tanpa key.
6. Pengujian penuh (`test`, `animalsnifferMain`, `lintDebug`), build APK release tertandatangani, dan verifikasi `aapt2`/`apksigner`.

### Keputusan Final & Status Implementasi
1. **`applicationId`:** `app.ayana.music` (netral dan kompatibel untuk update lintas versi).
2. **Ikon Ayana:** karakter orisinal 100% **D3 (Twilight Note)** bergaya ilustrasi Light Novel Jepang (`docs/branding/ayana_icon_d3_master.png`), menggantikan konsep lama sepenuhnya agar bebas kemiripan karakter berhak cipta.
3. **Desain Sistem Figma (`v2.0.0`):** `https://www.figma.com/design/1Qw12iD5cK4t5s0CFjb9Eu` (4 halaman: Design System & Tokens, Mobile Portrait, Landscape & Desk Stand, Widgets & Branding).

---

### Fase 4: Rombak Total UI/UX Anime Jepang, Mode Lanskap & 7 Fitur Utama (`v2.0.0`, Selesai 31 Desember 2026)

- **3 Tema Jepang x 2 Mode (Gelap, Hitam OLED, Terang Washi/Dawn/Silver):**
  - `Yozora Hi-Fi` (default): indigo malam & ametis (`#080B18` / `#11162C` / `#B983FF`) dan mode Terang `Washi Daylight` (`#F6F3EC` / `#FFFFFF` / `#7C3AED`).
  - `Sakura Glass`: plum senja & kelopak sakura (`#120A1A` / `#F472B6`) dengan opsi aksen karakter opsional dan mode Terang `Sakura Dawn` (`#FDF6F9`).
  - `Walkman Disc`: sudut tegas Hi-Fi Jepang (`#0E1014` / `#F59E0B`), piringan CD bundar berputar di Now Playing, dan mode Terang `Walkman Silver` (`#ECEEF2`).
  - Tetap mempertahankan tampilan klasik (`Ayana`, `Material You`, `Liquid Glass`) pada baris kedua Setelan Tema.
- **Mode Horizontal (Lanskap) & Mode Meja (Desk Stand):**
  - Orientasi layar `MainActivity` dibuka (`unspecified`) dengan `configChanges` untuk transisi halus.
  - Left Navigation Rail responsif (`AyanaNavRail` + `navRailTotalWidth()` aman terhadap poni kamera) untuk Beranda, Cari, Pustaka, Setelan, dan pemilih tema cepat.
  - Split-Screen Now Playing 2 panel (kiri: sampul/CD + visualizer + seek A-B + transport + strip cepat; kanan: tab `Lirik 3-Lapis` | `Antrean`).
  - `DeskStandOverlay`: layar ambient horizontal berjam besar live, tanggal, telemetri codec, sampul Obi Strip, kartu lirik 3 lapis aktif, dan visualizer penuh dengan opsi layar tetap aktif (`KeepScreenOn`).
- **7 Fitur Baru Terintegrasi:**
  1. Lirik 3-Lapis JP/AniSong (`LyricsLayerChips`: Asli/Kanji, Romaji, Terjemahan ID).
  2. Mode Meja (Desk Stand) horizontal.
  3. Loop A-B presisi dengan penanda rentang langsung di `SeekBar` dan tombol cepat di Now Playing.
  4. Sleep Timer cepat dengan sisa waktu aktif di strip Now Playing dan fade-out.
  5. Visualizer Spektrum Audio 24-pita real-time (`AudioSpectrum` langsung dari buffer PCM `SoundAudioProcessor`, tanpa izin tambahan, dapat dimatikan di Setelan Tema).
  6. Tag Pribadi & Mix Instan (`PersonalTagStore`, menu `Tag pribadi` pada setiap lagu, tab `Tag pribadi` di Pustaka, dan strip `Mix tag pribadi` di Beranda).
  7. Widget Home Screen bergaya Obi Strip CD Jepang (`widget_card.xml` 4x2 dan `widget_strip.xml` 4x1 mengikuti tema aktif Gelap/Terang).

---

### Fase 5: Identitas Editorial Jepang, 3 Tema Sejuk & 5 Fitur Riset (`v2.1.0`, Selesai 31 Desember 2026)

- **3 Tema Sejuk Jepang Baru (Total 6 Tema Kurasi x Gelap / Hitam OLED / Terang):**
  - `Aozora Blue` (`青空`): biru langit & kobalt (`#060D1C` / `#0E1A33` / `#38BDF8`), mode Terang `Aozora Mist` (`#EFF6FC`).
  - `Shinkai Ocean` (`深海`): biru laut dalam & cyan-teal (`#041217` / `#0A2129` / `#2DD4BF`), mode Terang `Shinkai Pearl` (`#EEF8F7`).
  - `Matcha Forest` (`抹茶`): hijau zamrud & matcha Kyoto (`#07130E` / `#10231B` / `#34D399`), mode Terang `Matcha Washi` (`#F2F7F3`).
  - Disimpan juga pada halaman Figma `05 · v2.1.0 Identity Overhaul` dan `06 · v2.1.0 Cool Themes & New Features` beserta 3 koleksi variabel lokal.
- **Rombakan Identitas Editorial Khas Ayana:**
  - Beranda Baru: kartu Hero horizontal Obi-Strip (`142 dp`, strip Kanji vertikal kiri, sampul bersih bebas teks, tombol putar), Akses cepat 2 kolom kompak (sampul kiri + judul/artis kanan + pil `Acak` di tajuk), kartu Kompilasi Obi-Sleeve ber-footer bawah, dan Unified Bottom Hi-Fi Deck menyatu pada mode potret.
  - Now Playing: bingkai Obi vertikal fisik pada `CoverStage` untuk tema Obi (`Aozora`, `Shinkai`, `Matcha`, `Yozora`), halo frosted pada `Sakura`, dan piringan CD berputar pada `Walkman`.
  - Pustaka Baru: 2 kartu pintasan atas (`File lokal` & `Tag pribadi`) di atas chip filter.
  - Mode Meja Adaptif Potret: tata letak vertikal khusus saat HP dipegang tegak (jam besar 54sp, sampul Obi, kartu lirik 3 lapis, transport ringkas, visualizer 24-pita).
- **5 Fitur Tambahan Hasil Riset:**
  1. **Mixer Suara Ambien Offline (`AmbientMixer.kt` di `SoundChain`):** sintesis DSP prosedural real-time tanpa aset audio eksternal (`Mati`, `Hujan`, `Vinyl`, `Angin`) dengan slider volume latar `0-40%` di `SoundSheet` dan pil cepat Now Playing.
  2. **Penanda Waktu per Lagu (`TrackBookmarks.kt` & `AyanaBookmarksUi.kt`):** simpan penanda waktu bernama per lagu secara permanen (`track_bookmarks.json`), pin langsung pada `SeekBar`, chip lompat cepat di Now Playing, dan konversi 1-ketuk antar-penanda ke Loop A-B (`AbRepeat.setRange`).
  3. **Mode Karaoke (`KaraokeFilter.kt` di `SoundChain`):** filter Mid-Side Butterworth bandpass 250 Hz - 4 kHz tanpa alokasi memori per frame (`Halus 40%`, `Sedang 65%`, `Kuat 85%`) dengan tombol cepat di `SoundSheet`, Now Playing, dan `AyanaLyricsBar`.
  4. **Partikel Atmosfer per Tema (`AyanaParticles.kt`):** kanvas ringan bertema (gerimis Aozora, gelembung Shinkai, kunang-kunang Matcha, kelopak Sakura, bintang Yozora, debu metalik Walkman), dapat dimatikan di Setelan Tema, otomatis berhenti saat pause atau Reduce Motion aktif.
  5. **Kartu Mini-Recap PNG & Unduh Massal Tag (`MiniRecapCard.kt` & `PersonalTagsUi.kt`):** generator poster ringkasan 1080x1350 untuk rentang 7 hari / 30 hari / tahun / semua langsung dari `StatsPage` (simpan ke `Pictures/Ayana` atau bagikan via `ShareFiles`) serta tombol 1-ketuk `Unduh tag` untuk mengantrekan seluruh lagu streaming dalam satu Tag Pribadi.
- **Rilis Terverifikasi (`v2.1.0`):** `rilis/ayana-2.1.0-arm64-v8a.apk` (6,05 MB, `versionCode 20100`, `SHA-256 044511887e0647f15ad358cbac908e384e52c962f91339eef84d238085c5cabb`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`).

---

### Fase 5.1: Perbaikan Layout Now Playing, Visualizer AGC, Pita Obi Kanji & Cadangan (`v2.1.1`, Selesai 31 Desember 2026)

- **Perbaikan Tumpukan Tombol Now Playing (`NowPlayingLayer.kt` & `AyanaLandscape.kt`):**
  - Menambatkan posisi `transportTop` ke batas atas `NowPlayingQuickStrip` (bukan `ActionsInk` di bawahnya) dengan clamp aman `maxPlay`, sehingga tombol Putar/Jeda tidak lagi menimpa strip aksi cepat pada layar tinggi (Poco X7 Pro) sekaligus tetap memenuhi ruang layar kecil (`FullCoverScreenTest.onASmallPhone` lulus).
  - Mengganti 6 pil geser yang terpotong di tepi kanan (`Loop A-E`) menjadi 4 pil penuh simetris `weight(1f)` (`Suara`, `Tandai`, `Loop A-B`, `Meja`) tanpa scroll horizontal, dan menambahkan kartu pintasan `Timer tidur` langsung di dalam `SoundSheet.kt` agar tetap 1 ketuk dari `Suara`.
- **Peningkatan Visual & Audio Real-Time:**
  - **Pita Obi CD Vertikal (`CoverStage.kt`):** pita kiri `26 dp` bergradien, bayangan kertas `6 dp`, dan tipografi Kanji vertikal (`再生中` + Kanji tema `青空`/`深海`/`抹茶`/`夜空` + label `HI-FI`).
  - **Visualizer Spektrum 24-Pita (`AudioSpectrum.kt` & `NowPlayingLayer.kt`):** beralih dari subsampling strided ke 256 frame kontigu (menjaga Nyquist penuh 48 kHz), ditambah AGC adaptif + kurva log musikal + tilt treble dan tinggi bar `22 dp` agar bar bergerak dinamis pada musik pelan maupun kencang.
  - **DSP Hujan Lebih Hangat (`AmbientMixer.kt`):** menambah lapisan dasar hujan jauh 420 Hz dan amplop rintik yang lebih bulat untuk kenyamanan earphone.
- **Cadangan Data & Poles Layar Sekunder:**
  - `BackupFile.kt`: memasukkan `track_bookmarks.json` ke `BackupParts.FILES` agar Penanda Waktu ikut tercakup otomatis dalam Backup/Restore (bersama `ayana_personal_tags` yang sudah tercakup di `BackupParts.settings`).
  - `SearchScreen.kt` & `SettingsScreen.kt`: menambah kicker editorial Jepang (`検索 · JELAJAH MUSIK`) di Cari dan pil status tema interaktif (`青空 · v2.1.1`) di tajuk Setelan yang melompat langsung ke Setelan Tema.
- **Rilis Terverifikasi (`v2.1.1`):** `rilis/ayana-2.1.1-arm64-v8a.apk` (6,05 MB, `versionCode 20101`, `SHA-256 361b523021a4cec5ddcac8f8787b848905eeba751f891cf12682fe387bfac23a`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`).

---

### Fase 6: Identitas Struktural 6 Tema, Desain Editorial Menyeluruh, Preset Lirik Anime & SeekBar, Sampul Lingkaran, Hub Studio, Mode Meja & Fokus, serta Upgrade DSP (`v2.2.0`, Selesai 1 Januari 2027)

- **Identitas Struktural Nyata per Tema (`AyanaThemeCraft.kt`, Opsi 1):**
  - Setiap dari 6 tema Jepang sekarang memiliki identitas material, bingkai sampul, bilah progres bawaan, gaya visualizer 24-pita, animasi lirik bawaan, serta tombol transport tersendiri (tidak lagi sekadar ganti warna):
    - `Aozora Blue`: bingkai poster editorial, permukaan udara lapang, SeekBar gelombang (`Wave`), visualizer pita gelombang (`WaveRibbon`), animasi lirik `SpringDepth`.
    - `Shinkai Ocean`: bingkai HUD retikel presisi, angka monospace, SeekBar `SonarBars`, visualizer cermin (`MirroredSonar`), animasi lirik `FluidSweep`.
    - `Matcha Forest`: bingkai galeri Washi Kyoto bertekstur serat halus, SeekBar `SoftPill`, visualizer `OrganicDots`, animasi lirik `Fade`.
    - `Yozora Hi-Fi`: pita Obi Kanji vertikal 26 dp, dek Hi-Fi berkilau atas, SeekBar `GlowRail`, visualizer `LedVu`, animasi lirik `CinemaSpotlight`.
    - `Sakura Glass`: tersambung ke pipeline kaca buram nyata (`usesGlass = true`, `glassPane`, `GlassNavPill`, `GlassMini`, `GlassSeekBar`, latar sampul buram), halo ganda, visualizer `SoftBloom`, animasi lirik `SoftBloom`.
    - `Walkman Disc`: sasis metalik tajam, angka monospace, sampul CD bundar berputar, SeekBar `PitchRuler`, visualizer `PeakMeter`, animasi lirik `TelemetrySnap`.
  - Pratinjau mini `SmallPhone` pada `ThemePage.kt` dan widget Obi (`MusicWidget.kt`) ikut menampilkan siluet dan Kanji khas tiap tema.
- **Rombakan Desain Editorial & Konsolidasi Hub Studio:**
  - `SettingsScreen.kt`: `AyanaSettingsDashboard` bergaya pusat kontrol (banner tema aktif + status DSP `32-bit Float` + pintasan cepat `Meja & Fokus`) dan kisi 2x2 Quick Hub (`Tema`, `Equalizer`, `Lirik`, `Statistik`).
  - Permukaan kartu, sheet, dialog, pencarian, pustaka, halaman artis/koleksi, dan tombol transport Now Playing mengikuti `ayanaSurface()` dan `craftOf(style)`.
  - **Sampul Pemutar Lingkaran (`PlayerCover.Circle`):** menambahkan opsi ke-3 (`Persegi` | `Lingkaran` | `Layar penuh`) di Setelan Tema agar sampul CD berputar ala Walkman Disc dapat dipakai pada tema mana saja (otomatis terpilih saat memilih Walkman Disc).
  - **Konsolidasi Alat Now Playing (`Studio` Hub):** melepas baris 4 pil terpisah di atas tombol aksi agar Now Playing lebih lega, lalu menggabungkan `Meja & Fokus`, `Tandai`, `Loop A-B`, `Jalur Audio`, `Mixer Ambien 6-suara`, `Mode Karaoke`, dan `Timer Tidur` ke dalam 1 tombol `Studio` pada baris aksi bawah (`Actions.kt` + `SoundSheet.kt`).
- **Preset Animasi Lirik Kinetik Anime & Gaya SeekBar (`Auto` Ikuti Tema + Override Manual):**
  - Lirik (`LyricsLook.kt`, `LyricsColumn.kt`, `LyricsLine.kt`, `QuadPainter.kt`, `LyricsStage.kt`, `AudioSpectrum.kt`, `LyricsOptionsSheet.kt`, `LyricsPage.kt`): default `Ikuti tema (Otomatis)` plus 6 preset manual (`Kedalaman Pegas DoF` dengan `RenderEffect` Android 12+, `Sapuan Fluida`, `Sorot Sinema`, `Telemetri Presisi` dengan rel indikator, `Mekar Lembut`, dan `Pudar`). Karakter/suku kata membesar-mengecil dan memantul secara kinetik ala OP/ED anime sekaligus berdenyut mengikuti energi vokal & beat real-time (`AudioSpectrum.vocalEnergy`/`beatEnergy`) secara zero-allocation dan zero-recomposition (`LyricsPageTest` lulus 0 rekomposisi).
  - SeekBar (`SeekBar.kt`, `ThemePage.kt`, `AyanaTransfer.kt`): default `Ikuti tema (Otomatis)` plus 7 gaya (`Wave`, `SonarBars`, `SoftPill`, `GlowRail`, `Glass`, `PitchRuler`, `Classic`) dengan dukungan penuh pin Penanda Waktu dan rentang Loop A-B, tersimpan di preferensi dan ekspor/impor JSON tema.
- **Mode Meja -> Mode Meja & Fokus (`AyanaLandscape.kt` & `AyanaFocusMode.kt`):**
  - Layar penuh imersif (`ImmersiveSystemBars`) menghilangkan bar status yang sebelumnya tampak menumpuk, tombol tutup eksplisit, kontrol yang otomatis tersembunyi, jam & lirik terisolasi tanpa memicu ulang layout induk, serta batas lebar bar visualizer (`6-7,5 dp`) agar tidak menggembung di mode lanskap.
  - Tata letak Potret dirombak ulang dengan baris sampul kompak, panggung lirik lega `22 sp` 3-lapis, dan transport proporsional tanpa tumpang tindih.
  - Tab **Fokus** terintegrasi: timer Pomodoro (`25/5`, `50/10`, `15/3`, pelacak sesi selesai), tombol sembunyikan lirik saat belajar, dan Mixer Ambien 6-suara yang tetap bisa berbunyi mandiri lewat `StandaloneAmbientPlayer` ketika musik sedang dijeda.
- **Upgrade Audio DSP, Performa & Fitur Belajar Harian:**
  - **Jalur Audio 32-bit Float PCM (`AudioChain.kt`, `SoundAudioProcessor.kt`, `SoundChain.kt`):** mengaktifkan `setEnableFloatOutput(true)` pada `DefaultAudioSink`, dither TPDF sadar-hening untuk jalur fallback 16-bit, dan telemetri `AudioPipelineStatus` live di `SoundSheet` & `SettingsScreen`.
  - **Karaoke Maks 100% (`KaraokeFilter.kt`):** beralih ke crossover 3-pita Linkwitz-Riley orde-4 (`LR4`) selaras fase dengan pilihan `Halus 45%`, `Sedang 72%`, `Kuat 88%`, dan `Maks 100%` (`160 Hz - 7,5 kHz` + kompensasi sisi `+12%`) beserta catatan DSP jujur di `SoundSheet`.
  - **Suara Ambien Baru (`AmbientMixer.kt`):** menambah suara prosedural `Perapian` (`Fireplace`) dan `Kafe` (`Cafe`) sehingga total 6 opsi (`Mati`, `Hujan`, `Vinyl`, `Angin`, `Perapian`, `Kafe`).
  - **Optimasi Zero-Allocation Spektrum (`AudioSpectrum.kt`):** prekomputasi jendela Hann, koefisien Goertzel per sample rate, dan double-buffer emit tanpa alokasi `FloatArray` berulang di thread audio.
  - **Kontrol Belajar Bahasa di Layar Lirik (`AyanaLyricsBar.kt`):** tombol 1-ketuk `Ulangi baris` (set A-B Loop otomatis pada baris lirik aktif minimal 2,2 dtk) dan chip kecepatan cepat (`1×`, `0,85×`, `0,75×`).
- **Rilis Terverifikasi (`v2.2.0`):** `rilis/ayana-2.2.0-arm64-v8a.apk` (6,10 MB, `versionCode 20200`, `SHA-256 b7a72a7355a9a2b4d0ab7ccd0f1b25d37f6270b4af6efbe8dda8e4be545f2154`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, lulus `validate_strings.py` 1.876 string 0 error, `:player:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:lintVitalRelease`, `aapt2`, dan `apksigner`).

---

### Fase 7: Sapuan Karaoke Sinkron, Editorial Menyeluruh Beranda/Cari/Pustaka, Recap Ala Desktop & Perbaikan Audit (`v2.3.0`, Selesai 1 Januari 2027)

- **Sapuan Karaoke Sinkron & Sakelar ON/OFF (`QuadPainter.kt`, `LyricsStage.kt`, `LyricsColumn.kt`, `LyricsOptionsSheet.kt`, `LyricsPage.kt`):**
  - Melepas animasi perbesaran/denyut huruf berbasis energi spektrum yang membuat pusing serta blur DoF berlebih.
  - Mengganti ke `calmLetterPose()` (skala stabil `1.0x`) dengan sorotan redup-ke-terang kiri-ke-kanan yang sinkron per suku kata/kata (`Sapuan Karaoke`, `Karaoke Berkilau`, `Sorot Sinema`, `Rel Telemetri`, plus opsi `Apung Halus` klasik dan `Pudar` polos).
  - Menambahkan sakelar cepat 1-ketuk **`Animasi sorot karaoke` (ON/OFF)** di lembar opsi Lirik maupun **Setelan > Lirik** (terindeks di `SettingsIndex.kt`).
- **Rombakan Editorial Menyeluruh Beranda Bawah, Cari & Pustaka:**
  - **Beranda (`HomeHeading.kt`, `Components.kt`, `WideShelves.kt`, `HomeHeader.kt`):** tajuk seksi diberi batang aksen vertikal dan tombol panah pil bertema; seluruh kartu rak bawah (`Cover dan remix`, `Lagu trending`, artis, kartu video 16:9) dibingkai `ayanaSurface` mengikuti karakter 6 tema; tombol pintasan **Recap** 1-ketuk ditambahkan di tajuk Beranda, Pustaka, dan rel navigasi lanskap (`AyanaNavRail`).
  - **Cari (`SearchBrowse.kt`):** baris hasil dibingkai `ayanaSurface`, tajuk grup suasana diberi aksen kapital, dan `MoodTile` didesain ulang dengan pita warna samping ala rak kaset/CD Jepang.
  - **Pustaka (`LibraryScreen.kt`, `ListTools.kt`, `PersonalTagsUi.kt`):** tajuk editorial Kanji (`蔵書 · KOLEKSI MUSIK`) + tombol `Recap`, menghapus duplikasi chip `File lokal`/`Tag pribadi` di bawah kartu pintasan atas pada tema Ayana, membingkai `LibRow`/`LibTile`/`NewPlaylistRow`/`FindBox` dengan `ayanaSurface`, dan menghubungkan tombol hapus tag pribadi (`deleteTag`).
- **Recap & Cerita Interaktif Ala Aeri Desktop (`RecapDetails.kt`, `AyanaRecapUi.kt`, `StatsPage.kt`, `StatsWords.kt`):**
  - Perhitungan 100% lokal dari riwayat `Play` perangkat tanpa migrasi database baru: pemilih periode (`7 hari`, `30 hari`, `Tahun ini`, `Semua`), kartu Hero total waktu & narasi top artis/lagu, pemutar **Putar cerita** layar penuh 5 slide interaktif + tombol **Bagikan kartu** (`1080x1350` PNG), kolase **Album teratas** (#1 besar + 2x2 #2-#5), grafik batang interaktif **Hari demi hari** dengan sampul mini di dasar batang + tooltip ketuk, karusel **Artis teratas** berbingkai #1, tab **Lagu teratas** | **Tak pernah dilewati**, serta heatmap **Kapan kamu mendengarkan** 7x24 Senin-Minggu + tabel metrik (Jam puncak, Hari terlama, Rekor beruntun, Diputar sampai akhir %, Dilewati %, Sering dimulai dari %).
- **Perbaikan Audit Teknis Terverifikasi (P0/P1):**
  - **Bypass DSP Media3 (`AudioChain.kt`):** diverifikasi via bytecode `DefaultAudioSink.configure()` bahwa `setEnableFloatOutput(true)` melewati `audioProcessorChain` saat menerima PCM resolusi tinggi; dikembalikan ke `setEnableFloatOutput(enableFloatOutput)` dengan label jujur `DSP Float 32-bit · 16-bit PCM` agar `AmbientMixer`, `KaraokeFilter`, `Eq`, dan `AudioSpectrum` selalu aktif.
  - **Deep Link `ayana://jam` (`JamCodes.kt`):** menerima skema `"ayana"` maupun `"aeri"`.
  - **Performa & Stabilitas:** menghapus pembacaan state saat komposisi pada `AyanaParticles.kt` (+ auto-nonaktif saat mode Hemat Daya), `AyanaSpectrumBar.kt` (pre-alokasi `Path`), dan `DeskThemeCover`; mengisolasi token stop sesi + `AudioFocusRequest` + penghentian `ON_STOP` pada `StandaloneAmbientPlayer`; mengganti timer Pomodoro ke jam monotonik `SystemClock.elapsedRealtime()` + target sentuh minimal `48 dp`; menambah backup `.bak` saat `track_bookmarks.json` korup (`TrackBookmarks.kt`).
  - **Kepatuhan & Tata Kelola Repo:** `rootProject.name = "ayana"` di `settings.gradle.kts`, tautan kode sumber Ayana & proyek upstream terpisah di `AboutPage.kt`, pembaruan penuh `PRIVACY.md`, `.github/ISSUE_TEMPLATE/config.yml`, serta branch `ayana` pada `.github/workflows/{tests,advisories,release}.yml`.
- **Rilis Terverifikasi (`v2.3.0`):** `rilis/ayana-2.3.0-arm64-v8a.apk` (6,14 MB, `versionCode 20300`, `SHA-256 3f021d7dbb85bd7ce5a8fb3ff361d13344604a583bacc59df8a831916dcd50b5`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, lulus `validate_strings.py` 1.906 string & 65 plural 0 error, `:jam:test`, `:player:testDebugUnitTest` 1.051/1.051, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:lintVitalRelease`, `aapt2`, dan `apksigner`).

---

### Fase 8: Rombak Total Arsitektur UI/UX Editorial, Fokus Lanskap Bebas Scroll & Recap Potret (`v2.4.0`, Selesai 1 Januari 2027)

- **Mode Fokus Lanskap Bebas Scroll (`AyanaFocusMode.kt` & `AyanaLandscape.kt`):**
  - Merombak Mode Fokus Lanskap menjadi studio 2-kolom presisi tanpa scroll: kolom kiri (`54%`) menampung kartu Pomodoro horizontal kompak (`25/5 | 50/10 | 15/3` persegi bulat rapi, bukan lingkaran raksasa) sejajar tinggi dengan kartu Mixer Ambien 6-suara berbentuk kisi **3x2** (seluruh opsi `Mati`, `Hujan`, `Vinyl`, `Angin`, `Perapian`, `Kafe` tampil penuh tanpa terpotong horizontal) + kontrol lagu; kolom kanan (`46%`) menampilkan panggung Lirik 3 lapis penuh setinggi layar di samping kontrol. Saat lirik disembunyikan, Pomodoro dan Mixer berdiri berdampingan sama tinggi.
- **Perapian Recap Mode Potret (`AyanaRecapUi.kt` & `StatsPage.kt`):**
  - Memperbaiki teks tombol `Tampilkan semua` yang sebelumnya terlipat vertikal per huruf dengan memisahkan tab `Lagu teratas | Tak pernah dilewati` menjadi bilah tersegmentasi lebar penuh di atas dan memindahkan tombol `Tampilkan semua` ke footer lebar penuh di bawah daftar.
  - Menambahkan pemilih periode 4-kolom 1-baris (`AyanaRecapPeriodBar`), grafik batang 30-hari yang dapat digeser horizontal dengan sampul mini 22 dp utuh per batang, serta perapian lebar label hari dan baris Insights pada layar potret sempit.
- **Rombak Total UI/UX Beranda, Pencarian, Pustaka & Nav Dek (`AyanaHomeEditorial.kt`, `HomeHeader.kt`, `HomeChips.kt`, `Shelves.kt`, `OwnSections.kt`, `FollowedArtists.kt`, `TopSongs.kt`, `SearchBrowse.kt`, `SearchLanding.kt`, `SearchScreen.kt`, `AyanaLibraryQuickCards.kt`, `LibraryScreen.kt`, `NavPill.kt`):**
  - **Beranda:** menambah **Studio Command Deck** 3-slot (`再生 Lanjutkan/Acak`, `集中 Fokus`, `回顧 Recap`) di bawah header, tab mood berbingkai, serta 3 pola rak asimetris bergantian (**Bento Spotlight #01 + Daftar Bertumpuk #02-#04**, **Rak CD Obi-Case Horizontal**, dan **Kisi Rekam 2x2 Edge-to-Edge**), kapsul Artis 2-baris, dan kartu **Top Chart** terpadu.
  - **Pencarian:** menghapus total kotak gradien sampul miring ala YouTube Music, menggantinya dengan **Kartu Katalog Toko Musik Jepang** (pita warna kiri + foto bulat rapi + label `KATALOG`), kisi 2-kolom `Baru dibuka`, kapsul horizontal `Artis Anda`, poster `Chart` lanskap, dan tombol Shazam berbingkai aksen.
  - **Pustaka:** membangun **Bento Vault 3-Ubin** (`Disukai`, `Lokal`, `Tag`) dengan hitungan langsung, menyatukan `Cari di pustaka` + `Urutkan` + `Impor` + `Grid/Daftar` ke dalam satu baris kontrol ramping.
  - **Nav Dek:** menambahkan rel indikator aktif di sisi atas tab terpilih pada konsol bawah `NavPill`.
- **Rilis Terverifikasi (`v2.4.0`):** `rilis/ayana-2.4.0-arm64-v8a.apk` (6,17 MB, `versionCode 20400`, `SHA-256 7d1ebcb722eb80d2620d278d9e907d3baac40502692bb341ebe5f9a7658f5320`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, lulus `validate_strings.py` 1.914 string & 65 plural 0 error, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:lintVitalRelease`, `aapt2`, dan `apksigner`).

---

### Fase 9: Rombak Mode Meja Potret, Romaji Instan, Konsistensi Bahasa Setelan, Sheet Logo Ayana & Animasi Transisi Menyeluruh (`v2.5.0`, Selesai 1 Januari 2027)

- **Rombak Mode Meja Potret (`AyanaLandscape.kt` & `AyanaLyricsBar.kt`):**
  - Menghilangkan ruang gelap kosong besar pada Mode Meja potret dengan menyusun ulang tata letak menjadi 3 zona seimbang: jam digital `46 sp` + tanggal + pil telemetri audio ringkas (`Opus ... · DSP 32-bit`, bebas terpotong), kartu sampul utama adaptif (`112-158 dp` mengikuti tinggi layar) + judul/artis beranimasi + bilah progres tipis real-time (`DeskProgressHairline`), serta panggung lirik kontekstual 3-tahap (`ActiveThreeLayerContext`: baris sebelumnya redup + baris aktif 3-lapis beranimasi luncur vertikal + pratinjau baris berikutnya redup).
- **Perbaikan Romaji Otomatis di Mode Meja (`LyricsView.kt` & `NowPlayingLayer.kt`):**
  - Menyertakan `ui.deskStand` pada pemicu `open = ui.lyricsOpen || ui.deskStand` dan `up = awake || ui.deskStand` di `rememberSongLyrics`, sehingga membuka Mode Meja atau Fokus langsung memicu romanisasi (Romaji) dan terjemahan tanpa perlu membuka layar Lirik terlebih dahulu, termasuk saat berganti lagu di dalam Mode Meja.
- **Label Lirik & Konsistensi Bahasa Mengikuti Setelan (`AyanaLyricsBar.kt`, `LyricsModel.kt`, `LyricsPage.kt`, `AyanaThemeCraft.kt`, `SettingsScreen.kt`, `AyanaBookmarksUi.kt`, `strings_ayana.xml`):**
  - Mengganti label chip `"Terjemahan ID"` menjadi **`"Terjemahan"`** (ID) / **`"Translation"`** (EN) dan `"漢字 Kanji / Asli"` menjadi **`"Asli"`** / **`"Original"`**.
  - Menambahkan `LyricsOptions.effectiveTarget(preferredLang, systemLang)` agar bahasa terjemahan selalu mengikuti prioritas setelan pengguna (`Setelan > Lirik > Terjemahkan ke` -> `Setelan > Filter dan bahasa > Bahasa` -> locale aktif perangkat) tanpa memaksa kode bahasa tetap saat chip diketuk.
  - Mengaudit dan melokalisasi seluruh teks yang tersisa: label eyebrow 6 tema (`headerEyebrowRes`), nama suara ambien di `SettingsScreen` (`ambientLabelRes`), preset label Penanda Waktu (`Reff 1`/`Chorus 1`), label kartu `DISK %02d`, `local_files_shuffle` (`Acak`), banner cerita Recap, dan format jam/tanggal Mode Meja mengikuti `LocalConfiguration`.
- **Rombak Bagian Atas Beranda & Sheet Interaktif Logo Ayana (`HomeHeader.kt`, `AyanaBrandSheet.kt`, `AyanaHomeEditorial.kt`, `HomeHeading.kt`, `SpeedDial.kt`):**
  - Menyusun ulang header Beranda menjadi 2 baris rapi (`Ayana` + panah indikator di atas, sapaan waktu penuh seperti `Selamat siang` di bawah tanpa eyebrow Inggris yang memotong teks).
  - Menjadikan logo dan tajuk `Ayana` dapat ditekan untuk membuka **`AyanaBrandSheet`** yang menampilkan versi `v2.5.0`, tema aktif + status DSP, kisi 2x3 pintasan fitur utama (`Meja & Fokus`, `Recap`, `Tema`, `Equalizer`, `Lirik`, `Setelan`), serta ringkasan Tentang Ayana dan lisensi GPL-3.0 (`Nawfal Ulinnuha Faiz`).
  - Merombak kartu `StudioCommandTile` menjadi tata letak bento 2-baris sehingga `"Lanjutkan"` tidak lagi terpotong menjadi `"Lanjut..."`, serta menghapus panah ganda `>` di sebelah tombol `Acak` pada tajuk `Akses cepat`.
- **Animasi Transisi Mulus di Seluruh Aplikasi (`AyanaLandscape.kt`, `AyanaFocusMode.kt`, `PlayerSheet.kt`, `NowPlayingLayer.kt`, `StatsPage.kt`, `AyanaRecapUi.kt`, `SoundSheet.kt`, `HomeChips.kt`, `AyanaLibraryQuickCards.kt`, `AyanaLyricsBar.kt`):**
  - `DeskStandOverlay` kini memakai `AnimatedVisibility` (fade + scale + slide vertikal dengan spring halus, selaras dengan `deskCoverFade` pada `PlayerSheet`/`NowPlayingLayer` dan menghormati Reduce Motion), transisi terarah `AnimatedContent` antar tab `Meja <-> Fokus`, animasi mulus tampil/sembunyi lirik pada Mode Fokus potret (`expandVertically`/`shrinkVertically` + scale + fade) dan lanskap (`AnimatedContent` geser horizontal + scale + fade), animasi luncur antar baris lirik `DeskLyricCard`, serta animasi ekspansi/warna mulus pada `RecapStoryOverlay`, `TabbedTopSongsCard`, `DayByDayArtworkChart`, `WhenYouListenCard`, `SoundSheet`, `AmbientMixer`, `KaraokeControlCard`, dan chip interaktif.
- **Rilis Terverifikasi (`v2.5.0`):** `rilis/ayana-2.5.0-arm64-v8a.apk` (6,20 MB, `versionCode 20500`, `SHA-256 51652fd3fa00f53561b338658f4db14a15226c2501c4050f624b45109979fee2`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, lulus `validate_strings.py` 1.943 string & 65 plural 0 error, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:lintVitalRelease`, `aapt2`, dan `apksigner`).

---

### Fase 10: Kualitas Inti DSP, Animasi Lirik Referensi, Gabungan Upstream `c9fc974`, Pomodoro Persisten, Proteksi AMOLED & ReplayGain Lokal (`v2.6.0`, Selesai 1 Januari 2027)

- **Gabungan Bersih 4 Commit Upstream (`cf153c7 -> c9fc974`):**
  - Menarik pemilih bahasa aplikasi langsung di **Setelan > Filter dan bahasa > Bahasa aplikasi** (`#132`, dengan pemetaan BCP 47 `values-in -> id`), fitur ekspor/bagikan log diagnostik lokal maksimal 512 KB di **Setelan > Tentang** (`#126`, disensor dari alamat web, token masuk, dan nama pengguna), perbaikan jangkauan daftar akhir `Up next` pada setengah tinggi (`#113`), serta fade sampul layar penuh mulus tanpa batas garis (`#124`), lengkap dengan terjemahan Bahasa Indonesia penuh (`1.955` string, `65` plural, 0 error).
- **Animasi Lirik Referensi (`LineShaper.kt`, `LyricsPrepare.kt`, `LyricsModels.kt`, `LyricsColumn.kt`, `LyricsLine.kt`, `LineShaperTest.kt`):**
  - Mengaktifkan sapuan karaoke putih berkilau kiri-ke-kanan secara sinkron pada baris utama **sekaligus di dalam pil Romaji** (`synthesizeSweep` mendistribusikan waktu proporsional via `LyricsTranslation.spread()` ketika `line.romanWords` kosong pada romanisasi mesin).
  - Mengaktifkan halo cahaya putih lembut (`glows = true`) pada seluruh mode sapuan aktif (`FluidSweep`, `SoftBloom`, `CinemaSpotlight`, `TelemetrySnap`, `SpringDepth`) sembari tetap mati total pada mode `Fade` (sakelar animasi OFF).
  - Menambahkan fokus skala seluruh baris yang halus (`0,95 -> 1,00`) tanpa getar per huruf, mencerahkan terjemahan baris aktif secara dinamis, serta menambahkan sapuan halus hingga `4,2 dtk` untuk lirik `LyricsSync.Line` agar jeda antarbaris tetap tidur 0% CPU.
- **Perbaikan 4 Bug Nyata DSP & Visualizer + Uji Sinyal (`KaraokeFilter.kt`, `AmbientMixer.kt`, `SoundChain.kt`, `AudioSpectrum.kt`, `SoundAudioProcessor.kt`, `AyanaSpectrumBar.kt`, `KaraokeFilterTest.kt`, `AmbientMixerTest.kt`, `AudioSpectrumTest.kt`, `SoundChainTest.kt`):**
  - **`KaraokeFilter.kt`:** menambahkan kompensasi fase all-pass orde-2 pada pita `low` di `fHi`, menambahkan filter pembanding sefase `coreSide`/`wideSide` pada kanal Side (`attenuation = 0.0`) agar instrumen kiri di sekitar `230 Hz` dan `4,4 kHz` tidak bocor/berpindah ke kanan, serta menambahkan transisi dry/wet mulus bebas klik saat toggle ON/OFF.
  - **`AmbientMixer.kt`:** memisahkan akumulator fase LFO kanal kanan (`lfoPhaseR`, `cafePhaseR`) guna menghilangkan lompatan volume berkala pada Perapian (~3,1 dtk) dan Kafe (~3,7 dtk), serta menaikkan `StandaloneAmbientPlayer` ke `48 kHz` agar seragam dengan jalur utama.
  - **`SoundChain.kt`:** memisahkan state dither HP-TPDF per kanal (`FloatArray(channels)`) agar derau kuantisasi 16-bit L/R saling independen (korelasi mendekati nol).
  - **`AudioSpectrum.kt` + `SoundAudioProcessor.kt` + `AyanaSpectrumBar.kt`:** menaikkan resolusi spektrum ke **ring buffer 1024 sampel + radix-2 FFT in-place** (`~46,9 Hz/bin` pada 48 kHz, memisahkan sub-bass vs mid-bass), memindahkan tap ke **pasca-DSP**, melindungi `feed()` dengan `AtomicBoolean` try-lock non-blocking untuk crossfade dua player, menerbitkan snapshot array imutabel, dan meng-cache `Brush` di luar `Canvas`.
- **Pomodoro Persisten, Alarm Fase & Proteksi Layar AMOLED (`AyanaFocusMode.kt`, `AyanaLandscape.kt`, `AndroidManifest.xml`, `AyanaPomodoroStoreTest.kt`):**
  - Memindahkan state Pomodoro ke `AyanaPomodoroStore` (`SharedPreferences` + jam monotonik `elapsedRealtime`) sehingga hitungan mundur dan jumlah sesi selesai tidak hilang saat Mode Meja/Fokus ditutup atau aplikasi dibuka ulang.
  - Menambahkan getaran taktil ganda lembut (`VIBRATE`) + nada notifikasi pelan (mengikuti mode dering perangkat) + toast saat pergantian fase Fokus/Istirahat.
  - Menambahkan **OLED Pixel Shift** (`±3 dp` tiap 60 detik) pada Mode Meja & Fokus untuk mencegah burn-in pada layar AMOLED Poco X7 Pro.
- **Optimasi Audio, Memori, File Lokal & Compose (`YtmApp.kt`, `PlaybackService.kt`, `compose_compiler_config.conf`, `LocalReplayGain.kt`, `LocalAudioStore.kt`, `ResolvingMediaSource.kt`, `LocalReplayGainTest.kt`):**
  - Membatasi sampul notifikasi `CoverBitmapLoader` ke `512x512` (hemat ~75% RAM tiap ganti lagu) dan mengatur batas eksplisit Coil `MemoryCache` (18% RAM) + `DiskCache` (150 MB).
  - Memasang `DefaultLoadControl` khusus audio (`15-60 dtk` buffer, mulai putar `1 dtk`, `30 dtk` back-buffer untuk mundur `-10 dtk` dan ulangi baris lirik instan).
  - Menambahkan `app/compose_compiler_config.conf` untuk stabilitas model `:innertube` & `:player` agar scroll 120 Hz lebih hemat recomposition.
  - Menambahkan pembaca tag **ReplayGain & Opus R128** (`LocalReplayGain.kt` untuk FLAC/Ogg/MP3/M4A) secara asinkron agar loudness file lokal setara `-14 LUFS` YouTube Music, serta `ContentObserver` ber-debounce 2 detik di `LocalAudioStore.kt` agar file lokal baru muncul otomatis.
- **Rilis Terverifikasi Lokal (`v2.6.0`):** `rilis/ayana-2.6.0-arm64-v8a.apk` (6,26 MB / `6.560.940` byte, `versionCode 20600`, `SHA-256 4f9c65734f44a887984fd14585153bf1ddd4824e6dfc9c9e4e5810e4cfc2215e`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, lulus `validate_strings.py` 1.955 string & 65 plural 0 error, seluruh uji unit `:player` dan `:app` termasuk `KaraokeFilterTest`, `AmbientMixerTest`, `AudioSpectrumTest`, `LocalReplayGainTest`, `LineShaperTest`, `AyanaPomodoroStoreTest`, `AppLanguageTest`, `:app:lintDebug` 0 error, `:app:lintVitalRelease`, `aapt2`, dan `apksigner`).

### Fase 11: Lirik Per Suku Kata Langsung, Romaji Non-Linear & Wave Lift (`v2.6.1`, Selesai 1 Januari 2027)

- **Sumber Lirik Per Suku Kata Langsung (Tanpa Proxy Privat):**
  - `LyricsBinimum.kt`: lookup TTML langsung ke `lyrics-api.binimum.org` / `lrc.red` dengan validasi host HTTPS ketat, pencocokan judul lintas aksara / akhiran tanda hubung, serta dukungan Romaji per suku kata bawaan.
  - `LyricsKugou.kt`: decoder & parser KRC langsung (XOR + zlib) dari `krcs.kugou.com` dengan fallback pencocokan hash di `mobileservice.kugou.com`, penyaringan kredit/judul, serta penolakan timing seragam palsu.
  - `KeptLyrics.VERSION = 3` dan migrasi satu kali `directWordSourcesV1` di `LyricsModel.kt` agar cache baris/polos lama otomatis menyegarkan diri ke sumber per suku kata.
- **Sinkronisasi Romaji Non-Linear (`LyricsTranslation.kt`, `LineShaper.kt`):**
  - `warp()` memetakan kata Romaji ke kurva waktu non-linear berdasarkan timestamp asli baris utama (bobot mora Kanji/Kana/chōonpu), dan `weightedSpread()` memperhalus estimasi pada lagu LRC baris murni.
- **Animasi Angkat-Turun Halus (`WordMotion.kt`, `QuadPainter.kt`):**
  - `waveLetterPose()` mengangkat huruf yang sedang dibaca (`~0,052-0,075 em`, bertahan lembut saat vokal panjang) dan menurunkannya kembali tepat ke garis dasar `0` setelah lewat; mode `Fade` tetap diam total.
- **Stabilitas Visualizer Now Playing (`NowPlayingLayer.kt`):**
  - Slot visualizer dibuat tetap `16 dp` agar posisi judul dan tombol tidak bergeser saat berpindah sampul Kotak vs Penuh.
- **Rilis Terverifikasi Lokal (`v2.6.1`):** `rilis/ayana-2.6.1-arm64-v8a.apk` (`6,27 MB` / `6.570.652` byte, `versionCode 20601`, `SHA-256 2cf952f7b0cf6a36749a83c7427c5c5865caa21f98ef2052497a6147efda52fa`, signed keystore Ayana `CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, lulus `validate_strings.py` 1.955 string & 65 plural 0 error, `:innertube:test`, suite uji `:app:testDebugUnitTest` terkait, `:app:lintDebug` 0 error, `:app:lintVitalRelease`, `aapt2`, dan `apksigner`).
