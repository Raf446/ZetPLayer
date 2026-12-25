package com.raf446.zetplayer.data.lyrics

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.raf446.zetplayer.data.model.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val sourceUri: Uri?,
    val embedded: Boolean,
    val isSynced: Boolean = true,
    val sourceLabel: String = "LRC Lokal"
)

class LrcParser(context: Context) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver

    suspend fun loadLyrics(
        audioUri: Uri,
        folderPath: String,
        preferredLrcUri: Uri? = null,
        offsetMs: Long = 0L
    ): ParsedLyrics = withContext(Dispatchers.IO) {
        val lrcUri = preferredLrcUri ?: findMatchingLrc(audioUri, folderPath)
        if (lrcUri != null) {
            val text = runCatching { resolver.openInputStream(lrcUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } }.getOrNull()
            if (text != null) {
                val synced = parse(text, offsetMs)
                if (synced.isNotEmpty()) {
                    return@withContext ParsedLyrics(synced, lrcUri, embedded = false, isSynced = true, sourceLabel = "LRC Lokal")
                }
                val plain = parsePlain(text)
                if (plain.isNotEmpty()) {
                    return@withContext ParsedLyrics(plain, lrcUri, embedded = false, isSynced = false, sourceLabel = "LRC Lokal")
                }
            }
        }
        val embeddedText = runCatching {
            resolver.openInputStream(audioUri)?.use(::extractEmbeddedLyrics)
        }.getOrNull()
        if (embeddedText != null) {
            val synced = parse(embeddedText, offsetMs)
            if (synced.isNotEmpty()) {
                return@withContext ParsedLyrics(synced, null, embedded = true, isSynced = true, sourceLabel = "Lirik Tertanam")
            }
            val plain = parsePlain(embeddedText)
            if (plain.isNotEmpty()) {
                return@withContext ParsedLyrics(plain, null, embedded = true, isSynced = false, sourceLabel = "Lirik Tertanam")
            }
        }
        ParsedLyrics(emptyList(), null, embedded = false, isSynced = true, sourceLabel = "Lirik")
    }

    fun parsePlain(raw: String): List<LyricLine> =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !METADATA_TAG_REGEX.matches(it) }
            .map { LyricLine(-1L, it) }
            .toList()

    fun parse(lrc: String, offsetMs: Long = 0L): List<LyricLine> {
        val timestamp = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        return lrc.lineSequence().flatMap { line ->
            val matches = timestamp.findAll(line).toList()
            if (matches.isEmpty()) return@flatMap emptySequence()
            val lyric = line.substring(matches.last().range.last + 1).trim()
            if (lyric.isEmpty()) return@flatMap emptySequence()
            matches.asSequence().mapNotNull { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val seconds = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val fractionRaw = match.groupValues[3]
                val fractionMs = when (fractionRaw.length) {
                    1 -> fractionRaw.toLongOrNull()?.times(100L)
                    2 -> fractionRaw.toLongOrNull()?.times(10L)
                    3 -> fractionRaw.toLongOrNull()
                    else -> 0L
                } ?: 0L
                val time = (minutes * 60_000L) + (seconds * 1_000L) + fractionMs + offsetMs
                LyricLine(time.coerceAtLeast(0L), lyric)
            }
        }.sortedBy { it.timeMs }.toList()
    }

    private fun findMatchingLrc(audioUri: Uri, folderPath: String): Uri? {
        val displayName = queryDisplayName(audioUri) ?: return null
        val base = displayName.substringBeforeLast('.', displayName)
        val collection = MediaStore.Files.getContentUri("external")
        val projection = if (Build.VERSION.SDK_INT >= 29) {
            arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME)
        } else {
            arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME, MediaStore.Files.FileColumns.DATA)
        }
        val folderSelection = if (Build.VERSION.SDK_INT >= 29) {
            "${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
        } else {
            "${MediaStore.Files.FileColumns.DATA} LIKE ?"
        }
        val folderArgument = if (Build.VERSION.SDK_INT >= 29) {
            folderPath.trimEnd('/') + "/"
        } else {
            folderPath.trimEnd('/') + "/%"
        }
        return try {
            resolver.query(collection, projection, folderSelection, arrayOf(folderArgument), null)?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                if (idColumn < 0 || nameColumn < 0) return@use null
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameColumn) ?: continue
                    if (name.substringAfterLast('.', "").equals("lrc", true) &&
                        name.substringBeforeLast('.', name).equals(base, true)
                    ) return@use Uri.withAppendedPath(collection, cursor.getLong(idColumn).toString())
                }
                null
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun queryDisplayName(uri: Uri): String? = try {
        resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun extractEmbeddedLyrics(input: InputStream): String? {
        val stream = BufferedInputStream(input)
        stream.mark(4)
        val signature = stream.readExact(4)
        if (signature.size < 4) return null
        stream.reset()
        return when {
            signature.copyOfRange(0, 3).toString(StandardCharsets.ISO_8859_1) == "ID3" -> extractId3(stream)
            String(signature, StandardCharsets.ISO_8859_1) == "fLaC" -> extractFlacComments(stream)
            else -> null
        }
    }

    private fun extractId3(input: InputStream): String? {
        val header = input.readExact(10)
        if (header.size != 10 || String(header, 0, 3, StandardCharsets.ISO_8859_1) != "ID3") return null
        val majorVersion = header[3].toInt() and 0xff
        if (majorVersion !in 3..4) return null
        val tagSize = synchsafeInt(header, 6).coerceAtMost(16 * 1024 * 1024)
        val tag = input.readExact(tagSize)
        var offset = 0
        while (offset + 10 <= tag.size) {
            val frameId = String(tag, offset, 4, StandardCharsets.ISO_8859_1)
            if (frameId.all { it == '\u0000' }) break
            val frameSize = if (majorVersion == 4) synchsafeInt(tag, offset + 4) else bigEndianInt(tag, offset + 4)
            if (frameSize <= 0 || offset + 10 + frameSize > tag.size) break
            if (frameId == "USLT" && frameSize > 4) return decodeUslt(tag, offset + 10, frameSize)
            offset += 10 + frameSize
        }
        return null
    }

    private fun decodeUslt(data: ByteArray, start: Int, length: Int): String? {
        val encodingByte = data[start].toInt() and 0xff
        val charset = when (encodingByte) {
            1 -> Charset.forName("UTF-16")
            2 -> Charset.forName("UTF-16BE")
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }
        val descriptionStart = (start + 4).coerceAtMost(start + length)
        val terminator = findTerminator(data, descriptionStart, start + length, encodingByte == 1 || encodingByte == 2)
        val lyricStart = if (terminator >= 0) terminator + if (encodingByte == 1 || encodingByte == 2) 2 else 1 else descriptionStart
        return String(data, lyricStart.coerceAtMost(start + length), (start + length - lyricStart).coerceAtLeast(0), charset)
            .trim('\u0000', '\uFEFF', '\r', '\n', ' ')
            .takeIf(String::isNotBlank)
    }

    private fun findTerminator(data: ByteArray, from: Int, end: Int, utf16: Boolean): Int {
        var i = from
        while (i < end) {
            if (data[i] == 0.toByte() && (!utf16 || (i + 1 < end && data[i + 1] == 0.toByte()))) return i
            i += if (utf16) 2 else 1
        }
        return -1
    }

    private fun extractFlacComments(input: InputStream): String? {
        if (String(input.readExact(4), StandardCharsets.ISO_8859_1) != "fLaC") return null
        while (true) {
            val first = input.read()
            if (first < 0) return null
            val last = (first and 0x80) != 0
            val type = first and 0x7f
            val length = ((input.read() shl 16) or (input.read() shl 8) or input.read()).coerceAtLeast(0)
            if (type == 4 && length <= 8 * 1024 * 1024) {
                val block = input.readExact(length)
                if (block.size != length) return null
                return parseVorbisCommentBlock(block)
            }
            var remaining = length.toLong()
            while (remaining > 0) {
                val skipped = input.skip(remaining)
                if (skipped <= 0) {
                    if (input.read() < 0) return null
                    remaining--
                } else remaining -= skipped
            }
            if (last) return null
        }
    }

    private fun parseVorbisCommentBlock(block: ByteArray): String? {
        val buffer = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN)
        return try {
            val vendorLength = buffer.int
            if (vendorLength < 0 || vendorLength > buffer.remaining()) return null
            buffer.position(buffer.position() + vendorLength)
            val count = buffer.int
            if (count < 0 || count > 100_000) return null
            repeat(count) {
                val length = buffer.int
                if (length < 0 || length > buffer.remaining()) return null
                val entry = ByteArray(length).also(buffer::get).toString(StandardCharsets.UTF_8)
                if (entry.substringBefore('=').equals("LYRICS", ignoreCase = true)) {
                    return entry.substringAfter('=', "").takeIf(String::isNotBlank)
                }
            }
            null
        } catch (_: java.nio.BufferUnderflowException) {
            null
        }
    }

    private fun synchsafeInt(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0x7f) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7f) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7f) shl 7) or
            (bytes[offset + 3].toInt() and 0x7f)
    }

    private fun bigEndianInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xff) shl 24) or ((bytes[offset + 1].toInt() and 0xff) shl 16) or
            ((bytes[offset + 2].toInt() and 0xff) shl 8) or (bytes[offset + 3].toInt() and 0xff)

    private fun InputStream.readExact(count: Int): ByteArray {
        val result = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = read(result, offset, count - offset)
            if (read < 0) return result.copyOf(offset)
            offset += read
        }
        return result
    }

    private companion object {
        val METADATA_TAG_REGEX = Regex("^\\[[a-zA-Z]+:.*]$")
    }
}
