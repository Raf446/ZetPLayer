package com.raf446.zetplayer.ui.folder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.FolderGroup
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.ui.components.MediaThumbnail
import java.text.DecimalFormat
import java.util.Locale

@Composable
fun FolderScreen(
    folders: List<FolderGroup>,
    mediaItems: List<MediaItemLocal>,
    accent: DynamicAlbumColors,
    onPlay: (MediaItemLocal) -> Unit,
    onPlayAll: (List<MediaItemLocal>) -> Unit,
    initialPath: String? = null,
    modifier: Modifier = Modifier
) {
    var selectedPath by remember(initialPath) { mutableStateOf(initialPath) }
    BackHandler(enabled = selectedPath != null) { selectedPath = parentPath(selectedPath) }

    val prefix = selectedPath?.trim('/')?.takeIf(String::isNotBlank)?.plus("/").orEmpty()
    val childFolders = remember(folders, selectedPath) {
        folders.mapNotNull { folder ->
            val normalized = folder.path.trim('/')
            if (!normalized.startsWith(prefix)) return@mapNotNull null
            val remainder = normalized.removePrefix(prefix)
            val segment = remainder.substringBefore('/')
            if (segment.isBlank()) return@mapNotNull null
            val childPath = prefix + segment
            if (childPath == normalized) {
                folder.copy(name = segment, path = childPath)
            } else {
                val allItems = mediaItems.filter { it.folderPath.trim('/').startsWith("$childPath/") }
                FolderGroup(
                    name = segment,
                    path = childPath,
                    fileCount = allItems.size,
                    totalSize = allItems.sumOf { it.size }
                )
            }
        }.distinctBy { it.path }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }
    val currentItems = remember(mediaItems, selectedPath) {
        if (selectedPath == null) mediaItems.filter { it.folderPath.trim('/').isBlank() }
        else mediaItems.filter { it.folderPath.trim('/') == selectedPath.orEmpty().trim('/') }
            .sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedPath != null) {
                IconButton(onClick = { selectedPath = parentPath(selectedPath) }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            }
            Column(Modifier.weight(1f).padding(start = if (selectedPath == null) 2.dp else 8.dp)) {
                Text(selectedPath?.substringAfterLast('/') ?: "Folder", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Text(selectedPath ?: "Jelajahi penyimpanan lokal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (currentItems.isNotEmpty()) {
            Button(
                onClick = { onPlayAll(currentItems) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent.accent, contentColor = accent.onAccent)
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Text("Putar Semua", Modifier.padding(start = 7.dp), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(childFolders, key = { "folder-${it.path}" }) { folder ->
                FolderEntry(folder) { selectedPath = folder.path }
            }
            items(currentItems, key = { "media-${it.uri}" }) { item ->
                MediaEntry(item, onClick = { onPlay(item) })
            }
            if (childFolders.isEmpty() && currentItems.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Text("Folder ini kosong", Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderEntry(folder: FolderGroup, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(Modifier.size(46.dp), shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text("${folder.fileCount} berkas · ${formatBytes(folder.totalSize)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MediaEntry(item: MediaItemLocal, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaThumbnail(item)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text("${item.formatLabel} · ${formatTime(item.duration)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar ${item.title}", tint = MaterialTheme.colorScheme.primary)
    }
}

private fun parentPath(path: String?): String? {
    val normalized = path?.trim('/') ?: return null
    val parent = normalized.substringBeforeLast('/', "")
    return parent.takeIf(String::isNotBlank)
}

private fun formatBytes(bytes: Long): String {
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.coerceAtLeast(0).toDouble()
    var index = 0
    while (value >= 1_000 && index < units.lastIndex) { value /= 1_000; index++ }
    return if (index == 0) "${value.toLong()} ${units[index]}" else "${DecimalFormat("0.#").format(value)} ${units[index]}"
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "--:--"
    val seconds = ms / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
