package com.raf446.zetplayer.ui.lyrics

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raf446.zetplayer.data.model.LyricLine
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors
import com.raf446.zetplayer.ui.components.MediaThumbnail
import com.raf446.zetplayer.ui.components.WaveformSeekBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LyricsScreen(
    track: MediaItemLocal,
    lines: List<LyricLine>,
    isSynced: Boolean,
    sourceLabel: String,
    activeLyricIndex: Int,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isLoading: Boolean,
    offsetMs: Long,
    @Suppress("UNUSED_PARAMETER") accent: DynamicAlbumColors,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onOffsetChange: (Long) -> Unit,
    onChooseLrc: (Uri) -> Unit,
    onSearchOnline: (String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var viewportHeightPx by remember { mutableIntStateOf(900) }
    var manualScrollActive by remember(track.uri) { mutableStateOf(false) }
    var isUserDragging by remember(track.uri) { mutableStateOf(false) }
    var showOffsetControls by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var pickerMessage by remember { mutableStateOf<String?>(null) }

    var queryTitle by remember(track.uri) { mutableStateOf(track.title) }
    var queryArtist by remember(track.uri) { mutableStateOf(track.artist.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (queryDisplayName(context, uri)?.substringAfterLast('.', "")?.equals("lrc", true) == true) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                pickerMessage = null
                onChooseLrc(uri)
            } else {
                pickerMessage = "Pilih berkas dengan ekstensi .lrc"
            }
        }
    }

    // Detect strictly genuine user touch scrolling (ignores programmatic animateScrollToItem)
    LaunchedEffect(listState.interactionSource, isSynced, lines.isNotEmpty()) {
        listState.interactionSource.interactions.collect { interaction ->
            if (!isSynced || lines.isEmpty()) return@collect
            when (interaction) {
                is DragInteraction.Start -> {
                    isUserDragging = true
                    manualScrollActive = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    isUserDragging = false
                }
            }
        }
    }

    // Auto-resume synced scrolling 6s after user finishes dragging
    LaunchedEffect(manualScrollActive, isUserDragging) {
        if (manualScrollActive && !isUserDragging) {
            delay(6_000L)
            manualScrollActive = false
        }
    }

    // Keep active line near upper-middle of viewport whenever auto-scroll is active
    LaunchedEffect(activeLyricIndex, lines.size, isSynced, manualScrollActive) {
        if (isSynced && !manualScrollActive && activeLyricIndex in lines.indices) {
            val targetOffset = -(viewportHeightPx * 0.26f).toInt()
            listState.animateScrollToItem(activeLyricIndex, scrollOffset = targetOffset)
        }
    }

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
            LyricsTopBar(
                track = track,
                sourceLabel = sourceLabel,
                isSynced = isSynced,
                hasLyrics = lines.isNotEmpty(),
                isLoading = isLoading,
                showOffsetControls = showOffsetControls,
                onBack = onCollapse,
                onOpenSearch = { showSearchDialog = true },
                onReload = { onSearchOnline(queryTitle, queryArtist.takeIf { it.isNotBlank() }) },
                onToggleOffset = { showOffsetControls = !showOffsetControls },
                onPickLocalLrc = { picker.launch(arrayOf("text/*", "application/octet-stream")) }
            )

            AnimatedVisibility(visible = showOffsetControls && isSynced && lines.isNotEmpty()) {
                OffsetAdjustmentBar(
                    offsetMs = offsetMs,
                    onOffsetChange = onOffsetChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            pickerMessage?.let { msg ->
                Text(
                    text = msg,
                    color = scheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 4.dp)
                )
            }

            // Main Lyrics Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (size.height > 0) viewportHeightPx = size.height
                    }
            ) {
                when {
                    isLoading -> {
                        LyricsLoadingSkeleton(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 26.dp, vertical = 28.dp)
                        )
                    }

                    lines.isEmpty() -> {
                        LyricsEmptyState(
                            onOpenSearch = { showSearchDialog = true },
                            onReload = { onSearchOnline(queryTitle, queryArtist.takeIf { it.isNotBlank() }) },
                            onPickLocalLrc = { picker.launch(arrayOf("text/*", "application/octet-stream")) },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp)
                        )
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.00f to Color.Transparent,
                                            0.08f to Color.Black,
                                            0.90f to Color.Black,
                                            1.00f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                },
                            contentPadding = PaddingValues(
                                start = 26.dp,
                                end = 26.dp,
                                top = 84.dp,
                                bottom = 164.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            itemsIndexed(
                                items = lines,
                                key = { index, line -> "${line.timeMs}-$index" }
                            ) { index, line ->
                                ExpressiveLyricLine(
                                    line = line,
                                    isSynced = isSynced,
                                    isActive = isSynced && index == activeLyricIndex,
                                    onClick = {
                                        if (isSynced && line.timeMs >= 0L) {
                                            manualScrollActive = false
                                            onSeek(line.timeMs)
                                        }
                                    }
                                )
                            }
                        }

                        FloatingSyncPill(
                            visible = manualScrollActive && isSynced && activeLyricIndex in lines.indices,
                            onSnapToActive = {
                                manualScrollActive = false
                                if (activeLyricIndex in lines.indices) {
                                    coroutineScope.launch {
                                        val targetOffset = -(viewportHeightPx * 0.26f).toInt()
                                        listState.animateScrollToItem(activeLyricIndex, scrollOffset = targetOffset)
                                    }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 20.dp, bottom = 14.dp)
                        )
                    }
                }
            }

            // Compact Bottom Playback Mini-Bar
            LyricsBottomTransportBar(
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                onSeek = onSeek,
                onPrevious = onPrevious,
                onTogglePlay = onTogglePlay,
                onNext = onNext
            )
        }
    }

    if (showSearchDialog) {
        LyricsSearchDialog(
            initialTitle = queryTitle,
            initialArtist = queryArtist,
            onDismiss = { showSearchDialog = false },
            onConfirm = { newTitle, newArtist ->
                queryTitle = newTitle
                queryArtist = newArtist.orEmpty()
                showSearchDialog = false
                manualScrollActive = false
                onSearchOnline(newTitle, newArtist)
            }
        )
    }
}

@Composable
private fun FloatingSyncPill(
    visible: Boolean,
    onSnapToActive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = tween(180)),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f, animationSpec = tween(150)),
        modifier = modifier
    ) {
        Surface(
            onClick = onSnapToActive,
            shape = CircleShape,
            color = scheme.secondaryContainer,
            contentColor = scheme.onSecondaryContainer,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Sinkronkan",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LyricsTopBar(
    track: MediaItemLocal,
    sourceLabel: String,
    isSynced: Boolean,
    hasLyrics: Boolean,
    isLoading: Boolean,
    showOffsetControls: Boolean,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onReload: () -> Unit,
    onToggleOffset: () -> Unit,
    onPickLocalLrc: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali ke pemutar",
                tint = scheme.onSurface
            )
        }

        MediaThumbnail(track, size = 40.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.basicMarquee()
            )
            val subtitle = buildString {
                append(track.artist ?: "Artis tidak dikenal")
                if (hasLyrics) {
                    append(" • ")
                    append(sourceLabel)
                    if (isSynced) append(" (Sinkron)")
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onOpenSearch) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari Lirik",
                tint = scheme.onSurface
            )
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opsi lirik",
                    tint = scheme.onSurface
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = scheme.surfaceContainerHigh
            ) {
                DropdownMenuItem(
                    text = { Text("Muat Ulang Lirik", color = scheme.onSurface) },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, null, tint = scheme.onSurfaceVariant) },
                    enabled = !isLoading,
                    onClick = {
                        menuExpanded = false
                        onReload()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Cari Lirik Manual", color = scheme.onSurface) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = scheme.onSurfaceVariant) },
                    onClick = {
                        menuExpanded = false
                        onOpenSearch()
                    }
                )
                if (isSynced && hasLyrics) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (showOffsetControls) "Sembunyikan Offset" else "Sesuaikan Offset Waktu",
                                color = scheme.onSurface
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = scheme.onSurfaceVariant) },
                        onClick = {
                            menuExpanded = false
                            onToggleOffset()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Pilih Berkas .LRC", color = scheme.onSurface) },
                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, tint = scheme.onSurfaceVariant) },
                    onClick = {
                        menuExpanded = false
                        onPickLocalLrc()
                    }
                )
            }
        }
    }
}

@Composable
private fun OffsetAdjustmentBar(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainer,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OffsetChip("-0.2s") { onOffsetChange(offsetMs - 200L) }
            OffsetChip("-0.1s") { onOffsetChange(offsetMs - 100L) }
            Text(
                text = "Offset ${formatOffset(offsetMs)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary
            )
            OffsetChip("+0.1s") { onOffsetChange(offsetMs + 100L) }
            OffsetChip("+0.2s") { onOffsetChange(offsetMs + 200L) }
        }
    }
}

@Composable
private fun OffsetChip(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = scheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface
        )
    }
}

@Composable
private fun ExpressiveLyricLine(
    line: LyricLine,
    isSynced: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val targetScale = if (isSynced && isActive) 1.06f else 1.0f
    val targetAlpha = when {
        !isSynced -> 0.88f
        isActive -> 1.0f
        else -> 0.36f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "lyricScale"
    )
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "lyricAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (isSynced && line.timeMs >= 0L) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 4.dp)
            .padding(end = 22.dp)
    ) {
        Text(
            text = line.text,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                lineHeight = 31.sp
            ),
            fontWeight = if (!isSynced || isActive) FontWeight.Bold else FontWeight.SemiBold,
            color = scheme.onSurface,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
        )
    }
}

@Composable
private fun LyricsLoadingSkeleton(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "lyricsShimmer")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lyricsShimmerAlpha"
    )

    val lineWidths = listOf(0.72f, 0.90f, 0.58f, 0.84f, 0.66f, 0.78f, 0.50f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Text(
            text = "Mencari lirik sinkron...",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = scheme.primary
        )
        lineWidths.forEachIndexed { idx, fraction ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(if (idx == 1) 28.dp else 22.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(scheme.onSurface.copy(alpha = pulseAlpha * if (idx == 1) 1f else 0.72f))
            )
        }
    }
}

@Composable
private fun LyricsEmptyState(
    onOpenSearch: () -> Unit,
    onReload: () -> Unit,
    onPickLocalLrc: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = scheme.secondaryContainer
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = scheme.onSecondaryContainer,
                modifier = Modifier
                    .padding(15.dp)
                    .size(30.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Lirik belum ditemukan",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onBackground
        )
        Text(
            text = "Sesuaikan judul atau artis jika metadata berkas kurang rapi, muat ulang dari NetEase/Kugou, atau pilih berkas .lrc lokal.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cari Lirik", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onReload,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp), tint = scheme.onSurface)
                Spacer(Modifier.width(6.dp))
                Text("Muat Ulang", color = scheme.onSurface)
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onPickLocalLrc) {
            Text("Pilih berkas .LRC dari perangkat", color = scheme.primary)
        }
    }
}

@Composable
private fun LyricsBottomTransportBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val playPillCorner by animateDpAsState(
        targetValue = if (isPlaying) 16.dp else 24.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "lyricsPlayCorner"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        WaveformSeekBar(
            positionMs = positionMs,
            durationMs = durationMs,
            accent = scheme.primary,
            onSeek = onSeek,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onPrevious,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Sebelumnya",
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.width(20.dp))

            Button(
                onClick = onTogglePlay,
                modifier = Modifier
                    .width(74.dp)
                    .height(48.dp),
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
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(Modifier.width(20.dp))

            FilledTonalIconButton(
                onClick = onNext,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Berikutnya",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun LyricsSearchDialog(
    initialTitle: String,
    initialArtist: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var titleInput by remember { mutableStateOf(initialTitle) }
    var artistInput by remember { mutableStateOf(initialArtist) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainerHigh,
        titleContentColor = scheme.onSurface,
        textContentColor = scheme.onSurface,
        title = { Text("Cari Lirik Online", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sesuaikan judul dan artis untuk mencari lirik sinkron dari NetEase atau Kugou.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Judul Lagu") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainer,
                        unfocusedContainerColor = scheme.surfaceContainer,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant,
                        focusedTextColor = scheme.onSurface,
                        unfocusedTextColor = scheme.onSurface,
                        focusedLabelColor = scheme.primary,
                        unfocusedLabelColor = scheme.onSurfaceVariant
                    )
                )
                OutlinedTextField(
                    value = artistInput,
                    onValueChange = { artistInput = it },
                    label = { Text("Artis (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainer,
                        unfocusedContainerColor = scheme.surfaceContainer,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant,
                        focusedTextColor = scheme.onSurface,
                        unfocusedTextColor = scheme.onSurface,
                        focusedLabelColor = scheme.primary,
                        unfocusedLabelColor = scheme.onSurfaceVariant
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(titleInput.trim(), artistInput.trim().takeIf { it.isNotBlank() })
                },
                enabled = titleInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Text("Cari", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = scheme.onSurfaceVariant)
            }
        }
    )
}

private fun formatOffset(offsetMs: Long): String {
    val seconds = offsetMs / 1_000f
    return if (offsetMs == 0L) "0.0s" else String.format(Locale.ROOT, "%+.1fs", seconds)
}

private fun queryDisplayName(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
} catch (_: SecurityException) {
    null
}
