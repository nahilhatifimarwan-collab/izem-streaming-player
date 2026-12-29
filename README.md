<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" alt="IZEM Streaming Player Logo" width="136" />

# IZEM Streaming

### Hi-Fi YouTube Music & Analog Turntable Player for Android

Stream **YouTube Music** directly into IZEM's **photorealistic 2.5D vinyl turntable**, **word-by-word synced lyrics**, and **Liquid Glass UI** — crafted in Jetpack Compose with a **NewPipeExtractor v0.26.3 + OkHttp + bounded range-chunking** engine alongside full offline lossless playback.

<p>
  <a href="https://github.com/nahilhatifimarwan-collab/izem-streaming-player/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-D9872E?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <img src="https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Media3-1.4.1-0F9D58?style=for-the-badge&logo=googleplaymusic&logoColor=white" alt="Media3" />
  <img src="https://img.shields.io/badge/Streaming-NewPipe%20%2B%20OkHttp-D9872E?style=for-the-badge" alt="Streaming Engine" />
  <a href="https://github.com/nahilhatifimarwan-collab/izem-streaming-player/actions/workflows/android-ci.yml">
    <img src="https://img.shields.io/badge/Android%20CI-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" alt="Android CI" />
  </a>
  <img src="https://img.shields.io/badge/Tests-99%2F99%20Passing-10B981?style=for-the-badge" alt="Tests" />
  <img src="https://img.shields.io/badge/Languages-15%20Supported-F59E0B?style=for-the-badge" alt="15 Languages" />
  <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="API 24+" />
</p>

**[Download APK](https://github.com/nahilhatifimarwan-collab/izem-streaming-player/releases/latest)** ·
**[Screenshots](#-screenshots)** ·
**[Streaming Engine](#-streaming-engine)** ·
**[Features](#-key-features)** ·
**[Architecture](#-architecture)** ·
**[Build from Source](#-building-from-source)** ·
**[Roadmap](#-roadmap)**

</div>

> Independent edition separated from the offline-first **[izem-player](https://github.com/nahilhatifimarwan-collab/izem-player)** repository so local Hi-Fi releases and online YouTube Music streaming stay clean and separate.

---

## 📸 Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <img src="docs/screenshots/turntable-analog-room.jpg" alt="IZEM Streaming Analog Room 2.5D Turntable Player" width="280" />
        <br />
        <sub><b>Analog Room 2.5D Turntable</b><br />Warm candle lighting, album easel, spinning vinyl &amp; Liquid Glass controls</sub>
      </td>
      <td align="center" width="50%">
        <img src="docs/screenshots/analog-room-backdrop.jpg" alt="IZEM Streaming Cozy Analog Room Backdrop" width="280" />
        <br />
        <sub><b>Warm Night Atmosphere</b><br />Hand-crafted room stage with dynamic tinting &amp; rain/vinyl ambience</sub>
      </td>
    </tr>
  </table>
</div>

---

## 📦 Download & Install

1. Go to the **[Latest Release](https://github.com/nahilhatifimarwan-collab/izem-streaming-player/releases/latest)**.
2. Download **`IZEM-Streaming-v1.0.0-debug.apk`** (~38.5 MB).
3. Install it on Android 7.0+ (`API 24+`). You may need to allow *"Install from unknown sources"* for your browser or file manager.

> **Side-by-side install:** Uses its own package ID (`com.example.izem.streaming`) and app label (**Izem Streaming**), so you can keep it installed alongside the offline **`izem-player`** (`com.example.miplayerv13`) on the same device.
>
> **Win.apk / Windows compatibility safe:** Artwork is served strictly via URIs (never raw Parcel bitmaps), and Cast/System intents are safely guarded so the app launches and plays cleanly on compatibility runtimes.

---

## 🌐 Streaming Engine

Built for reliable real-world YouTube Music playback on Android (`minSdk 24`):

- **Live `visitorData` with 6 h TTL:** Fetches fresh session tokens from `https://www.youtube.com/sw.js_data` and automatically refreshes them after 6 hours.
- **Multi-tier `IzemStreamResolver`:**
  1. Fast native InnerTube `/youtubei/v1/player` (`ANDROID_VR` → `IOS`).
  2. **`NewPipeExtractor v0.26.3` failsafe** (solves JS `signatureCipher` & `n`-parameter throttling via Rhino, with patched `Utils.java` for Android `< 13` / API `< 33`).
  3. **Real 16 KiB byte `probe()`** past the 1 MiB `googlevideo.com` auth boundary before caching or playing any URL.
- **Background Next-Track Prefetch:** Warms the stream URL cache for the next track in the queue or radio feed so transitions start quickly.
- **Chunked OkHttp Playback (`IzemChunkedDataSource`):** Sends exact matching client headers (`User-Agent`, `Origin`, `Referer`) and splits `googlevideo.com` reads into **512 KiB / 1 MiB** HTTP `Range` chunks to avoid throttling and 403s.
- **Explore, Search, Browse & Radio:** `WEB_REMIX` search (Songs / Albums / Artists / Playlists) with **450 ms debounce** and **persisted recent search history**, Home/Explore shelves (`FEmusic_explore` → `FEmusic_home` fallback) with **offline in-memory cache**, album/artist browsing, and automatic radio Up-Next queueing.
- **Track Context Menu & Resilient Recovery:** Quick actions (*Play next*, *Add to queue*, *Start radio*) on every streaming row, plus automatic cache invalidation and in-position stream re-resolve on playback errors (reset cleanly on `STATE_READY`).

---

## ✨ Key Features

<table>
  <tr>
    <td width="50%" valign="top">

### 🌐 YouTube Music Streaming
- **Direct `izem-yt://` Playback:** Streams straight into the same Media3 audio pipeline, turntable, and synced lyrics view as local files.
- **Debounced Search + History:** Search Songs, Albums, Artists, and Playlists with 450 ms debounce and up to 8 persisted recent searches.
- **Offline Explore Fallback:** Keeps the last loaded Explore shelves in memory and shows a subtle offline banner with one-tap Retry.
- **Queue & Radio Actions:** Per-track menu to *Play next*, *Add to queue*, or *Start radio* with automatic Up-Next fetching.
- **Resilient Auto-Recovery:** Invalidates refused URLs (`403`/`404`/`410`), re-resolves, and resumes at the exact playback position.

  </td>
    <td width="50%" valign="top">

### 📀 2.5D Turntable & Liquid Glass UI
- **Analog Room Stage:** Spinning vinyl disc, album-art center label, articulated tonearm synced to playback progress, warm lamp glow, candle flicker, and optional rain / vinyl crackle ambience.
- **High-Quality Anti-Aliasing:** Supersampled turntable layers, mipmapped cover art, and `FilterQuality.High` rendering.
- **Dynamic Nuvio Palette + `#RRGGBB` / HSV Picker:** Tints the entire UI from the active cover or any custom hex color (including `#FFFFFF`).
- **15 Languages (Live Switcher):** Full UI and **Streaming screen localization** across English, Español, Français, Deutsch, Português, Italiano, Nederlands, Polski, 日本語, 한국어, 简体中文, العربية (RTL), Русский, Türkçe &amp; Bahasa Indonesia.
- **Essential | Advanced Mode:** Keep the app minimal or unlock full DSP, library diagnostics, JSON vault, and widget settings.
- **5 Home Screen Widgets:** Compact, medium, clock turntable, 3D turntable, and Apple-glass style widgets.

  </td>
  </tr>
  <tr>
    <td width="50%" valign="top">

### 🎧 Hi-Fi Audio Engine (Online + Local)
- **Lossless &amp; Hi-Res Local:** `FLAC`, `ALAC`, `WAV`, `OPUS`, `AAC`, `MP3` with technical format badges (sample rate, bit depth, bitrate).
- **Gapless Playback:** Seamless transitions for live and concept albums.
- **ReplayGain / EBU R128:** Automatic loudness normalization (`Auto`, `Track`, `Album`).
- **DJ AutoMix Crossfade:** Media3 dual-deck transition engine with speed &amp; pitch controls.
- **5-Band EQ &amp; Per-Route Profiles:** Separate presets for Bluetooth, USB DAC, wired headphones, and speaker.
- **Analog Sleep Timer:** Gradual volume fade-out for bedtime listening.

  </td>
    <td width="50%" valign="top">

### 📝 Lyrics, Sharing & Control
- **Word-by-Word Synced Lyrics:** Zero-drift `IzemLyricClock`, backing vocal separation, per-track offset, and manual lyrics source picker.
- **Screenshot Studio:** Export crisp, shareable PNG quote cards featuring selected lyric lines, cover art, and your handle.
- **Izem Wrapped:** Local listening statistics, top artists/tracks/albums, streaks, and shareable summary posters.
- **Cast to TV &amp; Output Switcher:** Lists live `AudioManager` routes (HDMI/TV, Bluetooth, USB DAC) and shares to DLNA/TV apps.
- **Backup &amp; Restore:** BitChord-compatible JSON backup/restore for playlists, preferences, and metadata.

  </td>
  </tr>
</table>

---

## 🏗️ Architecture

```mermaid
flowchart LR
    UI["IzemStreamingScreen & Player UI\n(Jetpack Compose + Liquid Glass + 15-lang i18n)"] --> VM["PlayerViewModel\n(Prefetch, Auto-Retry & Radio Queue)"]
    VM --> M3["Media3 / ExoPlayer\n(IzemStreamingDataSourceFactory)"]
    M3 --> CH["IzemChunkedDataSource\n(OkHttp 512 KiB / 1 MiB Ranges)"]
    CH --> RES["IzemStreamResolver\n(visitorData TTL + InnerTube + NewPipe + Probe)"]
    UI --> YT["IzemYouTubeMusicEngine\n(WEB_REMIX Search / Explore Cache / Radio)"]
    RES --> GV["googlevideo.com\n(Audio Bytes)"]
```

---

## 🛠️ Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin `2.0.20` |
| UI Framework | Jetpack Compose (`BOM 2024.12.01`), Material 3, Custom Liquid Glass |
| Audio Engine | AndroidX Media3 `1.4.1` (ExoPlayer + MediaSession) |
| Streaming Engine | InnerTube (`WEB_REMIX` / `ANDROID_VR` / `IOS`), `NewPipeExtractor v0.26.3`, OkHttp |
| Storage | Room `2.6.1`, SharedPreferences (JSON Vault &amp; Recent Searches) |
| Image Loading | Coil Compose |
| SDK Support | `minSdk 24` · `compileSdk / targetSdk 35` |
| Unit Tests | JUnit 4 (**99/99** pure JVM tests + opt-in live YouTube smoke test) |

---

## 📂 Key Streaming Files

```text
app/src/main/java/
├── com/example/miplayerv13/streaming/
│   ├── IzemPlayerClient.kt               # OkHttp clients, client headers & chunk sizing
│   ├── IzemStreamResolver.kt             # visitorData TTL, prefetch, multi-tier resolver & 1 MiB byte probe
│   ├── IzemStreamingDataSourceFactory.kt # Media3 OkHttp + IzemChunkedDataSource wrapper
│   └── IzemYouTubeMusicEngine.kt         # WEB_REMIX search, explore cache, browse & radio
├── com/example/miplayerv13/screens/
│   └── IzemStreamingScreen.kt            # i18n UI, debounced search, recent history & track menu
└── org/schabi/newpipe/extractor/utils/
    └── Utils.java                        # Android < 13 URL codec compatibility patch
```

---

## 🚀 Building from Source

```bash
git clone https://github.com/nahilhatifimarwan-collab/izem-streaming-player.git
cd izem-streaming-player
./gradlew testDebugUnitTest assembleDebug
```

On Windows PowerShell (low-RAM safe):

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon "-Dorg.gradle.jvmargs=-Xmx1280m -Dfile.encoding=UTF-8" "-Dkotlin.daemon.jvm.options=-Xmx1536m" --max-workers=2 --console=plain
```

Run the opt-in live YouTube Music smoke test:

```powershell
.\gradlew.bat testDebugUnitTest --tests "*IzemStreamingLiveSmokeTest" "-Dizem.liveStreamTest=true" --no-daemon "-Dorg.gradle.jvmargs=-Xmx1280m -Dfile.encoding=UTF-8" "-Dkotlin.daemon.jvm.options=-Xmx1536m" --max-workers=2 --console=plain
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## 🗺️ Roadmap

| Status | Feature |
| :---: | :--- |
| ✅ | Multi-tier YouTube Music resolver (`InnerTube` → `NewPipeExtractor v0.26.3` + 1 MiB byte probe) |
| ✅ | Chunked OkHttp playback (`IzemChunkedDataSource`) &amp; Android `&lt; 13` compatibility patch |
| ✅ | 6 h `visitorData` TTL, next-track background prefetch &amp; `STATE_READY` retry reset |
| ✅ | 15-language streaming i18n, debounced search, recent history &amp; offline Explore cache |
| ✅ | Per-track streaming menu (*Play next*, *Add to queue*, *Start radio*) |
| 🔜 | **Persistent Explore Cache:** Store Explore shelves across app restarts |
| 🔜 | **Search Suggestions:** Live YouTube Music autocomplete while typing |
| 🔜 | **Audio Quality Selector:** Choose preferred streaming bitrate/codec |

---

## 🔒 Privacy

No ads, no analytics, and no mandatory accounts. YouTube Music requests go directly from your device using ephemeral `visitorData` tokens, and local listening history/preferences stay strictly on-device.

---

<div align="center">
  <sub>Part of the IZEM project · Offline edition: <a href="https://github.com/nahilhatifimarwan-collab/izem-player">izem-player</a></sub>
</div>
