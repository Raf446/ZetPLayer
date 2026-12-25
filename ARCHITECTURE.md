# Struktur paket ZetPlayer

Namespace dasar: `com.raf446.zetplayer`.

```text
com.raf446.zetplayer/
├── data/
│   ├── local/        # Room database, DAO, entity; database bernama zetplayer.db
│   ├── media/        # Pemindaian MediaStore dan model media lokal
│   ├── repository/   # Implementasi repository dari sumber lokal
│   └── preferences/  # Preferensi lokal, termasuk tautan dan offset LRC
├── player/
│   ├── PlaybackService.kt      # MediaSessionService + ExoPlayer
│   ├── PlayerController.kt     # MediaController, StateFlow, timer, dan resume
│   ├── SafeEqualizer.kt        # Equalizer perangkat yang aman
│   └── model/                  # Model pemutaran tambahan
├── theme/            # Skema Material 3 gelap dan warna dari artwork
├── ui/
│   ├── main/         # MainActivity (kerangka sudah dibuat)
│   ├── navigation/   # Rute dan NavHost
│   ├── library/      # ViewModel dan komponen pustaka
│   ├── player/       # ViewModel dan komponen pemutar
│   └── lyrics/       # Parsing serta sinkronisasi lirik LRC
└── widget/           # Glance widget dan receiver (kerangka sudah dibuat)
```

ViewModel berinteraksi dengan kontrak repository, sementara implementasi repository menggabungkan MediaStore dan DAO Room. Room menyimpan favorit, playlist, posisi lanjut video, serta tautan dan offset LRC; media tetap dibaca dari penyimpanan lokal perangkat.
