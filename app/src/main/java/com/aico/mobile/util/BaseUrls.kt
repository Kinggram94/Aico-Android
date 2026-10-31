package com.aico.mobile.util

import java.net.URI

object BaseUrls {
    fun normalize(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = if ("://" in trimmed) trimmed else "http://$trimmed"
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host ?: return null
        val port = when {
            uri.port > 0 -> uri.port
            scheme == "https" -> 443
            else -> 4318
        }
        return "$scheme://$host:$port"
    }
}
