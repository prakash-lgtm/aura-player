package com.auraplayer.app.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.auraplayer.app.data.local.dao.*
import com.auraplayer.app.data.local.entity.*

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistMediaCrossRef::class,
        VaultEntity::class,
        PlaybackQueueEntity::class,
        PlaybackStateEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class AuraDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun vaultDao(): VaultDao
    abstract fun playbackStateDao(): PlaybackStateDao

    companion object {
        @Volatile private var INSTANCE: AuraDatabase? = null
        fun getInstance(context: Context): AuraDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context, AuraDatabase::class.java, "aura_db")
                .addMigrations(
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8
                )
                .build().also { INSTANCE = it }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE media_items ADD COLUMN sourceId TEXT NOT NULL DEFAULT 'legacy'"
                )
                db.execSQL(
                    "ALTER TABLE media_items ADD COLUMN availability TEXT NOT NULL DEFAULT 'AVAILABLE'"
                )
                db.execSQL(
                    "ALTER TABLE media_items ADD COLUMN scanGeneration TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        /**
         * Prototype vault rows represented fake UI selections, not encrypted
         * content. They are intentionally not relabeled as secure records.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS vault_items")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vault_items (
                        id TEXT NOT NULL,
                        encryptedFileName TEXT NOT NULL,
                        encryptedTitle TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        isVideo INTEGER NOT NULL,
                        sizeBytes INTEGER NOT NULL,
                        durationMs INTEGER NOT NULL,
                        encryptedDateMs INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playlist_media_cross_ref_new (
                        playlistId INTEGER NOT NULL,
                        mediaId TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        PRIMARY KEY(playlistId, mediaId),
                        FOREIGN KEY(playlistId) REFERENCES playlists(playlistId)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(mediaId) REFERENCES media_items(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO playlist_media_cross_ref_new
                        (playlistId, mediaId, orderIndex)
                    SELECT refs.playlistId, refs.mediaId, refs.orderIndex
                    FROM playlist_media_cross_ref AS refs
                    INNER JOIN playlists ON playlists.playlistId = refs.playlistId
                    INNER JOIN media_items ON media_items.id = refs.mediaId
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE playlist_media_cross_ref")
                db.execSQL(
                    "ALTER TABLE playlist_media_cross_ref_new RENAME TO playlist_media_cross_ref"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_playlist_media_cross_ref_mediaId " +
                        "ON playlist_media_cross_ref(mediaId)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playback_queue (
                        position INTEGER NOT NULL,
                        mediaId TEXT NOT NULL,
                        PRIMARY KEY(position)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playback_state (
                        id INTEGER NOT NULL,
                        currentIndex INTEGER NOT NULL,
                        positionMs INTEGER NOT NULL,
                        shuffleEnabled INTEGER NOT NULL,
                        repeatMode INTEGER NOT NULL,
                        speed REAL NOT NULL,
                        updatedDateMs INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * The prototype declared a network-download table but never provided a
         * functioning download feature. Remove only those inert records.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS downloads")
            }
        }
    }
}
