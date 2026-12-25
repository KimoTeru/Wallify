package org.kimoteru.wallify.core.data.download

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.koin.core.annotation.Singleton

/** The list of the downloads on the device, as one JSON value. */
interface DownloadHistoryDataSource {
    suspend fun read(): List<PhotoDownload>
    suspend fun write(downloads: List<PhotoDownload>)
}

@Singleton
class DataStoreDownloadHistoryDataSource(
    private val prefs: DataStorePrefs,
    private val json: Json
) : DownloadHistoryDataSource {
    override suspend fun read(): List<PhotoDownload> {
        val raw = prefs.getNullable(key)
        if (raw.isNullOrBlank()) return emptyList()
        return json.decodeFromString(serializer, raw)
    }

    override suspend fun write(downloads: List<PhotoDownload>) {
        prefs.save(key, json.encodeToString(serializer, downloads))
    }

    private companion object {
        val key = stringPreferencesKey("downloads")
        val serializer = ListSerializer(PhotoDownload.serializer())
    }
}