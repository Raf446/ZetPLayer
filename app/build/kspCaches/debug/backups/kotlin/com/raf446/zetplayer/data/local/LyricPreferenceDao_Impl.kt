package com.raf446.zetplayer.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class LyricPreferenceDao_Impl(
  __db: RoomDatabase,
) : LyricPreferenceDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfLyricPreferenceEntity: EntityInsertAdapter<LyricPreferenceEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfLyricPreferenceEntity = object : EntityInsertAdapter<LyricPreferenceEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `lyric_preferences` (`mediaUri`,`lrcUri`,`offsetMs`,`updatedAtEpochMs`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: LyricPreferenceEntity) {
        statement.bindText(1, entity.mediaUri)
        val _tmpLrcUri: String? = entity.lrcUri
        if (_tmpLrcUri == null) {
          statement.bindNull(2)
        } else {
          statement.bindText(2, _tmpLrcUri)
        }
        statement.bindLong(3, entity.offsetMs)
        statement.bindLong(4, entity.updatedAtEpochMs)
      }
    }
  }

  public override suspend fun save(preference: LyricPreferenceEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfLyricPreferenceEntity.insert(_connection, preference)
  }

  public override fun observe(mediaUri: String): Flow<LyricPreferenceEntity?> {
    val _sql: String = "SELECT * FROM lyric_preferences WHERE mediaUri = ? LIMIT 1"
    return createFlow(__db, false, arrayOf("lyric_preferences")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, mediaUri)
        val _columnIndexOfMediaUri: Int = getColumnIndexOrThrow(_stmt, "mediaUri")
        val _columnIndexOfLrcUri: Int = getColumnIndexOrThrow(_stmt, "lrcUri")
        val _columnIndexOfOffsetMs: Int = getColumnIndexOrThrow(_stmt, "offsetMs")
        val _columnIndexOfUpdatedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMs")
        val _result: LyricPreferenceEntity?
        if (_stmt.step()) {
          val _tmpMediaUri: String
          _tmpMediaUri = _stmt.getText(_columnIndexOfMediaUri)
          val _tmpLrcUri: String?
          if (_stmt.isNull(_columnIndexOfLrcUri)) {
            _tmpLrcUri = null
          } else {
            _tmpLrcUri = _stmt.getText(_columnIndexOfLrcUri)
          }
          val _tmpOffsetMs: Long
          _tmpOffsetMs = _stmt.getLong(_columnIndexOfOffsetMs)
          val _tmpUpdatedAtEpochMs: Long
          _tmpUpdatedAtEpochMs = _stmt.getLong(_columnIndexOfUpdatedAtEpochMs)
          _result = LyricPreferenceEntity(_tmpMediaUri,_tmpLrcUri,_tmpOffsetMs,_tmpUpdatedAtEpochMs)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(mediaUri: String): LyricPreferenceEntity? {
    val _sql: String = "SELECT * FROM lyric_preferences WHERE mediaUri = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, mediaUri)
        val _columnIndexOfMediaUri: Int = getColumnIndexOrThrow(_stmt, "mediaUri")
        val _columnIndexOfLrcUri: Int = getColumnIndexOrThrow(_stmt, "lrcUri")
        val _columnIndexOfOffsetMs: Int = getColumnIndexOrThrow(_stmt, "offsetMs")
        val _columnIndexOfUpdatedAtEpochMs: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMs")
        val _result: LyricPreferenceEntity?
        if (_stmt.step()) {
          val _tmpMediaUri: String
          _tmpMediaUri = _stmt.getText(_columnIndexOfMediaUri)
          val _tmpLrcUri: String?
          if (_stmt.isNull(_columnIndexOfLrcUri)) {
            _tmpLrcUri = null
          } else {
            _tmpLrcUri = _stmt.getText(_columnIndexOfLrcUri)
          }
          val _tmpOffsetMs: Long
          _tmpOffsetMs = _stmt.getLong(_columnIndexOfOffsetMs)
          val _tmpUpdatedAtEpochMs: Long
          _tmpUpdatedAtEpochMs = _stmt.getLong(_columnIndexOfUpdatedAtEpochMs)
          _result = LyricPreferenceEntity(_tmpMediaUri,_tmpLrcUri,_tmpOffsetMs,_tmpUpdatedAtEpochMs)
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
    val _sql: String = "DELETE FROM lyric_preferences WHERE mediaUri = ?"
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
