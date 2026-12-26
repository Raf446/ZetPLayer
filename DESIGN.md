# ZetPlayer Design Direction (DESIGN.md)

## Identitas Produk
- **Produk**: ZetPlayer (`com.raf446.zetplayer`)
- **Kategori**: Pemutar musik dan audio lokal Android berfokus kualitas audio (*MP3, FLAC, WAV, M4A, OGG, OPUS*) dengan lirik sinkron otomatis.
- **Referensi Visual Utama**: Metrolist (`metrolistgroup/metrolist`), mengadopsi bahasa **Material 3 Expressive** yang hangat, taktil, bersih dari dekorasi kabut AI, dan berpusat pada warna sampul album.
- **Design Read**: Pemutar musik lokal interaktif untuk pendengar koleksi audio pribadi, dalam bahasa visual Material 3 Expressive bergradasi sampul album ala Metrolist, dial `ENERGY 2 / RHYTHM 2 / MOTION 2`.

## Setelan Liveliness Dials
- **ENERGY: 2 (Balanced)**: Warna gradien sampul album menjadi karakter utama layar pemutar dan sapuan atas pustaka, dipadukan permukaan kontainer tonal yang tenang.
- **RHYTHM: 2 (Consistent with deliberate breaks)**: Pustaka memadukan *Speed Dial* sampul persegi, baris koleksi ekspresif, serta daftar lagu padat yang bersih; layar *Now Playing* menempatkan satu titik fokus utama (sampul persegi membulat atau panggung lirik *inline*).
- **MOTION: 2 (Transitions & user-triggered choreography)**: Transisi palet gradien sampul `550ms`, perubahan bentuk tombol utama Putar/Jeda (kapsul `32px` ke *squircle* `20px`), ekspansi lembar pemutar dengan pegas halus, serta pergeseran baris lirik aktif. Tanpa animasi mengambang atau denyut tanpa henti.

## Sistem Palet Dinamis Mengikuti Gradien Sampul
Setiap lagu mengekstrak 3 titik warna gradien dari sampul (`--cover-grad-top`, `--cover-grad-mid`, `--cover-grad-deep`) ditambah token kontainer tonal Material 3:
1. **Mode Gelap Gradien Sampul (Default)**:
   - Latar *Now Playing* menggunakan gradien vertikal dan radial lembut 3-stop langsung dari warna dominan sampul album.
   - Latar *Pustaka* dan *Folder* menggunakan sapuan gradien sampul di bagian atas (`260px` pertama) yang menyatu mulus ke permukaan gelap bertona sampul (`--bg`), menjaga daftar lagu tetap mudah dipindai.
   - Mini-Player menggunakan gradien horizontal halus dari warna kontainer sampul.
2. **Mode Hitam Pekat (AMOLED)**:
   - Bidang dasar `#000000` dan kontainer `#0c0c0f` untuk efisiensi layar OLED, tetapi aksen utama, cincin progres Mini-Player, dan pendaran gradien atas *Now Playing* tetap mengikuti warna sampul album aktif.
3. **Mode Terang Tonal Sampul**:
   - Bidang dasar terang hangat/sejuk yang diwarnai tipis oleh rona sampul (`lightness 95%-98%`), teks gelap pekat berkontras tinggi (`>= 7:1`), serta layar *Now Playing* bergradasi pastel sampul yang tetap memenuhi kontras WCAG AA (`>= 4.5:1`).

## Tipografi
- **Keluarga Huruf**: `Plus Jakarta Sans` untuk judul layar, nama lagu, dan lirik sinkron (proporsi geometris modern yang tegas di ukuran besar dan ramah untuk teks bahasa Indonesia maupun Inggris), dipadukan `Inter` dengan `font-variant-numeric: tabular-nums` untuk metadata durasi, bitrate, dan frekuensi.
- **Aturan**: Gunakan *sentence case* pada seluruh judul seksi (`Pintasan cepat`, `Koleksi otomatis`, `Semua lagu`). Hindari label kapital semua berjarak lebar.

## Alasan Satu Baris Setiap Keputusan Visual (R-31)
- **Mengapa palet gradien sampul**: Musik bersifat emosional terhadap identitas visual tiap album, sehingga meresapkan gradien sampul ke latar pemutar, mini-player, dan sapuan atas pustaka menyatukan UI dengan lagu yang sedang diputar.
- **Mengapa kontainer tonal solid menggantikan glassmorphism massal**: Permukaan tonal solid memberi batas kontras dan kedalaman yang tegas antar elemen, sedangkan blur kaca di setiap kartu hanya membuat seluruh layar tampak buram dan seragam.
- **Mengapa tipografi Plus Jakarta Sans + Inter tabular**: `Plus Jakarta Sans` memberi bobot ekspresif yang kuat pada judul lagu dan lirik besar, sementara angka tabular `Inter` mencegah angka durasi bergeser setiap detik saat lagu berjalan.
- **Mengapa Floating Capsule Nav + tombol bulat Pencarian terpisah**: Memisahkan aksi pencarian ke tombol bulat di samping kapsul navigasi `Pustaka | Folder` membuat jempol menjangkau navigasi utama dan pencarian dalam satu garis bawah ala Metrolist.
- **Mengapa Mini-Player kapsul dengan cincin progres melingkar di sampul**: Cincin progres yang melingkari sampul bulat menampilkan durasi lagu secara ikonik tanpa memotong tepi bawah kapsul dengan garis tipis yang sulit dilihat.
- **Mengapa sampul Full-Bleed Edge-to-Edge yang melebur ke gradien bawah**: Memenuhi 66% bagian atas layar tanpa bingkai kartu menciptakan imersi visual maksimal ala Metrolist *FullscreenPlayer*, sementara gradasi bawah meleburkan tepi sampul langsung ke warna dominan album sebagai alas teks dan kontrol.
- **Mengapa penggalan lirik diletakkan tepat di atas judul lagu**: Meletakkan 1 baris lirik sinkron aktif tepat di atas judul menjaga mata pengguna tetap berada di satu zona baca dengan informasi lagu, sekaligus menjadi pintasan satu ketuk menuju panggung lirik penuh.
- **Mengapa seekbar tebal bercelah vertikal dan ikon transport putih tanpa bingkai**: Slider tebal `14px` dengan bilah vertikal `32px` bercelah dan titik akhir mengikuti spesifikasi Android 16 Material 3 Expressive, sedangkan tiga ikon transport putih polos berukuran besar menjaga ruang gradien bawah tetap lega dan elegan tanpa tumpukan kotak berlebih.
