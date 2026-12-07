package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.RepeatMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cleanCutDataStore by preferencesDataStore(name = "clean_cut_settings")

class SettingsStore(private val context: Context) {

    private val keyServerUrl = stringPreferencesKey("helper_server_url")
    private val keyShuffle = booleanPreferencesKey("shuffle_enabled")
    private val keyRepeat = stringPreferencesKey("repeat_mode")

    val helperServerUrl: Flow<String> = context.cleanCutDataStore.data.map { prefs ->
        prefs[keyServerUrl] ?: "http://localhost:8000"
    }

    val shuffleEnabled: Flow<Boolean> = context.cleanCutDataStore.data.map { prefs ->
        prefs[keyShuffle] ?: false
    }

    val repeatMode: Flow<RepeatMode> = context.cleanCutDataStore.data.map { prefs ->
        runCatching { RepeatMode.valueOf(prefs[keyRepeat] ?: RepeatMode.OFF.name) }
            .getOrDefault(RepeatMode.OFF)
    }

    suspend fun setHelperServerUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        context.cleanCutDataStore.edit { prefs ->
            prefs[keyServerUrl] = cleaned
        }
    }

    suspend fun setShuffle(enabled: Boolean) {
        context.cleanCutDataStore.edit { prefs ->
            prefs[keyShuffle] = enabled
        }
    }

    suspend fun setRepeatMode(mode: RepeatMode) {
        context.cleanCutDataStore.edit { prefs ->
            prefs[keyRepeat] = mode.name
        }
    }
}
