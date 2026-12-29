<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" alt="IZEM Streaming Player Logo" width="136" />

# IZEM Streaming Player

### Hi-Fi YouTube Music & Analog Turntable Player for Android

Stream **YouTube Music** directly into IZEM's **photorealistic 2.5D vinyl turntable**, **word-by-word synced lyrics**, and **Liquid Glass UI** — backed by a **NewPipeExtractor v0.26.3 + OkHttp + bounded range-chunking** engine alongside full offline lossless playback.

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Media3-1.4.1-0F9D58?style=for-the-badge&logo=googleplaymusic&logoColor=white" alt="Media3" />
  <img src="https://img.shields.io/badge/Streaming-NewPipe%20%2B%20OkHttp-D9872E?style=for-the-badge" alt="Streaming Engine" />
  <img src="https://img.shields.io/badge/Tests-99%2F99%20Passing-10B981?style=for-the-badge" alt="Tests" />
  <img src="https://img.shields.io/badge/Languages-15%20Supported-F59E0B?style=for-the-badge" alt="15 Languages" />
  <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="API 24+" />
</p>

**[Streaming Engine](#-streaming-engine)** ·
**[Features](#-key-features)** ·
**[Architecture](#-architecture)** ·
**[Build from Source](#-building-from-source)**

</div>

> Separated from the offline-first **[izem-player](https://github.com/nahilhatifimarwan-collab/izem-player)** repository so local Hi-Fi releases and online streaming development stay clean and independent.

---

## 📸 Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <img src="docs/screenshots/turntable-analog-room.jpg" alt="IZEM Analog Room 2.5D Turntable Player" width="280" />
        <br />
        <sub><b>Analog Room 2.5D Turntable</b><br />Warm candle lighting, album easel, spinning vinyl & Liquid Glass controls</sub>
      </td>
      <td align="center" width="50%">
        <img src="docs/screenshots/analog-room-backdrop.jpg" alt="IZEM Cozy Analog Room Backdrop" width="280" />
        <br />
        <sub><b>Warm Night Atmosphere</b><br />Hand-crafted room stage with dynamic tinting & rain/vinyl ambience</sub>
      </td>
    </tr>
  </table>
</div>

---

## 🌐 Streaming Engine

Built for reliable real-world YouTube Music playback on Android (`minSdk 24`):

- **Live `visitorData`:** Fetches fresh session tokens from `https://www.youtube.com/sw.js_data`.
- **Multi-tier `IzemStreamResolver`:**
  1. Fast native InnerTube `/youtubei/v1/player` (`ANDROID_VR` → `IOS`).
  2. **`NewPipeExtractor v0.26.3` failsafe** (solves JS `signatureCipher` & `n`-parameter throttling via Rhino, with patched `Utils.java` for Android `< 13` / API `< 33`).
  3. **Real 16 KiB byte `probe()`** past the 1 MiB `googlevideo.com` auth boundary before caching or playing any URL.
- **Chunked OkHttp Playback (`IzemChunkedDataSource`):** Sends exact matching client headers (`User-Agent`, `Origin`, `Referer`) and splits `googlevideo.com` reads into **512 KiB / 1 MiB** HTTP `Range` chunks to avoid throttling and 403s.
- **Explore, Search, Browse & Radio:** `WEB_REMIX` search (Songs / Albums / Artists / Playlists), Home/Explore shelves (`FEmusic_explore` → `FEmusic_home` fallback), album/artist browsing, and automatic radio Up-Next queueing.
- **Resilient Error Recovery:** Automatic one-shot cache invalidation and stream re-resolve on playback errors, plus a dismissible error banner in the Streaming screen.

---

## ✨ Key Features

- **Streaming + Local Hi-Fi:** Stream YouTube Music (`izem-yt://`) alongside lossless local files (`FLAC`, `ALAC`, `WAV`, `OPUS`, `AAC`, `MP3`).
- **2.5D Analog Room Turntable & Liquid Glass UI:** Spinning vinyl disc, articulated tonearm, dynamic cover palette + custom `#RRGGBB` / HSV picker, and clean square album artwork.
- **Word-by-Word Synced Lyrics:** Zero-drift `IzemLyricClock`, backing vocal separation, per-track offset, and manual lyrics source picker.
- **Audio & Controls:** Gapless playback, ReplayGain / EBU R128, DJ AutoMix crossfade, 5-band EQ & per-route profiles, Analog Sleep Timer, Drive Mode, and Lock Screen Mini-App overlay.
- **15 Languages (Live Switcher):** Instant in-app switching across 15 locales including RTL Arabic.
- **Stats, Sharing & Widgets:** Izem Wrapped, Screenshot Studio, BitChord-compatible JSON backup/restore, and 5 home-screen widgets.

---

## 🏗️ Architecture

```mermaid
flowchart LR
    UI["IzemStreamingScreen & Player UI\n(Jetpack Compose + Liquid Glass)"] --> VM["PlayerViewModel\n(Auto-retry & Radio Queue)"]
    VM --> M3["Media3 / ExoPlayer\n(IzemStreamingDataSourceFactory)"]
    M3 --> CH["IzemChunkedDataSource\n(OkHttp 512 KiB / 1 MiB Ranges)"]
    CH --> RES["IzemStreamResolver\n(InnerTube + NewPipe v0.26.3 + Probe)"]
    UI --> YT["IzemYouTubeMusicEngine\n(WEB_REMIX Search / Explore / Radio)"]
    RES --> GV["googlevideo.com\n(Audio Bytes)"]
```

---

## 📂 Key Streaming Files

```text
app/src/main/java/
├── com/example/miplayerv13/streaming/
│   ├── IzemPlayerClient.kt              # OkHttp clients, client headers & chunk sizing
│   ├── IzemStreamResolver.kt            # visitorData, multi-tier resolver & 1 MiB byte probe
│   ├── IzemStreamingDataSourceFactory.kt # Media3 OkHttp + IzemChunkedDataSource wrapper
│   └── IzemYouTubeMusicEngine.kt        # WEB_REMIX search, explore/home, browse & radio
├── com/example/miplayerv13/screens/
│   └── IzemStreamingScreen.kt           # Streaming UI, filters, carousels & error banner
└── org/schabi/newpipe/extractor/utils/
    └── Utils.java                       # Android < 13 URL codec compatibility patch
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
.\gradlew.bat testDebugUnitTest --tests '*IzemStreamingLiveSmokeTest' '-Dizem.liveStreamTest=true' --no-daemon --console=plain
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

<div align="center">
  <sub>Part of the IZEM project · Offline edition: <a href="https://github.com/nahilhatifimarwan-collab/izem-player">izem-player</a></sub>
</div>
