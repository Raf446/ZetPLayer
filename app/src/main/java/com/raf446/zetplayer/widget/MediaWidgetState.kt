package com.raf446.zetplayer.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.MutablePreferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.palette.graphics.Palette
import com.raf446.zetplayer.player.PlaybackWidgetState
import com.raf446.zetplayer.theme.extractArtworkBitmap
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaWidgetSnapshot(
    val title: String = "",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val artworkPath: String = "",
    val accentColor: Int = DEFAULT_ACCENT,
    val backgroundColor: Int = DEFAULT_BACKGROUND,
    val lyricLine: String = ""
)

private val titleKey = stringPreferencesKey("track_title")
private val subtitleKey = stringPreferencesKey("track_subtitle")
private val playingKey = booleanPreferencesKey("is_playing")
private val artworkKey = stringPreferencesKey("artwork_path")
private val accentKey = intPreferencesKey("accent_color")
private val backgroundKey = intPreferencesKey("background_color")
private val lyricKey = stringPreferencesKey("active_lyric")

/** Cache the reduced cover art, then push a compact preference snapshot to every widget. */
suspend fun updateMediaWidgets(context: Context, state: PlaybackWidgetState) {
    val appContext = context.applicationContext
    val track = state.track
    val snapshot = withContext(Dispatchers.IO) {
        val bitmap = track?.let { extractArtworkBitmap(appContext, it.uri, it.isVideo) }
        val smallBitmap = bitmap?.let { source ->
            val scale = minOf(1f, 256f / maxOf(source.width, source.height).coerceAtLeast(1))
            if (scale < 1f) Bitmap.createScaledBitmap(source, (source.width * scale).toInt().coerceAtLeast(1), (source.height * scale).toInt().coerceAtLeast(1), true)
            else source
        }
        val palette = smallBitmap?.let { runCatching { Palette.from(it).maximumColorCount(12).generate() }.getOrNull() }
        val accent = palette?.vibrantSwatch?.rgb ?: palette?.dominantSwatch?.rgb ?: DEFAULT_ACCENT
        val dominant = palette?.darkMutedSwatch?.rgb ?: palette?.mutedSwatch?.rgb ?: DEFAULT_BACKGROUND
        val artFile = if (smallBitmap != null) {
            val output = File(appContext.cacheDir, "widget-art-${track?.id ?: 0L}.jpg")
            runCatching { FileOutputStream(output).use { smallBitmap.compress(Bitmap.CompressFormat.JPEG, 82, it) }; output.absolutePath }.getOrDefault("")
        } else ""
        if (smallBitmap != null && smallBitmap !== bitmap) smallBitmap.recycle()
        bitmap?.recycle()
        MediaWidgetSnapshot(
            title = track?.title.orEmpty(),
            subtitle = track?.let { "${it.formatLabel} • Lokal" }.orEmpty(),
            isPlaying = state.isPlaying,
            artworkPath = artFile,
            accentColor = accent,
            backgroundColor = dominant,
            lyricLine = state.activeLyric?.text.orEmpty()
        )
    }
    updateMediaWidgets(appContext, snapshot)
}

suspend fun updateMediaWidgets(context: Context, state: MediaWidgetSnapshot) {
    val manager = GlanceAppWidgetManager(context)
    val ids = manager.getGlanceIds(MediaPlayerWidget::class.java)
    ids.forEach { id ->
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs: MutablePreferences ->
            prefs[titleKey] = state.title
            prefs[subtitleKey] = state.subtitle
            prefs[playingKey] = state.isPlaying
            prefs[artworkKey] = state.artworkPath
            prefs[accentKey] = state.accentColor
            prefs[backgroundKey] = state.backgroundColor
            prefs[lyricKey] = state.lyricLine
        }
    }
    MediaPlayerWidget().updateAll(context)
}

internal fun readWidgetSnapshot(prefs: androidx.datastore.preferences.core.Preferences) = MediaWidgetSnapshot(
    title = prefs[titleKey].orEmpty(),
    subtitle = prefs[subtitleKey].orEmpty(),
    isPlaying = prefs[playingKey] ?: false,
    artworkPath = prefs[artworkKey].orEmpty(),
    accentColor = prefs[accentKey] ?: DEFAULT_ACCENT,
    backgroundColor = prefs[backgroundKey] ?: DEFAULT_BACKGROUND,
    lyricLine = prefs[lyricKey].orEmpty()
)

internal fun loadWidgetBitmap(path: String): Bitmap? = if (path.isBlank()) null else runCatching { BitmapFactory.decodeFile(path) }.getOrNull()

private const val DEFAULT_ACCENT = 0xFFE8835C.toInt()
private const val DEFAULT_BACKGROUND = 0xFF161A22.toInt()
