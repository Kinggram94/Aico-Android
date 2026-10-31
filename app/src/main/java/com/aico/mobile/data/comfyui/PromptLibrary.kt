package com.aico.mobile.data.comfyui

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class PromptEntry(
    val id: String,
    val text: String,
    val createdAt: Long,
)

/** Local prompt library; intentionally small and file-free like the workflow index. */
class PromptLibraryStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("comfyui_prompts", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun list(): List<PromptEntry> {
        val stored = runCatching {
            json.decodeFromString<List<PromptEntry>>(prefs.getString(KEY_PROMPTS, "[]").orEmpty())
        }.getOrDefault(emptyList())
        val cleaned = stored
            .filterNot { isJsonFragment(it.text) }
            .distinctBy { it.text.trim() }
        if (cleaned.size != stored.size) save(cleaned)
        return cleaned.sortedByDescending { it.createdAt }
    }

    fun add(text: String): PromptEntry? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val entry = PromptEntry(UUID.randomUUID().toString(), trimmed, System.currentTimeMillis())
        save(list() + entry)
        return entry
    }

    fun addAll(texts: List<String>): Int {
        val entries = texts.mapNotNull { text ->
            text.trim().takeIf { it.isNotEmpty() }?.let {
                PromptEntry(UUID.randomUUID().toString(), it, System.currentTimeMillis())
            }
        }
        if (entries.isEmpty()) return 0
        save(list() + entries)
        return entries.size
    }

    fun delete(id: String) {
        save(list().filterNot { it.id == id })
    }

    fun update(id: String, text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val current = list()
        val index = current.indexOfFirst { it.id == id }
        if (index < 0) return false
        save(current.toMutableList().apply { this[index] = this[index].copy(text = trimmed) })
        return true
    }

    private fun save(entries: List<PromptEntry>) {
        prefs.edit().putString(KEY_PROMPTS, json.encodeToString(entries)).apply()
    }

    private companion object {
        const val KEY_PROMPTS = "entries"

        val JSON_STRUCTURE = Regex("^[\\[\\]{},;\\s]+$")
        val JSON_KEY_LINE = Regex("^\"[^\"]{1,64}\"\\s*:\\s*.{0,600},?$")
        val JSON_SCALAR = Regex("^(true|false|null|-?\\d+(\\.\\d+)?)\\s*,?$")
        val JSON_BARE_STRING = Regex("^\"[^\"]*\"\\s*,?$")

        fun isJsonFragment(text: String): Boolean {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return true
            if (JSON_STRUCTURE.matches(trimmed)) return true
            if (JSON_KEY_LINE.matches(trimmed)) return true
            if (JSON_SCALAR.matches(trimmed)) return true
            if (JSON_BARE_STRING.matches(trimmed)) return true
            return false
        }
    }
}
