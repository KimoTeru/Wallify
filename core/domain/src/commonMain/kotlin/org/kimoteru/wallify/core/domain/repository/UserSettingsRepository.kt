package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.settings.UserSettings

/** The user's choices about the app, saved on the device. */
interface UserSettingsRepository {
    /** The settings now and after every change. */
    fun observe(): Flow<UserSettings>

    /** The settings once. */
    suspend fun get(): Response<UserSettings>

    /** Applies [change] to the saved settings; changes made at once run one after another, so none is lost. */
    suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings>
}