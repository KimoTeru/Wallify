package org.kimoteru.wallify.core.data.settings

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.common.log.log
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.koin.core.annotation.Singleton

@Singleton
class DataStoreUserSettingsDataSource(
    private val preferences: DataStorePrefs,
    private val json: Json
) : UserSettingsLocalDataSource {
    override fun observe(): Flow<UserSettings> = preferences.getNullableFlow(key).map { raw ->
        raw.toSettings()
    }

    override suspend fun read(): UserSettings = preferences.getNullable(key).toSettings()

    override suspend fun write(settings: UserSettings) {
        preferences.save(key, json.encodeToString(UserSettings.serializer(), settings))
    }

    private fun String?.toSettings(): UserSettings {
        if (this.isNullOrBlank()) return UserSettings.Default
        return runCatching { json.decodeFromString(UserSettings.serializer(), this) }.getOrElse { exception ->
            log { "Saved settings cannot be read, the default ones are used: ${exception.message}" }
            UserSettings.Default
        }
    }

    private companion object {
        val key = stringPreferencesKey("user_settings")
    }
}