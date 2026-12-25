package com.raf446.zetplayer.data.repository

import android.net.Uri
import com.raf446.zetplayer.data.local.FavoriteDao
import com.raf446.zetplayer.data.local.FavoriteEntity
import com.raf446.zetplayer.data.local.LyricPreferenceDao
import com.raf446.zetplayer.data.local.LyricPreferenceEntity
import com.raf446.zetplayer.data.local.PlaylistDao
import com.raf446.zetplayer.data.local.PlaylistEntity
import com.raf446.zetplayer.data.local.PlaylistTrackCrossRef
import com.raf446.zetplayer.data.local.PlaylistWithTracks
import com.raf446.zetplayer.data.local.VideoProgressDao
import com.raf446.zetplayer.data.local.VideoProgressEntity
import com.raf446.zetplayer.data.lyrics.LrcParser
import com.raf446.zetplayer.data.lyrics.ParsedLyrics
import com.raf446.zetplayer.data.model.LocalMediaIndex
import com.raf446.zetplayer.data.scanner.LocalMediaScanner
import kotlinx.coroutines.flow.Flow

/** Local-only facade combining MediaStore discovery, offline lyrics and Room persistence. */
class MediaRepository(
    private val scanner: LocalMediaScanner,
    private val lrcParser: LrcParser,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val videoProgressDao: VideoProgressDao,
    private val lyricPreferenceDao: LyricPreferenceDao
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

    fun observeVideoProgress(uri: Uri): Flow<VideoProgressEntity?> = videoProgressDao.observe(uri.toString())
    suspend fun getVideoProgress(uri: Uri): VideoProgressEntity? = videoProgressDao.get(uri.toString())
    fun observeAllVideoProgress(): Flow<List<VideoProgressEntity>> = videoProgressDao.observeAll()

    suspend fun saveVideoProgress(uri: Uri, positionMs: Long, durationMs: Long) {
        videoProgressDao.save(
            VideoProgressEntity(
                mediaUri = uri.toString(),
                positionMs = positionMs.coerceAtLeast(0),
                durationMs = durationMs.coerceAtLeast(0)
            )
        )
    }

    suspend fun clearVideoProgress(uri: Uri) = videoProgressDao.remove(uri.toString())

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

    suspend fun loadLyrics(trackUri: Uri, folderPath: String): ParsedLyrics {
        val preference = lyricPreferenceDao.get(trackUri.toString())
        return lrcParser.loadLyrics(
            audioUri = trackUri,
            folderPath = folderPath,
            preferredLrcUri = preference?.lrcUri?.let { Uri.parse(it) },
            offsetMs = preference?.offsetMs ?: 0L
        )
    }

    suspend fun resetLyricPreference(trackUri: Uri) = lyricPreferenceDao.remove(trackUri.toString())
}
