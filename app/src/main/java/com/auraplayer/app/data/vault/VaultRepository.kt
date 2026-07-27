package com.auraplayer.app.data.vault

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.auraplayer.app.data.local.dao.VaultDao
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.local.entity.VaultEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class VaultItem(
    val id: String,
    val title: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val durationMs: Long,
    val encryptedDateMs: Long
) {
    fun asMediaItem(): MediaItemEntity = MediaItemEntity(
        id = "vault:$id",
        path = "$VAULT_URI_SCHEME://$id",
        title = title,
        artist = if (isVideo) "Private video" else "Private audio",
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        format = title.substringAfterLast('.', "")
            .takeIf(String::isNotBlank)
            ?.uppercase()
            ?: "Unknown",
        mimeType = mimeType,
        isVideo = isVideo,
        folderName = "Private vault",
        sourceId = "vault",
        availability = MediaItemEntity.AVAILABILITY_AVAILABLE
    )
}

@Singleton
class VaultRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: VaultDao,
    private val keyManager: VaultKeyManager
) {
    private val fileCodec = VaultFileCodec()
    private val metadataCodec = VaultMetadataCodec()
    private val vaultDirectory = File(context.filesDir, VAULT_DIRECTORY_NAME)

    fun observeItems(): Flow<List<VaultItem>> = flow {
        reconcileStorage()
        emitAll(
            dao.getAll().map { entities ->
                val key = keyManager.getOrCreateKey()
                entities.map { it.toModel(key) }
            }
        )
    }
        .flowOn(Dispatchers.IO)

    private suspend fun reconcileStorage() {
        vaultDirectory.mkdirs()
        val referencedNames = dao.getAllSnapshot()
            .mapTo(mutableSetOf(), VaultEntity::encryptedFileName)
        vaultDirectory.listFiles().orEmpty().forEach { file ->
            val isInterruptedImport = file.name.endsWith(".importing")
            val isUnreferencedVaultFile =
                file.extension == VAULT_FILE_EXTENSION &&
                    file.name !in referencedNames
            if (isInterruptedImport || isUnreferencedVaultFile) {
                file.delete()
            }
        }
    }

    suspend fun import(uri: Uri): VaultItem = withContext(Dispatchers.IO) {
        val key = keyManager.getOrCreateKey()
        val metadata = readSourceMetadata(uri)
        val id = UUID.randomUUID().toString()
        val finalFile = fileForId(id)
        val temporaryFile = File(vaultDirectory, "$id.importing")
        vaultDirectory.mkdirs()

        try {
            val source = context.contentResolver.openInputStream(uri)
                ?: throw IOException("The selected media cannot be opened")
            val manifest = source.use {
                fileCodec.encrypt(it, temporaryFile, key)
            }
            fileCodec.verify(temporaryFile, key)
            if (metadata.sizeBytes > 0L && metadata.sizeBytes != manifest.plaintextLength) {
                throw IOException("The selected media changed while it was being imported")
            }
            if (!temporaryFile.renameTo(finalFile)) {
                throw IOException("The encrypted file could not be published")
            }

            val entity = VaultEntity(
                id = id,
                encryptedFileName = finalFile.name,
                encryptedTitle = metadataCodec.encrypt(metadata.displayName, id, key),
                mimeType = metadata.mimeType,
                isVideo = metadata.isVideo,
                sizeBytes = manifest.plaintextLength,
                durationMs = metadata.durationMs
            )
            try {
                dao.insert(entity)
            } catch (error: Exception) {
                finalFile.delete()
                throw error
            }
            entity.toModel(key)
        } finally {
            if (temporaryFile.exists()) temporaryFile.delete()
        }
    }

    suspend fun export(id: String, destination: Uri) = withContext(Dispatchers.IO) {
        val key = keyManager.getOrCreateKey()
        val entity = dao.getById(id) ?: throw IOException("Vault item no longer exists")
        val encryptedFile = checkedFile(entity)
        try {
            val output = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("The export destination cannot be opened")
            output.use {
                fileCodec.decryptTo(encryptedFile, it, key)
            }
        } catch (error: Exception) {
            // Best effort: do not leave a partially decrypted media file behind.
            runCatching {
                context.contentResolver.openOutputStream(destination, "wt")?.use { }
            }
            throw error
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext
        val file = checkedFile(entity)
        if (file.exists() && !file.delete()) {
            throw IOException("The encrypted file could not be deleted")
        }
        dao.deleteById(id)
    }

    suspend fun get(id: String): VaultItem? = withContext(Dispatchers.IO) {
        val key = keyManager.getOrCreateKey()
        dao.getById(id)?.toModel(key)
    }

    fun encryptedFileForUri(uri: Uri): File {
        require(uri.scheme == VAULT_URI_SCHEME) { "Unsupported vault URI" }
        val id = uri.host?.takeIf(UUID_PATTERN::matches)
            ?: throw IOException("Invalid vault item identifier")
        return fileForId(id).also {
            if (!it.isFile) throw IOException("Encrypted vault item is missing")
        }
    }

    private fun checkedFile(entity: VaultEntity): File {
        val expectedName = "${entity.id}.$VAULT_FILE_EXTENSION"
        if (entity.encryptedFileName != expectedName || !UUID_PATTERN.matches(entity.id)) {
            throw IOException("Invalid vault database record")
        }
        return fileForId(entity.id)
    }

    private fun fileForId(id: String): File {
        require(UUID_PATTERN.matches(id)) { "Invalid vault identifier" }
        return File(vaultDirectory, "$id.$VAULT_FILE_EXTENSION")
    }

    private fun VaultEntity.toModel(key: javax.crypto.SecretKey): VaultItem =
        VaultItem(
            id = id,
            title = metadataCodec.decrypt(encryptedTitle, id, key),
            mimeType = mimeType,
            isVideo = isVideo,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            encryptedDateMs = encryptedDateMs
        )

    private fun readSourceMetadata(uri: Uri): SourceMetadata {
        var displayName = "Private media"
        var sizeBytes = 0L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    .takeIf { it >= 0 && !cursor.isNull(it) }
                    ?.let(cursor::getString)
                    ?.takeIf(String::isNotBlank)
                    ?.let { displayName = it }
                cursor.getColumnIndex(OpenableColumns.SIZE)
                    .takeIf { it >= 0 && !cursor.isNull(it) }
                    ?.let(cursor::getLong)
                    ?.coerceAtLeast(0L)
                    ?.let { sizeBytes = it }
            }
        }
        val probed = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                ProbedMetadata(
                    mimeType = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_MIMETYPE
                    ),
                    durationMs = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                    hasVideo = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO
                    ) == "yes"
                )
            } finally {
                retriever.release()
            }
        }.getOrDefault(ProbedMetadata())
        val mimeType = context.contentResolver.getType(uri)
            ?: probed.mimeType
            ?: mimeFromName(displayName)
        return SourceMetadata(
            displayName = displayName,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            durationMs = probed.durationMs,
            isVideo = probed.hasVideo || mimeType.startsWith("video/")
        )
    }

    private fun mimeFromName(displayName: String): String {
        return when (displayName.substringAfterLast('.', "").lowercase()) {
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            else -> "application/octet-stream"
        }
    }

    private data class SourceMetadata(
        val displayName: String,
        val sizeBytes: Long,
        val mimeType: String,
        val durationMs: Long,
        val isVideo: Boolean
    )

    private data class ProbedMetadata(
        val mimeType: String? = null,
        val durationMs: Long = 0L,
        val hasVideo: Boolean = false
    )

    companion object {
        const val VAULT_URI_SCHEME = "aura-vault"
        private const val VAULT_DIRECTORY_NAME = "vault"
        private const val VAULT_FILE_EXTENSION = "avlt"
        private val UUID_PATTERN =
            Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    }
}

private const val VAULT_URI_SCHEME = VaultRepository.VAULT_URI_SCHEME
