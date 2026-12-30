package org.kimoteru.wallify.feature.settings.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.User

interface SettingsScreenRepository {

    val currentUser: StateFlow<User?>

    val settings: Flow<UserSettings>

    val requestStats: StateFlow<RequestStats>

    /** Requests of [stats] per local day for [days] days that end today, the oldest first. */
    fun getRequestDays(stats: RequestStats, days: Int): List<DailyRequests>

    suspend fun updateSettings(change: (UserSettings) -> UserSettings): Response<UserSettings>

    suspend fun resetRequestStats(): Response<Unit>

    suspend fun signOut()
}