package com.auraplayer.app.data.scanner

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.auraplayer.app.data.local.entity.MediaItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaScannerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // All supported audio MIME types
    private val audioMimes = setOf(
        "audio/mpeg", "audio/aac", "audio/wav", "audio/x-wav",
        "audio/flac", "audio/x-flac", "audio/ogg", "audio/mp4",
        "audio/x-m4a", "audio/opus", "audio/x-opus+ogg",
        "audio/alac", "audio/aiff", "audio/x-aiff", "audio/dsf", "audio/dff",
        "audio/3gpp", "audio/mp3", "audio/x-ms-wma"
    )

    // All supported video MIME types (including HEVC/H.265, MPEG-1, MPEG-2, MPEG-4, H.264, AV1, VP9, MKV, MP4, VOB, TS)
    private val videoMimes = setOf(
        "video/mp4", "video/x-matroska", "video/hevc", "video/h265", "video/x-hevc",
        "video/avc", "video/h264", "video/av01", "video/avi", "video/quicktime",
        "video/webm", "video/3gpp", "video/mp2t", "video/mpeg", "video/x-mpeg",
        "video/mpeg2", "video/x-mpeg2", "video/m2ts", "video/x-ms-vob", "video/vob",
        "video/x-msvideo", "video/x-flv", "video/ogg", "video/x-ms-wmv", "video/x-m4v"
    )

    fun scanAudio(): List<MediaItemEntity> {
        val items = mutableListOf<MediaItemEntity>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.GENRE,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Audio.Media.BUCKET_ID,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.BITRATE
        )
        val cursor: Cursor? = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Audio.Media.DURATION} >= 60000",
            null,
            null
        )
        cursor?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val genreCol = c.getColumnIndex(MediaStore.Audio.Media.GENRE)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)
            val bucketCol = c.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val bitrateCol = c.getColumnIndex(MediaStore.Audio.Media.BITRATE)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val mime = c.getString(mimeCol) ?: "audio/mpeg"
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val albumArtUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), c.getLong(albumIdCol))
                val ext = mime.substringAfterLast("/").substringAfterLast("-").uppercase()
                val bitrate = if (bitrateCol >= 0) c.getInt(bitrateCol) else 0
                val isLossless = mime.contains("flac") || mime.contains("wav") || mime.contains("alac") || mime.contains("aiff")
                val isHiRes = isLossless && bitrate > 1400000
                val folderName = if (bucketCol >= 0) c.getString(bucketCol) ?: "Internal" else "Internal"
                val filePath = if (dataCol >= 0) c.getString(dataCol) ?: "" else ""

                items.add(
                    MediaItemEntity(
                        id = id.toString(),
                        path = uri.toString(),
                        title = c.getString(titleCol) ?: "Unknown",
                        artist = c.getString(artistCol) ?: "Unknown Artist",
                        album = c.getString(albumCol) ?: "Unknown Album",
                        genre = if (genreCol >= 0) c.getString(genreCol) ?: "Unknown Genre" else "Unknown Genre",
                        durationMs = c.getLong(durCol),
                        sizeBytes = c.getLong(sizeCol),
                        format = ext,
                        mimeType = mime,
                        isVideo = false,
                        folderPath = filePath,
                        folderName = folderName,
                        addedDateMs = c.getLong(dateCol) * 1000L,
                        albumArtUri = albumArtUri.toString(),
                        bitrateKbps = bitrate / 1000,
                        isLossless = isLossless,
                        isHiRes = isHiRes
                    )
                )
            }
        }
        return items
    }

    fun scanVideo(): List<MediaItemEntity> {
        val items = mutableListOf<MediaItemEntity>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.ARTIST,
            MediaStore.Video.Media.ALBUM,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )
        val cursor = context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Video.Media.DURATION} >= 1000",
            null,
            null
        )
        cursor?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val artistCol = c.getColumnIndex(MediaStore.Video.Media.ARTIST)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val dataCol = c.getColumnIndex(MediaStore.Video.Media.DATA)
            val bucketCol = c.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val widthCol = c.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = c.getColumnIndex(MediaStore.Video.Media.HEIGHT)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val mime = c.getString(mimeCol) ?: "video/mp4"
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                val ext = mime.substringAfterLast("/").substringAfterLast("-").uppercase()
                val folderName = if (bucketCol >= 0) c.getString(bucketCol) ?: "Internal" else "Internal"
                val filePath = if (dataCol >= 0) c.getString(dataCol) ?: "" else ""

                items.add(
                    MediaItemEntity(
                        id = "v$id",
                        path = uri.toString(),
                        title = c.getString(titleCol) ?: "Unknown Video",
                        artist = if (artistCol >= 0) c.getString(artistCol) ?: "Unknown" else "Unknown",
                        durationMs = c.getLong(durCol),
                        sizeBytes = c.getLong(sizeCol),
                        format = ext,
                        mimeType = mime,
                        isVideo = true,
                        width = if (widthCol >= 0) c.getInt(widthCol) else 0,
                        height = if (heightCol >= 0) c.getInt(heightCol) else 0,
                        folderPath = filePath,
                        folderName = folderName,
                        addedDateMs = c.getLong(dateCol) * 1000L
                    )
                )
            }
        }
        return items
    }
}
