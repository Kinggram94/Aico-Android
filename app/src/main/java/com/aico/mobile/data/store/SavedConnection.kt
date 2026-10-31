package com.aico.mobile.data.store

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedConnection(
    val id: String,
    val name: String,
    val baseUrl: String,
    val mode: String,
    val lastUsedAt: Long,
    val protocol: Int = 1,
    val capabilities: List<String> = emptyList(),
)

object ConnectionCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(items: List<SavedConnection>): String = json.encodeToString(items)

    fun decode(raw: String?): List<SavedConnection> =
        raw?.let {
            runCatching { json.decodeFromString<List<SavedConnection>>(it) }.getOrDefault(emptyList())
        } ?: emptyList()

    fun upsert(items: List<SavedConnection>, item: SavedConnection): List<SavedConnection> =
        (items.filterNot { it.id == item.id || it.baseUrl == item.baseUrl } + item)
            .sortedByDescending { it.lastUsedAt }
            .take(5)
}
