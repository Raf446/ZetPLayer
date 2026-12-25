package com.raf446.zetplayer.data.model

import android.net.Uri
import java.util.Locale

data class MediaItemLocal(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String?,
    val album: String?,
    val duration: Long,
    val size: Long,
    val mimeType: String?,
    val formatLabel: String,
    val bitrate: Int?,
    val sampleRate: Int?,
    val folderPath: String,
    val bitsPerSample: Int? = null
)

data class FolderGroup(
    val name: String,
    val path: String,
    val fileCount: Int,
    val totalSize: Long
)

data class LocalMediaIndex(
    val items: List<MediaItemLocal>,
    val folders: List<FolderGroup>,
    val totalSize: Long
) {
    val formattedTotalSize: String
        get() {
            val units = listOf("B", "KB", "MB", "GB", "TB")
            var value = totalSize.coerceAtLeast(0).toDouble()
            var unit = 0
            while (value >= 1_000 && unit < units.lastIndex) {
                value /= 1_000
                unit++
            }
            val amount = if (unit == 0) value.toLong().toString() else String.format(Locale.getDefault(), "%.1f", value)
            return "$amount ${units[unit]} Lokal"
        }
}
