package com.raf446.zetplayer.ui.player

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.player.PlaybackRepeatMode
import com.raf446.zetplayer.player.SafeEqualizer
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.theme.ZetColors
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
    shuffleEnabled: Boolean,
    repeatMode: PlaybackRepeatMode,
    isFavorite: Boolean,
    equalizerState: SafeEqualizer.EqualizerState,
    accent: DynamicAlbumColors,
    onCollapse: () -> Unit,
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

    Column(modifier.fillMaxSize().background(ZetColors.Background)) {
        PlayerTopBar(
            onCollapse = onCollapse,
            onEqualizer = { sheet = PlayerSheet.Equalizer }
        )

        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Very subtle clamped ambient radial gradient (alpha <= 0.20f) strictly behind album art
            Box(
                modifier = Modifier.size(316.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accent.ambientGlow.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                MediaThumbnail(track, size = 272.dp)
            }

            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = ZetColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!track.artist.isNullOrBlank()) {
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZetColors.TextSecondary,
                                modifier = Modifier.padding(top = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = technicalMetadata(track),
                            style = MaterialTheme.typography.labelSmall,
                            color = ZetColors.TextSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (isFavorite) ZetColors.Accent else ZetColors.TextSecondary
                        )
                    }
                }
            }

            WaveformSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                accent = ZetColors.Accent,
                onSeek = onSeek,
                modifier = Modifier.fillMaxWidth()
            )

            PlaybackControls(
                isPlaying = isPlaying,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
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
        Spacer(Modifier.height(14.dp))
    }

    when (sheet) {
        PlayerSheet.Queue -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = ZetColors.Card,
            contentColor = ZetColors.TextPrimary
        ) {
            QueueSheet(queue, track, onQueueItem)
        }
        PlayerSheet.Equalizer -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = ZetColors.Card,
            contentColor = ZetColors.TextPrimary
        ) {
            EqualizerSheet(equalizerState, onEqualizerPreset, onEqualizerGain)
        }
        PlayerSheet.FileInfo -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = ZetColors.Card,
            contentColor = ZetColors.TextPrimary
        ) {
            FileInfoSheet(track)
        }
        null -> Unit
    }
}

@Composable
fun PlayerTopBar(
    onCollapse: () -> Unit,
    onEqualizer: () -> Unit,
    showEqualizer: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCollapse) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = ZetColors.TextPrimary)
        }
        Text(
            text = "Sedang Diputar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = ZetColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        if (showEqualizer) {
            IconButton(onClick = onEqualizer) {
                Icon(Icons.Rounded.Equalizer, contentDescription = "Ekualiser", tint = ZetColors.TextPrimary)
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
private fun PlaybackControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: PlaybackRepeatMode,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onShuffle) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Acak antrean",
                tint = if (shuffleEnabled) ZetColors.Accent else ZetColors.TextSecondary
            )
        }
        IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Sebelumnya",
                tint = ZetColors.TextPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
        Button(
            onClick = onTogglePlay,
            modifier = Modifier.size(68.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ZetColors.Accent,
                contentColor = ZetColors.OnAccent
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                modifier = Modifier.size(34.dp)
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Berikutnya",
                tint = ZetColors.TextPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
        IconButton(onClick = onRepeat) {
            Icon(
                imageVector = if (repeatMode == PlaybackRepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = when (repeatMode) {
                    PlaybackRepeatMode.Off -> "Ulangi mati"
                    PlaybackRepeatMode.One -> "Ulangi satu lagu"
                    PlaybackRepeatMode.All -> "Ulangi semua"
                },
                tint = if (repeatMode == PlaybackRepeatMode.Off) ZetColors.TextSecondary else ZetColors.Accent
            )
        }
    }
}

@Composable
private fun ActionPills(
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
    onEqualizer: () -> Unit,
    onFileInfo: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionPill("Antrean", Icons.AutoMirrored.Rounded.QueueMusic, onQueue)
        ActionPill("Lirik", Icons.AutoMirrored.Rounded.MenuBook, onLyrics)
        ActionPill("EQ", Icons.Rounded.Equalizer, onEqualizer)
        ActionPill("Info File", Icons.Rounded.Info, onFileInfo)
    }
}

@Composable
private fun ActionPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = ZetColors.Card,
        border = BorderStroke(1.dp, ZetColors.Border)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp), tint = ZetColors.Accent)
            Text(
                text = label,
                modifier = Modifier.padding(start = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = ZetColors.TextPrimary
            )
        }
    }
}

@Composable
private fun QueueSheet(
    queue: List<MediaItemLocal>,
    current: MediaItemLocal,
    onQueueItem: (Int) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 480.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Antrean Putar (${queue.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = ZetColors.TextPrimary
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(queue, key = { idx, item -> "${item.uri}-$idx" }) { index, item ->
                val isCurrent = item.uri == current.uri
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCurrent) ZetColors.Elevated else ZetColors.Card)
                        .border(1.dp, if (isCurrent) ZetColors.Accent else ZetColors.Border, RoundedCornerShape(14.dp))
                        .clickable { onQueueItem(index) }
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaThumbnail(item, size = 42.dp)
                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                        Text(
                            text = item.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isCurrent) ZetColors.Accent else ZetColors.TextPrimary
                        )
                        Text(
                            text = item.artist ?: item.formatLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZetColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
        Text("Ekualiser", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = ZetColors.TextPrimary)
        Spacer(Modifier.height(5.dp))
        when (state) {
            SafeEqualizer.EqualizerState.Unavailable -> Text(
                text = "Ekualiser tidak tersedia atau sedang tidak aktif di perangkat ini.",
                color = ZetColors.TextSecondary,
                modifier = Modifier.padding(vertical = 18.dp)
            )
            is SafeEqualizer.EqualizerState.Available -> {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.presets.forEachIndexed { index, name ->
                        val selected = state.selectedPreset == index
                        Surface(
                            onClick = { onPreset(index) },
                            shape = RoundedCornerShape(10.dp),
                            color = ZetColors.Elevated,
                            border = BorderStroke(1.dp, if (selected) ZetColors.Accent else ZetColors.Border)
                        ) {
                            Text(
                                text = translatePreset(name),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ZetColors.Accent else ZetColors.TextPrimary
                            )
                        }
                    }
                }
                val labels = listOf("60 Hz", "250 Hz", "1 kHz", "4 kHz", "12 kHz")
                labels.forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.width(50.dp), style = MaterialTheme.typography.labelSmall, color = ZetColors.TextSecondary)
                        Slider(
                            value = (state.bandGainsMb.getOrNull(index) ?: 0).toFloat(),
                            onValueChange = { onGain(index, it.toInt()) },
                            valueRange = state.minGainMb.toFloat()..state.maxGainMb.toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = ZetColors.Accent,
                                activeTrackColor = ZetColors.Accent,
                                inactiveTrackColor = ZetColors.Border
                            )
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
        Text("Info File", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = ZetColors.TextPrimary)
        Spacer(Modifier.height(14.dp))
        InfoLine("Judul", item.title)
        item.artist?.let { InfoLine("Artis", it) }
        item.album?.let { InfoLine("Album", it) }
        InfoLine("Lokasi", item.folderPath)
        InfoLine("Format", item.formatLabel)
        InfoLine("Ukuran", Formatter.formatShortFileSize(context, item.size))
        item.mimeType?.let { InfoLine("Jenis Media", it) }
        item.bitrate?.takeIf { it > 0 }?.let { InfoLine("Laju Bit", "${it / 1_000} kbps") }
        item.bitsPerSample?.takeIf { it > 0 }?.let { InfoLine("Kedalaman Bit", "$it-bit") }
        item.sampleRate?.takeIf { it > 0 }?.let { InfoLine("Laju Sampel", "${it / 1_000} kHz") }
        InfoLine("Durasi", formatDuration(item.duration))
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ZetColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = ZetColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun technicalMetadata(item: MediaItemLocal): String = buildList {
    add(item.formatLabel)
    item.bitsPerSample?.takeIf { it > 0 }?.let { add("${it}-bit") }
    item.sampleRate?.takeIf { it > 0 }?.let { add("${it / 1_000} kHz") }
    item.bitrate?.takeIf { it > 0 }?.let { add("${it / 1_000} kbps") }
}.joinToString(" • ")

private fun translatePreset(name: String): String = when (name.lowercase()) {
    "classical" -> "Klasik"
    "dance" -> "Dansa"
    "flat" -> "Datar"
    "folk" -> "Folk"
    "heavy metal" -> "Metal Berat"
    "hip hop" -> "Hip Hop"
    "jazz" -> "Jazz"
    "pop" -> "Pop"
    "rock" -> "Rock"
    "normal" -> "Normal"
    else -> name
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
