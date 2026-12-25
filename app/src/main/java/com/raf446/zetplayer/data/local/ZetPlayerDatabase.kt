package com.raf446.zetplayer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        VideoProgressEntity::class,
        LyricPreferenceEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ZetPlayerDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun videoProgressDao(): VideoProgressDao
    abstract fun lyricPreferenceDao(): LyricPreferenceDao

    companion object {
        @Volatile private var instance: ZetPlayerDatabase? = null

        fun getInstance(context: Context): ZetPlayerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ZetPlayerDatabase::class.java,
                "zetplayer.db"
            ).build().also { instance = it }
        }
    }
}
