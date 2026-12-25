package com.raf446.zetplayer.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.raf446.zetplayer.data.local.ZetPlayerDatabase
import com.raf446.zetplayer.data.lyrics.LrcParser
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.repository.MediaRepository
import com.raf446.zetplayer.data.scanner.LocalMediaScanner
import com.raf446.zetplayer.player.PlayerController
import com.raf446.zetplayer.theme.DynamicAlbumTheme
import com.raf446.zetplayer.theme.ZetColors
import com.raf446.zetplayer.ui.components.MainTab
import com.raf446.zetplayer.ui.components.MiniPlayerAndNav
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
        val matteBg = 0xFF0B0D11.toInt()
        window.setBackgroundDrawable(ColorDrawable(matteBg))
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(matteBg),
            navigationBarStyle = SystemBarStyle.dark(matteBg)
        )
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false) == true) {
            widgetNavigationRequests.value++
        }
        setContent { ZetPlayerMain(widgetNavigationRequests.asStateFlow()) }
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
private fun ZetPlayerMain(widgetNavigationRequests: StateFlow<Int>) {
    val context = androidx.compose.ui.platform.LocalContext.current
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
    val queue by player.queue.collectAsState()
    val shuffleEnabled by player.shuffleEnabled.collectAsState()
    val repeatMode by player.repeatMode.collectAsState()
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

    LaunchedEffect(widgetRequest) {
        if (widgetRequest > 0) {
            navController.navigate("player") { launchSingleTop = true }
        }
    }

    DisposableEffect(player) {
        onDispose { player.close() }
    }

    val currentRoute by navController.currentBackStackEntryAsState()
    val route = currentRoute?.destination?.route
    val tab = when (route) {
        "folder" -> MainTab.Folders
        "player", "lyrics" -> MainTab.Player
        else -> MainTab.Library
    }

    DynamicAlbumTheme(mediaUri = currentTrack?.uri) { dynamicColors ->
        Column(
            Modifier
                .fillMaxSize()
                .background(ZetColors.Background)
                .statusBarsPadding()
        ) {
            NavHost(
                navController = navController,
                startDestination = "library",
                modifier = Modifier.weight(1f)
            ) {
                composable("library") {
                    LibraryScreen(
                        index = mediaIndex,
                        favoriteUris = favoriteUris,
                        playlists = playlists,
                        mediaPermissionGranted = mediaPermissionGranted,
                        isScanning = isScanning,
                        onRequestPermission = { requestMediaPermission() },
                        onRescan = { rescan() },
                        onOpenFolder = { path ->
                            initialFolderPath = path
                            navController.navigate("folder") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onPlayQueue = { items, startIdx -> player.playQueue(items, startIdx) },
                        onShuffleAll = {
                            if (mediaIndex.items.isNotEmpty()) {
                                val shuffled = mediaIndex.items.shuffled()
                                player.playQueue(shuffled, 0)
                                player.setShuffleEnabled(true)
                            }
                        },
                        onOpenPlaylist = { playlistId ->
                            val playlist = playlists.firstOrNull { it.playlist.playlistId == playlistId }
                            val items = playlist?.tracks.orEmpty().sortedBy { it.position }
                                .mapNotNull { ref -> mediaIndex.items.firstOrNull { it.uri.toString() == ref.mediaUri } }
                            if (items.isNotEmpty()) player.playQueue(items, 0)
                        }
                    )
                }

                composable("folder") {
                    FolderScreen(
                        folders = mediaIndex.folders,
                        mediaItems = mediaIndex.items,
                        initialPath = initialFolderPath,
                        onPlayQueue = { items, startIdx -> player.playQueue(items, startIdx) }
                    )
                }

                composable("player") {
                    val track = currentTrack
                    if (track == null) {
                        Box(
                            Modifier.fillMaxSize().background(ZetColors.Background).padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Belum ada audio yang diputar",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZetColors.TextPrimary
                                )
                                Text(
                                    text = "Pilih lagu dari Pustaka atau Folder untuk mulai mendengarkan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZetColors.TextSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                Button(
                                    onClick = { navController.navigate("library") { launchSingleTop = true } },
                                    modifier = Modifier.padding(top = 16.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ZetColors.Accent,
                                        contentColor = ZetColors.OnAccent
                                    )
                                ) {
                                    Text("Buka Pustaka", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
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
                            equalizerState = equalizerState,
                            accent = dynamicColors,
                            onCollapse = {
                                if (!navController.popBackStack()) navController.navigate("library")
                            },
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
                            onLyrics = { navController.navigate("lyrics") { launchSingleTop = true } },
                            onEqualizerPreset = player::applyEqualizerPreset,
                            onEqualizerGain = player::setEqualizerBandGain
                        )
                    }
                }

                composable("lyrics") {
                    val track = currentTrack
                    if (track == null) {
                        Box(
                            Modifier.fillMaxSize().background(ZetColors.Background),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tidak ada lirik untuk ditampilkan", color = ZetColors.TextSecondary)
                        }
                    } else {
                        LyricsScreen(
                            track = track,
                            lines = lyrics,
                            isSynced = lyricsSynced,
                            sourceLabel = lyricsSourceLabel,
                            activeLyricIndex = activeLyricIndex,
                            isPlaying = isPlaying,
                            isLoading = lyricsLoading,
                            offsetMs = lyricOffsetMs,
                            accent = dynamicColors,
                            onCollapse = {
                                if (!navController.popBackStack()) navController.navigate("player")
                            },
                            onTogglePlay = player::togglePlayPause,
                            onSeek = player::seekTo,
                            onOffsetChange = { offset -> coroutineScope.launch { player.setLyricOffset(offset) } },
                            onChooseLrc = { uri -> coroutineScope.launch { player.setCustomLyrics(track.uri, uri, lyricOffsetMs) } },
                            onSearchOnline = { title, artist -> player.searchOnlineLyrics(title, artist) }
                        )
                    }
                }
            }

            MiniPlayerAndNav(
                currentTrack = currentTrack,
                showMiniPlayer = route != "player" && route != "lyrics",
                isPlaying = isPlaying,
                selectedTab = tab,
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
                    initialFolderPath = null
                    navController.navigate("folder") {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onPlayer = {
                    if (currentTrack == null && mediaIndex.items.isNotEmpty()) {
                        player.playQueue(mediaIndex.items, 0)
                    }
                    navController.navigate("player") { launchSingleTop = true }
                },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }
}
