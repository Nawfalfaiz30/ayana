# Privacy Policy (Ayana)

Ayana is a personal Android music client maintained by Nawfal Ulinnuha Faiz, forked from [Aeri for Android](https://github.com/grapedjuice/aeri-mobile) under GPL-3.0.

Ayana has **no accounts of its own, no ads, no analytics, and no automatic crash reporting**. Upstream private infrastructure (`lyrics.aerimusic.app` and upstream auto-updaters) is disabled by default in Ayana builds. Every network request goes directly from your device to the services below, each of which sees your IP address.

## Services connected during normal use

- **YouTube Music, YouTube, and Google:** browsing, search, playback, and optional Google sign-in. When signed in, your likes, playlists, uploads, and account history sync with your Google account. Session cookies are stored encrypted on your device and excluded from Android cloud backup.
- **Lyrics providers (direct, no upstream proxy):** song metadata (title, artist, album, duration, and YouTube ID) is sent directly to the lyrics providers you leave enabled in **Settings > Lyrics > Sources** (such as BiniLyrics / `lrc.red`, KuGou KRC, Unison, LRCLIB, YouTube, and NetEase). Local downloaded songs keep their synced lyrics on-device.
- **Translation and romanization:** when enabled, lyric lines are sent to the configured translation/romanization provider (such as Google Translate or Unison). Translation is off by default.
- **GitHub (only when you pick an online EQ curve or check updates):** headphone AutoEQ curves are fetched from public GitHub repositories when selected. Since v2.6.2 Ayana checks for updates against its own releases (`Nawfalfaiz30/ayana`) on the public GitHub API; nothing is sent besides the request itself, and the upstream Aeri repository is never contacted. A build with an empty `ayanaUpdateRepo` makes no update checks.

## Optional features (only when you turn them on)

- **SponsorBlock:** sends a short prefix of the hashed video ID so SponsorBlock cannot tell which exact video is playing.
- **Recognize a song (Shazam):** uses the microphone only while listening to generate an audio fingerprint; raw microphone recordings are never sent or saved.
- **Last.fm and ListenBrainz:** sends your listening scrobbles when you connect an account.
- **Discord Rich Presence:** when enabled and signed in, sends currently playing metadata (title, artist, album, cover link, playback timestamps) to Discord. OAuth tokens are stored encrypted locally and never included in backups.
- **Listen Together (Jam):** when you start or join a room, connects to the relay server (`wss://jam.aerimusic.app`) and shares the room code, queue, playback position, and your display name with room members. No audio is transmitted through the relay.
- **Animated covers (Apple Music):** off by default; when enabled while Now Playing is open, sends song title, artist, and album to Apple Music to fetch animated artwork clips.
- **Link parsing and playlist import:** contacts Spotify, Apple Music, Shazam, or TikTok only when you open or import a link from those platforms. Spotify sign-in cookies are stored encrypted on-device, used solely to import playlists/liked songs, and excluded from backups.
- **Custom audio sources:** sends song title and artist only to external audio source endpoints you explicitly add.

## Local network

- **Chromecast, DLNA, and FCast:** sends the active stream metadata and audio target to the speaker or TV you select on your local Wi-Fi network.
- **Desktop Link:** shares playback state, queue, equalizer, and optionally listening history only with a desktop device you explicitly pair over an encrypted local connection.

## Data stored on your phone

- **Listening stats, Recap, Personal Tags, and Track Bookmarks:** computed and stored 100% locally on your device.
- **Local audio files (`MediaStore.Audio`):** read strictly on-device when you grant audio file permission; local file paths and audio data are never uploaded.
- **Local diagnostic log (max 512 KB):** Ayana keeps a small on-device log of errors, crashes, playback/connection events, and YouTube song IDs (along with device model, Android version, and sign-in/Premium flags) so issues can be diagnosed. Web addresses, sign-in tokens, and personal names are scrubbed before writing; the log never leaves your device unless you explicitly share or save it from **Settings > About**.
- **Manual backups:** local backup files you export are unencrypted by default. Account sign-ins are excluded unless you explicitly opt in; keep backup files private if you include sign-ins.
- **Uninstalling Ayana** removes all internal app data, caches, and encrypted tokens (except backup files, saved logs, exported PNG cards, or downloaded audio files you chose to save in shared folders).

Questions or issues: [Nawfalfaiz30/ayana/issues](https://github.com/Nawfalfaiz30/ayana/issues).
