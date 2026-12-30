package org.kimoteru.wallify.core.data.download

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.koin.core.annotation.Singleton

interface DownloadHistoryDataSource {
    suspend fun read(): List<PhotoDownload>

    suspend fun write(downloads: List<PhotoDownload>)
}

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

    private companion object {
        val key = stringPreferencesKey("downloads")

        val serializer = ListSerializer(PhotoDownload.serializer())
    }
}