package com.raf446.zetplayer.ui.player

import android.content.Intent
import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raf446.zetplayer.data.model.LyricLine
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.player.PlaybackRepeatMode
import com.raf446.zetplayer.player.SafeEqualizer
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.theme.extractArtworkBitmap
import com.raf446.zetplayer.ui.components.ExpressivePlayerSeekBar
import com.raf446.zetplayer.ui.components.MediaThumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class PlayerSheet { Queue, SleepTimer, Equalizer, FileInfo, MoreOptions }

private val ActiveControlWhite = Color(0xFFFFFFFF)
private val ActiveControlInk = Color(0xFF141418)
private val FrostedTopBg = Color(0x8F18181C)

/**
 * Metrolist-style Fullscreen Artwork Bleed NowPlayingScreen featuring:
 * - Edge-to-edge upper 66% album cover melting seamlessly into extracted cover gradient
 * - 1-line live synced lyric snippet directly above the song title
 * - Top floating controls with icon-only split toggle ([Headphones | Lyrics])
 * - Material 3 Expressive Thick Split-Gap Slider with vertical bar thumb & end dot
 * - Clean borderless large white transport icons
 * - 5-button Connected Segmented Bottom Dock + detached circular More button
 * - Inline Synced Lyrics stage & Fullscreen Lyrics launch
 */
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
    lyrics: List<LyricLine>,
    isLyricsSynced: Boolean,
    activeLyricIndex: Int,
    lyricsLoading: Boolean,
    lyricsSourceLabel: String,
    lyricOffsetMs: Long,
    sleepTimerRemainingMs: Long,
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
    onOffsetChange: (Long) -> Unit,
    onStartSleepTimer: (Long) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onEqualizerPreset: (Int) -> Unit,
    onEqualizerGain: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var inlineLyricsMode by remember { mutableStateOf(false) }

    val activeLyricText = remember(lyrics, activeLyricIndex, lyricsLoading) {
        when {
            lyricsLoading && lyrics.isEmpty() -> "Mencari lirik sinkron..."
            activeLyricIndex in lyrics.indices -> lyrics[activeLyricIndex].text
            lyrics.isNotEmpty() -> lyrics.first().text
            else -> "Ketuk untuk mencari lirik"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(accent.coverGradDeep)
    ) {
        // LAYER 1: Full-Bleed Edge-to-Edge Upper 66% Album Artwork + Seamless Cover-Gradient Melt
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.66f)
                .align(Alignment.TopCenter)
        ) {
            AnimatedContent(
                targetState = track,
                contentKey = { it.uri },
                transitionSpec = {
                    fadeIn(tween(380, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(tween(240)))
                },
                label = "FullBleedArtwork"
            ) { activeTrack ->
                FullBleedArtworkCanvas(
                    track = activeTrack,
                    accent = accent,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top translucent legibility scrim for status bar & floating buttons over bright covers
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Black.copy(alpha = 0.58f),
                            0.16f to Color.Black.copy(alpha = 0.22f),
                            0.34f to Color.Transparent
                        )
                    )
            )

            // Bottom seamless melt into accent.coverGradMid (matches lower fill top stop seamlessly)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.72f to accent.coverGradMid.copy(alpha = 0.66f),
                            0.96f to accent.coverGradMid,
                            1.00f to accent.coverGradMid
                        )
                    )
            )
        }

        // Seamless lower cover-gradient canvas (starts at 65% with accent.coverGradMid -> accent.coverGradDeep)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.35f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(accent.coverGradMid, accent.coverGradDeep)
                    )
                )
        )

        // Inline Lyrics Cover-Gradient Backdrop Scrim
        val lyricsScrimAlpha by animateFloatAsState(
            targetValue = if (inlineLyricsMode) 0.94f else 0f,
            animationSpec = tween(280),
            label = "inlineLyricsScrimAlpha"
        )
        if (lyricsScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = lyricsScrimAlpha }
                    .background(
                        Brush.verticalGradient(
                            0.00f to accent.coverGradTop,
                            0.56f to accent.coverGradMid,
                            1.00f to accent.coverGradDeep
                        )
                    )
            )
        }

        // FOREGROUND UI LAYERS
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // LAYER 2: Floating Top Controls Over Full-Bleed Artwork
            FullBleedTopBar(
                inlineLyricsActive = inlineLyricsMode,
                onCollapse = onCollapse,
                onSelectArtworkMode = { inlineLyricsMode = false },
                onSelectLyricsMode = {
                    if (lyrics.isEmpty() && !lyricsLoading) onLyrics()
                    else inlineLyricsMode = true
                },
                onOpenFileInfo = { sheet = PlayerSheet.FileInfo }
            )

            // LAYER 3: Upper Stage Spacer (Artwork Bleed) OR Inline Synced Lyrics Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (inlineLyricsMode) {
                    InlineLyricsStage(
                        lines = lyrics,
                        isSynced = isLyricsSynced,
                        isLoading = lyricsLoading,
                        activeIndex = activeLyricIndex,
                        sourceLabel = lyricsSourceLabel,
                        offsetMs = lyricOffsetMs,
                        dimColor = accent.playerLyricsDim,
                        onSeek = onSeek,
                        onOffsetChange = onOffsetChange,
                        onExpandFullscreen = onLyrics,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                    )
                }
            }

            // LAYER 4: Lower Controls Over Melted Cover Gradient
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1-Line Live Synced Lyric Snippet DIRECTLY ABOVE THE SONG TITLE
                AnimatedVisibility(visible = !inlineLyricsMode) {
                    LiveLyricSnippetRow(
                        snippetText = activeLyricText,
                        accentBarColor = accent.playerSnippetAccent,
                        snippetTextColor = accent.playerSnippetText,
                        onClick = {
                            if (lyrics.isEmpty() && !lyricsLoading) onLyrics()
                            else inlineLyricsMode = true
                        }
                    )
                }

                // Song Title + Codec Tag + Artist + Connected M3 Split-Button (Share | Like)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (inlineLyricsMode) {
                        MediaThumbnail(
                            item = track,
                            size = 48.dp,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 23.sp,
                                lineHeight = 28.sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = track.formatLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            }
                            Text(
                                text = track.artist ?: track.album ?: "Artis tidak dikenal",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Connected Material 3 Expressive Split-Button (Share | Favorite)
                    ConnectedSplitActionPill(
                        isFavorite = isFavorite,
                        onShare = {
                            val shareText = buildString {
                                append(track.title)
                                track.artist?.let { append(" - ").append(it) }
                                append(" (").append(technicalMetadata(track)).append(")")
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan info lagu"))
                            }
                        },
                        onFavorite = onFavorite
                    )
                }

                // Android 16 Material 3 Expressive Thick Split-Gap Slider
                ExpressivePlayerSeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    activeColor = Color.White,
                    inactiveColor = Color.White.copy(alpha = 0.24f),
                    timeColor = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.fillMaxWidth()
                )

                // Clean Borderless Large Sculpted White Transport Icons
                BorderlessWhiteTransportRow(
                    isPlaying = isPlaying,
                    onPrevious = onPrevious,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext
                )

                // Metrolist 5-Button Connected Segmented Dock + Detached Circular More Button
                ConnectedBottomControlDock(
                    sleepTimerActive = sleepTimerRemainingMs > 0L,
                    shuffleEnabled = shuffleEnabled,
                    inlineLyricsActive = inlineLyricsMode,
                    repeatMode = repeatMode,
                    onOpenQueue = { sheet = PlayerSheet.Queue },
                    onOpenSleepTimer = { sheet = PlayerSheet.SleepTimer },
                    onToggleShuffle = onShuffle,
                    onToggleLyrics = {
                        if (!inlineLyricsMode && lyrics.isEmpty() && !lyricsLoading) onLyrics()
                        else inlineLyricsMode = !inlineLyricsMode
                    },
                    onToggleRepeat = onRepeat,
                    onOpenMore = { sheet = PlayerSheet.MoreOptions }
                )
            }
        }
    }

    when (sheet) {
        PlayerSheet.Queue -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            QueueSheet(queue, track) { idx ->
                onQueueItem(idx)
                sheet = null
            }
        }

        PlayerSheet.SleepTimer -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            SleepTimerSheet(
                remainingMs = sleepTimerRemainingMs,
                onSelectMinutes = { mins ->
                    if (mins <= 0) onCancelSleepTimer()
                    else onStartSleepTimer(mins * 60_000L)
                    sheet = null
                }
            )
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

        PlayerSheet.MoreOptions -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface
        ) {
            MoreOptionsSheet(
                onOpenEqualizer = { sheet = PlayerSheet.Equalizer },
                onOpenFullscreenLyrics = {
                    sheet = null
                    onLyrics()
                },
                onOpenFileInfo = { sheet = PlayerSheet.FileInfo }
            )
        }

        null -> Unit
    }
}

@Composable
private fun FullBleedArtworkCanvas(
    track: MediaItemLocal,
    accent: DynamicAlbumColors,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var artwork by remember(track.uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(track.uri) {
        artwork = withContext(Dispatchers.IO) {
            extractArtworkBitmap(context, track.uri, maxDimension = 960)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val bitmap = artwork
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Sampul ${track.title}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            // Expressive geometric vinyl fallback when audio file lacks embedded cover art
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.coverGradTop, accent.coverGradMid)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(210.dp)) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.48f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = size.minDimension * 0.34f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(82.dp)
                )
            }
        }
    }
}

@Composable
private fun FullBleedTopBar(
    inlineLyricsActive: Boolean,
    onCollapse: () -> Unit,
    onSelectArtworkMode: () -> Unit,
    onSelectLyricsMode: () -> Unit,
    onOpenFileInfo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = onCollapse,
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = FrostedTopBg,
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Tutup layar pemutar",
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Metrolist Icon-Only Split Toggle Pill ([Headphones | Lyrics/Display])
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val artBg by animateColorAsState(
                targetValue = if (!inlineLyricsActive) ActiveControlWhite else FrostedTopBg,
                animationSpec = tween(200),
                label = "topArtBg"
            )
            val artFg by animateColorAsState(
                targetValue = if (!inlineLyricsActive) ActiveControlInk else Color.White,
                animationSpec = tween(200),
                label = "topArtFg"
            )
            val lyrBg by animateColorAsState(
                targetValue = if (inlineLyricsActive) ActiveControlWhite else FrostedTopBg,
                animationSpec = tween(200),
                label = "topLyrBg"
            )
            val lyrFg by animateColorAsState(
                targetValue = if (inlineLyricsActive) ActiveControlInk else Color.White,
                animationSpec = tween(200),
                label = "topLyrFg"
            )

            Surface(
                onClick = onSelectArtworkMode,
                modifier = Modifier
                    .width(52.dp)
                    .height(44.dp),
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    bottomStart = 22.dp,
                    topEnd = 8.dp,
                    bottomEnd = 8.dp
                ),
                color = artBg,
                contentColor = artFg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = "Mode sampul penuh",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                onClick = onSelectLyricsMode,
                modifier = Modifier
                    .width(52.dp)
                    .height(44.dp),
                shape = RoundedCornerShape(
                    topStart = 8.dp,
                    bottomStart = 8.dp,
                    topEnd = 22.dp,
                    bottomEnd = 22.dp
                ),
                color = lyrBg,
                contentColor = lyrFg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SmartDisplay,
                        contentDescription = "Mode lirik sinkron",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Surface(
            onClick = onOpenFileInfo,
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = FrostedTopBg,
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "Informasi berkas audio",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveLyricSnippetRow(
    snippetText: String,
    accentBarColor: Color,
    snippetTextColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(accentBarColor)
        )
        AnimatedContent(
            targetState = snippetText,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 3 })
                    .togetherWith(fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 3 })
            },
            label = "LiveLyricSnippet",
            modifier = Modifier.weight(1f)
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                fontWeight = FontWeight.Bold,
                color = snippetTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConnectedSplitActionPill(
    isFavorite: Boolean,
    onShare: () -> Unit,
    onFavorite: () -> Unit
) {
    val favBg by animateColorAsState(
        targetValue = if (isFavorite) ActiveControlWhite else Color.White.copy(alpha = 0.13f),
        animationSpec = tween(200),
        label = "splitFavBg"
    )
    val favFg by animateColorAsState(
        targetValue = if (isFavorite) ActiveControlInk else Color.White,
        animationSpec = tween(200),
        label = "splitFavFg"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onShare,
            modifier = Modifier
                .width(48.dp)
                .height(44.dp),
            shape = RoundedCornerShape(
                topStart = 22.dp,
                bottomStart = 22.dp,
                topEnd = 8.dp,
                bottomEnd = 8.dp
            ),
            color = Color.White.copy(alpha = 0.13f),
            contentColor = Color.White
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Bagikan lagu",
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Surface(
            onClick = onFavorite,
            modifier = Modifier
                .width(48.dp)
                .height(44.dp),
            shape = RoundedCornerShape(
                topStart = 8.dp,
                bottomStart = 8.dp,
                topEnd = 22.dp,
                bottomEnd = 22.dp
            ),
            color = favBg,
            contentColor = favFg
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Hapus dari disukai" else "Tambah ke disukai",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BorderlessWhiteTransportRow(
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(34.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onPrevious),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Lagu sebelumnya",
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }

        Box(
            modifier = Modifier
                .width(68.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClick = onTogglePlay),
            contentAlignment = Alignment.Center
        ) {
            // Sculpted rounded-bar Pause / Play vector matching Metrolist FullscreenPlayer
            Canvas(modifier = Modifier.size(46.dp)) {
                if (isPlaying) {
                    val barW = size.width * 0.21f
                    val barH = size.height * 0.72f
                    val topY = (size.height - barH) / 2f
                    val r = CornerRadius(barW / 2f, barW / 2f)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(size.width * 0.20f, topY),
                        size = Size(barW, barH),
                        cornerRadius = r
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(size.width - size.width * 0.20f - barW, topY),
                        size = Size(barW, barH),
                        cornerRadius = r
                    )
                } else {
                    val path = Path().apply {
                        moveTo(size.width * 0.24f, size.height * 0.16f)
                        lineTo(size.width * 0.84f, size.height * 0.50f)
                        lineTo(size.width * 0.24f, size.height * 0.84f)
                        close()
                    }
                    drawPath(path, color = Color.White)
                }
            }
        }

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Lagu berikutnya",
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

@Composable
private fun ConnectedBottomControlDock(
    sleepTimerActive: Boolean,
    shuffleEnabled: Boolean,
    inlineLyricsActive: Boolean,
    repeatMode: PlaybackRepeatMode,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenMore: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConnectedDockSegment(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = "Antrean putar",
                active = false,
                outerStart = 22.dp,
                outerEnd = 7.dp,
                onClick = onOpenQueue,
                modifier = Modifier.weight(1f)
            )
            ConnectedDockSegment(
                icon = Icons.Rounded.Bedtime,
                contentDescription = "Pengatur waktu tidur",
                active = sleepTimerActive,
                outerStart = 7.dp,
                outerEnd = 7.dp,
                onClick = onOpenSleepTimer,
                modifier = Modifier.weight(1f)
            )
            ConnectedDockSegment(
                icon = Icons.Rounded.Shuffle,
                contentDescription = "Putar acak",
                active = shuffleEnabled,
                outerStart = 7.dp,
                outerEnd = 7.dp,
                onClick = onToggleShuffle,
                modifier = Modifier.weight(1f)
            )
            ConnectedDockSegment(
                icon = Icons.Rounded.Lyrics,
                contentDescription = "Lirik sinkron",
                active = inlineLyricsActive,
                outerStart = 7.dp,
                outerEnd = 7.dp,
                onClick = onToggleLyrics,
                modifier = Modifier.weight(1f)
            )
            ConnectedDockSegment(
                icon = if (repeatMode == PlaybackRepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = when (repeatMode) {
                    PlaybackRepeatMode.Off -> "Ulangi mati"
                    PlaybackRepeatMode.One -> "Ulangi satu lagu"
                    PlaybackRepeatMode.All -> "Ulangi semua lagu"
                },
                active = repeatMode != PlaybackRepeatMode.Off,
                outerStart = 7.dp,
                outerEnd = 22.dp,
                onClick = onToggleRepeat,
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            onClick = onOpenMore,
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.11f),
            contentColor = Color.White
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opsi tambahan",
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun ConnectedDockSegment(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    outerStart: Dp,
    outerEnd: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startRadius by animateDpAsState(
        targetValue = if (active) 15.dp else outerStart,
        animationSpec = tween(200),
        label = "dockStartR"
    )
    val endRadius by animateDpAsState(
        targetValue = if (active) 15.dp else outerEnd,
        animationSpec = tween(200),
        label = "dockEndR"
    )
    val bg by animateColorAsState(
        targetValue = if (active) ActiveControlWhite else Color.White.copy(alpha = 0.11f),
        animationSpec = tween(200),
        label = "dockBg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) ActiveControlInk else Color.White,
        animationSpec = tween(200),
        label = "dockFg"
    )

    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(
            topStart = startRadius,
            bottomStart = startRadius,
            topEnd = endRadius,
            bottomEnd = endRadius
        ),
        color = bg,
        contentColor = fg
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InlineLyricsStage(
    lines: List<LyricLine>,
    isSynced: Boolean,
    isLoading: Boolean,
    activeIndex: Int,
    sourceLabel: String,
    offsetMs: Long,
    dimColor: Color,
    onSeek: (Long) -> Unit,
    onOffsetChange: (Long) -> Unit,
    onExpandFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var viewportHeightPx by remember { mutableIntStateOf(600) }
    var manualScrollActive by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var showOffsetRow by remember { mutableStateOf(false) }

    LaunchedEffect(listState.interactionSource, isSynced, lines.isNotEmpty()) {
        listState.interactionSource.interactions.collect { interaction ->
            if (!isSynced || lines.isEmpty()) return@collect
            when (interaction) {
                is DragInteraction.Start -> {
                    isDragging = true
                    manualScrollActive = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> isDragging = false
            }
        }
    }

    LaunchedEffect(manualScrollActive, isDragging) {
        if (manualScrollActive && !isDragging) {
            delay(5_500L)
            manualScrollActive = false
        }
    }

    LaunchedEffect(activeIndex, lines.size, isSynced, manualScrollActive) {
        if (isSynced && !manualScrollActive && activeIndex in lines.indices) {
            val targetOffset = -(viewportHeightPx * 0.28f).toInt()
            listState.animateScrollToItem(activeIndex, scrollOffset = targetOffset)
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val offsetSec = offsetMs / 1000.0
            val offsetFormatted = String.format(Locale.US, "%+.1fs", offsetSec)
            Surface(
                onClick = { showOffsetRow = !showOffsetRow },
                modifier = Modifier.height(44.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                contentColor = Color.White
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$sourceLabel · $offsetFormatted",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                onClick = onExpandFullscreen,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                contentColor = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Buka lirik layar penuh",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = showOffsetRow && isSynced) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-200L to "-0.2s", 0L to "Reset", 200L to "+0.2s").forEach { (delta, text) ->
                    Surface(
                        onClick = {
                            if (delta == 0L) onOffsetChange(0L) else onOffsetChange(offsetMs + delta)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { if (it.height > 0) viewportHeightPx = it.height }
        ) {
            when {
                isLoading && lines.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = "Mengambil lirik sinkron...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                lines.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Lirik belum tersedia untuk lagu ini",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onExpandFullscreen,
                            modifier = Modifier.height(44.dp),
                            shape = CircleShape,
                            color = ActiveControlWhite,
                            contentColor = ActiveControlInk
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Cari Online atau Pilih .LRC", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.00f to Color.Transparent,
                                        0.10f to Color.Black,
                                        0.88f to Color.Black,
                                        1.00f to Color.Transparent
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            },
                        contentPadding = PaddingValues(top = 44.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(lines, key = { idx, line -> "${line.timeMs}-$idx" }) { idx, line ->
                            val active = isSynced && idx == activeIndex
                            val scale by animateFloatAsState(
                                targetValue = if (active) 1.03f else 1f,
                                animationSpec = tween(240),
                                label = "inlineLyricScale"
                            )
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = if (active) 22.sp else 18.sp,
                                    lineHeight = if (active) 29.sp else 25.sp
                                ),
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (!isSynced || active) Color.White else dimColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (isSynced && line.timeMs >= 0L) {
                                            Modifier.clickable {
                                                manualScrollActive = false
                                                onSeek(line.timeMs)
                                            }
                                        } else Modifier
                                    )
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = manualScrollActive && isSynced && activeIndex in lines.indices,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Surface(
                            onClick = {
                                manualScrollActive = false
                                coroutineScope.launch {
                                    val targetOffset = -(viewportHeightPx * 0.28f).toInt()
                                    listState.animateScrollToItem(activeIndex, scrollOffset = targetOffset)
                                }
                            },
                            modifier = Modifier.height(44.dp),
                            shape = CircleShape,
                            color = ActiveControlWhite,
                            contentColor = ActiveControlInk,
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Sinkronkan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepTimerSheet(
    remainingMs: Long,
    onSelectMinutes: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val options = listOf(0, 10, 20, 30, 60)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Pengatur waktu tidur",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        if (remainingMs > 0L) {
            val minsLeft = (remainingMs / 60_000L) + 1L
            Text(
                text = "Aktif: berhenti otomatis dalam sekitar $minsLeft menit",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.primary
            )
        }
        Spacer(Modifier.height(4.dp))
        options.forEach { mins ->
            val isSelected = (mins == 0 && remainingMs <= 0L)
            Surface(
                onClick = { onSelectMinutes(mins) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) scheme.secondaryContainer else scheme.surfaceContainer,
                border = BorderStroke(1.dp, if (isSelected) scheme.primary else scheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (mins == 0) "Matikan timer" else "Berhenti dalam $mins menit",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) scheme.onSecondaryContainer else scheme.onSurface
                    )
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreOptionsSheet(
    onOpenEqualizer: () -> Unit,
    onOpenFullscreenLyrics: () -> Unit,
    onOpenFileInfo: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Fitur pemutar",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        MoreSheetRow("Ekualiser 5-Band", Icons.Rounded.Equalizer, onOpenEqualizer)
        MoreSheetRow("Lirik Layar Penuh & Cari Lirik", Icons.Rounded.Lyrics, onOpenFullscreenLyrics)
        MoreSheetRow("Informasi Teknis Berkas", Icons.Rounded.Info, onOpenFileInfo)
    }
}

@Composable
private fun MoreSheetRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainer,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(21.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        }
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = scheme.primary)
            Text(
                text = "Antrean putar (${queue.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(queue, key = { idx, item -> "${item.uri}-$idx" }) { index, item ->
                val isCurrent = item.uri == current.uri
                val shape = RoundedCornerShape(16.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(shape)
                        .background(if (isCurrent) scheme.secondaryContainer else scheme.surfaceContainer)
                        .border(1.dp, if (isCurrent) scheme.primary.copy(alpha = 0.65f) else scheme.outlineVariant, shape)
                        .clickable { onQueueItem(index) }
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaThumbnail(item, size = 44.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            text = item.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isCurrent) scheme.onSecondaryContainer else scheme.onSurface
                        )
                        Text(
                            text = item.artist ?: item.formatLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCurrent) scheme.onSecondaryContainer.copy(alpha = 0.82f) else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatDuration(item.duration),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (isCurrent) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    )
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
        Text("Ekualiser 5-Band", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        Spacer(Modifier.height(6.dp))
        when (state) {
            SafeEqualizer.EqualizerState.Unavailable -> Text(
                text = "Ekualiser perangkat akan aktif saat sesi audio sedang berjalan.",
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
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                            shape = CircleShape,
                            color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) scheme.primary else scheme.outlineVariant)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = translatePreset(name),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface
                                )
                            }
                        }
                    }
                }
                val labels = listOf("60 Hz", "250 Hz", "1 kHz", "4 kHz", "12 kHz")
                labels.forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.width(54.dp), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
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
        Text("Informasi berkas audio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.onSurface)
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
            fontWeight = FontWeight.SemiBold,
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
