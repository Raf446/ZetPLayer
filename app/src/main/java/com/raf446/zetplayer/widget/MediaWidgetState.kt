package com.raf446.zetplayer.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.raf446.zetplayer.player.PlaybackWidgetState
import com.raf446.zetplayer.theme.extractArtworkBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class MediaWidgetSnapshot(
    val title: String = "",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val artworkPath: String = "",
    val lyricLine: String = ""
)

private val titleKey = stringPreferencesKey("track_title")
private val subtitleKey = stringPreferencesKey("track_subtitle")
private val playingKey = booleanPreferencesKey("is_playing")
private val artworkKey = stringPreferencesKey("artwork_path")
private val lyricKey = stringPreferencesKey("active_lyric")

/** Cache reduced cover art, then push a compact preference snapshot to every Glance widget. */
suspend fun updateMediaWidgets(context: Context, state: PlaybackWidgetState) {
    val appContext = context.applicationContext
    val track = state.track
    val snapshot = withContext(Dispatchers.IO) {
        val bitmap = track?.let { extractArtworkBitmap(appContext, it.uri, maxDimension = 256) }
        val smallBitmap = bitmap?.let { source ->
            val scale = minOf(1f, 256f / maxOf(source.width, source.height).coerceAtLeast(1))
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).toInt().coerceAtLeast(1),
                    (source.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }
        }
        val artFile = if (smallBitmap != null) {
            val output = File(appContext.cacheDir, "widget-art-${track?.id ?: 0L}.jpg")
            runCatching {
                FileOutputStream(output).use { smallBitmap.compress(Bitmap.CompressFormat.JPEG, 84, it) }
                output.absolutePath
            }.getOrDefault("")
        } else {
            ""
        }
        if (smallBitmap != null && smallBitmap !== bitmap && !smallBitmap.isRecycled) smallBitmap.recycle()

        val subtitleText = track?.let { item ->
            item.artist?.takeIf { it.isNotBlank() } ?: "${item.formatLabel} • Lokal"
        }.orEmpty()

        MediaWidgetSnapshot(
            title = track?.title.orEmpty(),
            subtitle = subtitleText,
            isPlaying = state.isPlaying,
            artworkPath = artFile,
            lyricLine = state.activeLyric?.text.orEmpty()
        )
    }
    updateMediaWidgets(appContext, snapshot)
}

suspend fun updateMediaWidgets(context: Context, state: MediaWidgetSnapshot) {
    val manager = GlanceAppWidgetManager(context)
    val ids = manager.getGlanceIds(MediaPlayerWidget::class.java)
    ids.forEach { id ->
        updateAppWidgetState(context, id) { prefs: MutablePreferences ->
            prefs[titleKey] = state.title
            prefs[subtitleKey] = state.subtitle
            prefs[playingKey] = state.isPlaying
            prefs[artworkKey] = state.artworkPath
            prefs[lyricKey] = state.lyricLine
        }
    }
    MediaPlayerWidget().updateAll(context)
}

internal fun readWidgetSnapshot(prefs: Preferences) = MediaWidgetSnapshot(
    title = prefs[titleKey].orEmpty(),
    subtitle = prefs[subtitleKey].orEmpty(),
    isPlaying = prefs[playingKey] ?: false,
    artworkPath = prefs[artworkKey].orEmpty(),
    lyricLine = prefs[lyricKey].orEmpty()
)

internal fun loadWidgetBitmap(path: String): Bitmap? =
    if (path.isBlank()) null else runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
