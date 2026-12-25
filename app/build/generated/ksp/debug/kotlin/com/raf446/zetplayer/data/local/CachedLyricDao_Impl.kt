package com.raf446.zetplayer.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class CachedLyricDao_Impl(
  __db: RoomDatabase,
) : CachedLyricDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCachedLyricEntity: EntityInsertAdapter<CachedLyricEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCachedLyricEntity = object : EntityInsertAdapter<CachedLyricEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `cached_lyrics` (`mediaUri`,`rawLyrics`,`isSynced`,`source`,`updatedAtEpochMs`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CachedLyricEntity) {
        statement.bindText(1, entity.mediaUri)
        statement.bindText(2, entity.rawLyrics)
        val _tmp: Int = if (entity.isSynced) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindText(4, entity.source)
        statement.bindLong(5, entity.updatedAtEpochMs)
      }
    }
  }

  public override suspend fun save(lyric: CachedLyricEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfCachedLyricEntity.insert(_connection, lyric)
  }

  public override suspend fun `get`(mediaUri: String): CachedLyricEntity? {
    val _sql: String = "SELECT * FROM cached_lyrics WHERE mediaUri = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, mediaUri)
        val _columnIndexOfMediaUri: Int = getColumnIndexOrThrow(_stmt, "mediaUri")
        val _columnIndexOfRawLyrics: Int = getColumnIndexOrThrow(_stmt, "rawLyrics")
        val _columnIndexOfIsSynced: Int = getColumnIndexOrThrow(_stmt, "isSynced")
        val _columnIndexOfSource: Int = getColumnIndexOrThrow(_stmt, "source")
        val _columnIndexOfUpdatedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMs")
        val _result: CachedLyricEntity?
        if (_stmt.step()) {
          val _tmpMediaUri: String
          _tmpMediaUri = _stmt.getText(_columnIndexOfMediaUri)
          val _tmpRawLyrics: String
          _tmpRawLyrics = _stmt.getText(_columnIndexOfRawLyrics)
          val _tmpIsSynced: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsSynced).toInt()
          _tmpIsSynced = _tmp != 0
          val _tmpSource: String
          _tmpSource = _stmt.getText(_columnIndexOfSource)
          val _tmpUpdatedAtEpochMs: Long
          _tmpUpdatedAtEpochMs = _stmt.getLong(_columnIndexOfUpdatedAtEpochMs)
          _result = CachedLyricEntity(_tmpMediaUri,_tmpRawLyrics,_tmpIsSynced,_tmpSource,_tmpUpdatedAtEpochMs)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun remove(mediaUri: String) {
    val _sql: String = "DELETE FROM cached_lyrics WHERE mediaUri = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, mediaUri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
