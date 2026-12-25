# ZetPlayer

**ZetPlayer** (`com.raf446.zetplayer`) is a lightweight, audio-focused Android music player built with **Kotlin**, **Jetpack Compose**, **Media3 / ExoPlayer**, and a **Metrolist-inspired Material 3 Dynamic Album Theme**.

---

## Key Features

- **Audio-Only Local Library & Folder Browsing**
  - Fast `MediaStore.Audio` discovery supporting `MP3`, `FLAC`, `WAV`, `AAC`, `M4A`, `OGG`, and `OPUS` with format, bitrate, bit-depth, and sample-rate inspection.
  - Hierarchical local directory browser (`Folder`), instant search across title/artist/album/path, one-tap **Shuffle All** (`Putar Acak`), favorites, and local playlists persisted in Room.
- **Metrolist-Inspired Dynamic Album Theme**
  - Extracts dominant, vibrant, and muted swatches from embedded album artwork off the main thread (`Dispatchers.Default`) via AndroidX `Palette`, cached per track URI.
  - Generates a cohesive HSL-clamped **Material 3 Dark `ColorScheme`** (stepped dark tinted surfaces, pastel accents, luminance-verified text contrast, and a warm charcoal/taupe fallback when artwork is absent) with smooth 550 ms color transitions.
- **Swipeable Expandable Player Sheet**
  - Floating tonal Mini-Player anchored above the Bottom Navigation Bar that smoothly expands upward into a full-bleed `NowPlayingScreen` via spring physics or vertical swipe gestures—with zero duplicate mini-player or bottom navigation chrome when expanded.
  - Morphing pill Play/Pause button, responsive scrubbable seekbar with live timestamp preview, built-in 5-band Equalizer, queue sheet, and technical file info sheet.
- **Immersive Online Synced Lyrics + Offline Room Cache**
  - Automatic LRC synced lyrics fetching on `Dispatchers.IO` powered by **NetEase Cloud Music** as primary source, with automatic fallback to **Kugou** and **lyrics.ovh**, plus support for local `.lrc` sidecar files and embedded ID3/Vorbis lyrics.
  - Fetched lyrics are cached per track in Room (`cached_lyrics`) for instant loading and full offline availability after the first fetch.
  - Expressive Metrolist-style lyrics view featuring active-line scale/alpha animation, top/bottom vertical edge fading, tap-to-seek, manual-scroll pause with floating `"Sinkronkan"` snap pill, millisecond offset tuning, and editable title/artist search (`"Cari Lirik"`).
- **Glance Home Screen Widget & Background Playback**
  - Foreground `MediaSessionService` with audio-focus management, noisy-headphone auto-pause, Android 13+ system media controls, and a responsive Jetpack Glance home screen widget synced to the active track's tonal palette.
  - Adaptive vector launcher icon (`ic_launcher` / `ic_launcher_round`) with Android 13+ monochrome themed icon support.

---

## Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin 2.2, Jetpack Compose (BOM `2025.12.01`), Material 3 |
| **Audio Engine** | AndroidX Media3 (`ExoPlayer` + `MediaSessionService` `1.9.0`), Android `Equalizer` |
| **Dynamic Color** | AndroidX `Palette` + HSL tonal mapping (`DynamicAlbumTheme`) |
| **Persistence** | AndroidX Room `2.8.4` (KSP) & DataStore Preferences |
| **Home Widget** | Jetpack Glance AppWidget `1.1.1` |
| **Concurrency** | Kotlin Coroutines & `StateFlow` |

### Package Layout (`com.raf446.zetplayer`)

```text
com.raf446.zetplayer
├── data
│   ├── local/        # Room database (zetplayer.db v2), Entities, and DAOs
│   ├── lyrics/       # Local/embedded LRC parser & OnlineLyricsFetcher (NetEase / Kugou / lyrics.ovh)
│   ├── model/        # MediaItemLocal, FolderGroup, LocalMediaIndex, LyricLine
│   ├── repository/   # MediaRepository combining MediaStore, online/cached lyrics, and Room
│   └── scanner/      # LocalMediaScanner (MediaStore.Audio discovery)
├── player            # PlaybackService (MediaSessionService), PlayerController, SafeEqualizer
├── theme             # DynamicAlbumTheme (Palette extraction & Material 3 dark tonal ColorScheme)
├── ui
│   ├── components/   # MiniPlayerBar, ZetBottomNavigationBar, MediaThumbnail, WaveformSeekBar
│   ├── folder/       # FolderScreen hierarchical audio directory browser
│   ├── library/      # LibraryScreen (quick cards, filters, search, audio/playlist lists)
│   ├── lyrics/       # Immersive synced LyricsScreen
│   ├── main/         # MainActivity & expandable swipeable player sheet host
│   └── player/       # Metrolist-style NowPlayingScreen, Queue, Equalizer & FileInfo sheets
└── widget            # Glance MediaPlayerWidget, state snapshotter, and transport ActionCallbacks
```

---

## Local Build & Run

### Prerequisites

- **JDK 17+**
- **Gradle 8.13+**
- **Android SDK** with `compileSdk = 36` (`targetSdk = 35`, `minSdk = 23`)
- Connected Android device or emulator (e.g., `ZetPlayerEmu`)

### Commands

```powershell
# Assemble the debug APK
gradle :app:assembleDebug

# Install directly onto a running device or emulator
gradle :app:installDebug
```

---

## License

Released under the [MIT License](LICENSE).  
Copyright (c) 2026 Rafael Manik (Raf446).
