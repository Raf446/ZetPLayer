package com.raf446.zetplayer.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.raf446.zetplayer.data.local.VideoProgressEntity
import com.raf446.zetplayer.data.model.LyricLine
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.data.repository.MediaRepository
import com.raf446.zetplayer.widget.updateMediaWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executor
import java.util.concurrent.ExecutionException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class PlaybackMode { Audio, Video }
enum class PlaybackRepeatMode { Off, One, All }

data class PlaybackWidgetState(
    val track: MediaItemLocal?,
    val isPlaying: Boolean,
    val activeLyric: LyricLine?
)

@UnstableApi
class PlayerController(
    context: Context,
    private val repository: MediaRepository
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var tickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sleepTimerDeadlineElapsedMs: Long? = null
    private var lastVideoSaveElapsedMs = 0L
    private var lastWidgetState: PlaybackWidgetState? = null
    private val equalizer = SafeEqualizer()

    private val _currentTrack = MutableStateFlow<MediaItemLocal?>(null)
    val currentTrack: StateFlow<MediaItemLocal?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playbackMode = MutableStateFlow(PlaybackMode.Audio)
    val playbackMode: StateFlow<PlaybackMode> = _playbackMode.asStateFlow()

    private val _queue = MutableStateFlow<List<MediaItemLocal>>(emptyList())
    val queue: StateFlow<List<MediaItemLocal>> = _queue.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(PlaybackRepeatMode.Off)
    val repeatMode: StateFlow<PlaybackRepeatMode> = _repeatMode.asStateFlow()

    private val _sleepTimerRemainingMs = MutableStateFlow(0L)
    val sleepTimerRemainingMs: StateFlow<Long> = _sleepTimerRemainingMs.asStateFlow()

    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    private val _lyricOffsetMs = MutableStateFlow(0L)
    val lyricOffsetMs: StateFlow<Long> = _lyricOffsetMs.asStateFlow()

    private val _activeLyricIndex = MutableStateFlow(-1)
    val activeLyricIndex: StateFlow<Int> = _activeLyricIndex.asStateFlow()

    private val _equalizerState = MutableStateFlow<SafeEqualizer.EqualizerState>(SafeEqualizer.EqualizerState.Unavailable)
    val equalizerState: StateFlow<SafeEqualizer.EqualizerState> = _equalizerState.asStateFlow()

    /** Shared session player for Media3 Android views such as PlayerView. */
    val media3Player: Player? get() = mediaController

    /** Called when the track, playing state, or active lyric changes. Always delivered on the main thread. */
    var onWidgetStateChanged: ((PlaybackWidgetState) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            saveVideoPosition(_currentTrack.value, _positionMs.value, _durationMs.value)
            syncFromController()
            loadCurrentLyrics()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (!isPlaying) saveVideoPosition(_currentTrack.value, _positionMs.value, _durationMs.value)
            emitWidgetStateIfChanged()
        }

        override fun onPlaybackStateChanged(playbackState: Int) = syncFromController()

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = repeatMode.toRepeatMode()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffleEnabled.value = shuffleModeEnabled
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            _equalizerState.value = equalizer.bind(audioSessionId)
        }

        override fun onEvents(player: Player, events: Player.Events) {
            syncFromController()
        }
    }

    suspend fun connect() {
        if (mediaController != null) return
        val future = withContext(Dispatchers.Main.immediate) {
            val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
            MediaController.Builder(appContext, token).buildAsync().also { controllerFuture = it }
        }
        val connected = future.awaitCancellable()
        withContext(Dispatchers.Main.immediate) {
            if (!scope.isActive) {
                connected.release()
                return@withContext
            }
            mediaController?.removeListener(playerListener)
            mediaController?.release()
            mediaController = connected
            connected.addListener(playerListener)
            _repeatMode.value = connected.repeatMode.toRepeatMode()
            _shuffleEnabled.value = connected.shuffleModeEnabled
            syncFromController()
            loadCurrentLyrics()
            tickerJob?.cancel()
            tickerJob = scope.launch { runTicker() }
            _equalizerState.value = equalizer.bind(connected.audioSessionId)
        }
    }

    fun playQueue(items: List<MediaItemLocal>, startIndex: Int = 0) {
        require(items.isNotEmpty()) { "Antrean tidak boleh kosong" }
        require(startIndex in items.indices) { "Indeks mulai di luar antrean" }
        val controller = requireController()
        saveVideoPosition(_currentTrack.value, _positionMs.value, _durationMs.value)
        _queue.value = items.toList()
        controller.setMediaItems(items.map(::toMediaItem), startIndex, C.TIME_UNSET)
        controller.prepare()
        controller.play()
        syncFromController()
        loadCurrentLyrics()
    }

    fun play(item: MediaItemLocal) = playQueue(listOf(item))
    fun selectQueueItem(index: Int) {
        val controller = requireController()
        if (index in 0 until controller.mediaItemCount) controller.seekTo(index, C.TIME_UNSET)
    }

    fun setPlaybackMode(mode: PlaybackMode) {
        val track = _currentTrack.value ?: return
        _playbackMode.value = if (mode == PlaybackMode.Video && track.isVideo) PlaybackMode.Video else PlaybackMode.Audio
    }

    fun setVideoSubtitle(subtitleUri: Uri) {
        val controller = requireController()
        val track = _currentTrack.value?.takeIf { it.isVideo } ?: return
        val index = controller.currentMediaItemIndex
        if (index == C.INDEX_UNSET) return
        val updated = track.copy(hasSubtitle = true, subtitleUri = subtitleUri)
        val updatedQueue = _queue.value.toMutableList()
        if (index in updatedQueue.indices) updatedQueue[index] = updated
        _queue.value = updatedQueue
        controller.replaceMediaItem(index, toMediaItem(updated))
        _currentTrack.value = updated
    }

    fun play() = requireController().play()
    fun pause() = requireController().pause()
    fun togglePlayPause() {
        val controller = requireController()
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun seekTo(positionMs: Long) = requireController().seekTo(positionMs.coerceAtLeast(0L))
    fun seekToNext() = requireController().seekToNext()
    fun seekToPrevious() = requireController().seekToPrevious()

    fun setShuffleEnabled(enabled: Boolean) {
        requireController().shuffleModeEnabled = enabled
        _shuffleEnabled.value = enabled
    }

    fun cycleRepeatMode() {
        val controller = requireController()
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setRepeatMode(mode: PlaybackRepeatMode) {
        requireController().repeatMode = mode.toPlayerRepeatMode()
    }

    fun startSleepTimer(durationMs: Long) {
        require(durationMs > 0) { "Durasi timer harus lebih dari nol" }
        sleepTimerJob?.cancel()
        sleepTimerDeadlineElapsedMs = SystemClock.elapsedRealtime() + durationMs
        sleepTimerJob = scope.launch {
            while (isActive) {
                val remaining = (sleepTimerDeadlineElapsedMs ?: break) - SystemClock.elapsedRealtime()
                _sleepTimerRemainingMs.value = remaining.coerceAtLeast(0L)
                if (remaining <= 0) {
                    mediaController?.pause()
                    sleepTimerDeadlineElapsedMs = null
                    break
                }
                delay(minOf(250L, remaining))
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerDeadlineElapsedMs = null
        _sleepTimerRemainingMs.value = 0L
    }

    suspend fun setLyricOffset(offsetMs: Long) {
        val track = _currentTrack.value ?: return
        _lyricOffsetMs.value = offsetMs
        repository.saveLyricPreference(track.uri, _lyricsSourceUri, offsetMs)
        loadCurrentLyrics()
    }

    suspend fun setCustomLyrics(trackUri: Uri, lrcUri: Uri, offsetMs: Long = 0L) {
        repository.saveLyricPreference(trackUri, lrcUri, offsetMs)
        if (_currentTrack.value?.uri == trackUri) loadCurrentLyrics()
    }

    fun applyEqualizerPreset(index: Int) {
        _equalizerState.value = equalizer.usePreset(index)
    }

    fun setEqualizerBandGain(index: Int, gainMb: Int) {
        _equalizerState.value = equalizer.setFiveBandGain(index, gainMb)
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        _equalizerState.value = equalizer.setEnabled(enabled)
    }

    suspend fun getSavedVideoProgress(uri: Uri): VideoProgressEntity? =
        repository.getVideoProgress(uri)

    suspend fun disconnect() = withContext(Dispatchers.Main.immediate) {
        saveVideoPosition(_currentTrack.value, _positionMs.value, _durationMs.value)
        tickerJob?.cancel()
        tickerJob = null
        cancelSleepTimer()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
        controllerFuture?.cancel(false)
        controllerFuture = null
        equalizer.release()
        _equalizerState.value = SafeEqualizer.EqualizerState.Unavailable
    }

    fun close() {
        scope.launch { disconnect() }.invokeOnCompletion { scope.cancel() }
    }

    private suspend fun runTicker() {
        while (scope.isActive) {
            syncFromController()
            updateActiveLyric()
            val track = _currentTrack.value
            if (track?.isVideo == true && _isPlaying.value) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastVideoSaveElapsedMs >= VIDEO_SAVE_INTERVAL_MS) {
                    lastVideoSaveElapsedMs = now
                    saveVideoPosition(track, _positionMs.value, _durationMs.value)
                }
            }
            delay(POSITION_POLL_INTERVAL_MS)
        }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val media = controller.currentMediaItem
        val oldUri = _currentTrack.value?.uri
        val track = media?.let { toLocalMediaItem(it) }
        _currentTrack.value = track
        _isPlaying.value = controller.isPlaying
        _positionMs.value = controller.currentPosition.coerceAtLeast(0L)
        _durationMs.value = controller.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
        if (oldUri != track?.uri) {
            _playbackMode.value = if (track?.isVideo == true) PlaybackMode.Video else PlaybackMode.Audio
        }
        _shuffleEnabled.value = controller.shuffleModeEnabled
        _repeatMode.value = controller.repeatMode.toRepeatMode()
        if (oldUri != track?.uri) {
            _lyrics.value = emptyList()
            _activeLyricIndex.value = -1
            emitWidgetStateIfChanged()
        }
    }

    private fun loadCurrentLyrics() {
        val track = _currentTrack.value ?: run {
            _lyrics.value = emptyList()
            _lyricOffsetMs.value = 0L
            _lyricsSourceUri = null
            updateActiveLyric()
            return
        }
        if (track.isVideo) {
            _lyrics.value = emptyList()
            _lyricOffsetMs.value = 0L
            _lyricsSourceUri = null
            updateActiveLyric()
            return
        }
        scope.launch {
            val preference = repository.getLyricPreference(track.uri)
            val loaded = repository.loadLyrics(track.uri, track.folderPath)
            if (_currentTrack.value?.uri != track.uri) return@launch
            _lyrics.value = loaded.lines
            _lyricsSourceUri = loaded.sourceUri ?: preference?.lrcUri?.let { Uri.parse(it) }
            _lyricOffsetMs.value = preference?.offsetMs ?: 0L
            updateActiveLyric()
        }
    }

    private var _lyricsSourceUri: Uri? = null

    private fun updateActiveLyric() {
        val lines = _lyrics.value
        val position = _positionMs.value
        val index = lines.indexOfLast { it.timeMs <= position }
        if (index != _activeLyricIndex.value) {
            _activeLyricIndex.value = index
            emitWidgetStateIfChanged()
        }
    }

    private fun emitWidgetStateIfChanged() {
        val state = PlaybackWidgetState(
            track = _currentTrack.value,
            isPlaying = _isPlaying.value,
            activeLyric = _lyrics.value.getOrNull(_activeLyricIndex.value)
        )
        if (state != lastWidgetState) {
            lastWidgetState = state
            onWidgetStateChanged?.invoke(state)
            scope.launch(Dispatchers.IO) { runCatching { updateMediaWidgets(appContext, state) } }
        }
    }

    private fun saveVideoPosition(track: MediaItemLocal?, positionMs: Long, durationMs: Long) {
        if (track?.isVideo != true) return
        scope.launch(Dispatchers.IO) {
            runCatching { repository.saveVideoProgress(track.uri, positionMs, durationMs) }
        }
    }

    private fun toMediaItem(item: MediaItemLocal): MediaItem {
        val builder = MediaItem.Builder()
            .setMediaId(item.uri.toString())
            .setUri(item.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.artist)
                    .setAlbumTitle(item.album)
                    .build()
            )
        item.mimeType?.let(builder::setMimeType)
        if (item.isVideo && item.subtitleUri != null) {
            val subtitle = MediaItem.SubtitleConfiguration.Builder(item.subtitleUri)
                .setMimeType(subtitleMimeType(item.subtitleUri))
                .setLanguage("id")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(subtitle))
        }
        return builder.build()
    }

    private fun subtitleMimeType(uri: Uri): String = when (uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase()) {
        "ass", "ssa" -> MimeTypes.TEXT_SSA
        else -> MimeTypes.APPLICATION_SUBRIP
    }

    private fun toLocalMediaItem(item: MediaItem): MediaItemLocal {
        val uri = item.localConfiguration?.uri ?: Uri.EMPTY
        return _queue.value.firstOrNull { it.uri == uri }
            ?: MediaItemLocal(
                id = uri.lastPathSegment?.toLongOrNull() ?: 0L,
                uri = uri,
                title = item.mediaMetadata.title?.toString() ?: "Media lokal",
                artist = item.mediaMetadata.artist?.toString(),
                album = item.mediaMetadata.albumTitle?.toString(),
                duration = 0L,
                size = 0L,
                mimeType = item.localConfiguration?.mimeType,
                formatLabel = item.localConfiguration?.mimeType?.substringAfter('/')?.uppercase() ?: "MEDIA",
                bitrate = null,
                sampleRate = null,
                resolution = null,
                folderPath = "Penyimpanan utama",
                isVideo = item.localConfiguration?.mimeType?.startsWith("video/") == true ||
                    item.localConfiguration?.subtitleConfigurations?.isNotEmpty() == true,
                hasSubtitle = item.localConfiguration?.subtitleConfigurations?.isNotEmpty() == true,
                subtitleUri = item.localConfiguration?.subtitleConfigurations?.firstOrNull()?.uri
            )
    }

    private fun requireController(): MediaController =
        checkNotNull(mediaController) { "Pemutar belum terhubung. Panggil connect() terlebih dahulu." }

    private fun Int.toRepeatMode(): PlaybackRepeatMode = when (this) {
        Player.REPEAT_MODE_ONE -> PlaybackRepeatMode.One
        Player.REPEAT_MODE_ALL -> PlaybackRepeatMode.All
        else -> PlaybackRepeatMode.Off
    }

    private fun PlaybackRepeatMode.toPlayerRepeatMode(): Int = when (this) {
        PlaybackRepeatMode.Off -> Player.REPEAT_MODE_OFF
        PlaybackRepeatMode.One -> Player.REPEAT_MODE_ONE
        PlaybackRepeatMode.All -> Player.REPEAT_MODE_ALL
    }

    private suspend fun <T> ListenableFuture<T>.awaitCancellable(): T = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel(false) }
        addListener({
            try {
                if (continuation.isActive) continuation.resume(get())
            } catch (error: ExecutionException) {
                if (continuation.isActive) continuation.resumeWithException(error.cause ?: error)
            } catch (error: Exception) {
                if (continuation.isActive) continuation.resumeWithException(error)
            }
        }, DIRECT_EXECUTOR)
    }

    private companion object {
        const val POSITION_POLL_INTERVAL_MS = 250L
        const val VIDEO_SAVE_INTERVAL_MS = 5_000L
        val DIRECT_EXECUTOR = Executor { it.run() }
    }
}
