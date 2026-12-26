package com.raf446.zetplayer.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import com.raf446.zetplayer.data.local.ZetPlayerDatabase
import com.raf446.zetplayer.data.lyrics.LrcParser
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.repository.MediaRepository
import com.raf446.zetplayer.data.scanner.LocalMediaScanner
import com.raf446.zetplayer.player.PlayerController
import com.raf446.zetplayer.theme.DynamicAlbumTheme
import com.raf446.zetplayer.theme.ZetThemeMode
import com.raf446.zetplayer.theme.observeThemeMode
import com.raf446.zetplayer.theme.saveThemeMode
import com.raf446.zetplayer.ui.components.MainTab
import com.raf446.zetplayer.ui.components.MiniPlayerBar
import com.raf446.zetplayer.ui.components.ZetBottomNavigationBar
import com.raf446.zetplayer.ui.folder.FolderScreen
import com.raf446.zetplayer.ui.library.LibraryScreen
import com.raf446.zetplayer.ui.lyrics.LyricsScreen
import com.raf446.zetplayer.ui.player.NowPlayingScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@UnstableApi
class MainActivity : ComponentActivity() {
    private val widgetNavigationRequests = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val warmDarkWindow = 0xFF121110.toInt()
        window.setBackgroundDrawable(ColorDrawable(warmDarkWindow))
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false) == true) {
            widgetNavigationRequests.value++
        }
        setContent {
            ZetPlayerMain(
                widgetNavigationRequests = widgetNavigationRequests.asStateFlow(),
                onUpdateSystemBars = { useLightIcons ->
                    val style = if (useLightIcons) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)) {
            widgetNavigationRequests.value++
        }
    }

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "com.raf446.zetplayer.OPEN_NOW_PLAYING"
    }
}

@UnstableApi
@Composable
private fun ZetPlayerMain(
    widgetNavigationRequests: StateFlow<Int>,
    onUpdateSystemBars: (useLightIcons: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scanner = remember { LocalMediaScanner(context) }
    val database = remember { ZetPlayerDatabase.getInstance(context) }
    val repository = remember(database, scanner) {
        MediaRepository(
            scanner = scanner,
            lrcParser = LrcParser(context),
            favoriteDao = database.favoriteDao(),
            playlistDao = database.playlistDao(),
            lyricPreferenceDao = database.lyricPreferenceDao(),
            cachedLyricDao = database.cachedLyricDao()
        )
    }
    val player = remember(repository) { PlayerController(context, repository) }
    val coroutineScope = rememberCoroutineScope()
    val widgetRequest by widgetNavigationRequests.collectAsState()

    val themeModeFlow = remember(context) { observeThemeMode(context) }
    val themeMode by themeModeFlow.collectAsState(initial = ZetThemeMode.CoverGradientDark)

    var mediaIndex by remember { mutableStateOf(LocalMediaIndex(emptyList(), emptyList(), 0L)) }
    var mediaPermissionGranted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(MainTab.Library) }
    var initialFolderPath by remember { mutableStateOf<String?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Expandable player sheet state (0f = collapsed Mini-Player, 1f = full-screen NowPlaying)
    val sheetProgress = remember { Animatable(0f) }
    var sheetTargetExpanded by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var handledWidgetRequest by remember { mutableIntStateOf(0) }

    val sheetSpring = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val currentTrack by player.currentTrack.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val positionMs by player.positionMs.collectAsState()
    val durationMs by player.durationMs.collectAsState()
    val queue by player.queue.collectAsState()
    val shuffleEnabled by player.shuffleEnabled.collectAsState()
    val repeatMode by player.repeatMode.collectAsState()
    val sleepTimerRemainingMs by player.sleepTimerRemainingMs.collectAsState()
    val lyrics by player.lyrics.collectAsState()
    val lyricsSynced by player.lyricsSynced.collectAsState()
    val lyricsSourceLabel by player.lyricsSourceLabel.collectAsState()
    val lyricsLoading by player.lyricsLoading.collectAsState()
    val lyricOffsetMs by player.lyricOffsetMs.collectAsState()
    val activeLyricIndex by player.activeLyricIndex.collectAsState()
    val equalizerState by player.equalizerState.collectAsState()

    val favoritesFlow = remember(repository) { repository.observeFavorites() }
    val playlistsFlow = remember(repository) { repository.observePlaylists() }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val playlists by playlistsFlow.collectAsState(initial = emptyList())
    val favoriteUris = remember(favorites) { favorites.mapTo(mutableSetOf()) { it.mediaUri } }

    fun expandPlayerSheet() {
        if (currentTrack == null) return
        sheetTargetExpanded = true
        coroutineScope.launch {
            sheetProgress.animateTo(1f, sheetSpring)
        }
    }

    fun collapsePlayerSheet() {
        showLyrics = false
        sheetTargetExpanded = false
        coroutineScope.launch {
            sheetProgress.animateTo(0f, sheetSpring)
        }
    }

    fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasAudioPermission(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun rescan() {
        if (!hasAudioPermission()) {
            mediaPermissionGranted = false
            return
        }
        coroutineScope.launch {
            isScanning = true
            runCatching { scanner.scan() }.onSuccess { mediaIndex = it }
            isScanning = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        mediaPermissionGranted = result.values.any { it } || hasAudioPermission()
        if (mediaPermissionGranted) rescan()
    }

    fun requestMediaPermission() = permissionLauncher.launch(requiredPermissions())

    LaunchedEffect(Unit) {
        runCatching { player.connect() }
        mediaPermissionGranted = hasAudioPermission()
        if (mediaPermissionGranted) rescan()
    }

    LaunchedEffect(widgetRequest, currentTrack != null) {
        if (widgetRequest > handledWidgetRequest && currentTrack != null) {
            handledWidgetRequest = widgetRequest
            expandPlayerSheet()
        }
    }

    LaunchedEffect(currentTrack == null) {
        if (currentTrack == null) {
            showLyrics = false
            sheetTargetExpanded = false
            sheetProgress.snapTo(0f)
        }
    }

    DisposableEffect(player) {
        onDispose { player.close() }
    }

    DynamicAlbumTheme(mediaUri = currentTrack?.uri, themeMode = themeMode) { dynamicColors ->
        val scheme = MaterialTheme.colorScheme
        val progress = sheetProgress.value.coerceIn(0f, 1f)
        val useLightSystemBarIcons = !dynamicColors.isLightTheme || progress > 0.45f

        LaunchedEffect(useLightSystemBarIcons) {
            onUpdateSystemBars(useLightSystemBarIcons)
        }

        // Base BackHandlers
        BackHandler(enabled = selectedTab == MainTab.Folders && !searchActive && !sheetTargetExpanded && progress < 0.05f) {
            selectedTab = MainTab.Library
        }
        BackHandler(enabled = searchActive && !sheetTargetExpanded && progress < 0.05f) {
            searchActive = false
            searchQuery = ""
        }

        val density = LocalDensity.current
        val minSheetDragPx = with(density) { 240.dp.toPx() }
        val reservedBottomPx = with(density) { 150.dp.toPx() }
        var containerHeightPx by remember { mutableFloatStateOf(with(density) { 780.dp.toPx() }) }
        val maxDragPx = (containerHeightPx - reservedBottomPx).coerceAtLeast(minSheetDragPx)

        val bottomReservedPadding = if (currentTrack != null) 174.dp else 102.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
                .onSizeChanged { size ->
                    if (size.height > 0) containerHeightPx = size.height.toFloat()
                }
        ) {
            val sheetDragState = rememberDraggableState { deltaPx ->
                val updated = (sheetProgress.value - (deltaPx / maxDragPx)).coerceIn(0f, 1f)
                coroutineScope.launch { sheetProgress.snapTo(updated) }
            }

            val onSheetDragStopped: (Float) -> Unit = { velocityPxPerSec ->
                val shouldExpand = when {
                    velocityPxPerSec < -650f -> true
                    velocityPxPerSec > 650f -> false
                    sheetTargetExpanded -> sheetProgress.value > 0.72f
                    else -> sheetProgress.value > 0.28f
                }
                if (shouldExpand) expandPlayerSheet() else collapsePlayerSheet()
            }

            // Main Full-Bleed Tab Content (Scrolls behind floating Mini-Player & Floating Capsule Nav)
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val offset = { fullWidth: Int -> (fullWidth * 0.07f).toInt() }
                    (fadeIn(tween(230, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { width ->
                            if (forward) offset(width) else -offset(width)
                        })
                        .togetherWith(
                            fadeOut(tween(160)) +
                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { width ->
                                    if (forward) -offset(width) else offset(width)
                                }
                        )
                },
                label = "TabContentTransition"
            ) { tab ->
                when (tab) {
                    MainTab.Library -> LibraryScreen(
                        index = mediaIndex,
                        favoriteUris = favoriteUris,
                        playlists = playlists,
                        currentTrackUri = currentTrack?.uri?.toString(),
                        isPlaying = isPlaying,
                        accent = dynamicColors,
                        themeMode = themeMode,
                        searchVisible = searchActive,
                        searchQuery = searchQuery,
                        bottomReservedPadding = bottomReservedPadding,
                        mediaPermissionGranted = mediaPermissionGranted,
                        isScanning = isScanning,
                        onCycleTheme = {
                            val nextMode = themeMode.next()
                            coroutineScope.launch { saveThemeMode(context, nextMode) }
                        },
                        onSearchQueryChange = { searchQuery = it },
                        onClearSearch = { searchQuery = "" },
                        onRequestPermission = { requestMediaPermission() },
                        onRescan = { rescan() },
                        onOpenFoldersTab = {
                            initialFolderPath = null
                            selectedTab = MainTab.Folders
                        },
                        onPlayQueue = { items, startIdx -> player.playQueue(items, startIdx) },
                        onShuffleAll = {
                            if (mediaIndex.items.isNotEmpty()) {
                                val shuffled = mediaIndex.items.shuffled()
                                player.playQueue(shuffled, 0)
                                player.setShuffleEnabled(true)
                            }
                        },
                        onToggleFavorite = { media ->
                            coroutineScope.launch {
                                if (media.uri.toString() in favoriteUris) repository.removeFavorite(media.uri)
                                else repository.addFavorite(media.uri)
                            }
                        },
                        onOpenPlaylist = { playlistId ->
                            val playlist = playlists.firstOrNull { it.playlist.playlistId == playlistId }
                            val items = playlist?.tracks.orEmpty().sortedBy { it.position }
                                .mapNotNull { ref -> mediaIndex.items.firstOrNull { it.uri.toString() == ref.mediaUri } }
                            if (items.isNotEmpty()) player.playQueue(items, 0)
                        }
                    )

                    MainTab.Folders -> FolderScreen(
                        folders = mediaIndex.folders,
                        mediaItems = mediaIndex.items,
                        currentTrackUri = currentTrack?.uri?.toString(),
                        accent = dynamicColors,
                        searchVisible = searchActive,
                        searchQuery = searchQuery,
                        bottomReservedPadding = bottomReservedPadding,
                        onSearchQueryChange = { searchQuery = it },
                        onClearSearch = { searchQuery = "" },
                        initialPath = initialFolderPath,
                        onPlayQueue = { items, startIdx -> player.playQueue(items, startIdx) }
                    )
                }
            }

            // Metrolist Floating Bottom Chrome: Expressive Capsule Mini-Player + Floating Capsule Nav + Search FAB
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                currentTrack?.let { activeTrack ->
                    MiniPlayerBar(
                        currentTrack = activeTrack,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        expansionProgress = progress,
                        accent = dynamicColors,
                        dragState = sheetDragState,
                        onDragStopped = onSheetDragStopped,
                        onExpand = { expandPlayerSheet() },
                        onPrevious = player::seekToPrevious,
                        onTogglePlayPause = player::togglePlayPause,
                        onNext = player::seekToNext
                    )
                }

                ZetBottomNavigationBar(
                    selectedTab = selectedTab,
                    searchActive = searchActive,
                    expansionProgress = progress,
                    onSelectTab = { nextTab ->
                        if (nextTab == MainTab.Folders && selectedTab != MainTab.Folders) {
                            initialFolderPath = null
                        }
                        selectedTab = nextTab
                    },
                    onToggleSearch = {
                        val next = !searchActive
                        searchActive = next
                        if (!next) searchQuery = ""
                    }
                )
            }

            // Expandable Full-Screen Bleed Player & Cinema Lyrics Sheet Overlay
            val track = currentTrack
            if (track != null && progress > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (progress * 0.50f).coerceIn(0f, 0.50f)))
                )

                val topCorner = ((1f - progress) * 30f).dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = (1f - progress) * maxDragPx
                            alpha = (progress * 1.85f).coerceIn(0f, 1f)
                            shape = RoundedCornerShape(topStart = topCorner, topEnd = topCorner)
                            clip = progress < 0.995f
                        }
                        .then(
                            if (!showLyrics) {
                                Modifier.draggable(
                                    state = sheetDragState,
                                    orientation = Orientation.Vertical,
                                    onDragStopped = { velocity -> onSheetDragStopped(velocity) }
                                )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = {
                            if (targetState) {
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 12 })
                                    .togetherWith(fadeOut(tween(170)))
                            } else {
                                fadeIn(tween(200))
                                    .togetherWith(
                                        fadeOut(tween(180)) +
                                            slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 12 }
                                    )
                            }
                        },
                        label = "PlayerLyricsTransition"
                    ) { lyricsVisible ->
                        if (lyricsVisible) {
                            LyricsScreen(
                                track = track,
                                lines = lyrics,
                                isSynced = lyricsSynced,
                                sourceLabel = lyricsSourceLabel,
                                activeLyricIndex = activeLyricIndex,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                isPlaying = isPlaying,
                                isLoading = lyricsLoading,
                                offsetMs = lyricOffsetMs,
                                accent = dynamicColors,
                                onCollapse = { showLyrics = false },
                                onTogglePlay = player::togglePlayPause,
                                onPrevious = player::seekToPrevious,
                                onNext = player::seekToNext,
                                onSeek = player::seekTo,
                                onOffsetChange = { offset -> coroutineScope.launch { player.setLyricOffset(offset) } },
                                onChooseLrc = { uri -> coroutineScope.launch { player.setCustomLyrics(track.uri, uri, lyricOffsetMs) } },
                                onSearchOnline = { title, artist -> player.searchOnlineLyrics(title, artist) }
                            )
                        } else {
                            NowPlayingScreen(
                                track = track,
                                queue = queue,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                isPlaying = isPlaying,
                                shuffleEnabled = shuffleEnabled,
                                repeatMode = repeatMode,
                                isFavorite = track.uri.toString() in favoriteUris,
                                lyrics = lyrics,
                                isLyricsSynced = lyricsSynced,
                                activeLyricIndex = activeLyricIndex,
                                lyricsLoading = lyricsLoading,
                                lyricsSourceLabel = lyricsSourceLabel,
                                lyricOffsetMs = lyricOffsetMs,
                                sleepTimerRemainingMs = sleepTimerRemainingMs,
                                equalizerState = equalizerState,
                                accent = dynamicColors,
                                onCollapse = { collapsePlayerSheet() },
                                onTogglePlay = player::togglePlayPause,
                                onPrevious = player::seekToPrevious,
                                onNext = player::seekToNext,
                                onSeek = player::seekTo,
                                onShuffle = { player.setShuffleEnabled(!shuffleEnabled) },
                                onRepeat = player::cycleRepeatMode,
                                onFavorite = {
                                    coroutineScope.launch {
                                        if (track.uri.toString() in favoriteUris) repository.removeFavorite(track.uri)
                                        else repository.addFavorite(track.uri)
                                    }
                                },
                                onQueueItem = player::selectQueueItem,
                                onLyrics = { showLyrics = true },
                                onOffsetChange = { offset -> coroutineScope.launch { player.setLyricOffset(offset) } },
                                onStartSleepTimer = player::startSleepTimer,
                                onCancelSleepTimer = player::cancelSleepTimer,
                                onEqualizerPreset = player::applyEqualizerPreset,
                                onEqualizerGain = player::setEqualizerBandGain
                            )
                        }
                    }
                }
            }

            BackHandler(enabled = (sheetTargetExpanded || progress > 0.05f) && !showLyrics) {
                collapsePlayerSheet()
            }
            BackHandler(enabled = showLyrics) {
                showLyrics = false
            }
        }
    }
}
