package com.aico.mobile.ui.redesign

import android.content.Context

class AicoAppearancePreferences(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("aico_redesign", Context.MODE_PRIVATE)

    fun loadAppearance(): AppearanceMode {
        val value = preferences.getString(KEY_APPEARANCE, null)
        return runCatching { AppearanceMode.valueOf(value.orEmpty()) }
            .getOrDefault(AppearanceMode.System)
    }

    fun saveAppearance(mode: AppearanceMode) {
        preferences.edit().putString(KEY_APPEARANCE, mode.name).apply()
    }

    fun loadGlassEnabled(): Boolean = preferences.getBoolean(KEY_GLASS, true)

    fun saveGlassEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_GLASS, enabled).apply()
    }

    private companion object {
        const val KEY_APPEARANCE = "appearance"
        const val KEY_GLASS = "glass"
    }
}
