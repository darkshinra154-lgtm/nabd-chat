package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nabdhDataStore: DataStore<Preferences> by preferencesDataStore(name = "nabdh_prefs")

data class LocalPrefs(
    val language: String = "ar",
    val themeMode: String = "system",
    val enterToSend: Boolean = false,
    val autoDownloadWifiOnly: Boolean = true,
    val fontScaleMultiplier: Float = 1.0f,
    val chatLockEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val muteAllMentions: Boolean = false,
    val aiMemoryEnabled: Boolean = true
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ENTER_TO_SEND = booleanPreferencesKey("enter_to_send")
        val AUTO_DOWNLOAD_WIFI = booleanPreferencesKey("auto_download_wifi")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val CHAT_LOCK = booleanPreferencesKey("chat_lock")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val MUTE_ALL_MENTIONS = booleanPreferencesKey("mute_all_mentions")
        val AI_MEMORY = booleanPreferencesKey("ai_memory")
    }

    val prefsFlow: Flow<LocalPrefs> = context.nabdhDataStore.data.map { p ->
        LocalPrefs(
            language = p[Keys.LANGUAGE] ?: "ar",
            themeMode = p[Keys.THEME_MODE] ?: "system",
            enterToSend = p[Keys.ENTER_TO_SEND] ?: false,
            autoDownloadWifiOnly = p[Keys.AUTO_DOWNLOAD_WIFI] ?: true,
            fontScaleMultiplier = p[Keys.FONT_SCALE] ?: 1.0f,
            chatLockEnabled = p[Keys.CHAT_LOCK] ?: false,
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            muteAllMentions = p[Keys.MUTE_ALL_MENTIONS] ?: false,
            aiMemoryEnabled = p[Keys.AI_MEMORY] ?: true
        )
    }

    suspend fun setLanguage(lang: String) {
        context.nabdhDataStore.edit { it[Keys.LANGUAGE] = if (lang == "en") "en" else "ar" }
    }

    suspend fun setThemeMode(mode: String) {
        context.nabdhDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setEnterToSend(value: Boolean) {
        context.nabdhDataStore.edit { it[Keys.ENTER_TO_SEND] = value }
    }

    suspend fun setAutoDownloadWifiOnly(value: Boolean) {
        context.nabdhDataStore.edit { it[Keys.AUTO_DOWNLOAD_WIFI] = value }
    }

    suspend fun setFontScale(value: Float) {
        context.nabdhDataStore.edit { it[Keys.FONT_SCALE] = value.coerceIn(0.85f, 1.3f) }
    }

    suspend fun setChatLockEnabled(value: Boolean) {
        context.nabdhDataStore.edit { it[Keys.CHAT_LOCK] = value }
    }

    suspend fun setNotificationsEnabled(value: Boolean) {
        context.nabdhDataStore.edit { it[Keys.NOTIFICATIONS] = value }
    }

    suspend fun setMuteAllMentions(value: Boolean) {
        context.nabdhDataStore.edit { it[Keys.MUTE_ALL_MENTIONS] = value }
    }

    suspend fun setAiMemoryEnabled(value: Boolean) {
        context.nabdhDataStore.edit { it[Keys.AI_MEMORY] = value }
    }
}
