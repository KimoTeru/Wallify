package org.kimoteru.wallify.core.data.stats

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.koin.core.annotation.Singleton

/** Keeps the counters and the last known rate limit with its time as one JSON value. */
@Singleton
class DataStoreRequestStatsDataSource(
    private val preferences: DataStorePrefs,
    private val json: Json
) : RequestStatsLocalDataSource {
    override suspend fun read(): RequestStats {
        val raw = preferences.getNullable(key)
        if (raw.isNullOrBlank()) return RequestStats.Empty
        return json.decodeFromString(RequestStats.serializer(), raw)
    }

    override suspend fun write(stats: RequestStats) {
        preferences.save(key, json.encodeToString(RequestStats.serializer(), stats))
    }

    /** Where the value is kept. */
    private companion object {
        /** Name of the saved counters in the preferences of the app. */
        val key = stringPreferencesKey("request_stats")
    }
}