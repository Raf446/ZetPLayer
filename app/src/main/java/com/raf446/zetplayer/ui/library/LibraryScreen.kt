package com.raf446.zetplayer.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raf446.zetplayer.data.local.PlaylistWithTracks
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.theme.ZetThemeMode
import com.raf446.zetplayer.ui.components.MediaThumbnail

private enum class LibraryFilter(val label: String) {
    All("Semua"),
    Artists("Artis"),
    Albums("Album"),
    Lossless("Hi-Res Lossless"),
    Favorites("Disukai"),
    Playlists("Playlist")
}

private data class ArtistBucket(
    val name: String,
    val tracks: List<MediaItemLocal>
)

private data class AlbumBucket(
    val title: String,
    val artist: String,
    val tracks: List<MediaItemLocal>
)

@Composable
fun LibraryScreen(
    index: LocalMediaIndex,
    favoriteUris: Set<String>,
    playlists: List<PlaylistWithTracks>,
    currentTrackUri: String?,
    isPlaying: Boolean,
    accent: DynamicAlbumColors,
    themeMode: ZetThemeMode,
    searchVisible: Boolean,
    searchQuery: String,
    bottomReservedPadding: Dp,
    mediaPermissionGranted: Boolean,
    isScanning: Boolean,
    onCycleTheme: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenFoldersTab: () -> Unit,
    onPlayQueue: (List<MediaItemLocal>, Int) -> Unit,
    onShuffleAll: () -> Unit,
    onToggleFavorite: (MediaItemLocal) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var filter by remember { mutableStateOf(LibraryFilter.All) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchVisible) {
        if (searchVisible) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val query = searchQuery.trim().lowercase()
    val filteredItems = remember(index.items, query) {
        if (query.isBlank()) index.items
        else index.items.filter { item ->
            item.title.lowercase().contains(query) ||
                item.artist.orEmpty().lowercase().contains(query) ||
                item.album.orEmpty().lowercase().contains(query) ||
                item.formatLabel.lowercase().contains(query) ||
                item.folderPath.lowercase().contains(query)
        }
    }

    val losslessItems = remember(filteredItems) {
        filteredItems.filter { it.isLosslessFormat() }
    }
    val favoriteItems = remember(filteredItems, favoriteUris) {
        filteredItems.filter { it.uri.toString() in favoriteUris }
    }
    val artistBuckets = remember(filteredItems) {
        filteredItems
            .groupBy { it.artist?.takeIf(String::isNotBlank) ?: "Artis tidak dikenal" }
            .map { (name, list) -> ArtistBucket(name, list) }
            .sortedBy { it.name.lowercase() }
    }
    val albumBuckets = remember(filteredItems) {
        filteredItems
            .groupBy { it.album?.takeIf(String::isNotBlank) ?: it.folderPath.substringAfterLast('/') }
            .map { (albumTitle, list) ->
                AlbumBucket(
                    title = albumTitle.ifBlank { "Album lokal" },
                    artist = list.firstNotNullOfOrNull { it.artist?.takeIf(String::isNotBlank) } ?: "Audio lokal",
                    tracks = list
                )
            }
            .sortedBy { it.title.lowercase() }
    }
    val speedDialTracks = remember(index.items, favoriteUris) {
        val favs = index.items.filter { it.uri.toString() in favoriteUris }
        val rest = index.items.filterNot { it.uri.toString() in favoriteUris }
        (favs + rest).take(6)
    }
    val totalLosslessCount = remember(index.items) { index.items.count { it.isLosslessFormat() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        // Cover-Gradient Top Wash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(accent.appTopWash, Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // App Bar Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Pustaka",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${index.items.size} lagu · ${index.formattedTotalSize.lowercase()}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onCycleTheme,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = scheme.surfaceContainerLow,
                        contentColor = scheme.onSurface,
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (themeMode) {
                                    ZetThemeMode.CoverGradientDark -> Icons.Rounded.Brightness2
                                    ZetThemeMode.AmoledBlack -> Icons.Rounded.Circle
                                    ZetThemeMode.CoverTonalLight -> Icons.Rounded.LightMode
                                },
                                contentDescription = "Ganti tema (${themeMode.label})",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onRescan,
                        enabled = !isScanning,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = scheme.surfaceContainerLow,
                        contentColor = scheme.onSurface,
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = scheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Pindai ulang penyimpanan audio",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Search Bar (Opened via Detached Search FAB)
            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text("Cari lagu, artis, album, atau format...", color = scheme.onSurfaceVariant)
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = onClearSearch) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian", tint = scheme.primary)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .focusRequester(searchFocusRequester),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainer,
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant,
                        focusedTextColor = scheme.onSurface,
                        unfocusedTextColor = scheme.onSurface,
                        cursorColor = scheme.primary
                    )
                )
            }

            // Filter Chips Shelf
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryFilter.entries.forEach { option ->
                    val label = if (option == LibraryFilter.Favorites) {
                        "Disukai (${favoriteUris.size})"
                    } else {
                        option.label
                    }
                    FilterPill(
                        label = label,
                        selected = filter == option,
                        onClick = { filter = option }
                    )
                }
            }

            // Main Content Feed
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = bottomReservedPadding
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!mediaPermissionGranted) {
                    item(key = "permission-state") {
                        StateActionCard(
                            title = "Akses penyimpanan audio belum aktif",
                            message = "ZetPlayer membutuhkan izin baca berkas musik lokal (READ_MEDIA_AUDIO) untuk memindai koleksi lagu dan folder Anda.",
                            actionLabel = "Berikan Izin",
                            onAction = onRequestPermission
                        )
                    }
                    return@LazyColumn
                }

                if (isScanning && index.items.isEmpty()) {
                    item(key = "scanning-state") {
                        ScanningStateCard()
                    }
                    return@LazyColumn
                }

                when (filter) {
                    LibraryFilter.Artists -> {
                        if (artistBuckets.isEmpty()) {
                            item(key = "artists-empty") {
                                StateActionCard(
                                    title = "Artis tidak ditemukan",
                                    message = if (query.isNotBlank()) "Tidak ada artis yang cocok dengan kata kunci pencarian." else "Pindai ulang penyimpanan untuk memuat daftar artis lokal.",
                                    actionLabel = if (query.isNotBlank()) "Reset Pencarian" else "Pindai Ulang",
                                    onAction = if (query.isNotBlank()) onClearSearch else onRescan
                                )
                            }
                        } else {
                            item(key = "artists-header") {
                                SectionTitleRow("Artis lokal", "${artistBuckets.size} artis")
                            }
                            items(artistBuckets, key = { "artist-${it.name}" }) { bucket ->
                                ArtistCardRow(
                                    bucket = bucket,
                                    onClick = { onPlayQueue(bucket.tracks, 0) }
                                )
                            }
                        }
                    }

                    LibraryFilter.Albums -> {
                        if (albumBuckets.isEmpty()) {
                            item(key = "albums-empty") {
                                StateActionCard(
                                    title = "Album tidak ditemukan",
                                    message = if (query.isNotBlank()) "Tidak ada rilisan album yang cocok dengan pencarian." else "Belum ada album audio yang terdeteksi di perangkat.",
                                    actionLabel = if (query.isNotBlank()) "Reset Pencarian" else "Pindai Ulang",
                                    onAction = if (query.isNotBlank()) onClearSearch else onRescan
                                )
                            }
                        } else {
                            item(key = "albums-header") {
                                SectionTitleRow("Koleksi album", "${albumBuckets.size} rilisan")
                            }
                            val rows = albumBuckets.chunked(2)
                            itemsIndexed(rows, key = { idx, _ -> "album-row-$idx" }) { _, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { album ->
                                        AlbumCoverTile(
                                            album = album,
                                            onClick = { onPlayQueue(album.tracks, 0) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilter.Lossless -> {
                        if (losslessItems.isEmpty()) {
                            item(key = "lossless-empty") {
                                StateActionCard(
                                    title = "Tidak ada berkas lossless",
                                    message = "Belum ditemukan berkas FLAC atau WAV yang sesuai filter.",
                                    actionLabel = "Tampilkan Semua Lagu",
                                    onAction = {
                                        onClearSearch()
                                        filter = LibraryFilter.All
                                    }
                                )
                            }
                        } else {
                            item(key = "lossless-header") {
                                SectionTitleRow("Audio Hi-Res Lossless", "${losslessItems.size} berkas")
                            }
                            itemsIndexed(losslessItems, key = { _, item -> "lossless-${item.uri}" }) { idx, media ->
                                MediaTrackRow(
                                    item = media,
                                    isCurrent = media.uri.toString() == currentTrackUri,
                                    isPlaying = isPlaying,
                                    isFavorite = media.uri.toString() in favoriteUris,
                                    onPlay = { onPlayQueue(losslessItems, idx) },
                                    onToggleFavorite = { onToggleFavorite(media) }
                                )
                            }
                        }
                    }

                    LibraryFilter.Favorites -> {
                        if (favoriteItems.isEmpty()) {
                            item(key = "fav-empty") {
                                StateActionCard(
                                    title = "Belum ada lagu disukai",
                                    message = "Ketuk ikon hati pada lagu mana pun atau di layar pemutar untuk menyimpannya ke koleksi Disukai.",
                                    actionLabel = "Jelajahi Semua Lagu",
                                    onAction = { filter = LibraryFilter.All }
                                )
                            }
                        } else {
                            item(key = "fav-header") {
                                SectionTitleRow("Lagu disukai", "${favoriteItems.size} lagu")
                            }
                            itemsIndexed(favoriteItems, key = { _, item -> "fav-${item.uri}" }) { idx, media ->
                                MediaTrackRow(
                                    item = media,
                                    isCurrent = media.uri.toString() == currentTrackUri,
                                    isPlaying = isPlaying,
                                    isFavorite = true,
                                    onPlay = { onPlayQueue(favoriteItems, idx) },
                                    onToggleFavorite = { onToggleFavorite(media) }
                                )
                            }
                        }
                    }

                    LibraryFilter.Playlists -> {
                        if (playlists.isEmpty()) {
                            item(key = "playlist-empty") {
                                StateActionCard(
                                    title = "Belum ada playlist lokal",
                                    message = "Daftar putar lokal yang Anda simpan akan muncul di bagian ini.",
                                    actionLabel = "Lihat Semua Lagu",
                                    onAction = { filter = LibraryFilter.All }
                                )
                            }
                        } else {
                            item(key = "playlist-header") {
                                SectionTitleRow("Playlist lokal", "${playlists.size} daftar")
                            }
                            items(playlists, key = { "playlist-${it.playlist.playlistId}" }) { playlist ->
                                PlaylistRow(playlist, onClick = { onOpenPlaylist(playlist.playlist.playlistId) })
                            }
                        }
                    }

                    LibraryFilter.All -> {
                        if (filteredItems.isEmpty()) {
                            item(key = "all-empty") {
                                StateActionCard(
                                    title = if (query.isNotBlank()) "Lagu tidak ditemukan" else "Pustaka masih kosong",
                                    message = if (query.isNotBlank()) {
                                        "Tidak ada judul, artis, atau format yang cocok dengan pencarian Anda."
                                    } else {
                                        "Tidak ditemukan berkas audio di perangkat. Tambahkan musik lalu pindai ulang."
                                    },
                                    actionLabel = if (query.isNotBlank()) "Bersihkan Pencarian" else "Pindai Ulang",
                                    onAction = if (query.isNotBlank()) onClearSearch else onRescan
                                )
                            }
                        } else {
                            if (query.isBlank() && speedDialTracks.isNotEmpty()) {
                                // Metrolist Speed Dial (3x2 Square Artwork Grid)
                                item(key = "speed-dial") {
                                    SpeedDialSection(
                                        tracks = speedDialTracks,
                                        allTracks = index.items,
                                        currentTrackUri = currentTrackUri,
                                        favoriteUris = favoriteUris,
                                        onShuffleAll = onShuffleAll,
                                        onPlayTrack = { selected ->
                                            val startIdx = index.items.indexOfFirst { it.uri == selected.uri }.coerceAtLeast(0)
                                            onPlayQueue(index.items, startIdx)
                                        }
                                    )
                                }

                                // Metrolist Expressive Collection Cover Shelf
                                item(key = "collection-covers") {
                                    CollectionCoverShelf(
                                        favoriteCount = favoriteUris.size,
                                        totalCount = index.items.size,
                                        losslessCount = totalLosslessCount,
                                        folderCount = index.folders.size,
                                        accent = accent,
                                        onOpenFavorites = { filter = LibraryFilter.Favorites },
                                        onShuffleAll = onShuffleAll,
                                        onOpenLossless = { filter = LibraryFilter.Lossless },
                                        onOpenFolders = onOpenFoldersTab
                                    )
                                }
                            }

                            item(key = "songs-header") {
                                Spacer(Modifier.height(4.dp))
                                SectionTitleRow(
                                    title = if (query.isNotBlank()) "Hasil pencarian" else "Semua lagu",
                                    countLabel = "${filteredItems.size} lagu"
                                )
                            }

                            itemsIndexed(filteredItems, key = { _, item -> "media-${item.uri}" }) { idx, media ->
                                MediaTrackRow(
                                    item = media,
                                    isCurrent = media.uri.toString() == currentTrackUri,
                                    isPlaying = isPlaying,
                                    isFavorite = media.uri.toString() in favoriteUris,
                                    onPlay = { onPlayQueue(filteredItems, idx) },
                                    onToggleFavorite = { onToggleFavorite(media) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialSection(
    tracks: List<MediaItemLocal>,
    @Suppress("UNUSED_PARAMETER") allTracks: List<MediaItemLocal>,
    currentTrackUri: String?,
    favoriteUris: Set<String>,
    onShuffleAll: () -> Unit,
    onPlayTrack: (MediaItemLocal) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pintasan cepat",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onBackground
            )
            Surface(
                onClick = onShuffleAll,
                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                shape = CircleShape,
                color = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text("Acak", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        val rows = tracks.chunked(3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isCurrent = item.uri.toString() == currentTrackUri
                        val isFav = item.uri.toString() in favoriteUris
                        val tileShape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(tileShape)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) scheme.primary else scheme.outlineVariant.copy(alpha = 0.6f),
                                    shape = tileShape
                                )
                                .clickable { onPlayTrack(item) }
                        ) {
                            MediaThumbnail(
                                item = item,
                                size = 200.dp,
                                shape = tileShape,
                                showBorder = false,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.35f to Color.Transparent,
                                            1.00f to Color.Black.copy(alpha = 0.84f)
                                        )
                                    )
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Diputar",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isFav) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = Color(0xFFFF9AA6),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionCoverShelf(
    favoriteCount: Int,
    totalCount: Int,
    losslessCount: Int,
    folderCount: Int,
    accent: DynamicAlbumColors,
    onOpenFavorites: () -> Unit,
    onShuffleAll: () -> Unit,
    onOpenLossless: () -> Unit,
    onOpenFolders: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Koleksi otomatis",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
            fontWeight = FontWeight.ExtraBold,
            color = scheme.onBackground
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "tile-liked") {
                ExpressiveCollectionTile(
                    title = "Disukai",
                    subtitle = "$favoriteCount lagu favorit",
                    icon = Icons.Rounded.Favorite,
                    gradStart = Color(0xFFF45C7F),
                    gradEnd = Color(0xFFB3193E),
                    iconTint = Color(0xFF3B0411),
                    onClick = onOpenFavorites
                )
            }
            item(key = "tile-shuffle") {
                ExpressiveCollectionTile(
                    title = "Putar acak",
                    subtitle = "$totalCount lagu siap",
                    icon = Icons.Rounded.Shuffle,
                    gradStart = accent.coverGradTop,
                    gradEnd = accent.dominant,
                    iconTint = Color.White,
                    onClick = onShuffleAll
                )
            }
            item(key = "tile-lossless") {
                ExpressiveCollectionTile(
                    title = "Hi-Res FLAC",
                    subtitle = "$losslessCount berkas lossless",
                    icon = Icons.Rounded.GraphicEq,
                    gradStart = Color(0xFF5FD9B9),
                    gradEnd = Color(0xFF136E58),
                    iconTint = Color(0xFF062920),
                    onClick = onOpenLossless
                )
            }
            item(key = "tile-folders") {
                ExpressiveCollectionTile(
                    title = "Folder lokal",
                    subtitle = "$folderCount direktori",
                    icon = Icons.Rounded.FolderOpen,
                    gradStart = Color(0xFFF5B958),
                    gradEnd = Color(0xFFB56512),
                    iconTint = Color(0xFF361902),
                    onClick = onOpenFolders
                )
            }
        }
    }
}

@Composable
private fun ExpressiveCollectionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradStart: Color,
    gradEnd: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(122.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(colors = listOf(gradStart, gradEnd))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(44.dp)
            )
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionTitleRow(title: String, countLabel: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
            fontWeight = FontWeight.ExtraBold,
            color = scheme.onBackground
        )
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
        shape = CircleShape,
        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) scheme.outline.copy(alpha = 0.65f) else scheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MediaTrackRow(
    item: MediaItemLocal,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isCurrent) scheme.surfaceContainer else Color.Transparent)
            .then(
                if (isCurrent) Modifier.border(1.dp, scheme.outlineVariant, shape)
                else Modifier
            )
            .clickable(onClick = onPlay)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
            MediaThumbnail(item, size = 50.dp)
            if (isCurrent) {
                PlayingEqualizerOverlay(isPlaying = isPlaying, modifier = Modifier.matchParentSize())
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = item.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) scheme.primary else scheme.onSurface
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FormatTag(item.formatLabel)
                Text(
                    text = listOfNotNull(item.artist, item.album).joinToString(" · ").ifBlank { item.folderPath },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = formatDuration(item.duration),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurfaceVariant
        )

        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Hapus dari disukai" else "Tambah ke disukai",
                tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PlayingEqualizerOverlay(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eqBars")
    val h1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.80f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.52f))
            .padding(bottom = 11.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(16.dp)
        ) {
            listOf(h1, h2, h3).forEach { frac ->
                val barFraction = if (isPlaying) frac else 0.28f
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp * barFraction)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun ArtistCardRow(bucket: ArtistBucket, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val first = bucket.tracks.first()
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaThumbnail(item = first, size = 52.dp, shape = CircleShape)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = bucket.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${bucket.tracks.size} lagu · ${first.album ?: "Koleksi lokal"}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Putar ${bucket.name}",
                tint = scheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun AlbumCoverTile(
    album: AlbumBucket,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val lead = album.tracks.first()
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), shape)
        ) {
            MediaThumbnail(
                item = lead,
                size = 240.dp,
                shape = shape,
                showBorder = false,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = lead.formatLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${album.artist} · ${album.tracks.size} lagu",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlaylistRow(playlist: PlaylistWithTracks, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(13.dp),
            color = scheme.secondaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicNote, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = playlist.playlist.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "${playlist.tracks.size} lagu",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Icon(Icons.Rounded.PlayArrow, "Buka playlist", tint = scheme.primary)
    }
}

@Composable
private fun FormatTag(text: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(scheme.surfaceContainerHigh)
            .padding(horizontal = 6.dp, vertical = 1.5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.ExtraBold,
            color = scheme.onSurface
        )
    }
}

@Composable
private fun ScanningStateCard() {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant, shape)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.5.dp,
            color = scheme.primary
        )
        Column {
            Text(
                text = "Memindai MediaStore.Audio...",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "Membaca metadata audio lokal dan mengekstrak palet sampul",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StateActionCard(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = scheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Text(actionLabel, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun MediaItemLocal.isLosslessFormat(): Boolean {
    val upper = formatLabel.uppercase()
    return upper == "FLAC" || upper == "WAV" || upper == "ALAC" || upper == "AIFF"
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
