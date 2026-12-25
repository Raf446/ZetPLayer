package com.raf446.zetplayer.widget

import android.content.ComponentName
import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.player.PlaybackService
import com.raf446.zetplayer.player.PlaybackWidgetState
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@UnstableApi
abstract class WidgetPlayerAction : ActionCallback {
    protected abstract fun dispatch(player: Player)

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val controller = try {
            future.awaitController()
        } catch (_: Exception) {
            future.cancel(false)
            return
        }
        try {
            dispatch(controller)
            val media = controller.currentMediaItem
            val local = media?.localConfiguration?.uri?.let { uri ->
                val mime = media.localConfiguration?.mimeType
                val title = media.mediaMetadata.title?.toString() ?: uri.lastPathSegment.orEmpty()
                val format = uri.lastPathSegment.orEmpty().substringAfterLast('.', "MEDIA").uppercase()
                MediaItemLocal(
                    id = uri.lastPathSegment?.toLongOrNull() ?: 0L,
                    uri = uri,
                    title = title,
                    artist = media.mediaMetadata.artist?.toString(),
                    album = media.mediaMetadata.albumTitle?.toString(),
                    duration = 0L,
                    size = 0L,
                    mimeType = mime,
                    formatLabel = format,
                    bitrate = null,
                    sampleRate = null,
                    resolution = null,
                    folderPath = "Penyimpanan utama",
                    isVideo = mime?.startsWith("video/") == true,
                    hasSubtitle = media.localConfiguration?.subtitleConfigurations?.isNotEmpty() == true,
                    subtitleUri = media.localConfiguration?.subtitleConfigurations?.firstOrNull()?.uri
                )
            }
            updateMediaWidgets(context, PlaybackWidgetState(local, controller.isPlaying, null))
        } finally {
            MediaController.releaseFuture(future)
        }
    }
}

@UnstableApi
class WidgetPlayPauseAction : WidgetPlayerAction() {
    override fun dispatch(player: Player) {
        if (player.isPlaying) player.pause() else player.play()
    }
}

@UnstableApi
class WidgetNextAction : WidgetPlayerAction() {
    override fun dispatch(player: Player) = player.seekToNext()
}

@UnstableApi
class WidgetPreviousAction : WidgetPlayerAction() {
    override fun dispatch(player: Player) = player.seekToPrevious()
}

private suspend fun ListenableFuture<MediaController>.awaitController(): MediaController = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel(false) }
    addListener({
        try {
            if (continuation.isActive) continuation.resume(get())
        } catch (error: Exception) {
            if (continuation.isActive) continuation.resumeWithException(error.cause ?: error)
        }
    }, DIRECT_EXECUTOR)
}

private val DIRECT_EXECUTOR = Executor { it.run() }
