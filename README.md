<div align="center">
  <img src="docs/readme/ayana-icon.png" alt="Ayana app icon" width="120">
  <h1>Ayana</h1>
  <p><strong>A personal, Japanese-inspired native Android YouTube Music &amp; local audio player.</strong></p>
  <p>Kotlin · Jetpack Compose · Media3 · in-process 32-bit Float PCM DSP · embedded QuickJS-ng<br>
  Maintained by <strong>Nawfal Ulinnuha Faiz</strong> under GNU GPL-3.0</p>

  <p>
    <a href="https://github.com/Nawfalfaiz30/ayana/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v2.6.2_(arm64--v8a)-0284c7?style=for-the-badge&logo=android&logoColor=white" alt="Download Ayana v2.6.2 APK"></a>
  </p>

  <p>
    <a href="https://github.com/Nawfalfaiz30/ayana/releases/tag/v2.6.2"><img src="https://img.shields.io/badge/release-v2.6.2-38bdf8?style=flat-square" alt="Release: v2.6.2"></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(SDK%2026--37)-1e293b?style=flat-square" alt="Platform: Android 8.0 to 17">
    <img src="https://img.shields.io/badge/ABI-arm64--v8a-1e293b?style=flat-square" alt="ABI: arm64-v8a">
    <img src="https://img.shields.io/badge/APK-6.58%20MB-0f172a?style=flat-square" alt="APK Size: 6.58 MB">
    <img src="https://img.shields.io/badge/i18n-ID%20%26%20EN%20(1%2C959%20strings)-1e293b?style=flat-square" alt="Languages: Indonesian and English">
    <img src="https://img.shields.io/badge/tests-3%2C777%20unit%20tests-1e293b?style=flat-square" alt="3,777 unit tests">
    <img src="https://img.shields.io/badge/license-GPL--3.0-1e293b?style=flat-square" alt="License: GPL-3.0">
  </p>

  <p>
    <a href="#download--installation"><strong>Download</strong></a> ·
    <a href="#overview--specifications">Overview</a> ·
    <a href="#why-ayana">Highlights</a> ·
    <a href="#comparison-with-other-android-music-players">Comparison</a> ·
    <a href="#themes--structural-visual-identity">Themes</a> ·
    <a href="#editorial-screens--synchronized-karaoke-lyrics">Screens &amp; Lyrics</a> ·
    <a href="#on-device-listening-recap--interactive-story">Recap &amp; Story</a> ·
    <a href="#landscape-desk--focus-mode--widgets">Desk &amp; Focus</a> ·
    <a href="#audio-dsp--system-architecture">Audio DSP</a> ·
    <a href="#complete-feature-catalog">All Features</a> ·
    <a href="#faq--troubleshooting">FAQ</a> ·
    <a href="#known-issues--limitations">Known Issues</a> ·
    <a href="#changelog">Changelog</a>
  </p>
</div>

<p align="center">
  <img src="docs/readme/ayana-hero.webp" alt="Ayana flagship screens: Aozora Blue editorial Home with Obi-Strip Hero, Speed Dial, framed lower shelves, personal tag mixes, and unified Hi-Fi deck; Walkman Disc Now Playing with spinning Circle CD cover, synchronized Karaoke Sweep line, 24-band spectrum, bookmark-pinned SeekBar, and uncluttered Studio hub; Shinkai Ocean Studio &amp; Sound sheet with 5-sound Offline Ambient Mixer, 3-Band LR4 Karaoke Mode up to Max 100%, and 3-layer Japanese lyrics" width="100%">
</p>

## Table of Contents

- [Overview & Specifications](#overview--specifications)
- [Why Ayana](#why-ayana)
- [Comparison with Other Android Music Players](#comparison-with-other-android-music-players)
- [Themes & Structural Visual Identity](#themes--structural-visual-identity)
- [Editorial Screens & Synchronized Karaoke Lyrics](#editorial-screens--synchronized-karaoke-lyrics)
- [On-Device Listening Recap & Interactive Story](#on-device-listening-recap--interactive-story)
- [Landscape, Desk & Focus Mode & Widgets](#landscape-desk--focus-mode--widgets)
- [Audio DSP & System Architecture](#audio-dsp--system-architecture)
- [Complete Feature Catalog](#complete-feature-catalog)
- [Download & Installation](#download--installation)
- [Usage Guide & Gestures](#usage-guide--gestures)
- [Permissions & Privacy](#permissions--privacy)
- [FAQ & Troubleshooting](#faq--troubleshooting)
- [Known Issues & Limitations](#known-issues--limitations)
- [Building from Source](#building-from-source)
- [Project Structure & Branches](#project-structure--branches)
- [Changelog](#changelog)
- [Contributing & Translations](#contributing--translations)
- [Attribution & License](#attribution--license)

---

## Overview & Specifications

**Ayana** (`app.ayana.music`) is a lightweight, native Android YouTube Music and local audio player crafted for daily listening, language study, and focused work — without ads, tracking, or WebView bloat.

Every screen is rendered natively in **Jetpack Compose**, audio flows directly through **Media3** with custom in-process **32-bit Float internal PCM DSP** processors, and all personal data (Recap statistics, listening heatmaps, bookmarks, personal tags, offline lyrics, and backups) stays 100% on your device.

| Specification | Ayana v2.6.2 |
| --- | --- |
| Package ID | `app.ayana.music` |
| Version | `2.6.2` (`versionCode 20602`) |
| Signed Release Size | `6.58 MB` (`arm64-v8a`, R8 minified, APK Signature Scheme v2, RSA-4096) |
| Android Support | Android 8.0 (`minSdk 26`) through Android 17 (`targetSdk 37`, compile SDK 37) |
| Core Stack | Kotlin 2.5.0, Jetpack Compose (BOM 2026.12.00), Media3 1.11.1 (`32-bit Float DSP · 16-bit PCM`), QuickJS-ng (`NDK 27.3.13750724`), OkHttp 5.5.1, Coil 3.6.3 |
| Build Tooling | Gradle 9.9.3, Android Gradle Plugin 9.5.3, JDK 21 |
| UI Languages | Full Indonesian (`values-in`) and English — `1,959` validated strings and `65` plurals across `40` resource files — plus an in-app language picker on Android 13+ |
| Test Suite | `3,777` unit tests in `388` test files across 7 Gradle modules |
| Privacy & Telemetry | Zero analytics, zero ads, zero automatic crash reporters; optional local diagnostic log export (two rotating 256 KB files, scrubbed) |
| License | GNU General Public License v3.0 (`GPL-3.0`) |

---

## Why Ayana

If you only read one section, read this one:

- **One app for streaming and your own files.** YouTube Music (InnerTube + embedded QuickJS-ng challenge solver) and `MediaStore.Audio` local `FLAC` / `MP3` / `M4A` / `OGG` / `WAV` share a single Media3 pipeline, equalizer, and DSP chain.
- **Lyrics built for language study.** Three independent layers — Original (Kanji/Kana), Romaji, and Translation — with a calm left-to-right **Karaoke Sweep**, 1-tap **Loop line**, and shadowing speeds (`0.75x` / `0.85x` / `1x`).
- **Real DSP, not a skin.** 10-band EQ, AutoEq headphone curves, per-device profiles, crossfeed, a peak limiter, a night mode, ReplayGain for local files, a 3-band LR4 vocal reducer, and a 5-sound procedural ambient mixer — all in-process at 32-bit float, and the whole chain runs on decoded PCM without ever touching the microphone.
- **A listening history you own.** A full on-device Recap dashboard, 5-slide interactive story, 7×24 heatmap, and a `1080×1350` poster export — computed locally, never uploaded.
- **Six themes that change the layout, not just the tint.** Each Japanese theme ships its own cover frame, SeekBar, visualizer, lyrics motion, and ambient particles across Dark, true OLED Black, and Light.
- **Small, honest, and offline-first.** A `6.58 MB` APK with no analytics SDK, no cloud account of its own, and a local backup archive you can move to a new phone.

---

## Comparison with Other Android Music Players

How Ayana v2.6.2 compares against mainstream and popular open-source Android music players across streaming, local audio, lyrics, DSP, study tools, and analytics (reviewed 1 January 2027):

| Capability | **Ayana v2.6.2** | **YouTube Music (Official)** | **OuterTune / InnerTune** | **Metrolist** | **Poweramp / Oto Music** |
| --- | :---: | :---: | :---: | :---: | :---: |
| **YouTube Music Streaming + Local Files in 1 App** | Yes (InnerTube + `MediaStore.Audio` FLAC/MP3/WAV) | Streaming-first (basic device files tab) | Yes (OuterTune) / Streaming only (InnerTune) | Streaming-focused | Local audio only |
| **Background Play & Ad-Free Without Subscription** | Yes + SponsorBlock skip | Requires Premium | Yes | Yes | N/A (offline) |
| **3-Layer Synchronized Karaoke Lyrics (Orig + Romaji + ID)** | Yes + calm sweep ON/OFF, Loop line, `0.75x`/`0.85x`/`1x` | Single-layer synced lyrics | Basic synced / static lyrics | Synced + translation | Local `.lrc` / tag lyrics |
| **Permanent Offline Lyrics Cache + `.lrc` Export** | Yes | No | Cache only | Cache only | Local `.lrc` read |
| **Built-In Offline Ambient Mixer (Procedural DSP)** | 5 soundscapes (Rain, Vinyl, Breeze, Fireplace, Cafe) + Off, plus paused Focus playback | No | No | No | No |
| **Real-Time Karaoke Vocal Reduction (DSP)** | 3-band LR4 crossover (`45%` / `72%` / `88%` / `Max 100%`) | No | No | No | No |
| **10-Band EQ, AutoEq, Per-Device Profiles & Dynamics** | Yes + Crossfeed, Mono/Balance, Clipping Limiter, Night mode, Pitch/Reverb | Basic 5-band system EQ | System EQ / Tempo | Tempo / Pitch | Full parametric / hi-res DSP (Poweramp) |
| **Fullscreen Desk & Focus Mode + Pomodoro Timer** | Yes (Portrait & Landscape, monotonic Pomodoro, standalone ambient) | No | No | No | No |
| **On-Device Recap, Interactive Story & 7x24 Heatmap** | Yes (7d/30d/Year/All, 5-slide story, Day-by-day artwork chart, PNG poster) | Cloud seasonal Recap only | Basic play counts | Basic stats | Basic most-played |
| **Track Timestamp Bookmarks -> 1-Tap A-B Loop** | Yes (pinned on SeekBar, included in local backup) | No | No | No | A-B loop (Poweramp) |
| **Distinct Structural Themes (Not Just Color Swaps)** | 6 Japanese themes (custom frames, SeekBars, visualizers, frosted glass) + Circle CD cover | Dark theme only | Material You colors | Material You colors | Skins / accent themes |
| **Casting, Android Auto & Social Integrations** | Chromecast, DLNA, FCast, Android Auto, Listen Together Jam, ListenBrainz, Shazam, Last.fm and Discord (build-dependent, see note) | Chromecast, Android Auto | Android Auto | Android Auto, Discord RPC, Last.fm | Chromecast, Android Auto |
| **Zero Telemetry & Compact Native APK** | Yes (`6.58 MB`) | Proprietary Google telemetry (`~60+ MB`) | Yes (`~15-25 MB`) | Yes (`~15-25 MB`) | Offline / Play Store (`~15-30 MB`) |

> **Honest Trade-Offs (Where Other Players Still Shine):**
> - **Official YouTube Music** provides Play Store automatic updates, official server-side discovery/radio algorithms, and guaranteed official DRM/account support.
> - **Poweramp** remains stronger for pure audiophile local collections that require direct hi-res USB-DAC output (`32-bit/384 kHz`), CUE sheet splitting, and full in-app ID3/Vorbis tag editing.
> - **OuterTune & Metrolist** have broader public community release channels (such as F-Droid/IzzyOnDroid), whereas Ayana is intentionally built and signed as a compact personal client.
> - **Last.fm scrobbling and Discord Rich Presence are optional and key-gated.** Both need API credentials at build time; the published personal APK ships without them, so those two screens stay hidden and Last.fm reports "not available in this build". ListenBrainz works in every build with your own token.

---

## Themes & Structural Visual Identity

<p align="center">
  <img src="docs/readme/ayana-themes.webp" alt="Ayana structural craft visual system showcasing 6 curated Japanese themes across Dark, OLED Black, and Light modes with distinct frames, signature SeekBars, 24-band visualizers, and color palettes" width="100%">
</p>

Each of Ayana's 6 Japanese themes defines its own **structural craft** across surfaces, cover frames, SeekBars, 24-band visualizers, default lyrics styles, and Power-Save-aware ambient particles, supporting **Dark**, true **OLED Black (`#000000`)**, and **Light** modes (18 curated palettes total):

| Theme | Kanji | Dark / Accent | Light Variant | Surface & Cover Craft | Default SeekBar | 24-Band Visualizer | Default Lyrics Style | Ambient Particles |
| --- | :---: | --- | --- | --- | --- | --- | --- | --- |
| **Aozora Blue** | `青空` | `#060D1C` / `#38BDF8` | Aozora Mist (`#EFF6FC`) | Editorial poster frame, airy blue surfaces | Flowing Wave | `WaveRibbon` | Karaoke Sweep | Rain drizzle |
| **Shinkai Ocean** | `深海` | `#041217` / `#2DD4BF` | Shinkai Pearl (`#EEF8F7`) | Telemetry HUD reticles, monospace counters | Sonar Bars | `MirroredSonar` | Karaoke Sweep | Deep-sea bubbles |
| **Matcha Forest** | `抹茶` | `#07130E` / `#34D399` | Matcha Washi (`#F2F7F3`) | Kyoto Washi gallery mat & subtle paper grain | Washi Pill | `OrganicDots` | Karaoke Sweep | Forest fireflies |
| **Yozora Hi-Fi** | `夜空` | `#080B18` / `#B983FF` | Washi Daylight (`#F6F3EC`) | 26 dp vertical Kanji Obi strip, Hi-Fi deck sheen | Hi-Fi Glow Rail | `LedVu` | Cinema Spotlight | Midnight stars |
| **Sakura Glass** | `桜` | `#120A1A` / `#F472B6` | Sakura Dawn (`#FDF6F9`) | Real translucent frosted glass (`usesGlass`), floating nav pills | Frosted Glass | `SoftBloom` | Karaoke Glow | Floating petals |
| **Walkman Disc** | `歩` | `#0E1014` / `#F59E0B` | Walkman Silver (`#ECEEF2`) | Brushed metallic shell, spinning CD disc cover, mono counters | Pitch Ruler | `PeakMeter` | Telemetry Rail | Metallic dust |

**Full Visual Customization Inside Settings > Theme:**
- **Selectable Player Cover Modes:** Pick **Square**, spinning **Circle** CD disc, or **Full screen** covers on *any* theme.
- **SeekBar Style Override:** Follow active theme (`Auto`) or lock any of the 7 styles (`Wave`, `Sonar Bars`, `Washi Pill`, `Glow Rail`, `Frosted Glass`, `Pitch Ruler`, `Classic`), all supporting yellow bookmark pins and A-B Loop markers.
- **Additional Built-In Styles & Portability:** Classic **Ayana**, **Material You** (dynamic wallpaper colors), **Liquid Glass**, custom **Hex Accent Color Picker**, adjustable corner radii and font scaling, and **JSON Theme & EQ Export/Import**.
- **Battery-Conscious Motion:** Zero-recomposition canvas particles automatically pause when playback stops, when Android **Reduce Motion** is enabled, or when Android **Power Saver** is active.

---

## Editorial Screens & Synchronized Karaoke Lyrics

<p align="center">
  <img src="docs/readme/ayana-screens.webp" alt="Ayana redesigned editorial screens showing Search with Japanese record-store spine MoodTiles, Library with deduplicated Local Files and Personal Tags quick cards, Settings Control Center with 2x2 Quick Hub and live DSP telemetry, and Synchronized 3-Layer Karaoke Sweep Lyrics with 1-tap ON/OFF switch" width="100%">
</p>

### Distinct Screen Architecture

- **Home (Asymmetric Editorial Magazine & Studio Deck):** Opens with a 3-slot **Studio Command Deck** (`再生 Resume/Shuffle`, `集中 Focus`, `回顧 Recap`) above indexed mood tabs, horizontal **Obi-Strip Hero**, compact 2-column **Speed Dial**, **Personal Tag Mixes**, and **3 alternating asymmetric shelf layouts** (**Bento Spotlight + Stacked Ranked Queue**, **Japanese CD Obi-Case Horizontal Rack**, and **Edge-to-Edge 2x2 Record Grid**), plus 2-row **Artist Studio Capsules**, a unified **Top Chart** panel, and a **Unified Bottom Hi-Fi Deck** with top active rail indicators.
- **Now Playing:** Theme-specific cover frames plus selectable **Circle CD**, **Square**, or **Full screen** covers, zero-recomposition 24-band live AGC spectrum bar, bookmark-pinned SeekBar, balanced transport spacing, and an uncluttered 4-button action bar (`Lyrics`, `Up next`, unified **`Studio`** hub with active-tool count badge, `Output device`).
- **Search (`検索 · JELAJAH MUSIK`):** Studio command search bar with accent-framed **Shazam** recognition button, compact 2-column **Recently Opened** history grid, horizontal **Artist Capsules**, landscape **Editorial Chart** cards, and **Japanese Record-Store Catalog Index Cards** (left colored catalog spine + crisp circular artwork ring, completely replacing generic tilted-cover boxes).
- **Library (`蔵書 · COLLECTION`):** Editorial Kanji header with 1-tap **Recap** button, **3-Tile Bento Vault Grid** (`Liked`, `Local`, `Tags`) with live counters, deduplicated category tabs, a unified **single-row Search + Sort + Import + Grid/List toolbar**, and framed `ayanaSurface` rows and tiles with custom tag deletion.
- **Settings Control Center:** Active theme banner displaying live **`32-bit Float DSP · 16-bit PCM`** audio telemetry and a 1-tap **`Desk & Focus`** launcher, paired with a **2x2 Quick Hub** (`Theme`, `Equalizer`, `Lyrics`, `Recap & Stats`) and full indexed Settings Search across every preference.

### Synchronized 3-Layer Karaoke Sweep Lyrics & Language Study Bar

- **Calm Dim-to-Bright Karaoke Highlighting:** Letters stay steady (`1.0x`, no dizzy scaling or excessive blur) while brightening smoothly from left to right in exact sync with sung syllables.
- **1-Tap ON/OFF Toggle:** Turn **Karaoke highlight animation** ON or OFF straight from the Lyrics Options sheet or **Settings > Lyrics** (OFF switches cleanly to calm plain line fade).
- **Auto + 6 Calm Styles:** Follow your theme (`Auto`) or choose `Karaoke Sweep`, `Karaoke Glow`, `Cinema Spotlight`, `Telemetry Rail`, `Gentle Float (Classic)`, or `Fade`.
- **Independent 3-Layer Study View:** Toggle **Original / Kanji**, **Romaji / Romanization**, and **Indonesian / Target Translation** independently, loop the active lyric line in 1 tap (**Loop line**), and switch quick study speeds (`0.75x`, `0.85x`, `1x`).
- **Direct Public Lyrics & Offline Permanence:** Pulls syllable- and word-synced lyrics directly from BiniLyrics (`lrc.red` TTML), KuGou KRC, Unison, NetEase, LRCLib, and YouTube Music with permanent offline caching for downloaded songs and optional `.lrc` sidecar export.

---

## On-Device Listening Recap & Interactive Story

<p align="center">
  <img src="docs/readme/ayana-recap.webp" alt="Ayana on-device desktop-grade Listening Recap showing 30-day Hero summary, Top Albums 5-tile collage, interactive Day-by-Day artwork bar chart, tabbed Top Songs and Never Skipped lists, 7x24 Monday-Sunday listening heatmap with Insights breakdown, and 5-slide Interactive Story player" width="100%">
</p>

Accessible in **1 tap** from Home, Library, the Landscape Navigation Rail, or Settings, Ayana's Recap is calculated **100% locally** from your device's listening log with zero cloud uploads:

- **Flexible Time Ranges:** Switch instantly between **7 days**, **30 days** (default), **This year**, and **All time**.
- **Hero Summary & Narrative:** Large listening duration counter, personalized narrative naming your #1 artist and most-replayed song, daily average, active days count (`music on X of Y days`), total plays, and unique songs.
- **5-Slide Interactive Story (`Play the story`):** Fullscreen auto-advancing story cards (Total Time, Top Artist, Top Song, Listening Rhythm, Final Summary) with tap left/right navigation and instant poster sharing.
- **1080x1350 Poster Export (`Share card`):** Generates a crisp theme-matched summary poster ready to save directly to `Pictures/Ayana` or share via Android's share sheet.
- **Top Albums 5-Tile Collage:** Featured #1 album card paired with a 2x2 grid for #2 through #5.
- **Interactive Day-by-Day Artwork Chart:** Vertical activity bars anchored with the dominant album cover of each day; tap any bar to inspect its exact duration and top artist.
- **Top Artists Carousel & Tabbed Top 10 Songs:** Featured #1 artist portrait plus a two-tab Top 10 list switching between **Top songs** and **Never skipped** tracks.
- **7x24 Mon-Sun Heatmap & Insights Breakdown:** Visualizes every hour across Monday-Sunday alongside **Peak hours** (circular 3-hour window), **Biggest day**, **Longest streak**, **Played to the end %**, **Skipped %**, and **Mostly started from %** (Playlists, Search, Album, Radio, Queue).

---

## Landscape, Desk & Focus Mode & Widgets

<p align="center">
  <img src="docs/readme/ayana-landscape.webp" alt="Ayana Landscape split-screen Now Playing with cutout-safe Navigation Rail, Fullscreen Desk and Focus Mode with Monotonic Pomodoro Timer and Standalone Ambient Audio, 4x2 Obi-Strip Home Screen Widget, and overlap-free Portrait Desk Mode" width="100%">
</p>

- **Landscape Split-Screen & Navigation Rail:** Unlocked orientation (`unspecified`) with display-cutout-safe `AyanaNavRail` (`Home`, `Search`, `Library`, `Recap`, `Settings`, and instant theme switcher). Now Playing opens as a 2-pane studio with cover art, 24-band visualizer, transport, and `Studio` launcher on the left next to live **3-Layer Lyrics** and **Up Next** on the right.
- **Fullscreen Desk & Focus Mode (Portrait & Landscape):** Launch from Now Playing's **Studio** sheet or Settings Control Center. Features immersive system bars, live clock, codec/bitrate readout, auto-hiding controls, overlap-free Portrait & Landscape layouts, and a 1-tap **Hide/Show lyrics** toggle.
- **Integrated Focus Tab & Zero-Scroll Landscape Studio:** In Landscape, Focus Mode locks into a **zero-scroll 2-column studio** placing a compact horizontal **Monotonic Pomodoro Timer** (`25/5`, `50/10`, `15/3` backed by `SystemClock.elapsedRealtime()`) and an unclipped **3x2 5-Sound Ambient Mixer + Mini Track Bar** on the left beside a **full-height 3-Layer Synced Lyrics pane** on the right (expanding into equal-height side-by-side Pomodoro & Mixer panels when lyrics are hidden). Standalone ambient audio (`Rain`, `Vinyl`, `Breeze`, `Fireplace`, `Cafe`) plays cleanly when music is paused and releases on AudioFocus loss or `ON_STOP`.
- **Home Screen Widgets (4):** Theme-aware `4x2` Player card (`widget_card.xml`) and `4x1` Player strip (`widget_strip.xml`) with each theme's vertical Kanji Obi badge, plus two added in v2.6.2: a `2x2` **Cover** widget (cover art only, Play in the corner, `widget_cover.xml`) and a `4x1` **Controls** widget (Like, Previous, Play, Next, `widget_controls.xml`). All four follow the cover colors, the Ayana theme, or Material You.
- **Quick Settings Tiles (2):** A **Play** tile that lights while music plays (tap to pause or resume the last queue) and a **Recognize** tile that opens Shazam-style recognition straight from the shade.
- **Launcher Shortcuts (4):** Long-press the app icon for **Search**, **Liked**, **Shuffle**, and **Downloads** — see [Known Issues](#known-issues--limitations) for a packaging caveat in v2.6.2.

---

## Audio DSP & System Architecture

<p align="center">
  <img src="docs/readme/ayana-dsp.webp" alt="Ayana in-process Media3 SoundChain PCM audio pipeline showing Multi-Source input, AmbientMixer, 3-band LR4 KaraokeFilter, 10-band EQ and Dynamics with 32-bit Float internal precision and TPDF dither, and zero-allocation 24-band AudioSpectrum tap" width="100%">
</p>

Every custom audio stage runs in-process inside `:player`'s Media3 `SoundChain` (`SoundAudioProcessor`) directly on decoded PCM frames, without ever opening the microphone and without multi-`AudioTrack` conflicts:

1. **32-bit Float Internal DSP & Clean 16-bit PCM Output:** All internal DSP math runs at 32-bit floating-point precision followed by silence-aware, per-channel TPDF dither to 16-bit PCM, preserving Media3 `DefaultAudioSink`'s `audioProcessorChain` so EQ, Karaoke, Ambient Mixer, and Spectrum are never bypassed on high-resolution streams. Live pipeline telemetry is visible in **Studio & Sound** and **Settings**.
2. **`AmbientMixer` (5 Offline Procedural Soundscapes):** Real-time synthesized `Rain` (warm 420 Hz distant rain bed), `Vinyl` crackle, `Breeze`, `Fireplace`, and `Cafe` mixed cleanly underneath playback (`0-40%`) with zero bundled audio files, plus `StandaloneAmbientPlayer` for Focus Mode when music is paused.
3. **`KaraokeFilter` (Real-Time Vocal Reduction):** Phase-coherent 3-band Linkwitz-Riley 4th-order (`LR4`) Mid-Side crossover with `Soft (45%)`, `Medium (72%)`, `Strong (88%)`, and `Max (100%)` (+12% side compensation) presets and zero heap allocations per audio frame.
4. **Full EQ, Stereo & Dynamics Suite:** 10-band graphic EQ (`31.25 Hz` – `16 kHz`, ±12 dB, 10 presets), **AutoEq** headphone correction database, **Per-Device Output Profiles** (separate curves remembered per Bluetooth/wired/speaker device), **Clipping Limiter** (look-ahead peak limiter at `-1 dB`), **Crossfeed**, **Mono & L/R Balance**, **Night mode** (less bass, loud parts tamed), **Loudness Normalization** with **ReplayGain & Opus R128** for local files, **Speed / Key Transpose / Reverb**, and **Per-Song Sound Memory**.
5. **`AudioSpectrum` (Zero-Allocation 24-Band Visualizer):** Runs a 1024-point in-place radix-2 FFT on a post-DSP tap with precomputed Hann window and twiddle tables, adaptive AGC peak tracking, and immutable snapshots emitted about every `32 ms` — so 60 fps visualizer draws never trigger Compose recomposition.

---

## Complete Feature Catalog

**Ayana Additions & Daily Ergonomics**
- **Unified Now Playing Studio Hub:** Consolidates `Desk & Focus Mode`, `Track Bookmarks`, `A-B Loop`, live DSP telemetry, the 5-sound `Ambient Mixer`, `Karaoke Mode` up to `Max 100%`, and `Sleep Timer` behind one clean `Studio` button.
- **Per-Track Timestamp Bookmarks (`TrackBookmarkStore`):** Save named timestamps per song in `track_bookmarks.json` (protected with automatic `.bak` corruption recovery), view yellow pins directly on the SeekBar, jump in 1 tap, or turn any two bookmarks into an **A-B Loop** (`AbRepeat.setRange`).
- **Personal Tags & 1-Tap Batch Download (`PersonalTagStore`):** Organize both streaming and local songs under custom local tags, launch instant tag mixes from Home or Library, delete/clear custom tags anytime, and download all streaming tracks under a tag in 1 tap.
- **Local Device Audio (`MediaStore.Audio`):** Browse and play offline `FLAC`, `MP3`, `M4A`, `OGG`, and `WAV` files alongside YouTube Music inside the same Media3/EQ/DSP pipeline.
- **Unified Local Backup & Restore (`BackupFile.kt`):** One local archive preserves settings, listening history (Recap), local playlists/likes, personal tags (`ayana_personal_tags`), and track bookmarks (`track_bookmarks.json`), with undo-restore protection and optional weekly auto-backup.
- **Double-Tap Cover Seek & Custom Gestures:** Double-tap left/right on Now Playing cover to seek, swipe right on any track to play next, swipe the mini player to skip tracks.
- **Hardened Google WebView Sign-In:** Improved login reliability for YouTube Music account sync alongside clean anonymous/signed-out usage.

**Streaming, Offline, Multi-Device & Integrations**
- **Streaming & Discovery:** Quick picks, mixes, mood & genre browsing, charts, search, official album audio matching, **SponsorBlock** non-music segment skipping, skip silence, gapless playback, configurable crossfade, smart shuffle, explicit/video/shorts filters, and followed artist release alerts.
- **Offline Downloads:** Song, album, and playlist downloads in AAC or Opus, smart downloads based on listening history, keep-playlist-synced downloads, and optional export-as-audio-files to device storage.
- **Account Features:** Upload your own `MP3` / `M4A` / `FLAC` / `OGG` / `WMA` files to your YouTube Music library, read and post comments on songs and their music videos, and browse podcasts when **Show podcasts** is enabled.
- **Casting & Multi-Device:** **Chromecast**, **DLNA**, and **FCast** casting, **Listen Together (Jam)** sessions supporting both `ayana://jam` and `aeri://jam` deep links and `aerimusic.app/jam` share links, **Android Auto** (media library browsing and voice "Play X"), and **Aeri Link** — an encrypted local desktop companion (ChaCha20-Poly1305 over a 3072-bit RFC 5054 group).
- **Discovery & Social:** On-demand **Shazam** audio fingerprint recognition, link opening for YouTube Music/YouTube/Spotify/Apple Music/TikTok/Shazam, playlist **import** from Spotify, Apple Music XML, CSV, or M3U plus **export** as M3U or CSV, **ListenBrainz** scrobbling, and strictly opt-in **Last.fm** and **Discord Rich Presence** (build-dependent, see [Known Issues](#known-issues--limitations)).
- **Custom Audio Sources:** Add your own audio source endpoints in **Settings > Sources**; addresses are stored encrypted with a key from the Android Keystore.

---

## Download & Installation

Ayana requires **Android 8.0 or later** (`minSdk 26`). Prebuilt signed releases target 64-bit ARM (`arm64-v8a`), which covers virtually all modern Android phones.

### Direct Download (Latest: `v2.6.2`)

| File | Size | Architecture / Purpose | Link |
| --- | --- | --- | --- |
| `ayana-2.6.2-arm64-v8a.apk` | `6.58 MB` | Android 8.0+ 64-bit ARM (recommended) | [Download APK](https://github.com/Nawfalfaiz30/ayana/releases/download/v2.6.2/ayana-2.6.2-arm64-v8a.apk) |
| `ayana-2.6.2-arm64-v8a.apk.sha256` | `93 B` | SHA-256 verification checksum | [Download Checksum](https://github.com/Nawfalfaiz30/ayana/releases/download/v2.6.2/ayana-2.6.2-arm64-v8a.apk.sha256) |
| All Releases | - | Browse complete version history on GitHub | [GitHub Releases](https://github.com/Nawfalfaiz30/ayana/releases) |

<details open>
<summary><b>How to Install or Upgrade on Android</b></summary>

1. Download **`ayana-2.6.2-arm64-v8a.apk`** using the direct link above or from the [Releases page](https://github.com/Nawfalfaiz30/ayana/releases/latest).
2. *(Optional)* Verify file integrity against the published SHA-256 checksum:
   ```text
   139c86941aec49881b82773d91777e0b050b9720592324188bdeb743ce5ae5bc  ayana-2.6.2-arm64-v8a.apk
   ```
3. Open the `.apk` file from your browser downloads or file manager.
4. On first install, allow **Install unknown apps** for the browser or file manager, then tap **Install**.
5. If Google Play Protect shows an "unrecognized developer" notice (standard for independently signed open-source APKs outside the Play Store), tap **More details > Install anyway**.
6. **Upgrading in place:** Install directly over any earlier Ayana release (`v1.0.0` through `v2.6.1`). Because every release uses the same RSA-4096 signing key, your sign-in, downloads, Recap history, personal tags, bookmarks, and theme settings remain intact.

</details>

<details>
<summary><b>32-bit ARM, Side-by-Side Install & Signing Details</b></summary>

- **32-bit ARM (`armeabi-v7a`):** Check your device ABI with `adb shell getprop ro.product.cpu.abilist`. Build a 32-bit APK locally via `powershell -File scripts/build-ayana.ps1 -Abi armeabi-v7a`. No prebuilt 32-bit APK is published.
- **Side-by-Side Install:** Package ID `app.ayana.music` installs independently alongside any other music player without overwriting data.
- **Release Certificate:** APK Signature Scheme v2 (`CN=Ayana, O=Nawfal Ulinnuha Faiz, C=ID`, RSA-4096).
- **Automatic Updates:** Since v2.6.2 the update check is on and reads only Ayana's own releases (`BuildConfig.UPDATE_REPO = "Nawfalfaiz30/ayana"`, public GitHub API); it never contacts the upstream Aeri repository. Set `ayanaUpdateRepo` empty in `gradle.properties` to build without it.

</details>

---

## Usage Guide & Gestures

<details>
<summary><b>Quick Reference: Gestures, Studio Hub, Karaoke Lyrics, Recap & Backup</b></summary>

| Action | How to Use |
| --- | --- |
| **Switch Themes, Cover Shape & SeekBar** | Tap the active theme banner in **Settings** (or **Settings > Theme**) to switch among 6 Japanese themes + Dark / OLED Black / Light, **Circle / Square / Full screen** player covers, SeekBar style (`Auto` or 7 styles), and atmospheric particles. |
| **Open Unified Studio & Sound Hub** | Tap **Studio** on Now Playing's bottom action row for **Desk & Focus Mode**, **Track Bookmarks**, **A-B Loop**, live DSP telemetry, 5-sound **Ambient Mixer**, **Karaoke** (`45%`/`72%`/`88%`/`Max 100%`), and **Sleep Timer**. |
| **Desk & Focus Mode** | Open from **Studio** or **Settings** in Portrait or Landscape. Switch between **Desk** display and **Focus** Pomodoro (`25/5`, `50/10`, `15/3`), toggle **Hide/Show lyrics**, and run standalone ambient sounds while music is paused. |
| **3-Layer Karaoke Lyrics & Study Bar** | Open **Lyrics** from Now Playing, toggle `Original`, `Romaji`, and `Translation` chips, tap **Loop line** or quick speed (`0.75x`/`0.85x`/`1x`), and toggle **Karaoke highlight animation** ON/OFF or switch sweep presets in Lyrics Options / **Settings > Lyrics**. |
| **Open Recap & Interactive Story** | Tap **Recap** from Home header, Library header, Landscape Navigation Rail, or **Settings > History & stats**. Switch `7d` / `30d` / `Year` / `All time`, tap **Play the story** for the 5-slide player, or **Share card** to save a `1080x1350` PNG poster to `Pictures/Ayana`. |
| **Personal Tags & Batch Download** | Long-press any song > **Personal tags** to assign or delete tags. Open **Library > Personal tags** to play a tag mix, remove tags, or tap **Download tag** to download all streaming songs in that tag. |
| **Local Audio Files** | Open **Library > Local files** quick card to browse and play offline MP3, FLAC, M4A, OGG, and WAV files stored on your phone. |
| **Backup & Restore Everything** | Open **Settings > Backup** to export or restore settings, listening history, local playlists, personal tags (`ayana_personal_tags`), and track bookmarks (`track_bookmarks.json`). |
| **Quick Playback Gestures** | Swipe right on a song to play next, swipe the mini player left/right to skip tracks, double-tap left/right on Now Playing cover to seek. |
| **Sleep Timer** | From the **Studio** hub: `5`, `15`, `30`, or `60` minutes, **End of song**, optional finish-the-song and 20-second fade-out. |
| **Open a Link** | Share a YouTube Music, YouTube, Spotify, Apple Music, TikTok, or Shazam link to Ayana, or paste a Jam link/code into the Jam sheet. |

</details>

---

## Permissions & Privacy

Ayana contains **zero analytics, zero telemetry, zero ads, and zero crash reporters**. Complete details, including every network destination, are documented in [PRIVACY.md](PRIVACY.md).

| Permission | Why it is asked for |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Streaming, lyrics, artwork, and optional update checks. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_DATA_SYNC` | Background playback and downloads with a standard media notification. |
| `POST_NOTIFICATIONS` | Playback and download notifications (Android 13+). |
| `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` | Keep playback alive; re-arm the daily release check and weekly backup. Nothing starts at boot. |
| `READ_MEDIA_AUDIO`, `READ_EXTERNAL_STORAGE` (≤ Android 12) | Read local audio files when you open **Local files**. |
| `RECORD_AUDIO` | Only while you tap **Recognize**; audio is fingerprinted on-device and never saved. |
| `VIBRATE` | Gentle pulse when a Pomodoro phase ends. |
| `CHANGE_WIFI_MULTICAST_STATE`, `ACCESS_LOCAL_NETWORK` | Find Cast/DLNA/FCast receivers and the Aeri Link desktop companion on your network. |
| `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | Install Ayana's own GitHub updates when you tap **Update now**. |

<details>
<summary><b>Direct Network Connections (and What Stays Disconnected)</b></summary>

Upstream private proxies (`lyrics.aerimusic.app` and upstream auto-updaters) are disconnected by default. Every connection goes directly from your device to the service you use:

| Service | Purpose |
| --- | --- |
| **YouTube Music / YouTube / Google** | Browsing, search, artwork, audio streaming, and optional signed-in library sync via hardened WebView login. |
| **BiniLyrics (`lrc.red`), KuGou KRC, Unison, LRCLib, YouTube Music, NetEase** | Direct public lyrics fetching (syllable/word/line synced lyrics, romaji, and translations; no upstream private proxy). |
| **Google Translate (when translation enabled)** | On-demand lyric translation and script romanization. |
| **SponsorBlock (when enabled)** | Non-music segment skipping using only a 4-character hash prefix. |
| **Shazam (on-demand song recognition)** | Short audio fingerprint lookup only when you manually tap Recognize. |
| **Spotify / Apple / TikTok (on-demand)** | Link resolution and optional user-initiated playlist import. |
| **GitHub (public API)** | AutoEq headphone curves when you pick one, and Ayana's own release check. |
| **ListenBrainz / Last.fm / Discord / Jam / Cast** | Strictly opt-in integrations when explicitly connected or started by the user. |

</details>

---

## FAQ & Troubleshooting

<details>
<summary><b>Common Questions: Battery Policy, Karaoke DSP, Lyrics Sync & Sign-In</b></summary>

- **Playback stops in the background on Xiaomi / Poco (HyperOS / MIUI) or aggressive OEM ROMs:**
  Open Android **App Info > Battery** for Ayana and set it to **Unrestricted** (and disable battery optimization / enable Autostart if shown).
- **Why can faint vocals still be heard on some songs even at Karaoke `Max 100%`?**
  Real-time Karaoke uses phase-coherent 3-band Mid-Side cancellation (`L - R`), which removes center-panned vocals cleanly with zero latency. Wide stereo vocal reverb, backing harmonies panned left/right, or double-tracked choruses remain partially audible because they sit in the stereo Side channel; this is a physical property of stereo mixes rather than a bug.
- **Lyrics feel slightly early or late on a specific song or Bluetooth headset:**
  Use the per-song timing offset inside Lyrics Options or adjust **Settings > Lyrics > Global timing offset** for Bluetooth latency compensation.
- **Does `AmbientMixer` interfere with calls, navigation prompts, or lock-screen controls?**
  No. During music playback it mixes directly inside Media3's single `SoundAudioProcessor` stream. During paused Focus Mode, `StandaloneAmbientPlayer` requests proper Android `AudioFocus` and stops automatically when leaving the screen (`ON_STOP`).
- **How do I move all my Ayana data (Recap history, bookmarks, tags, theme) to a new phone?**
  Open **Settings > Backup > Save backup** to create one portable archive, then restore it on the new phone. You can also export/import standalone Theme and EQ presets as JSON.
- **Do I need a Google account to use Ayana?**
  No. Browsing, streaming, local files, lyrics, DSP, Desk & Focus Mode, Personal Tags, Bookmarks, and Recap all work signed out. Sign in only if you want your YouTube Music library sync or YouTube Premium 256 kbps streams.
- **Why is there no Last.fm or Discord screen in the APK I downloaded?**
  Both need API credentials at build time. The published personal APK is compiled without them, so those screens are hidden. ListenBrainz needs no build key and works everywhere.
- **Where is the log I should attach to a bug report?**
  **Settings > About > Save logs** writes a scrubbed text file (two rotating 256 KB files). Web addresses, tokens, and song names are stripped before it is written, but give it a quick read before posting.

</details>

---

## Known Issues & Limitations

- **Launcher shortcuts are mis-targeted in v2.6.2.** `res/xml/shortcuts.xml` still declares the upstream package `app.aerimusic.android`, so long-pressing the Ayana icon and picking Search / Liked / Shuffle / Downloads will not launch Ayana. Use the in-app navigation instead until this is fixed.
- **Last.fm and Discord Rich Presence are absent from the published APK.** They require `YTM_LASTFM_API_KEY` / `YTM_LASTFM_API_SECRET` and `DISCORD_APP_ID` at build time. The build succeeds without them and simply hides both features.
- **No prebuilt 32-bit APK.** Releases are `arm64-v8a` only; `armeabi-v7a` must be built locally.
- **Lyrics are only as good as the public sources.** Some songs have no synced lyrics anywhere; **Settings > Lyrics > Sources** lets you reorder, disable, or add sources.
- **Karaoke cannot remove wide stereo vocals.** See the FAQ entry above — this is a property of stereo mixes.
- **GitHub Actions is disabled on this fork.** The workflows in `.github/workflows` (`tests.yml`, `release.yml`, `advisories.yml`, `pr-labels.yml`) are kept up to date, but releases are currently built and signed locally with `scripts/build-ayana.ps1`.

---

## Building from Source

### Prerequisites

- **JDK 21** (tested with Eclipse Adoptium JDK 21)
- **Android SDK** with Compile SDK **37** (`android-37`) and **NDK 27.3.13750724**
- **Python 3** (for `scripts/validate_strings.py`)

Configure `ANDROID_HOME` or add `sdk.dir=...` to a gitignored `local.properties` file.

### Verification & Tests

```powershell
# 1. Validate all 40 string resource files, 1,959 strings, 65 plurals, and format placeholders
python scripts/validate_strings.py

# 2. Run jam, player, and app unit tests plus Android Lint
.\gradlew.bat :jam:test :player:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug --no-daemon

# 3. Verify API-level compatibility across pure Kotlin modules
.\gradlew.bat :innertube:test :jam:test :link:test :cast:test animalsnifferMain --no-daemon
```

The full suite is `3,777` tests across `388` files: `:app` 162, `:player` 135, `:innertube` 51, `:cast` 24, `:link` 8, `:jam` 7, `:solver` 1.

### Signed Local Release Build

Create a gitignored `keystore.properties` in the repository root (never commit keystores or credentials):

```properties
storeFile=C:\\path\\to\\ayana-release.jks
storePassword=...
keyAlias=ayana
keyPassword=...
```

Build, sign, and verify the release APK:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/build-ayana.ps1 -Abi arm64-v8a
.\gradlew.bat :app:lintVitalRelease --no-daemon
```

`scripts/build-ayana.ps1` runs `assembleRelease`, copies the signed APK to `rilis/ayana-<version>-arm64-v8a.apk`, verifies manifest metadata via `aapt2 dump badging`, verifies APK Signature Scheme v2 via `apksigner verify --verbose --print-certs`, and generates the matching `.sha256` file. Without a `keystore.properties` file the build falls back to the debug key, which is fine for testing but not for publishing.

### Modular Architecture (7 Gradle Subprojects)

| Module | Responsibility |
| --- | --- |
| `app` | Jetpack Compose UI, 6 Japanese themes with distinct structural craft, editorial Home/Search/Library/Now Playing/Settings, synchronized Karaoke Sweep lyrics, Desktop-grade Recap & Interactive Story, Landscape & Desk/Focus Mode, Obi-Strip widgets, Indonesian/English localization |
| `player` | Media3 playback engine, `SoundChain` (`AmbientMixer`, `KaraokeFilter`, `AudioSpectrum`, 10-band EQ/AutoEq), `RecapDetails`, `TrackBookmarkStore`, `PersonalTagStore`, downloads, `BackupFile` |
| `innertube` | YouTube Music API client, response parser, direct public lyrics sources, scrobbling |
| `solver` | Embedded QuickJS-ng stream challenge solver (JNI / C++ / NDK) |
| `cast` | Chromecast, DLNA, and FCast device playback |
| `jam` | Listen Together real-time relay client (`ayana://jam` & `aeri://jam`) |
| `link` | Encrypted local desktop companion protocol |

---

## Project Structure & Branches

| Branch / path | What it is |
| --- | --- |
| `ayana` (default branch) | Active development and the source of every release. |
| `main` | Snapshot of upstream `grapedjuice/aeri-mobile`; `ayana` currently sits on top of upstream commit `c9fc974`. |
| `app/`, `player/`, `innertube/`, `solver/`, `cast/`, `jam/`, `link/` | The 7 Gradle modules (~638 Kotlin source files, ~124k lines, plus C/C++ for the solver). |
| `scripts/` | `build-ayana.ps1` (build, sign, verify, checksum), `validate_strings.py`, `check-apk-abi.py`. |
| `rilis/` | Local build output (gitignored) — signed APKs and their `.sha256` files. |
| `docs/readme/` | The showcase images used on this page. |
| `.github/` | Issue templates, PR template, labeler rules, and the `tests` / `release` / `advisories` / `pr-labels` workflows. |
| `PRD.md` | Full product requirements and engineering history. |
| `PRIVACY.md` | Plain-language privacy policy and network destinations. |
| `THIRD_PARTY_NOTICES.md` | Upstream attribution and third-party library credits. |

---

## Changelog

<details>
<summary><b>Release History (v1.0.0 to v2.6.2)</b></summary>

- **`v2.6.2` (1 Jan 2027):** Added two home screen widgets, **Cover** (`2x2`, `CoverWidget`) and **Controls** (`4x1`, `ControlsWidget`), bringing the total to four, with Indonesian and English names and the same cover, theme and Material You colors as the existing two. Turned on in-app update checks against Ayana's own GitHub releases (`ayanaUpdateRepo=Nawfalfaiz30/ayana`), so the Updates screen no longer says checks are disabled. APK `6.58 MB`, `versionCode 20602`.
- **`v2.6.1` (1 Jan 2027):** Added two direct public **syllable-synced lyrics providers** without any private proxy: **BiniLyrics / `lrc.red` TTML** (`LyricsBinimum.kt`, including native per-syllable Romanization and cross-script title matching) and **KuGou KRC** (`LyricsKugou.kt`, XOR+zlib KRC decoder with song-hash fallback for cross-script artist names and strict fake/credit filtering); bumped lyrics cache to `KeptLyrics.VERSION = 3` with a one-time upgrade migration so existing line/plain caches refresh automatically to syllable-synced lyrics; upgraded **Romaji pill sync** (`LyricsTranslation.warp()` + `weightedSpread()` in `LineShaper.kt`) to non-linearly follow real vocal word/syllable durations instead of spreading flatly across line length; added a smooth **rise-and-return wave lift** (`waveLetterPose()` in `QuadPainter.kt`) so each sung character lifts gently upward while active and settles all the way back to baseline (`0`) once passed (still flat when `Fade` / animation OFF); and stabilized the Now Playing visualizer slot height (`16 dp`) in `NowPlayingLayer.kt` so controls never shift when toggling Square vs. Full cover.
- **`v2.6.0` (1 Jan 2027):** Merged 4 upstream commits (`cf153c7 -> c9fc974`: in-app **App language** picker in Settings `#132` with `values-in -> id` mapping, local 512 KB scrubbed diagnostic log export in **Settings > About** `#126`, Up Next half-height scroll fix `#113`, and seamless full-screen cover fade `#124`); upgraded **Karaoke Sweep Lyrics** to synchronize glowing left-to-right sweep across **both Kanji/Original and inside the Romaji pill** (`LineShaper.kt`), enabled soft white halo on active sweep styles (`LyricsPrepare.kt`), added gentle active-line focus scaling (`0.95 -> 1.00`) + brighter active translation without per-letter wobble, and added smooth line-synced sweep; fixed **4 verified DSP & visualizer bugs** with signal-level unit tests (`KaraokeFilter` matched-phase Side filtering + 2nd-order all-pass low alignment + click-free dry/wet ramp, `AmbientMixer` dedicated right-channel LFO accumulators fixing Fireplace/Cafe periodic jumps + 48 kHz standalone output, `SoundChain` per-channel HP-TPDF dither decorrelation, and `AudioSpectrum` upgraded to a 1024-pt in-place radix-2 FFT post-DSP tap with non-blocking crossfade try-lock, immutable UI snapshots, and cached `Brush` gradients in `AyanaSpectrumBar`); persisted Focus Mode **Pomodoro** state across overlay close/reopen (`AyanaPomodoroStore`) with gentle haptic + chime alerts on phase transitions and **±3 dp OLED pixel-shift** in Desk & Focus Mode; added async **ReplayGain & Opus R128** loudness normalization for local FLAC/Ogg/MP3/M4A files (`LocalReplayGain.kt`) + debounced `ContentObserver` auto-refresh in `LocalAudioStore`; tuned audio `DefaultLoadControl` (1s startup + 30s back-buffer), capped notification artwork to `512x512` with explicit Coil memory/disk cache bounds, and added `compose_compiler_config.conf` for smoother 120 Hz scrolling.
- **`v2.5.0` (1 Jan 2027):** Rebuilt Portrait **Desk Mode** into a balanced 3-zone layout eliminating the empty vertical void (compact clock + non-clipped `Opus · 32-bit DSP` badge pill, adaptive `112-158 dp` centerpiece cover card with live progress hairline, and a contextual 3-beat lyric stage showing dim previous line, animated active 3-layer line, and upcoming preview line); fixed missing **Romaji** when launching Desk/Focus Mode directly without opening the Lyrics screen first (`LyricsView.kt` & `NowPlayingLayer.kt`); cleaned up lyrics chips to `"Translation"`/`"Terjemahan"` and `"Original"`/`"Asli"`, strictly honoring Settings language (`LyricsOptions.effectiveTarget`) and localizing all remaining theme eyebrows, ambient names, bookmark presets, and labels; redesigned **Home's top header** for zero greeting truncation, made the **Ayana logo tappable** to open the new interactive **`AyanaBrandSheet`** (active theme/DSP telemetry, 2x3 feature shortcuts, and About Ayana / GPL-3.0 card), reshaped `StudioCommandTile` into a 2-row bento tile so `"Lanjutkan"` never clips, and removed the redundant Speed Dial `>` button beside `Shuffle`; added fluid spring/slide/fade transitions app-wide across `DeskStandOverlay` entry/exit (coordinated with Now Playing cover fade), `Desk <-> Focus` mode switch, Focus Mode Show/Hide Lyrics in both Portrait and Landscape, lyric line glides, `RecapStoryOverlay` + 5-slide transitions, `TabbedTopSongsCard`, `DayByDayArtworkChart`, `SoundSheet` DSP panels, and active chips/tiles (with full Reduce Motion support).
- **`v2.4.0` (1 Jan 2027):** Complete structural UI/UX overhaul breaking away from stock music-app templates across every primary screen: added Home **Studio Command Deck** (`Resume/Shuffle`, `Focus`, `Recap`), **3 alternating asymmetric editorial shelf layouts** (`AyanaHomeEditorial.kt`: Bento Spotlight + Stacked Ranked Queue, Japanese CD Obi-Case Horizontal Rack, and Edge-to-Edge 2x2 Record Grid), 2-row Artist Studio Capsules, and unified framed Top Chart panel; replaced Search's tilted-cover gradient boxes with **Japanese Record-Store Catalog Index Cards**, compact 2-column Recently Opened command history, horizontal Artist Capsules, landscape Editorial Chart cards, and accent-framed Shazam recognition button; redesigned Library into a **3-Tile Bento Vault Grid** (`Liked`, `Local`, `Tags`) with a unified single-row Search + Sort + Import + Grid/List toolbar; sharpened the Bottom Hi-Fi Deck active rail indicator in `NavPill.kt`; rebuilt Landscape **Focus Mode** into a **zero-scroll 2-column studio** (compact horizontal Pomodoro + unclipped 3x2 6-sound Ambient Mixer beside a full-height 3-Layer Synced Lyrics pane, or equal-height 2-column studio when lyrics are hidden); and polished Portrait **Recap** with a 4-column single-line period switcher, full-width segmented `Top songs | Never skipped` bar + footer `Show all` button (fixing narrow-screen text wrapping), horizontally scrollable 30-day artwork bars, and tighter 7x24 heatmap spacing.
- **`v2.3.0` (1 Jan 2027):** Replaced dizzy scaling/pulsing lyric animations with calm synchronized left-to-right dim-to-bright **Karaoke Sweep** highlighting plus a 1-tap **Karaoke highlight animation** ON/OFF toggle (`QuadPainter`, `LyricsOptionsSheet`, `LyricsPage`), extended Ayana's editorial `ayanaSurface` craft across Home lower shelves (`SectionTitle`, `CardItem`, `VideoCard`), Search (`CardListRow`, record-store spine `MoodTile`), and Library (editorial Kanji header, deduplicated quick-access cards, framed rows/tiles/search box, and working custom tag deletion), built a full on-device **Recap** dashboard (`RecapDetails.kt`, `AyanaRecapUi.kt`, `StatsPage.kt`) with 1-tap Home/Library/Rail access, 5-slide fullscreen interactive **Play the story** player, Top Albums 5-tile collage, interactive Day-by-Day artwork bar chart, Top Artists carousel, Top Songs / Never Skipped tabs, and 7x24 Mon-Sun listening heatmap + Insights breakdown, and resolved verified P0/P1 audit findings (fixed Media3 `DefaultAudioSink` float-output DSP bypass in `AudioChain.kt`, accepted `ayana://jam` deep links in `JamCodes.kt`, eliminated per-frame recomposition in `AyanaParticles`/`AyanaSpectrumBar`/`DeskThemeCover` + Power Save auto-pause, hardened `StandaloneAmbientPlayer` with isolated session stop tokens/AudioFocus/`ON_STOP` cleanup, switched Pomodoro to monotonic `elapsedRealtime`, added corrupt `.bak` protection to `TrackBookmarkStore`, updated `PRIVACY.md`, `AboutPage` GPL links, `settings.gradle.kts`, and GitHub workflows).
- **`v2.2.0` (1 Jan 2027):** Built full structural craft identity across all 6 Japanese themes (`AyanaThemeCraft.kt`, distinct cover frames, surfaces, transport, visualizers, SeekBars, and real frosted glass pipeline for `Sakura Glass`), added selectable spinning **Circle** CD cover mode across all themes (`PlayerCover.Circle`), redesigned Settings into a Control Center dashboard with 2x2 Quick Hub, consolidated Now Playing tools into a single uncluttered **Studio** hub (`Actions` + `Studio & Sound` sheet), added SeekBar styles (`Auto` + 7 styles), rebuilt Desk Stand into overlap-free fullscreen **Desk & Focus Mode** with Pomodoro timer (`25/5`, `50/10`, `15/3`), fixed lyric visibility toggle, added standalone ambient playback when paused, added `Fireplace` & `Cafe` procedural soundscapes, upgraded `KaraokeFilter` to phase-coherent 3-band LR4 crossover with `Max 100%`, added silence-aware TPDF dither + zero-allocation `AudioSpectrum`, and added 1-tap `Loop line` and quick study speeds (`0.75x`/`0.85x`/`1x`) in `AyanaLyricsBar`.
- **`v2.1.1` (31 Dec 2026):** Fixed Play/Pause button overlap on `NowPlayingQuickStrip` on tall screens, upgraded Now Playing cover Obi to 26 dp gradient with vertical Kanji typography and 6 dp paper shadow, switched `AudioSpectrum` to 256 contiguous frames with adaptive AGC, tuned warm 420 Hz `AmbientMixer` rain bed, added `track_bookmarks.json` to `BackupParts.FILES`, and polished Search and Settings headers.
- **`v2.1.0` (31 Dec 2026):** Added 3 cool-spectrum Japanese themes (`Aozora Blue`, `Shinkai Ocean`, `Matcha Forest`), Japanese editorial UI overhaul (Obi-Strip Hero, 2-column Speed Dial, Obi-Sleeve mixes, Unified Bottom Hi-Fi Deck, Library quick cards, portrait-adaptive Desk Stand), and 5 researched features (`AmbientMixer`, `TrackBookmarkStore`, `KaraokeFilter`, `AyanaParticlesOverlay`, `MiniRecapCard` PNG export + 1-tap tag batch download).
- **`v2.0.0` (31 Dec 2026):** Original D3 Twilight Note icon, initial 3 Japanese Dark/OLED/Light themes (`Yozora Hi-Fi`, `Sakura Glass`, `Walkman Disc`), full Landscape mode with `AyanaNavRail` and split-screen Now Playing, Desk Stand, 3-layer Japanese lyrics, A-B loop, Sleep Timer, 24-band visualizer, Personal Tags, and Obi-Strip widgets.
- **`v1.0.0` (31 Dec 2026):** Initial Ayana fork setup (`app.ayana.music`), private lyrics proxy disconnection, configurable `UPDATE_REPO`, full Indonesian localization (`values-in`), Google WebView sign-in hardening, permanent offline lyrics + `.lrc` export, local `MediaStore.Audio` playback, double-tap seek, custom hex accents, and EQ/theme JSON import-export.

Full specification and engineering history are maintained in [PRD.md](PRD.md).

</details>

---

## Contributing & Translations

- **Bug reports and feature requests:** use the templates in `.github/ISSUE_TEMPLATE/`. Attach a log from **Settings > About > Save logs** when you can.
- **Translations:** Ayana ships English and Indonesian today. Adding a language is only a new `values-<code>` folder — see [TRANSLATING.md](TRANSLATING.md) for the steps, and `python scripts/validate_strings.py` to check your work.
- **Pull requests:** one change per PR; the template in `.github/pull_request_template.md` asks for what changed, why, and what you tapped or played to check it.
- **Upstream:** fixes that are not Ayana-specific are best sent to [grapedjuice/aeri-mobile](https://github.com/grapedjuice/aeri-mobile) as well.

---

## Attribution & License

Ayana is a personal modified fork of [grapedjuice/aeri-mobile](https://github.com/grapedjuice/aeri-mobile) (upstream base commit `c9fc974`), maintained and customized by **Nawfal Ulinnuha Faiz**.

This repository is licensed under the **GNU General Public License v3.0 (GPL-3.0)**:
- Full license text: [LICENSE](LICENSE)
- Ayana modification notice and complete upstream / third-party library credits: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
- Privacy policy: [PRIVACY.md](PRIVACY.md)
- Product requirements and engineering history: [PRD.md](PRD.md)

Ayana is an unofficial personal client and is not affiliated with or endorsed by Google, YouTube, or the upstream Aeri project.
