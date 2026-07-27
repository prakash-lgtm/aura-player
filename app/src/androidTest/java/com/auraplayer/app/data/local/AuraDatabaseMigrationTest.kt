package com.auraplayer.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuraDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AuraDatabase::class.java
    )

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun cleanUp() {
        context.deleteDatabase(TEST_DATABASE)
    }

    @Test
    fun migrate5To8_preservesUserRecords_andRemovesOrphanPlaylistRefs() {
        helper.createDatabase(TEST_DATABASE, 5).apply {
            insertPlaylistWithOrphanReference()
            execSQL(
                """
                INSERT INTO vault_items (
                    id, encryptedFileName, encryptedTitle, mimeType, isVideo,
                    sizeBytes, durationMs, encryptedDateMs
                ) VALUES (
                    '11111111-1111-1111-1111-111111111111',
                    '11111111-1111-1111-1111-111111111111.avlt',
                    'ciphertext', 'audio/mpeg', 0, 42, 1000, 1234
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = openLatest()
        migrated.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM playlists WHERE playlistId=7"
        ).use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
        migrated.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM playlist_media_cross_ref"
        ).use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
        migrated.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM vault_items"
        ).use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun migrate6To8_createsPlaybackStateTables() {
        helper.createDatabase(TEST_DATABASE, 6).close()

        val migrated = openLatest()
        migrated.playbackStateDao()
        migrated.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM playback_state"
        ).use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
        migrated.close()
    }

    private fun openLatest(): AuraDatabase =
        Room.databaseBuilder(context, AuraDatabase::class.java, TEST_DATABASE)
            .addMigrations(
                AuraDatabase.MIGRATION_3_4,
                AuraDatabase.MIGRATION_4_5,
                AuraDatabase.MIGRATION_5_6,
                AuraDatabase.MIGRATION_6_7,
                AuraDatabase.MIGRATION_7_8
            )
            .build()
            .also { it.openHelper.writableDatabase }

    private fun SupportSQLiteDatabase.insertPlaylistWithOrphanReference() {
        execSQL(
            """
            INSERT INTO playlists (
                playlistId, name, description, createdDateMs, modifiedDateMs,
                isSmart, smartRuleJson
            ) VALUES (7, 'Road trip', '', 100, 200, 0, '')
            """.trimIndent()
        )
        execSQL(
            """
            INSERT INTO playlist_media_cross_ref (playlistId, mediaId, orderIndex)
            VALUES (7, 'missing-media-id', 0)
            """.trimIndent()
        )
    }

    private companion object {
        const val TEST_DATABASE = "migration-test"
    }
}
