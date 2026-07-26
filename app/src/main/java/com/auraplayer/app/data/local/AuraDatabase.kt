package com.auraplayer.app.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.auraplayer.app.data.local.dao.*
import com.auraplayer.app.data.local.entity.*

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistMediaCrossRef::class,
        DownloadEntity::class,
        VaultEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AuraDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile private var INSTANCE: AuraDatabase? = null
        fun getInstance(context: Context): AuraDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context, AuraDatabase::class.java, "aura_db")
                .fallbackToDestructiveMigration()
                .build().also { INSTANCE = it }
        }
    }
}
