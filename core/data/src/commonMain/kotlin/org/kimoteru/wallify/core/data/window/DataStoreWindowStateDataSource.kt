package org.kimoteru.wallify.core.data.window

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.koin.core.annotation.Singleton

/** A value that cannot be read counts as not saved. */
@Singleton
class DataStoreWindowStateDataSource(
    private val preferences: DataStorePrefs,
    private val json: Json
) : WindowStateLocalDataSource {
    override suspend fun read(): WindowGeometry? {
        val raw = preferences.getNullable(key)
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(WindowGeometry.serializer(), raw) }.getOrNull()
    }

    override suspend fun write(geometry: WindowGeometry) {
        preferences.save(key, json.encodeToString(WindowGeometry.serializer(), geometry))
    }

    private companion object {
        val key = stringPreferencesKey("window_geometry")
    }
}