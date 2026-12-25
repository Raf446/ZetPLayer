package com.raf446.zetplayer.`data`.local

import androidx.collection.LongSparseArray
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndex
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.room.util.recursiveFetchLongSparseArray
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class PlaylistDao_Impl(
  __db: RoomDatabase,
) : PlaylistDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfPlaylistEntity: EntityInsertAdapter<PlaylistEntity>

  private val __insertAdapterOfPlaylistTrackCrossRef: EntityInsertAdapter<PlaylistTrackCrossRef>
  init {
    this.__db = __db
    this.__insertAdapterOfPlaylistEntity = object : EntityInsertAdapter<PlaylistEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `playlists` (`playlistId`,`name`,`createdAtEpochMs`,`updatedAtEpochMs`) VALUES (nullif(?, 0),?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PlaylistEntity) {
        statement.bindLong(1, entity.playlistId)
        statement.bindText(2, entity.name)
        statement.bindLong(3, entity.createdAtEpochMs)
        statement.bindLong(4, entity.updatedAtEpochMs)
      }
    }
    this.__insertAdapterOfPlaylistTrackCrossRef = object : EntityInsertAdapter<PlaylistTrackCrossRef>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `playlist_tracks` (`playlistId`,`mediaUri`,`position`,`addedAtEpochMs`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PlaylistTrackCrossRef) {
        statement.bindLong(1, entity.playlistId)
        statement.bindText(2, entity.mediaUri)
        statement.bindLong(3, entity.position.toLong())
        statement.bindLong(4, entity.addedAtEpochMs)
      }
    }
  }

  public override suspend fun create(playlist: PlaylistEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfPlaylistEntity.insertAndReturnId(_connection, playlist)
    _result
  }

  public override suspend fun putTrack(track: PlaylistTrackCrossRef): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPlaylistTrackCrossRef.insert(_connection, track)
  }

  public override fun observePlaylists(): Flow<List<PlaylistWithTracks>> {
    val _sql: String = "SELECT * FROM playlists ORDER BY updatedAtEpochMs DESC"
    return createFlow(__db, true, arrayOf("playlist_tracks", "playlists")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfPlaylistId: Int = getColumnIndexOrThrow(_stmt, "playlistId")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfCreatedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "createdAtEpochMs")
        val _columnIndexOfUpdatedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMs")
        val _collectionTracks: LongSparseArray<MutableList<PlaylistTrackCrossRef>> = LongSparseArray<MutableList<PlaylistTrackCrossRef>>()
        while (_stmt.step()) {
          val _tmpKey: Long
          _tmpKey = _stmt.getLong(_columnIndexOfPlaylistId)
          if (!_collectionTracks.containsKey(_tmpKey)) {
            _collectionTracks.put(_tmpKey, mutableListOf())
          }
        }
        _stmt.reset()
        __fetchRelationshipplaylistTracksAscomRaf446ZetplayerDataLocalPlaylistTrackCrossRef(_connection, _collectionTracks)
        val _result: MutableList<PlaylistWithTracks> = mutableListOf()
        while (_stmt.step()) {
          val _item: PlaylistWithTracks
          val _tmpPlaylist: PlaylistEntity
          val _tmpPlaylistId: Long
          _tmpPlaylistId = _stmt.getLong(_columnIndexOfPlaylistId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpCreatedAtEpochMs: Long
          _tmpCreatedAtEpochMs = _stmt.getLong(_columnIndexOfCreatedAtEpochMs)
          val _tmpUpdatedAtEpochMs: Long
          _tmpUpdatedAtEpochMs = _stmt.getLong(_columnIndexOfUpdatedAtEpochMs)
          _tmpPlaylist = PlaylistEntity(_tmpPlaylistId,_tmpName,_tmpCreatedAtEpochMs,_tmpUpdatedAtEpochMs)
          val _tmpTracksCollection: MutableList<PlaylistTrackCrossRef>
          val _tmpKey_1: Long
          _tmpKey_1 = _stmt.getLong(_columnIndexOfPlaylistId)
          _tmpTracksCollection = checkNotNull(_collectionTracks.get(_tmpKey_1))
          _item = PlaylistWithTracks(_tmpPlaylist,_tmpTracksCollection)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeTracks(playlistId: Long): Flow<List<PlaylistTrackCrossRef>> {
    val _sql: String = "SELECT * FROM playlist_tracks WHERE playlistId = ? ORDER BY position"
    return createFlow(__db, false, arrayOf("playlist_tracks")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, playlistId)
        val _columnIndexOfPlaylistId: Int = getColumnIndexOrThrow(_stmt, "playlistId")
        val _columnIndexOfMediaUri: Int = getColumnIndexOrThrow(_stmt, "mediaUri")
        val _columnIndexOfPosition: Int = getColumnIndexOrThrow(_stmt, "position")
        val _columnIndexOfAddedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "addedAtEpochMs")
        val _result: MutableList<PlaylistTrackCrossRef> = mutableListOf()
        while (_stmt.step()) {
          val _item: PlaylistTrackCrossRef
          val _tmpPlaylistId: Long
          _tmpPlaylistId = _stmt.getLong(_columnIndexOfPlaylistId)
          val _tmpMediaUri: String
          _tmpMediaUri = _stmt.getText(_columnIndexOfMediaUri)
          val _tmpPosition: Int
          _tmpPosition = _stmt.getLong(_columnIndexOfPosition).toInt()
          val _tmpAddedAtEpochMs: Long
          _tmpAddedAtEpochMs = _stmt.getLong(_columnIndexOfAddedAtEpochMs)
          _item = PlaylistTrackCrossRef(_tmpPlaylistId,_tmpMediaUri,_tmpPosition,_tmpAddedAtEpochMs)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun nextPosition(playlistId: Long): Int {
    val _sql: String = "SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, playlistId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun rename(
    playlistId: Long,
    name: String,
    updatedAt: Long,
  ) {
    val _sql: String = "UPDATE playlists SET name = ?, updatedAtEpochMs = ? WHERE playlistId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, name)
        _argIndex = 2
        _stmt.bindLong(_argIndex, updatedAt)
        _argIndex = 3
        _stmt.bindLong(_argIndex, playlistId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun delete(playlistId: Long) {
    val _sql: String = "DELETE FROM playlists WHERE playlistId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, playlistId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun removeTrack(playlistId: Long, mediaUri: String) {
    val _sql: String = "DELETE FROM playlist_tracks WHERE playlistId = ? AND mediaUri = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, playlistId)
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaUri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearTracks(playlistId: Long) {
    val _sql: String = "DELETE FROM playlist_tracks WHERE playlistId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, playlistId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun touch(playlistId: Long, updatedAt: Long) {
    val _sql: String = "UPDATE playlists SET updatedAtEpochMs = ? WHERE playlistId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, updatedAt)
        _argIndex = 2
        _stmt.bindLong(_argIndex, playlistId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  private fun __fetchRelationshipplaylistTracksAscomRaf446ZetplayerDataLocalPlaylistTrackCrossRef(_connection: SQLiteConnection, _map: LongSparseArray<MutableList<PlaylistTrackCrossRef>>) {
    if (_map.isEmpty()) {
      return
    }
    if (_map.size() > 999) {
      recursiveFetchLongSparseArray(_map, true) { _tmpMap ->
        __fetchRelationshipplaylistTracksAscomRaf446ZetplayerDataLocalPlaylistTrackCrossRef(_connection, _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `playlistId`,`mediaUri`,`position`,`addedAtEpochMs` FROM `playlist_tracks` WHERE `playlistId` IN (")
    val _inputSize: Int = _map.size()
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    val _stmt: SQLiteStatement = _connection.prepare(_sql)
    var _argIndex: Int = 1
    for (i in 0 until _map.size()) {
      val _item: Long = _map.keyAt(i)
      _stmt.bindLong(_argIndex, _item)
      _argIndex++
    }
    try {
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "playlistId")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfPlaylistId: Int = 0
      val _columnIndexOfMediaUri: Int = 1
      val _columnIndexOfPosition: Int = 2
      val _columnIndexOfAddedAtEpochMs: Int = 3
      while (_stmt.step()) {
        val _tmpKey: Long
        _tmpKey = _stmt.getLong(_itemKeyIndex)
        val _tmpRelation: MutableList<PlaylistTrackCrossRef>? = _map.get(_tmpKey)
        if (_tmpRelation != null) {
          val _item_1: PlaylistTrackCrossRef
          val _tmpPlaylistId: Long
          _tmpPlaylistId = _stmt.getLong(_columnIndexOfPlaylistId)
          val _tmpMediaUri: String
          _tmpMediaUri = _stmt.getText(_columnIndexOfMediaUri)
          val _tmpPosition: Int
          _tmpPosition = _stmt.getLong(_columnIndexOfPosition).toInt()
          val _tmpAddedAtEpochMs: Long
          _tmpAddedAtEpochMs = _stmt.getLong(_columnIndexOfAddedAtEpochMs)
          _item_1 = PlaylistTrackCrossRef(_tmpPlaylistId,_tmpMediaUri,_tmpPosition,_tmpAddedAtEpochMs)
          _tmpRelation.add(_item_1)
        }
      }
    } finally {
      _stmt.close()
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
