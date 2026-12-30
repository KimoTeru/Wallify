package org.kimoteru.wallify.core.data.download

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.koin.core.annotation.Singleton

/** The list of the downloads on the device, as one JSON value. */
interface DownloadHistoryDataSource {
    /** The saved list, empty before the first download. */
    suspend fun read(): List<PhotoDownload>

    /** Saves the list over the old one. */
    suspend fun write(downloads: List<PhotoDownload>)
}

/** [DownloadHistoryDataSource] in the preferences. */
@Singleton
class DataStoreDownloadHistoryDataSource(
    private val preferences: DataStorePrefs,
    private val json: Json
) : DownloadHistoryDataSource {
    override suspend fun read(): List<PhotoDownload> {
        val raw = preferences.getNullable(key)

        return if (raw.isNullOrBlank()) emptyList() else json.decodeFromString(serializer, raw)
    }

    override suspend fun write(downloads: List<PhotoDownload>) {
        preferences.save(key, json.encodeToString(serializer, downloads))
    }

    /** Where and how the list is kept. */
    private companion object {
        /** The key of the list in the preferences. */
        val key = stringPreferencesKey("downloads")

        /** Turns the list into JSON and back. */
        val serializer = ListSerializer(PhotoDownload.serializer())
    }
}