package org.kimoteru.wallify.core.datastore.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.koin.core.annotation.Singleton

/** [DataStorePrefs] over the preferences file of the app. */
@Singleton
class DataStorePrefsImpl(
    private val dataStore: DataStore<Preferences>
) : DataStorePrefs {
    override fun <T> getFlow(key: Preferences.Key<T>, defValue: T): Flow<T> =
        dataStore.data.mapDistinctBy { preferences -> preferences[key] ?: defValue }

    override fun <T> getNullableFlow(key: Preferences.Key<T>): Flow<T?> =
        dataStore.data.mapDistinctBy { preferences -> preferences[key] }

    override suspend fun <T> get(key: Preferences.Key<T>, defValue: T): T =
        dataStore.data.first()[key] ?: defValue

    override suspend fun <T> getNullable(key: Preferences.Key<T>): T? =
        dataStore.data.first()[key]

    override suspend fun <T> save(key: Preferences.Key<T>, value: T) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    override suspend fun <T> remove(key: Preferences.Key<T>) {
        dataStore.edit { preferences ->
            preferences.remove(key)
        }
    }
}