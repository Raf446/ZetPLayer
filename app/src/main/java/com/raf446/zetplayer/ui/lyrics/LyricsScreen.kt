package com.raf446.zetplayer.ui.lyrics

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.LyricLine
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.theme.ZetColors
import com.raf446.zetplayer.ui.components.MediaThumbnail
import java.util.Locale

@Composable
fun LyricsScreen(
    track: MediaItemLocal,
    lines: List<LyricLine>,
    isSynced: Boolean,
    sourceLabel: String,
    activeLyricIndex: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    offsetMs: Long,
    accent: DynamicAlbumColors,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onOffsetChange: (Long) -> Unit,
    onChooseLrc: (Uri) -> Unit,
    onSearchOnline: (String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pickerMessage by remember { mutableStateOf<String?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var queryTitle by remember(track.uri) { mutableStateOf(track.title) }
    var queryArtist by remember(track.uri) { mutableStateOf(track.artist.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (queryDisplayName(context, uri)?.substringAfterLast('.', "")?.equals("lrc", true) == true) {
                runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                pickerMessage = null
                onChooseLrc(uri)
            } else {
                pickerMessage = "Pilih berkas dengan ekstensi .lrc"
            }
        }
    }

    LaunchedEffect(activeLyricIndex, lines.size, isSynced) {
        if (isSynced && activeLyricIndex in lines.indices) {
            listState.animateScrollToItem(activeLyricIndex, scrollOffset = -110)
        }
    }

    Box(modifier.fillMaxSize().background(ZetColors.Background)) {
        // Clamped subtle ambient radial gradient (alpha <= 0.20f)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.ambientGlow.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = ZetColors.TextPrimary)
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = ZetColors.Card,
                    border = BorderStroke(1.dp, ZetColors.Border)
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaThumbnail(track, size = 38.dp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(
                                text = if (lines.isEmpty()) "Lirik" else "$sourceLabel${if (isSynced) " • Sinkron" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZetColors.Accent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = ZetColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Search, contentDescription = "Cari Lirik", tint = ZetColors.TextSecondary)
                        }
                        IconButton(
                            onClick = { onSearchOnline(queryTitle, queryArtist.takeIf { it.isNotBlank() }) },
                            enabled = !isLoading,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Muat Ulang", tint = ZetColors.TextSecondary)
                        }
                        IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda" else "Putar",
                                tint = ZetColors.Accent
                            )
                        }
                    }
                }
            }

            when {
                isLoading -> {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = ZetColors.Accent, modifier = Modifier.size(34.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Mencari lirik online...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ZetColors.TextPrimary
                        )
                        Text(
                            text = "Memeriksa NetEase & cadangan lirik",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZetColors.TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                lines.isEmpty() -> {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ZetColors.Card,
                            border = BorderStroke(1.dp, ZetColors.Border)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = ZetColors.Accent,
                                modifier = Modifier.padding(14.dp).size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Lirik tidak ditemukan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ZetColors.TextPrimary
                        )
                        Text(
                            text = "Ubah kata kunci pencarian jika metadata berkas kurang rapi, muat ulang, atau pilih berkas .lrc lokal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZetColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showSearchDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ZetColors.Accent,
                                    contentColor = ZetColors.OnAccent
                                )
                            ) {
                                Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cari Lirik", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { onSearchOnline(queryTitle, queryArtist.takeIf { it.isNotBlank() }) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ZetColors.Border)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp), tint = ZetColors.TextPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Muat Ulang", color = ZetColors.TextPrimary)
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(lines, key = { index, line -> "${line.timeMs}-$index" }) { index, line ->
                            LyricLineRow(
                                line = line,
                                isSynced = isSynced,
                                active = isSynced && index == activeLyricIndex,
                                onClick = { if (isSynced && line.timeMs >= 0L) onSeek(line.timeMs) }
                            )
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ZetColors.Card,
                    border = BorderStroke(1.dp, ZetColors.Border)
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSynced && lines.isNotEmpty()) {
                            OffsetButton("-0.1s") { onOffsetChange(offsetMs - 100L) }
                            Text(
                                text = "Offset ${formatOffset(offsetMs)}",
                                modifier = Modifier.padding(horizontal = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ZetColors.Accent
                            )
                            OffsetButton("+0.1s") { onOffsetChange(offsetMs + 100L) }
                        }
                        OffsetButton("Cari Lirik") { showSearchDialog = true }
                        Button(
                            onClick = { picker.launch(arrayOf("text/*", "application/octet-stream")) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZetColors.Accent,
                                contentColor = ZetColors.OnAccent
                            )
                        ) {
                            Text("Pilih .LRC", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                pickerMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }

    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            containerColor = ZetColors.Card,
            titleContentColor = ZetColors.TextPrimary,
            textContentColor = ZetColors.TextPrimary,
            title = { Text("Cari Lirik Online", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sesuaikan judul dan artis untuk hasil lirik sinkron yang lebih akurat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZetColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = queryTitle,
                        onValueChange = { queryTitle = it },
                        label = { Text("Judul Lagu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ZetColors.Elevated,
                            unfocusedContainerColor = ZetColors.Elevated,
                            focusedBorderColor = ZetColors.Accent,
                            unfocusedBorderColor = ZetColors.Border,
                            focusedTextColor = ZetColors.TextPrimary,
                            unfocusedTextColor = ZetColors.TextPrimary,
                            focusedLabelColor = ZetColors.Accent,
                            unfocusedLabelColor = ZetColors.TextSecondary
                        )
                    )
                    OutlinedTextField(
                        value = queryArtist,
                        onValueChange = { queryArtist = it },
                        label = { Text("Artis (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ZetColors.Elevated,
                            unfocusedContainerColor = ZetColors.Elevated,
                            focusedBorderColor = ZetColors.Accent,
                            unfocusedBorderColor = ZetColors.Border,
                            focusedTextColor = ZetColors.TextPrimary,
                            unfocusedTextColor = ZetColors.TextPrimary,
                            focusedLabelColor = ZetColors.Accent,
                            unfocusedLabelColor = ZetColors.TextSecondary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSearchDialog = false
                        onSearchOnline(queryTitle.trim(), queryArtist.trim().takeIf { it.isNotBlank() })
                    },
                    enabled = queryTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZetColors.Accent,
                        contentColor = ZetColors.OnAccent
                    )
                ) {
                    Text("Cari", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSearchDialog = false }) {
                    Text("Batal", color = ZetColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LyricLineRow(
    line: LyricLine,
    isSynced: Boolean,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (isSynced && line.timeMs >= 0L) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSynced) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(if (active) 34.dp else 24.dp)
                    .clip(CircleShape)
                    .background(if (active) ZetColors.Accent else Color.Transparent)
            )
        }
        Column(Modifier.weight(1f).padding(start = if (isSynced) 12.dp else 2.dp)) {
            if (isSynced && line.timeMs >= 0L) {
                Text(
                    text = formatLyricTime(line.timeMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) ZetColors.Accent else ZetColors.TextSecondary.copy(alpha = 0.6f)
                )
            }
            Text(
                text = line.text,
                style = if (active) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    !isSynced -> ZetColors.TextPrimary
                    active -> ZetColors.TextPrimary
                    else -> ZetColors.TextSecondary.copy(alpha = 0.62f)
                },
                modifier = Modifier.padding(top = if (isSynced) 2.dp else 0.dp),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OffsetButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ZetColors.Elevated,
        border = BorderStroke(1.dp, ZetColors.Border)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = ZetColors.TextPrimary
        )
    }
}

private fun formatOffset(offsetMs: Long): String {
    val seconds = offsetMs / 1_000f
    return if (offsetMs == 0L) "0.0s" else String.format(Locale.ROOT, "%+.1fs", seconds)
}

private fun formatLyricTime(timeMs: Long): String {
    val seconds = timeMs.coerceAtLeast(0L) / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun queryDisplayName(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
} catch (_: SecurityException) {
    null
}
