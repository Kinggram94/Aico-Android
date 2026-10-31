package com.aico.mobile.data.store

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.connectionDataStore by preferencesDataStore(name = "aico_connections")

class ConnectionStore(private val context: Context) {
    private val key = stringPreferencesKey("connections")

    val connections: Flow<List<SavedConnection>> =
        context.connectionDataStore.data.map { ConnectionCodec.decode(it[key]) }

    suspend fun all(): List<SavedConnection> = connections.first()

    suspend fun save(item: SavedConnection) {
        context.connectionDataStore.edit { preferences ->
            preferences[key] = ConnectionCodec.encode(
                ConnectionCodec.upsert(ConnectionCodec.decode(preferences[key]), item)
            )
        }
    }

    suspend fun remove(id: String) {
        context.connectionDataStore.edit { preferences ->
            val items = ConnectionCodec.decode(preferences[key]).filterNot { it.id == id }
            preferences[key] = ConnectionCodec.encode(items)
        }
    }
}
