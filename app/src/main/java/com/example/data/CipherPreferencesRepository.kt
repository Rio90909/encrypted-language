package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cipherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cipherloom_preferences"
)

data class UserPreferences(
    val darkTheme: Boolean = true,
    val useCustomPassphrase: Boolean = false
)

class CipherPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val USE_CUSTOM_PASSPHRASE = booleanPreferencesKey("use_custom_passphrase")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cipherDataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            useCustomPassphrase = prefs[Keys.USE_CUSTOM_PASSPHRASE] ?: false
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.cipherDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setUseCustomPassphrase(enabled: Boolean) {
        context.cipherDataStore.edit { it[Keys.USE_CUSTOM_PASSPHRASE] = enabled }
    }
}
