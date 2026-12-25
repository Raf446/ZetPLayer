# Struktur Paket ZetPlayer

Namespace dasar: `com.raf446.zetplayer`.

```text
com.raf446.zetplayer/
├── data/
│   ├── local/        # Room database (zetplayer.db v2), DAO, dan Entity (favorit, playlist, cache lirik, preferensi LRC)
│   ├── lyrics/       # LrcParser (LRC lokal/tertanam) & OnlineLyricsFetcher (NetEase, Kugou, lyrics.ovh)
│   ├── model/        # Model audio lokal, grup folder, indeks pustaka, dan baris lirik
│   ├── repository/   # MediaRepository yang memadukan MediaStore, cache lirik Room, dan pengambilan lirik online
│   └── scanner/      # LocalMediaScanner (pemindaian MediaStore.Audio)
├── player/
│   ├── PlaybackService.kt      # MediaSessionService + ExoPlayer
│   ├── PlayerController.kt     # MediaController, StateFlow, sinkronisasi lirik, dan sleep timer
│   └── SafeEqualizer.kt        # Equalizer perangkat 5-band yang aman
├── theme/            # DynamicAlbumTheme (ekstraksi Palette & skema warna gelap Material 3 dinamis)
├── ui/
│   ├── components/   # MiniPlayerBar, ZetBottomNavigationBar, MediaThumbnail, WaveformSeekBar
│   ├── folder/       # FolderScreen penjelajah direktori audio lokal
│   ├── library/      # LibraryScreen pustaka audio, kartu cepat, filter, dan pencarian
│   ├── lyrics/       # LyricsScreen imersif bergaya Metrolist
│   ├── main/         # MainActivity & lembar pemutar layar penuh yang dapat digeser (expandable sheet)
│   └── player/       # NowPlayingScreen, antrean, equalizer, dan info berkas
└── widget/           # Glance MediaPlayerWidget, snapshot state, dan receiver
```

Komponen UI berinteraksi dengan `PlayerController` dan `MediaRepository`. Room menyimpan daftar favorit, playlist lokal, preferensi/offset LRC, serta cache lirik sinkron online (`cached_lyrics`) agar tersedia instan dan luring, sementara berkas audio dipindai langsung dari penyimpanan perangkat melalui `MediaStore.Audio`.
