<div align="center">
  <img src="docs/branding/ayana_icon_d3_master.png" alt="Ayana app icon" width="104">
  <h1>Ayana</h1>
  <p><strong>A personal, Japanese-inspired native Android YouTube Music &amp; local audio player.</strong></p>
  <p>Built with Kotlin, Jetpack Compose, Media3, and embedded QuickJS-ng. Customized fork of <a href="https://github.com/grapedjuice/aeri-mobile">grapedjuice/aeri-mobile</a> under GPL-3.0.</p>

  <p>
    <img src="https://img.shields.io/badge/version-2.1.1-38bdf8?style=flat-square" alt="Version: 2.1.1">
    <img src="https://img.shields.io/badge/platform-Android%208.0%2B-1e293b?style=flat-square" alt="Platform: Android 8.0 or later">
    <img src="https://img.shields.io/badge/ABI-arm64--v8a-1e293b?style=flat-square" alt="ABI: arm64-v8a">
    <img src="https://img.shields.io/badge/license-GPL--3.0-1e293b?style=flat-square" alt="License: GPL-3.0">
  </p>

  <p>
    <a href="#overview">Overview</a> ·
    <a href="#whats-different-in-ayana">What's Different</a> ·
    <a href="#themes--visual-identity">Themes</a> ·
    <a href="#audio-dsp--listening-tools">Audio &amp; DSP</a> ·
    <a href="#building-from-source">Build &amp; Release</a> ·
    <a href="#modules">Modules</a> ·
    <a href="#attribution--license">License</a>
  </p>
</div>

## Overview

**Ayana** (`app.ayana.music`) is a personal native Android music player forked from [Aeri Mobile](https://github.com/grapedjuice/aeri-mobile) (upstream base commit `cf153c7`) and customized by **Nawfal Ulinnuha Faiz**.

Rather than wrapping a web view, every screen is rendered natively in Jetpack Compose and powered by Media3 with an in-process PCM DSP chain. Ayana removes dependency on upstream private services, adds full Indonesian (`id-ID`) localization alongside English, introduces a cohesive Japanese editorial visual system across portrait, landscape, and desk-stand layouts, and bundles offline audio DSP and library tools built for daily listening.

| Spec | Detail |
| --- | --- |
| Package ID | `app.ayana.music` |
| Current Release | `v2.1.1` (`versionCode 20101`) |
| APK Footprint | ~6.05 MB (`arm64-v8a`, signed release build) |
| Minimum / Target SDK | Android 8.0 (`minSdk 26`) / Android 17 (`targetSdk 37`) |
| Stack | Kotlin 2.5, Jetpack Compose, Media3 1.11, QuickJS-ng (NDK 27.3.13750724) |
| Localization | Indonesian (`values-in`) and English (1,838 validated strings) |
| Telemetry / Analytics | None |

## What's Different in Ayana

### Privacy, Independence & Core Hardening
- **Zero private upstream proxy calls:** Requests to the private `lyrics.aerimusic.app` proxy are disconnected by default; Ayana fetches lyrics directly from public sources (Unison, LRCLib, YouTube Music, and NetEase when enabled).
- **Private build update control:** Self-update checks are controlled by `BuildConfig.UPDATE_REPO` and disabled by default for private local releases.
- **Google sign-in hardening:** Hardened WebView cookie capture and session handling in `SignInActivity`.
- **Full Indonesian UI:** Complete `values-in` translation across 40 resource files validated by `scripts/validate_strings.py`.

### Themes & Visual Identity
- **6 Curated Japanese Themes × 3 Brightness Modes (Dark, OLED Black, Light):**
  - **Aozora Blue (`青空`):** Sky cobalt dark (`#060D1C` / `#38BDF8`) & Aozora Mist light (`#EFF6FC`).
  - **Shinkai Ocean (`深海`):** Deep sea teal (`#041217` / `#2DD4BF`) & Shinkai Pearl light (`#EEF8F7`).
  - **Matcha Forest (`抹茶`):** Kyoto emerald matcha (`#07130E` / `#34D399`) & Matcha Washi light (`#F2F7F3`).
  - **Yozora Hi-Fi (`夜空`):** Midnight indigo & amethyst (`#080B18` / `#B983FF`) & Washi Daylight light (`#F6F3EC`).
  - **Sakura Glass (`桜`):** Twilight plum & sakura petal (`#120A1A` / `#F472B6`) & Sakura Dawn light (`#FDF6F9`).
  - **Walkman Disc (`録音`):** Sharp Hi-Fi geometry (`#0E1014` / `#F59E0B`), spinning CD disc artwork, & Walkman Silver light (`#ECEEF2`).
  - Classic styles (`Ayana`, `Material You`, `Liquid Glass`), custom hex accent picker, and JSON theme/EQ export-import remain available.
- **Distinct Home, Library & Now Playing Identity:**
  - Horizontal **Obi-Strip Hero** card (`142 dp`), 2-column compact **Speed Dial** with header shuffle pill, **Obi-Sleeve** mix cards, and a **Unified Bottom Hi-Fi Deck** in portrait mode.
  - **Vertical 26 dp Japanese CD Obi Strip** with Kanji typography (`再生中` + active theme Kanji + `HI-FI`) and paper shadow directly on Now Playing covers (`Aozora`, `Shinkai`, `Matcha`, `Yozora`).
  - Balanced **4-pill full-width Quick Strip** (`Sound`, `Bookmark`, `A-B Loop`, `Desk`) with zero clipping and a 1-tap Sleep Timer shortcut inside `SoundSheet`.
  - **Library Quick Cards** (`Local files` and `Personal tags`) plus subtle Japanese editorial accents in Search and Settings.
  - **Home Screen Widgets:** Japanese Obi-Strip 4×2 card and 4×1 strip widgets matching the active theme.

### Landscape Mode & Adaptive Desk Stand
- **Full Landscape Support:** Responsive `AyanaNavRail` (display-cutout safe) and a 2-pane **Split-Screen Now Playing** view (artwork, visualizer, transport, and quick strip on the left; 3-layer lyrics and queue tabs on the right).
- **Adaptive Desk Stand:** Dedicated ambient display supporting both landscape and portrait orientations with a live large clock, date, audio codec telemetry, Obi artwork, active 3-layer lyrics card, 24-band spectrum bar, and optional `KeepScreenOn`.

### Audio DSP & Listening Tools
- **Offline Procedural Ambient Mixer (`AmbientMixer`):** Real-time synthesized background soundscapes (`Off`, `Rain`, `Vinyl`, `Breeze`) mixed at 0-40% directly inside Media3's `SoundChain` with zero external audio assets and full AudioFocus stability.
- **Real-Time Karaoke Vocal Reduction (`KaraokeFilter`):** Allocation-free Mid-Side Butterworth bandpass filter (`250 Hz - 4 kHz`) with `Soft (40%)`, `Medium (65%)`, and `Strong (85%)` presets accessible from `SoundSheet`, Now Playing, and the lyrics bar.
- **24-Band PCM Spectrum Visualizer (`AudioSpectrum`):** Reads 256 contiguous PCM frames directly from `SoundAudioProcessor` (preserving full 48 kHz Nyquist, no microphone permission needed) with adaptive AGC peak tracking and musical log scaling.
- **Atmospheric Theme Particles (`AyanaParticlesOverlay`):** Lightweight per-theme particle layer (Aozora drizzle, Shinkai bubbles, Matcha fireflies, Sakura petals, Yozora stars, Walkman metallic dust) that pauses automatically when playback stops or Reduce Motion is enabled.
- **Timestamp Bookmarks & 1-Tap A-B Loop:** Save named timestamps per track (`track_bookmarks.json`, automatically included in Backup/Restore), see pins directly on the `SeekBar`, jump with 1 tap, or convert any two bookmarks straight into an A-B loop.
- **3-Layer Japanese Lyrics & Permanent Offline Lyrics:** Toggle Original/Kanji, Romaji, and Indonesian translation layers; cache lyrics permanently for downloaded songs with optional `.lrc` sidecar export.
- **Local Device Audio (`MediaStore.Audio`):** Browse and play offline audio files stored on the device alongside YouTube Music streams.
- **Personal Tags & Batch Tag Download:** Tag any song locally (`ayana_personal_tags`, backed up automatically), play instant tag mixes from Home or Library, and queue an entire tag for offline download in 1 tap.
- **1080×1350 Mini-Recap Poster:** Generate and save/share listening summary cards (7 days / 30 days / year / all time) directly from Listening Stats.

Inherited upstream capabilities remain intact: 10-band EQ with AutoEq headphone profiles, per-device EQ profiles, crossfade/gapless playback, skip silence, double-tap seek, SponsorBlock, song recognition, Cast (Chromecast/DLNA/FCast), Listen Together (Jam), playlist import/export, Android Auto, and full local Backup/Restore.

## Building from Source

### Prerequisites
- **JDK 21** (tested with Eclipse Adoptium JDK 21)
- **Android SDK** with Compile SDK **37** (`android-37`) and **NDK 27.3.13750724**
- **Python 3** (for `scripts/validate_strings.py`)

Point Gradle at the Android SDK via `ANDROID_HOME` or `local.properties` (`sdk.dir=...`, gitignored).

### Validation & Tests

```powershell
# Validate all string resources and format placeholders
python scripts/validate_strings.py

# Run player and app unit tests + Android Lint
.\gradlew.bat :player:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug --no-daemon
```

### Signed Local Release Build

Create a gitignored `keystore.properties` in the repository root pointing to your local release keystore (never commit keystores or passwords):

```properties
storeFile=C:\\path\\to\\ayana-release.jks
storePassword=...
keyAlias=ayana
keyPassword=...
```

Then run the release build and verification script:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/build-ayana.ps1 -Abi arm64-v8a
```

`scripts/build-ayana.ps1` compiles `assembleRelease`, runs `lintVitalRelease`, copies the signed APK to `rilis/ayana-<version>-arm64-v8a.apk`, verifies package metadata via `aapt2 dump badging`, verifies V2 signing via `apksigner verify --verbose --print-certs`, and generates the matching `.sha256` checksum file.

## Modules

| Module | Responsibility |
| --- | --- |
| `app` | Jetpack Compose UI, Ayana themes/layouts, landscape & Desk Stand, widgets, localization, Android entrypoints |
| `player` | Media3 playback engine, `SoundChain` DSP (`AmbientMixer`, `KaraokeFilter`, `AudioSpectrum`), EQ, bookmarks, tags, downloads, backup |
| `innertube` | YouTube Music API client, response parsing, direct public lyrics fetchers, scrobbling |
| `solver` | Embedded QuickJS-ng stream challenge solver (JNI/NDK) |
| `cast` | Chromecast, DLNA, and FCast playback |
| `jam` | Listen Together real-time relay client |
| `link` | Encrypted local companion connection |

Full product and architectural history is tracked in [PRD.md](PRD.md).

## Attribution & License

Ayana is a personal modified fork of [grapedjuice/aeri-mobile](https://github.com/grapedjuice/aeri-mobile) (base commit `cf153c7`).

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for the full license text and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for modification notices and all upstream/third-party attributions.

Ayana is an unofficial client and is not affiliated with or endorsed by Google, YouTube, or the original Aeri project.
