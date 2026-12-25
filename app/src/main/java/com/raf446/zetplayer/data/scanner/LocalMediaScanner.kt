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
        val items = queryAudio().sortedBy { it.title.lowercase(Locale.ROOT) }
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
        if (Build.VERSION.SDK_INT >= 36) {
            projection += MediaStore.Audio.Media.SAMPLERATE
            projection += MediaStore.Audio.Media.BITS_PER_SAMPLE
        }
        return safeQuery(collection, projection.toTypedArray()).use { cursor ->
            if (cursor == null) return@use emptyList()
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.long(MediaStore.Audio.Media._ID) ?: continue
                    val uri = ContentUris.withAppendedId(collection, id)
                    val mime = cursor.string(MediaStore.Audio.Media.MIME_TYPE)
                    val displayName = cursor.string(MediaStore.Audio.Media.DISPLAY_NAME)
                    val title = cursor.string(MediaStore.Audio.Media.TITLE)?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                        ?: "Audio $id"
                    add(
                        MediaItemLocal(
                            id = id,
                            uri = uri,
                            title = title,
                            artist = cursor.string(MediaStore.Audio.Media.ARTIST).notUnknown(),
                            album = cursor.string(MediaStore.Audio.Media.ALBUM).notUnknown(),
                            duration = cursor.long(MediaStore.Audio.Media.DURATION) ?: 0L,
                            size = cursor.long(MediaStore.Audio.Media.SIZE) ?: 0L,
                            mimeType = mime,
                            formatLabel = formatLabel(mime, displayName),
                            bitrate = if (Build.VERSION.SDK_INT >= 30) cursor.int(MediaStore.Audio.Media.BITRATE) else null,
                            sampleRate = if (Build.VERSION.SDK_INT >= 36) cursor.int(MediaStore.Audio.Media.SAMPLERATE) else null,
                            folderPath = folderPath(cursor),
                            bitsPerSample = if (Build.VERSION.SDK_INT >= 36) cursor.int(MediaStore.Audio.Media.BITS_PER_SAMPLE) else null
                        )
                    )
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
        if (Build.VERSION.SDK_INT >= 29) {
            val relative = cursor.string(MediaStore.MediaColumns.RELATIVE_PATH)
            if (!relative.isNullOrBlank()) return relative.trimEnd('/')
        }
        val data = cursor.string(MediaStore.MediaColumns.DATA)
        return data?.substringBeforeLast('/', "")?.ifBlank { "Penyimpanan utama" } ?: "Penyimpanan utama"
    }

    private fun formatLabel(mimeType: String?, displayName: String?): String {
        val extension = displayName?.substringAfterLast('.', "")?.uppercase(Locale.ROOT).orEmpty()
        if (extension.isNotBlank()) return extension
        return when (mimeType?.lowercase(Locale.ROOT)) {
            "audio/mpeg" -> "MP3"
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/mp4", "audio/aac" -> "AAC"
            "audio/wav", "audio/x-wav" -> "WAV"
            "audio/ogg" -> "OGG"
            else -> mimeType?.substringAfter('/')?.uppercase(Locale.ROOT) ?: "AUDIO"
        }
    }

    private fun String?.notUnknown(): String? = this?.takeUnless { it.isBlank() || it.equals("<unknown>", true) }

    private fun Cursor.string(column: String): String? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }
    private fun Cursor.long(column: String): Long? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getLong(it) }
    private fun Cursor.int(column: String): Int? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getInt(it) }
}
