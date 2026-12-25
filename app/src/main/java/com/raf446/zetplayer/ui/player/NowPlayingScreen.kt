package com.raf446.zetplayer.ui.player

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.player.PlaybackRepeatMode
import com.raf446.zetplayer.player.SafeEqualizer
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.theme.extractArtworkBitmap
import com.raf446.zetplayer.ui.components.MediaThumbnail
import com.raf446.zetplayer.ui.components.WaveformSeekBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    @Suppress("UNUSED_PARAMETER") accent: DynamicAlbumColors,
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
    val scheme = MaterialTheme.colorScheme
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        scheme.surfaceContainerHigh,
                        scheme.surface,
                        scheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            PlayerTopBar(
                formatBadge = technicalMetadata(track),
                onCollapse = onCollapse,
                onOpenQueue = { sheet = PlayerSheet.Queue },
                onOpenLyrics = onLyrics,
                onOpenEqualizer = { sheet = PlayerSheet.Equalizer },
                onOpenFileInfo = { sheet = PlayerSheet.FileInfo }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // Center Square Album Art with AnimatedContent transition
                AnimatedContent(
                    targetState = track,
                    contentKey = { it.uri },
                    transitionSpec = {
                        (fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing)))
                            .togetherWith(
                                fadeOut(tween(200)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(200))
                            )
                    },
                    label = "NowPlayingArtwork"
                ) { activeTrack ->
                    NowPlayingArtwork(
                        track = activeTrack,
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                }

                // Metadata Row + Seekbar + Controls grouped tightly like Metrolist
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onBackground,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = track.artist ?: track.album ?: "Artis tidak dikenal",
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onFavorite) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                                tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    WaveformSeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        accent = scheme.primary,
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
            }

            // Compact, low-profile bottom utility bar (transparent, no heavy stacked pill borders)
            UtilityBar(
                onQueue = { sheet = PlayerSheet.Queue },
                onLyrics = onLyrics,
                onEqualizer = { sheet = PlayerSheet.Equalizer },
                onFileInfo = { sheet = PlayerSheet.FileInfo }
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    when (sheet) {
        PlayerSheet.Queue -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            QueueSheet(queue, track, onQueueItem)
        }
        PlayerSheet.Equalizer -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            EqualizerSheet(equalizerState, onEqualizerPreset, onEqualizerGain)
        }
        PlayerSheet.FileInfo -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            FileInfoSheet(track)
        }
        null -> Unit
    }
}

@Composable
private fun PlayerTopBar(
    formatBadge: String,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFileInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Subtle drag handle pill
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(scheme.onSurfaceVariant.copy(alpha = 0.34f))
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Tutup pemutar",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(28.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = scheme.surfaceContainerHighest.copy(alpha = 0.65f)
            ) {
                Text(
                    text = formatBadge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Menu lainnya",
                        tint = scheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = scheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Antrean Putar", color = scheme.onSurface) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = scheme.onSurfaceVariant) },
                        onClick = { menuExpanded = false; onOpenQueue() }
                    )
                    DropdownMenuItem(
                        text = { Text("Lirik Sinkron", color = scheme.onSurface) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = scheme.onSurfaceVariant) },
                        onClick = { menuExpanded = false; onOpenLyrics() }
                    )
                    DropdownMenuItem(
                        text = { Text("Ekualiser", color = scheme.onSurface) },
                        leadingIcon = { Icon(Icons.Rounded.Equalizer, null, tint = scheme.onSurfaceVariant) },
                        onClick = { menuExpanded = false; onOpenEqualizer() }
                    )
                    DropdownMenuItem(
                        text = { Text("Info File", color = scheme.onSurface) },
                        leadingIcon = { Icon(Icons.Rounded.Info, null, tint = scheme.onSurfaceVariant) },
                        onClick = { menuExpanded = false; onOpenFileInfo() }
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingArtwork(
    track: MediaItemLocal,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var artwork by remember(track.uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(track.uri) {
        artwork = withContext(Dispatchers.IO) {
            extractArtworkBitmap(context, track.uri, maxDimension = 800)
        }
    }

    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = scheme.surfaceContainer,
        tonalElevation = 2.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            val bitmap = artwork
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Sampul ${track.title}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(84.dp)
                )
            }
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
    val scheme = MaterialTheme.colorScheme
    val playPillCorner by animateDpAsState(
        targetValue = if (isPlaying) 20.dp else 32.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "playPillCorner"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onShuffle, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Acak antrean",
                tint = if (shuffleEnabled) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }

        FilledTonalIconButton(
            onClick = onPrevious,
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Sebelumnya",
                modifier = Modifier.size(28.dp)
            )
        }

        Button(
            onClick = onTogglePlay,
            modifier = Modifier
                .width(92.dp)
                .height(64.dp),
            shape = RoundedCornerShape(playPillCorner),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                modifier = Modifier.size(32.dp)
            )
        }

        FilledTonalIconButton(
            onClick = onNext,
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Berikutnya",
                modifier = Modifier.size(28.dp)
            )
        }

        IconButton(onClick = onRepeat, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (repeatMode == PlaybackRepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = when (repeatMode) {
                    PlaybackRepeatMode.Off -> "Ulangi mati"
                    PlaybackRepeatMode.One -> "Ulangi satu lagu"
                    PlaybackRepeatMode.All -> "Ulangi semua"
                },
                tint = if (repeatMode == PlaybackRepeatMode.Off) scheme.onSurfaceVariant else scheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun UtilityBar(
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
    onEqualizer: () -> Unit,
    onFileInfo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        UtilityActionItem("Antrean", Icons.AutoMirrored.Rounded.QueueMusic, onQueue)
        UtilityActionItem("Lirik", Icons.AutoMirrored.Rounded.MenuBook, onLyrics)
        UtilityActionItem("EQ", Icons.Rounded.Equalizer, onEqualizer)
        UtilityActionItem("Info File", Icons.Rounded.Info, onFileInfo)
    }
}

@Composable
private fun UtilityActionItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = scheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QueueSheet(
    queue: List<MediaItemLocal>,
    current: MediaItemLocal,
    onQueueItem: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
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
            color = scheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(queue, key = { idx, item -> "${item.uri}-$idx" }) { index, item ->
                val isCurrent = item.uri == current.uri
                val shape = RoundedCornerShape(15.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (isCurrent) scheme.secondaryContainer else scheme.surfaceContainer)
                        .border(1.dp, if (isCurrent) scheme.primary.copy(alpha = 0.6f) else scheme.outlineVariant, shape)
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
                            color = if (isCurrent) scheme.onSecondaryContainer else scheme.onSurface
                        )
                        Text(
                            text = item.artist ?: item.formatLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCurrent) scheme.onSecondaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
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
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
        Text("Ekualiser", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
        Spacer(Modifier.height(5.dp))
        when (state) {
            SafeEqualizer.EqualizerState.Unavailable -> Text(
                text = "Ekualiser tidak tersedia atau sedang tidak aktif di perangkat ini.",
                color = scheme.onSurfaceVariant,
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
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) scheme.primary.copy(alpha = 0.6f) else scheme.outlineVariant)
                        ) {
                            Text(
                                text = translatePreset(name),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) scheme.onSecondaryContainer else scheme.onSurface
                            )
                        }
                    }
                }
                val labels = listOf("60 Hz", "250 Hz", "1 kHz", "4 kHz", "12 kHz")
                labels.forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.width(50.dp), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        Slider(
                            value = (state.bandGainsMb.getOrNull(index) ?: 0).toFloat(),
                            onValueChange = { onGain(index, it.toInt()) },
                            valueRange = state.minGainMb.toFloat()..state.maxGainMb.toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = scheme.primary,
                                activeTrackColor = scheme.primary,
                                inactiveTrackColor = scheme.surfaceContainerHighest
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
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 30.dp)) {
        Text("Info File", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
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
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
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
}.joinToString(" · ")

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
