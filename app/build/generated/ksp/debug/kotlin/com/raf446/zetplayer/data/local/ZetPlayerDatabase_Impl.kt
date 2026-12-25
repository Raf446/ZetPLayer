package com.raf446.zetplayer.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ZetPlayerDatabase_Impl : ZetPlayerDatabase() {
  private val _favoriteDao: Lazy<FavoriteDao> = lazy {
    FavoriteDao_Impl(this)
  }

  private val _playlistDao: Lazy<PlaylistDao> = lazy {
    PlaylistDao_Impl(this)
  }

  private val _lyricPreferenceDao: Lazy<LyricPreferenceDao> = lazy {
    LyricPreferenceDao_Impl(this)
  }

  private val _cachedLyricDao: Lazy<CachedLyricDao> = lazy {
    CachedLyricDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(2, "3fd53bb2d1290eb2dc6316e4df9b0161", "4ab073284ba2f6b3ea35281bcd99d491") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `favorites` (`mediaUri` TEXT NOT NULL, `addedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`mediaUri`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `playlists` (`playlistId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `playlist_tracks` (`playlistId` INTEGER NOT NULL, `mediaUri` TEXT NOT NULL, `position` INTEGER NOT NULL, `addedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `mediaUri`), FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`playlistId`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_playlistId` ON `playlist_tracks` (`playlistId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_mediaUri` ON `playlist_tracks` (`mediaUri`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `lyric_preferences` (`mediaUri` TEXT NOT NULL, `lrcUri` TEXT, `offsetMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`mediaUri`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `cached_lyrics` (`mediaUri` TEXT NOT NULL, `rawLyrics` TEXT NOT NULL, `isSynced` INTEGER NOT NULL, `source` TEXT NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`mediaUri`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '3fd53bb2d1290eb2dc6316e4df9b0161')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `favorites`")
        connection.execSQL("DROP TABLE IF EXISTS `playlists`")
        connection.execSQL("DROP TABLE IF EXISTS `playlist_tracks`")
        connection.execSQL("DROP TABLE IF EXISTS `lyric_preferences`")
        connection.execSQL("DROP TABLE IF EXISTS `cached_lyrics`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsFavorites: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsFavorites.put("mediaUri", TableInfo.Column("mediaUri", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFavorites.put("addedAtEpochMs", TableInfo.Column("addedAtEpochMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysFavorites: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesFavorites: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoFavorites: TableInfo = TableInfo("favorites", _columnsFavorites, _foreignKeysFavorites, _indicesFavorites)
        val _existingFavorites: TableInfo = read(connection, "favorites")
        if (!_infoFavorites.equals(_existingFavorites)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |favorites(com.raf446.zetplayer.data.local.FavoriteEntity).
              | Expected:
              |""".trimMargin() + _infoFavorites + """
              |
              | Found:
              |""".trimMargin() + _existingFavorites)
        }
        val _columnsPlaylists: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPlaylists.put("playlistId", TableInfo.Column("playlistId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaylists.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaylists.put("createdAtEpochMs", TableInfo.Column("createdAtEpochMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaylists.put("updatedAtEpochMs", TableInfo.Column("updatedAtEpochMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPlaylists: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPlaylists: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPlaylists: TableInfo = TableInfo("playlists", _columnsPlaylists, _foreignKeysPlaylists, _indicesPlaylists)
        val _existingPlaylists: TableInfo = read(connection, "playlists")
        if (!_infoPlaylists.equals(_existingPlaylists)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |playlists(com.raf446.zetplayer.data.local.PlaylistEntity).
              | Expected:
              |""".trimMargin() + _infoPlaylists + """
              |
              | Found:
              |""".trimMargin() + _existingPlaylists)
        }
        val _columnsPlaylistTracks: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPlaylistTracks.put("playlistId", TableInfo.Column("playlistId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaylistTracks.put("mediaUri", TableInfo.Column("mediaUri", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaylistTracks.put("position", TableInfo.Column("position", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaylistTracks.put("addedAtEpochMs", TableInfo.Column("addedAtEpochMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPlaylistTracks: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysPlaylistTracks.add(TableInfo.ForeignKey("playlists", "CASCADE", "NO ACTION", listOf("playlistId"), listOf("playlistId")))
        val _indicesPlaylistTracks: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesPlaylistTracks.add(TableInfo.Index("index_playlist_tracks_playlistId", false, listOf("playlistId"), listOf("ASC")))
        _indicesPlaylistTracks.add(TableInfo.Index("index_playlist_tracks_mediaUri", false, listOf("mediaUri"), listOf("ASC")))
        val _infoPlaylistTracks: TableInfo = TableInfo("playlist_tracks", _columnsPlaylistTracks, _foreignKeysPlaylistTracks, _indicesPlaylistTracks)
        val _existingPlaylistTracks: TableInfo = read(connection, "playlist_tracks")
        if (!_infoPlaylistTracks.equals(_existingPlaylistTracks)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |playlist_tracks(com.raf446.zetplayer.data.local.PlaylistTrackCrossRef).
              | Expected:
              |""".trimMargin() + _infoPlaylistTracks + """
              |
              | Found:
              |""".trimMargin() + _existingPlaylistTracks)
        }
        val _columnsLyricPreferences: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsLyricPreferences.put("mediaUri", TableInfo.Column("mediaUri", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLyricPreferences.put("lrcUri", TableInfo.Column("lrcUri", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLyricPreferences.put("offsetMs", TableInfo.Column("offsetMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLyricPreferences.put("updatedAtEpochMs", TableInfo.Column("updatedAtEpochMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysLyricPreferences: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesLyricPreferences: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoLyricPreferences: TableInfo = TableInfo("lyric_preferences", _columnsLyricPreferences, _foreignKeysLyricPreferences, _indicesLyricPreferences)
        val _existingLyricPreferences: TableInfo = read(connection, "lyric_preferences")
        if (!_infoLyricPreferences.equals(_existingLyricPreferences)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |lyric_preferences(com.raf446.zetplayer.data.local.LyricPreferenceEntity).
              | Expected:
              |""".trimMargin() + _infoLyricPreferences + """
              |
              | Found:
              |""".trimMargin() + _existingLyricPreferences)
        }
        val _columnsCachedLyrics: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCachedLyrics.put("mediaUri", TableInfo.Column("mediaUri", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedLyrics.put("rawLyrics", TableInfo.Column("rawLyrics", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedLyrics.put("isSynced", TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedLyrics.put("source", TableInfo.Column("source", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedLyrics.put("updatedAtEpochMs", TableInfo.Column("updatedAtEpochMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCachedLyrics: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCachedLyrics: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoCachedLyrics: TableInfo = TableInfo("cached_lyrics", _columnsCachedLyrics, _foreignKeysCachedLyrics, _indicesCachedLyrics)
        val _existingCachedLyrics: TableInfo = read(connection, "cached_lyrics")
        if (!_infoCachedLyrics.equals(_existingCachedLyrics)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |cached_lyrics(com.raf446.zetplayer.data.local.CachedLyricEntity).
              | Expected:
              |""".trimMargin() + _infoCachedLyrics + """
              |
              | Found:
              |""".trimMargin() + _existingCachedLyrics)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "favorites", "playlists", "playlist_tracks", "lyric_preferences", "cached_lyrics")
  }

  public override fun clearAllTables() {
    super.performClear(true, "favorites", "playlists", "playlist_tracks", "lyric_preferences", "cached_lyrics")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(FavoriteDao::class, FavoriteDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(PlaylistDao::class, PlaylistDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(LyricPreferenceDao::class, LyricPreferenceDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CachedLyricDao::class, CachedLyricDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun favoriteDao(): FavoriteDao = _favoriteDao.value

  public override fun playlistDao(): PlaylistDao = _playlistDao.value

  public override fun lyricPreferenceDao(): LyricPreferenceDao = _lyricPreferenceDao.value

  public override fun cachedLyricDao(): CachedLyricDao = _cachedLyricDao.value
}
