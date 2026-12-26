package com.raf446.zetplayer.ui.folder

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raf446.zetplayer.data.model.FolderGroup
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.ui.components.MediaThumbnail
import java.text.DecimalFormat
import java.util.Locale

private enum class FolderSortMode(val label: String) {
    Name("Nama"),
    Size("Ukuran"),
    Count("Jumlah");

    fun next(): FolderSortMode = when (this) {
        Name -> Size
        Size -> Count
        Count -> Name
    }
}

@Composable
fun FolderScreen(
    folders: List<FolderGroup>,
    mediaItems: List<MediaItemLocal>,
    currentTrackUri: String?,
    accent: DynamicAlbumColors,
    searchVisible: Boolean,
    searchQuery: String,
    bottomReservedPadding: Dp,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onPlayQueue: (List<MediaItemLocal>, Int) -> Unit,
    initialPath: String? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var selectedPath by remember(initialPath) { mutableStateOf(initialPath) }
    var sortMode by remember { mutableStateOf(FolderSortMode.Name) }
    var gridLayout by remember { mutableStateOf(true) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchVisible) {
        if (searchVisible) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = selectedPath != null) { selectedPath = parentPath(selectedPath) }

    val query = searchQuery.trim().lowercase()
    val prefix = selectedPath?.trim('/')?.takeIf(String::isNotBlank)?.plus("/").orEmpty()

    val childFolders = remember(folders, mediaItems, selectedPath, sortMode, query) {
        val raw = folders.mapNotNull { folder ->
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
        }.distinctBy { it.path }
            .filter { query.isBlank() || it.name.lowercase().contains(query) || it.path.lowercase().contains(query) }

        when (sortMode) {
            FolderSortMode.Name -> raw.sortedBy { it.name.lowercase(Locale.ROOT) }
            FolderSortMode.Size -> raw.sortedByDescending { it.totalSize }
            FolderSortMode.Count -> raw.sortedByDescending { it.fileCount }
        }
    }

    val currentItems = remember(mediaItems, selectedPath, sortMode, query) {
        val base = if (selectedPath == null) {
            if (query.isNotBlank()) mediaItems
            else mediaItems.filter { it.folderPath.trim('/').isBlank() }
        } else {
            mediaItems.filter { it.folderPath.trim('/') == selectedPath.orEmpty().trim('/') }
        }.filter {
            query.isBlank() ||
                it.title.lowercase().contains(query) ||
                it.artist.orEmpty().lowercase().contains(query) ||
                it.folderPath.lowercase().contains(query)
        }

        when (sortMode) {
            FolderSortMode.Name, FolderSortMode.Count -> base.sortedBy { it.title.lowercase(Locale.ROOT) }
            FolderSortMode.Size -> base.sortedByDescending { it.size }
        }
    }

    val playableBannerQueue = remember(currentItems, mediaItems, selectedPath) {
        if (currentItems.isNotEmpty()) currentItems
        else if (selectedPath != null) {
            val target = selectedPath.orEmpty().trim('/')
            mediaItems.filter { it.folderPath.trim('/').startsWith(target) }
        } else {
            mediaItems
        }
    }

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
            // Top Bar Header with Real Sort & Grid/List Toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (selectedPath != null) 8.dp else 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedPath != null) {
                    IconButton(
                        onClick = { selectedPath = parentPath(selectedPath) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = scheme.onSurface)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = selectedPath?.substringAfterLast('/') ?: "Folder",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedPath ?: "${folders.size} direktori · ${mediaItems.size} berkas",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { sortMode = sortMode.next() },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        shape = CircleShape,
                        color = scheme.surfaceContainerLow,
                        contentColor = scheme.onSurface,
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(sortMode.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        onClick = { gridLayout = !gridLayout },
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = scheme.surfaceContainerLow,
                        contentColor = scheme.onSurface,
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (gridLayout) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.GridView,
                                contentDescription = if (gridLayout) "Ubah ke tampilan daftar" else "Ubah ke tampilan grid",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible Search Input
            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = { Text("Cari nama folder atau berkas audio...", color = scheme.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant) },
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

            // Cover-Gradient Summary Banner with Play All CTA
            if (playableBannerQueue.isNotEmpty()) {
                val bannerShape = RoundedCornerShape(22.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(bannerShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accent.miniGradStart, scheme.surfaceContainerLow)
                            )
                        )
                        .border(1.dp, scheme.outlineVariant, bannerShape)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = selectedPath?.substringAfterLast('/') ?: "Semua folder lokal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Urutan: ${sortMode.label} · ${playableBannerQueue.size} lagu",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { onPlayQueue(playableBannerQueue, 0) },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Putar Semua", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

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
                if (childFolders.isNotEmpty()) {
                    if (gridLayout) {
                        val rows = childFolders.chunked(2)
                        itemsIndexed(rows, key = { idx, _ -> "folder-grid-$idx" }) { _, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { folder ->
                                    val previewTrack = remember(folder.path, mediaItems) {
                                        mediaItems.firstOrNull {
                                            val norm = it.folderPath.trim('/')
                                            norm == folder.path || norm.startsWith("${folder.path}/")
                                        }
                                    }
                                    FolderGridTile(
                                        folder = folder,
                                        previewTrack = previewTrack,
                                        onClick = { selectedPath = folder.path },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(childFolders, key = { "folder-${it.path}" }) { folder ->
                            FolderListEntry(folder) { selectedPath = folder.path }
                        }
                    }
                }

                if (currentItems.isNotEmpty()) {
                    item(key = "files-heading") {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (selectedPath != null) "Berkas di folder ini" else "Berkas audio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onBackground
                        )
                    }
                    itemsIndexed(currentItems, key = { _, item -> "media-${item.uri}" }) { idx, item ->
                        MediaEntry(
                            item = item,
                            isCurrent = item.uri.toString() == currentTrackUri,
                            onClick = { onPlayQueue(currentItems, idx) }
                        )
                    }
                }

                if (childFolders.isEmpty() && currentItems.isEmpty()) {
                    item(key = "folder-empty") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = scheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (query.isNotBlank()) "Folder atau berkas tidak ditemukan" else "Folder audio ini kosong",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )
                                if (query.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onClearSearch,
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text("Reset Pencarian", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderGridTile(
    folder: FolderGroup,
    previewTrack: MediaItemLocal?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (previewTrack != null) {
                MediaThumbnail(item = previewTrack, size = 44.dp, shape = RoundedCornerShape(12.dp))
            } else {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.secondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.FolderOpen, null, tint = scheme.onSecondaryContainer)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${folder.fileCount} lagu",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        Column {
            Text(
                text = folder.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface
            )
            Text(
                text = formatBytes(folder.totalSize),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FolderListEntry(folder: FolderGroup, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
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
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "${folder.fileCount} lagu · ${formatBytes(folder.totalSize)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MediaEntry(
    item: MediaItemLocal,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
            .clip(shape)
            .background(if (isCurrent) scheme.surfaceContainer else scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = if (isCurrent) scheme.primary.copy(alpha = 0.65f) else scheme.outlineVariant.copy(alpha = 0.55f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaThumbnail(item, size = 48.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = item.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) scheme.primary else scheme.onSurface
            )
            Text(
                text = "${item.formatLabel} · ${formatTime(item.duration)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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
