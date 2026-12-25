package com.raf446.zetplayer.ui.library

import android.text.format.Formatter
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.local.PlaylistWithTracks
import com.raf446.zetplayer.data.model.FolderGroup
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.ui.components.MediaThumbnail

private enum class LibraryFilter(val label: String) {
    Audio("Audio"),
    Folder("Folder"),
    Playlist("Playlist")
}

@Composable
fun LibraryScreen(
    index: LocalMediaIndex,
    favoriteUris: Set<String>,
    playlists: List<PlaylistWithTracks>,
    mediaPermissionGranted: Boolean,
    isScanning: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onPlayQueue: (List<MediaItemLocal>, Int) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var filter by remember { mutableStateOf(LibraryFilter.Audio) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val query = searchText.trim().lowercase()
    val visibleItems = remember(index.items, filter, favoritesOnly, favoriteUris, query) {
        index.items.filter { item ->
            val filterMatches = favoritesOnly || filter != LibraryFilter.Playlist
            filterMatches &&
                (!favoritesOnly || item.uri.toString() in favoriteUris) &&
                (query.isBlank() ||
                    item.title.lowercase().contains(query) ||
                    item.artist.orEmpty().lowercase().contains(query) ||
                    item.album.orEmpty().lowercase().contains(query) ||
                    item.folderPath.lowercase().contains(query))
        }
    }

    Column(modifier.fillMaxSize().background(scheme.background)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Pustaka",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = scheme.surfaceContainerLow,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Text(
                        text = "${index.items.size} Lagu • ${index.formattedTotalSize}",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = {
                val showSearch = !searchVisible
                searchVisible = showSearch
                if (!showSearch) searchText = ""
            }) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Cari audio",
                    tint = if (searchVisible) scheme.primary else scheme.onSurface
                )
            }
            IconButton(onClick = onRescan, enabled = !isScanning) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = scheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Pindai ulang folder",
                        tint = scheme.onSurface
                    )
                }
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                singleLine = true,
                placeholder = { Text("Cari judul, artis, album, atau folder", color = scheme.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = scheme.onSurfaceVariant) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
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

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "quick-cards") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ShuffleAudioCard(
                        trackCount = index.items.size,
                        onClick = onShuffleAll,
                        modifier = Modifier.weight(1.4f)
                    )
                    FavoritesCard(
                        count = favoriteUris.size,
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "filters") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryFilter.entries.forEach { option ->
                        FilterPill(
                            label = option.label,
                            selected = filter == option && !favoritesOnly,
                            onClick = {
                                filter = option
                                favoritesOnly = false
                            }
                        )
                    }
                }
            }

            if (!mediaPermissionGranted) {
                item(key = "permission") {
                    EmptyCard(
                        title = "Izinkan akses audio",
                        message = "ZetPlayer memindai berkas musik dan audio yang tersimpan di perangkat Anda.",
                        actionLabel = "Beri Izin",
                        onAction = onRequestPermission
                    )
                }
            } else if (filter == LibraryFilter.Playlist && !favoritesOnly) {
                if (playlists.isEmpty()) {
                    item(key = "playlist-empty") {
                        EmptyCard(
                            title = "Belum ada playlist",
                            message = "Playlist audio lokal Anda akan ditampilkan di sini."
                        )
                    }
                } else {
                    items(playlists, key = { "playlist-${it.playlist.playlistId}" }) { playlist ->
                        PlaylistRow(playlist, onClick = { onOpenPlaylist(playlist.playlist.playlistId) })
                    }
                }
            } else if (filter == LibraryFilter.Folder && !favoritesOnly && query.isBlank()) {
                if (index.folders.isEmpty()) {
                    item(key = "folder-empty") {
                        EmptyCard(
                            title = "Folder belum ditemukan",
                            message = "Pindai ulang untuk memperbarui pustaka audio lokal.",
                            actionLabel = "Pindai Ulang",
                            onAction = onRescan
                        )
                    }
                } else {
                    items(index.folders, key = { "folder-${it.path}" }) { folder ->
                        FolderRow(folder, onClick = { onOpenFolder(folder.path) })
                    }
                }
            } else {
                if (visibleItems.isEmpty()) {
                    item(key = "media-empty") {
                        EmptyCard(
                            title = if (favoritesOnly) "Belum ada favorit" else "Audio tidak ditemukan",
                            message = if (favoritesOnly) {
                                "Tandai lagu sebagai favorit pada layar pemutar untuk menyimpannya di sini."
                            } else {
                                "Tidak ada berkas audio yang cocok. Coba kata kunci lain atau pindai ulang."
                            }
                        )
                    }
                } else {
                    itemsIndexed(visibleItems, key = { _, item -> "media-${item.uri}" }) { itemIndex, media ->
                        MediaRow(
                            item = media,
                            onClick = { onPlayQueue(visibleItems, itemIndex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShuffleAudioCard(
    trackCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = trackCount > 0, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(
            Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
                TinyBadge(if (trackCount > 0) "$trackCount lagu" else "Kosong")
            }
            Column {
                Text(
                    text = "Putar Acak",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (trackCount > 0) "Mulai antrean acak instan" else "Tambahkan audio ke perangkat",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FavoritesCard(
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) scheme.secondaryContainer else scheme.surfaceContainer
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) scheme.primary.copy(alpha = 0.6f) else scheme.outlineVariant.copy(alpha = 0.75f)
        )
    ) {
        Column(
            Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = if (selected) scheme.onPrimaryContainer else scheme.primary,
                    modifier = Modifier.padding(8.dp).size(18.dp)
                )
            }
            Column {
                Text(
                    text = "Favorit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) scheme.onSecondaryContainer else scheme.onSurface
                )
                Text(
                    text = "$count lagu",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) scheme.onSecondaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) scheme.outline.copy(alpha = 0.55f) else scheme.outlineVariant
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 17.dp, vertical = 8.dp),
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun FolderRow(folder: FolderGroup, onClick: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(13.dp),
            color = scheme.secondaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FolderOpen, null, tint = scheme.onSecondaryContainer)
            }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(
                text = folder.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface
            )
            Text(
                text = "${folder.fileCount} lagu • ${Formatter.formatShortFileSize(context, folder.totalSize)}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MediaRow(item: MediaItemLocal, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaThumbnail(item, size = 50.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = item.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface
            )
            Text(
                text = listOfNotNull(item.artist, item.album).joinToString(" • ").ifBlank { item.folderPath },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TinyBadge(item.formatLabel)
                Text(
                    text = formatDuration(item.duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Putar ${item.title}",
                tint = scheme.primary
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
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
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
                fontWeight = FontWeight.Medium,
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
private fun TinyBadge(text: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyCard(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
