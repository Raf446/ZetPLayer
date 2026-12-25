package com.raf446.zetplayer.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.local.PlaylistWithTracks
import com.raf446.zetplayer.data.local.VideoProgressEntity
import com.raf446.zetplayer.data.model.FolderGroup
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.ui.components.MediaThumbnail

private enum class LibraryFilter(val label: String) {
    Folder("Folder"), Audio("Audio"), Video("Video"), Playlist("Playlist")
}

@Composable
fun LibraryScreen(
    index: LocalMediaIndex,
    favoriteUris: Set<String>,
    videoProgress: List<VideoProgressEntity>,
    playlists: List<PlaylistWithTracks>,
    mediaPermissionGranted: Boolean,
    isScanning: Boolean,
    accent: DynamicAlbumColors,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onPlay: (MediaItemLocal) -> Unit,
    onContinueVideo: (MediaItemLocal, Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(LibraryFilter.Audio) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val latestProgress = videoProgress.firstOrNull { it.durationMs > 0 && it.positionMs < it.durationMs - 5_000L }
    val continueVideo = latestProgress?.let { progress -> index.items.firstOrNull { it.uri.toString() == progress.mediaUri } }
    val query = searchText.trim().lowercase()
    val visibleItems = index.items.filter { item ->
        val filterMatches = favoritesOnly || when (filter) {
            LibraryFilter.Folder -> true
            LibraryFilter.Audio -> !item.isVideo
            LibraryFilter.Video -> item.isVideo
            LibraryFilter.Playlist -> false
        }
        filterMatches && (!favoritesOnly || item.uri.toString() in favoriteUris) &&
            (query.isBlank() || item.title.lowercase().contains(query) ||
                item.artist.orEmpty().lowercase().contains(query) || item.folderPath.lowercase().contains(query))
    }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Pustaka", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(7.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                ) {
                    Text(index.formattedTotalSize, Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = {
                val showSearch = !searchVisible
                searchVisible = showSearch
                if (!showSearch) searchText = ""
            }) {
                Icon(Icons.Rounded.Search, contentDescription = "Cari media")
            }
            IconButton(onClick = onRescan, enabled = !isScanning) {
                if (isScanning) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Refresh, contentDescription = "Pindai ulang folder")
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                singleLine = true,
                placeholder = { Text("Cari judul, artis, atau folder") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent.accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "bento") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ContinueWatchingCard(
                        item = continueVideo,
                        progress = latestProgress,
                        onClick = { if (continueVideo != null && latestProgress != null) onContinueVideo(continueVideo, latestProgress.positionMs) },
                        modifier = Modifier.weight(1.55f)
                    )
                    FavoritesCard(
                        count = favoriteUris.size,
                        selected = favoritesOnly,
                        accent = accent.accent,
                        onClick = { favoritesOnly = !favoritesOnly },
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }

            item(key = "filters") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryFilter.entries.forEach { option ->
                        FilterPill(option.label, filter == option && !favoritesOnly) {
                            filter = option
                            favoritesOnly = false
                        }
                    }
                }
            }

            if (!mediaPermissionGranted) {
                item(key = "permission") {
                    EmptyCard(
                        title = "Izinkan akses media",
                        message = "ZetPlayer hanya memindai audio dan video yang tersimpan di perangkat.",
                        actionLabel = "Beri izin",
                        onAction = onRequestPermission
                    )
                }
            } else if (filter == LibraryFilter.Playlist) {
                if (playlists.isEmpty()) {
                    item(key = "playlist-empty") { EmptyCard("Belum ada playlist", "Playlist lokal Anda akan muncul di sini.") }
                } else {
                    items(playlists, key = { "playlist-${it.playlist.playlistId}" }) { playlist ->
                        PlaylistRow(playlist, onClick = { onOpenPlaylist(playlist.playlist.playlistId) })
                    }
                }
            } else if (filter == LibraryFilter.Folder && !favoritesOnly && query.isBlank()) {
                if (index.folders.isEmpty()) {
                    item(key = "folder-empty") { EmptyCard("Folder belum ditemukan", "Pindai ulang untuk memperbarui pustaka lokal.", "Pindai ulang", onRescan) }
                } else {
                    items(index.folders, key = { "folder-${it.path}" }) { folder ->
                        FolderRow(folder, onClick = { onOpenFolder(folder.path) })
                    }
                }
            } else {
                if (visibleItems.isEmpty()) {
                    item(key = "media-empty") {
                        EmptyCard(
                            if (favoritesOnly) "Belum ada favorit" else "Media tidak ditemukan",
                            if (favoritesOnly) "Tandai audio atau video sebagai favorit untuk menemukannya di sini." else "Coba kata kunci lain atau pindai ulang folder."
                        )
                    }
                } else {
                    items(visibleItems, key = { "media-${it.uri}" }) { media ->
                        MediaRow(media, onClick = { onPlay(media) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItemLocal?,
    progress: VideoProgressEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(164.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.72f))
    ) {
        Box(Modifier.fillMaxSize()) {
            if (item != null) {
                MediaThumbnail(item, Modifier.matchParentSize(), size = 164.dp)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)))
            }
            Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Lanjut Tonton", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (item?.hasSubtitle == true) TinyBadge("${item.formatLabel} · ${subtitleLabel(item)}")
                }
                Column {
                    Text(
                        item?.title ?: "Belum ada video",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = if (progress != null && progress.durationMs > 0) (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f) else 0f,
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                    if (item != null && progress != null) {
                        Text("${formatDuration(progress.positionMs)} tersimpan", style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.74f), modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesCard(count: Int, selected: Boolean, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(164.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) accent.copy(alpha = 0.17f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.52f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.72f))
    ) {
        Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
            Column {
                Text("Favorit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("$count berkas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Text(label, Modifier.padding(horizontal = 16.dp, vertical = 9.dp), color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun FolderRow(folder: FolderGroup, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(Modifier.size(46.dp), shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary) }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text("${folder.fileCount} berkas · ${android.text.format.Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, folder.totalSize)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MediaRow(item: MediaItemLocal, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaThumbnail(item)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                listOfNotNull(item.artist, item.album).joinToString(" · ").ifBlank { item.folderPath },
                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TinyBadge(item.formatLabel)
                if (item.isVideo && item.hasSubtitle) TinyBadge(subtitleLabel(item))
                Text(formatDuration(item.duration), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onClick) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar ${item.title}", tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun PlaylistRow(playlist: PlaylistWithTracks, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(playlist.playlist.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text("${playlist.tracks.size} lagu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.PlayArrow, "Buka playlist", tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun TinyBadge(text: String) {
    Surface(color = Color.Black.copy(alpha = 0.36f), shape = CircleShape, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.13f))) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun EmptyCard(title: String, message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun subtitleLabel(item: MediaItemLocal): String =
    item.subtitleUri?.lastPathSegment?.substringAfterLast('.', "SRT")?.uppercase() ?: "SRT"
