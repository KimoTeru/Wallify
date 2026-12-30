package org.kimoteru.wallify.core.data.repository

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.domain.repository.SessionRepository
import org.koin.core.annotation.Singleton

/** [SessionRepository] that keeps the token in the preferences. */
@Singleton
class SessionRepositoryImpl(
    private val preferences: DataStorePrefs,
    private val dispatchers: AppDispatchers
) : SessionRepository {
    /** The key of the token in the preferences. */
    private val tokenKey = stringPreferencesKey("auth_token")

    override val authToken: Flow<String?> = preferences.getNullableFlow(tokenKey).flowOn(dispatchers.io)

    override suspend fun updateAuthToken(token: String?): Unit = withContext(dispatchers.io) {
        if (token.isNullOrBlank()) {
            preferences.remove(tokenKey)
        } else {
            preferences.save(tokenKey, token)
        }
    }

    override suspend fun clear(): Unit = withContext(dispatchers.io) {
        preferences.remove(tokenKey)
    }
}