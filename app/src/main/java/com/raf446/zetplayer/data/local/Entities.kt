package com.raf446.zetplayer.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val mediaUri: String,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val playlistId: Long = 0,
    val name: String,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "mediaUri"],
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["playlistId"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("playlistId"), Index("mediaUri")]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val mediaUri: String,
    val position: Int,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "lyric_preferences")
data class LyricPreferenceEntity(
    @PrimaryKey val mediaUri: String,
    val lrcUri: String?,
    val offsetMs: Long = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_lyrics")
data class CachedLyricEntity(
    @PrimaryKey val mediaUri: String,
    val rawLyrics: String,
    val isSynced: Boolean,
    val source: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
