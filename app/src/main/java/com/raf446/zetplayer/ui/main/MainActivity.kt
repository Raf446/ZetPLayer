package com.raf446.zetplayer.ui.main

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.raf446.zetplayer.data.local.ZetPlayerDatabase
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.data.repository.MediaRepository
import com.raf446.zetplayer.data.scanner.LocalMediaScanner
import com.raf446.zetplayer.data.lyrics.LrcParser
import com.raf446.zetplayer.player.PlayerController
import com.raf446.zetplayer.player.PlaybackMode
import com.raf446.zetplayer.theme.DynamicAlbumTheme
import com.raf446.zetplayer.ui.components.MainTab
import com.raf446.zetplayer.ui.components.MiniPlayerAndNav
import com.raf446.zetplayer.ui.folder.FolderScreen
import com.raf446.zetplayer.ui.library.LibraryScreen
import com.raf446.zetplayer.ui.player.NowPlayingScreen
import com.raf446.zetplayer.ui.player.VideoPlayerView
import com.raf446.zetplayer.ui.lyrics.LyricsScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {
    private val widgetNavigationRequests = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)) widgetNavigationRequests.value++
        setContent { ZetPlayerMain(widgetNavigationRequests.asStateFlow()) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)) widgetNavigationRequests.value++
    }

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "com.raf446.zetplayer.OPEN_NOW_PLAYING"
    }
}

@Composable
private fun ZetPlayerMain(widgetNavigationRequests: kotlinx.coroutines.flow.StateFlow<Int>) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scanner = remember { LocalMediaScanner(context) }
    val database = remember { ZetPlayerDatabase.getInstance(context) }
    val repository = remember(database, scanner) {
        MediaRepository(
            scanner = scanner,
            lrcParser = LrcParser(context),
            favoriteDao = database.favoriteDao(),
            playlistDao = database.playlistDao(),
            videoProgressDao = database.videoProgressDao(),
            lyricPreferenceDao = database.lyricPreferenceDao()
        )
    }
    val player = remember(repository) { PlayerController(context, repository) }
    val coroutineScope = rememberCoroutineScope()
    val navController = rememberNavController()
    val widgetRequest by widgetNavigationRequests.collectAsState()

    var mediaIndex by remember { mutableStateOf(LocalMediaIndex(emptyList(), emptyList(), 0L)) }
    var mediaPermissionGranted by remember { mutableStateOf(false) }
    var initialFolderPath by remember { mutableStateOf<String?>(null) }
    var isScanning by remember { mutableStateOf(false) }

    val currentTrack by player.currentTrack.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val positionMs by player.positionMs.collectAsState()
    val durationMs by player.durationMs.collectAsState()
    val playbackMode by player.playbackMode.collectAsState()
    val queue by player.queue.collectAsState()
    val shuffleEnabled by player.shuffleEnabled.collectAsState()
    val repeatMode by player.repeatMode.collectAsState()
    val lyrics by player.lyrics.collectAsState()
    val lyricOffsetMs by player.lyricOffsetMs.collectAsState()
    val activeLyricIndex by player.activeLyricIndex.collectAsState()
    val equalizerState by player.equalizerState.collectAsState()
    val favoritesFlow = remember(repository) { repository.observeFavorites() }
    val playlistsFlow = remember(repository) { repository.observePlaylists() }
    val progressFlow = remember(repository) { repository.observeAllVideoProgress() }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val playlists by playlistsFlow.collectAsState(initial = emptyList())
    val videoProgress by progressFlow.collectAsState(initial = emptyList())
    val favoriteUris = remember(favorites) { favorites.mapTo(mutableSetOf()) { it.mediaUri } }

    fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasAnyMediaPermission(): Boolean = requiredPermissions().any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun rescan() {
        if (!hasAnyMediaPermission()) {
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
        mediaPermissionGranted = result.values.any { it } || hasAnyMediaPermission()
        if (mediaPermissionGranted) rescan()
    }

    fun requestMediaPermission() = permissionLauncher.launch(requiredPermissions())

    LaunchedEffect(Unit) {
        runCatching { player.connect() }
        mediaPermissionGranted = hasAnyMediaPermission()
        if (mediaPermissionGranted) rescan()
    }

    LaunchedEffect(widgetRequest) {
        if (widgetRequest > 0) navController.navigate("player") { launchSingleTop = true }
    }

    DisposableEffect(player) {
        onDispose { player.close() }
    }

    val currentRoute by navController.currentBackStackEntryAsState()
    val route = currentRoute?.destination?.route
    val tab = when {
        route == "folder" -> MainTab.Folders
        route == "player" || route == "lyrics" -> MainTab.Player
        currentTrack != null -> MainTab.Player
        else -> MainTab.Library
    }
    val mediaUri = currentTrack?.uri
    val isVideo = currentTrack?.isVideo == true

    DynamicAlbumTheme(mediaUri, isVideo) { dynamicColors ->
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            NavHost(
                navController = navController,
                startDestination = "library",
                modifier = Modifier.weight(1f)
            ) {
                composable("library") {
                    LibraryScreen(
                        index = mediaIndex,
                        favoriteUris = favoriteUris,
                        videoProgress = videoProgress,
                        playlists = playlists,
                        mediaPermissionGranted = mediaPermissionGranted,
                        isScanning = isScanning,
                        accent = dynamicColors,
                        onRequestPermission = { requestMediaPermission() },
                        onRescan = { rescan() },
                        onOpenFolder = { path -> initialFolderPath = path; navController.navigate("folder") },
                        onPlay = { item -> playItem(player, repository, item, coroutineScope) },
                        onContinueVideo = { item, _ -> playItem(player, repository, item, coroutineScope) },
                        onOpenPlaylist = { playlistId ->
                            val playlist = playlists.firstOrNull { it.playlist.playlistId == playlistId }
                            val items = playlist?.tracks.orEmpty().sortedBy { it.position }
                                .mapNotNull { ref -> mediaIndex.items.firstOrNull { it.uri.toString() == ref.mediaUri } }
                            if (items.isNotEmpty()) player.playQueue(items)
                        }
                    )
                }
                composable("folder") {
                    FolderScreen(
                        folders = mediaIndex.folders,
                        mediaItems = mediaIndex.items,
                        accent = dynamicColors,
                        initialPath = initialFolderPath,
                        onPlay = { item -> playItem(player, repository, item, coroutineScope) },
                        onPlayAll = { items -> if (items.isNotEmpty()) player.playQueue(items) }
                    )
                }
                composable("player") {
                    val track = currentTrack
                    if (track == null) {
                        Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Belum ada media yang diputar", style = MaterialTheme.typography.titleMedium)
                                Button(onClick = { navController.navigate("library") }, modifier = Modifier.padding(top = 12.dp)) {
                                    Text("Buka Pustaka")
                                }
                            }
                        }
                    } else if (track.isVideo && playbackMode == PlaybackMode.Video) {
                        VideoPlayerView(
                            track = track,
                            playerController = player,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            isPlaying = isPlaying,
                            playbackMode = playbackMode,
                            accent = dynamicColors,
                            onCollapse = {
                                if (!navController.popBackStack()) navController.navigate("library")
                            },
                            onModeSelected = player::setPlaybackMode,
                            onEqualizer = {},
                            onPrevious = player::seekToPrevious,
                            onNext = player::seekToNext,
                            onTogglePlay = player::togglePlayPause,
                            onSeek = player::seekTo,
                            onPictureInPicture = {
                                if (Build.VERSION.SDK_INT >= 26) {
                                    val activity = context.findActivity()
                                    activity?.enterPictureInPictureMode(
                                        PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
                                    )
                                }
                            }
                        )
                    } else {
                        NowPlayingScreen(
                            track = track,
                            queue = queue,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            isPlaying = isPlaying,
                            playbackMode = playbackMode,
                            shuffleEnabled = shuffleEnabled,
                            repeatMode = repeatMode,
                            isFavorite = track.uri.toString() in favoriteUris,
                            equalizerState = equalizerState,
                            accent = dynamicColors,
                            onCollapse = {
                                if (!navController.popBackStack()) navController.navigate("library")
                            },
                            onModeSelected = player::setPlaybackMode,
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
                            onLyrics = { navController.navigate("lyrics") },
                            onEqualizerPreset = player::applyEqualizerPreset,
                            onEqualizerGain = player::setEqualizerBandGain
                        )
                    }
                }
                composable("lyrics") {
                    val track = currentTrack
                    if (track == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Tidak ada lirik untuk ditampilkan", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LyricsScreen(
                            track = track,
                            lines = lyrics,
                            activeLyricIndex = activeLyricIndex,
                            positionMs = positionMs,
                            isPlaying = isPlaying,
                            offsetMs = lyricOffsetMs,
                            accent = dynamicColors,
                            onCollapse = { if (!navController.popBackStack()) navController.navigate("player") },
                            onTogglePlay = player::togglePlayPause,
                            onSeek = player::seekTo,
                            onOffsetChange = { offset -> coroutineScope.launch { player.setLyricOffset(offset) } },
                            onChooseLrc = { uri -> coroutineScope.launch { player.setCustomLyrics(track.uri, uri, lyricOffsetMs) } }
                        )
                    }
                }
            }

            MiniPlayerAndNav(
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                selectedTab = tab,
                accent = dynamicColors,
                onTogglePlayPause = player::togglePlayPause,
                onNext = player::seekToNext,
                onLibrary = {
                    navController.navigate("library") {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onFolders = {
                    navController.navigate("folder") {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onPlayer = {
                    if (currentTrack == null) mediaIndex.items.firstOrNull()?.let { playItem(player, repository, it, coroutineScope) }
                    navController.navigate("player") { launchSingleTop = true }
                },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun playItem(
    player: PlayerController,
    repository: MediaRepository,
    item: MediaItemLocal,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    player.play(item)
    if (item.isVideo) {
        coroutineScope.launch {
            repository.getVideoProgress(item.uri)?.let { saved ->
                if (player.currentTrack.value?.uri == item.uri) player.seekTo(saved.positionMs)
            }
        }
    }
}
