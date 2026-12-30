package org.kimoteru.wallify.core.data.settings

import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.settings.UserSettings

/** The settings of the user as saved on the device. */
interface UserSettingsLocalDataSource {
    /** The saved settings, again after every change. */
    fun observe(): Flow<UserSettings>

    /** The settings saved now, to change them. */
    suspend fun read(): UserSettings

    /** Saves the settings over the old ones. */
    suspend fun write(settings: UserSettings)
}