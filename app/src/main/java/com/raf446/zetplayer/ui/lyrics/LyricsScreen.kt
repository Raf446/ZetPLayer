package com.raf446.zetplayer.ui.lyrics

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.LyricLine
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.ui.components.MediaThumbnail
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun LyricsScreen(
    track: MediaItemLocal,
    lines: List<LyricLine>,
    activeLyricIndex: Int,
    positionMs: Long,
    isPlaying: Boolean,
    offsetMs: Long,
    accent: DynamicAlbumColors,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onOffsetChange: (Long) -> Unit,
    onChooseLrc: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pickerMessage by remember { mutableStateOf<String?>(null) }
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

    LaunchedEffect(activeLyricIndex, lines.size) {
        if (activeLyricIndex >= 0 && activeLyricIndex < lines.size) {
            listState.animateScrollToItem(activeLyricIndex, scrollOffset = -110)
        }
    }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCollapse) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali") }
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Row(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    MediaThumbnail(track, size = 38.dp)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text("LRC Lokal", style = MaterialTheme.typography.labelSmall, color = accent.accent, fontWeight = FontWeight.SemiBold)
                        Text(track.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar", tint = accent.accent)
                    }
                }
            }
        }

        if (lines.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Sync, null, tint = accent.accent, modifier = Modifier.size(31.dp))
                Spacer(Modifier.height(12.dp))
                Text("Lirik lokal belum tersedia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Pilih berkas .lrc dari penyimpanan perangkat.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 23.dp, end = 23.dp, top = 24.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)
            ) {
                itemsIndexed(lines, key = { index, line -> "${line.timeMs}-$index" }) { index, line ->
                    LyricLineRow(
                        line = line,
                        active = index == activeLyricIndex,
                        accent = accent.accent,
                        onClick = { onSeek(line.timeMs) }
                    )
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = Color(0xEE191E27),
                border = BorderStroke(1.dp, accent.accent.copy(alpha = 0.25f))
            ) {
                Row(Modifier.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OffsetButton("-0.1s") { onOffsetChange(offsetMs - 100L) }
                    Text("Offset ${formatOffset(offsetMs)}", Modifier.padding(horizontal = 7.dp),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent.accent)
                    OffsetButton("+0.1s") { onOffsetChange(offsetMs + 100L) }
                    Spacer(Modifier.width(3.dp))
                    Button(
                        onClick = { picker.launch(arrayOf("text/*", "application/octet-stream")) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.accent, contentColor = accent.onAccent)
                    ) { Text("Pilih .LRC", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                }
            }
            pickerMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp)) }
        }
    }
}

@Composable
private fun LyricLineRow(line: LyricLine, active: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(3.dp).height(if (active) 34.dp else 25.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color.Transparent)
        )
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(formatLyricTime(line.timeMs), style = MaterialTheme.typography.labelSmall,
                color = if (active) accent.copy(alpha = 0.84f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
            Text(
                line.text,
                style = if (active) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                modifier = Modifier.padding(top = 3.dp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OffsetButton(label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.84f)) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium)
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
    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
} catch (_: SecurityException) {
    null
}
