package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jamaaDataStore: DataStore<Preferences> by preferencesDataStore(name = "jamaa_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SAVED_PLAYERS = stringPreferencesKey("saved_players")
        val TOTAL_ROUNDS = intPreferencesKey("total_rounds")
    }

    val settingsFlow: Flow<AppSettings> = context.jamaaDataStore.data.map { prefs ->
        val playersRaw = prefs[Keys.SAVED_PLAYERS]
        val players = if (playersRaw.isNullOrBlank()) {
            defaultPlayerNames()
        } else {
            playersRaw.split("||").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty {
                defaultPlayerNames()
            }
        }
        AppSettings(
            isDarkMode = prefs[Keys.DARK_MODE] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            savedPlayers = players,
            totalRoundsPlayed = prefs[Keys.TOTAL_ROUNDS] ?: 0
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.jamaaDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.jamaaDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.jamaaDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun savePlayers(names: List<String>) {
        val cleaned = names.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isNotEmpty()) {
            context.jamaaDataStore.edit { it[Keys.SAVED_PLAYERS] = cleaned.joinToString("||") }
        }
    }

    suspend fun incrementRoundsPlayed() {
        context.jamaaDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_ROUNDS] ?: 0
            prefs[Keys.TOTAL_ROUNDS] = current + 1
        }
    }

    suspend fun resetStats() {
        context.jamaaDataStore.edit { prefs ->
            prefs[Keys.TOTAL_ROUNDS] = 0
        }
    }
}
