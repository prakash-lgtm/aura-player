package com.auraplayer.app.service

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.auraplayer.app.data.local.entity.MediaItemEntity

internal fun MediaItemEntity.toPlaybackMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist.takeUnless { it.startsWith("Unknown") })
        .setAlbumTitle(album.takeUnless { it.startsWith("Unknown") })
        .setArtworkUri(albumArtUri?.toUri())
        .setMediaType(
            if (isVideo) MediaMetadata.MEDIA_TYPE_VIDEO else MediaMetadata.MEDIA_TYPE_MUSIC
        )
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(path.toUri())
        .setMimeType(mimeType.takeUnless { it == "application/octet-stream" })
        .setMediaMetadata(metadata)
        .build()
}
