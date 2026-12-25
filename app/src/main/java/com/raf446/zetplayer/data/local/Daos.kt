package com.raf446.zetplayer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAtEpochMs DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaUri = :mediaUri)")
    fun observeIsFavorite(mediaUri: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaUri = :mediaUri")
    suspend fun remove(mediaUri: String)
}

data class PlaylistWithTracks(
    @androidx.room.Embedded val playlist: PlaylistEntity,
    @Relation(parentColumn = "playlistId", entityColumn = "playlistId")
    val tracks: List<PlaylistTrackCrossRef>
)

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY updatedAtEpochMs DESC")
    fun observePlaylists(): Flow<List<PlaylistWithTracks>>

    @Insert
    suspend fun create(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAtEpochMs = :updatedAt WHERE playlistId = :playlistId")
    suspend fun rename(playlistId: Long, name: String, updatedAt: Long)

    @Query("DELETE FROM playlists WHERE playlistId = :playlistId")
    suspend fun delete(playlistId: Long)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    fun observeTracks(playlistId: Long): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTrack(track: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND mediaUri = :mediaUri")
    suspend fun removeTrack(playlistId: Long, mediaUri: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearTracks(playlistId: Long)

    @Query("UPDATE playlists SET updatedAtEpochMs = :updatedAt WHERE playlistId = :playlistId")
    suspend fun touch(playlistId: Long, updatedAt: Long)
}

@Dao
interface VideoProgressDao {
    @Query("SELECT * FROM video_progress WHERE mediaUri = :mediaUri LIMIT 1")
    fun observe(mediaUri: String): Flow<VideoProgressEntity?>

    @Query("SELECT * FROM video_progress WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun get(mediaUri: String): VideoProgressEntity?

    @Query("SELECT * FROM video_progress ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<VideoProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(progress: VideoProgressEntity)

    @Query("DELETE FROM video_progress WHERE mediaUri = :mediaUri")
    suspend fun remove(mediaUri: String)
}

@Dao
interface LyricPreferenceDao {
    @Query("SELECT * FROM lyric_preferences WHERE mediaUri = :mediaUri LIMIT 1")
    fun observe(mediaUri: String): Flow<LyricPreferenceEntity?>

    @Query("SELECT * FROM lyric_preferences WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun get(mediaUri: String): LyricPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(preference: LyricPreferenceEntity)

    @Query("DELETE FROM lyric_preferences WHERE mediaUri = :mediaUri")
    suspend fun remove(mediaUri: String)
}
