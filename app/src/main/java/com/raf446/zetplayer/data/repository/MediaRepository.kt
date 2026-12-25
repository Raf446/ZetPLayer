package com.raf446.zetplayer.data.repository

import android.net.Uri
import com.raf446.zetplayer.data.local.CachedLyricDao
import com.raf446.zetplayer.data.local.CachedLyricEntity
import com.raf446.zetplayer.data.local.FavoriteDao
import com.raf446.zetplayer.data.local.FavoriteEntity
import com.raf446.zetplayer.data.local.LyricPreferenceDao
import com.raf446.zetplayer.data.local.LyricPreferenceEntity
import com.raf446.zetplayer.data.local.PlaylistDao
import com.raf446.zetplayer.data.local.PlaylistEntity
import com.raf446.zetplayer.data.local.PlaylistTrackCrossRef
import com.raf446.zetplayer.data.local.PlaylistWithTracks
import com.raf446.zetplayer.data.lyrics.LrcParser
import com.raf446.zetplayer.data.lyrics.OnlineLyricsFetcher
import com.raf446.zetplayer.data.lyrics.ParsedLyrics
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.scanner.LocalMediaScanner
import kotlinx.coroutines.flow.Flow

/** Facade combining MediaStore audio discovery, local/online synced lyrics, and Room persistence. */
class MediaRepository(
    private val scanner: LocalMediaScanner,
    private val lrcParser: LrcParser,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val lyricPreferenceDao: LyricPreferenceDao,
    private val cachedLyricDao: CachedLyricDao,
    private val onlineLyricsFetcher: OnlineLyricsFetcher = OnlineLyricsFetcher()
) {
    suspend fun scanLocalMedia(): LocalMediaIndex = scanner.scan()

    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoriteDao.observeAll()
    fun observeIsFavorite(uri: Uri): Flow<Boolean> = favoriteDao.observeIsFavorite(uri.toString())
    suspend fun addFavorite(uri: Uri) = favoriteDao.add(FavoriteEntity(uri.toString()))
    suspend fun removeFavorite(uri: Uri) = favoriteDao.remove(uri.toString())

    fun observePlaylists(): Flow<List<PlaylistWithTracks>> = playlistDao.observePlaylists()
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackCrossRef>> =
        playlistDao.observeTracks(playlistId)

    suspend fun createPlaylist(name: String): Long {
        require(name.isNotBlank()) { "Nama playlist tidak boleh kosong" }
        return playlistDao.create(PlaylistEntity(name = name.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String) {
        require(name.isNotBlank()) { "Nama playlist tidak boleh kosong" }
        playlistDao.rename(playlistId, name.trim(), System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.delete(playlistId)

    suspend fun addTrackToPlaylist(playlistId: Long, uri: Uri) {
        playlistDao.putTrack(PlaylistTrackCrossRef(playlistId, uri.toString(), playlistDao.nextPosition(playlistId)))
        playlistDao.touch(playlistId, System.currentTimeMillis())
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, uri: Uri) {
        playlistDao.removeTrack(playlistId, uri.toString())
        playlistDao.touch(playlistId, System.currentTimeMillis())
    }

    fun observeLyricPreference(uri: Uri): Flow<LyricPreferenceEntity?> = lyricPreferenceDao.observe(uri.toString())
    suspend fun getLyricPreference(uri: Uri): LyricPreferenceEntity? = lyricPreferenceDao.get(uri.toString())

    suspend fun saveLyricPreference(trackUri: Uri, lrcUri: Uri?, offsetMs: Long) {
        lyricPreferenceDao.save(
            LyricPreferenceEntity(
                mediaUri = trackUri.toString(),
                lrcUri = lrcUri?.toString(),
                offsetMs = offsetMs
            )
        )
    }

    suspend fun loadLyrics(
        trackUri: Uri,
        folderPath: String,
        title: String = "",
        artist: String? = null
    ): ParsedLyrics {
        val preference = lyricPreferenceDao.get(trackUri.toString())
        val offsetMs = preference?.offsetMs ?: 0L

        // 1. User-selected or sidecar/embedded local LRC
        val local = lrcParser.loadLyrics(
            audioUri = trackUri,
            folderPath = folderPath,
            preferredLrcUri = preference?.lrcUri?.let { Uri.parse(it) },
            offsetMs = offsetMs
        )
        if (local.lines.isNotEmpty()) return local

        // 2. Cached online lyrics in Room (instant & offline)
        val cached = cachedLyricDao.get(trackUri.toString())
        if (cached != null) {
            return parseCachedOrOnline(cached.rawLyrics, cached.isSynced, cached.source, offsetMs)
        }

        // 3. Online fetch (NetEase primary -> Kugou / lyrics.ovh fallback)
        if (title.isNotBlank()) {
            val online = onlineLyricsFetcher.fetchLyrics(title, artist)
            if (online != null) {
                cachedLyricDao.save(
                    CachedLyricEntity(
                        mediaUri = trackUri.toString(),
                        rawLyrics = online.rawLyrics,
                        isSynced = online.isSynced,
                        source = online.source
                    )
                )
                return parseCachedOrOnline(online.rawLyrics, online.isSynced, online.source, offsetMs)
            }
        }

        return local
    }

    suspend fun searchOnlineLyrics(
        trackUri: Uri,
        title: String,
        artist: String?,
        offsetMs: Long
    ): ParsedLyrics {
        val online = onlineLyricsFetcher.fetchLyrics(title, artist)
            ?: return ParsedLyrics(emptyList(), null, embedded = false, isSynced = true, sourceLabel = "Online")
        cachedLyricDao.save(
            CachedLyricEntity(
                mediaUri = trackUri.toString(),
                rawLyrics = online.rawLyrics,
                isSynced = online.isSynced,
                source = online.source
            )
        )
        // Clear any custom local LRC override so the newly fetched lyrics stay active
        val existingPref = lyricPreferenceDao.get(trackUri.toString())
        if (existingPref?.lrcUri != null) {
            saveLyricPreference(trackUri, null, offsetMs)
        }
        return parseCachedOrOnline(online.rawLyrics, online.isSynced, online.source, offsetMs)
    }

    private fun parseCachedOrOnline(
        rawLyrics: String,
        isSynced: Boolean,
        source: String,
        offsetMs: Long
    ): ParsedLyrics {
        if (isSynced) {
            val syncedLines = lrcParser.parse(rawLyrics, offsetMs)
            if (syncedLines.isNotEmpty()) {
                return ParsedLyrics(
                    lines = syncedLines,
                    sourceUri = null,
                    embedded = false,
                    isSynced = true,
                    sourceLabel = source
                )
            }
        }
        val plainLines = lrcParser.parsePlain(rawLyrics)
        return ParsedLyrics(
            lines = plainLines,
            sourceUri = null,
            embedded = false,
            isSynced = false,
            sourceLabel = source
        )
    }
}
