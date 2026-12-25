package com.raf446.zetplayer.data.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.text.format.Formatter
import com.raf446.zetplayer.data.model.FolderGroup
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.model.MediaItemLocal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class LocalMediaScanner(context: Context) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver

    suspend fun scan(): LocalMediaIndex = withContext(Dispatchers.IO) {
        val subtitles = querySidecars(setOf("srt", "ass", "ssa"))
            .associateBy { it.folder to it.baseName }
        val audio = queryAudio()
        val videos = queryVideos(subtitles)
        val items = (audio + videos).sortedBy { it.title.lowercase(Locale.ROOT) }
        val folders = items.groupBy { it.folderPath }.map { (path, files) ->
            FolderGroup(
                name = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
                    .ifBlank { "Penyimpanan utama" },
                path = path,
                fileCount = files.size,
                totalSize = files.sumOf { it.size }
            )
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
        LocalMediaIndex(items, folders, items.sumOf { it.size })
    }

    fun formatLocalStorage(bytes: Long): String = "${Formatter.formatShortFileSize(appContext, bytes)} Lokal"

    private fun queryAudio(): List<MediaItemLocal> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATA
        )
        if (Build.VERSION.SDK_INT >= 29) projection += MediaStore.Audio.Media.RELATIVE_PATH
        if (Build.VERSION.SDK_INT >= 30) projection += MediaStore.Audio.Media.BITRATE
        if (Build.VERSION.SDK_INT >= 36) projection += MediaStore.Audio.Media.SAMPLERATE
        if (Build.VERSION.SDK_INT >= 36) projection += MediaStore.Audio.Media.BITS_PER_SAMPLE
        return safeQuery(collection, projection.toTypedArray()).use { cursor ->
            if (cursor == null) return@use emptyList()
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.long(MediaStore.Audio.Media._ID) ?: continue
                    val uri = ContentUris.withAppendedId(collection, id)
                    val mime = cursor.string(MediaStore.Audio.Media.MIME_TYPE)
                    val title = cursor.string(MediaStore.Audio.Media.TITLE)
                        ?: cursor.string(MediaStore.Audio.Media.DISPLAY_NAME)?.substringBeforeLast('.')
                        ?: "Audio $id"
                    add(MediaItemLocal(
                        id = id, uri = uri, title = title,
                        artist = cursor.string(MediaStore.Audio.Media.ARTIST).notUnknown(),
                        album = cursor.string(MediaStore.Audio.Media.ALBUM).notUnknown(),
                        duration = cursor.long(MediaStore.Audio.Media.DURATION) ?: 0L,
                        size = cursor.long(MediaStore.Audio.Media.SIZE) ?: 0L,
                        mimeType = mime, formatLabel = formatLabel(mime, cursor.string(MediaStore.Audio.Media.DISPLAY_NAME)),
                        bitrate = cursor.int(MediaStore.Audio.Media.BITRATE),
                        sampleRate = if (Build.VERSION.SDK_INT >= 36) cursor.int(MediaStore.Audio.Media.SAMPLERATE) else null,
                        resolution = null,
                        folderPath = folderPath(cursor), isVideo = false,
                        hasSubtitle = false, subtitleUri = null,
                        bitsPerSample = if (Build.VERSION.SDK_INT >= 36) cursor.int(MediaStore.Audio.Media.BITS_PER_SAMPLE) else null
                    ))
                }
            }
        }
    }

    private fun queryVideos(subtitles: Map<Pair<String, String>, Sidecar>): List<MediaItemLocal> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )
        if (Build.VERSION.SDK_INT >= 29) projection += MediaStore.Video.Media.RELATIVE_PATH
        if (Build.VERSION.SDK_INT >= 30) projection += MediaStore.Video.Media.BITRATE
        return safeQuery(collection, projection.toTypedArray()).use { cursor ->
            if (cursor == null) return@use emptyList()
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.long(MediaStore.Video.Media._ID) ?: continue
                    val uri = ContentUris.withAppendedId(collection, id)
                    val displayName = cursor.string(MediaStore.Video.Media.DISPLAY_NAME)
                    val folder = folderPath(cursor)
                    val sidecar = subtitles[folder to baseName(displayName.orEmpty())]
                    val width = cursor.int(MediaStore.Video.Media.WIDTH)
                    val height = cursor.int(MediaStore.Video.Media.HEIGHT)
                    add(MediaItemLocal(
                        id = id, uri = uri,
                        title = cursor.string(MediaStore.Video.Media.TITLE)
                            ?: displayName?.substringBeforeLast('.') ?: "Video $id",
                        artist = null, album = null,
                        duration = cursor.long(MediaStore.Video.Media.DURATION) ?: 0L,
                        size = cursor.long(MediaStore.Video.Media.SIZE) ?: 0L,
                        mimeType = cursor.string(MediaStore.Video.Media.MIME_TYPE),
                        formatLabel = formatLabel(cursor.string(MediaStore.Video.Media.MIME_TYPE), displayName),
                        bitrate = cursor.int(MediaStore.Video.Media.BITRATE), sampleRate = null,
                        resolution = if (width != null && height != null && width > 0 && height > 0) "${width}×$height" else null,
                        folderPath = folder, isVideo = true,
                        hasSubtitle = sidecar != null, subtitleUri = sidecar?.uri
                    ))
                }
            }
        }
    }

    private fun querySidecars(extensions: Set<String>): List<Sidecar> {
        val collection = MediaStore.Files.getContentUri("external")
        val projection = mutableListOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA
        )
        if (Build.VERSION.SDK_INT >= 29) projection += MediaStore.Files.FileColumns.RELATIVE_PATH
        return safeQuery(collection, projection.toTypedArray()).use { cursor ->
            if (cursor == null) return@use emptyList()
            buildList {
                while (cursor.moveToNext()) {
                    val name = cursor.string(MediaStore.Files.FileColumns.DISPLAY_NAME) ?: continue
                    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    if (ext !in extensions) continue
                    val id = cursor.long(MediaStore.Files.FileColumns._ID) ?: continue
                    add(Sidecar(folderPath(cursor), baseName(name), ContentUris.withAppendedId(collection, id)))
                }
            }
        }
    }

    private fun safeQuery(uri: Uri, projection: Array<String>): Cursor? = try {
        resolver.query(uri, projection, null, null, null)
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun folderPath(cursor: Cursor): String {
        val relative = cursor.string(MediaStore.MediaColumns.RELATIVE_PATH)
        if (!relative.isNullOrBlank()) return relative.trimEnd('/')
        val data = cursor.string(MediaStore.MediaColumns.DATA)
        return data?.substringBeforeLast('/', "")?.ifBlank { "Penyimpanan utama" } ?: "Penyimpanan utama"
    }

    private fun formatLabel(mimeType: String?, displayName: String?): String {
        val extension = displayName?.substringAfterLast('.', "")?.uppercase(Locale.ROOT).orEmpty()
        if (extension.isNotBlank()) return extension
        return when (mimeType?.lowercase(Locale.ROOT)) {
            "audio/mpeg" -> "MP3"
            "audio/flac", "audio/x-flac" -> "FLAC"
            "video/x-matroska" -> "MKV"
            else -> mimeType?.substringAfter('/')?.uppercase(Locale.ROOT) ?: "MEDIA"
        }
    }

    private fun baseName(name: String): String = name.substringBeforeLast('.', name).lowercase(Locale.ROOT)
    private fun String?.notUnknown(): String? = this?.takeUnless { it.isBlank() || it.equals("<unknown>", true) }

    private data class Sidecar(val folder: String, val baseName: String, val uri: Uri)

    private fun Cursor.string(column: String): String? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }
    private fun Cursor.long(column: String): Long? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getLong(it) }
    private fun Cursor.int(column: String): Int? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getInt(it) }
}
