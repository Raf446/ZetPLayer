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
├── theme/            # DynamicAlbumTheme (ekstraksi gradien sampul & 3 mode tema: Gradien Gelap, AMOLED, Tonal Terang)
├── ui/
│   ├── components/   # MiniPlayerBar bercincin progres melingkar, Floating Capsule Nav + Search FAB, ExpressivePlayerSeekBar
│   ├── folder/       # FolderScreen penjelajah direktori audio lokal dengan pengurutan & mode grid/daftar
│   ├── library/      # LibraryScreen dengan Pintasan Cepat (Speed Dial), Koleksi Otomatis, filter Artis/Album/Lossless/Disukai
│   ├── lyrics/       # LyricsScreen layar penuh bergradasi sampul dengan pengaturan offset & pencarian online
│   ├── main/         # MainActivity, pengelolaan SystemBarStyle dinamis, dan lembar pemutar swipeable
│   └── player/       # NowPlayingScreen sampul full-bleed, penggalan lirik di atas judul, lirik inline, timer, antrean, EQ, dan info berkas
└── widget/           # Glance MediaPlayerWidget, snapshot state, dan receiver (terkunci)
```

Komponen UI berinteraksi dengan `PlayerController`, `MediaRepository`, serta DataStore tema (`zetplayer_ui_theme`). Room menyimpan daftar favorit, playlist lokal, preferensi/offset LRC, serta cache lirik sinkron online (`cached_lyrics`) agar tersedia instan dan luring, sementara berkas audio dipindai langsung dari penyimpanan perangkat melalui `MediaStore.Audio`.
