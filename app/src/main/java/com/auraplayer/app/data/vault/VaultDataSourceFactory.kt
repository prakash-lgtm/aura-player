@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.auraplayer.app.data.vault

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

@Singleton
class VaultDataSourceFactory @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: VaultRepository,
    private val keyManager: VaultKeyManager
) : DataSource.Factory {
    override fun createDataSource(): DataSource = RoutingDataSource(
        regular = DefaultDataSource.Factory(context).createDataSource(),
        vault = VaultDataSource(repository, keyManager)
    )
}

private class RoutingDataSource(
    private val regular: DataSource,
    private val vault: DataSource
) : DataSource {
    private var active: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        regular.addTransferListener(transferListener)
        vault.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        check(active == null) { "DataSource is already open" }
        active = if (dataSpec.uri.scheme == VaultRepository.VAULT_URI_SCHEME) {
            vault
        } else {
            regular
        }
        return active!!.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        active?.read(buffer, offset, length)
            ?: throw IOException("DataSource is not open")

    override fun getUri(): Uri? = active?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        active?.responseHeaders ?: emptyMap()

    override fun close() {
        try {
            active?.close()
        } finally {
            active = null
        }
    }
}

private class VaultDataSource(
    private val repository: VaultRepository,
    private val keyManager: VaultKeyManager
) : BaseDataSource(false) {
    private val codec = VaultFileCodec()
    private var reader: VaultFileCodec.VaultReader? = null
    private var openedUri: Uri? = null
    private var position = 0L
    private var bytesRemaining = 0L
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        return try {
            val encryptedFile = repository.encryptedFileForUri(dataSpec.uri)
            val vaultReader = codec.openReader(
                encryptedFile,
                keyManager.getOrCreateKey()
            )
            if (dataSpec.position > vaultReader.length) {
                vaultReader.close()
                throw IOException("Requested position is beyond the vault item")
            }
            reader = vaultReader
            openedUri = dataSpec.uri
            position = dataSpec.position
            val available = vaultReader.length - dataSpec.position
            bytesRemaining = if (dataSpec.length == C.LENGTH_UNSET.toLong()) {
                available
            } else {
                min(available, dataSpec.length)
            }
            opened = true
            transferStarted(dataSpec)
            bytesRemaining
        } catch (error: Exception) {
            throw if (error is IOException) error else IOException(
                "Vault authorization or decryption failed",
                error
            )
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val requested = min(length.toLong(), bytesRemaining).toInt()
        val count = reader?.readAt(position, buffer, offset, requested)
            ?: throw IOException("Vault data source is not open")
        if (count <= 0) return C.RESULT_END_OF_INPUT
        position += count
        bytesRemaining -= count
        bytesTransferred(count)
        return count
    }

    override fun getUri(): Uri? = openedUri

    override fun close() {
        try {
            reader?.close()
        } finally {
            reader = null
            openedUri = null
            position = 0L
            bytesRemaining = 0L
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }
}
