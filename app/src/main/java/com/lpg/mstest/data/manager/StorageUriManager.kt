package com.lpg.mstest.data.manager

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.storageUriDataStore: DataStore<Preferences> by preferencesDataStore(name = "storage_uris")

/**
 * Gestiona la persistencia de URIs otorgados por SAF para almacenamientos externos
 * en Android 11+
 */
@Singleton
class StorageUriManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.storageUriDataStore

    /**
     * Guarda el URI de un almacenamiento externo identificado por su UUID
     */
    suspend fun saveStorageUri(storageId: String, uri: Uri) {
        val key = stringPreferencesKey("storage_uri_$storageId")
        dataStore.edit { preferences ->
            preferences[key] = uri.toString()
        }
    }

    /**
     * Obtiene el URI guardado para un almacenamiento externo específico
     */
    suspend fun getStorageUri(storageId: String): Uri? {
        val key = stringPreferencesKey("storage_uri_$storageId")
        return dataStore.data.map { preferences ->
            preferences[key]?.let { Uri.parse(it) }
        }.firstOrNull()
    }

    /**
     * Obtiene todos los URIs guardados como Flow
     */
    fun getAllStorageUris(): Flow<Map<String, Uri>> {
        return dataStore.data.map { preferences ->
            preferences.asMap()
                .filterKeys { it.name.startsWith("storage_uri_") }
                .mapKeys { it.key.name.removePrefix("storage_uri_") }
                .mapValues { Uri.parse(it.value as String) }
        }
    }

    /**
     * Elimina el URI de un almacenamiento externo
     */
    suspend fun removeStorageUri(storageId: String) {
        val key = stringPreferencesKey("storage_uri_$storageId")
        dataStore.edit { preferences ->
            preferences.remove(key)
        }
    }

    /**
     * Limpia todos los URIs guardados
     */
    suspend fun clearAllUris() {
        dataStore.edit { preferences ->
            val keysToRemove = preferences.asMap().keys.filter { it.name.startsWith("storage_uri_") }
            keysToRemove.forEach { preferences.remove(it) }
        }
    }
}
