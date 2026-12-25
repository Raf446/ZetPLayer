package com.raf446.zetplayer.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import androidx.media3.common.util.UnstableApi
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.player.PlaybackMode
import com.raf446.zetplayer.player.PlayerController
import com.raf446.zetplayer.theme.DynamicAlbumColors
import kotlinx.coroutines.delay

@Composable
@UnstableApi
fun VideoPlayerView(
    track: MediaItemLocal,
    playerController: PlayerController,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    playbackMode: PlaybackMode,
    accent: DynamicAlbumColors,
    onCollapse: () -> Unit,
    onModeSelected: (PlaybackMode) -> Unit,
    onEqualizer: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onPictureInPicture: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var brightness by remember { mutableFloatStateOf(readBrightness(activity)) }
    var gestureStartBrightness by remember { mutableFloatStateOf(brightness) }
    var gestureStartVolume by remember { mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var dragTotalX by remember { mutableFloatStateOf(0f) }
    var dragMode by remember { mutableStateOf<DragMode?>(null) }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val extension = queryDisplayName(context, uri)?.substringAfterLast('.', "")?.lowercase()
            if (extension in setOf("srt", "ass", "ssa")) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                playerController.setVideoSubtitle(uri)
            } else {
                Toast.makeText(context, "Pilih berkas .srt, .ass, atau .ssa", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(gestureLabel) {
        if (gestureLabel != null) {
            delay(1_100)
            gestureLabel = null
        }
    }

    Column(modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
        PlayerTopBar(
            playbackMode = playbackMode,
            isVideoAvailable = track.isVideo,
            onCollapse = onCollapse,
            onModeSelected = onModeSelected,
            onEqualizer = onEqualizer,
            showEqualizer = false
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        player = playerController.media3Player
                    }
                },
                update = { view -> view.player = playerController.media3Player },
                onRelease = { view -> view.player = null },
                modifier = Modifier.fillMaxSize()
            )

            Box(
                Modifier.fillMaxSize().pointerInput(track.uri) {
                    detectDragGestures(
                        onDragStart = {
                            dragTotalX = 0f
                            dragMode = null
                            gestureStartBrightness = brightness
                            gestureStartVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                        },
                        onDragEnd = { dragMode = null },
                        onDragCancel = { dragMode = null },
                        onDrag = { change, dragAmount ->
                            dragTotalX += dragAmount.x
                            if (dragMode == null && kotlin.math.abs(dragTotalX) > 24f) {
                                dragMode = if (dragTotalX < 0f) DragMode.Brightness else DragMode.Volume
                            }
                            when (dragMode) {
                                DragMode.Brightness -> {
                                    val next = (gestureStartBrightness + dragTotalX / size.width * 1.4f).coerceIn(0.03f, 1f)
                                    brightness = next
                                    activity?.let { currentActivity ->
                                        val attributes = currentActivity.window.attributes
                                        attributes.screenBrightness = next
                                        currentActivity.window.attributes = attributes
                                    }
                                    gestureLabel = "Kecerahan ${(next * 100).toInt()}%"
                                }
                                DragMode.Volume -> {
                                    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val next = (gestureStartVolume + dragTotalX / size.width * maxVolume * 1.6f)
                                        .toInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                    gestureLabel = "Volume ${next * 100 / maxVolume}%"
                                }
                                null -> Unit
                            }
                            change.consume()
                        }
                    )
                }
            )

            if (gestureLabel != null) {
                Surface(shape = CircleShape, color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f)) {
                    Text(gestureLabel.orEmpty(), Modifier.padding(horizontal = 18.dp, vertical = 10.dp), color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.labelLarge)
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.76f))))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Text(track.title, style = MaterialTheme.typography.titleSmall, color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatTime(positionMs)} / ${formatTime(durationMs)}", style = MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f))
                Spacer(Modifier.height(5.dp))
                androidx.compose.material3.Slider(
                    value = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                    onValueChange = { if (durationMs > 0) onSeek((it * durationMs).toLong()) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = accent.accent, activeTrackColor = accent.accent)
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = { subtitlePicker.launch(arrayOf("application/x-subrip", "text/x-ssa", "text/plain", "application/octet-stream")) }) {
                        Icon(Icons.Rounded.ClosedCaption, contentDescription = "Pilih subtitle", tint = androidx.compose.ui.graphics.Color.White)
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", tint = androidx.compose.ui.graphics.Color.White)
                    }
                    IconButton(onClick = onTogglePlay) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar", tint = accent.accent, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", tint = androidx.compose.ui.graphics.Color.White)
                    }
                    IconButton(onClick = onPictureInPicture, enabled = Build.VERSION.SDK_INT >= 26) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Mode gambar dalam gambar", tint = androidx.compose.ui.graphics.Color.White)
                    }
                }
                if (!track.hasSubtitle) {
                    Text("Geser ke kiri untuk kecerahan · ke kanan untuk volume", style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.56f), modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

private enum class DragMode { Brightness, Volume }

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun readBrightness(activity: Activity?): Float =
    activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f

private fun queryDisplayName(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
} catch (_: SecurityException) {
    null
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val seconds = ms / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
