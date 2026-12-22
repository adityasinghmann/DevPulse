package io.github.adityasinghmann.devpulse.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.adityasinghmann.devpulse.domain.Handles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.settingsDataStore

    val handles: Flow<Handles> = store.data.map { prefs ->
        Handles(
            github = prefs[GITHUB] ?: "",
            leetcode = prefs[LEETCODE] ?: "",
            codeforces = prefs[CODEFORCES] ?: "",
        )
    }

    suspend fun saveHandles(handles: Handles) {
        store.edit { prefs ->
            prefs[GITHUB] = handles.github.trim()
            prefs[LEETCODE] = handles.leetcode.trim()
            prefs[CODEFORCES] = handles.codeforces.trim()
        }
    }

    /** Epoch day of the last streak reminder, so the user gets at most one per day. */
    suspend fun lastReminderDay(): Long = store.data.first()[LAST_REMINDER_DAY] ?: Long.MIN_VALUE

    suspend fun setLastReminderDay(epochDay: Long) {
        store.edit { it[LAST_REMINDER_DAY] = epochDay }
    }

    private companion object {
        val GITHUB = stringPreferencesKey("handle_github")
        val LEETCODE = stringPreferencesKey("handle_leetcode")
        val CODEFORCES = stringPreferencesKey("handle_codeforces")
        val LAST_REMINDER_DAY = longPreferencesKey("last_reminder_day")
    }
}
