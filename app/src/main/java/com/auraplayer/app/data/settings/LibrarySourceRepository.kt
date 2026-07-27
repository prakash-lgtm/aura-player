package com.auraplayer.app.data.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.librarySourcesDataStore by preferencesDataStore(name = "library_sources")

/**
 * Persisted Storage Access Framework tree grants selected by the user.
 *
 * The URI itself is not a filesystem path and cannot grant access without the
 * corresponding persisted ContentResolver permission.
 */
@Singleton
class LibrarySourceRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    val treeUris: Flow<List<Uri>> = context.librarySourcesDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences[TREE_URIS]
                .orEmpty()
                .mapNotNull { saved -> runCatching(saved::toUri).getOrNull() }
                .filter { it.scheme == "content" }
                .sortedBy(Uri::toString)
        }

    suspend fun currentTreeUris(): List<Uri> = treeUris.first()

    suspend fun addTree(uri: Uri) {
        require(uri.scheme == "content") { "Only content tree URIs can be persisted." }
        context.librarySourcesDataStore.edit { preferences ->
            preferences[TREE_URIS] =
                preferences[TREE_URIS].orEmpty() + uri.toString()
        }
    }

    suspend fun removeTree(uri: Uri) {
        context.librarySourcesDataStore.edit { preferences ->
            preferences[TREE_URIS] =
                preferences[TREE_URIS].orEmpty() - uri.toString()
        }
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    private companion object {
        val TREE_URIS = stringSetPreferencesKey("tree_uris")
    }
}
