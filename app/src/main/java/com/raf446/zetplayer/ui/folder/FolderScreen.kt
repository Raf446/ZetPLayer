package com.raf446.zetplayer.ui.folder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import com.raf446.zetplayer.ui.components.MediaThumbnail
import java.text.DecimalFormat
import java.util.Locale

@Composable
fun FolderScreen(
    folders: List<FolderGroup>,
    mediaItems: List<MediaItemLocal>,
    onPlayQueue: (List<MediaItemLocal>, Int) -> Unit,
    initialPath: String? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var selectedPath by remember(initialPath) { mutableStateOf(initialPath) }
    BackHandler(enabled = selectedPath != null) { selectedPath = parentPath(selectedPath) }

    val prefix = selectedPath?.trim('/')?.takeIf(String::isNotBlank)?.plus("/").orEmpty()
    val childFolders = remember(folders, mediaItems, selectedPath) {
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

    Column(
        modifier
            .fillMaxSize()
            .background(scheme.background)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedPath != null) {
                IconButton(onClick = { selectedPath = parentPath(selectedPath) }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = scheme.onSurface)
                }
            }
            Column(Modifier.weight(1f).padding(start = if (selectedPath == null) 2.dp else 8.dp)) {
                Text(
                    text = selectedPath?.substringAfterLast('/') ?: "Folder",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground
                )
                Text(
                    text = selectedPath ?: "Jelajahi direktori audio lokal",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (currentItems.isNotEmpty()) {
            Button(
                onClick = { onPlayQueue(currentItems, 0) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Text("Putar Semua (${currentItems.size})", Modifier.padding(start = 7.dp), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(childFolders, key = { "folder-${it.path}" }) { folder ->
                FolderEntry(folder) { selectedPath = folder.path }
            }
            itemsIndexed(currentItems, key = { _, item -> "media-${item.uri}" }) { idx, item ->
                MediaEntry(item, onClick = { onPlayQueue(currentItems, idx) })
            }
            if (childFolders.isEmpty() && currentItems.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "Folder audio ini kosong",
                            modifier = Modifier.padding(18.dp),
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderEntry(folder: FolderGroup, onClick: () -> Unit) {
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
                text = "${folder.fileCount} lagu • ${formatBytes(folder.totalSize)}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MediaEntry(item: MediaItemLocal, onClick: () -> Unit) {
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
        MediaThumbnail(item, size = 48.dp)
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
                text = "${item.formatLabel} • ${formatTime(item.duration)}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Putar ${item.title}",
            tint = scheme.primary
        )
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
    while (value >= 1_000 && index < units.lastIndex) {
        value /= 1_000
        index++
    }
    return if (index == 0) "${value.toLong()} ${units[index]}" else "${DecimalFormat("0.#").format(value)} ${units[index]}"
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "--:--"
    val seconds = ms / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
