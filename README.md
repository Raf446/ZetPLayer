# ZetPlayer

**ZetPlayer** (`com.raf446.zetplayer`) is an audio-focused local music player for Android built with **Kotlin**, **Jetpack Compose**, **Media3 / ExoPlayer**, and a **Metrolist-inspired Material 3 Expressive Cover-Gradient UI**.

---

## Key Features

- **Dynamic Cover-Gradient Theme Engine (3 Modes)**
  - Samples full-cover and lower-cover swatches from embedded album artwork off the main thread (`Dispatchers.Default`) via AndroidX `Palette`, cached per track URI.
  - Drives three user-selectable theme modes persisted in DataStore Preferences with smooth 550 ms color transitions:
    1. **Cover-Gradient Dark** (`Gradien Sampul Gelap`, default): cover-derived multi-stop player gradients, horizontal mini-player gradient, and ambient top wash over dark tonal Material 3 surfaces.
    2. **Pure Black AMOLED** (`Hitam Pekat AMOLED`): `#000000` ground surfaces paired with cover-extracted accents and lower player melt.
    3. **Cover-Tonal Light** (`Tonal Sampul Terang`): high-contrast cover-tinted light surfaces for daytime browsing while keeping the full-bleed player dark-melted.

- **Metrolist Full-Bleed Player & Live Lyric Snippet**
  - Edge-to-edge upper album artwork (`NowPlayingScreen`) that melts smoothly into the active track's lower cover gradient, with floating top controls and an icon-only split mode toggle (`Artwork` | `Inline Lyrics`).
  - **1-line live synced lyric snippet** positioned directly above the song title with animated line transitions and one-tap jump into inline lyrics.
  - **Android 16 Material 3 Expressive Split-Gap Slider** featuring a thick 14 dp rounded track, tall 32 dp vertical bar thumb with side gaps, and right end-stop dot.
  - Borderless sculpted white transport icons (`Previous`, `Play/Pause`, `Next`), connected Material 3 split-button (`Share` | `Favorite`), and a **5-button Connected Segmented Bottom Dock** (`Queue`, `Sleep Timer`, `Shuffle`, `Inline Lyrics`, `Repeat`) paired with a detached `More` button (`5-Band Equalizer`, `Fullscreen Lyrics`, `Technical File Info`).

- **Floating Capsule Navigation & Circular-Ring Mini-Player**
  - Floating tonal `Pustaka | Folder` capsule bar accompanied by a detached circular `Search` button that filters tracks, artists, albums, formats, and directories in real time.
  - Swipeable capsule Mini-Player with horizontal cover-gradient fill, circular album artwork encircled by a live circular progress ring arc, and three circular tactile transport controls (`Previous`, `Play/Pause`, `Next`).

- **Expressive Local Library & Directory Browser**
  - Fast `MediaStore.Audio` scanner supporting `MP3`, `FLAC`, `WAV`, `AAC`, `M4A`, `OGG`, and `OPUS` with format, bitrate, bit-depth, and sample-rate inspection.
  - **Speed Dial** (`Pintasan cepat` 3x2 square artwork grid), **Automatic Collection Cover Tiles** (`Disukai`, `Putar acak`, `Hi-Res FLAC`, `Folder lokal`), and category chips (`Semua`, `Artis`, `Album`, `Hi-Res Lossless`, `Disukai`, `Playlist`).
  - Hierarchical local directory explorer (`FolderScreen`) with cover-gradient summary banner, real sorting (`Nama`, `Ukuran`, `Jumlah`), and `Grid` / `List` layout toggle.

- **Inline & Fullscreen Synced Lyrics + Offline Room Cache**
  - Automatic LRC synced lyrics fetching on `Dispatchers.IO` powered by **NetEase Cloud Music** first, with automatic fallback to **Kugou** and **lyrics.ovh**, plus support for local `.lrc` files and embedded ID3/Vorbis lyrics.
  - Cached per track in Room (`cached_lyrics`) for instant offline loading, tap-line-to-seek, manual-scroll pause with floating `"Sinkronkan"` snap pill, millisecond offset adjustment (`-0.2s` / `+0.2s`), and manual title/artist search.

- **Glance Home Screen Widgets & Background Playback**
  - Foreground `MediaSessionService` with audio-focus handling, headphone-disconnect auto-pause, Android 13+ system media controls, and responsive Jetpack Glance widgets (`4x1` & `4x2`) synced to the active track's tonal palette.

---

## Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin 2.2, Jetpack Compose (BOM `2025.12.01`), Material 3 Expressive |
| **Audio Engine** | AndroidX Media3 (`ExoPlayer` + `MediaSessionService` `1.9.0`), Android 5-Band `Equalizer` |
| **Dynamic Color** | AndroidX `Palette` + Multi-Region Cover-Gradient & HSL Tonal Mapping (`DynamicAlbumTheme`) |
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
├── theme             # DynamicAlbumTheme (Cover-gradient extraction, Dark / AMOLED / Light schemes)
├── ui
│   ├── components/   # Circular-ring MiniPlayerBar, Floating Capsule Nav + Search FAB, ExpressivePlayerSeekBar
│   ├── folder/       # FolderScreen directory browser with sort & grid/list modes
│   ├── library/      # LibraryScreen (Speed Dial, Collection Cover Tiles, Artist/Album/FLAC views)
│   ├── lyrics/       # Fullscreen synced LyricsScreen with offset tuning & LRC picker
│   ├── main/         # MainActivity & swipeable expandable full-bleed player sheet host
│   └── player/       # Full-bleed NowPlayingScreen, live lyric snippet, Sleep Timer, Queue, EQ & FileInfo sheets
└── widget            # Glance MediaPlayerWidget, state snapshotter, and transport ActionCallbacks
```

---

## Local Build & Run

### Prerequisites

- **JDK 17+**
- **Gradle 8.13+**
- **Android SDK** with `compileSdk = 36` (`targetSdk = 35`, `minSdk = 23`)
- Connected Android device or emulator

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
