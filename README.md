<div align="center">
  <img src="docs/readme/ayana-icon.png" alt="Ayana app icon" width="112">
  <h1>Ayana</h1>
  <p><strong>A personal, Japanese-inspired native Android YouTube Music &amp; local audio player.</strong></p>
  <p>Built in Kotlin with Jetpack Compose, Media3, an in-process PCM DSP chain, and embedded QuickJS-ng.<br>Customized personal fork of <a href="https://github.com/grapedjuice/aeri-mobile">grapedjuice/aeri-mobile</a> under GPL-3.0.</p>

  <p>
    <a href="https://github.com/Nawfalfaiz30/ayana/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v2.1.1_(arm64--v8a)-0284c7?style=for-the-badge&logo=android&logoColor=white" alt="Download Ayana v2.1.1 APK"></a>
  </p>

  <p>
    <a href="https://github.com/Nawfalfaiz30/ayana/releases/tag/v2.1.1"><img src="https://img.shields.io/badge/release-v2.1.1-38bdf8?style=flat-square" alt="Release: v2.1.1"></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(SDK%2026--37)-1e293b?style=flat-square" alt="Platform: Android 8.0 to 17">
    <img src="https://img.shields.io/badge/ABI-arm64--v8a-1e293b?style=flat-square" alt="ABI: arm64-v8a">
    <img src="https://img.shields.io/badge/APK-~6.05%20MB-0f172a?style=flat-square" alt="APK Size: ~6.05 MB">
    <img src="https://img.shields.io/badge/license-GPL--3.0-1e293b?style=flat-square" alt="License: GPL-3.0">
  </p>

  <p>
    <a href="#download--installation"><strong>Download</strong></a> ·
    <a href="#why-ayana">Overview</a> ·
    <a href="#themes--visual-identity">Themes</a> ·
    <a href="#landscape-desk-stand-widgets--recap">Landscape &amp; Desk</a> ·
    <a href="#audio-dsp--architecture">Audio &amp; DSP</a> ·
    <a href="#full-feature-set">Features</a> ·
    <a href="#usage-guide">Usage</a> ·
    <a href="#building-from-source">Build</a> ·
    <a href="#changelog">Changelog</a> ·
    <a href="#attribution--license">License</a>
  </p>
</div>

<p align="center">
  <img src="docs/readme/ayana-hero.webp" alt="Ayana v2.1.1 across three screens: Aozora Blue Home with horizontal Obi-Strip hero and unified bottom deck, Now Playing with 26 dp vertical Kanji CD Obi strip and 24-band AGC visualizer, and Shinkai Ocean Sound DSP sheet with 3-layer Japanese lyrics" width="100%">
</p>

## Why Ayana

**Ayana** (`app.ayana.music`) is a customized personal Android client forked from [Aeri Mobile](https://github.com/grapedjuice/aeri-mobile) (base commit `cf153c7`) and maintained by **Nawfal Ulinnuha Faiz**.

It is not a WebView wrapper around the YouTube Music website. Every screen is drawn natively in Jetpack Compose, audio runs directly through Media3 with custom in-process PCM DSP processors, and private upstream services are cleanly decoupled. Ayana builds on Aeri's core engine with a distinct Japanese editorial identity, full Indonesian (`id-ID`) and English localization, landscape and Desk Stand layouts, procedural offline soundscapes, real-time karaoke vocal reduction, per-track timestamp bookmarks, and portable on-device backups.

| Specification | Ayana v2.1.1 |
| --- | --- |
| Package ID | `app.ayana.music` |
| Version | `2.1.1` (`versionCode 20101`) |
| Signed Release Size | `6.05 MB` (`arm64-v8a`, R8 minified, V2 signed) |
| Android Support | Android 8.0 (`minSdk 26`) through Android 17 (`targetSdk 37`) |
| Core Stack | Kotlin 2.5, Jetpack Compose, Media3 1.11, QuickJS-ng (`NDK 27.3.13750724`) |
| UI Languages | Indonesian (`values-in`) and English (`1,838` validated strings, `62` plurals) |
| Private Proxy / Telemetry | None (`lyrics.aerimusic.app` disconnected; zero analytics or crash reporting) |
| License | GNU General Public License v3.0 (`GPL-3.0`) |

## Table of Contents

- [Why Ayana](#why-ayana)
- [Download & Installation](#download--installation)
- [Themes & Visual Identity](#themes--visual-identity)
- [Landscape, Desk Stand, Widgets & Recap](#landscape-desk-stand-widgets--recap)
- [Audio DSP & Architecture](#audio-dsp--architecture)
- [Full Feature Set](#full-feature-set)
- [Usage Guide](#usage-guide)
- [Privacy & Network Connections](#privacy--network-connections)
- [Building from Source](#building-from-source)
- [Changelog](#changelog)
- [Notes](#notes)
- [Attribution & License](#attribution--license)

---

## Themes & Visual Identity

<p align="center">
  <img src="docs/readme/ayana-themes.webp" alt="Ayana v2.1.1 visual system showcasing 6 curated Japanese themes across Dark, OLED Black, and Light modes: Aozora Blue, Shinkai Ocean, Matcha Forest, Yozora Hi-Fi, Sakura Glass, and Walkman Disc" width="100%">
</p>

Ayana replaces the stock upstream layout with an editorial Japanese CD/Hi-Fi aesthetic built to stay legible across Dark, true OLED Black (`#000000`), and Light modes:

| Theme | Kanji | Dark / Accent | Light Variant | Cover & Atmospheric Signature |
| --- | --- | --- | --- | --- |
| **Aozora Blue** | `青空` | `#060D1C` / `#38BDF8` | Aozora Mist (`#EFF6FC`) | 26 dp Kanji CD Obi strip + soft rain drizzle |
| **Shinkai Ocean** | `深海` | `#041217` / `#2DD4BF` | Shinkai Pearl (`#EEF8F7`) | 26 dp Kanji CD Obi strip + deep-sea bubbles |
| **Matcha Forest** | `抹茶` | `#07130E` / `#34D399` | Matcha Washi (`#F2F7F3`) | 26 dp Kanji CD Obi strip + Kyoto fireflies |
| **Yozora Hi-Fi** | `夜空` | `#080B18` / `#B983FF` | Washi Daylight (`#F6F3EC`) | 26 dp Kanji CD Obi strip + twilight stars |
| **Sakura Glass** | `桜` | `#120A1A` / `#F472B6` | Sakura Dawn (`#FDF6F9`) | Frosted glass cover halo + drifting petals |
| **Walkman Disc** | `録音` | `#0E1014` / `#F59E0B` | Walkman Silver (`#ECEEF2`) | Spinning CD disc artwork + crisp 6 dp corners |

Classic styles (**Ayana**, **Material You**, **Liquid Glass**), a custom hex accent color picker, and JSON theme/EQ export-import are also available inside **Settings > Theme**.

### Distinct Screen Architecture
- **Home:** Horizontal **Obi-Strip Hero** (`142 dp`) with clean artwork and vertical Kanji spine, compact 2-column **Speed Dial** with a header `Shuffle` pill, **Obi-Sleeve** mix cards, a personal tags mix strip, and a **Unified Bottom Hi-Fi Deck** merging the mini player directly above portrait navigation.
- **Now Playing:** 26 dp physical vertical Kanji CD Obi strip (`再生中` + active theme Kanji + `HI-FI`) with a 6 dp paper shadow over the cover, lively 22 dp 24-band spectrum bar, bookmark-pinned SeekBar, clear transport spacing, and a balanced 4-pill full-width quick strip (`Sound`, `Bookmark`, `A-B Loop`, `Desk`) with zero right-edge clipping.
- **Library, Search & Settings:** Top quick-access cards for **Local files** and **Personal tags** in Library, Japanese editorial kicker (`検索 · JELAJAH MUSIK`) in Search, and a tappable active-theme status pill (`青空 · v2.1.1`) in the Settings header.

---

## Landscape, Desk Stand, Widgets & Recap

<p align="center">
  <img src="docs/readme/ayana-landscape.webp" alt="Ayana Landscape Split-Screen Now Playing with Navigation Rail, Adaptive Desk Stand Mode with live clock and 3-layer lyrics, 4x2 Obi-Strip Home Screen Widget, and 1080x1350 Mini-Recap PNG poster export" width="100%">
</p>

- **Landscape Split-Screen & Navigation Rail:** Unlocked orientation (`unspecified`) with display-cutout-safe `AyanaNavRail` for Home, Search, Library, Settings, and quick theme switching. Now Playing expands into a 2-pane workspace with artwork, spectrum, transport, and quick strip on the left alongside **3-Layer Lyrics** and **Up Next** tabs on the right.
- **Adaptive Desk Stand Mode:** One tap from Now Playing launches a distraction-free ambient desk display in either **Landscape** or **Portrait** orientation, featuring a large live clock, date, audio codec telemetry, Obi artwork, active 3-layer synced lyrics card, full-width 24-band spectrum bar, and optional `KeepScreenOn`.
- **Home Screen Obi-Strip Widgets:** Theme-aware `4x2` card (`widget_card.xml`) and `4x1` compact strip (`widget_strip.xml`) widgets styled after Japanese CD Obi sleeves.
- **1080x1350 Mini-Recap Poster Export:** Generate on-device listening summary posters (7 days, 30 days, year, or all time) straight from Listening Stats, ready to save to `Pictures/Ayana` or share via Android's share sheet.

---

## Audio DSP & Architecture

<p align="center">
  <img src="docs/readme/ayana-dsp.webp" alt="Ayana Media3 SoundChain in-process PCM DSP pipeline showing Multi-Source input, AmbientMixer, KaraokeFilter, 10-Band EQ, and 256-frame AudioSpectrum tap alongside direct public lyrics and unified local backup" width="100%">
</p>

All custom audio processing runs inside `:player`'s Media3 `SoundChain` (`SoundAudioProcessor`) directly on decoded PCM frames, requiring zero microphone permissions and avoiding secondary `AudioTrack` AudioFocus conflicts:

1. **`AmbientMixer` (Offline Procedural Soundscapes):** Real-time synthesized `Rain` (tuned with a warm 420 Hz distant rain bed and softened droplet envelopes), `Vinyl` crackle, and `Breeze` mixed cleanly underneath playback at `0-40%` with zero bundled audio files.
2. **`KaraokeFilter` (Real-Time Vocal Reduction):** Zero-allocation Mid-Side Butterworth bandpass vocal attenuation (`250 Hz - 4 kHz`) with `Soft (40%)`, `Medium (65%)`, and `Strong (85%)` presets accessible from `SoundSheet`, Now Playing, and `AyanaLyricsBar`.
3. **10-Band EQ & Audio Shaping:** Built-in presets, custom curves, AutoEq headphone profiles, separate per-device profiles (speaker, wired, each Bluetooth device), crossfeed, mono, balance, volume normalization, night mode, pitch/speed (`0.5x - 2.0x`), transpose, and reverb.
4. **`AudioSpectrum` (24-Band Live Visualizer):** Captures 256 contiguous PCM frames (`stride = 1`, preserving full 48 kHz Nyquist), runs Goertzel band energy extraction with an adaptive running AGC peak follower (`peakFollow`) and musical log scaling so quiet acoustic and loud rock tracks animate smoothly.

---

## Full Feature Set

**Ayana Additions & Customizations**
- **Direct Public Lyrics & Permanent Offline Cache:** Disconnected from `lyrics.aerimusic.app` by default; pulls from Unison, LRCLib, YouTube Music, and optional NetEase, caches downloaded song lyrics permanently, and supports optional `.lrc` sidecar export.
- **3-Layer Japanese Lyrics (`LyricsLayerChips`):** Toggle Original/Kanji, Romaji, and Indonesian translation layers independently in Lyrics view, Landscape split-screen, and Desk Stand.
- **Per-Track Timestamp Bookmarks (`TrackBookmarkStore`):** Save named timestamps per song in `track_bookmarks.json`, inspect yellow pins directly on the `SeekBar`, jump with 1 tap, or convert any two bookmarks directly into an **A-B Loop** (`AbRepeat.setRange`).
- **Personal Tags & 1-Tap Batch Download (`PersonalTagStore`):** Organize tracks locally with custom tags (`ayana_personal_tags`), play instant tag mixes from Home or Library, and queue all streaming tracks under a tag for offline download in 1 tap.
- **Local Device Audio (`MediaStore.Audio`):** Browse and play offline MP3, FLAC, M4A, OGG, and WAV files stored on your phone alongside YouTube Music content.
- **Atmospheric Theme Particles (`AyanaParticlesOverlay`):** Lightweight canvas particles per theme that automatically pause when music stops or when Android Reduce Motion is enabled, with a dedicated toggle in Theme settings.
- **Unified Local Backup & Restore (`BackupFile.kt`):** Single local archive backs up settings, listening history, local playlists/likes, personal tags (`ayana_personal_tags`), and track bookmarks (`track_bookmarks.json`).
- **EQ & Theme JSON Portability:** Export and import custom EQ presets and theme configs as portable JSON files.
- **Now Playing Controls:** Double-tap left/right seek, 4-pill quick strip, and 1-tap Sleep Timer shortcut with live remaining minutes inside `SoundSheet`.

**Inherited Core Engine Capabilities**
- **Streaming & Feeds:** Quick picks, mixes, mood filters, charts, search, link opening (YouTube Music, YouTube, Spotify, Apple Music, Shazam, TikTok), official album audio matching, SponsorBlock skipping, and explicit filtering.
- **Offline Downloads:** Song, album, and playlist downloads in AAC or Opus, smart downloads, keep-playlist-synced downloads, and optional save-as-files export.
- **Multi-Device & Sharing:** Chromecast, DLNA, and FCast casting, Listen Together (Jam) sessions, Spotify/CSV/M3U/Apple Music XML playlist import and export, Shazam audio fingerprint song recognition, Android Auto support, Last.fm/ListenBrainz scrobbling, and Aeri Link companion support.

---

## Download & Installation

Ayana requires **Android 8.0 or later** (`minSdk 26`). Prebuilt signed releases target 64-bit ARM devices (`arm64-v8a`), which covers virtually all modern Android phones.

### Direct Download (Latest: `v2.1.1`)

| File | Size | Architecture / Purpose | Link |
| --- | --- | --- | --- |
| `ayana-2.1.1-arm64-v8a.apk` | `6.05 MB` | Android 8.0+ 64-bit ARM (recommended) | [Download APK](https://github.com/Nawfalfaiz30/ayana/releases/download/v2.1.1/ayana-2.1.1-arm64-v8a.apk) |
| `ayana-2.1.1-arm64-v8a.apk.sha256` | `92 B` | SHA-256 verification checksum | [Download Checksum](https://github.com/Nawfalfaiz30/ayana/releases/download/v2.1.1/ayana-2.1.1-arm64-v8a.apk.sha256) |
| Release Notes & History | - | Browse all versions on GitHub | [GitHub Releases](https://github.com/Nawfalfaiz30/ayana/releases) |

<details open>
<summary><b>How to Install on Android</b></summary>

1. Download **`ayana-2.1.1-arm64-v8a.apk`** using the direct link above or from the [Releases page](https://github.com/Nawfalfaiz30/ayana/releases/latest).
2. *(Optional)* Verify the file integrity against the published SHA-256 checksum:
   ```text
   361b523021a4cec5ddcac8f8787b848905eeba751f891cf12682fe387bfac23a  ayana-2.1.1-arm64-v8a.apk
   ```
3. Open the downloaded `.apk` file from your browser downloads or file manager.
4. On first install, Android will prompt you to enable **Install unknown apps** for the browser or file manager you used. Enable it, then return and tap **Install**.
5. If Google Play Protect displays a standard "unrecognized developer" notice (common for independently signed open-source APKs outside the Play Store), tap **More details > Install anyway**.
6. **Upgrading from an older Ayana version:** Install the new APK directly over `v1.0.0`, `v2.0.0`, or `v2.1.0`. Because every official Ayana release uses the same signing key, it updates **in place** while keeping your Google sign-in, downloads, personal tags, bookmarks, and theme settings intact.

</details>

<details>
<summary><b>32-bit Devices, Side-by-Side Install & Signing Details</b></summary>

- **32-bit ARM (`armeabi-v7a`):** Check your phone's supported ABI with `adb shell getprop ro.product.cpu.abilist`. If you need a 32-bit APK, build it from source with `powershell -File scripts/build-ayana.ps1 -Abi armeabi-v7a`.
- **Side-by-Side with Aeri:** Ayana uses package ID `app.ayana.music`, so it installs cleanly alongside stock Aeri (`app.aerimusic.android`) without overwriting data.
- **Release Signature:** APK Signature Scheme v2 (`CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, RSA-4096).
- **Manual Updates:** Self-update polling is disabled by default (`BuildConfig.UPDATE_REPO = ""`); download new releases directly from GitHub Releases.

</details>

---

## Usage Guide

<details>
<summary><b>Quick Reference: Gestures, DSP, Bookmarks, Desk Stand & Backup</b></summary>

| Action | How to Use |
| --- | --- |
| **Switch Themes & Modes** | Tap the active theme badge (`青空 · v2.1.1`) in **Settings** (or open **Settings > Theme**) to pick among 6 Japanese themes + Dark / OLED Black / Light + Particle toggle. |
| **Ambient Mixer, Karaoke & Sleep Timer** | Tap the **Sound** pill on Now Playing's 4-pill quick strip (opens `SoundSheet`) to enable `Rain`/`Vinyl`/`Breeze` (0-40%), Karaoke vocal reduction (`40%`/`65%`/`85%`), or set the Sleep Timer. |
| **Timestamp Bookmarks & 1-Tap A-B Loop** | Tap **Bookmark** on Now Playing to save the current timestamp, tap any saved chip below the SeekBar to jump, or select two bookmarks to set an instant **A-B Loop**. |
| **Desk Stand Mode** | Tap **Desk** on Now Playing (works in both Portrait and Landscape). Tap anywhere or press Back to exit. |
| **3-Layer Japanese Lyrics** | Open **Lyrics** from Now Playing or Landscape split-screen, then toggle `Original`, `Romaji`, and `Translation` chips in the lyrics bar. |
| **Personal Tags & Batch Download** | Long-press any track > **Personal tags** to assign tags. Open **Library > Personal tags** to shuffle a tag mix or tap **Download tag** to download all streaming tracks in that tag. |
| **Local Audio Files** | Open **Library > Local files** card to play audio stored directly on the device via `MediaStore.Audio`. |
| **Export Mini-Recap Poster** | Open **Settings > History & stats** (Stats page), choose 7d / 30d / Year / All time, then save the `1080x1350` PNG card to `Pictures/Ayana` or share it. |
| **Backup Everything** | Open **Settings > Backup** to archive settings, history, local playlists, personal tags (`ayana_personal_tags`), and track bookmarks (`track_bookmarks.json`). |
| **Quick Navigation Gestures** | Swipe right on a song to play next, swipe the mini player left/right to skip tracks, double-tap left/right on Now Playing cover to seek. |

</details>

---

## Privacy & Network Connections

<details>
<summary><b>What Ayana Connects To (and What It Blocks)</b></summary>

Ayana contains **zero analytics, zero telemetry, and zero crash reporters**. Requests to `lyrics.aerimusic.app` are disconnected by default.

| Service | Purpose |
| --- | --- |
| **YouTube Music / YouTube / Google** | Browsing, search, artwork, audio streaming, and optional signed-in library/history sync via hardened WebView login. |
| **Unison, LRCLib, YouTube Music, NetEase (optional)** | Direct public lyrics fetching (word/line synced lyrics, romaji, and translations). |
| **Google Translate (when translation enabled)** | On-demand lyric translation and script romanization. |
| **SponsorBlock (when enabled)** | Non-music segment skipping using only the 4-character hash prefix. |
| **Shazam (on-demand song recognition)** | Short audio fingerprint lookup only when you manually tap Recognize. |
| **Spotify / Apple / TikTok (on-demand)** | Link resolution and optional user-initiated playlist import. |
| **Last.fm / ListenBrainz / Discord / Jam / Cast** | Strictly opt-in integrations when explicitly connected or started by the user. |

</details>

---

## Building from Source

### Prerequisites
- **JDK 21** (tested with Eclipse Adoptium JDK 21)
- **Android SDK** with Compile SDK **37** (`android-37`) and **NDK 27.3.13750724**
- **Python 3** (for `scripts/validate_strings.py`)

Configure `ANDROID_HOME` or add `sdk.dir=...` to a gitignored `local.properties` file.

### Verification & Tests

```powershell
# 1. Validate all 40 string resource files, 1,838 strings, and format placeholders
python scripts/validate_strings.py

# 2. Run player + app unit tests and Android Lint
.\gradlew.bat :player:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug --no-daemon

# 3. Verify API-level compatibility across pure Kotlin modules
.\gradlew.bat :innertube:test :jam:test :link:test :cast:test animalsnifferMain --no-daemon
```

### Signed Local Release Build

Create a gitignored `keystore.properties` in the repository root (never commit keystores or credentials):

```properties
storeFile=C:\\path\\to\\ayana-release.jks
storePassword=...
keyAlias=ayana
keyPassword=...
```

Build, sign, and verify the release APK with one command:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/build-ayana.ps1 -Abi arm64-v8a
```

`scripts/build-ayana.ps1` runs `assembleRelease` and `lintVitalRelease`, copies the signed APK to `rilis/ayana-<version>-arm64-v8a.apk`, verifies manifest metadata via `aapt2 dump badging`, verifies APK Signature Scheme v2 via `apksigner verify --verbose --print-certs`, and generates the matching `.sha256` file.

### Modules

| Module | Responsibility |
| --- | --- |
| `app` | Jetpack Compose UI, 6 Japanese themes, anti-Aeri Home/Library/Now Playing, Landscape & Desk Stand, widgets, Indonesian/English localization |
| `player` | Media3 playback engine, `SoundChain` (`AmbientMixer`, `KaraokeFilter`, `AudioSpectrum`), EQ, `TrackBookmarkStore`, `PersonalTagStore`, downloads, `BackupFile` |
| `innertube` | YouTube Music API client, response parser, direct public lyrics sources, scrobbling |
| `solver` | Embedded QuickJS-ng stream challenge solver (JNI / C++ / NDK) |
| `cast` | Chromecast, DLNA, and FCast device playback |
| `jam` | Listen Together real-time relay client |
| `link` | Encrypted local desktop companion protocol |

---

## Changelog

<details>
<summary><b>Release History (v1.0.0 to v2.1.1)</b></summary>

- **`v2.1.1` (31 Dec 2026):** Fixed Play/Pause button overlap on `NowPlayingQuickStrip` on tall screens while preserving small-phone cover budget (`FullCoverScreenTest.onASmallPhone`), replaced 6 scrollable pills with 4 balanced full-width pills (`Sound`, `Bookmark`, `A-B Loop`, `Desk`) + Sleep Timer shortcut inside `SoundSheet`, upgraded Now Playing cover Obi to 26 dp gradient with vertical Kanji typography and 6 dp paper shadow, switched `AudioSpectrum` to 256 contiguous frames with adaptive AGC, tuned warm 420 Hz `AmbientMixer` rain bed, added `track_bookmarks.json` to `BackupParts.FILES`, and polished Search and Settings headers.
- **`v2.1.0` (31 Dec 2026):** Added 3 cool-spectrum Japanese themes (`Aozora Blue`, `Shinkai Ocean`, `Matcha Forest`), anti-Aeri UI overhaul (Obi-Strip Hero, 2-column Speed Dial, Obi-Sleeve mixes, Unified Bottom Hi-Fi Deck, Library quick cards, portrait-adaptive Desk Stand), and 5 researched features (`AmbientMixer`, `TrackBookmarkStore`, `KaraokeFilter`, `AyanaParticlesOverlay`, `MiniRecapCard` PNG export + 1-tap tag batch download).
- **`v2.0.0` (31 Dec 2026):** Original D3 Twilight Note icon, initial 3 Japanese Dark/OLED/Light themes (`Yozora Hi-Fi`, `Sakura Glass`, `Walkman Disc`), full Landscape mode with `AyanaNavRail` and split-screen Now Playing, Desk Stand, 3-layer Japanese lyrics, A-B loop, Sleep Timer, 24-band visualizer, Personal Tags, and Obi-Strip widgets.
- **`v1.0.0` (31 Dec 2026):** Initial Ayana fork setup (`app.ayana.music`), private lyrics proxy disconnection, configurable `UPDATE_REPO`, full Indonesian localization (`values-in`), Google WebView sign-in hardening, permanent offline lyrics + `.lrc` export, local `MediaStore.Audio` playback, double-tap seek, custom hex accents, and EQ/theme JSON import-export.

Full specification and design records are maintained in [PRD.md](PRD.md).

</details>

---

## Notes

- **Background playback stability:** If Android aggressively kills background music, set Ayana's battery policy to **Unrestricted** in system App Info.
- **AudioFocus-safe Ambient Mixer:** `AmbientMixer` intentionally runs inside Media3's `SoundChain` while playback is active rather than spawning a separate background `AudioTrack` foreground service, ensuring clean AudioFocus handoffs and lock-screen stability.
- **Stream quality:** 256 kbps Opus/AAC streams and cross-device queue continuity require a signed-in YouTube Premium account.

## Attribution & License

Ayana is a personal modified fork of [grapedjuice/aeri-mobile](https://github.com/grapedjuice/aeri-mobile) (upstream base commit `cf153c7`), customized by **Nawfal Ulinnuha Faiz**.

This repository is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.
- Full license text: [LICENSE](LICENSE)
- Ayana modification notice and complete upstream / third-party credits: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)

Ayana is an unofficial personal client and is not affiliated with or endorsed by Google, YouTube, or the original Aeri project.
