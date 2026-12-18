package com.developbettersolutions.miqaat.audio

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.radioDataStore: DataStore<Preferences> by preferencesDataStore("miqaat_radio")

/**
 * Persists the user's last-selected radio station, following the same DataStore
 * pattern as [com.developbettersolutions.miqaat.data.SettingsStore]. Kept in its
 * own store so the Radio feature stays self-contained.
 */
class RadioStore(context: Context) {
    private val store = context.applicationContext.radioDataStore

    val selectedId: Flow<String> =
        store.data.map { it[Keys.selectedId] ?: RadioCatalog.DEFAULT_ID }

    suspend fun setSelectedId(id: String) =
        store.edit { it[Keys.selectedId] = id }

    private object Keys {
        val selectedId = stringPreferencesKey("radio_station")
    }
}
