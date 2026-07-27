package com.auraplayer.app.di

import android.content.Context
import com.auraplayer.app.data.local.AuraDatabase
import com.auraplayer.app.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AuraDatabase =
        AuraDatabase.getInstance(ctx)

    @Provides @Singleton
    fun provideMediaDao(db: AuraDatabase): MediaDao = db.mediaDao()

    @Provides @Singleton
    fun providePlaylistDao(db: AuraDatabase): PlaylistDao = db.playlistDao()

    @Provides @Singleton
    fun provideVaultDao(db: AuraDatabase): VaultDao = db.vaultDao()

    @Provides @Singleton
    fun providePlaybackStateDao(db: AuraDatabase): PlaybackStateDao =
        db.playbackStateDao()
}
