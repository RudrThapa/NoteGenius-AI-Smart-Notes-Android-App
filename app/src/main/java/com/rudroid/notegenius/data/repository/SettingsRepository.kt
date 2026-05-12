package com.rudroid.notegenius.data.repository

import android.content.SharedPreferences

class SettingsRepository(
    private val preferences: SharedPreferences
) {
    fun isDarkMode(): Boolean {
        return preferences.getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(enabled: Boolean) {
        preferences.edit()
            .putBoolean(KEY_DARK_MODE, enabled)
            .apply()
    }

    fun apiKey(): String {
        return preferences.getString(KEY_API_KEY, "").orEmpty()
    }

    fun setApiKey(value: String) {
        preferences.edit()
            .putString(KEY_API_KEY, value)
            .apply()
    }

    companion object {
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_API_KEY = "api_key"
    }
}