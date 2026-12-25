package com.raf446.zetplayer.data.model

import android.net.Uri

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
    val resolution: String?,
    val folderPath: String,
    val isVideo: Boolean,
    val hasSubtitle: Boolean,
    val subtitleUri: Uri?,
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
            val amount = if (unit == 0) value.toLong().toString() else String.format(java.util.Locale.getDefault(), "%.1f", value)
            return "$amount ${units[unit]} Lokal"
        }
}
