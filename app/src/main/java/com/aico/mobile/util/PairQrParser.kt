package com.aico.mobile.util

import java.net.URI
import java.net.URLDecoder

data class PairPayload(
    val baseUrl: String,
    val token: String,
    val protocol: Int,
    val capabilities: Set<String>,
    val name: String?,
    val comfyUrl: String? = null,
)

object PairQrParser {
    fun parse(raw: String): PairPayload? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host ?: return null
        val query = parseQuery(uri.rawQuery)
        val token = query["token"]?.trim().orEmpty()
        if (token.isEmpty()) return null
        val port = when {
            uri.port > 0 -> uri.port
            scheme == "https" -> 443
            else -> 4318
        }
        val protocol = query["v"]?.toIntOrNull() ?: 1
        val capabilities = query["cap"]
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
        val name = query["name"]?.trim()?.takeIf { it.isNotEmpty() }
        val comfyUrl = query["comfy"]?.trim()?.takeIf { it.isNotEmpty() }
        return PairPayload(
            baseUrl = "$scheme://$host:$port",
            token = token,
            protocol = protocol,
            capabilities = capabilities,
            name = name,
            comfyUrl = comfyUrl,
        )
    }

    private fun parseQuery(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            raw.split('&').mapNotNull { part ->
                val index = part.indexOf('=')
                if (index <= 0) return@mapNotNull null
                val key = URLDecoder.decode(part.substring(0, index), "UTF-8")
                val value = URLDecoder.decode(part.substring(index + 1), "UTF-8")
                key to value
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
