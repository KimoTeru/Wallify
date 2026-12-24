package org.kimoteru.wallify.core.data.prefs

import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs

@Suppress("UNCHECKED_CAST")
internal class FakeDataStorePrefs : DataStorePrefs {
    private val values = MutableStateFlow(emptyMap<String, Any?>())

    override fun <T> getFlow(key: Preferences.Key<T>, defValue: T): Flow<T> =
        values.mapDistinctBy { saved -> saved[key.name] as T? ?: defValue }

    override fun <T> getNullableFlow(key: Preferences.Key<T>): Flow<T?> =
        values.mapDistinctBy { saved -> saved[key.name] as T? }

    override suspend fun <T> get(key: Preferences.Key<T>, defValue: T): T = values.value[key.name] as T? ?: defValue

    override suspend fun <T> getNullable(key: Preferences.Key<T>): T? = values.value[key.name] as T?

    override suspend fun <T> save(key: Preferences.Key<T>, value: T) {
        values.update { saved -> saved + (key.name to value) }
    }

    override suspend fun <T> remove(key: Preferences.Key<T>) {
        values.update { saved -> saved - key.name }
    }
}