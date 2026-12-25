package com.raf446.zetplayer.data.lyrics

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class OnlineLyricResult(
    val rawLyrics: String,
    val isSynced: Boolean,
    val source: String
)

class OnlineLyricsFetcher {

    suspend fun fetchLyrics(title: String, artist: String?): OnlineLyricResult? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanMetadataText(title)
        val cleanArtist = artist?.let(::cleanMetadataText)?.takeIf { it.isNotBlank() }
        if (cleanTitle.isBlank()) return@withContext null

        val query = listOfNotNull(cleanTitle, cleanArtist).joinToString(" ").trim()

        // 1. Primary source: NetEase Cloud Music (search API + lyric API)
        val netEaseResult = fetchFromNetEase(query, cleanTitle, cleanArtist)
        if (netEaseResult != null && netEaseResult.isSynced) {
            return@withContext netEaseResult
        }

        // 2. Fallback 1: Kugou Lyrics API (synced LRC or plain)
        val kugouResult = fetchFromKugou(query)
        if (kugouResult != null && kugouResult.isSynced) {
            return@withContext kugouResult
        }

        // Return plain lyrics from NetEase or Kugou if either succeeded without timestamps
        if (netEaseResult != null) return@withContext netEaseResult
        if (kugouResult != null) return@withContext kugouResult

        // 3. Fallback 2: lyrics.ovh (plain lyrics)
        val fallbackArtist = cleanArtist ?: extractArtistFromTitle(title)
        val fallbackTitle = if (cleanArtist == null && title.contains("-")) {
            cleanMetadataText(title.substringAfter("-"))
        } else {
            cleanTitle
        }
        if (!fallbackArtist.isNullOrBlank() && fallbackTitle.isNotBlank()) {
            fetchFromLyricsOvh(fallbackArtist, fallbackTitle)?.let { return@withContext it }
        }

        null
    }

    private fun fetchFromNetEase(query: String, targetTitle: String, targetArtist: String?): OnlineLyricResult? {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = "https://music.163.com/api/cloudsearch/pc"
        val postBody = "s=$encodedQuery&type=1&offset=0&total=true&limit=6"
        val headers = mapOf(
            "Referer" to "https://music.163.com/",
            "Origin" to "https://music.163.com",
            "Cookie" to "os=pc; appver=2.9.7",
            "Content-Type" to "application/x-www-form-urlencoded",
            "User-Agent" to USER_AGENT
        )
        val searchResponse = httpPost(searchUrl, postBody, headers)
            ?: httpGet("https://music.163.com/api/search/get?s=$encodedQuery&type=1&offset=0&total=true&limit=6", headers)
            ?: return null

        val candidateIds = runCatching {
            val songs = JSONObject(searchResponse)
                .optJSONObject("result")
                ?.optJSONArray("songs") ?: return@runCatching emptyList<Long>()
            val scored = mutableListOf<Pair<Int, Long>>()
            for (i in 0 until songs.length()) {
                val song = songs.optJSONObject(i) ?: continue
                val id = song.optLong("id", -1L)
                if (id <= 0L) continue
                val name = song.optString("name", "").lowercase(Locale.ROOT)
                val artistsArray = song.optJSONArray("ar") ?: song.optJSONArray("artists")
                val artistNames = buildString {
                    if (artistsArray != null) {
                        for (j in 0 until artistsArray.length()) {
                            append(artistsArray.optJSONObject(j)?.optString("name").orEmpty()).append(' ')
                        }
                    }
                }.lowercase(Locale.ROOT)
                var score = (songs.length() - i)
                if (name.contains(targetTitle.lowercase(Locale.ROOT))) score += 10
                if (!targetArtist.isNullOrBlank() && artistNames.contains(targetArtist.lowercase(Locale.ROOT))) score += 10
                scored += score to id
            }
            scored.sortedByDescending { it.first }.take(3).map { it.second }
        }.getOrDefault(emptyList())

        var plainFallback: OnlineLyricResult? = null
        for (songId in candidateIds) {
            val lyricUrl = "https://music.163.com/api/song/lyric?id=$songId&lv=1&kv=1&tv=-1"
            val lyricResponse = httpGet(lyricUrl, headers) ?: continue
            val lrcText = runCatching {
                JSONObject(lyricResponse)
                    .optJSONObject("lrc")
                    ?.optString("lyric")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull() ?: continue

            val hasSyncedLines = TIMESTAMP_REGEX.containsMatchIn(lrcText)
            if (hasSyncedLines) {
                return OnlineLyricResult(rawLyrics = lrcText, isSynced = true, source = "NetEase")
            } else if (plainFallback == null) {
                plainFallback = OnlineLyricResult(rawLyrics = lrcText, isSynced = false, source = "NetEase")
            }
        }
        return plainFallback
    }

    private fun fetchFromKugou(query: String): OnlineLyricResult? {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = "https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&keyword=$encodedQuery"
        val headers = mapOf("User-Agent" to USER_AGENT)
        val searchResponse = httpGet(searchUrl, headers) ?: return null

        val candidate = runCatching {
            val candidates = JSONObject(searchResponse).optJSONArray("candidates") ?: return@runCatching null
            if (candidates.length() == 0) return@runCatching null
            val first = candidates.optJSONObject(0) ?: return@runCatching null
            val id = first.optString("id")
            val accessKey = first.optString("accesskey")
            if (id.isNotBlank() && accessKey.isNotBlank()) id to accessKey else null
        }.getOrNull() ?: return null

        val downloadUrl = "https://lyrics.kugou.com/download?ver=1&client=pc&id=${URLEncoder.encode(candidate.first, "UTF-8")}&accesskey=${URLEncoder.encode(candidate.second, "UTF-8")}&fmt=lrc&charset=utf8"
        val downloadResponse = httpGet(downloadUrl, headers) ?: return null

        val decoded = runCatching {
            val contentBase64 = JSONObject(downloadResponse).optString("content")
            if (contentBase64.isBlank()) return@runCatching null
            String(Base64.decode(contentBase64, Base64.DEFAULT), Charsets.UTF_8)
                .trim()
                .takeIf { it.isNotBlank() }
        }.getOrNull() ?: return null

        val isSynced = TIMESTAMP_REGEX.containsMatchIn(decoded)
        return OnlineLyricResult(rawLyrics = decoded, isSynced = isSynced, source = "Kugou")
    }

    private fun fetchFromLyricsOvh(artist: String, title: String): OnlineLyricResult? {
        val encodedArtist = URLEncoder.encode(artist, "UTF-8").replace("+", "%20")
        val encodedTitle = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
        val url = "https://api.lyrics.ovh/v1/$encodedArtist/$encodedTitle"
        val response = httpGet(url, mapOf("User-Agent" to USER_AGENT)) ?: return null

        val lyrics = runCatching {
            JSONObject(response).optString("lyrics").trim().takeIf { it.isNotBlank() }
        }.getOrNull() ?: return null

        return OnlineLyricResult(rawLyrics = lyrics, isSynced = false, source = "lyrics.ovh")
    }

    private fun httpPost(url: String, body: String, headers: Map<String, String>): String? {
        var connection: HttpURLConnection? = null
        return try {
            val payload = body.toByteArray(Charsets.UTF_8)
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                instanceFollowRedirects = true
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }
            connection.outputStream.use { it.write(payload) }
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun httpGet(url: String, headers: Map<String, String>): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractArtistFromTitle(rawTitle: String): String? {
        if (!rawTitle.contains("-")) return null
        return cleanMetadataText(rawTitle.substringBefore("-")).takeIf { it.isNotBlank() }
    }

    private fun cleanMetadataText(raw: String): String =
        raw.replace(Regex("(?i)\\.(mp3|flac|m4a|wav|ogg|aac|opus)$"), "")
            .replace(Regex("^\\d{1,3}[\\s._-]+"), "")
            .replace(Regex("(?i)\\((official|lyric|audio|video|remaster|feat\\.?|ft\\.?)[^)]*\\)"), " ")
            .replace(Regex("(?i)\\[(official|lyric|audio|video|remaster|hd|hq|4k)[^]]*]"), " ")
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

    private companion object {
        const val TIMEOUT_MS = 7_000
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
        val TIMESTAMP_REGEX = Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]")
    }
}
