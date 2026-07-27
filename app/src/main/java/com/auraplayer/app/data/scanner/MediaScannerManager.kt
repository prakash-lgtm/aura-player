package com.auraplayer.app.data.scanner

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.auraplayer.app.data.local.entity.MediaItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

data class MediaScanRequest(
    val includeAudio: Boolean,
    val includeVideo: Boolean,
    val treeUris: List<Uri> = emptyList()
)

enum class ScanWarningCode {
    PERMISSION_DENIED,
    PROVIDER_UNAVAILABLE,
    OPTIONAL_COLUMNS_REJECTED,
    ROW_SKIPPED
}

data class ScanWarning(
    val sourceId: String,
    val code: ScanWarningCode
)

data class MediaScanResult(
    val items: List<MediaItemEntity>,
    val successfulSourceIds: Set<String>,
    val warnings: List<ScanWarning>,
    val generation: String,
    val elapsedMs: Long
)

@Singleton
class MediaScannerManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    suspend fun scan(request: MediaScanRequest): MediaScanResult =
        withContext(Dispatchers.IO) {
            val started = SystemClock.elapsedRealtime()
            val generation = UUID.randomUUID().toString()
            val items = mutableListOf<MediaItemEntity>()
            val successfulSources = mutableSetOf<String>()
            val warnings = mutableListOf<ScanWarning>()

            externalVolumes().forEach { volume ->
                coroutineContext.ensureActive()
                if (request.includeAudio) {
                    scanAudioVolume(
                        volume = volume,
                        generation = generation,
                        output = items,
                        successfulSources = successfulSources,
                        warnings = warnings
                    )
                }
                coroutineContext.ensureActive()
                if (request.includeVideo) {
                    scanVideoVolume(
                        volume = volume,
                        generation = generation,
                        output = items,
                        successfulSources = successfulSources,
                        warnings = warnings
                    )
                }
            }
            request.treeUris.distinct().forEach { treeUri ->
                coroutineContext.ensureActive()
                scanDocumentTree(
                    treeUri = treeUri,
                    generation = generation,
                    output = items,
                    successfulSources = successfulSources,
                    warnings = warnings
                )
            }

            MediaScanResult(
                items = items,
                successfulSourceIds = successfulSources,
                warnings = warnings,
                generation = generation,
                elapsedMs = SystemClock.elapsedRealtime() - started
            )
        }

    suspend fun inspectDocument(uri: Uri): MediaItemEntity? =
        withContext(Dispatchers.IO) {
            val resolverMime = runCatching {
                context.contentResolver.getType(uri)
            }.getOrNull()
            var displayName = "Selected media"
            var size = 0L
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        displayName = cursor.stringOrNull(OpenableColumns.DISPLAY_NAME)
                            ?.takeIf(String::isNotBlank)
                            ?: displayName
                        size = cursor.longOrNull(OpenableColumns.SIZE) ?: 0L
                    }
                }
            }
            if (uri.scheme == "file") {
                val file = uri.path?.let { path -> java.io.File(path) }
                if (file?.isFile == true) {
                    displayName = file.name.ifBlank { displayName }
                    size = file.length().coerceAtLeast(0L)
                }
            }
            val extension = displayName.substringAfterLast('.', "")
                .takeIf(String::isNotBlank)
                ?.uppercase()
                ?: "Unknown"
            val metadata = readDocumentMetadata(uri)
            val mime = resolverMime
                ?: metadata.mimeType
                ?: "application/octet-stream"
            val isVideo = metadata.hasVideo ||
                mime.startsWith("video/") ||
                extension in VIDEO_EXTENSIONS
            MediaItemEntity(
                id = "external:${sha256(uri.toString())}",
                path = uri.toString(),
                title = displayName.substringBeforeLast('.', displayName),
                artist = if (isVideo) {
                    "Unknown"
                } else {
                    metadata.artist ?: "Unknown Artist"
                },
                album = metadata.album ?: "Unknown Album",
                durationMs = metadata.durationMs,
                sizeBytes = size,
                format = extension,
                mimeType = mime,
                isVideo = isVideo,
                width = metadata.width,
                height = metadata.height,
                folderName = "Selected files",
                isLossless = !isVideo && isLossless(mime, extension),
                sourceId = SOURCE_EXTERNAL,
                availability = MediaItemEntity.AVAILABILITY_AVAILABLE,
                scanGeneration = ""
            )
        }

    fun treeSourceId(uri: Uri): String = "saf-tree:${sha256(uri.toString())}"

    private suspend fun scanDocumentTree(
        treeUri: Uri,
        generation: String,
        output: MutableList<MediaItemEntity>,
        successfulSources: MutableSet<String>,
        warnings: MutableList<ScanWarning>
    ) {
        val sourceId = treeSourceId(treeUri)
        val root = try {
            DocumentFile.fromTreeUri(context, treeUri)
        } catch (_: SecurityException) {
            warnings += ScanWarning(sourceId, ScanWarningCode.PERMISSION_DENIED)
            return
        } catch (_: RuntimeException) {
            warnings += ScanWarning(sourceId, ScanWarningCode.PROVIDER_UNAVAILABLE)
            return
        }
        if (root == null || !root.exists() || !root.isDirectory) {
            warnings += ScanWarning(sourceId, ScanWarningCode.PROVIDER_UNAVAILABLE)
            return
        }

        val pending = ArrayDeque<TreeNode>()
        val visited = mutableSetOf<String>()
        pending.add(TreeNode(root, depth = 0, folderName = root.name ?: "Selected folder"))
        var visitedCount = 0

        while (pending.isNotEmpty() && visitedCount < MAX_TREE_DOCUMENTS) {
            coroutineContext.ensureActive()
            val node = pending.removeFirst()
            val uriKey = node.document.uri.toString()
            if (!visited.add(uriKey)) continue
            visitedCount++

            if (node.document.isDirectory) {
                if (node.depth >= MAX_TREE_DEPTH) continue
                val children = try {
                    node.document.listFiles()
                } catch (_: SecurityException) {
                    warnings += ScanWarning(sourceId, ScanWarningCode.PERMISSION_DENIED)
                    return
                } catch (_: RuntimeException) {
                    warnings += ScanWarning(sourceId, ScanWarningCode.PROVIDER_UNAVAILABLE)
                    return
                }
                children.forEach { child ->
                    pending.add(
                        TreeNode(
                            document = child,
                            depth = node.depth + 1,
                            folderName = if (child.isDirectory) {
                                child.name ?: node.folderName
                            } else {
                                node.folderName
                            }
                        )
                    )
                }
            } else if (node.document.isFile) {
                treeDocumentToMedia(node, sourceId, generation)?.let(output::add)
            }
        }

        if (pending.isNotEmpty()) {
            warnings += ScanWarning(sourceId, ScanWarningCode.ROW_SKIPPED)
        } else {
            successfulSources += sourceId
        }
    }

    private fun treeDocumentToMedia(
        node: TreeNode,
        sourceId: String,
        generation: String
    ): MediaItemEntity? {
        val displayName = node.document.name
            ?.takeIf(String::isNotBlank)
            ?: return null
        val extension = displayName.substringAfterLast('.', "")
            .uppercase()
        val mime = node.document.type
            ?: context.contentResolver.getType(node.document.uri)
            ?: "application/octet-stream"
        val isVideo = mime.startsWith("video/") || extension in VIDEO_EXTENSIONS
        val isAudio = mime.startsWith("audio/") || extension in AUDIO_EXTENSIONS
        if (!isAudio && !isVideo) return null

        return MediaItemEntity(
            id = "$sourceId:${sha256(node.document.uri.toString())}",
            path = node.document.uri.toString(),
            title = displayName.substringBeforeLast('.', displayName),
            artist = if (isVideo) "Unknown" else "Unknown Artist",
            durationMs = 0L,
            sizeBytes = node.document.length().coerceAtLeast(0L),
            format = extension.ifBlank { "Unknown" },
            mimeType = mime,
            isVideo = isVideo,
            folderName = node.folderName,
            addedDateMs = node.document.lastModified().coerceAtLeast(0L),
            isLossless = !isVideo && isLossless(mime, extension),
            sourceId = sourceId,
            availability = MediaItemEntity.AVAILABILITY_AVAILABLE,
            scanGeneration = generation
        )
    }

    private suspend fun scanAudioVolume(
        volume: String,
        generation: String,
        output: MutableList<MediaItemEntity>,
        successfulSources: MutableSet<String>,
        warnings: MutableList<ScanWarning>
    ) {
        val sourceId = "mediastore:$volume:audio"
        val collection = audioCollection(volume)
        val essential = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val projection = essential.toMutableList().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(COLUMN_GENRE)
                add(COLUMN_BITRATE)
            }
        }.distinct().toTypedArray()

        queryDefensively(collection, projection, essential.toTypedArray(), sourceId, warnings)
            ?.use { cursor ->
                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    runCatching {
                        val providerId = cursor.longRequired(MediaStore.Audio.Media._ID)
                        val displayName = cursor.stringOrNull(MediaStore.Audio.Media.DISPLAY_NAME)
                        val mime = cursor.stringOrNull(MediaStore.Audio.Media.MIME_TYPE)
                            ?: "application/octet-stream"
                        val extension = displayName?.substringAfterLast('.', "")
                            ?.takeIf(String::isNotBlank)
                            ?.uppercase()
                            ?: "Unknown"
                        val relativePath = cursor.stringOrNull(MediaStore.Audio.Media.RELATIVE_PATH)
                            .orEmpty()
                        val bucket = cursor.stringOrNull(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                            ?: relativePath.trimEnd('/').substringAfterLast('/', "")
                                .ifBlank { "Device storage" }
                        val albumId = cursor.longOrNull(MediaStore.Audio.Media.ALBUM_ID)
                        val albumArtUri = albumId?.let {
                            Uri.Builder()
                                .scheme("content")
                                .authority("media")
                                .appendPath(volume)
                                .appendPath("audio")
                                .appendPath("albumart")
                                .appendPath(it.toString())
                                .build()
                                .toString()
                        }
                        MediaItemEntity(
                            id = "$sourceId:$providerId",
                            path = ContentUris.withAppendedId(collection, providerId).toString(),
                            title = cursor.stringOrNull(MediaStore.Audio.Media.TITLE)
                                ?.takeIf(String::isNotBlank)
                                ?: displayName?.substringBeforeLast('.', displayName)
                                ?: "Unknown title",
                            artist = cursor.stringOrNull(MediaStore.Audio.Media.ARTIST)
                                ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                                ?: "Unknown Artist",
                            album = cursor.stringOrNull(MediaStore.Audio.Media.ALBUM)
                                ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                                ?: "Unknown Album",
                            genre = cursor.stringOrNull(COLUMN_GENRE)
                                ?.takeIf(String::isNotBlank)
                                ?: "Unknown Genre",
                            durationMs = cursor.longOrNull(MediaStore.Audio.Media.DURATION)
                                ?.coerceAtLeast(0L)
                                ?: 0L,
                            sizeBytes = cursor.longOrNull(MediaStore.Audio.Media.SIZE)
                                ?.coerceAtLeast(0L)
                                ?: 0L,
                            format = extension,
                            mimeType = mime,
                            isVideo = false,
                            folderPath = relativePath,
                            folderName = bucket,
                            addedDateMs = (cursor.longOrNull(MediaStore.Audio.Media.DATE_ADDED)
                                ?: 0L) * 1_000L,
                            albumArtUri = albumArtUri,
                            bitrateKbps = ((cursor.longOrNull(COLUMN_BITRATE)
                                ?: 0L) / 1_000L).toInt(),
                            isLossless = isLossless(mime, extension),
                            isHiRes = false,
                            sourceId = sourceId,
                            availability = MediaItemEntity.AVAILABILITY_AVAILABLE,
                            scanGeneration = generation
                        )
                    }.onSuccess(output::add)
                        .onFailure { warnings += ScanWarning(sourceId, ScanWarningCode.ROW_SKIPPED) }
                }
                successfulSources += sourceId
            }
    }

    private suspend fun scanVideoVolume(
        volume: String,
        generation: String,
        output: MutableList<MediaItemEntity>,
        successfulSources: MutableSet<String>,
        warnings: MutableList<ScanWarning>
    ) {
        val sourceId = "mediastore:$volume:video"
        val collection = videoCollection(volume)
        val essential = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )
        val projection = essential.toMutableList().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
                add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            }
        }.distinct().toTypedArray()

        queryDefensively(collection, projection, essential.toTypedArray(), sourceId, warnings)
            ?.use { cursor ->
                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    runCatching {
                        val providerId = cursor.longRequired(MediaStore.Video.Media._ID)
                        val displayName = cursor.stringOrNull(MediaStore.Video.Media.DISPLAY_NAME)
                        val mime = cursor.stringOrNull(MediaStore.Video.Media.MIME_TYPE)
                            ?: "application/octet-stream"
                        val extension = displayName?.substringAfterLast('.', "")
                            ?.takeIf(String::isNotBlank)
                            ?.uppercase()
                            ?: "Unknown"
                        val relativePath = cursor.stringOrNull(MediaStore.Video.Media.RELATIVE_PATH)
                            .orEmpty()
                        val bucket = cursor.stringOrNull(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                            ?: relativePath.trimEnd('/').substringAfterLast('/', "")
                                .ifBlank { "Device storage" }
                        MediaItemEntity(
                            id = "$sourceId:$providerId",
                            path = ContentUris.withAppendedId(collection, providerId).toString(),
                            title = cursor.stringOrNull(MediaStore.Video.Media.TITLE)
                                ?.takeIf(String::isNotBlank)
                                ?: displayName?.substringBeforeLast('.', displayName)
                                ?: "Unknown video",
                            artist = "Unknown",
                            durationMs = cursor.longOrNull(MediaStore.Video.Media.DURATION)
                                ?.coerceAtLeast(0L)
                                ?: 0L,
                            sizeBytes = cursor.longOrNull(MediaStore.Video.Media.SIZE)
                                ?.coerceAtLeast(0L)
                                ?: 0L,
                            format = extension,
                            mimeType = mime,
                            isVideo = true,
                            width = cursor.intOrNull(MediaStore.Video.Media.WIDTH)
                                ?.coerceAtLeast(0)
                                ?: 0,
                            height = cursor.intOrNull(MediaStore.Video.Media.HEIGHT)
                                ?.coerceAtLeast(0)
                                ?: 0,
                            folderPath = relativePath,
                            folderName = bucket,
                            addedDateMs = (cursor.longOrNull(MediaStore.Video.Media.DATE_ADDED)
                                ?: 0L) * 1_000L,
                            sourceId = sourceId,
                            availability = MediaItemEntity.AVAILABILITY_AVAILABLE,
                            scanGeneration = generation
                        )
                    }.onSuccess(output::add)
                        .onFailure { warnings += ScanWarning(sourceId, ScanWarningCode.ROW_SKIPPED) }
                }
                successfulSources += sourceId
            }
    }

    private fun queryDefensively(
        collection: Uri,
        projection: Array<String>,
        fallbackProjection: Array<String>,
        sourceId: String,
        warnings: MutableList<ScanWarning>
    ): Cursor? {
        return try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            )
        } catch (_: IllegalArgumentException) {
            warnings += ScanWarning(sourceId, ScanWarningCode.OPTIONAL_COLUMNS_REJECTED)
            try {
                context.contentResolver.query(
                    collection,
                    fallbackProjection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC"
                )
            } catch (_: SecurityException) {
                warnings += ScanWarning(sourceId, ScanWarningCode.PERMISSION_DENIED)
                null
            } catch (_: RuntimeException) {
                warnings += ScanWarning(sourceId, ScanWarningCode.PROVIDER_UNAVAILABLE)
                null
            }
        } catch (_: SecurityException) {
            warnings += ScanWarning(sourceId, ScanWarningCode.PERMISSION_DENIED)
            null
        } catch (_: RuntimeException) {
            warnings += ScanWarning(sourceId, ScanWarningCode.PROVIDER_UNAVAILABLE)
            null
        }
    }

    private fun externalVolumes(): Set<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.getExternalVolumeNames(context)
        } else {
            setOf(LEGACY_EXTERNAL_VOLUME)
        }

    private fun audioCollection(volume: String): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(volume)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    private fun videoCollection(volume: String): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(volume)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

    private fun Cursor.column(name: String): Int = getColumnIndex(name)

    private fun Cursor.stringOrNull(name: String): String? =
        column(name).takeIf { it >= 0 && !isNull(it) }?.let(::getString)

    private fun Cursor.longOrNull(name: String): Long? =
        column(name).takeIf { it >= 0 && !isNull(it) }?.let(::getLong)

    private fun Cursor.intOrNull(name: String): Int? =
        column(name).takeIf { it >= 0 && !isNull(it) }?.let(::getInt)

    private fun Cursor.longRequired(name: String): Long = getLong(getColumnIndexOrThrow(name))

    private fun isLossless(mime: String, extension: String): Boolean =
        mime in LOSSLESS_MIME_TYPES || extension in LOSSLESS_EXTENSIONS

    private fun readDocumentMetadata(uri: Uri): DocumentMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            DocumentMetadata(
                mimeType = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_MIMETYPE
                ),
                hasVideo = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO
                ) == "yes",
                durationMs = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                width = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
                )?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                height = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
                )?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                artist = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ARTIST
                )?.takeIf(String::isNotBlank),
                album = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ALBUM
                )?.takeIf(String::isNotBlank)
            )
        } catch (_: RuntimeException) {
            DocumentMetadata()
        } finally {
            retriever.release()
        }
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())
            .joinToString("") { "%02x".format(it) }

    companion object {
        private const val LEGACY_EXTERNAL_VOLUME = "external"
        private const val SOURCE_EXTERNAL = "external:documents"
        private const val COLUMN_GENRE = "genre"
        private const val COLUMN_BITRATE = "bitrate"
        private const val MAX_TREE_DOCUMENTS = 50_000
        private const val MAX_TREE_DEPTH = 64
        private val LOSSLESS_MIME_TYPES = setOf(
            "audio/flac",
            "audio/x-flac",
            "audio/alac"
        )
        private val LOSSLESS_EXTENSIONS = setOf("FLAC", "ALAC")
        private val AUDIO_EXTENSIONS = setOf(
            "AAC", "AC3", "ADTS", "AIF", "AIFF", "ALAC", "AMR", "APE", "EAC3",
            "FLAC", "M4A", "MKA", "MP2", "MP3", "MPC", "OGA", "OGG", "OPUS",
            "WAV", "WMA"
        )
        private val VIDEO_EXTENSIONS = setOf(
            "3G2", "3GP", "ASF", "AVI", "FLV", "M2TS", "M4V", "MKV", "MOV",
            "MP4", "MPEG", "MPG", "MTS", "OGV", "TS", "WEBM", "WMV"
        )
    }
}

private data class TreeNode(
    val document: DocumentFile,
    val depth: Int,
    val folderName: String
)

private data class DocumentMetadata(
    val mimeType: String? = null,
    val hasVideo: Boolean = false,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val artist: String? = null,
    val album: String? = null
)
