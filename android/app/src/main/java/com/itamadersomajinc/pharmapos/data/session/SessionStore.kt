package com.itamadersomajinc.pharmapos.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pharmapos_session")

data class SessionState(
    val setupCompleted: Boolean = false,
    val currentUserId: String? = null,
    val themeMode: String = "system",
    val legacyMigrated: Boolean = false
)

/** DataStore for app session flags, theme and the selected user (replaces localStorage session keys). */
class SessionStore(private val context: Context) {
    private object Keys {
        val SETUP = booleanPreferencesKey("setup_completed")
        val USER_ID = stringPreferencesKey("current_user_id")
        val THEME = stringPreferencesKey("theme_mode")
        val LEGACY = booleanPreferencesKey("legacy_migrated")
    }

    val state: Flow<SessionState> = context.dataStore.data.map { prefs ->
        SessionState(
            setupCompleted = prefs[Keys.SETUP] ?: false,
            currentUserId = prefs[Keys.USER_ID],
            themeMode = prefs[Keys.THEME] ?: "system",
            legacyMigrated = prefs[Keys.LEGACY] ?: false
        )
    }

    suspend fun snapshot(): SessionState = state.first()

    suspend fun setSetupCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.SETUP] = completed }
    }

    suspend fun setCurrentUserId(id: String?) {
        context.dataStore.edit {
            if (id == null) it.remove(Keys.USER_ID) else it[Keys.USER_ID] = id
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME] = mode }
    }

    suspend fun setLegacyMigrated(migrated: Boolean) {
        context.dataStore.edit { it[Keys.LEGACY] = migrated }
    }
}
