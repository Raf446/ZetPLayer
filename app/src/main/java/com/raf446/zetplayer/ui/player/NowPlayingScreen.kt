package com.raf446.zetplayer.ui.player

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.player.PlaybackMode
import com.raf446.zetplayer.player.PlaybackRepeatMode
import com.raf446.zetplayer.player.SafeEqualizer
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.ui.components.MediaThumbnail
import com.raf446.zetplayer.ui.components.WaveformSeekBar

private enum class PlayerSheet { Queue, Equalizer, FileInfo }

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun NowPlayingScreen(
    track: MediaItemLocal,
    queue: List<MediaItemLocal>,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    playbackMode: PlaybackMode,
    shuffleEnabled: Boolean,
    repeatMode: PlaybackRepeatMode,
    isFavorite: Boolean,
    equalizerState: SafeEqualizer.EqualizerState,
    accent: DynamicAlbumColors,
    onCollapse: () -> Unit,
    onModeSelected: (PlaybackMode) -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onFavorite: () -> Unit,
    onQueueItem: (Int) -> Unit,
    onLyrics: () -> Unit,
    onEqualizerPreset: (Int) -> Unit,
    onEqualizerGain: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }
    Column(modifier.fillMaxSize()) {
        PlayerTopBar(
            playbackMode = playbackMode,
            isVideoAvailable = track.isVideo,
            onCollapse = onCollapse,
            onModeSelected = onModeSelected,
            onEqualizer = { sheet = PlayerSheet.Equalizer }
        )

        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            MediaThumbnail(track, size = 278.dp)

            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(technicalMetadata(track), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onFavorite) {
                        Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (isFavorite) accent.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (!track.artist.isNullOrBlank()) {
                    Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            WaveformSeekBar(positionMs, durationMs, accent.accent, onSeek, Modifier.fillMaxWidth())

            PlaybackControls(
                isPlaying = isPlaying,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                accent = accent,
                onTogglePlay = onTogglePlay,
                onPrevious = onPrevious,
                onNext = onNext,
                onShuffle = onShuffle,
                onRepeat = onRepeat
            )
        }

        ActionPills(
            onQueue = { sheet = PlayerSheet.Queue },
            onLyrics = onLyrics,
            onEqualizer = { sheet = PlayerSheet.Equalizer },
            onFileInfo = { sheet = PlayerSheet.FileInfo }
        )
        Spacer(Modifier.height(12.dp))
    }

    when (sheet) {
        PlayerSheet.Queue -> ModalBottomSheet(onDismissRequest = { sheet = null }, containerColor = MaterialTheme.colorScheme.surface) {
            QueueSheet(queue, track, onQueueItem)
        }
        PlayerSheet.Equalizer -> ModalBottomSheet(onDismissRequest = { sheet = null }, containerColor = MaterialTheme.colorScheme.surface) {
            EqualizerSheet(equalizerState, onEqualizerPreset, onEqualizerGain)
        }
        PlayerSheet.FileInfo -> ModalBottomSheet(onDismissRequest = { sheet = null }, containerColor = MaterialTheme.colorScheme.surface) {
            FileInfoSheet(track)
        }
        null -> Unit
    }
}

@Composable
fun PlayerTopBar(
    playbackMode: PlaybackMode,
    isVideoAvailable: Boolean,
    onCollapse: () -> Unit,
    onModeSelected: (PlaybackMode) -> Unit,
    onEqualizer: () -> Unit,
    showEqualizer: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCollapse) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali") }
        ModeSegment(playbackMode, isVideoAvailable, onModeSelected, Modifier.weight(1f))
        if (showEqualizer) IconButton(onClick = onEqualizer) { Icon(Icons.Rounded.Equalizer, contentDescription = "Ekualiser") }
    }
}

@Composable
private fun ModeSegment(
    selected: PlaybackMode,
    isVideoAvailable: Boolean,
    onModeSelected: (PlaybackMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
    ) {
        Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.Center) {
            ModeChoice("Audio", selected == PlaybackMode.Audio, true, Modifier.weight(1f)) { onModeSelected(PlaybackMode.Audio) }
            ModeChoice("Video", selected == PlaybackMode.Video, isVideoAvailable, Modifier.weight(1f)) { onModeSelected(PlaybackMode.Video) }
        }
    }
}

@Composable
private fun ModeChoice(label: String, selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent
    ) {
        Text(label, Modifier.padding(horizontal = 17.dp, vertical = 8.dp),
            color = when { !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f); selected -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurfaceVariant },
            style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun PlaybackControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: PlaybackRepeatMode,
    accent: DynamicAlbumColors,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onShuffle) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Acak antrean",
                    tint = if (shuffleEnabled) accent.accent else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", modifier = Modifier.size(30.dp))
            }
            Button(
                onClick = onTogglePlay,
                modifier = Modifier.size(70.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent.accent, contentColor = accent.onAccent),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Jeda" else "Putar", modifier = Modifier.size(35.dp))
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = onRepeat) {
                Icon(if (repeatMode == PlaybackRepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = when (repeatMode) { PlaybackRepeatMode.Off -> "Ulangi mati"; PlaybackRepeatMode.One -> "Ulangi satu lagu"; PlaybackRepeatMode.All -> "Ulangi semua" },
                    tint = if (repeatMode == PlaybackRepeatMode.Off) MaterialTheme.colorScheme.onSurfaceVariant else accent.accent)
            }
        }
    }
}

@Composable
private fun ActionPills(onQueue: () -> Unit, onLyrics: () -> Unit, onEqualizer: () -> Unit, onFileInfo: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionPill("Antrean", Icons.Rounded.QueueMusic, onQueue)
        ActionPill("Lirik", Icons.Rounded.MenuBook, onLyrics)
        ActionPill("EQ", Icons.Rounded.Equalizer, onEqualizer)
        ActionPill("Info File", Icons.Rounded.Info, onFileInfo)
    }
}

@Composable
private fun ActionPill(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
    ) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun QueueSheet(queue: List<MediaItemLocal>, current: MediaItemLocal, onQueueItem: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
        Text("Antrean putar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        queue.forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable { onQueueItem(index) }.padding(vertical = 7.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaThumbnail(item, size = 42.dp)
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall,
                        color = if (item.uri == current.uri) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    Text(item.artist ?: item.formatLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun EqualizerSheet(
    state: SafeEqualizer.EqualizerState,
    onPreset: (Int) -> Unit,
    onGain: (Int, Int) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
        Text("Ekualiser", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        when (state) {
            SafeEqualizer.EqualizerState.Unavailable -> Text("Ekualiser tidak tersedia di perangkat ini.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 18.dp))
            is SafeEqualizer.EqualizerState.Available -> {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 13.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.presets.forEachIndexed { index, name ->
                        Surface(
                            onClick = { onPreset(index) }, shape = CircleShape,
                            color = if (state.selectedPreset == index) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(translatePreset(name), Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                val labels = listOf("60 Hz", "250 Hz", "1 kHz", "4 kHz", "12 kHz")
                labels.forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.width(48.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = (state.bandGainsMb.getOrNull(index) ?: 0).toFloat(),
                            onValueChange = { onGain(index, it.toInt()) },
                            valueRange = state.minGainMb.toFloat()..state.maxGainMb.toFloat(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileInfoSheet(item: MediaItemLocal) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 30.dp)) {
        Text("Info File", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        InfoLine("Lokasi", item.folderPath)
        InfoLine("Format", item.formatLabel)
        InfoLine("Ukuran", Formatter.formatShortFileSize(context, item.size))
        item.mimeType?.let { InfoLine("Jenis media", it) }
        item.bitrate?.let { InfoLine("Laju bit", "${it / 1_000} kbps") }
        item.bitsPerSample?.let { InfoLine("Kedalaman bit", "$it-bit") }
        item.sampleRate?.let { InfoLine("Laju sampel", "${it / 1_000} kHz") }
        item.resolution?.let { InfoLine("Resolusi", it) }
        InfoLine("Durasi", formatDuration(item.duration))
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(16.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun technicalMetadata(item: MediaItemLocal): String = buildList {
    add(item.formatLabel)
    item.bitsPerSample?.takeIf { it > 0 }?.let { add("${it}-bit") }
    item.sampleRate?.takeIf { it > 0 }?.let { add("${it / 1_000} kHz") }
    item.bitrate?.takeIf { it > 0 }?.let { add("${it / 1_000} kbps") }
    item.resolution?.let(::add)
}.joinToString(" • ")

private fun translatePreset(name: String): String = when (name.lowercase()) {
    "classical" -> "Klasik"
    "dance" -> "Dansa"
    "flat" -> "Datar"
    "folk" -> "Tradisional"
    "heavy metal" -> "Metal"
    "hip hop" -> "Hip-hop"
    "normal" -> "Normal"
    "pop" -> "Pop"
    "rock" -> "Rock"
    "jazz" -> "Jazz"
    else -> name
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val seconds = durationMs / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
