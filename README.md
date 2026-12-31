<div align="center">
  <img src="docs/readme/ayana-icon.png" alt="Ayana app icon" width="112">
  <h1>Ayana</h1>
  <p><strong>A personal, Japanese-inspired native Android YouTube Music &amp; local audio player.</strong></p>
  <p>Built in Kotlin with Jetpack Compose, Media3, an in-process PCM DSP chain, and embedded QuickJS-ng.<br>Customized personal fork of <a href="https://github.com/grapedjuice/aeri-mobile">grapedjuice/aeri-mobile</a> under GPL-3.0.</p>

  <p>
    <a href="https://github.com/Nawfalfaiz30/ayana/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v2.2.0_(arm64--v8a)-0284c7?style=for-the-badge&logo=android&logoColor=white" alt="Download Ayana v2.2.0 APK"></a>
  </p>

  <p>
    <a href="https://github.com/Nawfalfaiz30/ayana/releases/tag/v2.2.0"><img src="https://img.shields.io/badge/release-v2.2.0-38bdf8?style=flat-square" alt="Release: v2.2.0"></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(SDK%2026--37)-1e293b?style=flat-square" alt="Platform: Android 8.0 to 17">
    <img src="https://img.shields.io/badge/ABI-arm64--v8a-1e293b?style=flat-square" alt="ABI: arm64-v8a">
    <img src="https://img.shields.io/badge/APK-~6.10%20MB-0f172a?style=flat-square" alt="APK Size: ~6.10 MB">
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

| Specification | Ayana v2.2.0 |
| --- | --- |
| Package ID | `app.ayana.music` |
| Version | `2.2.0` (`versionCode 20200`) |
| Signed Release Size | `6.10 MB` (`arm64-v8a`, R8 minified, V2 signed) |
| Android Support | Android 8.0 (`minSdk 26`) through Android 17 (`targetSdk 37`) |
| Core Stack | Kotlin 2.5, Jetpack Compose, Media3 1.11 (32-bit Float PCM), QuickJS-ng (`NDK 27.3.13750724`) |
| UI Languages | Indonesian (`values-in`) and English (`1,873` validated strings, `62` plurals) |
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

| Theme | Kanji | Dark / Accent | Light Variant | Structural Craft, SeekBar, Visualizer & Default Lyrics Motion |
| --- | --- | --- | --- | --- |
| **Aozora Blue** | `青空` | `#060D1C` / `#38BDF8` | Aozora Mist (`#EFF6FC`) | Editorial poster frame, Flowing Wave SeekBar, WaveRibbon, Spring Depth (DoF) lyrics |
| **Shinkai Ocean** | `深海` | `#041217` / `#2DD4BF` | Shinkai Pearl (`#EEF8F7`) | Telemetry HUD reticles, monospace counters, Sonar Bars SeekBar, MirroredSonar, Fluid Sweep lyrics |
| **Matcha Forest** | `抹茶` | `#07130E` / `#34D399` | Matcha Washi (`#F2F7F3`) | Kyoto Washi gallery mat & fiber grain, Washi Pill SeekBar, OrganicDots, calm Fade lyrics |
| **Yozora Hi-Fi** | `夜空` | `#080B18` / `#B983FF` | Washi Daylight (`#F6F3EC`) | 26 dp vertical Kanji Obi strip, Hi-Fi Glow Rail SeekBar, LedVu meter, Cinema Spotlight lyrics |
| **Sakura Glass** | `桜` | `#120A1A` / `#F472B6` | Sakura Dawn (`#FDF6F9`) | Real translucent frosted glass (`usesGlass`), Frosted Glass SeekBar, SoftBloom, Soft Bloom lyrics |
| **Walkman Disc** | `歩` | `#0E1014` / `#F59E0B` | Walkman Silver (`#ECEEF2`) | Hardware metallic shell, spinning CD disc cover, Pitch Ruler SeekBar, PeakMeter, Telemetry Snap lyrics |

Classic styles (**Ayana**, **Material You**, **Liquid Glass**), a custom hex accent color picker, and JSON theme/EQ export-import are also available inside **Settings > Theme**.

### Distinct Screen Architecture
- **Home:** Theme-crafted **Obi-Strip Hero** (`142 dp`) with clean artwork and signature framing per theme, compact 2-column **Speed Dial** with a header `Shuffle` pill, **Obi-Sleeve** mix cards, a personal tags mix strip, and a **Unified Bottom Hi-Fi Deck** merging the mini player directly above portrait navigation (while **Sakura Glass** floats with real translucent frosted glass pills).
- **Now Playing:** Theme-specific cover frames plus selectable **Square**, spinning **Circle** CD disc, or **Full screen** cover modes across any theme, 6-style 24-band live spectrum bar, selectable 7-style bookmark-pinned SeekBar, clean transport spacing, and an uncluttered 4-button action bar (`Lyrics`, `Up next`, unified `Studio` hub, `Output device`).
- **Library, Search & Settings:** Top quick-access cards for **Local files** and **Personal tags** in Library, Japanese editorial kicker (`検索 · JELAJAH MUSIK`) in Search, and a redesigned **Control Center** dashboard in Settings featuring live `32-bit Float` DSP telemetry, a 1-tap `Desk & Focus` launcher, and a 2x2 Quick Hub (`Theme`, `Equalizer`, `Lyrics`, `Stats`).

---

## Landscape, Desk & Focus Mode, Widgets & Recap

<p align="center">
  <img src="docs/readme/ayana-landscape.webp" alt="Ayana Landscape Split-Screen Now Playing with Navigation Rail, Fullscreen Desk and Focus Mode with Pomodoro timer and 3-layer lyrics, 4x2 Obi-Strip Home Screen Widget, and 1080x1350 Mini-Recap PNG poster export" width="100%">
</p>

- **Landscape Split-Screen & Navigation Rail:** Unlocked orientation (`unspecified`) with display-cutout-safe `AyanaNavRail` for Home, Search, Library, Settings, and quick theme switching. Now Playing expands into a 2-pane workspace with artwork, spectrum, transport, and unified Studio launcher on the left alongside **3-Layer Lyrics** and **Up Next** tabs on the right.
- **Fullscreen Desk & Focus Mode:** Launched from Now Playing's **Studio** sheet or Settings Control Center in either **Landscape** or **Portrait** orientation with immersive system bars, live clock, audio codec + `32-bit Float` telemetry, theme-matched cover art, spacious 3-layer synced lyrics, auto-hiding controls, and an integrated **Focus** tab with Pomodoro presets (`25/5`, `50/10`, `15/3`), a hide/show lyrics toggle, and standalone ambient playback when music is paused.
- **Home Screen Obi-Strip Widgets:** Theme-aware `4x2` card (`widget_card.xml`) and `4x1` compact strip (`widget_strip.xml`) widgets styled with each theme's vertical Kanji Obi badge.
- **1080x1350 Mini-Recap Poster Export:** Generate on-device listening summary posters (7 days, 30 days, year, or all time) straight from Listening Stats, ready to save to `Pictures/Ayana` or share via Android's share sheet.

---

## Audio DSP & Architecture

<p align="center">
  <img src="docs/readme/ayana-dsp.webp" alt="Ayana Media3 SoundChain in-process PCM DSP pipeline showing Multi-Source input, AmbientMixer, KaraokeFilter, 10-Band EQ, and 256-frame AudioSpectrum tap alongside direct public lyrics and unified local backup" width="100%">
</p>

All custom audio processing runs inside `:player`'s Media3 `SoundChain` (`SoundAudioProcessor`) directly on decoded PCM frames, requiring zero microphone permissions and avoiding secondary `AudioTrack` AudioFocus conflicts:

1. **`AmbientMixer` (Offline Procedural Soundscapes):** Real-time synthesized `Rain` (warm 420 Hz distant rain bed), `Vinyl` crackle, `Breeze`, `Fireplace`, and `Cafe` mixed cleanly underneath playback at `0-40%` (plus `StandaloneAmbientPlayer` for Focus Mode when music is paused) with zero bundled audio files.
2. **`KaraokeFilter` (Real-Time Vocal Reduction):** Phase-coherent 3-band Linkwitz-Riley 4th-order (LR4) Mid-Side vocal attenuator with `Soft (45%)`, `Medium (72%)`, `Strong (88%)`, and `Max (100%)` wide-band (`160 Hz - 7.5 kHz` + side compensation) presets accessible from `SoundSheet`, Now Playing, and `AyanaLyricsBar`.
3. **32-bit Float PCM & Zero-Allocation Spectrum:** Native ExoPlayer 32-bit Float PCM output with silence-aware TPDF dither on 16-bit fallback, live `AudioPipelineStatus` readout in `SoundSheet` and Settings, and precomputed Hann/Goertzel zero-allocation 24-band spectrum telemetry.
4. **`AudioSpectrum` (24-Band Live Visualizer):** Captures 256 contiguous PCM frames (`stride = 1`, preserving full 48 kHz Nyquist), runs Goertzel band energy extraction with an adaptive running AGC peak follower (`peakFollow`) and musical log scaling so quiet acoustic and loud rock tracks animate smoothly.

---

## Full Feature Set

**Ayana Additions & Customizations**
- **Direct Public Lyrics & Permanent Offline Cache:** Disconnected from `lyrics.aerimusic.app` by default; pulls from Unison, LRCLib, YouTube Music, and optional NetEase, caches downloaded song lyrics permanently, and supports optional `.lrc` sidecar export.
- **Anime-Style Kinetic & Audio-Reactive 3-Layer Lyrics (`LyricsLayerChips` & `QuadPainter`):** Toggle Original/Kanji, Romaji, and Indonesian translation layers independently, loop the current lyric line in 1 tap, cycle quick study speeds (`0.75x`, `0.85x`, `1x`), and choose between `Follow theme (Auto)` or 6 zero-recomposition motion presets (`Spring Depth DoF`, `Fluid Sweep`, `Cinema Spotlight`, `Telemetry Snap`, `Soft Bloom`, `Fade`) where active syllables scale and pulse with real-time voice and beat energy.
- **Unified Now Playing Studio Hub (`Studio & Sound`):** Consolidates `Desk & Focus Mode`, `Track Bookmarks`, `A-B Loop`, live `32-bit Float` DSP path telemetry, 6-sound `Ambient Mixer`, `Karaoke Mode` up to `Max 100%`, and `Sleep Timer` behind one clean `Studio` button in Now Playing's action row.
- **Selectable Cover Shapes & SeekBar Styles:** Pick `Square`, spinning `Circle` CD disc, or `Full screen` player covers on any theme, plus `Follow theme (Auto)` or 7 SeekBar styles (`Wave`, `Sonar Bars`, `Washi Pill`, `Glow Rail`, `Frosted Glass`, `Pitch Ruler`, `Classic`).
- **Per-Track Timestamp Bookmarks (`TrackBookmarkStore`):** Save named timestamps per song in `track_bookmarks.json`, inspect yellow pins directly on the `SeekBar`, jump with 1 tap, or convert any two bookmarks directly into an **A-B Loop** (`AbRepeat.setRange`).
- **Personal Tags & 1-Tap Batch Download (`PersonalTagStore`):** Organize tracks locally with custom tags (`ayana_personal_tags`), play instant tag mixes from Home or Library, and queue all streaming tracks under a tag for offline download in 1 tap.
- **Local Device Audio (`MediaStore.Audio`):** Browse and play offline MP3, FLAC, M4A, OGG, and WAV files stored on your phone alongside YouTube Music content.
- **Atmospheric Theme Particles (`AyanaParticlesOverlay`):** Lightweight canvas particles per theme that automatically pause when music stops or when Android Reduce Motion is enabled, with a dedicated toggle in Theme settings.
- **Unified Local Backup & Restore (`BackupFile.kt`):** Single local archive backs up settings, listening history, local playlists/likes, personal tags (`ayana_personal_tags`), and track bookmarks (`track_bookmarks.json`).
- **EQ & Theme JSON Portability:** Export and import custom EQ presets and theme configs as portable JSON files.
- **Now Playing Controls:** Double-tap left/right seek, unified `Studio` hub button with live active-tool badge, and 1-tap Sleep Timer shortcut inside `Studio & Sound`.

**Inherited Core Engine Capabilities**
- **Streaming & Feeds:** Quick picks, mixes, mood filters, charts, search, link opening (YouTube Music, YouTube, Spotify, Apple Music, Shazam, TikTok), official album audio matching, SponsorBlock skipping, and explicit filtering.
- **Offline Downloads:** Song, album, and playlist downloads in AAC or Opus, smart downloads, keep-playlist-synced downloads, and optional save-as-files export.
- **Multi-Device & Sharing:** Chromecast, DLNA, and FCast casting, Listen Together (Jam) sessions, Spotify/CSV/M3U/Apple Music XML playlist import and export, Shazam audio fingerprint song recognition, Android Auto support, Last.fm/ListenBrainz scrobbling, and Aeri Link companion support.

---

## Download & Installation

Ayana requires **Android 8.0 or later** (`minSdk 26`). Prebuilt signed releases target 64-bit ARM devices (`arm64-v8a`), which covers virtually all modern Android phones.

### Direct Download (Latest: `v2.2.0`)

| File | Size | Architecture / Purpose | Link |
| --- | --- | --- | --- |
| `ayana-2.2.0-arm64-v8a.apk` | `6.10 MB` | Android 8.0+ 64-bit ARM (recommended) | [Download APK](https://github.com/Nawfalfaiz30/ayana/releases/download/v2.2.0/ayana-2.2.0-arm64-v8a.apk) |
| `ayana-2.2.0-arm64-v8a.apk.sha256` | `92 B` | SHA-256 verification checksum | [Download Checksum](https://github.com/Nawfalfaiz30/ayana/releases/download/v2.2.0/ayana-2.2.0-arm64-v8a.apk.sha256) |
| Release Notes & History | - | Browse all versions on GitHub | [GitHub Releases](https://github.com/Nawfalfaiz30/ayana/releases) |

<details open>
<summary><b>How to Install on Android</b></summary>

1. Download **`ayana-2.2.0-arm64-v8a.apk`** using the direct link above or from the [Releases page](https://github.com/Nawfalfaiz30/ayana/releases/latest).
2. *(Optional)* Verify the file integrity against the published SHA-256 checksum:
   ```text
   b7a72a7355a9a2b4d0ab7ccd0f1b25d37f6270b4af6efbe8dda8e4be545f2154  ayana-2.2.0-arm64-v8a.apk
   ```
3. Open the downloaded `.apk` file from your browser downloads or file manager.
4. On first install, Android will prompt you to enable **Install unknown apps** for the browser or file manager you used. Enable it, then return and tap **Install**.
5. If Google Play Protect displays a standard "unrecognized developer" notice (common for independently signed open-source APKs outside the Play Store), tap **More details > Install anyway**.
6. **Upgrading from an older Ayana version:** Install the new APK directly over `v1.0.0`, `v2.0.0`, `v2.1.0`, or `v2.1.1`. Because every official Ayana release uses the same signing key, it updates **in place** while keeping your Google sign-in, downloads, personal tags, bookmarks, and theme settings intact.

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
| **Switch Themes, Cover & SeekBar** | Tap the active theme banner in **Settings** (or open **Settings > Theme**) to pick among 6 Japanese themes + Dark / OLED Black / Light, **Circle / Square / Full screen** player covers, SeekBar style (`Auto` or 7 styles), and atmospheric particles. |
| **Unified Studio & Sound Hub** | Tap the **Studio** button in Now Playing's action row to access **Desk & Focus Mode**, **Track Bookmarks**, **A-B Loop**, live `32-bit Float` audio telemetry, 6-sound **Ambient Mixer** (`Rain`/`Vinyl`/`Breeze`/`Fireplace`/`Cafe`), **Karaoke** (`45%`/`72%`/`88%`/`Max 100%`), and **Sleep Timer**. |
| **Desk & Focus Mode** | Open from **Studio** or **Settings** (works fullscreen in both Portrait and Landscape). Switch between **Desk** ambient display and **Focus** Pomodoro timer (`25/5`, `50/10`, `15/3`) with standalone ambient playback when music is paused. |
| **3-Layer Kinetic Lyrics & Study Bar** | Open **Lyrics** from Now Playing, toggle `Original`, `Romaji`, and `Translation` chips, tap **Loop line** or quick speed (`0.75x`/`0.85x`/`1x`), and choose anime-style kinetic motion presets in Lyrics Look options. |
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
| `app` | Jetpack Compose UI, 6 Japanese themes with distinct craft, editorial Home/Library/Now Playing/Settings, Landscape & Desk/Focus Mode, widgets, Indonesian/English localization |
| `player` | Media3 playback engine, `SoundChain` (`AmbientMixer`, `KaraokeFilter`, `AudioSpectrum`), EQ, `TrackBookmarkStore`, `PersonalTagStore`, downloads, `BackupFile` |
| `innertube` | YouTube Music API client, response parser, direct public lyrics sources, scrobbling |
| `solver` | Embedded QuickJS-ng stream challenge solver (JNI / C++ / NDK) |
| `cast` | Chromecast, DLNA, and FCast device playback |
| `jam` | Listen Together real-time relay client |
| `link` | Encrypted local desktop companion protocol |

---

## Changelog

<details>
<summary><b>Release History (v1.0.0 to v2.2.0)</b></summary>

- **`v2.2.0` (1 Jan 2027):** Built full structural craft identity across all 6 Japanese themes (`AyanaThemeCraft.kt`, distinct cover frames, surfaces, transport, visualizers, SeekBars, and real frosted glass pipeline for `Sakura Glass`), added selectable spinning **Circle** CD cover mode across all themes (`PlayerCover.Circle`), redesigned Settings into a Control Center dashboard with 2x2 Quick Hub, consolidated Now Playing tools into a single uncluttered **Studio** hub (`Actions` + `Studio & Sound` sheet), upgraded Lyrics animations to anime OP/ED audio-reactive kinetic typography (`Auto` + 6 zero-recomposition presets including Android 12+ DoF blur) and SeekBar styles (`Auto` + 7 styles), rebuilt Desk Stand into overlap-free fullscreen **Desk & Focus Mode** with Pomodoro timer (`25/5`, `50/10`, `15/3`), fixed lyric visibility toggle, standalone ambient playback when paused, added `Fireplace` & `Cafe` procedural soundscapes, upgraded `KaraokeFilter` to phase-coherent 3-band LR4 crossover with `Max 100%`, enabled native 32-bit Float PCM output + silence-aware TPDF dither + zero-allocation `AudioSpectrum`, and added 1-tap `Loop line` and quick study speeds (`0.75x`/`0.85x`/`1x`) in `AyanaLyricsBar`.
- **`v2.1.1` (31 Dec 2026):** Fixed Play/Pause button overlap on `NowPlayingQuickStrip` on tall screens while preserving small-phone cover budget (`FullCoverScreenTest.onASmallPhone`), replaced 6 scrollable pills with 4 balanced full-width pills (`Sound`, `Bookmark`, `A-B Loop`, `Desk`) + Sleep Timer shortcut inside `SoundSheet`, upgraded Now Playing cover Obi to 26 dp gradient with vertical Kanji typography and 6 dp paper shadow, switched `AudioSpectrum` to 256 contiguous frames with adaptive AGC, tuned warm 420 Hz `AmbientMixer` rain bed, added `track_bookmarks.json` to `BackupParts.FILES`, and polished Search and Settings headers.
- **`v2.1.0` (31 Dec 2026):** Added 3 cool-spectrum Japanese themes (`Aozora Blue`, `Shinkai Ocean`, `Matcha Forest`), Japanese editorial UI overhaul (Obi-Strip Hero, 2-column Speed Dial, Obi-Sleeve mixes, Unified Bottom Hi-Fi Deck, Library quick cards, portrait-adaptive Desk Stand), and 5 researched features (`AmbientMixer`, `TrackBookmarkStore`, `KaraokeFilter`, `AyanaParticlesOverlay`, `MiniRecapCard` PNG export + 1-tap tag batch download).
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
